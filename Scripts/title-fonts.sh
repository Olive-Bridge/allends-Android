#!/usr/bin/env bash
# 제목 서체(Noto Serif KR·SC·TC Bold)를 앱에서 쓰는 글자만 남겨 디자인 시스템 리소스로 만든다.
#
#   Scripts/title-fonts.sh           저장해 둔 나라 이름(Scripts/fonts/country-names.tsv)으로 만든다
#   Scripts/title-fonts.sh --names   켜져 있는 에뮬레이터에서 나라 이름을 다시 뽑은 뒤 만든다
#
# 언제 돌리나: 제목에 쓰는 문구나 국가 목록이 바뀌었을 때, 새 안드로이드 버전에서 나라 이름이 바뀌었을 때.
#   돌리지 않으면 새 글자만 시스템 서체로 보인다(앱이 깨지지는 않는다).
#
# iOS 의 Scripts/font-subset.sh 와 같은 원본을 쓴다. 나라 이름이 iOS 와 달라 안드로이드 이름의 글자를 더한다.
# 서체는 SIL Open Font License 1.1 이다. assets/licenses/NotoSerif-OFL.txt 를 앱에 함께 넣는다.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
ios="$(cd ../iOS && pwd)"
names="Scripts/fonts/country-names.tsv"
module="core/designsystem/src/main"

noto_commit="9b0f1436e455d902de067a2501422e5dc71ad16b"
base_url="https://raw.githubusercontent.com/notofonts/noto-cjk/$noto_commit/Serif"
fonttools_version="4.69.1"

# 리소스 폴더  원본 경로  SHA-256. 앱 언어에 맞는 폴더를 시스템이 고른다.
fonts=(
    "font KR/NotoSerifKR-Bold.otf 263408609ef416d597718ea91055379867d3e7086fa32f049996995d4e715e55"
    "font-b+zh+Hans SC/NotoSerifSC-Bold.otf 24693d48bdb9152f0a06b02af625638a1097abd6de4010ebba027f6e82710527"
    "font-b+zh+Hant TC/NotoSerifTC-Bold.otf 3ca2b3294ec84b795d0a45695e78e3612a44dce50f9fc776cd40206340a5768d"
)

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

if [[ "${1:-}" == "--names" ]]; then
    : "${ANDROID_HOME:=$HOME/Library/Android/sdk}"
    : "${JAVA_HOME:=/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
    export JAVA_HOME
    adb="$ANDROID_HOME/platform-tools/adb"
    d8="$(find "$ANDROID_HOME/build-tools" -name d8 | sort | tail -1)"
    "$JAVA_HOME/bin/javac" --release 17 -d "$tmp" Scripts/fonts/CountryNames.java
    "$d8" --min-api 26 --output "$tmp/names.jar" "$tmp/CountryNames.class"
    "$adb" push "$tmp/names.jar" /data/local/tmp/names.jar >/dev/null
    codes="$(grep -vE '^#|^$' "$ios/Scripts/fonts/country-codes.txt" | tr '\n' ' ')"
    "$adb" shell "CLASSPATH=/data/local/tmp/names.jar app_process / CountryNames $codes" >"$names"
    "$adb" shell rm /data/local/tmp/names.jar
    echo "나라 이름 $(wc -l <"$names" | tr -d ' ')개"
fi

catalogs=()
while IFS= read -r -d '' file; do
    catalogs+=("$ios/$file")
done < <(git -C "$ios" ls-files -z '*.xcstrings')
swift "$ios/Scripts/fonts/TitleCharacters.swift" "$ios/Scripts/fonts/country-codes.txt" "${catalogs[@]}" >"$tmp/text.txt"
cat "$names" >>"$tmp/text.txt"

# 라틴(악센트 포함)·문장 부호·CJK 문장 부호
unicodes="U+0020-007E,U+00A0-017F,U+2010-2027,U+2030-203A,U+20A9,U+20AC,U+3000-303F,U+FF01-FF5E"

cache="build/fonts-source/$noto_commit"
mkdir -p "$cache"
for entry in "${fonts[@]}"; do
    read -r folder path expected <<<"$entry"
    source="$cache/$(basename "$path")"
    if [[ ! -f "$source" ]]; then
        curl -fsSL --retry 2 -o "$source.part" "$base_url/SubsetOTF/$path"
        mv "$source.part" "$source"
    fi
    actual="$(shasum -a 256 "$source" | cut -d ' ' -f 1)"
    if [[ "$actual" != "$expected" ]]; then
        rm -f "$source"
        echo "$path 의 SHA-256 이 다릅니다(기대 $expected, 실제 $actual)." >&2
        exit 1
    fi
    mkdir -p "$module/res/$folder"
    uvx --quiet --from "fonttools==$fonttools_version" pyftsubset "$source" \
        --text-file="$tmp/text.txt" \
        --unicodes="$unicodes" \
        --layout-features='*' \
        --notdef-outline \
        --output-file="$module/res/$folder/ds_title.otf"
    printf '%s  %s KB\n' "$folder" "$(($(wc -c <"$module/res/$folder/ds_title.otf") / 1024))"
done

mkdir -p "$module/assets/licenses"
curl -fsSL --retry 2 -o "$module/assets/licenses/NotoSerif-OFL.txt" "$base_url/LICENSE"
