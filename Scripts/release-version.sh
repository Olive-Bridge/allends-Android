#!/usr/bin/env bash
# (CI) 이번에 출시할 버전이 아직 출시하지 않은 버전인지 확인하고 출력한다.
#
#   Scripts/release-version.sh        성공하면 버전(예: 1.1.0)만 표준 출력에 쓴다
#
# 출시한 버전에는 v1.0.0 같은 태그가 있다(README "브랜치 규칙"). 태그는 원격(origin)에서 읽는다.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

fail() { echo "::error::$*" >&2; exit 1; }

version="$(sed -nE 's/^[[:space:]]*versionName = "([^"]+)".*/\1/p' app/build.gradle.kts)"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "app/build.gradle.kts 의 versionName($version)이 1.2.3 형식이 아닙니다."

tag="$(git ls-remote --tags origin "refs/tags/v$version")"
[[ -z "$tag" ]] || fail "$version 은 이미 출시한 버전입니다(태그 v$version). app/build.gradle.kts 의 versionName 을 올리세요."

echo "$version"
