#!/usr/bin/env bash
set -u

for _ in $(seq 1 12); do
    focus="$(adb shell dumpsys window 2>/dev/null | grep -m 1 mCurrentFocus || true)"
    case "$focus" in
        *"Application Not Responding: com.android.systemui"*)
            adb shell input keyevent KEYCODE_DPAD_DOWN
            sleep 2
            adb shell input keyevent KEYCODE_ENTER
            sleep 5
            ;;
        *)
            sleep 5
            ;;
    esac
done
