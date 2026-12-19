# 阅读 DUO · 双屏阅读图标重设计

> 按后续反馈改成了「阅读/DUO 两行、阅读拆进书页」的版本，见 [`../duo-redesign-v2/`](../duo-redesign-v2/README.md)。

按 `icon-design` 的流程做的一轮重设计：先确定**一个**核心概念——两块屏幕翻开成书，加上“阅读 DUO”字标；先在纯黑白里把剪影和 48px 校样做成立，再为第二版加入轻柔材质。两版共用同一套几何、书签和字标，便于比较和后续延展。

![两个方向的对比预览](preview.png)

## 01 黑白剪影

![黑白剪影图标](silhouette/icon-1024.png)

- 黑底白形；两块独立的书页屏幕打开成一本书，右页用**真正镂空的书签缺口**点明阅读。
- 只用纯黑白两色，没有渐变、阴影、高光、星芒、气泡或文字装饰。
- `icon-inverse.svg` 是白底黑形的浅色用法；`icon-mono.svg` 是透明底单色 mark，可用于遮罩、水印和单色主题。
- 文件：`silhouette/icon.svg`、`silhouette/icon-inverse.svg`、`silhouette/icon-mono.svg`，以及 1024 / 512 / 256 / 192 / 144 / 96 / 72 / 64 / 48px PNG。

## 02 圆润卡通

![圆润卡通图标](cartoon/icon-1024.png)

- 沿用同一轮廓和字标：左页青蓝、右页珊瑚橙，单光源从左上打下来；16px 侧壁厚度和软阴影只做轻微体积，不做粗描边和挤出字。
- 五官只用简化的白眼球、瞳孔和一条微笑弧线；书签从负形变回一条黄色丝带。
- 背景是深墨蓝渐变，带非常轻的冷暖光晕；没有星芒、轨道线、气泡等额外装饰。
- 文件：`cartoon/icon.svg` 及 1024 / 512 / 256 / 192 / 144 / 96 / 72 / 64 / 48px PNG。
- 另附更克制的点眼变体：`cartoon/alternates/icon-dots.svg` 与 `icon-dots-1024.png`。

## 共用规格

- 画布 1024 × 1024；外轮廓为 n = 5 的超椭圆（256 段）。
- 字形书页左右外边界 184–488 / 536–840，中缝 48；书签缺口位于右页上缘；整体上移 28px 做视觉居中。
- 字标：**阅读** 用 Noto Sans SC Bold 700（154px），**DUO** 用 Outfit SemiBold 600（104px，字距 6px）；全部文字已转成路径，SVG 不依赖字体。
- 色板：青蓝 `#65DCFF` → `#2B6BEF`，珊瑚橙 `#FF8671` → `#F2605C`，书签 `#FFD45A`，奶油白 `#FFF8EF`，深墨蓝 `#101A31`。
- 外轮廓转角外为透明区域；PNG 都是带 alpha 的圆角方形。

## 验证记录

- SVG 均为自包含矢量文件：`text` 元素 0 个，无 `@font-face`，中文和 DUO 都是路径。
- `icon_tool.py audit`：3 个剪影 SVG 和卡通主 SVG 均无结构错误；只有独立品牌图标预期内的提示（硬编码品牌色、内部渐变 / clip 的 id）。
- 在 Chromium（Playwright，DPR 1）里按 1800 × 1300 渲染了 `preview.png`，并检查了 48 / 64 / 144px 在浅底与深底上的实际导出图；48px 下书形和反白版本仍可辨，字标缩成纹理。
- 还没有替换应用资源，也没有做 Android 自适应图标的 foreground / background / monochrome 分层；这两项要在选定方向后再做。

## 重新导出

需要 Node.js、Playwright 和 Chromium；和项目内其他渲染脚本相同的构建机环境：

```bash
NODE_PATH=/tmp/mocktest/node_modules \
PLAYWRIGHT_BROWSERS_PATH=/tmp/pw-browsers \
LD_LIBRARY_PATH=/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib \
node render.cjs
```

`preview.html` 使用 `fonts/` 里的字体子集；Noto Sans SC 和 Outfit 的 SIL OFL 1.1 授权文本在 `licenses/`。
