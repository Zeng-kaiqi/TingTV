# 映台 1.0

供家庭投影仪使用的第三方频道导航与全屏播放工具。使用 Java、Android 原生界面、系统 WebView 和 Mozilla GeckoView。可用遥控器操作。没有自建播放服务器，不需要 IPTV 订阅地址。程序不会下载或转发直播流，播放、广告和访问权限均由官网播放器控制。

## 安装与预览

从 [映台 1.0 发布页](https://github.com/Zeng-kaiqi/TingTV/releases/tag/v1.0) 下载 [TingTV-1.0.apk](https://github.com/Zeng-kaiqi/TingTV/releases/download/v1.0/TingTV-1.0.apk)。用 U 盘复制到投影仪，在文件管理器中打开安装。下载同一版本中的 [guide.html](https://github.com/Zeng-kaiqi/TingTV/releases/download/v1.0/guide.html)，可在电脑上查看安装指南和 49 个官方频道入口。

![映台在 Android 6.0 模拟器上的选台页面](docs/home.png)

## 设备和使用

支持 Android 6.0 起、ARMv7 或 ARM64、OpenGL ES 2.0 且允许安装 APK 的设备。首次打开用方向键选台，按确定播放。第一行按上进入分组栏，左右切换分组，按下进入频道。长按确定或按菜单键可收藏。播放时按上下键在当前分组换台，按确定调出播放菜单，按返回回到选台页。在菜单中可切换内核、切换央视入口，或进入带光标的官网原页。

推荐先试 CCTV-1 或北京卫视。网页加载需要时间。30 秒仍未检测到画面会显示菜单，点击继续观看可以继续等待。旧系统默认用内置内核。页面能否播放受网络、媒体解码、平台政策和节目授权影响。部分电视固件限制第三方安装。电视台和极米均未参与开发此应用。

## 在本地构建

使用 JDK 17、Android SDK Platform 35、Build Tools 35.0.0。设置 ANDROID_HOME，或在项目根目录添加 local.properties 指定 sdk.dir。首次构建需要联网访问 Gradle、Google Maven、Maven Central 和 Mozilla Maven。Gradle Wrapper 固定为 8.11.1。

```sh
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Windows 上用 gradlew.bat。调试包在 app/build/outputs/apk/debug/，未签名发行包在 app/build/outputs/apk/release/。个人构建需要自行签名。源代码压缩包不包含本次交付使用的签名私钥、密码、构建缓存和 SDK。不同签名的 APK 无法互相覆盖，卸载会清掉本地收藏和历史。要并行测试，可以先修改 applicationId。

## 维护

- app/src/main/assets/channels.tsv 每行五列，以制表符分隔。依次为分组编号、频道名称、频道说明、央视频公开页面的 pid、央视网直播页面路径片段。没有备用入口填短横线。分组编号 0 为央视、1 为卫视、2 为更多。pid 必须唯一。
- 频道入口取自[央视频电视页](https://www.yangshipin.cn/tv/home?pid=600001859)和[央视网直播大全](https://tv.cctv.com/live/)。如官网改版，请从频道列表逐个重新核对。不要填带有个人凭据或过期签名的地址。
- Guide.java 和 Ink.java 绘制电视界面，MainActivity.java 负责按键和收藏，Watch.java 负责换台、光标和菜单。Screens.java 管理两个浏览器内核，限定顶层网站并只允许 HTTPS。assets/fit/ 调整官网播放器容器的大小和状态。修改内置扩展后需同步提高 manifest.json 的 version。
- 映台使用设备本地存储记录内核、收藏、上次观看频道和最近 12 个频道。官网可使用自己的 Cookie、缓存及统计服务。程序未实现通用网页浏览、提取视频源或代替用户登录。建议在官方客户端处理登录与支付。
- 兼容旧系统的 GeckoView 143 是固定版本，不会自动更新。后续维护应留意浏览器安全更新和最低 Android 版本要求。Mozilla 的[相关说明](https://blog.mozilla.org/futurereleases/2025/09/15/raising-the-minimum-android-version-for-firefox/)可供参考。

## 测试记录

Android 6.0 与 14 的 ARM64 模拟器均已安装运行，验证了方向键导航、选择分组、切换频道和视频画面。Android 6.0 验证了内置内核，Android 14 验证了系统与内置内核。最终签名包在 Android 6.0 模拟器复测了长按收藏、收藏列表、短按播放 CCTV-1。开发过程中也看到 CCTV-5、CCTV-13、北京、江苏、东方、浙江、湖南和广东卫视的实际播放画面。未验证其余每个频道的播放、声音、长时间运行、32 位设备或 Z6X 实机。

## 组件说明

内置未修改的 Mozilla GeckoView 和 GeckoView ExoPlayer2 143.0.20251003115653，按 Mozilla Public License 2.0 及相应第三方条款提供。MPL 文本见 licenses/MPL-2.0.txt。对应[上游源码版本](https://hg.mozilla.org/releases/mozilla-release/rev/08388fb6b18c61dbb3d0baa9bee4e7440b85f671)及[源码包和二进制包](https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/143.0.20251003115653/geckoview-143.0.20251003115653-sources.jar)由 Mozilla 提供。AndroidX、Kotlin 标准库和 Gradle Wrapper 使用 Apache License 2.0。可用 ./gradlew :app:dependencies 查看完整依赖。
