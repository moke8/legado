# RP DUO × 阅读·DUO 宣传渲染

正式宣传图采用 **官方产品渲染底图 + H5 屏幕内容透视贴合**：机身、按键、材质和光照保留官方产品图的真实感，上下屏里的每一页、每个按钮、每本书则由 H5 绘制后按屏幕透视贴入。纯 H5/CSS 3D 绘制的机身原型也保留在这套文件里，可随时切换查看或继续修改。

![双屏阅读宣传图](renders/preview-reading.jpg)

## 看效果

- 打开 [`index.html`](index.html)：成品总览，点击图片可看原图。
- 打开 [`device.html`](device.html)：机身查看器，默认显示「官方底图 × H5 屏幕」，可切换阅读 / 书架 / 发现 / 音乐四种状态，也可切透明底。
- 打开 [`poster.html`](poster.html)：宣传图渲染器，默认使用官方底图；工具栏可在「当前：官方底图 / 当前：H5 绘制」之间切换。
- 打开 [`media-poster.html`](media-poster.html)：3:4 竖版品牌海报「四重夜曲」，以同一张机身渲染图呈现漫画 / 小说 / 视频 / 追番四种内容形态。
- 打开 [`turbo-poster.html`](turbo-poster.html)：3:4 竖版高能封面「Turbo Pulp」，以超大描边字、放射光束和内容卡片强调 RP DUO × 小说漫画影视 APP 的双屏爽看。
- 打开 [`calibrate.html`](calibrate.html)：屏幕点位校准页，可拖动上下屏四角、直接输入数字并复制 JSON；拖动时显示像素级放大镜；可上传多张图片作为参考层叠加；页面已内嵌官方原图和字体。
- 成品在 [`renders/`](renders/)。

## 成品清单

| 文件 | 内容 | 尺寸 |
| --- | --- | --- |
| [`renders/promo-reading.png`](renders/promo-reading.png) | 双屏阅读：上屏正文，下屏目录 / 朗读 / 界面 / 设置 | 1440×1800 |
| [`renders/promo-shelf.png`](renders/promo-shelf.png) | 书架与详情：上屏书籍详情，下屏封面书架 | 1440×1800 |
| [`renders/promo-discover.png`](renders/promo-discover.png) | 发现好书：上屏书籍详情，下屏新书榜 | 1440×1800 |
| [`renders/promo-music.png`](renders/promo-music.png) | 阅读之外：上屏阅读，下屏黑胶唱片播放器 | 1440×1800 |
| [`renders/promo-fourfold.png`](renders/promo-fourfold.png) | 品牌海报「四重夜曲」：漫画 / 小说 / 视频 / 追番，四种叙事一块双屏 | 1440×1920 |
| [`renders/promo-turbo.png`](renders/promo-turbo.png) | 高能封面「Turbo Pulp」：RP DUO × 小说漫画影视 APP，双屏爽看 | 1440×1920 |
| [`renders/rpduo-device.png`](renders/rpduo-device.png) | 透明底机身（官方底图 × H5 屏幕），可直接合成 | 1600×1400 |
| [`renders/rpduo-studio.png`](renders/rpduo-studio.png) | 棚拍底机身 | 1600×1400 |

`renders/preview-*.jpg` 是 720×900（四张场景图）和 720×960（四重夜曲、Turbo Pulp）的预览图，不用于投放。

## 3:4 品牌海报

![四重夜曲 3:4 海报](renders/preview-fourfold.jpg)

[`media-poster.html`](media-poster.html) 是独立的 3:4 竖版海报，复用同一张透明机身渲染图，以四列色场、四种纹样和四个编号索引，呈现漫画、小说、视频、追番四种内容形态。视觉手记见 [`design/fourfold-nocturne.md`](design/fourfold-nocturne.md)。

## Turbo Pulp 3:4 封面

![Turbo Pulp 3:4 海报](renders/preview-turbo.jpg)

[`turbo-poster.html`](turbo-poster.html) 是一张独立的高能视频封面式海报：用红色斜体 RP DUO 字标、超粗描边的中文大标题和红色胶囊丝带，把「小说漫画影视」与「双屏爽看」压成第一眼就能读完的三行；左下的两本书封与右侧的视频卡由 H5 自身的 `coverSVG()` 和一张原创播放卡组成，机身仍是同一张「官方底图 × H5 屏幕」透明渲染图。视觉手记见 [`design/turbo-pulp.md`](design/turbo-pulp.md)。

## 两条机身路线

### A. 正式成图：官方底图 + H5 屏幕（默认）

1. [`screen.html`](screen.html) 用与设备内相同的 H5 页面渲染上、下屏屏幕板；`scripts/render-screens.cjs` 以 2 倍分辨率导出到 `assets/device/screens/`。
2. `scripts/compose-device.py` 从官方渲染图里扣出设备（去掉白底和原屏幕内容），再用单应性透视把高分辨率屏幕板贴进上、下屏；透明机身输出到 `assets/device/rpduo-{scene}.png`。
3. `poster.html` 把透明机身放进场景背景，叠加投影、玻璃反光和宣传文案；`device.html` 也使用这组透明机身。
4. `scripts/render.cjs` 导出 4 张 1440×1800 海报和 1600×1400 的机身 PNG。

这条路线保留了真实材质、按键、倒角和光照，设备本体不再由 CSS 模拟；代价是机身角度固定为官方渲染图的角度，不能再任意旋转。

### B. 纯 H5 机身原型（可切换）

`device.html` 和 `poster.html` 工具栏里的「H5 绘制」会切到纯 HTML + CSS 3D 机身：

- 底座 `1320×720`，上盖 `1120×620`；底座绕 X 轴转 `54°`，上盖相对底座转 `-45°`。
- 整个设备再绕 Z 轴转 `-15°`、绕 Y 轴转 `17°`，配合 `perspective: 2600px` 形成三分之四视角。
- 上盖、底座、前/左/右/顶边厚度、铰链、D-pad、双摇杆、ABXY、Start/Select、扬声器、USB-C、耳机孔、侧面按键、LED 和 `rpduo` 字标都是独立 CSS 元素。
- 这个版本适合做结构示意、交互原型或改角度；它的材质和光照只做到风格化，达不到官方底图的照片级真实感。

宣传图背景中的夕照、书架晨光、金色光晕和黑胶唱片由内联 SVG 绘制。

## 重新导出

需要 Playwright + Chromium，以及 Python 的 Pillow + NumPy。当前构建机上这些依赖位于 `/tmp/mocktest/node_modules`、`/tmp/pw-browsers`、`/tmp/xlibs`、`common/tools/pillow` 和 `common/tools/numpy`，`scripts/render.sh` 已经写好对应路径，直接运行：

```bash
cd legado/doc/promo
bash scripts/render.sh
```

如果 Playwright 装在别处：

```bash
export NODE_PATH=/path/to/node_modules
export PLAYWRIGHT_BROWSERS_PATH=/path/to/ms-playwright
node scripts/render-screens.cjs     # 重新渲染 8 张屏幕板
python3 scripts/compose-device.py   # 把屏幕贴进官方机身底图
node scripts/render.cjs             # 导出海报 + 机身
node scripts/render-media-poster.cjs # 导出 3:4 品牌海报
node scripts/render-turbo-poster.cjs # 导出 3:4 Turbo Pulp 封面
```

`scripts/compose-device.py` 需要能 import `PIL` 和 `numpy`；按实际环境设置 `PYTHONPATH`。

也可以直接用浏览器截图：

- `poster.html?export=1&scene=reading|shelf|discover|music` → 1440×1800 整页（官方底图）
- `poster.html?export=1&scene=reading&device=css` → 同上，但使用纯 H5 机身
- `media-poster.html` → 1440×1920 四重夜曲海报
- `turbo-poster.html` → 1440×1920 Turbo Pulp 封面
- `device.html?export=1&scene=reading` → 1600×1400 棚拍底（官方底图）
- `device.html?export=1&scene=reading&bg=transparent` → 1600×1400 透明底（官方底图）
- `device.html?export=1&scene=reading&device=css` → 纯 H5 机身版本

透明底导出时需要在截图工具里开启透明背景（Playwright 的 `omitBackground: true`）。

## 改内容

- **改宣传语文案**：`scripts/rpduo.js` 里的 `SCENES`，每个场景有 `eyebrow / title / sub / chips`。
- **改上、下屏界面**：`scripts/rpduo.js` 里的 `topBookDetail`、`topReader`、`topDiscover`、`bottomShelf`、`bottomDiscover`、`bottomReading`、`bottomMusic`。改完屏幕 UI 后要重新运行 `render-screens.cjs` 和 `compose-device.py`，或直接运行 `bash scripts/render.sh`，否则海报里仍是旧的屏幕板。
- **改书封、唱片、App 图标**：`BOOKS`、`coverSVG()`、`albumSVG()`、`appIcon()`；App 图标文件在 `assets/app-icon.png`，来自正式 Launcher 图标。
- **改海报背景**：`scripts/poster.js` 里的 `artReading / artShelf / artDiscover / artMusic`，以及 `styles/poster.css`。
- **改四重夜曲海报**：`media-poster.html` 和 `styles/media-poster.css`；文案、四列标签与四种纹样都在里面。
- **改 Turbo Pulp 封面**：`turbo-poster.html` 和 `styles/turbo-poster.css`；标题文字在 `.rp-line / .cat-line / .sao-line` 的 `data-text` 里，书封与视频卡在页面内。
- **改官方机身底图**：替换 `assets/device/official-render.webp`，并在 `scripts/compose-device.py` 里调整 `CROP` 与 `QUADS` 的屏幕四角坐标，再重新合成。
- **校准屏幕四角**：打开 `calibrate.html`，把上下屏的 8 个点拖到目标位置并复制 JSON；依据这些点位更新 `scripts/compose-device.py` 里的 `QUADS`（下屏还对应 `CLEAN_QUADS`），再重新合成。
- **改 H5 机身角度、比例**：`styles/poster.css` 或 `styles/device.css` 里 `.rpduo-viewport` 的 `--rpduo-scale / --rpduo-rz / --rpduo-ry / --rpduo-dx / --rpduo-dy`。
- **改官方机身在海报里的位置、大小**：`styles/poster.css` 里 `.scene-card .device-photo` 的 `height` 和 `transform`。
- **换字体**：替换 `assets/fonts/NotoSansSC.ttf`、`NotoSerifSC.ttf`，或改 `styles/rpduo.css` 的 `@font-face`。

## 目录

```text
doc/promo/
├── index.html                 成品总览
├── device.html                机身查看器（官方底图 / H5 绘制）
├── poster.html                宣传图渲染器
├── media-poster.html          3:4 品牌海报「四重夜曲」
├── turbo-poster.html          3:4 高能封面「Turbo Pulp」
├── calibrate.html             屏幕点位校准页（自包含）
├── screen.html                单块屏幕板的渲染页
├── assets/
│   ├── app-icon.png           阅读·DUO 正式 Launcher 图标（来自 app/src/main/ic_launcher-web.png）
│   ├── fonts/                 思源黑体 / 宋体、DM Mono、Work Sans 与站酷庆科黄油体
│   └── device/
│       ├── official-render.webp      官方机身底图（用户提供）
│       ├── screens/                  8 张 2x 屏幕板（H5 渲染）
│       └── rpduo-{scene}.png         4 张透明机身（官方底图 + H5 屏幕）
├── renders/                   最终 PNG + 预览 JPG
├── scripts/
│   ├── rpduo.js               屏幕 UI、封面、场景数据、纯 H5 机身
│   ├── device.js              机身查看器交互
│   ├── poster.js              海报排版与场景插画
│   ├── render-screens.cjs     导出上下屏屏幕板
│   ├── compose-device.py      去底、旧屏幕覆盖、屏幕透视贴入
│   ├── render.cjs             Playwright 批量导出
│   ├── render-media-poster.cjs 3:4 品牌海报导出
│   ├── render-turbo-poster.cjs 3:4 Turbo Pulp 封面导出
│   ├── make-previews.py       生成总览页用的 720×900 预览
│   └── render.sh              当前构建机的一键导出脚本
├── design/
│   ├── fourfold-nocturne.md   「四重夜曲」视觉设计手记
│   └── turbo-pulp.md          「Turbo Pulp」视觉设计手记
└── styles/
    ├── rpduo.css              H5 机身 3D 样式
    ├── screens.css            上下屏 UI 样式
    ├── poster.css             海报样式
    ├── media-poster.css       3:4 品牌海报样式
    ├── turbo-poster.css       3:4 Turbo Pulp 封面样式
    ├── device.css             机身查看器样式
    └── gallery.css            总览页样式
```

## 说明与边界

- 正式宣传图里的机身底图来自你提供的 **Retroid Pocket Duo 官方渲染图**；正式对外投放前请确认该素材的使用范围与授权。屏幕 UI、书封、图标和场景背景是这套 H5 自己绘制的。
- 官方渲染图本身是 1200×1200，机身区域约 680px 宽；合成时按 2 倍工作分辨率处理，最终海报中的屏幕板是高分辨率 H5 渲染，机身细节会有轻微放大。当前素材下这是清晰度上限。
- 应用名按仓库现有信息取为 **阅读·DUO**（Legado 双屏版）；掌机名按需求写作 **RP DUO / rpduo**。如果正式名称不同，改 `SCENES` 和 `appIcon()` 即可。
- 海报和页面里的 App 图标已经换成正式的 Launcher 图标：`assets/app-icon.png` 取自 `app/src/main/ic_launcher-web.png`。
- 书封与唱片封面是 H5 原创的 SVG 插画，不是出版社或唱片公司的原始封面；书名、作者和正文参考了实机照片。
- 屏幕里的界面是宣传用 H5 重绘，不是 APK 截图；真实安装包的排版可能略有差异。
- 进度数字（累计阅读 9 分钟、第 1 / 2123 章等）沿用参考照片中的演示数据，可在 `rpduo.js` 中替换。
- 你发的实机照片只用于观察外观与界面，未放进仓库（其中包含个人邮箱、服务器地址等信息）；纯 H5 机身也不是官方 CAD/3D 模型。
- 字体包括 Noto Sans SC / Noto Serif SC、DM Mono、Work Sans 与站酷庆科黄油体，均使用 SIL Open Font License 1.1；许可文本与来源见 `assets/fonts/README.md`。
