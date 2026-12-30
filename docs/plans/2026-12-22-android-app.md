# AllEnds 안드로이드 앱 계획

2026-12-22. iOS 앱(`../iOS`, `31ad6e3`)과 기획서(`../Product/기획서.md`)를 기준으로 Kotlin + Jetpack Compose 앱을 새로 만든다.
화면과 규칙이 어긋나면 기획서가 먼저이고, 기획서에 없는 세부는 iOS 코드를 따른다.

## 정한 것

| 항목 | 결정 | 이유 |
|---|---|---|
| 방식 | Kotlin + Compose 네이티브 | 사용자 결정(2026-12-22) |
| 앱 ID | `com.olivebridge.allends`, 개발 `com.olivebridge.allends.dev` | iOS 번들 ID와 같다. **스토어에 올린 뒤에는 바꿀 수 없다** |
| 버전 | minSdk 26, targetSdk 36, compileSdk 37.1 | 26부터 `java.time`을 그대로 쓴다. 새 앱은 36 이상을 타깃해야 한다. Compose 1.13이 37.1 이상으로 컴파일하기를 요구한다 |
| 구조 | MVVM, 화면은 Domain의 인터페이스만 안다 | iOS와 같다 |
| 의존성 주입 | 라이브러리 없이 `AppContainer`에서 직접 조립 | iOS와 같다. 플러그인 호환 문제가 하나 줄어든다 |
| 저장소 | 공개 `Olive-Bridge/allends-Android`, MIT | iOS와 같다 |

도구 버전(2026-12-22에 확인한 안정 버전): AGP 9.5.3, Gradle 9.9.4, Kotlin 2.5.0, Compose BOM 2026.12.00,
Navigation 3 1.2.2(여기까지 함께 빌드되는 것을 확인), OkHttp 5.5.1, Coil 3.7.0, DataStore 1.3.0, WorkManager 2.12.0, Firebase BoM 35.3.0.
나머지는 쓰는 단계에서 확인한다. 지금 쓰는 버전의 기준은 `gradle/libs.versions.toml`이다.

## 모듈

| 모듈 | 내용 | iOS에서 |
|---|---|---|
| `:app` | 조립, 탭과 화면 연결, 딥링크, 업데이트·공지 카드, 푸시, 알림 예약 | `App` |
| `:core:domain` | 모델, Repository 인터페이스, 순수 규칙. 안드로이드를 모르는 Kotlin 모듈 | `Domain` |
| `:core:network` | 공개 API 클라이언트, 요청 ID·로그·재시도 | `Networking` |
| `:core:persistence` | 설정 값(DataStore), 서버 응답 저장본(파일) | `Persistence` |
| `:core:data` | Repository 구현(저장본 → 서버), 저장본 정리 | `Data` |
| `:core:diagnostics` | 오류 보고 인터페이스. Crashlytics 연결은 `:app` | `Diagnostics` |
| `:core:navigation` | 모든 화면의 Route와 이동 요청 인터페이스 | `Navigation`, 피처 `Interface` |
| `:core:designsystem` | 색·글자·간격 토큰, 공통 컴포넌트 | `DesignSystem` |
| `:core:countryprofile` | 오늘의 나라와 국가 상세가 함께 쓰는 화면 | `CountryProfile` |
| `:feature:today` `:feature:world` `:feature:myprayer` `:feature:settings` | 탭별 화면과 ViewModel | `Features` |

- 피처끼리는 의존하지 않고, 피처는 `:core:data`와 `:core:network`를 모른다.
- iOS의 `Tracking`과 `FeatureFlags`는 옮기지 않는다. iOS에서도 연결만 해 두고 쓰는 화면이 없다. 필요할 때 만든다.
- iOS의 피처별 `Interface`는 Route만 담고 있어 `:core:navigation` 하나로 합친다.

## iOS와 다르게 만드는 것

| 항목 | 안드로이드 |
|---|---|
| 기도 알림 | 다음 알림 하나만 `setAndAllowWhileIdle`로 예약한다. 울릴 때 오늘 기도했는지 보고, 안 했으면 알림을 띄우고 다음 것을 예약한다. 14일 제한이 없어진다. 권한이 필요 없는 대신 정한 시각보다 늦을 수 있다. 재부팅, 앱 업데이트, 시각·시간대 변경 뒤에 다시 예약한다 |
| 떠 있는 기도 알림 | 기도하면 지운다. 다음 알림이 울리면 앞의 것을 대신한다. iOS는 알림이 쌓인다 |
| 알림 권한 | Android 13부터만 묻는다. 그 아래는 설치할 때 켜져 있다 |
| 기도 기록 | 자동 백업과 기기 간 이전에서 뺀다. "기도 기록은 이 기기에만 저장됩니다"를 지키기 위해서다 |
| 앱 언어 | 앱 안 선택과 시스템의 앱별 언어(Android 13+)를 맞춘다. 고르면 화면 문구까지 바로 바뀐다. Android 12 이하는 앱이 저장해 두고 화면을 만들 때 덮어쓴다. 스토어가 기기 언어만 골라 설치하지 않게 언어 분할을 끈다 |
| 화면 모드·글자 크기 | 바꾸면 화면을 다시 만든다. 대화상자와 시트까지 한 번에 바뀐다. 글자 크기는 0.88·1·1.24배로 iOS 단계와 맞춘다 |
| 신고할 나라 목록 | 저장된 목록이 없으면 신고 화면이 직접 받는다. iOS는 세계 탭을 연 적이 없으면 비어 있다 |
| 뒤로 가기 | 시스템 뒤로 가기. 탭 첫 화면에서는 오늘 탭으로, 오늘 탭에서는 앱 밖으로 |
| API 클라이언트 | 요청이 여섯 개뿐이라 코드 생성이나 Retrofit 없이 OkHttp 로 직접 보낸다. HTTP 캐시는 두지 않는다(OkHttp 의 캐시는 디스크에 남는데 Joshua Project 수치는 기기에 며칠만 둘 수 있다) |
| 저장본 형식 | 별도 저장 형식을 만들지 않고 서버 응답을 저장한 날과 함께 그대로 둔다. 해석 코드가 하나로 준다 |
| 국가 이름 | 안드로이드의 ICU 이름. iOS와 표기가 다를 수 있어 정렬·색인을 테스트하고, 제목 서체는 안드로이드 이름의 글자로 다시 줄인다. 안드로이드 버전마다 이름이 다를 수 있어 빠진 글자는 시스템 서체로 보인다 |
| 중국어 병음 | 변환기(`Transliterator`)는 Android 10부터라, 병음 정렬 데이터와 `AlphabeticIndex`로 정렬·색인한다. 秘鲁(페루)만 bì 로 고친다 |
| 세계 탭 검색 | 검색을 시작하면 검색창이 화면 위로 올라간다. 그대로 두면 키보드가 결과를 가린다 |
| 고정한 나라 순서 바꾸기 | 편집 중에는 핀 대신 손잡이를 보이고 나라를 열지 않는다. 화면 읽기용 "위로/아래로 옮기기"를 더했다(iOS 에 없는 문구라 `Scripts/strings.json`에 직접 적는다) |
| 알림 시각 고르기 | 안드로이드의 시계 창에서 고르고 "확인"을 눌러야 바뀐다. 12/24시간제는 기기 설정을 따른다 |
| 알림 권한 상태 | 시스템이 "아직 묻지 않음"과 "거부"를 구별해 주지 않아, 물었는지를 앱이 저장한다 |
| 누름 표시 | 카드가 작아지는 대신 안드로이드의 물결 효과를 쓴다 |
| 업데이트·공지 카드 | 제목은 모두 시스템 서체다. 떠 있는 동안 시트와 대화상자를 숨기고, 닫으면 되돌린다(iOS는 닫아 버린다). 닫을 수 있는 것은 뒤로 가기로도 닫히고, 막는 화면에서 뒤로 가면 앱 밖으로 나간다 |
| 푸시 | 토픽은 iOS와 같은 `emergency_<lang>`. 알림 채널을 기도 알림과 긴급 기도 요청 두 개로 나눈다. 등록 토큰 대신 Firebase 가 권하는 설치 ID 방식으로 등록한다. 알림을 누르면 URL 없이 알림 데이터의 나라를 바로 연다(다른 곳에서 여는 링크가 아직 없어 `allends://` 주소는 받지 않는다) |
| Firebase | Crashlytics 와 Messaging 만 넣는다. 개발 앱은 Messaging 만 쓴다 |
| 오류 신고 | `platform: "android"`. 기기 모델은 `Build.MODEL`에서 서버가 받는 글자만 남겨 40자로 자른다 |

그대로 옮기는 규칙: 저장본을 먼저 보여 주고 서버를 뒤에서 확인, 오늘·내일 미리 받기, 어제보다 오래된 Joshua Project 저장본 삭제,
같은 요청 합치기, 연속 기록 계산, 강제 업데이트 우선순위, 막는 동안 딥링크 미루기, Crashlytics 기록에 나라 코드 남기지 않기.

## 단계

각 단계는 작업 브랜치 하나와 PR 하나다.

| # | 브랜치 | 내용 | 끝났다고 보는 기준 |
|---|---|---|---|
| 1 | 서버 `feat/android-platform` | 안드로이드 앱 설정, 신고 플랫폼 | PR 머지, 운영에서 `platform=android`가 200 |
| 2 | `chore/project-setup` | Gradle 프로젝트, 빈 모듈, ktlint, CI, README, CLAUDE.md | 에뮬레이터에서 빈 탭 4개가 뜨고 CI 통과 |
| 3 | `feat/design-system` | 토큰, 제목 서체, 공통 컴포넌트, 문구 변환 스크립트 | 라이트·다크에서 시안과 비교, 색 대비 테스트 |
| 4 | `feat/domain-data` | Domain 규칙, API, 저장본, Repository | iOS의 해당 테스트를 옮겨 통과, 실제 서버 응답 해석 |
| 5 | `feat/today-country` | 오늘 탭, 국가 상세, 기도 버튼 | 에뮬레이터에서 iOS 화면과 비교, 오프라인에서도 열림 |
| 6 | `feat/world` | 세계 현황, 목록, 검색, 색인, 핀 | 7개 언어 정렬·색인 테스트 |
| 7 | `feat/my-prayer` | 기도 기록, 기도한 나라, 알림 설정(규칙과 저장 포함) | 통계 테스트, 저장 후 재실행 확인 |
| 8 | `feat/settings` | 화면 모드, 글자 크기, 언어(고른 값의 저장 포함), 오류 신고, 정보, 처리방침 | 언어가 바로 바뀜. 실제 신고는 한 건만 보내 확인 |
| 9-1 | `feat/reminders` | 기도 알림 예약, 알림 권한 묻기 | 재부팅·Doze 확인 |
| 9-2 | `feat/push` | FCM, 딥링크, Crashlytics | 기기 토큰으로만 시험 발송 |
| 10 | `feat/app-gate` | 강제·권장 업데이트, 공지 | iOS의 판정 테스트를 옮겨 통과 |
| 11 | `chore/play-submission` | 아이콘, 축소 빌드, 스토어 문구·스크린샷, 데이터 보안 양식 | 내부 테스트 트랙에서 설치 |

문구는 `Scripts/`의 변환 스크립트가 `../iOS`의 `Localizable.xcstrings`를 읽어 모듈별 `strings.xml` 7벌을 만든다.
옮길 문구는 쓰는 단계에서 `Scripts/strings.json`에 더한다. 변수(`%lld`, `%@`)와 단수·복수를 안드로이드 형식으로 바꾸고, 번역이 빠지면 멈춘다.

## Git

iOS와 같다.

- `main`·`develop`에 직접 커밋하지 않는다. `develop`에서 작업 브랜치 `feat/…`, `fix/…`, `chore/…`, `docs/…`를 만들고 `develop`으로 PR을 올린다(2026-12-30부터 iOS와 같은 규칙. README "브랜치 규칙").
- 커밋 메시지와 PR은 한국어로, `feat: 세계 탭에 핀 고정을 넣는다`처럼 쓴다. 본문에는 이유를 쓴다.
- 비밀값(`google-services.json`, 서명 키)은 올리지 않는다. 공개 저장소다.

## 사용자가 직접 해야 하는 일

| 언제 | 할 일 |
|---|---|
| 9-2단계 전 | Firebase 프로젝트 `allends-960e3`에 안드로이드 앱 두 개(정식·개발) 등록, `google-services.json` 받기 (끝남, 2026-12-22) |
| 미리 | Google Play 개발자 계정 만들기. 아래 참고 |
| 공개 전 | 개인정보 처리방침의 "iOS 버전"(언어마다 두 곳)을 Android 도 포함하게 고치기 |
| 9-2단계 뒤 | 업로드 키 만들기(README "스토어에 올리기"), Play Console 양식 제출. 스토어 문구와 데이터 보안 답이 긴급 푸시와 Crashlytics 를 전제하므로 9-2단계보다 먼저 공개하지 않는다 |

**개발자 계정:** Olive Bridge가 등록되어 있어 조직 계정으로 만든다(2026-12-22). 조직 계정에는 D-U-N-S 번호가 필요하고
발급에 최대 30일이 걸릴 수 있어 먼저 신청한다. 개인 계정에 있는 조건(테스터 12명이 14일 연속 참여하는 비공개 테스트)은
공식 문서에 "2023-11-13 뒤에 만든 개인 계정"의 조건으로 적혀 있다(2026-12-22 확인).
