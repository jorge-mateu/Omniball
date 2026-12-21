package org.bolaflotante

// Pure layout arithmetic, free of Android types so test/GeometryTest.kt runs on a plain JVM.

/** Circle diameters the user can step through, in dp. */
internal val SIZES_DP = listOf(44, 52, 64)

internal fun nextSize(current: Int): Int = SIZES_DP[(SIZES_DP.indexOf(current) + 1) % SIZES_DP.size]

/** Top of the dock: below a ball in the upper half of the screen, above one in the lower half. */
internal fun dockTop(ballTop: Int, ballSize: Int, dockHeight: Int, gap: Int, screenH: Int): Int =
    if (ballTop + ballSize / 2 > screenH / 2) ballTop - gap - dockHeight else ballTop + ballSize + gap
