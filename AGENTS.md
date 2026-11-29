# AGENTS.md

个人跑步记录 App（RunDiary）。中文 UI，Android + Kotlin + Jetpack Compose。

## 仓库结构

- 根目录不是 git 仓库，也不是 monorepo：Android 工程全在 `RunDiary/`，单模块 `:app`，包名 `com.rundiary.app`。
- 没有测试、没有 CI、没有 gradle wrapper（不存在 `./gradlew`）。改完代码的验证方式就是编译出 release APK。
- `RunDiary/app/build/` 是构建产物，不要手改。根目录 `runfit.apk` 是发布副本；README 里写的 `../跑步记录-v1.0.apk` 已不存在。

## 构建

```bash
export JAVA_HOME=~/tools/jdk17/Contents/Home
export ANDROID_HOME=~/Library/Android/sdk
cd /Users/samzz/apk/RunDiary
~/tools/gradle-8.10.2/bin/gradle :app:assembleRelease
```

- 系统没有全局 `gradle`，必须用 `~/tools/gradle-8.10.2/bin/gradle`；JDK 必须 17（AGP 8.6.1 + Kotlin 2.0.21）。
- `local.properties` 已配好 `sdk.dir`；安装用 `adb install -r app/build/outputs/apk/release/app-release.apk`。

## 签名（最容易踩的坑）

- 必须沿用 `app/release.keystore`（alias `rundiary`），换证书会导致手机上无法覆盖安装、旧数据也接不上。
- 凭据在 `RunDiary/gradle.properties`。其中 `RELEASE_STORE_FILE=release.keystore` 是相对 **app 模块目录** 解析的（`file()` 写在 `app/build.gradle.kts` 里），不要当成仓库根路径。
- debug 构建也用同一套 release 签名，所以 debug/release 包可以互相覆盖安装。
- 不要改 `applicationId`；升级版本时手动改 `app/build.gradle.kts` 的 `versionCode` / `versionName`。

## 代码约定

- 没有导航库：路由是 `MainActivity.kt` 里的私有 `sealed interface Route`，新增页面就扩展它。
- 数据流：`AppViewModel`(AndroidViewModel) → `RecordRepository` → `StateFlow<List<RunRecord>>`，UI 直接 `collectAsState`。
- 存储是 `filesDir/runs.json`（JSONArray，tmp 文件 + rename 原子写），没有 Room、没有迁移框架。改 `RunRecord` 字段必须在 `RecordRepository.toRecord()` 里兼容旧 JSON——已有先例：旧的 `windSpeedKmh` 会换算成蒲福风级 `windLevel`。
- `WeatherService` 全是阻塞式 `HttpURLConnection`，只能在 `Dispatchers.IO` 里调用（参考 `EditorScreen` 取天气）。天气/地理编码用 Open-Meteo + BigDataCloud，都免 key，不要引入需要 API key 的方案。
- `LocationProvider` 依赖运行时定位权限；minSdk 26，`getCurrentLocation` 仅 API 30+ 可用，失败时靠城市名兜底，保留这个 fallback。
- UI 文案是硬编码中文（`strings.xml` 只有 `app_name`），按现有写法来，不必强行抽资源。
