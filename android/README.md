# Android

JDK 17，Android SDK 37。进入 android 目录，在用户级 ~/.gradle/gradle.properties 或环境变量提供 TG_API_ID、TG_API_HASH、TG_GROUP_ID、TG_GROUP_INVITE（验证群数字 ID 和邀请链接）。未配置时可编译，但不能登录和验证。编译值可从 APK 提取，不要分发包含私人配置的构建。

运行 ./gradlew :app:testDebugUnitTest :app:assembleDebug，Windows 使用 gradlew.bat。release 构建未配置私人签名，自行签名的 APK 无法覆盖官方版本。自行分发时请在 gradle.properties 更改或清空 TG_LOCAL_GITHUB_REPOSITORY，避免接收签名不匹配的官方更新。
