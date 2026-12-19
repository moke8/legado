# 双屏阅读应用图标

> 后续按参考图风格追加了「软糖 3D + 阅读 DUO 字标」版本，见 [`../dual-screen-reading-3d/`](../dual-screen-reading-3d/README.md)。

为「阅读·DUO 双屏版」设计的方形桌面图标：两块发光屏幕像翻开的两页书，中缝是发光书脊，页面上有阅读文本、进度条和书签。

## 设计要点

- **双屏 + 阅读**：两块独立屏幕面板形成翻开的书；右侧书签和两页文本线强调阅读属性，底部进度条带出阅读进度。
- **科技感**：深空蓝黑底、青蓝 `#77E7FF` 与珊瑚橙 `#FF7E66` 双色霓虹、发光中缝、轨道环和细网格。
- **小尺寸可读**：48px 下仍能分辨左右两块屏幕、冷暖双色和中缝；文字线条在缩小后退为纹理，不依赖细节辨认。
- **品牌衔接**：保留「阅读·DUO」的暖橙红识别，并用青蓝补足科技感，和旧版橙色卷轴图标有明显区分。

## 文件

| 文件 | 说明 |
| --- | --- |
| [`icon.svg`](icon.svg) | 1024 × 1024 矢量母版，可无损缩放和改色 |
| [`icon-1024.png`](icon-1024.png) | 透明圆角方形 PNG，1024px，适合应用商店 / 设计稿 |
| [`icon-512.png`](icon-512.png) | 512px |
| [`icon-192.png`](icon-192.png) | 192px，Android xxxhdpi 启动图标尺寸 |
| [`icon-48.png`](icon-48.png) | 48px，小尺寸辨识度检查 / 桌面快捷方式 |
| [`preview.png`](preview.png) | 1600 × 1000 预览板，含 192 / 64 / 48px 在深浅背景上的对比 |
| [`preview.html`](preview.html) | 预览板源文件 |
| [`render.cjs`](render.cjs) | 重新导出 PNG 与预览板的 Playwright 脚本 |

## 使用说明

当前只交付设计资产，尚未替换应用内现有 `@mipmap/ic_launcher` 或启动图标选项。若要作为 Android 自适应图标上线，需要再按 108dp 画布和安全区拆分前景 / 背景 / 单色层，并重新生成 `mipmap-anydpi-v26` 资源。

图标本身不含文字，主体在圆角方形安全区内留有边距，可直接用于桌面图标、应用商店展示或宣传物料；圆角外为透明区域。

## 重新渲染

需要 Node.js、Playwright 和 Chromium；若使用和其他宣传图脚本相同的构建机环境：

```bash
NODE_PATH=/tmp/mocktest/node_modules \
PLAYWRIGHT_BROWSERS_PATH=/tmp/pw-browsers \
LD_LIBRARY_PATH=/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib \
node render.cjs
```
