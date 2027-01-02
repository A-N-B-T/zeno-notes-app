# Zeno Notes (Kotlin) Agent Rules

## Native Kotlin + Jetpack Compose Only
- Keep this project 100% native Android (Kotlin + Jetpack Compose + Material 3). Never add WebView, Capacitor, npm, HTML, or CSS workarounds.
- Follow `DESIGN.md` for visual styling, paper tones, spacing, and light/dark themes.

## Serialize Concurrent Device & VM Tests Across Conversations
Before installing APKs, launching apps, running instrumented tests, or sending UI input to any physical phone, Android emulator, or VM:
1. **Check for an active test run from another conversation first:**
   - Inspect the shared lock directory (`$env:TEMP\antigravity-device-locks\<device-serial>.lock`, e.g., `emulator-5554.lock` or the target phone/VM identifier).
   - Also check for active `adb` / Gradle install or test processes targeting that device/VM (and, when available, `ConversationService/ListConversations` for another `RUN_STATE_RUNNING` conversation actively testing on the same device/VM).
2. **Wait instead of colliding:** If another conversation is currently running tests on the target phone, emulator, or VM, **wait for it to finish** (poll cleanly until the lock is released and the other run completes) before continuing the current conversation's test. Never interrupt, force-stop, overwrite APKs, or send overlapping `adb shell input` commands while another conversation's test is in progress.
3. **Acquire and always release the lock:** Once free (or if an existing lockfile is stale — e.g., >10 minutes old with no active test/install process and its owner conversation is idle), create the lockfile atomically with the current conversation ID, target serial/VM, and timestamp before starting device/VM tests, and **always delete the lockfile** immediately when finished (including on failure/error via `try / finally`).

## Always-On Medium Phone Verification After Edits
After finishing any code, UI, or config edit, **never stop after editing files**:
1. First follow **Serialize Concurrent Device & VM Tests Across Conversations** above (wait if another conversation is testing on the target device/VM, then acquire the device lock for the verification run and release it when done).
2. Build and install via Gradle (`.\gradlew.bat installDebug`) and launch the app on the running **Medium Phone** (`Medium_Phone`) emulator in Android Studio using `adb`.
3. **Verify the target app is in the foreground before any UI input:** Before running `adb shell input` (taps, swipes, typing, or `keyevent`), confirm `com.example.zenonotes` is the active focused window (e.g., via `adb shell dumpsys window | Select-String "mCurrentFocus"` or `adb shell dumpsys activity activities | Select-String "mResumedActivity"`). If another app or the launcher is in the foreground, bring `com.example.zenonotes/.MainActivity` to the front first instead of tapping blindly. Re-verify focus after `BACK` (`keyevent 4`) or multi-step scripts so extra back presses never exit to the launcher and open unrelated apps (such as Calendar).
4. **Visually inspect** the live screen/screenshots for overlap, clipping, or broken layout in **both dark mode and light mode**.
5. **Interact with the changed feature** on the emulator (taps, typing, keyboard open/close, scrolling, drag/reorder, back navigation) to confirm smooth native behavior.
6. **Check `adb logcat`** for crashes, exceptions, or Compose runtime errors.
7. If the Medium Phone emulator is not running or unreachable, **stop and tell the user** instead of skipping verification.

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
