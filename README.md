# TG Local · Android & iOS

独立的 Telegram 本地媒体工具，非 Telegram 官方应用。仅保存你获准下载的内容。项目免费，不提供共享账号或 API 凭据。

| 平台 | 源码 | 获取 |
| --- | --- | --- |
| Android | [Kotlin / Compose](android/) | [正式 APK](https://github.com/realjuemie/TG-Local-Releases/releases/latest) |
| iPhone / iPad | [原生 SwiftUI，iOS 17+](ios/) | [已配置 IPA（需签名）](https://github.com/realjuemie/TG-Local-Releases/releases/download/v2.2.0/TG-Local-2.2.0-iOS-unsigned.ipa) |

Android 更新仍读取根目录 latest.json。iOS 读取同一清单的 ios 字段，不会触发 Android 更新。Android 大多数手机选 arm64-v8a，架构不明选 universal。

## 开发

从 [Telegram](https://my.telegram.org/apps) 申请自己的 API ID 和 Hash。不要把凭据、签名文件、邀请链接、登录数据提交到仓库。自建客户端须遵守 [Telegram API 条款](https://core.telegram.org/api/terms)。

- [Android 构建与配置](android/README.md)
- [iOS 编译、签名和功能范围](ios/README.md)

项目原创代码使用 [Apache-2.0](LICENSE)。第三方依赖、商标与图标的权利归各自权利人所有。Android 液态玻璃导航改编自 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)，保留其 Apache-2.0 许可；播放器来源见 [声明](android/app/src/main/assets/licenses/PLAYER-NOTICE.txt)。iOS 使用 [TDLib](https://github.com/tdlib/td) 和 [TDLibFramework](https://github.com/Swiftgram/TDLibFramework)。
