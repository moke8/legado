const OWNER = "moke8";
const REPO = "legado";
const RELEASE_API = `https://api.github.com/repos/${OWNER}/${REPO}/releases/latest`;
const RELEASE_LATEST = `https://github.com/${OWNER}/${REPO}/releases/latest`;
const RELEASE_ATOM = `https://github.com/${OWNER}/${REPO}/releases.atom`;
const RELEASE_WEB = `https://github.com/${OWNER}/${REPO}/releases`;
const CACHE_KEY = "https://legado-duo-relay.internal/github/latest";
const HISTORY_CACHE_KEY = "https://legado-duo-relay.internal/github/releases-v2";
const STALE_CACHE_KEY = "https://legado-duo-relay.internal/github/latest-stale";
const HISTORY_STALE_CACHE_KEY = "https://legado-duo-relay.internal/github/releases-stale";
const CACHE_SECONDS = 300;
const STALE_CACHE_SECONDS = 30 * 24 * 60 * 60;
const TAG_PATTERN = /^v[0-9A-Za-z._-]{1,80}$/;
const APK_PATTERN = /^legado_app_[0-9A-Za-z._-]+\.apk$/;
const REQUEST_HEADERS = { "User-Agent": "legado-duo-relay/1.0" };

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, HEAD, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Range",
  "Access-Control-Expose-Headers": "Content-Length, Content-Range, Content-Type, Content-Disposition, Accept-Ranges",
};

function json(data, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...CORS_HEADERS,
      ...extraHeaders,
    },
  });
}

function failure(error, message, status = 502) {
  return json({ error, message }, status, { "Cache-Control": "no-store" });
}

async function readCachedJson(cache, url) {
  const response = await cache.match(new Request(url, { method: "GET" }));
  if (!response) return null;
  try {
    return await response.json();
  } catch (_) {
    return null;
  }
}

async function writeCachedJson(cache, url, data, maxAge) {
  await cache.put(
    new Request(url, { method: "GET" }),
    new Response(JSON.stringify(data), {
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": `public, max-age=${maxAge}`,
      },
    }),
  );
}

function isApk(asset) {
  return Boolean(asset && typeof asset.name === "string" && APK_PATTERN.test(asset.name));
}

function fetchWithTimeout(input, init = {}, timeoutMs = 15000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  return fetch(input, { ...init, signal: controller.signal }).finally(() => {
    clearTimeout(timer);
  });
}

function primaryApk(assets) {
  return (assets || []).find(isApk) || null;
}

function versionNameOf(tag) {
  return String(tag || "").replace(/^v/, "");
}

function decodeEntities(input) {
  const named = { amp: "&", lt: "<", gt: ">", quot: '"', apos: "'", nbsp: " " };
  return String(input).replace(/&(#x?[0-9a-fA-F]+|[a-zA-Z]+);/g, (match, code) => {
    if (code[0] === "#") {
      const value = code[1].toLowerCase() === "x" ? parseInt(code.slice(2), 16) : parseInt(code.slice(1), 10);
      return Number.isFinite(value) ? String.fromCodePoint(value) : match;
    }
    return named[code] ?? match;
  });
}

function htmlToText(input) {
  return decodeEntities(input)
    .replace(/<br\s*\/?>/gi, "\n")
    .replace(/<\/(p|div|li|h[1-6]|tr)>/gi, "\n")
    .replace(/<li[^>]*>/gi, "• ")
    .replace(/<[^>]+>/g, "")
    .replace(/\r/g, "")
    .replace(/[ \t]+\n/g, "\n")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

function markdownToText(markdown) {
  return String(markdown || "")
    .replace(/```[\s\S]*?```/g, " ")
    .replace(/`([^`\n]+)`/g, "$1")
    .replace(/!\[[^\]]*\]\([^)]*\)/g, "")
    .replace(/\[([^\]]+)\]\([^)]*\)/g, "$1")
    .replace(/^#{1,6}\s+/gm, "")
    .replace(/^\s*[-*+]\s+/gm, "• ")
    .replace(/^\s*\d+\.\s+/gm, "• ")
    .replace(/[*_~]/g, "")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

function parseAtomFeed(atom) {
  const result = [];
  const entries = atom.match(/<entry>[\s\S]*?<\/entry>/g) || [];
  for (const entry of entries) {
    const link = entry.match(/<link[^>]+href="([^"]+)"/);
    const tagMatch = link && link[1].match(/\/releases\/tag\/([^/?#"]+)/);
    if (!tagMatch) continue;
    let tag;
    try {
      tag = decodeURIComponent(tagMatch[1]);
    } catch (_) {
      tag = tagMatch[1];
    }
    if (!TAG_PATTERN.test(tag)) continue;
    const updated = entry.match(/<updated>([^<]+)<\/updated>/);
    const title = entry.match(/<title>([\s\S]*?)<\/title>/);
    const content = entry.match(/<content[^>]*>([\s\S]*?)<\/content>/);
    result.push({
      tag,
      updated: updated ? updated[1] : null,
      title: title ? htmlToText(title[1]) : tag,
      notes: content ? htmlToText(content[1]) : "",
    });
  }
  return result;
}

function compareVersions(a, b) {
  const left = String(a).match(/\d+/g)?.map(Number) || [];
  const right = String(b).match(/\d+/g)?.map(Number) || [];
  if (!left.length || !right.length) return 0;
  const length = Math.max(left.length, right.length);
  for (let index = 0; index < length; index += 1) {
    const x = left[index] || 0;
    const y = right[index] || 0;
    if (x !== y) return x > y ? 1 : -1;
  }
  return 0;
}

async function fetchExpandedAssets(tag) {
  try {
    const response = await fetchWithTimeout(
      `${RELEASE_WEB}/expanded_assets/${encodeURIComponent(tag)}`,
      { headers: REQUEST_HEADERS },
      10000,
    );
    if (!response.ok) return [];
    const html = await response.text();
    const rows = html.match(/<li[\s\S]*?<\/li>/g) || [];
    const assets = [];
    for (const row of rows) {
      const link = row.match(/href="[^"]*\/releases\/download\/[^"]*\/([^"/]+\.apk)"/i);
      if (!link) continue;
      let name;
      try {
        name = decodeURIComponent(link[1]);
      } catch (_) {
        name = link[1];
      }
      if (!APK_PATTERN.test(name)) continue;
      const digest = row.match(/sha256:([a-f0-9]{64})/i);
      assets.push({
        name,
        size: null,
        content_type: "application/vnd.android.package-archive",
        digest: digest ? `sha256:${digest[1].toLowerCase()}` : null,
      });
    }
    return assets;
  } catch (_) {
    return [];
  }
}

async function loadStaticJson(env, pathname) {
  try {
    let response;
    if (env.ASSETS) {
      response = await env.ASSETS.fetch(new Request(`https://legado-duo.pages.dev${pathname}`));
    } else {
      response = await fetchWithTimeout(
        `https://legado-duo.pages.dev${pathname}`,
        { headers: REQUEST_HEADERS },
        10000,
      );
    }
    if (!response.ok) return null;
    return await response.json();
  } catch (_) {
    return null;
  }
}

async function buildLatestRelease(env) {
  if (env.GITHUB_TOKEN) {
    try {
      return await releaseFromApi(env.GITHUB_TOKEN);
    } catch (_) {
      // Fall through to the public GitHub pages.
    }
  }
  try {
    return await releaseFromWeb();
  } catch (error) {
    const fallback = await loadStaticJson(env, "/latest-fallback.json");
    if (fallback && Array.isArray(fallback.assets)) return fallback;
    throw error;
  }
}

async function storeLatestCache(cache, slim) {
  await Promise.all([
    writeCachedJson(cache, CACHE_KEY, slim, CACHE_SECONDS),
    writeCachedJson(cache, STALE_CACHE_KEY, slim, STALE_CACHE_SECONDS),
  ]);
}

async function latestRelease(env, ctx) {
  const cache = caches.default;
  const fresh = await readCachedJson(cache, CACHE_KEY);
  if (fresh) {
    ctx.waitUntil(writeCachedJson(cache, STALE_CACHE_KEY, fresh, STALE_CACHE_SECONDS).catch(() => {}));
    return fresh;
  }

  const stale = await readCachedJson(cache, STALE_CACHE_KEY);
  if (stale) {
    ctx.waitUntil(
      buildLatestRelease(env)
        .then((slim) => storeLatestCache(cache, slim))
        .catch(() => {}),
    );
    return stale;
  }

  const slim = await buildLatestRelease(env);
  await storeLatestCache(cache, slim).catch(() => {});
  return slim;
}

function slimRelease(release) {
  return {
    tag_name: release.tag_name,
    name: release.name,
    published_at: release.published_at,
    html_url: release.html_url,
    prerelease: Boolean(release.prerelease),
    body: markdownToText(release.body || ""),
    assets: (release.assets || [])
      .filter(isApk)
      .map((asset) => ({
        name: asset.name,
        size: asset.size,
        content_type: asset.content_type,
        digest: asset.digest,
      })),
  };
}

async function releaseFromApi(githubToken) {
  const response = await fetchWithTimeout(RELEASE_API, {
    headers: {
      Accept: "application/vnd.github+json",
      ...REQUEST_HEADERS,
      Authorization: `Bearer ${githubToken}`,
    },
  });
  if (!response.ok) {
    throw new Error(`GitHub release API returned ${response.status}`);
  }
  return slimRelease(await response.json());
}

function findAtomRelease(atom, wantedTag) {
  const entries = parseAtomFeed(atom);
  return entries.find((entry) => !wantedTag || entry.tag === wantedTag) || null;
}

async function releaseFromWeb() {
  const [latestResponse, atomResponse] = await Promise.all([
    fetchWithTimeout(
      RELEASE_LATEST,
      {
        method: "HEAD",
        redirect: "manual",
        headers: { ...REQUEST_HEADERS, Accept: "text/html" },
      },
      10000,
    ),
    fetchWithTimeout(
      RELEASE_ATOM,
      { headers: { ...REQUEST_HEADERS, Accept: "application/atom+xml, application/xml" } },
      10000,
    ).catch(() => null),
  ]);

  let tag = "";
  const location = latestResponse.headers.get("Location");
  const locationTag = location && location.match(/\/releases\/tag\/([^/?#"]+)/);
  if (locationTag) tag = decodeURIComponent(locationTag[1]);

  const atom = atomResponse && atomResponse.ok ? await atomResponse.text() : "";
  const atomEntries = atom ? parseAtomFeed(atom) : [];
  let atomEntry = atomEntries.find((entry) => entry.tag === tag) || null;
  if (!tag && atomEntries.length) {
    atomEntry = atomEntries[0];
    tag = atomEntry ? atomEntry.tag : "";
  }

  if (!TAG_PATTERN.test(tag)) {
    throw new Error("Could not resolve the latest GitHub release");
  }

  const version = versionNameOf(tag);
  const derivedFilename = `legado_app_${version}.apk`;
  const expanded = await fetchExpandedAssets(tag);
  let asset = primaryApk(expanded);
  if (!asset) {
    asset = {
      name: derivedFilename,
      size: null,
      content_type: "application/vnd.android.package-archive",
      digest: null,
    };
  }
  const assetUrl = `${RELEASE_WEB}/download/${encodeURIComponent(tag)}/${encodeURIComponent(asset.name)}`;
  let size = null;
  try {
    const head = await fetchWithTimeout(
      assetUrl,
      { method: "HEAD", redirect: "follow", headers: REQUEST_HEADERS },
      15000,
    );
    if (head.ok) {
      const length = Number(head.headers.get("Content-Length"));
      if (Number.isFinite(length) && length > 0) size = length;
    }
  } catch (_) {
    // Size is optional; the versioned download endpoint still verifies the asset.
  }

  return {
    tag_name: tag,
    name: atomEntry ? atomEntry.title : tag,
    published_at: atomEntry ? atomEntry.updated : null,
    html_url: `${RELEASE_WEB}/tag/${encodeURIComponent(tag)}`,
    prerelease: false,
    body: atomEntry ? atomEntry.notes : "",
    assets: [{ ...asset, size: asset.size ?? size }],
  };
}

function webRelease(tag, title, updated, notes, prerelease = false) {
  const versionName = versionNameOf(tag);
  return {
    tag_name: tag,
    name: title || tag,
    published_at: updated || null,
    html_url: `${RELEASE_WEB}/tag/${encodeURIComponent(tag)}`,
    prerelease: Boolean(prerelease),
    body: notes || "",
    assets: [
      {
        name: `legado_app_${versionName}.apk`,
        size: null,
        content_type: "application/vnd.android.package-archive",
        digest: null,
      },
    ],
  };
}

async function releasesFromApi(githubToken) {
  const releases = [];
  for (let page = 1; page <= 5; page += 1) {
    const response = await fetchWithTimeout(
      `https://api.github.com/repos/${OWNER}/${REPO}/releases?per_page=100&page=${page}`,
      {
        headers: {
          Accept: "application/vnd.github+json",
          ...REQUEST_HEADERS,
          Authorization: `Bearer ${githubToken}`,
        },
      },
      15000,
    );
    if (!response.ok) {
      throw new Error(`GitHub releases API returned ${response.status}`);
    }
    const pageReleases = await response.json();
    releases.push(...pageReleases.map(slimRelease));
    if (pageReleases.length < 100) break;
  }
  return releases;
}

async function releasesFromWeb() {
  const response = await fetchWithTimeout(
    RELEASE_ATOM,
    { headers: { ...REQUEST_HEADERS, Accept: "application/atom+xml, application/xml" } },
    10000,
  );
  if (!response.ok) {
    throw new Error(`GitHub releases feed returned ${response.status}`);
  }
  const entries = parseAtomFeed(await response.text());
  if (!entries.length) {
    throw new Error("Could not read the GitHub release history");
  }
  return entries.map((entry) => webRelease(entry.tag, entry.title, entry.updated, entry.notes));
}

function fallbackHistoryRelease(item) {
  return {
    tag_name: item.tagName,
    name: item.name,
    published_at: item.publishedAt,
    html_url: item.releaseUrl,
    prerelease: Boolean(item.prerelease),
    body: item.notes || "",
    assets: [
      {
        name: item.fileName,
        size: item.size ?? null,
        content_type: "application/vnd.android.package-archive",
        digest: item.sha256 ? `sha256:${item.sha256}` : null,
      },
    ],
  };
}

async function buildHistoryReleases(env) {
  if (env.GITHUB_TOKEN) {
    try {
      return await releasesFromApi(env.GITHUB_TOKEN);
    } catch (_) {
      // Fall through to the public GitHub feed.
    }
  }
  try {
    return await releasesFromWeb();
  } catch (error) {
    const fallback = await loadStaticJson(env, "/releases-fallback.json");
    if (fallback && Array.isArray(fallback.releases)) {
      return fallback.releases.map(fallbackHistoryRelease);
    }
    throw error;
  }
}

function sortReleases(releases) {
  releases.sort((a, b) => String(b.published_at || "").localeCompare(String(a.published_at || "")));
  return releases;
}

async function storeHistoryCache(cache, releases) {
  await Promise.all([
    writeCachedJson(cache, HISTORY_CACHE_KEY, releases, CACHE_SECONDS),
    writeCachedJson(cache, HISTORY_STALE_CACHE_KEY, releases, STALE_CACHE_SECONDS),
  ]);
}

async function historyReleases(env, ctx) {
  const cache = caches.default;
  const fresh = await readCachedJson(cache, HISTORY_CACHE_KEY);
  if (fresh) {
    ctx.waitUntil(writeCachedJson(cache, HISTORY_STALE_CACHE_KEY, fresh, STALE_CACHE_SECONDS).catch(() => {}));
    return fresh;
  }

  const stale = await readCachedJson(cache, HISTORY_STALE_CACHE_KEY);
  if (stale) {
    ctx.waitUntil(
      buildHistoryReleases(env)
        .then((releases) => storeHistoryCache(cache, sortReleases(releases)))
        .catch(() => {}),
    );
    return stale;
  }

  const releases = sortReleases(await buildHistoryReleases(env));
  await storeHistoryCache(cache, releases).catch(() => {});
  return releases;
}

function historyItem(release, origin) {
  const apk = primaryApk(release.assets);
  const tag = release.tag_name;
  const fileName = apk ? apk.name : `legado_app_${versionNameOf(tag)}.apk`;
  return {
    tagName: tag,
    versionName: versionNameOf(tag),
    name: release.name,
    publishedAt: release.published_at,
    prerelease: Boolean(release.prerelease),
    notes: release.body || "",
    releaseUrl: release.html_url,
    fileName,
    downloadUrl: `${origin}/download/${encodeURIComponent(tag)}/${encodeURIComponent(fileName)}`,
    size: apk ? apk.size ?? null : null,
    sha256: apk && apk.digest ? String(apk.digest).replace(/^sha256:/i, "") : null,
  };
}

async function handleReleases(request, env, ctx) {
  const releases = await historyReleases(env, ctx);
  const origin = new URL(request.url).origin;
  return json(
    {
      releases: releases.map((release) => historyItem(release, origin)),
      total: releases.length,
    },
    200,
    { "Cache-Control": `public, max-age=${CACHE_SECONDS}` },
  );
}

async function handleUpdate(request, env, ctx) {
  const release = await latestRelease(env, ctx);
  const apk = primaryApk(release.assets);
  if (!apk) return failure("asset_not_found", "The latest release has no APK asset.", 404);

  const url = new URL(request.url);
  const current = url.searchParams.get("currentVersion") || url.searchParams.get("version") || "";
  const versionName = versionNameOf(release.tag_name);
  const payload = {
    versionName,
    tagName: release.tag_name,
    publishedAt: release.published_at,
    updateLog: release.body || "",
    downloadUrl: `${url.origin}/download/${encodeURIComponent(release.tag_name)}/${encodeURIComponent(apk.name)}`,
    fileName: apk.name,
    size: apk.size ?? null,
    sha256: apk.digest ? String(apk.digest).replace(/^sha256:/i, "") : null,
    releaseUrl: release.html_url,
  };
  if (current) {
    payload.currentVersion = current;
    payload.hasUpdate = compareVersions(versionName, current) > 0;
  }
  return json(payload, 200, { "Cache-Control": `public, max-age=${CACHE_SECONDS}` });
}

async function handleLatest(request, env, ctx) {
  const release = await latestRelease(env, ctx);
  const origin = new URL(request.url).origin;
  const assets = release.assets.map((asset) => ({
    ...asset,
    browser_download_url: `${origin}/download/${encodeURIComponent(release.tag_name)}/${encodeURIComponent(asset.name)}`,
  }));

  return json(
    {
      tag_name: release.tag_name,
      name: release.name,
      published_at: release.published_at,
      html_url: release.html_url,
      prerelease: release.prerelease,
      assets,
    },
    200,
    { "Cache-Control": `public, max-age=${CACHE_SECONDS}` },
  );
}

async function proxyAsset(request, env, ctx, tag, filename) {
  if (!TAG_PATTERN.test(tag) || !APK_PATTERN.test(filename)) {
    return failure("invalid_path", "Only repository APK assets are available.", 400);
  }

  const assetUrl = `https://github.com/${OWNER}/${REPO}/releases/download/${encodeURIComponent(tag)}/${encodeURIComponent(filename)}`;
  const cache = caches.default;
  const cacheKey = new Request(assetUrl, { method: "GET" });
  const range = request.headers.get("Range");
  const isHead = request.method === "HEAD";

  if (!range && !isHead) {
    const cached = await cache.match(cacheKey);
    if (cached) return cached;
  }

  const upstreamHeaders = { "User-Agent": "legado-duo-relay/1.0" };
  if (range) upstreamHeaders.Range = range;

  const upstream = await fetchWithTimeout(
    assetUrl,
    {
      method: isHead ? "HEAD" : "GET",
      headers: upstreamHeaders,
      redirect: "follow",
    },
    30000,
  );

  if (!upstream.ok) {
    if (upstream.status === 404) {
      return failure("asset_not_found", "The requested release asset does not exist.", 404);
    }
    return failure("github_unavailable", `GitHub responded ${upstream.status}.`, 502);
  }

  const headers = new Headers({
    "Content-Type": "application/vnd.android.package-archive",
    "Content-Disposition": `attachment; filename="${filename}"`,
    "X-Content-Type-Options": "nosniff",
    "Accept-Ranges": "bytes",
    "Cache-Control": "public, max-age=86400",
    ...CORS_HEADERS,
  });

  for (const name of ["Content-Length", "Content-Range", "ETag", "Last-Modified"]) {
    const value = upstream.headers.get(name);
    if (value) headers.set(name, value);
  }

  if (isHead) {
    return new Response(null, { status: upstream.status, headers });
  }

  const response = new Response(upstream.body, { status: upstream.status, headers });
  if (!range && upstream.status === 200) {
    ctx.waitUntil(cache.put(cacheKey, response.clone()).catch(() => {}));
  }
  return response;
}

async function handleLatestDownload(request, env, ctx) {
  const release = await latestRelease(env, ctx);
  const asset = release.assets[0];
  if (!asset) return failure("asset_not_found", "The latest release has no APK asset.", 404);
  return proxyAsset(request, env, ctx, release.tag_name, asset.name);
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const { pathname } = url;

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    if (request.method !== "GET" && request.method !== "HEAD") {
      return failure("method_not_allowed", "GET, HEAD, and OPTIONS are supported.", 405);
    }

    try {
      if (pathname === "/health") {
        return json({
          ok: true,
          service: "legado-duo-relay",
          repo: `${OWNER}/${REPO}`,
        });
      }

      if (pathname === "/api/latest" || pathname === "/latest") {
        return await handleLatest(request, env, ctx);
      }

      if (pathname === "/api/releases" || pathname === "/api/history") {
        return await handleReleases(request, env, ctx);
      }

      if (pathname === "/api/update" || pathname === "/api/check-update") {
        return await handleUpdate(request, env, ctx);
      }

      if (pathname === "/download/latest") {
        return await handleLatestDownload(request, env, ctx);
      }

      const assetMatch = pathname.match(/^\/download\/(v[0-9A-Za-z._-]{1,80})\/(legado_app_[0-9A-Za-z._-]+\.apk)$/);
      if (assetMatch) {
        return await proxyAsset(request, env, ctx, assetMatch[1], assetMatch[2]);
      }
      if (pathname.startsWith("/download/")) {
        return failure("not_found", "Unknown download path.", 404);
      }

      if (env.ASSETS) {
        return await env.ASSETS.fetch(request);
      }

      if (pathname === "/") {
        return json({
          ok: true,
          service: "legado-duo-relay",
          repo: `${OWNER}/${REPO}`,
        });
      }

      return failure("not_found", "Unknown endpoint.", 404);
    } catch (error) {
      return failure("relay_error", error instanceof Error ? error.message : "Unknown relay error.");
    }
  },
};
