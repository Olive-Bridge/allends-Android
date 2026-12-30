# 프로젝트 컨텍스트

- 앱: AllEnds 안드로이드. 하루에 한 나라를 소개하고 기도하게 돕는 비상업 무료 선교 기도 앱(Olive Bridge)
- 기준: 화면·데이터·API 는 `../Product/기획서.md`, 기획서에 없는 세부는 `../iOS` 코드. 서버는 `../Server`
- 계획과 iOS 와 다르게 만드는 점: `docs/plans/2026-12-22-android-app.md`
- 모듈 구조와 의존 방향: `README.md`. 버전은 `gradle/libs.versions.toml` 에만 적는다
- 7개 언어(ko 원문, en, es, pt, zh-Hans, zh-Hant, fr). 기본 리소스(`values/`)는 영어다
- `strings.xml` 은 생성물이다. `Scripts/strings.json` 을 고치고 `python3 Scripts/strings.py` 를 돌린다
- 색·글자·간격은 `core/designsystem` 의 토큰만 쓴다

## 빌드·검사

터미널에는 Java 가 없다. `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` 을 넣고 실행한다.

```bash
./gradlew ktlintCheck lintDebug test :app:assembleRelease
```

에뮬레이터는 `allends_api36`(Android 16)을 쓴다. 로그 전문을 대화에 붙이지 않고 실패한 줄만 인용한다.

## 금지

- `main`·`develop` 에 직접 커밋(훅이 막는다). `develop` 에서 작업 브랜치를 만들고 PR 도 `develop` 으로 올린다. 규칙은 README "브랜치 규칙"
- `google-services.json`, 서명 키 커밋. 공개 저장소다
- 기도 기록을 서버·백업·로그로 내보내기. 어느 나라를 열었는지도 로그에 남기지 않는다
