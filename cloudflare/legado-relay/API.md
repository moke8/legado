# 版本接口

部署地址：

```text
https://legado-duo.pages.dev
```

所有接口只读、支持 CORS，不需要鉴权。版本信息以 GitHub Release 为唯一来源，APK 通过 Cloudflare 中转下载。

## GET /api/update

App 版本检查。

可选查询参数：

- `currentVersion` 或 `version`：当前 App 的 `versionName`，例如 `3.26.122403`。

示例：

```bash
curl "https://legado-duo.pages.dev/api/update?currentVersion=3.26.122403"
```

响应示例：

```json
{
  "versionName": "3.26.122522",
  "tagName": "v3.26.122522",
  "publishedAt": "2026-12-25T14:13:37Z",
  "updateLog": "阅读·DUO v3.26.122522\n\n书源分类\n\n• ...",
  "downloadUrl": "https://legado-duo.pages.dev/download/v3.26.122522/legado_app_3.26.122522.apk",
  "fileName": "legado_app_3.26.122522.apk",
  "size": 16912832,
  "sha256": "d8b32dbc233785473beb4f4d677e130e931fa2b54c9e7429c0f4120909b10473",
  "releaseUrl": "https://github.com/moke8/legado/releases/tag/v3.26.122522",
  "currentVersion": "3.26.122403",
  "hasUpdate": true
}
```

字段：

| 字段 | 说明 |
| --- | --- |
| `versionName` | 最新稳定版版本名，也是 Android 的 `versionName` 格式 |
| `tagName` | GitHub Release tag |
| `publishedAt` | 发布时间（UTC） |
| `updateLog` | 纯文本更新说明 |
| `downloadUrl` | Cloudflare 中转下载地址 |
| `fileName` | APK 文件名 |
| `size` | 字节数，未知时为 `null` |
| `sha256` | APK SHA-256（去掉 `sha256:` 前缀），未知时为 `null` |
| `releaseUrl` | GitHub Release 页面 |
| `currentVersion` | 仅当请求传入当前版本时出现 |
| `hasUpdate` | 仅当请求传入当前版本时出现；按数字段比较版本号 |

注意：GitHub Release 元数据里没有 Android 的 `versionCode`，所以接口不返回 `versionCode`，使用 `versionName` 做版本判断。建议 App 传 `currentVersion` 让接口计算 `hasUpdate`，或者自己按 `versionName` 比较。

## GET /api/releases

历史版本列表，按发布时间倒序。

```json
{
  "releases": [
    {
      "tagName": "v3.26.122522",
      "versionName": "3.26.122522",
      "name": "阅读·DUO v3.26.122522",
      "publishedAt": "2026-12-25T14:13:37Z",
      "prerelease": false,
      "notes": "阅读·DUO v3.26.122522\n\n...",
      "releaseUrl": "https://github.com/moke8/legado/releases/tag/v3.26.122522",
      "fileName": "legado_app_3.26.122522.apk",
      "downloadUrl": "https://legado-duo.pages.dev/download/v3.26.122522/legado_app_3.26.122522.apk",
      "size": null,
      "sha256": null
    }
  ],
  "total": 5
}
```

没有配置 `GITHUB_TOKEN` 时，最多返回 GitHub Releases Atom feed 中的最近 10 个版本，部分 `size` / `sha256` 为 `null`；配置 `GITHUB_TOKEN` 后改用 GitHub API，可获得更完整的历史和 APK 资产信息。

## GET /api/latest

发布页使用的版本元数据，返回 GitHub Release 结构，其中 `assets[].browser_download_url` 已改写为 Cloudflare 中转地址。

## 缓存

- 版本元数据和历史列表在 Worker 内缓存 5 分钟。
- Worker 同时保留 30 天的旧数据；GitHub 临时不可达时返回旧数据并在后台刷新。
- 没有旧缓存时使用 `site/latest-fallback.json` / `site/releases-fallback.json` 内置快照兜底。
- 版本化的 APK 下载路径按版本缓存，并支持 `Range` / `206`。
