package org.bolaflotante

// Plain-JVM self-check, run by build.sh. No test framework: the build has no Gradle.
fun main() {
    // Sizes cycle and an unknown stored value falls back to the first one.
    check(nextSize(44) == 52 && nextSize(52) == 64 && nextSize(64) == 44)
    check(nextSize(7) == 44)

    // 960 px tall: the dock (245 px) goes below a high ball and above a low one, on screen.
    check(dockTop(100, 69, 245, 11, 960) == 100 + 69 + 11)
    check(dockTop(800, 69, 245, 11, 960) == 800 - 11 - 245)
    for (top in 0..960 - 69) {
        val y = dockTop(top, 69, 245, 11, 960)
        check(y >= 0 && y + 245 <= 960) { "dock off screen for ball at $top" }
    }
    println("GeometryTest OK")
}
