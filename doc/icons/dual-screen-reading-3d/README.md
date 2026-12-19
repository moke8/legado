# 双屏阅读 · 糖果 3D 图标

> 按 icon-design 流程重做的「黑白剪影 + 圆润卡通」两版见 [`../duo-redesign/`](../duo-redesign/README.md)。

参考所给卡通图标做的新版应用图标：厚白边、软糖高光、Q 版双屏角色，顶部是醒目的 **“阅读 DUO”** 字标。

![预览](preview.png)

## 设计说明

- **风格**：延续参考图的圆润 3D 软糖质感，用高饱和蓝色底、厚白描边、通透屏幕高光和柔和投影做出体积感；右侧星芒、气泡和环形虚线保留一点科技趣味。
- **双屏阅读**：两块屏幕像一本打开的书，左边青蓝屏带半眯眼的“专注阅读”表情，右边荧光绿屏是睁大眼睛的“好奇搭档”，中间用白色书脊与两颗铰链扣相连；左屏上的黄色书签和两屏上的文字线条都在提示“阅读”。
- **字标**：顶部直接写 **阅读** 与 **DUO**，白色字面 + 深蓝描边和挤出立体层，DUO 用阳光黄呼应星芒与书签。中文字体为 Noto Sans SC Black，DUO 为 Fredoka Bold。
- **小尺寸**：字标和两块屏幕色块在 48px 下仍保持轮廓；文字笔画会变细，建议正式桌面图标使用 144px 及以上尺寸。

## 配色

| 颜色 | 色值 | 用途 |
| --- | --- | --- |
| 青蓝 | `#65DCFF` | 左屏、背景高光 |
| 荧光绿 | `#89F04E` | 右屏 |
| 阳光黄 | `#FFD22E` | DUO、书签、星芒 |
| 描边蓝 | `#0B3F9F` | 字标描边、表情线条 |
| 深空底 | `#0A1222` | 预览展示底色 |

## 文件

| 文件 | 说明 |
| --- | --- |
| [`icon.svg`](icon.svg) | 1024 × 1024 矢量母版；文字已转为路径，不依赖外部字体 |
| [`icon-1024.png`](icon-1024.png) | 1024px 透明圆角方形 PNG |
| [`icon-512.png`](icon-512.png) | 512px |
| [`icon-256.png`](icon-256.png) | 256px |
| [`icon-192.png`](icon-192.png) | 192px，Android xxxhdpi |
| [`icon-144.png`](icon-144.png) | 144px，Android xxhdpi |
| [`icon-96.png`](icon-96.png) | 96px，Android xhdpi |
| [`icon-72.png`](icon-72.png) | 72px，Android hdpi |
| [`icon-64.png`](icon-64.png) | 64px，桌面图标 / 预览 |
| [`icon-48.png`](icon-48.png) | 48px，Android mdpi |
| [`preview.png`](preview.png) | 1600 × 1000 预览板，含深浅桌面与 144 / 72 / 48px 对比 |
| [`preview.html`](preview.html) | 预览板源文件 |
| [`render.cjs`](render.cjs) | 重新导出全部 PNG 与预览板的 Playwright 脚本 |
| [`preview-display.woff`](preview-display.woff)、[`preview-body.woff`](preview-body.woff)、[`preview-duo.woff`](preview-duo.woff) | 预览板使用的字体子集 |

字体授权：Noto Sans SC 与 Fredoka 均为 SIL Open Font License 1.1，见 [`licenses/`](licenses)。

## 使用说明

当前只交付设计资产，尚未替换应用内现有 `@mipmap/ic_launcher` 或启动图标选项。图标圆角外为透明区域，可直接用于桌面图标、应用商店展示或宣传物料；若要作为 Android 自适应图标上线，需要按 108dp 画布和安全区再拆分前景 / 背景 / 单色层。

## 重新渲染

需要 Node.js、Playwright 和 Chromium；若使用和其他宣传图脚本相同的构建机环境：

```bash
NODE_PATH=/tmp/mocktest/node_modules \
PLAYWRIGHT_BROWSERS_PATH=/tmp/pw-browsers \
LD_LIBRARY_PATH=/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib \
node render.cjs
```
