# android-google-quick-share-disabler

Google Play services keeps switching the Quick Share card in Android's share sheet back on, and offers no setting that stays off. This small app keeps the card away, without root. Use it when you switch Quick Share off and it comes back after a reboot, a Play services update or an account change.

Over USB debugging the app gets permission to change the phone's secure settings, and USB debugging gives a computer wide control over the phone, so switch it on only for this and off again afterwards. The app has that permission, so make sure your copy is genuine: every release is built on GitHub, and `gh attestation verify quick-share-keeper.apk --repo CHerSun/android-google-quick-share-disabler` proves that a file came from there.

To get the card back: `adb shell pm uninstall local.quicksharekeeper`. Google Play services brings the card back the next time it starts.

## How to use

**With an AI agent.** Copy [docs/agent-install.md](docs/agent-install.md) into any agent that can run shell commands. It installs `adb` if needed and tells you what to do on the phone.

**By hand.**

1. Install [`adb`](https://developer.android.com/tools/releases/platform-tools) and switch on USB debugging in the phone's Developer options.
2. Download `quick-share-keeper.apk` from the [latest release](https://github.com/CHerSun/android-google-quick-share-disabler/releases/latest).
3. Run:

   ```console
   adb install -r quick-share-keeper.apk
   adb shell pm grant local.quicksharekeeper android.permission.WRITE_SECURE_SETTINGS
   adb shell am broadcast --include-stopped-packages -n local.quicksharekeeper/.Events -a local.quicksharekeeper.START
   adb shell dumpsys deviceidle whitelist +local.quicksharekeeper
   ```

4. Check:

   ```console
   adb shell settings get secure nearby_sharing_component     # ends in nearby.sharing.DisabledByUser
   adb shell pidof local.quicksharekeeper                     # a number
   ```

   If `pidof` prints nothing, the phone stops the app from running in the background, and that has to be allowed by hand: in the phone's settings, find **Quick Share card fix** under **App launch**, **Auto-start** or **Background activity** (usually in Settings → Battery) and switch everything on for it. Then run the broadcast from step 3 again and repeat the check.
