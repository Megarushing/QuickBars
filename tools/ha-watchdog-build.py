"""Builds the 3 adb commands of script.ensure_quickbars_running. RID/ACTIVE are Jinja in HA."""
import json, sys

COMMON = ("P=dev.trooped.tvquickbars; S=$P/$P.services.QuickBarService; K=enabled_accessibility_services; "
          "RCV=$P/$P.watchdog.WatchdogReceiver; A=$P.action.WATCHDOG_; ")
STATUS = ("status(){ am broadcast --receiver-foreground -a ${A}STATUS -n $RCV 2>/dev/null "
          "| sed -n 's/.*data=\"\\([^\"]*\\)\".*/\\1/p' | tail -1; }; "
          "ready(){ printf '%s' \"$1\" | grep -q '^QBWD:v1,' && printf '%s' \"$1\" | grep -q 'accessibility=1' "
          "&& printf '%s' \"$1\" | grep -q 'connection=connected' "
          "&& printf '%s' \"$1\" | grep -Eq 'key_codes=([^,]*[|:])?199([^0-9]|$)'; }; ")

def probe(rid, active):
    return (COMMON + f"ACTIVE={active}; RID={rid}; " + STATUS +
        "if [ \"$ACTIVE\" != 1 ]; then echo \"QUICKBARS:$RID:SKIPPED:inactive\"; exit 0; fi; "
        "ST=$(status); R=none; "
        "if ! printf '%s' \"$ST\" | grep -q '^QBWD:v1,'; then echo \"QUICKBARS:$RID:NOT_READY:deep=1,repaired=none,status=no_watchdog\"; exit 0; fi; "
        "if printf '%s' \"$ST\" | grep -q 'accessibility=0'; then O=$(settings get secure $K); [ \"$O\" = null ] && O=''; "
        "B=$(printf '%s' \"$O\" | tr ':' '\\n' | grep -vxF \"$S\" | tr '\\n' ':' | sed 's/:*$//'); "
        "settings put secure $K \"$B\"; sleep 2; settings put secure $K \"${B:+$B:}$S\"; "
        "settings put secure accessibility_enabled 1; sleep 2; ST=$(status); R=relist; fi; "
        "if printf '%s' \"$ST\" | grep -q 'accessibility=1' && ! ready \"$ST\"; then "
        "am broadcast --receiver-foreground -a ${A}RECOVER -n $RCV >/dev/null 2>&1; sleep 2; ST=$(status); R=\"$R+recover\"; fi; "
        "DEEP=0; printf '%s' \"$ST\" | grep -q 'storage=external' && DEEP=1; ready \"$ST\" || DEEP=1; "
        "RES=NOT_READY; ready \"$ST\" && [ $DEEP = 0 ] && RES=READY; "
        "echo \"QUICKBARS:$RID:$RES:deep=$DEEP,repaired=$R,status=$ST\"")

# Runs detached (nohup) so it is not cut by AndroidTV ADB's 9 s read timeout. No single quotes inside.
INNER = (COMMON +
    "st(){ am broadcast --receiver-foreground -a ${A}STATUS -n $RCV 2>/dev/null; }; "
    "bound(){ dumpsys accessibility | grep \"Bound services\" | grep -q label=QuickBars; }; "
    "st | grep -q storage=external && pm move-package $P internal; "
    "O=$(settings get secure $K); [ \"$O\" = null ] && O=; "
    "B=$(printf %s \"$O\" | tr : \"\\n\" | grep -vxF \"$S\" | tr \"\\n\" : | sed \"s/:*\\$//\"); "
    "if ! bound; then settings put secure $K \"${B:+$B:}$S\"; sleep 1; am force-stop $P; sleep 2; "
    "for i in 1 2; do bound && break; settings put secure $K \"$B\"; sleep 2; settings put secure $K \"${B:+$B:}$S\"; "
    "settings put secure accessibility_enabled 1; sleep 4; done; fi; "
    "am broadcast --receiver-foreground -a ${A}RECOVER -n $RCV >/dev/null 2>&1")

def deep(rid):
    return f"nohup sh -c '{INNER}' >/dev/null 2>&1 & echo QUICKBARS:{rid}:DEEP_STARTED"

def final(rid):
    return (COMMON + f"RID={rid}; " + STATUS +
        "ST=$(status); RES=NOT_READY; ready \"$ST\" && ! printf '%s' \"$ST\" | grep -q 'storage=external' && RES=READY; "
        "echo \"QUICKBARS:$RID:$RES:deep=done,status=$ST\"")

if __name__ == "__main__":
    which, rid, active = sys.argv[1], sys.argv[2], (sys.argv[3] if len(sys.argv) > 3 else "1")
    print({"probe": lambda: probe(rid, active), "deep": lambda: deep(rid), "final": lambda: final(rid)}[which]())
