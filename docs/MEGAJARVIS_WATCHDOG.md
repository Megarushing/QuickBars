# QuickBars MJ watchdog integration

This fork retains the production package `dev.trooped.tvquickbars` and is intended to **replace** the Play Store APK on Megarushing's Shields. Do not install a side-by-side QuickBars build: two accessibility services can register competing key filters.

## Build

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64   # default JDK 25 breaks the build ("25.0.5.1")
./gradlew --no-daemon --offline testDebugUnitTest assembleMegajarvis
```

Output: `app/build/outputs/apk/megajarvis/app-megajarvis.apk`

The `megajarvis` build type produces:

- package: `dev.trooped.tvquickbars`
- label: `QuickBars MJ`
- version suffix: `-mj`
- local signing configuration: `~/.config/quickbars-mj/signing.properties`

Signing material is deliberately excluded from Git. Because its signature differs from the Play Store APK, first migration requires an in-app settings backup, uninstall of the Play build, MJ install, and backup import. Subsequent MJ upgrades use `adb install -r`, with one Shield trap: the bedroom Shield runs with `settings get global force_allow_on_external` = `1`, so Android installs the upgrade onto the adopted SD/USB volume (`/mnt/expand/...`) with an **empty** data folder, even with `--install-location 1`. The internal data is not deleted. Install like this:

```bash
OLD=$(adb shell settings get global force_allow_on_external | tr -d '\r')   # bedroom: 1, living: null
adb shell settings put global force_allow_on_external 0
adb install -r app/build/outputs/apk/megajarvis/app-megajarvis.apk
if [ "$OLD" = null ]; then adb shell settings delete global force_allow_on_external; else adb shell settings put global force_allow_on_external "$OLD"; fi
adb shell dumpsys package dev.trooped.tvquickbars | grep dataDir   # must be /data/user/0/...
```

Status reports `storage=internal|external` (from `ApplicationInfo.storageUuid`); a watchdog that sees `storage=external` runs `pm move-package dev.trooped.tvquickbars internal`. A manifest `installLocation` cannot enforce this: `force_allow_on_external=1` overrides it.

If `dataDir` is under `/mnt/expand`, run `adb shell pm move-package dev.trooped.tvquickbars internal`: the internal data comes back (seen twice on the bedroom Shield, 2026-11-30).

## Protected shell protocol

The exported receiver is guarded by Android's signature-level `android.permission.DUMP`, which ADB shell holds and ordinary third-party apps do not.

Component:

```text
dev.trooped.tvquickbars/dev.trooped.tvquickbars.watchdog.WatchdogReceiver
```

### Status

```bash
adb shell am broadcast --receiver-foreground \
  -a dev.trooped.tvquickbars.action.WATCHDOG_STATUS \
  -n dev.trooped.tvquickbars/dev.trooped.tvquickbars.watchdog.WatchdogReceiver
```

A camera-ready and key-ready device reports at least:

```text
QBWD:v1,...,accessibility=1,trigger_keys=1,key_codes=199,...,ha_service=1,manager=1,connection=connected,configured=1
```

Status never returns the Home Assistant URL or token.

### Recover HA listener

```bash
adb shell am broadcast --receiver-foreground \
  -a dev.trooped.tvquickbars.action.WATCHDOG_RECOVER \
  -n dev.trooped.tvquickbars/dev.trooped.tvquickbars.watchdog.WatchdogReceiver
```

This starts/restarts `HAConnectionService` without opening an activity. Add `--ez persistent true` to also switch the always-on HA connection (and its boot receiver) back on. `QuickBarService.onServiceConnected()` also starts the persistent HA service, allowing Android's accessibility-service recreation to restore camera-event listening after memory-pressure process death.

### Provision and import

`WATCHDOG_CONFIGURE` accepts `ha_url` and `ha_token` extras from trusted ADB shell. `WATCHDOG_IMPORT` accepts a base64-encoded QuickBars backup in `backup_json_b64`. Do not print or persist secret-bearing configure commands in logs.

## Repair policy

`accessibility=0` while the service is listed in `enabled_accessibility_services` means Android 11's AccessibilityManagerService holds the component in its **crashed** or **binding** set. `updateServicesLocked()` skips such a component on every settings change, so writing the same list value back does nothing. Android settings also ignore a write of an unchanged value. Read the set with `dumpsys accessibility | grep -E 'Bound|Binding|Crashed'`.

1. Probe status.
2. If accessibility/key readiness is healthy but HA is disconnected, call `WATCHDOG_RECOVER`; do not rebind accessibility.
3. If `accessibility=0`: **relist**. Write the list without the component, sleep 2 s, write it back with the component. This rebinds the *crashed* case (tested live 2026-11-30).
4. If it is still unbound and `Binding services` lists the component: run `am force-stop dev.trooped.tvquickbars` **while the component is still in the list**, then relist (step 3), then `WATCHDOG_RECOVER` (force-stop also kills the HA service). In AOSP android11-release, only `onHandleForceStop` (which needs the component enabled), a package update or removal, or a user switch clears `mBindingServices`. A reboot does not help when the app fails to start at boot again. Seen on the bedroom Shield 2026-11-30: the process aborted at boot (`failed to attach`, `start timeout`), and the component stayed in `Binding` across relists, force-stops and a reboot; a package update cleared it. Force-stop then relist rebinds a *crashed* component (tested live); against a stuck *binding* component it is source-derived and not yet tested live.
5. Probe again and require both key readiness and `connection=connected` before dispatching camera events.
6. Never foreground QuickBars as recovery. Do not use `pm disable`: the Shield refuses it from shell (`SecurityException: Shell cannot change component state`).

Home Assistant `script.ensure_quickbars_running` implements this ladder; its three adb commands (probe, detached deep repair, final) are generated by `tools/ha-watchdog-build.py`. Change them there, then paste into the script.

The app cannot do steps 3-4 itself: they need shell rights, and the stuck *binding* case is outside anything an app can reach.

`KeyEventDeduplicator` suppresses repeated delivery of the exact same Android `KeyEvent`; it does not hide distinct real key presses.
