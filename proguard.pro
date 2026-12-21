# Entry points named in AndroidManifest.xml.
-keep class org.omniball.MainActivity
-keep class org.omniball.BallService
-keep class org.omniball.BootReceiver
-dontobfuscate
-dontwarn kotlin.**
-dontwarn org.jetbrains.annotations.**
