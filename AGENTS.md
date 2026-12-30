# Zeno Notes (Kotlin) Agent Rules

## Native Kotlin + Jetpack Compose Only
- Keep this project 100% native Android (Kotlin + Jetpack Compose + Material 3). Never add WebView, Capacitor, npm, HTML, or CSS workarounds.
- Follow `DESIGN.md` for visual styling, paper tones, spacing, and light/dark themes.

## Always-On Medium Phone Verification After Edits
After finishing any code, UI, or config edit, **never stop after editing files**:
1. Build and install via Gradle (`.\gradlew.bat installDebug`) and launch the app on the running **Medium Phone** (`Medium_Phone`) emulator in Android Studio using `adb`.
2. **Verify the target app is in the foreground before any UI input:** Before running `adb shell input` (taps, swipes, typing, or `keyevent`), confirm `com.example.zenonotes` is the active focused window (e.g., via `adb shell dumpsys window | Select-String "mCurrentFocus"` or `adb shell dumpsys activity activities | Select-String "mResumedActivity"`). If another app or the launcher is in the foreground, bring `com.example.zenonotes/.MainActivity` to the front first instead of tapping blindly. Re-verify focus after `BACK` (`keyevent 4`) or multi-step scripts so extra back presses never exit to the launcher and open unrelated apps (such as Calendar).
3. **Visually inspect** the live screen/screenshots for overlap, clipping, or broken layout in **both dark mode and light mode**.
4. **Interact with the changed feature** on the emulator (taps, typing, keyboard open/close, scrolling, drag/reorder, back navigation) to confirm smooth native behavior.
5. **Check `adb logcat`** for crashes, exceptions, or Compose runtime errors.
6. If the Medium Phone emulator is not running or unreachable, **stop and tell the user** instead of skipping verification.

## Always-On Git Commit & Push After Changes
After tests and Medium Phone verification pass:
- Run unit tests (`.\gradlew.bat testDebugUnitTest`) if present and inspect `git status` / `git diff`.
- Never stage or commit secrets, API keys, keystores (`*.jks`, `*.keystore`), `google-services.json`, `local.properties`, or build artifacts.
- Stage relevant changes, commit with a clear descriptive message, and if on `main`, push to `origin` (`main`) so GitHub stays up to date automatically. (If on a temporary test branch, commit locally and wait before pushing/merging.)
- Report the commit hash and push status in the final summary. If a push fails (auth or remote error), report the exact error clearly instead of force-pushing.

## UI & Data Invariants
- Use native Compose edge-to-edge `imePadding()` / `WindowInsets` for smooth keyboard open/close animations with zero layout jumps.
- Use Compose `BackHandler` for layered back navigation (close popovers, dialogs, selection mode, or editor before exiting).
- If Firestore is added later, respect `firestore.rules`: keep `'system'` theme local and sync only resolved `'light'` or `'dark'` to Firestore.
