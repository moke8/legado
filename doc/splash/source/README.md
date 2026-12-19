# 启动页视觉源文件

- `brand-art.svg`：从图标母稿 `doc/icons/duo-redesign-v3/concept/square/icon.svg` 去掉背景后得到的主视觉，应用资源导出为 1600×1583 的透明 WebP。
- `bg-land.html`、`bg-port.html`：横屏 1920×1080 / 竖屏 1080×2400 的暗色背景、光晕和细圆环源文件。

应用里的 `splash_bg_land.webp`、`splash_bg_port.webp` 由上述 HTML 导出；角色、阅读和 DUO 的布局由 Android 布局与 `WelcomeActivity.kt` 按屏幕尺寸等比缩放。
