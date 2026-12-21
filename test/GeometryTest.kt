package org.omniball

// Plain-JVM self-check, run by build.sh. No test framework: the build has no Gradle.
fun main() {
    // Sizes cycle and an unknown stored value falls back to the first one.
    check(nextSize(44) == 52 && nextSize(52) == 64 && nextSize(64) == 44)
    check(nextSize(7) == 44)

    // The EPD106 in portrait, largest ball: 984 px usable, 85 px ball, 395 px four-button dock.
    // The dock goes below a high ball and above a low one, and stays on screen.
    check(dockTop(100, 85, 395, 11, 984) == 100 + 85 + 11)
    check(dockTop(800, 85, 395, 11, 984) == 800 - 11 - 395)
    for (top in 0..984 - 85) {
        val y = dockTop(top, 85, 395, 11, 984)
        check(y >= 0 && y + 395 <= 984) { "dock off screen for ball at $top" }
    }
    println("GeometryTest OK")
}
