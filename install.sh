#!/bin/sh
# Installs or removes LapinouMod on a Fire TV over the home network (macOS and Linux).
#   sh install.sh [IP address] [--uninstall]
here=$(cd "$(dirname "$0")" && pwd)
package=local.lapinoumod
service=$package/$package.ModService
ip= uninstall=
for arg in "$@"; do
    case $arg in --uninstall) uninstall=1 ;; *) ip=$arg ;; esac
done

fail() { printf '\n%s\n' "$1" >&2; exit 1; }
tv() { "$adb" -s "$device" shell "$1" </dev/null | tr -d '\r'; }
other_services() {
    tv 'settings get secure enabled_accessibility_services' | tr ':' '\n' | grep -v -e '^null$' -e '^$' -e "^$package/" | paste -s -d : -
}

adb=${ADB:-$(command -v adb)}
[ -n "$adb" ] || fail "This needs Google's adb tool. On a Mac: brew install android-platform-tools. On Debian or Ubuntu: sudo apt install adb."

if [ -z "$ip" ]; then
    printf 'IP address of the Fire TV (Settings > My Fire TV > About > Network): '
    read -r ip
fi
echo "$ip" | grep -Eq '^([0-9]{1,3}\.){3}[0-9]{1,3}$' || fail "'$ip' is not an IP address."
device=$ip:5555
echo "Connecting to $ip. If the TV asks to allow USB debugging, choose Always allow."
state= tries=0
while [ "$state" != device ] && [ $tries -lt 30 ]; do
    [ "$state" = unauthorized ] || "$adb" connect "$device" >/dev/null 2>&1
    state=$("$adb" devices | tr -d '\r' | awk -v d="$device" '$1 == d { print $2 }')
    [ "$state" = device ] || sleep 2
    tries=$((tries + 1))
done
[ "$state" != unauthorized ] || fail 'The TV did not allow the connection. Run this again and accept the message on the TV.'
[ "$state" = device ] || fail "Could not reach $ip. Check that the TV is awake, ADB Debugging is on, and both are on the same network."

others=$(other_services)
if [ -n "$uninstall" ]; then
    if [ -n "$others" ]; then
        tv "settings put secure enabled_accessibility_services '$others'"
    else
        tv 'settings delete secure enabled_accessibility_services' >/dev/null
        tv 'settings put secure accessibility_enabled 0'
    fi
    "$adb" -s "$device" uninstall $package
    "$adb" disconnect "$device" >/dev/null
    echo 'LapinouMod is removed. The Fire TV is back to normal.'
    exit 0
fi

version=$(tv 'getprop ro.build.version.name')
[ "$(tv 'getprop ro.product.manufacturer')" = Amazon ] || fail 'This is not an Amazon Fire TV.'
[ "$(tv 'getprop ro.build.version.sdk')" -ge 28 ] 2>/dev/null || fail "LapinouMod needs Fire OS 7 or newer. This one has $version."
echo "Found $(tv 'getprop ro.product.model') with $version."
{
    echo "$version"
    echo "enabled_accessibility_services=$(tv 'settings get secure enabled_accessibility_services')"
    echo "accessibility_enabled=$(tv 'settings get secure accessibility_enabled')"
} > "$here/fire-tv-before-$(date +%Y%m%d-%H%M%S).txt"

(cd "$here" && "$adb" -s "$device" install -r LapinouMod.apk) || fail 'The app could not be installed.'
tv "pm grant $package android.permission.WRITE_SECURE_SETTINGS"
tv "settings put secure enabled_accessibility_services '${others:+$others:}$service'"
tv 'settings put secure accessibility_enabled 1'
sleep 2
tv 'settings get secure enabled_accessibility_services' | grep -q "$service" || fail 'The app is installed, but Fire OS refused its accessibility service, so the Home button will not change.'
tv "am start -n $package/.HomeActivity" >/dev/null
"$adb" disconnect "$device" >/dev/null
echo 'Done. Choose your startup app on the TV.'
echo 'You can now turn ADB Debugging off again in Settings > My Fire TV > Developer Options.'