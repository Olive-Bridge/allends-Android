# AllEnds

하루에 한 나라를 위해 기도하게 돕는 선교 기도 앱의 안드로이드 클라이언트. [iOS 앱](https://github.com/Olive-Bridge/allends-iOS)과
같은 공개 API(`https://allends-api.olivebridge.net/v1/...`)를 쓴다. 기획서와 서버는 로컬 작업 폴더의 `../Product`, `../Server` 에 둔다.

Android 8.0(API 26) 이상, Kotlin, Jetpack Compose. 만드는 순서와 iOS 와 다른 점은
[계획 문서](docs/plans/2026-12-22-android-app.md)에 있다.

코드는 [MIT 라이선스](LICENSE)다. 앱에 보여 주는 나라 수치는 Joshua Project 데이터이고, 이 저장소에는 들어 있지 않다.

## 처음 실행

1. Android Studio 를 설치하고 이 폴더를 연다. SDK 와 Gradle 은 필요한 버전을 알아서 받는다.
2. 터미널에서 빌드하려면 Android Studio 에 들어 있는 Java 를 쓴다.

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:installDebug
```

개발 앱(`com.olivebridge.allends.dev`, 이름 뒤에 "Dev")과 정식 앱은 한 기기에 함께 설치된다.

## 구조

```
app/                    조립, 탭과 화면 연결. 앱의 진입점
core/
  domain/               모델, Repository 인터페이스, 순수 규칙. 안드로이드를 모른다
  data/                 Repository 구현 (domain, network, persistence, diagnostics 에 의존)
  network/              공개 API 클라이언트
  persistence/          기기 안 저장소
  diagnostics/          오류 보고 인터페이스
  navigation/           화면 이동 대상(Route)
  designsystem/         테마, 공통 컴포넌트
  countryprofile/       오늘의 나라와 국가 상세가 함께 쓰는 화면
feature/                today, world, myprayer, settings
build-logic/            모듈 공통 빌드 설정(allends.* 플러그인)
gradle/libs.versions.toml   라이브러리·도구·SDK 버전
```

피처끼리는 의존하지 않고, 피처는 `data` 와 `network` 를 모른다. 구현을 꽂는 것은 `app` 이다.

## 디자인 시스템과 문구

- 색·글자·간격은 `core/designsystem` 의 `AllEndsTheme.colors`, `AppTypography`, `Spacing` 을 쓴다. 화면에 값을 직접 적지 않는다.
- 공통 컴포넌트는 디버그 앱의 카탈로그 화면에서 한눈에 본다.

```bash
adb shell am start -n com.olivebridge.allends.dev/com.olivebridge.allends.core.designsystem.catalog.CatalogActivity
```

- 문구의 원본은 iOS 의 `Localizable.xcstrings` 다. 쓸 문구를 `Scripts/strings.json` 에 더하고 `python3 Scripts/strings.py` 를 돌린다.
- 제목 서체는 앱에서 쓰는 글자만 남긴 Noto Serif 다. 국가 목록이나 제목 문구가 바뀌면 `Scripts/title-fonts.sh` 를 돌린다.
  두 스크립트는 옆 폴더의 `../iOS` 저장소를 읽는다.

## Firebase

긴급 기도 요청 푸시(Messaging)와 오류 수집(Crashlytics)에만 쓴다. 사용 통계(Analytics)는 넣지 않는다.

- 설정 파일 `google-services.json` 은 Firebase 콘솔(프로젝트 `allends-960e3`)에서 받아 `app/` 에 둔다. git 이 무시하는 파일이고,
  정식 앱과 개발 앱이 한 파일에 들어 있다. 없으면(CI) 두 기능만 꺼진 채 빌드된다. 업로드 키가 있는데 이 파일이 없으면 빌드를 멈춘다.
- 앱은 자기 언어의 토픽(`emergency_ko` 등) 하나를 구독하고, 알림을 누르면 그 나라의 상세를 연다.
- 개발 앱도 실제 토픽을 구독한다. **토픽으로 시험 메시지를 보내지 않는다.** 출시된 iOS 앱에도 간다.
- 오류 기록은 정식 앱만 보낸다. 나라 코드와 기도 기록은 넣지 않는다.

## 나라 공유와 앱 링크

나라 화면의 공유 버튼은 `https://allends.olivebridge.net/world/countries/{ISO2}?lang={앱 언어}` 를 보낸다. 웹페이지는 서버 저장소의 `share/` 에 있다.
주소를 만들고 읽는 규칙은 `core/navigation` 의 `CountryLink.kt` 한 곳에 있고, `AndroidManifest.xml` 의 앱 링크와 iOS 앱도 같은 형식을 쓴다.

링크를 눌렀을 때 바로 앱이 열리려면 그 도메인에 `/.well-known/assetlinks.json` 이 있어야 한다. 여기에는 업로드 키가 아니라
Play Console 의 **앱 서명 키** SHA-256 지문을 넣는다. 그 전에는 브라우저로 열리는 것이 정상이고, 앱이 여는지는 주소를 직접 넘겨 본다.

```bash
adb shell am start -a android.intent.action.VIEW -d "https://allends.olivebridge.net/world/countries/MM?lang=ko" com.olivebridge.allends.dev
```

## 검사

```bash
./gradlew ktlintCheck lintDebug test :app:assembleRelease
./gradlew ktlintFormat    # 코드 스타일 고치기
```

운영 서버의 실제 응답이 모두 해석되는지는 따로 확인한다(읽기만 하고, 평소와 CI 에서는 건너뛴다).

```bash
ALLENDS_LIVE=1 ./gradlew :core:data:testDebugUnitTest --tests '*LiveServerTest' --rerun
```

CI(`.github/workflows/ci.yml`)가 PR 과 `main` 푸시마다 같은 검사를 `lint`, `build-test`, `release-build` 세 잡으로 돌린다.
컴파일러와 Android Lint 의 경고도 실패로 다룬다.

## 스토어에 올리기

구글은 앱을 두 번 서명한다. 우리는 **업로드 키**로 서명해 올리고, 구글이 보관하는 앱 서명 키로 다시 서명해 나눠 준다(Play App Signing).
업로드 키를 잃어버리면 Play Console 에서 새 키로 바꿔 달라고 할 수 있지만 며칠이 걸리니, 키 파일과 비밀번호는 비밀번호 관리자에 따로 보관한다.

처음 한 번만 키를 만든다. 비밀번호와 이름을 물어본다.

```bash
"/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool" -genkeypair -keystore ~/allends-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

저장소 맨 위에 `keystore.properties` 를 만든다. git 이 무시하는 파일이고, 없으면 서명하지 않은 채 빌드된다.

```properties
storeFile=/Users/<이름>/allends-upload.jks
storePassword=<비밀번호>
keyAlias=upload
```

올릴 때마다 `app/build.gradle.kts` 의 `versionCode` 를 1 올리고(필요하면 `versionName` 도) 번들을 만든다.
결과는 `app/build/outputs/bundle/release/app-release.aab` 다.

```bash
./gradlew :app:bundleRelease
```

스토어 문구와 양식의 답은 `../Product/PlayStoreMetadata.md`, 그림은 `../Product/PlayStoreScreenshots/Store` 에 있다.
화면이 바뀌면 에뮬레이터를 켜고 `Scripts/play-store/capture.sh`, `compose.py` 를 차례로 돌려 다시 만든다.

## Git

`main` 에 직접 커밋하지 않는다. `feat/…`, `fix/…`, `chore/…`, `docs/…` 브랜치에서 작업하고 PR 을 스쿼시 머지한다.
커밋 메시지는 `feat: 세계 탭에 핀 고정을 넣는다` 처럼 쓰고 본문에 이유를 적는다.
