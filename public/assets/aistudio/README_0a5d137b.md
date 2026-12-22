# ITACHI AI Android (starter project)

This is a newly-created Android implementation, not a direct conversion of the Windows EXE. The supplied EXE/Decompiler ZIP contains a Windows x64 installer and Windows runtime payload; it does not contain an Android project or complete portable source for the original app.

## Features in this starter
- Dark ITACHI-inspired chat UI with red accents
- Gemini API text chat (Gemini 2.0 Flash endpoint)
- Android speech recognition input
- Local API-key entry (key is not hardcoded into the APK)

## Build on Windows
1. Install Android Studio (with Android SDK Platform 35) and JDK 17.
2. Open this folder in Android Studio and allow Gradle sync.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Android Studio creates the APK under `app/build/outputs/apk/debug/`.

## Important limitations
- This is a fresh Android starter, not a pixel-perfect clone of the Windows UI. The provided decompiler ZIP contains only installer source (`Setup.cs`, `Window.cs`) plus a Windows application payload, not the app's original source project.
- Voice input uses Android's installed speech-recognition service. Text-to-speech initialization is included but response auto-speaking is not yet wired.
- API key is stored locally in app preferences for testing. For a public release, use a secure backend proxy; never ship a shared API key in an APK.
- Verify the Gemini model/API availability for your Google AI project before production use.
