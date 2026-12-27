# legado-duo-relay

Cloudflare 中转：以 `moke8/legado` 的 GitHub Release 为唯一版本源，提供版本信息和 APK 下载。同一份 `worker.js` 既能：

- 作为 Cloudflare Pages 的 `_worker.js` 运行（当前发布页使用这条路线，地址 `https://legado-duo.pages.dev/`）；
- 作为独立 Worker 运行（当前有一个 `legado-duo-relay.moke.workers.dev` 端点）。

中国大陆访问 `workers.dev` 往往被 DNS 污染，所以正式发布页使用 `legado-duo.pages.dev`，而不是 Workers 域名。

## 端点

- `GET /api/latest` — 最新版本元数据，字段保持 GitHub Release 结构；APK 的 `browser_download_url` 指向本中转。
- `GET /api/releases` — 历史版本列表（页面用）。
- `GET /api/update` — App 版本检查接口；可传 `currentVersion` 获得 `hasUpdate`。
- `GET /download/latest` — 通过 Cloudflare 下载最新 APK。
- `GET /download/<tag>/<file>` — 通过 Cloudflare 下载指定版本 APK。
- `GET /health` — 健康检查。

只接受 `legado_app_*.apk`，不支持任意 URL 代理。版本化下载支持 `Range` 和 Cloudflare 缓存。

## 版本来源

未配置 `GITHUB_TOKEN` 时，Worker 使用 GitHub 网页的 `releases/latest` 跳转、`releases.atom` 和资源的 HEAD 请求获取版本，从而避开匿名 GitHub API 的 60 次/小时限制。配置了 `GITHUB_TOKEN` 后改用 GitHub REST API，历史版本也可超过 Atom feed 的最近 10 条。

GitHub 元数据在 Worker 内缓存 5 分钟，并保留 30 天的旧数据副本；GitHub 临时失败时优先返回旧数据。页面还内置了 `site/latest-fallback.json` 和 `site/releases-fallback.json` 作为最后兜底，正常运行时仍以 GitHub Release 为准。

## 发布页

发布页在仓库 `site/`，使用命令发布到 Cloudflare Pages：

```bash
CLOUDFLARE_ACCOUNT_ID=... \
CLOUDFLARE_API_TOKEN=... \
PAGES_PROJECT=legado-duo \
python3 cloudflare/legado-relay/deploy_pages.py
```

脚本依赖 `requests` 和 `blake3`，见 `requirements.txt`。它用 Pages Direct Upload 上传静态资源、`_headers` 和 `_worker.js`。

## 独立 Worker

```bash
wrangler deploy
```

也可以使用 Cloudflare API 上传 `worker.js`。独立 Worker 的 `workers.dev` 地址在中国大陆可能无法解析；要对外使用，需要绑定一个托管在 Cloudflare 的自定义域名/路由。

## 可选 GitHub Token

```bash
wrangler secret put GITHUB_TOKEN
```

Token 只用于 GitHub REST API 请求，不会暴露给客户端。没有 Token 时也能工作，只是每次缓存过期后需要访问 GitHub 网页和 Atom feed。

接口字段和 App 调用示例见 [API.md](./API.md)。
