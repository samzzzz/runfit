# RunFit

记录每次跑步的穿搭和体感：温度、体感温度、湿度、天气、风力、穿搭、距离、体感评分。
Android + Kotlin + Jetpack Compose，数据全部存在本地，离线可查。

## 下载

**[⬇ 下载最新 APK](https://github.com/samzzzz/runfit/releases/latest/download/RunFit.apk)** · [全部版本](https://github.com/samzzzz/runfit/releases)

- 支持 Android 8.0（API 26）及以上
- 安装时若提示「开发者身份未验证」，勾选「已知悉应用风险」→「仍然安装」即可。
  这是系统对所有非应用商店来源 APK 的提示，不影响使用

## 功能

- **首页**：总次数 / 总公里 / 平均公里统计，历史记录列表（点击编辑，垃圾桶删除）
  - 搜索：体感温度 `15`、温度区间 `1-5`、穿搭关键词 `短袖`
- **记录页**：日期时间、跑步距离、天气一键获取（Open-Meteo，免费无需 key，GPS 或城市名），
  自动填入温度 / 体感 / 湿度 / 风力，每项都可手改；穿搭 + 「填入上次穿搭」；体感 1–5 分 + 备注
- **返回**：首页第一次提示「再按一次退出」，2 秒内再按才退出；记录页返回直接回首页
- **存储**：`files/runs.json`，纯本地 JSON，无数据库、无账号、无统计 SDK

## 项目结构

| 路径 | 说明 |
| --- | --- |
| `RunDiary/` | Android 工程，单模块 `:app`，包名 `com.rundiary.app` |
| `RunDiary/README.md` | 功能、打包、签名、安装的详细说明 |
| `AGENTS.md` | 给 AI 编码助手的仓库约定（构建命令、签名坑、代码约定） |

## 构建

需要 JDK 17 和 Android SDK 34。仓库没有 gradle wrapper，用本机 Gradle 8.7+：

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/Android/sdk
cd RunDiary
gradle :app:assembleRelease   # 产物：app/build/outputs/apk/release/app-release.apk
```

签名证书 `app/release.keystore` 与密码 `gradle.properties` **不入库**，克隆后需自备，
详见 [RunDiary/README.md](RunDiary/README.md)。
