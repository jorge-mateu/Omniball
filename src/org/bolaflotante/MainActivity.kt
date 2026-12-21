package org.bolaflotante

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings

/**
 * Launcher entry: asks for the overlay permission if missing, otherwise starts the ball.
 * Opening it while the ball is already showing steps to the next ball size.
 */
class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, BallService::class.java).putExtra(EXTRA_RESIZE, true))
        } else {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        }
        finish()
    }
}
