#!/usr/bin/env bash
# Google Play 스크린샷의 원본 화면을 7개 언어로 찍는다. 켜져 있는 에뮬레이터에 개발 앱을 설치한 뒤 돌린다.
# 휴대전화(1080x2424, 420dpi)와 태블릿(1600x2560, 320dpi, 세로)을 화면 크기로 가려낸다. 한 번에 하나만 켠다.
#
#   ./gradlew :app:installDebug && Scripts/play-store/capture.sh
#
# App Store 스크린샷과 같은 데이터로 찍는다: 2026-12-02 9:41, 오늘의 나라는 대한민국, 예시 기도 기록(sample_records.py).
# 서버는 지난 날짜의 나라를 주지 않아 오늘의 나라를 저장본에 직접 넣는다. 나라 내용과 수치는 서버에서 받은 그대로다.
# 개발 앱의 데이터를 지우고 시작하고, 끝나면 다시 지우고 시계를 되돌린다.
# 결과는 ../Product/PlayStoreScreenshots/Raw/<언어>/ 에 두고, 태블릿 파일은 이름 앞에 tablet_ 을 붙인다. 이어서 compose.py 를 돌린다.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/../.."
adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
app="com.olivebridge.allends.dev"
out="../Product/PlayStoreScreenshots/Raw"
day="2026-12-02"
# 앱 언어와 스토어의 언어 폴더
languages=(ko:ko-KR en:en-US es:es-ES pt:pt-BR fr:fr-FR zh-Hans:zh-CN zh-Hant:zh-TW)

on_device() { "$adb" shell "$@" </dev/null; }
save() { "$adb" shell "run-as $app sh -c 'mkdir -p no_backup/snapshots && cat > no_backup/$1'"; }
open_app() {
    on_device am force-stop "$app"
    on_device am start -W -n "$app/com.olivebridge.allends.MainActivity" >/dev/null
}
demo() { on_device am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
cleanup() {
    demo exit
    on_device pm clear "$app" >/dev/null
    on_device settings delete system time_12_24 >/dev/null
    on_device settings put global auto_time 1
    on_device cmd alarm set-time "$(date +%s)000" >/dev/null
}

# 아래 탭의 자리(세계 현황, 나의 기도, 설정)와 넘겨 볼 때의 세로 구간
case "$(on_device wm size)" in
    *1080x2424*) prefix="" tab_y=2230 world_x=405 prayer_x=675 settings_x=950 swipe="540 2000 540 300" ;;
    *1600x2560*) prefix="tablet_" tab_y=2400 world_x=598 prayer_x=1002 settings_x=1406 swipe="800 2100 800 300" ;;
    *) echo "1080x2424 휴대전화나 1600x2560 태블릿 에뮬레이터가 필요하다" >&2; exit 1 ;;
esac
trap cleanup EXIT
on_device pm clear "$app" >/dev/null
on_device pm grant "$app" android.permission.POST_NOTIFICATIONS
on_device settings put global auto_time 0
on_device cmd alarm set-time "$(TZ="$(on_device getprop persist.sys.timezone | tr -d '\r')" date -j -f "%F %T" "$day 09:41:00" +%s)000" >/dev/null
on_device settings put global sysui_demo_allowed 1
demo enter
demo clock -e hhmm 0941
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e fully true
demo notifications -e visible false

printf '{"savedOn":"%s","payload":{"date":"%s","iso2":"KR","cycle_no":1,"is_override":false}}' "$day" "$day" |
    save "snapshots/today_$day.json"
for pair in "${languages[@]}"; do
    language="${pair%%:*}"
    detail="$(curl -fsS "https://allends-api.olivebridge.net/v1/countries/KR?lang=$language")"
    printf '{"savedOn":"%s","payload":%s}' "$day" "$detail" | save "snapshots/country_KR_${language/-/_}.json"
done
# 나라 목록을 받게 세계 탭을 한 번 연다.
open_app; sleep 3
on_device input tap "$world_x" "$tab_y"; sleep 4
on_device am force-stop "$app"
"$adb" exec-out run-as "$app" cat no_backup/snapshots/country-list.json |
    python3 Scripts/play-store/sample_records.py "$day" | save prayer-records.json

for pair in "${languages[@]}"; do
    folder="$out/${pair#*:}"
    mkdir -p "$folder"
    shot() { "$adb" exec-out screencap -p >"$folder/$prefix$1.png"; }
    # 알림 시각은 기기 설정을 따른다. 언어마다 App Store 스크린샷과 같은 표기로 맞춘다.
    case "${pair%%:*}" in ko|en|zh-Hant) hours=12 ;; *) hours=24 ;; esac
    on_device settings put system time_12_24 "$hours"
    on_device cmd locale set-app-locales "$app" --locales "${pair%%:*}"
    open_app; sleep 5
    shot 01_today_top
    for _ in 1 2 3 4 5; do on_device input swipe $swipe 120; done; sleep 1.5
    shot 02_today_bottom
    on_device input tap "$world_x" "$tab_y"; sleep 2.5
    shot 03_world
    on_device input tap "$prayer_x" "$tab_y"; sleep 1.5
    shot 04_myprayer
    on_device input tap "$settings_x" "$tab_y"; sleep 1.5
    shot 05_settings
    echo "$folder"
done
