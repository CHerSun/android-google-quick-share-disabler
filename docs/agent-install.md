# Agent runbook: keep the Quick Share card out of the share sheet (Android)

You are helping someone keep Google's Quick Share card out of their Android phone's share sheet. This runbook has everything you need. Work through the phases in order and keep the checks in them. The only prerequisite on the computer is `adb`. One small app is installed on the phone.

Everything comes from one project. Links you will use:

| What | Link |
| --- | --- |
| The app, latest release | `https://github.com/CHerSun/android-google-quick-share-disabler/releases/latest/download/quick-share-keeper.apk` |
| The latest release, as GitHub describes it | `https://api.github.com/repos/CHerSun/android-google-quick-share-disabler/releases/latest` |
| Project page | `https://github.com/CHerSun/android-google-quick-share-disabler` |

Commands are written for a POSIX shell: Linux, macOS, Git Bash on Windows. PowerShell equivalents are given where they differ.

## Background

Google Play services keeps switching the Quick Share card back on. After every reboot, every Play services update and every Google account change it overwrites the Android setting that hides the card, so turning the card off once with `adb shell settings put` does not last.

`quick-share-keeper.apk` is a small Android app (a few KB) with no screen, no icon and no network permission. In the phone's app list it is called "Quick Share card fix". It puts the setting back each time it was overwritten, in the background, and starts again by itself after a reboot. It is installed once over USB debugging and holds one permission, `WRITE_SECURE_SETTINGS`, which lets it write that setting. It changes nothing else on the phone.

USB debugging gives this computer wide control over the phone. Switching it on is the user's decision.

## Rules

1. **It is the user's own phone.** If it turns out not to be, or an employer manages it, stop.
2. **Install only this app, from the links above, and only after the user agreed** to the app, its permission and its place on the phone's battery whitelist.
3. **Stay on this path.** No root, no unlocked bootloader, no other app installed on the phone. If this method fails, stop and report. Do not improvise another way around the phone's protections.
4. **Report what actually happened.** Say what the checks in phase 6 printed. Never claim success without them.

## Phase 1: get `adb` onto this computer

```sh
adb version
```

If that works, go on to phase 2. Otherwise install it, with the user's agreement, using what the computer already has:

| System | Command |
| --- | --- |
| Windows | `winget install --id Google.PlatformTools --accept-source-agreements --accept-package-agreements` |
| Windows with Scoop | `scoop install adb` |
| macOS with Homebrew | `brew install --cask android-platform-tools` |
| Debian or Ubuntu | `sudo apt install adb` |
| Fedora | `sudo dnf install adb` |
| Arch | `sudo pacman -S android-tools` |
| any system, by hand | download the *SDK Platform-Tools* zip from `https://developer.android.com/tools/releases/platform-tools` and unpack it. `adb` is inside. |

Then run `adb version` again. On Windows the current shell may not see the new install yet. Look for `adb.exe` under `%LOCALAPPDATA%\Microsoft\WinGet\Links` after winget, or under `%USERPROFILE%\scoop\shims` after Scoop, and use the full path. From here on, `adb` means whatever works on this computer.

## Phase 2: download the app and check it

Use a new directory, so that nothing gets overwritten. In PowerShell, `Invoke-WebRequest <url> -OutFile quick-share-keeper.apk` does the download.

```sh
mkdir -p quick-share-keeper
cd quick-share-keeper
curl -fL -o quick-share-keeper.apk https://github.com/CHerSun/android-google-quick-share-disabler/releases/latest/download/quick-share-keeper.apk
```

Check that the file is identical to the one on GitHub. If the GitHub CLI is installed, this confirms that it was built by the project's release workflow:

```sh
gh attestation verify quick-share-keeper.apk --repo CHerSun/android-google-quick-share-disabler
```

Do not install the GitHub CLI just for this. Without it, compare the file's SHA-256 with the one GitHub lists for the release asset. They have to match:

```sh
curl -fsSL https://api.github.com/repos/CHerSun/android-google-quick-share-disabler/releases/latest | grep '"digest"'
sha256sum quick-share-keeper.apk        # macOS without sha256sum: shasum -a 256 quick-share-keeper.apk
```

In PowerShell, `Get-FileHash quick-share-keeper.apk -Algorithm SHA256` gives the file's hash.

If they differ, delete the file and stop. Do not use it and do not look for the app somewhere else.

To tell the user which version this is:

```sh
curl -fsSL https://api.github.com/repos/CHerSun/android-google-quick-share-disabler/releases/latest | grep '"tag_name"'
```

## Phase 3: prepare the phone

Send this to the user, in your own words if you prefer:

> 1. Connect the phone to this computer with the USB cable.
> 2. On the phone, open **Settings → About phone** and tap **Build number** seven times, until it says you are a developer.
> 3. Go back one screen and open **Developer options**. It is often under **Settings → System**, on some phones under **Additional settings**. Switch on **USB debugging**.
> 4. The phone will ask **Allow USB debugging?**. Tick **Always allow from this computer** and tap **Allow**.
> 5. Leave the phone unlocked and tell me when this is done.

Menu names differ between brands. If the user cannot find it, look up "<brand> enable USB debugging".

Then check:

```sh
adb devices
```

The phone must be listed with the state `device`:

```
List of devices attached
SERIAL	device
```

- `unauthorized`: the prompt on the phone was not answered. Ask the user to do step 4 again.
- `offline`, or nothing listed: another cable or USB port usually helps, and the cable must be a data cable. On Windows, the phone's maker may require its USB driver. On Linux, `no permissions` means the current user may not use the USB device. Installing `adb` from the distribution's package brings the needed rules.
- More than one device: add `-s SERIAL` to every `adb` command from here on.

Now collect a few facts, for the checks below and for the report:

```sh
adb shell getprop ro.build.version.release     # the Android version; 7.0 or newer is needed
adb shell getprop ro.product.manufacturer      # for looking up menu names in phase 5
adb shell id                                   # should say uid=2000(shell)
adb shell settings get secure nearby_sharing_component
```

The last command shows the setting that decides about the card. If it prints `null`, or a value that does not end in `nearby.sharing.main.MainActivity`, this phone may decide about the card in another way. Say so to the user before you go on.

## Phase 4: install and start the app

Tell the user what happens now, and wait for a yes: the app "Quick Share card fix" is installed, it gets the permission to change secure settings, it is put on the battery whitelist, and it starts at once.

```sh
adb install -r quick-share-keeper.apk                              # Success
adb shell pm grant local.quicksharekeeper android.permission.WRITE_SECURE_SETTINGS
adb shell am broadcast --include-stopped-packages -n local.quicksharekeeper/.Events -a local.quicksharekeeper.START
adb shell dumpsys deviceidle whitelist +local.quicksharekeeper
adb shell pidof local.quicksharekeeper                             # a number: the app is running
```

`pidof` can print nothing for a second or two. Run it again after a few seconds before you decide.

- A number: go on to phase 6.
- Nothing: the phone stops the app from starting in the background. Phase 5.

## Phase 5: let the app run in the background

This cannot be done over adb. The user has to allow it once in the phone's settings. Send this to the user, in your own words if you prefer:

> 1. On the phone, find the settings that decide how apps may start in the background. They are often called **App launch**, **Auto-start** or **Background activity**, usually under **Settings → Battery** or in the maker's own system manager app.
> 2. Find **Quick Share card fix** there and switch on everything for it: auto-launch, associated launch and background activity.
> 3. Leave the phone unlocked and tell me when this is done.

Menu names differ between brands. If the user cannot find it, look up "<brand> allow app auto-start and background activity". Then start the app again and check:

```sh
adb shell am broadcast --include-stopped-packages -n local.quicksharekeeper/.Events -a local.quicksharekeeper.START
adb shell pidof local.quicksharekeeper                             # a number now
```

- A number: go on to phase 6.
- Still nothing: this phone keeps the app from running, so the card will come back. Stop here and report.

## Phase 6: check

```sh
adb shell settings get secure nearby_sharing_component             # com.google.android.gms/com.google.android.gms.nearby.sharing.DisabledByUser
adb shell pidof local.quicksharekeeper                             # a number
```

Now do what Play services does, and see whether the app undoes it:

```sh
adb shell settings put secure nearby_sharing_component com.google.android.gms/com.google.android.gms.nearby.sharing.main.MainActivity
```

After a few seconds, 15 at most, `settings get` must print the `DisabledByUser` value again. Then the same with the app killed, which is what happens when the phone frees memory:

```sh
adb shell am kill local.quicksharekeeper
adb shell settings put secure nearby_sharing_component com.google.android.gms/com.google.android.gms.nearby.sharing.main.MainActivity
adb shell cmd jobscheduler run -f local.quicksharekeeper 1
adb shell settings get secure nearby_sharing_component             # the DisabledByUser value again, after a few seconds
adb shell pidof local.quicksharekeeper                             # a number again: the job restarted the app
```

The app writes what it does to the log, which helps if a check fails: `adb logcat -d -s QuickShareKeeper`.

- Everything as expected: the app works on this phone. Phase 7.
- A value is not restored: report which of the two checks failed, with the log.

## Phase 7: report

Tell the user:

- that "Quick Share card fix" is installed and running, and starts again by itself after every reboot;
- that the card can still show for up to about 15 minutes when the phone has killed the app, until its next regular check;
- to switch USB debugging off again in Developer options, and to revoke this computer's authorization there if they don't plan to use adb again;
- how to undo it: `adb shell pm uninstall local.quicksharekeeper`.

## When something goes wrong

| What you see | What to do |
| --- | --- |
| `adb: more than one device/emulator` | Several devices are attached. Use `-s SERIAL`. |
| The phone shows as `offline` or `unauthorized`, or not at all | See phase 3. |
| `adb install` ends with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Another build of the app is on the phone, signed with a different key. Remove it with `adb shell pm uninstall local.quicksharekeeper` and start again at the install. The user has to allow the background run again, as in phase 5. |
| `adb install` ends with `INSTALL_FAILED_OLDER_SDK` | The phone's Android is older than 7.0. The app cannot be installed there. |
| `adb install` ends with `INSTALL_FAILED_USER_RESTRICTED`, or the phone asks for a confirmation | The phone wants the user's permission to install over USB: answer the prompt, or switch on installing over USB in Developer options. Then run the install again. |
| `pm grant` ends with an error | This phone does not let adb grant the permission. Stop and report; the app cannot work without it. |
| `pidof` prints nothing | See phase 5. |
| A value is not restored in phase 6 | Report which check failed, with `adb logcat -d -s QuickShareKeeper`. |
