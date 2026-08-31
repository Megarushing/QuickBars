# QuickBars MJ watchdog integration

This fork retains the production package `dev.trooped.tvquickbars` and is intended to **replace** the Play Store APK on Megarushing's Shields. Do not install a side-by-side QuickBars build: two accessibility services can register competing key filters.

## Build

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
./gradlew --no-daemon --offline testDebugUnitTest assembleMegajarvis
```

Output: `app/build/outputs/apk/megajarvis/app-megajarvis.apk`

The `megajarvis` build type produces:

- package: `dev.trooped.tvquickbars`
- label: `QuickBars MJ`
- version suffix: `-mj`
- local signing configuration: `~/.config/quickbars-mj/signing.properties`

Signing material is deliberately excluded from Git. Because its signature differs from the Play Store APK, first migration requires an in-app settings backup, uninstall of the Play build, MJ install, and backup import. Subsequent MJ upgrades use `adb install -r`.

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

This starts/restarts `HAConnectionService` without opening an activity. `QuickBarService.onServiceConnected()` also starts the persistent HA service, allowing Android's accessibility-service recreation to restore camera-event listening after memory-pressure process death.

### Provision and import

`WATCHDOG_CONFIGURE` accepts `ha_url` and `ha_token` extras from trusted ADB shell. `WATCHDOG_IMPORT` accepts a base64-encoded QuickBars backup in `backup_json_b64`. Do not print or persist secret-bearing configure commands in logs.

## Repair policy

1. Probe status.
2. If accessibility/key readiness is healthy but HA is disconnected, call `WATCHDOG_RECOVER`; do not rebind accessibility.
3. If accessibility is genuinely unbound/crashed, the external watchdog may perform one bounded package disable/enable and explicit empty→restored accessibility-service-list transition.
4. Probe again and require both key readiness and `connection=connected` before dispatching camera events.
5. Never foreground QuickBars as recovery.

`KeyEventDeduplicator` suppresses repeated delivery of the exact same Android `KeyEvent`; it does not hide distinct real key presses.
