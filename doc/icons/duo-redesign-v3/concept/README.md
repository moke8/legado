# 双屏阅读图标 · v3 设计记录

参考新方向：**白底柔光圆角方、薰衣草蓝紫渐变、大块角色 + 珊瑚小角色叠放、厚白描边、极简五官、非对称构图**。不再使用书页造型。

双屏阅读做成两个重叠的屏幕搭子；「阅读」放进主屏幕角色的身体里，字一大一小、一高一低错落放置；「DUO」独立成第二行。这一轮给**右边的珊瑚小人手里加了一本摊开的橙色书**，两只小手扶在书页边缘，继续保留角色后方的小橙耳朵。

三个方案共用同一造型，只调整字色和 DUO 字体：

- **A** `option-a-white-smiley.svg`：白色「阅读」+ 得意黑斜体 DUO，动感更强。
- **B** `option-b-ink-smiley.svg`：深墨「阅读」+ 得意黑斜体 DUO，小尺寸辨识度更高。
- **C** `option-c-white-outfit.svg`：白色「阅读」+ 圆润 Outfit DUO，更接近参考图的软萌气质（推荐方向）。

见 [concept-sheet.png](concept-sheet.png)。

## 最终选定

最终采用：

- 排版：方案 A，白字「阅读」融入主屏幕角色，DUO 在第二行。
- DUO 字形：第二轮 `duo-options/round-2/` 的 **02 Luckiest Guy**，蓝紫 → 珊瑚橙渐变 + 白色贴纸描边。
- 交付母稿：[`square/icon.svg`](square/icon.svg)，方形安全版，背景满版到边，关键内容在中央安全区。

已写入应用的默认图标资源（`app/src/main/res/mipmap-*`、`mipmap-anydpi-v26/ic_launcher.xml` 和 `app/src/main/ic_launcher-web.png`），未运行编译。切换图标里的 `launcher1`–`launcher6` 仍是原来的六个图标。

## 说明

- 「阅读」使用得意黑（Smiley Sans Oblique）转曲；授权文本在 `licenses/SmileySans-OFL.txt`。
- DUO 使用 Luckiest Guy 转曲（Apache-2.0）；授权记录在 [`square/licenses/`](square/licenses/)。
- 三个 SVG 的文字都已转成路径，无内嵌字体、无 text 元素，可直接浏览器打开。
- `compact/` 是上一版带白框的构图记录；`duo-options/` 是 DUO 字形的历史比较。
