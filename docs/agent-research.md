# Agent runbook: re-derive the workaround from scratch

Use this when the card comes back on a phone or an Android version, or when the app has to be rebuilt from nothing. It records what the workaround is made of, how each piece of it can be established again, and its limits. Dead ends are listed only so that they are not repeated.

## Part 1: what the workaround is made of

### The setting

The share sheet draws the Quick Share card when the component named in `Settings.Secure.nearby_sharing_component` exists and resolves. Pointing the setting at a class that does not exist removes the card:

```sh
adb shell settings put secure nearby_sharing_component com.google.android.gms/com.google.android.gms.nearby.sharing.DisabledByUser
```

Google Play services (read in the 26.48.32 build) rewrites the setting to `com.google.android.gms/com.google.android.gms.nearby.sharing.main.MainActivity` every time its Nearby Sharing service starts: after every boot, every Play services update and every Google account change. Observed: 10 seconds after a reboot the setting was already rewritten.

### What adb cannot do

Nothing that adb is allowed to do on Android 17 stops that write. All checked on a real Android 17 phone:

| Lever | Result |
| --- | --- |
| `pm set-user-restriction --user 0 no_bluetooth_sharing 1`, the only switch that makes Play services disable Quick Share by itself | Refused: `You need MANAGE_USERS permission to: setUserRestriction` |
| Switching off a single component of another package | `Shell cannot change component state`. Android 17's `PackageManagerService.setEnabledSettings` lets shell switch only whole packages, only between `ENABLED` and `DISABLED_USER`, and only for packages that are not test-only targets |
| An app-op for writing secure settings | There is none |

So adb can do one thing: write the wanted value again after every rewrite. That is the app's whole job.

### The app

A few KB, no activity, no icon, no network permission. In the phone's app list it is "Quick Share card fix". It holds `WRITE_SECURE_SETTINGS`, granted over adb with `pm grant`, and `RECEIVE_BOOT_COMPLETED`, without which its periodic job could not be persisted.

| File | What it does |
| --- | --- |
| `Fix.java` | The setting, the wanted value, the write. Skipped until the first unlock after a boot, because secure settings cannot be written before it. Play services waits for the unlock as well. |
| `Watch.java`, `WatchService.java` | A `ContentObserver` undoes every rewrite, for as long as the process is not frozen. A plain started service with no notification keeps the process out of the "cached" state, where it would be frozen and the observer would never fire. |
| `Jobs.java`, `FixJob.java` | Safety net for when no process is alive: one persisted job about every 15 minutes, plus one-shot checks 20 seconds, 2, 5, 10, 15, 25, 40 and 60 minutes after a boot or a Play services update. A job also starts the service again. |
| `Events.java` | Runs on boot and whenever Play services is added or updated. Two hooks help testing: `local.quicksharekeeper.START` starts the app at once, `local.quicksharekeeper.BURST` runs what a boot runs, without a reboot. |

### The toolchain

| Tool | Used for | Pinned how |
| --- | --- | --- |
| A JDK | `javac --release 8`, `jar`, `keytool`; it also runs D8 and apksigner | Not pinned. CI builds with JDK 27 |
| build-tools 35.0.0: `aapt2`, D8, `zipalign`, `apksigner` | The APK skeleton with the binary manifest, the dex, the alignment, the signature | The workflow downloads the package and checks the checksum Google publishes |
| platform 35: `android.jar` | Compiling and D8 run against it | Same |

No Gradle. `./build.sh` runs the steps by hand: `aapt2 link`, `javac`, `D8`, add `classes.dex`, `zipalign`, `apksigner sign`.

## Part 2: the procedure

Follow the steps in order. Each one ends with something you can check. Everything here was done on a real Android 17 phone, over USB debugging.

### 1. Find the setting that decides about the card

Search the secure settings for what stands behind the card:

```sh
adb shell settings list secure | grep -i nearby
```

`nearby_sharing_component` names `com.google.android.gms/com.google.android.gms.nearby.sharing.main.MainActivity` while the card is shown. Put the value from Part 1 and open the share sheet: the card must be gone.

If a newer Android decides about the card in another way, compare the secure and the global settings with the card shown and hidden, and read the share sheet's package for the setting it reads.

### 2. Show that the change does not last

Put the value from Part 1, reboot, unlock the phone and read the setting again: it is back to `MainActivity`. The same happens after a Play services update and after a Google account change.

The value names the package that writes it. To find the code, pull that package's APK, search it for the setting's name, and read where else the writer is called from. Obfuscated names differ in every build.

```sh
adb shell pm path com.google.android.gms
```

### 3. Rule out what adb can do

Try the three levers in Part 1, one at a time, and keep the refusal each one gets. They are what makes an app necessary.

### 4. Build and install the app

Build with `ANDROID_HOME=<sdk> ./build.sh`. Install and check as in [agent-install.md](agent-install.md).

Phones that stop apps from starting in the background keep this one dead until the user allows it in their settings (phase 5 there). Until then `adb shell dumpsys activity broadcasts` shows the start signal as skipped.

### 5. Test the paths on the phone

| Path | Test | Observed |
| --- | --- | --- |
| Boot | Reboot and unlock the phone. | `BOOT_COMPLETED` delivered 32 s after boot; value restored 2 ms later |
| App alive | Put the `MainActivity` value while the app runs. | Undone after 10 s: the phone delays notifications to background apps |
| No process | `am kill` the app, put the `MainActivity` value, `cmd jobscheduler run -f local.quicksharekeeper 1`. | Restored by the job, which also brought the service back |
| The schedule | Send `BURST`, then read `adb shell dumpsys jobscheduler`. | The periodic job persisted across the reboot; the 20 s check ran by itself |

A Play services update was not observed with the app installed. It takes the same path as a boot: `PACKAGE_REPLACED`.

`adb logcat -s QuickShareKeeper` shows every write the app makes.

### 6. Record what you learned

Update this file if the mechanism is not the one described here. A release is made by pushing a `v<version>` tag.

## Part 3: limits

- **Only user 0**, the main user.
- **It depends on the phone letting the app run in the background.** If the phone's power manager is reset or its app data is cleared, the user may have to allow it again.
- **Worst case, with the process dead, the card can show for up to about 15 minutes** after a rewrite.
- **What would make it stop working:** the share sheet no longer reads this setting, or Play services starts writing another one. Then start again at step 1 of the procedure.
