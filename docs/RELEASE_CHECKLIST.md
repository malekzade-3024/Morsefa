# Release / APK checklist

This workspace did not contain Android SDK Platform 35, Gradle, or Android build tools, so a signed or debug APK could not be compiled here. The project source is prepared for Android Studio.

1. Install Android Studio and JDK 17.
2. Install Android SDK Platform 35 and the matching Build Tools from SDK Manager.
3. Open the `MorseFa-Android` folder in Android Studio and allow Gradle sync.
4. Build a debug APK using **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Test on a physical Android device: Persian text entry, translator round trips, touch key timing, audio output, flash permission, microphone permission, codebook import/export, dark/light theme, and RTL/LTR layout.
6. Test microphone decoding at several WPM values and in quiet/noisy environments. Tune the decoder's threshold and timing calibration before production.
7. For public release, generate a signed APK or AAB, review the privacy policy, app permissions, accessibility, and Play Console requirements.

Expected debug APK path after a successful local build: `app/build/outputs/apk/debug/app-debug.apk`.
