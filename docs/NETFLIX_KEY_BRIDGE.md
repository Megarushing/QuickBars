# Netflix-button bridge (MJ fork, 2026-12-16)

## Problem
While QuickBarService requests key filtering (`flagRequestFilterKeyEvents`), Android 11 holds every
remote key until the service answers, or 500 ms (`KeyEventDispatcher.ON_KEY_EVENT_TIMEOUT_MILLIS`).
DOWN and UP are released separately. InputDispatcher starts key repeat from the key's original
`eventTime` (`InputDispatcher.cpp` android11: `nextRepeatTime = entry->eventTime + keyRepeatTimeout`,
400 ms, then every 50 ms while no UP is queued). A DOWN released >400 ms late therefore repeats at
once until its UP is released: one press moves 2-4 steps. Measured on the living Shield
(2026-12-12): +4, +4, +3 per real press while QuickBars did not answer; +1 after repair.
Late answers came from a service that stayed bound but silent, and from system_server itself
(`interceptKeyBeforeQueueing took 650 ms` on wake).

## Fix
Keys skip QuickBars unless it needs them:
- `netflixkeybridge/` = tiny app with package `com.netflix.ninja` (the Shields do not use Netflix).
  The Shield's own Netflix-button handler (`NvShieldTech.apk`, `NvNetflix.handleKeyEvent`, key 199)
  sends `com.netflix.ninja.intent.action.NETFLIX_KEY` to that package when it is installed
  (else it opens the Play Store page). The bridge forwards it to QuickBars as
  `dev.trooped.tvquickbars.ACTION_REMOTE_KEY` (signature permission `...permission.REMOTE_KEY`).
- QuickBarService feeds it to its trigger logic as DOWN+UP of key 199 (single/double/close; no hold).
- With the bridge installed and signed with the same key, the service requests key filtering only
  while a bar is open or a key is being captured (`RemoteKeyBridge.wantKeyFilter`). Without the
  bridge nothing changes. QBKEY trace lines: `filter=on|off`, `bridge key=199`.
- The press arrives at the manifest receiver `watchdog/RemoteKeyReceiver`, so Android starts
  QuickBars for it even when the app is not running. Service up: toggle at once. Service down:
  the press is saved (`bridge key=199 service-down saved`) and replayed when the service connects
  (`replay after connect`, max 15 s old). If the service is still down after 2 s, the receiver
  relists it in `enabled_accessibility_services` (`bridge relist done`). Relist needs
  `WRITE_SECURE_SETTINGS`, granted once over adb; without it the press only waits for a normal rebind.

## Install (per Shield)
QuickBars MJ first (it defines the permission), then: `pm uninstall com.netflix.ninja` (living
had the real app), `adb install netflixkeybridge/build/outputs/apk/megajarvis/netflixkeybridge-megajarvis.apk`,
`pm grant dev.trooped.tvquickbars android.permission.WRITE_SECURE_SETTINGS`,
then relist the accessibility service. Check: `dumpsys input` current block `InputFilterEnabled: false`
with no bar open.

## Limits
- Hold gestures on the Netflix button are gone (the Shield sends only the press).
- NvNetflix accepts key 199 only from a device with vid 0955 pid 7217 (`isFriday`), policy 24
  (provisioned + accessory). Test the chain with
  `am broadcast -a com.netflix.ninja.intent.action.NETFLIX_KEY -p com.netflix.ninja -f 0x20`.
- While a bar is open, keys still go through QuickBars (old path).
- The relist cannot clear a service stuck in "Binding": that also needs a force-stop, which only
  the shell or system can do.
- Fake-remote test (uhid vid 0955 pid 7217, consumer usage 0x1b8 -> key 199, 2026-12-16) reached
  WindowManager but did not fire NvNetflix; cause unknown. Only a real remote press is a valid test.
