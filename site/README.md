# 阅读·DUO 发布页

发布页已部署在 Cloudflare Pages：

```text
https://legado-duo.pages.dev/
```

它由静态资源和一个同源的 Pages Function（`_worker.js`）组成：页面从 GitHub Release 读取版本信息，APK 下载也经过 Cloudflare，不再把主下载按钮直接指向 GitHub。

本地预览静态资源：

```bash
python3 -m http.server 4173 --directory site
```

打开 `http://127.0.0.1:4173/`。本地没有 Pages Function 时，`/api/latest` 和 `/download/...` 会走静态兜底；主下载按钮的静态兜底指向已部署的 Pages 中转地址，所以依然可以下载。

## 内容

- 首屏设备图：`assets/device-crop.webp`，由 `doc/promo/renders/rpduo-device.png` 裁切而来。
- 掌机展示图：`assets/studio.webp`，来自 `doc/promo/renders/rpduo-studio.png`。
- 功能预览图：`assets/previews/reading.webp`、`shelf.webp`、`discover.webp`、`music.webp`。当前使用仓库里的宣传渲染图作为占位，建议替换为最新的 4:5 实机截图。
- QQ 交流群：群号 `1128436730`，二维码来自 `app/src/main/res/drawable-nodpi/dual_about_qq_qr.png`。
- 微信赞赏码：`assets/donate.png`，来自 `app/src/main/res/drawable-nodpi/dual_about_donate_qr.png`。
- 字体只保留了页面实际用到的字形，授权文件都在 `assets/fonts/`。

## 下载与中转

`config.js` 把页面接到同源的：

```js
window.DUO_RELEASE_API = "/api/latest";
```

`app.js` 请求这个地址后，会更新版本号、发布日期、体积、下载地址和更新日志链接。下载链接指向：

```text
https://legado-duo.pages.dev/download/<tag>/legado_app_<version>.apk
```

实际的 Worker 逻辑在 `cloudflare/legado-relay/worker.js`，同一份代码复制为 `site/_worker.js`。它：

- 通过 GitHub Release 的 `latest` 跳转和 Atom feed 获取版本信息，不依赖匿名 GitHub API 配额；
- 配置 `GITHUB_TOKEN` 后自动改用 GitHub API；
- 将 APK 从 GitHub Release 代理到 Cloudflare，支持 `Range` 断点请求并缓存版本化资源；
- 只接受 `legado_app_*.apk` 资产，不接受任意远程 URL；
- 元数据缓存 5 分钟。

如果以后把中转迁到独立 Worker 或自定义域名，修改 `config.js` 为完整 URL，并同步更新 `_headers` 里的 `connect-src`。`index.html` 里的静态下载地址也应一起更新。

## 历史版本与 App 接口

- `https://legado-duo.pages.dev/history.html`：历史版本页面，调用 `/api/releases` 渲染版本列表、更新说明和 Cloudflare 下载按钮。
- `GET /api/releases`：历史版本列表，返回 `releases` 数组；没有 `GITHUB_TOKEN` 时读取 GitHub Releases Atom feed（最近 10 个版本），有 Token 时使用 GitHub API 读取更多版本。
- `GET /api/update`：App 版本检查接口。可带 `currentVersion` 或 `version` 查询参数，返回最新稳定版、下载地址、大小、SHA-256、更新说明以及 `hasUpdate`。
- `GET /api/latest`：页面继续使用的版本元数据接口。

GitHub Release 本身不包含 Android `versionCode`，所以接口使用 `versionName` 做版本判断；App 也可以直接传入当前版本名，由接口返回 `hasUpdate`。字段说明见 [API.md](../cloudflare/legado-relay/API.md)。

接口有缓存兜底：Worker 会保留一份 30 天的旧数据，GitHub 临时不可达时先返回旧数据并后台刷新；如果连旧缓存也没有，则使用站点内置的 `latest-fallback.json` / `releases-fallback.json` 快照。历史版本页在接口完全失败时还会直接读取 `releases-fallback.json`，因此不会再出现整页「版本列表暂时没有读到」。发布新版本后，如希望内置快照也同步到新版本，需要重新生成这两个 JSON 并重新部署页面。

## 部署

Cloudflare Pages 项目名：`legado-duo`。仓库根目录执行：

```bash
CLOUDFLARE_ACCOUNT_ID=... \
CLOUDFLARE_API_TOKEN=... \
PAGES_PROJECT=legado-duo \
python3 cloudflare/legado-relay/deploy_pages.py
```

脚本需要 `requests` 和 `blake3`（见 `cloudflare/legado-relay/requirements.txt`）。它会把 `site/` 静态资源和 `_worker.js` 作为 Direct Upload 发布，并排除 `README.md`。

更新 `cloudflare/legado-relay/worker.js` 后，需要同步复制：

```bash
cp cloudflare/legado-relay/worker.js site/_worker.js
```

`_headers` 已设置基础安全头和静态资源缓存；`og:image` 目前指向 `https://legado-duo.pages.dev/assets/og-cover.jpg`，换自定义域名时一起修改。

## 与 App 的关系

App 的「关于」页已经提供 QQ 群入口和微信赞赏码；这个发布页展示同样的社区入口，不修改 APK 逻辑。
