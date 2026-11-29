# RunFit（跑步记录）

记录每次跑步的穿搭和体感：温度、体感温度、湿度、天气、风力、穿搭、跑步距离、体感评分。

## 下载安装

- 最新 APK 直链：<https://github.com/samzzzz/runfit/releases/latest/download/RunFit.apk>
- 历史版本：<https://github.com/samzzzz/runfit/releases>
- 手机安装时若提示「开发者身份未验证」，勾选「已知悉应用风险」→「仍然安装」即可（只是警告，不拦截）

## 产物

- APK：`app/build/outputs/apk/release/app-release.apk`（已签名，可直接安装）
- 发布副本：`../RunFit.apk`

## 功能

- 首页：总次数 / 总公里 / 平均公里统计，历史记录列表（点击编辑，垃圾桶删除）
  - 搜索框：按体感温度（`15`、`15.5`、范围 `1-5`）或穿搭/天气/位置/备注文字（如 `短袖`）筛选记录
- 记录页：
  - 日期 + 时间选择
  - 跑步距离（手动输入，公里）
  - 天气一键获取：先用 GPS 定位；失败则用城市名。数据来自 Open-Meteo（免费无需 key），
    按所选日期时间取当时天气；温度 / 体感温度 / 湿度 / 天气 / 风力每项都可手动修改
  - 穿搭文本 + 「填入上次穿搭」
  - 体感 1–5 分评分 + 体感备注
- 返回键/侧滑返回：首页第一次提示「再按一次退出」，2 秒内再按才退出；记录页直接回首页
- 数据存在应用私有目录 `files/runs.json`，完全本地、离线可用

## 重新打包

```bash
export JAVA_HOME=~/tools/jdk17/Contents/Home
export ANDROID_HOME=~/Library/Android/sdk
cd /Users/samzz/apk/RunDiary
~/tools/gradle-8.10.2/bin/gradle assembleRelease
# 或先 gradle wrapper 生成 wrapper 后用 ./gradlew
```

签名证书：`app/release.keystore`（alias=rundiary，密码见 `RunDiary/gradle.properties`）。
**以后改代码重新打包必须沿用这个 keystore**，否则手机上无法覆盖安装。

从仓库克隆后首次构建需本地补齐两个不入库的文件：
`cp gradle.properties.example gradle.properties` 并填入真实签名密码；把 `release.keystore` 放回 `app/release.keystore`。

## 安装到手机

- USB 连接手机（打开 USB 调试）：`adb install -r 路径/app-release.apk`
- 或把 APK 传到手机（微信/AirDrop/网盘）直接点击安装（需允许"安装未知来源应用"）
