# TG Local · iOS 预览版

iOS 17+，SwiftUI + TDLib。登录后可使用消息链接批量下载、验证群资格和 TAG、五类聊天与搜索、媒体分页和多选、下载暂停与继续、本地媒体预览和分享、主题与系统应用锁。仅支持允许保存的图片、视频、动画和文档。

## 构建与安装

在 GitHub Actions → SwiftUI IPA → Run workflow，选择 main。成功后从该次运行的 Artifacts 下载 TGLocal-iOS-unsigned，解压得到 IPA。公开仓库标准 macOS runner，无需 Apple 证书即可编译。产物保留 7 天。未签名 IPA 不能直接安装，不代表 App Store 或 TestFlight 发布。

本地：在 Mac 上安装 Xcode 26 或更高版本、XcodeGen（brew install xcodegen），运行 bash build.sh。打开生成的 TGLocal.xcodeproj，选择自己的 Team 和唯一 Bundle ID，开启自动签名，连接 iPhone 运行。个人团队签名有有效期和设备限制。勿将证书提交到仓库。

[正式发布 IPA](https://github.com/realjuemie/TG-Local-Releases/releases/download/ios-v2.2.1/TG-Local-2.2.1-iOS-unsigned.ipa) 已包含连接配置，签名后直接登录。Actions 通用构建与源码默认不包含配置，首次启动输入自己的 Telegram API ID、API Hash 及验证群邀请链接。配置保存在设备钥匙串；Telegram 会话由 TDLib 存在应用沙盒。验证群使用群 ID 摘要核对；自建部署请在 Library.swift 替换为自己群 ID 十进制字符串的 SHA-256 大写十六进制摘要。退出后重启应用重新登录。仅已加入指定群且有非空成员 TAG 的账号可进入聊天浏览。

## 交互与更新

iOS 26 使用原生 Liquid Glass 标签栏、工具栏和操作按钮，iOS 17–18 回退到系统材质。四个标签按 Android 的首页、任务、媒体库、设置组织。任务支持按日期分组及长按多选，隐藏已完成任务不影响媒体库。视频使用系统 AVKit 播放器。媒体库支持单项和多选分享，缓存项目需联网核对账号和文件状态。Wi-Fi 限制作用于下载队列，不阻止 Telegram 登录及缩略图请求。

启动、回到前台（间隔五分钟）、设置手动检查均读取根目录 latest.json。支持独立 ios 对象的 version、url、notes 或同版本 Release 中的 IPA；仅接受本仓库的 IPA 发布链接。没有可用 IPA 时不会要求下载 APK。安装仍需用户自行签名。

发布者执行 bash build.sh 后，在本机环境提供 TG_API_ID、TG_API_HASH、TG_GROUP_INVITE、TG_GROUP_ID 并执行 bash package-release.sh。只上传生成的 TGLocal-release-unsigned.ipa，不要上传未配置的 Actions 产物。发布包内的 LocalConfig.json 可以被任何下载者读取，勿使用不可公开的信息。

## 与 Android 的区别

采用系统分享和文件导出，不提供 Android 常驻下载通知、Miuix 组件库、重复文件扫描和文件重关联。系统挂起应用会限制下载，重启后手动继续任务。卸载前请导出文件。应用锁不加密导出文件。暂未完成真机登录和下载验收。

TDLibFramework 通过固定提交与 SwiftPM 校验和引入；依赖许可见 Sources 中的文本。
