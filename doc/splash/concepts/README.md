# 启动页概念稿

目标设备：Retroid Pocket Duo 上屏 1920×1080；普通手机竖屏按同一套视觉重排。

最终采用 **方向 B · 深色「上屏开场」**：

- `concept-b-dark.png`：1920×1080 横屏最终稿。
- `concept-b-dark-portrait.png`：1080×2400 竖屏适配稿。
- `concept-a-light.png`：浅色备选方向，保留作记录。

最终文案：

- 主句：**两块屏，一起读。**
- 署名：**阅读·DUO 双屏版**

旧启动页的竖线、红色书本图标、“享受美好时光”、说明小字和公众号文案都不再使用。

已同步进应用：

- `app/src/main/res/layout/activity_welcome.xml`（竖屏）
- `app/src/main/res/layout-land/activity_welcome.xml`（横屏）
- `app/src/main/java/io/legado/app/ui/welcome/WelcomeActivity.kt`
- 主视觉与背景：`app/src/main/res/drawable-nodpi/splash_brand.webp`、`splash_bg_land.webp`、`splash_bg_port.webp`
- 自定义欢迎页的背景、显示文字/主视觉开关仍然沿用原设置，并叠加新版视觉。

视觉源文件在 [`../source/`](../source/)；本轮没有运行 Gradle 构建。
