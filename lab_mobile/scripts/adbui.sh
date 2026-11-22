# Tiện ích điều khiển emulator khi demo/kiểm thử: source scripts/adbui.sh
export MSYS_NO_PATHCONV=1
A=/d/Android/Sdk/platform-tools/adb.exe
S=/d/lab_mobile/docs/screenshots
shot() { $A emu screenrecord screenshot "D:/lab_mobile/docs/screenshots/$1.png" >/dev/null; }
tap() { $A shell input tap "$1" "$2"; sleep "${3:-1.5}"; }
ui() { $A shell uiautomator dump /sdcard/ui.xml >/dev/null; $A shell cat /sdcard/ui.xml | tr '>' '\n' | grep -o 'text="[^"]*" resource-id="[^"]*".*bounds="[^"]*"' | sed -E 's/class=.*(bounds)/\1/' | grep -E 'petcare:id|text="[^"]+"'; }
