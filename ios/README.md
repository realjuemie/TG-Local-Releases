# TG Local · iOS 预览版

iOS 17+，SwiftUI + TDLib。登录后可使用消息链接批量下载、验证群资格和 TAG、五类聊天与搜索、媒体分页和多选、下载暂停与继续、本地媒体预览和分享、主题与系统应用锁。仅支持允许保存的图片、视频、动画和文档。

## 构建与安装

在 GitHub Actions → SwiftUI IPA → Run workflow，选择 main。成功后从该次运行的 Artifacts 下载 TGLocal-iOS-unsigned，解压得到 IPA。公开仓库标准 macOS runner，无需 Apple 证书即可编译。产物保留 7 天。未签名 IPA 不能直接安装，不代表 App Store 或 TestFlight 发布。

本地：在 Mac 上安装 Xcode 16 或更高版本、XcodeGen（brew install xcodegen），运行 bash build.sh。打开生成的 TGLocal.xcodeproj，选择自己的 Team 和唯一 Bundle ID，开启自动签名，连接 iPhone 运行。个人团队签名有有效期和设备限制。勿将证书提交到仓库。

首次启动输入自己的 Telegram API ID、API Hash 及验证群邀请链接。配置保存在设备钥匙串；Telegram 会话由 TDLib 存在应用沙盒。验证群使用群 ID 摘要核对；自建部署请在 Library.swift 替换为自己群 ID 十进制字符串的 SHA-256 大写十六进制摘要。退出后重启应用重新登录。仅已加入指定群且有非空成员 TAG 的账号可进入聊天浏览。

## 与 Android 的区别

使用系统 Quick Look 和分享菜单。没有移植 Android 自定义播放器全部手势、主题库、常驻下载通知、目录自动分类、重复文件扫描及完整筛选。系统挂起应用会限制下载，重启后手动继续任务。卸载前请导出文件。应用锁不加密导出文件。暂未完成真机登录和下载验收。

TDLibFramework 通过固定提交与 SwiftPM 校验和引入；依赖许可见 Sources 中的文本。
