#!/usr/bin/env bash
# (CI) 번들을 Google Play 내부 테스트에 올린다.
#
#   PLAY_SERVICE_ACCOUNT_JSON='{...}' Scripts/play-upload.sh <app-release.aab> <버전 코드>
#
# Google Play Developer API 의 순서를 따른다: edit 만들기 → 번들 올리기 → 트랙에 넣기 → commit.
# commit 전에 실패하면 Play Console 에는 아무것도 바뀌지 않는다.
# 이 API 는 Play Console 에서 번들을 한 번 이상 직접 올린 앱에만 쓸 수 있다.
set -euo pipefail

bundle="$1"
version_code="$2"
package="com.olivebridge.allends"
track="internal" # 내부 테스트. 구글 문서에는 qa 로 적혀 있지만 API 가 "Track not found: qa" 로 거부했다.
api="https://androidpublisher.googleapis.com"
app="androidpublisher/v3/applications/$package"

fail() { echo "::error::$*" >&2; exit 1; }

[[ -n "${PLAY_SERVICE_ACCOUNT_JSON:-}" ]] || fail "play-store 환경에 시크릿 PLAY_SERVICE_ACCOUNT_JSON 이 없습니다."
[[ -f "$bundle" ]] || fail "번들이 없습니다: $bundle"

umask 077
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

base64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }

# 서비스 계정 키로 서명한 JWT 를 한 시간짜리 토큰으로 바꾼다. 키와 토큰은 명령줄에 드러나지 않게 파일로 넘긴다.
printf '%s' "$PLAY_SERVICE_ACCOUNT_JSON" | jq -er .private_key > "$work/key.pem" || fail "서비스 계정 키가 올바른 JSON 이 아닙니다."
now="$(date +%s)"
header="$(printf '{"alg":"RS256","typ":"JWT"}' | base64url)"
claims="$(printf '%s' "$PLAY_SERVICE_ACCOUNT_JSON" | jq -ce --argjson now "$now" '{
    iss: .client_email,
    scope: "https://www.googleapis.com/auth/androidpublisher",
    aud: "https://oauth2.googleapis.com/token",
    iat: $now,
    exp: ($now + 3600)
}' | base64url)"
signature="$(printf '%s.%s' "$header" "$claims" | openssl dgst -sha256 -sign "$work/key.pem" -binary | base64url)"
printf '%s.%s.%s' "$header" "$claims" "$signature" > "$work/jwt"
curl -sS --max-time 60 https://oauth2.googleapis.com/token \
    --data-urlencode "grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer" \
    --data-urlencode "assertion@$work/jwt" > "$work/token.json"
token="$(jq -er .access_token "$work/token.json")" ||
    fail "구글 로그인에 실패했습니다: $(jq -r '.error_description // .error // "알 수 없음"' "$work/token.json")"
printf 'Authorization: Bearer %s' "$token" > "$work/auth"

# call <메서드> <주소> [curl 옵션…]: 응답은 $work/response.json 에 남기고, 2xx 가 아니면 1 을 돌려준다.
call() {
    local method="$1" url="$2" status
    shift 2
    status="$(curl -sS --max-time 600 -X "$method" "$url" -H "@$work/auth" -o "$work/response.json" -w '%{http_code}' "$@")" || return 1
    [[ "$status" == 2* ]]
}
error_message() { jq -r '.error.message // "알 수 없음"' "$work/response.json" 2>/dev/null || echo "응답 없음"; }

json=(-H "Content-Type: application/json")

release() {
    local status="$1" edit
    call POST "$api/$app/edits" "${json[@]}" -d '{}' || return 1
    edit="$(jq -er .id "$work/response.json")"
    echo "번들을 올립니다(버전 코드 $version_code, 상태 $status)."
    call POST "$api/upload/$app/edits/$edit/bundles?uploadType=media" \
        -H "Content-Type: application/octet-stream" --data-binary "@$bundle" || return 1
    [[ "$(jq -r .versionCode "$work/response.json")" == "$version_code" ]] ||
        fail "올린 번들의 버전 코드가 $version_code 이 아닙니다."
    # 트랙 이름이 틀렸을 때 바로 알 수 있도록 이 앱의 트랙 이름을 로그에 남긴다.
    if call GET "$api/$app/edits/$edit/tracks"; then
        echo "이 앱의 트랙: $(jq -r '[.tracks[]?.track] | join(", ")' "$work/response.json")"
    fi
    call PUT "$api/$app/edits/$edit/tracks/$track" "${json[@]}" \
        -d "$(jq -nc --arg code "$version_code" --arg status "$status" '{releases: [{versionCodes: [$code], status: $status}]}')" || return 1
    call POST "$api/$app/edits/$edit:commit" -H "Content-Length: 0" || return 1
}

if release completed; then
    echo "내부 테스트에 올렸습니다."
elif [[ "$(error_message)" == *"draft app"* ]]; then
    # 스토어에 한 번도 공개하지 않은 앱은 초안만 받는 경우가 있다.
    release draft || fail "업로드에 실패했습니다: $(error_message)"
    echo "::warning::아직 공개 전인 앱이라 초안으로 올렸습니다. Play Console 의 내부 테스트에서 출시를 누르세요."
else
    fail "업로드에 실패했습니다: $(error_message)"
fi
