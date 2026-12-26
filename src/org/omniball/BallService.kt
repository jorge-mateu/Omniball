package org.omniball

import android.app.ActivityManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val EXTRA_RESIZE = "resize"

// Broadcast handled by this firmware's SystemUI (EPD106 / "mogu" builds).
private const val ACTION_BACK = "com.mogu.back_key"
private const val ACTION_REFRESH = "android.eink.force.refresh" // full repaint, clears ghosting

// Outlines and glyph lines scale with the circle: bold like Squid Launcher's icons, a bit lighter.
private const val STROKE_FRAC = .07f

// While dragging, the window moves at most this often. The e-ink panel cannot repaint at touch
// rate: unthrottled moves queue up as a trail and the ball arrives long after the finger.
// shortcut: guessed for the EPD106 panel, retune if the drag still trails or feels too jumpy.
private const val MOVE_INTERVAL_MS = 120L
private const val REFRESH_DELAY_MS = 150L

// Circles sit 8dp apart and 4dp inside the dock outline. Dock corner radius = circle radius +
// padding, so the outline runs concentric to them.
private const val GAP_DP = 8f
private const val PAD_DP = 4f
private val SIZE_NAMES = listOf("pequeña", "mediana", "grande")

private enum class Glyph { MENU, BACK, HOME, REFRESH, CLEAN }

private fun Context.dp(v: Float): Int = (v * resources.displayMetrics.density).roundToInt()

/**
 * Draggable overlay ball that stays wherever it is dropped. Tapping it shows a dock
 * of actions next to it. Ball and dock are separate windows: the ball's window is never moved
 * or resized by opening the dock, so on e-ink the ball does not flicker or shift.
 */
class BallService : Service() {
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val prefs by lazy { getSharedPreferences("ball", Context.MODE_PRIVATE) }
    private val ballLp = overlayParams(0)
    private val dockLp = overlayParams(WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
    private var ball: View? = null
    private var dock: LinearLayout? = null
    private var open = false
    private var sizeDp = SIZES_DP[1]
    private var outsideDownTime = 0L // down time of the last touch that closed the dock
    private var pendingTap: Runnable? = null // a single tap waiting to see if a second follows
    private val area = Rect() // where the system lets the ball go, in screen pixels
    private val loc = IntArray(2)

    private val circle get() = dp(sizeDp.toFloat())
    private val stroke get() = (circle * STROKE_FRAC).roundToInt()
    private val pad get() = stroke + dp(PAD_DP)
    private val gap get() = dp(GAP_DP)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (ball == null) {
            show()
        } else if (intent?.getBooleanExtra(EXTRA_RESIZE, false) == true) {
            val next = nextSize(sizeDp)
            prefs.edit().putInt("size", next).apply()
            hide()
            show()
            val name = SIZE_NAMES[SIZES_DP.indexOf(next)]
            Toast.makeText(this, "Bola $name", Toast.LENGTH_SHORT).show()
        }
        return START_STICKY
    }

    override fun onDestroy() = hide()

    // Rotation or a display-size change: rebuild so position and sizes fit the new screen.
    override fun onConfigurationChanged(newConfig: Configuration) {
        if (ball != null) {
            hide()
            show()
        }
    }

    private fun overlayParams(extraFlags: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or extraFlags,
        PixelFormat.RGBA_8888,
    ).apply { gravity = Gravity.TOP or Gravity.LEFT }

    private fun show() {
        // A sticky restart can arrive after the permission was revoked; addView would throw.
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        // Only a rough clamp: the window manager keeps the ball out of the system bars, and
        // syncBall() reads back where it really is.
        val screen = Point().also { @Suppress("DEPRECATION") wm.defaultDisplay.getRealSize(it) }
        sizeDp = prefs.getInt("size", SIZES_DP[1])
        ballLp.width = circle
        ballLp.height = circle
        ballLp.x = prefs.getInt("x", pad).coerceIn(0, screen.x - circle)
        ballLp.y = prefs.getInt("y", screen.y / 2).coerceIn(0, screen.y - circle)
        dock = buildDock()
        ball = IconView(this, Glyph.MENU).apply {
            contentDescription = "Menú"
            setOnClickListener { setOpen(!open) } // also what a screen reader activates
            setOnTouchListener(DragOrTap())
            wm.addView(this, ballLp)
        }
    }

    /**
     * Reads the ball's real position and the area it can move in. The area is smaller than the
     * display (status bar) and the window manager clamps silently, so ballLp can be stale.
     */
    private fun syncBall() {
        val v = ball?.takeIf { it.isLaidOut } ?: return
        v.getWindowVisibleDisplayFrame(area)
        v.getLocationOnScreen(loc)
        ballLp.x = loc[0] - area.left
        ballLp.y = loc[1] - area.top
    }

    private fun hide() {
        setOpen(false)
        pendingTap?.let { ball?.removeCallbacks(it) }
        pendingTap = null
        ball?.let(wm::removeView)
        ball = null
        dock = null
    }

    // Icons only, so the dock reads in any language; labels are for screen readers.
    private fun buildDock() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            setStroke(stroke, Color.BLACK)
            cornerRadius = circle / 2f + pad
        }
        setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_OUTSIDE) {
                outsideDownTime = e.downTime
                setOpen(false)
            }
            false
        }
        // "Atrás" keeps the dock open so it can be pressed several times in a row.
        addButton(Glyph.BACK, "Atrás") { sendBroadcast(Intent(ACTION_BACK)) }
        addButton(Glyph.HOME, "Inicio") { goHome() }
        addButton(Glyph.REFRESH, "Refrescar pantalla") {
            // Closing the dock takes a frame or two; a repaint sent at once could keep its ghost.
            // shortcut: the delay is a guess for the EPD106 panel, raise it if a ghost remains.
            setOpen(false)
            ball?.postDelayed({ sendBroadcast(Intent(ACTION_REFRESH)) }, REFRESH_DELAY_MS)
        }
        addButton(Glyph.CLEAN, "Limpiar memoria") { clearMemory() }
    }

    private fun LinearLayout.addButton(glyph: Glyph, label: String, action: () -> Unit) {
        val button = IconView(context, glyph).apply {
            contentDescription = label
            setOnClickListener { action() }
        }
        addView(button, LinearLayout.LayoutParams(circle, circle).apply {
            if (childCount > 0) topMargin = gap
        })
    }

    private fun setOpen(value: Boolean) {
        val dock = dock ?: return
        if (open == value) return
        open = value
        if (value) {
            syncBall()
            val n = dock.childCount
            val dockHeight = n * circle + (n - 1) * gap + 2 * pad
            val dockWidth = circle + 2 * pad
            val maxY = area.height() - dockHeight
            val y = dockTop(ballLp.y, circle, dockHeight, gap, area.height())
            if (y in 0..maxY) {
                dockLp.x = (ballLp.x - pad).coerceIn(0, area.width() - dockWidth)
                dockLp.y = y
            } else { // a short (landscape) screen: beside the ball, or the dock would cover it
                val leftHalf = ballLp.x + circle / 2 < area.width() / 2
                dockLp.x = if (leftHalf) ballLp.x + circle + gap else ballLp.x - gap - dockWidth
                dockLp.y = (ballLp.y + (circle - dockHeight) / 2).coerceIn(0, maxOf(0, maxY))
            }
            wm.addView(dock, dockLp)
        } else {
            wm.removeView(dock)
        }
    }

    private fun goHome() {
        setOpen(false)
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // Not the firmware's com.mogu.clear_mem broadcast: that one force-stops every app outside
    // a hardcoded list, including the keyboard, the launcher and this service.
    private fun clearMemory() {
        setOpen(false)
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        packageManager.getInstalledApplications(0)
            .filter { it.packageName != packageName }
            .forEach { am.killBackgroundProcesses(it.packageName) }
        Toast.makeText(this, "Memoria limpiada", Toast.LENGTH_SHORT).show()
    }

    /** Drag moves the ball, a tap toggles the dock, a double tap goes home, a long press hides it. */
    private inner class DragOrTap : View.OnTouchListener {
        private val slop = ViewConfiguration.get(this@BallService).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var dragging = false
        private var lastMove = 0L
        private var longPress: Runnable? = null

        override fun onTouch(v: View, e: MotionEvent): Boolean {
            if (ball !== v) return true // the rest of the touch that hid the ball
            if (e.action != MotionEvent.ACTION_DOWN && e.action != MotionEvent.ACTION_MOVE) {
                longPress?.let(v::removeCallbacks)
            }
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    syncBall()
                    downX = e.rawX
                    downY = e.rawY
                    startX = ballLp.x
                    startY = ballLp.y
                    dragging = false
                    longPress = Runnable {
                        if (ball !== v) return@Runnable // rebuilt (rotation) while held
                        // Opening the app from the launcher brings the ball back.
                        Toast.makeText(this@BallService, "Bola oculta", Toast.LENGTH_SHORT).show()
                        stopSelf()
                    }.also { v.postDelayed(it, ViewConfiguration.getLongPressTimeout().toLong()) }
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && abs(dx) < slop && abs(dy) < slop) return true
                    if (!dragging) cancelPendingTap(v) // or it would open the dock mid-drag
                    longPress?.let(v::removeCallbacks)
                    dragging = true
                    setOpen(false)
                    if (e.eventTime - lastMove >= MOVE_INTERVAL_MS) follow(v, e)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                    // The last MOVE can lag well behind the finger; the UP has the real end point.
                    if (e.action == MotionEvent.ACTION_UP) follow(v, e)
                    prefs.edit().putInt("x", ballLp.x).putInt("y", ballLp.y).apply()
                } else if (e.action == MotionEvent.ACTION_UP) {
                    if (pendingTap != null) { // double tap
                        cancelPendingTap(v)
                        goHome()
                    } else {
                        // The dock saw this same touch as "outside" and already closed itself.
                        val alreadyClosed = e.downTime == outsideDownTime
                        pendingTap = Runnable {
                            pendingTap = null
                            if (!alreadyClosed) v.performClick()
                        }.also { v.postDelayed(it, ViewConfiguration.getDoubleTapTimeout().toLong()) }
                    }
                }
            }
            return true
        }

        private fun cancelPendingTap(v: View) {
            pendingTap?.let(v::removeCallbacks)
            pendingTap = null
        }

        private fun follow(v: View, e: MotionEvent) {
            lastMove = e.eventTime
            ballLp.x = (startX + (e.rawX - downX).toInt()).coerceIn(0, area.width() - circle)
            ballLp.y = (startY + (e.rawY - downY).toInt()).coerceIn(0, area.height() - circle)
            wm.updateViewLayout(v, ballLp)
        }
    }
}

/**
 * A glyph inside an outlined white circle. Pure black and white, no greys or gradients: the
 * only thing that renders cleanly on e-ink. No pressed state: on e-ink it costs an extra
 * refresh per tap, and the result of the action is feedback enough.
 */
private class IconView(context: Context, private val glyph: Glyph) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val fit = Matrix()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val stroke = w * STROKE_FRAC
        val r = w / 2 - stroke / 2
        paint.strokeWidth = stroke
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        c.drawCircle(w / 2, w / 2, r, paint)
        paint.style = Paint.Style.STROKE
        paint.color = Color.BLACK
        c.drawCircle(w / 2, w / 2, r, paint)

        // Glyphs are drawn in a 0..1 box, then shrunk to about half the circle's width.
        path.rewind()
        when (glyph) {
            Glyph.MENU -> { // three bars
                line(.27f, .32f, .73f, .32f)
                line(.27f, .50f, .73f, .50f)
                line(.27f, .68f, .73f, .68f)
            }
            Glyph.BACK -> { // left arrow
                line(.74f, .50f, .26f, .50f)
                path.moveTo(.46f, .29f); path.lineTo(.26f, .50f); path.lineTo(.46f, .71f)
            }
            // The next two are solid silhouettes: at this line weight their detail would clog.
            Glyph.HOME -> { // house with a door cut out
                path.moveTo(.50f, .22f); path.lineTo(.20f, .51f); path.lineTo(.29f, .51f)
                path.lineTo(.29f, .78f); path.lineTo(.44f, .78f); path.lineTo(.44f, .58f)
                path.lineTo(.56f, .58f); path.lineTo(.56f, .78f); path.lineTo(.71f, .78f)
                path.lineTo(.71f, .51f); path.lineTo(.80f, .51f); path.close()
            }
            Glyph.REFRESH -> { // open ring with an arrowhead at its end
                path.addArc(.23f, .23f, .77f, .77f, 0f, 300f)
                path.moveTo(.59f, .10f); path.lineTo(.635f, .266f); path.lineTo(.47f, .31f)
            }
            Glyph.CLEAN -> { // a brush, drawn upright (handle, ferrule, bristles) then tilted
                path.addRect(.43f, .12f, .57f, .42f, Path.Direction.CW)
                path.addRect(.30f, .42f, .70f, .52f, Path.Direction.CW)
                path.addRect(.30f, .60f, .70f, .88f, Path.Direction.CW)
            }
        }
        if (glyph == Glyph.HOME || glyph == Glyph.CLEAN) paint.style = Paint.Style.FILL
        fit.reset()
        fit.setScale(w, w)
        if (glyph == Glyph.CLEAN) fit.postRotate(40f, w / 2, w / 2)
        val k = if (glyph == Glyph.CLEAN) .72f else .85f // the tilted brush is the tallest glyph
        fit.postScale(k, k, w / 2, w / 2)
        path.transform(fit)
        c.drawPath(path, paint)
    }

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
        path.moveTo(x1, y1)
        path.lineTo(x2, y2)
    }
}
