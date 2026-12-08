# MorseFa Android

Native Android application source built with Kotlin and Jetpack Compose.

## Included features (v1.1.0)
- Persian / English interface with RTL/LTR layout direction
- Text-to-Morse and Morse-to-text for Latin, digits, punctuation, and a reversible MorseFa Persian extension alphabet
- Alphabet reference
- Touch telegraph key (tap = dot, hold = dash)
- Starter learning quiz and progress score
- Personal code studio with local persistence, duplicate-code validation, text import, and export/share
- Personal substitution cipher using the user's own codebook
- Experimental microphone-based live Morse decoder
- Signal transmission through generated audio tones, vibration, and camera torch
- Adjustable speed and audio frequency
- Dark / light theme and custom vector launcher icon

## Build APK
1. Install Android Studio and JDK 17.
2. Install Android SDK Platform 35 and the matching build tools.
3. Open this folder in Android Studio and allow Gradle sync to download the Android Gradle Plugin and dependencies.
4. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

The project uses Android Gradle Plugin 8.7.2, Kotlin 2.0.20, Compose BOM 2024.09.03, and minSdk 23.

## Important notes
- This execution environment did not contain Gradle or the Android SDK, so an APK could not be compiled here. See `docs/RELEASE_CHECKLIST.md` for exact local build and device-test steps.
- The Persian extension codes are MorseFa-specific and are not represented as a universal international standard.
- The microphone decoder is experimental. Its simple amplitude threshold and timing reference require calibration and real-device testing.
- The personal cipher is a substitution code, not modern cryptography. Do not use it to protect sensitive information.
- The learning path is a starter curriculum and should be expanded before public release.
- Camera flash output depends on hardware and permission approval.

## ساخت APK بدون کامپیوتر

پوشه `.github/workflows` شامل گردش‌کار GitHub Actions برای ساخت ابری APK است. راهنمای مرحله‌به‌مرحله مخصوص گوشی در فایل `PHONE_BUILD_GUIDE_FA.txt` قرار دارد. خروجی این گردش‌کار APK آزمایشی Debug است.
