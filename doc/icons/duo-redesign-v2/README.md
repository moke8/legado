# 阅读 DUO · 两行字标版

按后续反馈调整：**阅读和 DUO 分成两行**。其中“阅”“读”两个字直接拆进两块书页屏幕里——第一行就是图标本身，DUO 独立成为第二行字标，不再需要额外的字标行。

![两版对比预览](preview.png)

## 01 黑白剪影

![黑白剪影图标](silhouette/icon-1024.png)

- 两块白色书页各承载一个汉字：`阅` 在左屏、`读` 在右屏；字从书页里真正镂空（SVG mask），不是叠在黑底上的黑字。
- `DUO` 独立成第二行，Outfit Bold、宽字距居中；没有书签、表情、渐变、阴影或装饰图形。
- 文件：`silhouette/icon.svg`、`silhouette/icon-inverse.svg`（白底黑形）、`silhouette/icon-mono.svg`（透明单色），以及 1024 / 512 / 256 / 192 / 144 / 96 / 72 / 64 / 48px PNG。

## 02 圆润卡通

![圆润卡通图标](cartoon/icon-1024.png)

- 同一套字页结构换成浅蓝与蜜桃色的软糖材质；单光源、16px 侧壁厚度和软阴影给出轻微体积。
- `阅`、`读` 用深墨蓝印在书页上；书页下半部留出一对极简小眼睛和微笑，保留圆润卡通的角色感，同时不与大字抢读。
- `DUO` 用阳光黄放在第二行，补齐整个配色的暖色重点；没有重描边、挤出字和装饰元素。
- 文件：`cartoon/icon.svg` 及 1024 / 512 / 256 / 192 / 144 / 96 / 72 / 64 / 48px PNG。

## 共用规格

- 1024 × 1024；n = 5 的超椭圆外轮廓。
- 书页外边界 184–488 / 536–840，整体上移 21px。
- 字页（`阅读`）：Noto Sans SC ExtraBold 800。剪影版 280px；彩色版 250px 并下移到视觉中心 330，给书页下方的眼睛留位置。
- 字标（`DUO`）：Outfit Bold 700，150px，字距 16px，基线 845。
- 所有文字已转成路径；SVG 自包含，不依赖字体。
- 配色：浅蓝页 `#E1FBFF` → `#6BD3FF`，蜜桃页 `#FFF1DE` → `#FF9F84`，书页墨色 `#14213A`，DUO 黄 `#FFD45A`，眼睛白 `#FFFFFF`，深墨蓝底 `#182641` → `#080D1A`。

## 验证记录

- `icon_tool.py audit`：剪影主图、剪影反白、剪影单色和卡通主图均无结构错误；提示项是独立品牌图标预期内的硬编码色、内部渐变 / clip id。
- SVG 内无 `text` 元素、无内嵌字体；导出图和预览都在 Chromium（Playwright，DPR 1）中渲染。
- 检查了 48 / 64 / 144px 在浅底和深底上的实际导出图：48px 下“阅读”仍可辨，DUO 缩成一行小字；深色桌面可换用白底黑形的反白版本。
- 尚未替换应用资源，也没有做 Android 自适应图标的前景 / 背景 / 单色分层。

上一版一行字标（左右书页带表情）保留在 [`../duo-redesign/`](../duo-redesign/README.md) 供对照。

## 重新导出

```bash
NODE_PATH=/tmp/mocktest/node_modules \
PLAYWRIGHT_BROWSERS_PATH=/tmp/pw-browsers \
LD_LIBRARY_PATH=/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib \
node render.cjs
```

`preview.html` 使用 `fonts/` 里的字体子集；Noto Sans SC 和 Outfit 的 SIL OFL 1.1 授权文本在 `licenses/`。
