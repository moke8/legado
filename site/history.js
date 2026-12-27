(function () {
  "use strict";

  const list = document.getElementById("release-list");
  const count = document.getElementById("release-count");

  const formatDate = (value) => {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return "";
    return `${date.getUTCFullYear()}.${String(date.getUTCMonth() + 1).padStart(2, "0")}.${String(date.getUTCDate()).padStart(2, "0")}`;
  };

  const formatSize = (bytes) => {
    if (!Number.isFinite(bytes) || bytes <= 0) return "";
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  };

  const element = (tag, className, text) => {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
  };

  const renderError = () => {
    list.replaceChildren();
    const box = element("div", "history-error");
    box.appendChild(element("p", "", "版本列表暂时没有读到。"));
    const link = element("a", "", "前往 GitHub 查看历史版本");
    link.href = "https://github.com/moke8/legado/releases";
    link.target = "_blank";
    link.rel = "noopener";
    box.appendChild(link);
    list.appendChild(box);
  };

  const render = (releases, fallback = false) => {
    list.replaceChildren();
    count.textContent = String(releases.length);
    const latestStable = releases.find((release) => !release.prerelease);

    if (fallback) {
      list.appendChild(
        element("p", "history-fallback-note", "在线版本列表暂时不可用，当前显示的是站点内置的版本快照。"),
      );
    }

    for (const release of releases) {
      const item = element("article", "release-item");
      const versionBox = element("div", "release-version");
      const meta = element("div", "release-meta");

      if (release === latestStable) {
        meta.appendChild(element("span", "release-badge", "最新"));
      }
      if (release.prerelease) {
        meta.appendChild(element("span", "release-badge release-badge-pre", "预发布"));
      }
      meta.appendChild(element("time", "release-date", formatDate(release.publishedAt)));
      versionBox.appendChild(meta);
      versionBox.appendChild(element("h2", "", release.tagName));

      const main = element("div", "release-main");
      main.appendChild(element("h3", "", release.name || release.versionName));

      if (release.notes) {
        const notes = element("details", "release-notes");
        const summary = element("summary", "", "更新说明");
        notes.appendChild(summary);
        notes.appendChild(element("p", "release-note-text", release.notes));
        main.appendChild(notes);
      }

      const actions = element("div", "release-actions");
      const download = element("a", "button button-primary button-small", "下载 APK");
      download.href = release.downloadUrl;
      download.setAttribute("aria-label", `下载 ${release.tagName} 的 APK`);
      actions.appendChild(download);
      if (release.size) {
        actions.appendChild(element("span", "release-file-size", formatSize(release.size)));
      }
      const source = element("a", "release-source", "GitHub 发布页 ↗");
      source.href = release.releaseUrl;
      source.target = "_blank";
      source.rel = "noopener";
      actions.appendChild(source);

      item.appendChild(versionBox);
      item.appendChild(main);
      item.appendChild(actions);
      list.appendChild(item);
    }
  };

  const loadFallback = async () => {
    const response = await fetch("releases-fallback.json", { cache: "no-store" });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const data = await response.json();
    if (!Array.isArray(data.releases) || data.releases.length === 0) {
      throw new Error("empty fallback release list");
    }
    return data.releases;
  };

  const load = async () => {
    try {
      const response = await fetch("/api/releases", { cache: "no-store" });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const data = await response.json();
      if (!Array.isArray(data.releases) || data.releases.length === 0) {
        throw new Error("empty release list");
      }
      render(data.releases);
      return;
    } catch (_) {
      // Fall back to the snapshot shipped with the static site.
    }
    try {
      render(await loadFallback(), true);
    } catch (_) {
      renderError();
    }
  };

  load();
})();
