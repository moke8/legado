(function () {
  "use strict";

  const REPO = "moke8/legado";
  const RELEASE_API = window.DUO_RELEASE_API || `https://api.github.com/repos/${REPO}/releases/latest`;
  const QQ_GROUP = "1128436730";

  const formatDate = (value) => {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return "";
    return `${date.getUTCFullYear()}.${String(date.getUTCMonth() + 1).padStart(2, "0")}.${String(date.getUTCDate()).padStart(2, "0")}`;
  };

  const formatSize = (bytes) => {
    if (!Number.isFinite(bytes) || bytes <= 0) return "";
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  };

  const setText = (selector, value) => {
    if (!value) return;
    document.querySelectorAll(selector).forEach((node) => {
      node.textContent = value;
    });
  };

  const loadLatestRelease = async () => {
    try {
      const response = await fetch(RELEASE_API, {
        headers: { Accept: "application/vnd.github+json" },
        cache: "no-store",
      });
      if (!response.ok) return;
      const release = await response.json();
      const assets = Array.isArray(release.assets) ? release.assets : [];
      const apk =
        assets.find((asset) => /\.apk$/i.test(asset.name) && /legado_app_/i.test(asset.name)) ||
        assets.find((asset) => /\.apk$/i.test(asset.name));
      if (!apk || !release.tag_name) return;

      setText("[data-release-version]", release.tag_name);
      setText("[data-release-size]", formatSize(apk.size));
      setText("[data-release-date]", formatDate(release.published_at));

      if (apk.browser_download_url) {
        document.querySelectorAll("[data-download-link]").forEach((link) => {
          link.href = apk.browser_download_url;
        });
      }
      if (release.html_url) {
        document.querySelectorAll("[data-release-link]").forEach((link) => {
          link.href = release.html_url;
        });
      }
    } catch (_) {
      // The static fallback links and version stay usable when GitHub is unreachable.
    }
  };

  const toast = document.getElementById("toast");
  let toastTimer;

  const showToast = (message) => {
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add("is-visible");
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => {
      toast.classList.remove("is-visible");
    }, 2400);
  };

  const copyText = async (text) => {
    if (navigator.clipboard && window.isSecureContext) {
      try {
        await navigator.clipboard.writeText(text);
        return true;
      } catch (_) {
        // Fall through to the selection-based copy path.
      }
    }

    const field = document.createElement("textarea");
    field.value = text;
    field.setAttribute("readonly", "");
    field.className = "clipboard-proxy";
    document.body.appendChild(field);
    field.select();
    let copied = false;
    try {
      copied = document.execCommand("copy");
    } catch (_) {
      copied = false;
    }
    field.remove();
    return copied;
  };

  document.querySelectorAll("[data-copy-qq]").forEach((button) => {
    button.addEventListener("click", async () => {
      const copied = await copyText(QQ_GROUP);
      showToast(copied ? `群号 ${QQ_GROUP} 已复制` : "复制失败，请手动复制群号");
    });
  });

  const qrData = {
    qq: {
      src: "assets/qq-group.png",
      alt: "阅读·DUO QQ 交流群二维码",
      title: "QQ 交流群",
      caption: `扫码加入阅读·DUO 交流群，群号 ${QQ_GROUP}。`,
    },
    donate: {
      src: "assets/donate.png",
      alt: "微信赞赏码",
      title: "请作者喝杯咖啡",
      caption: "微信扫码打赏支持作者。",
    },
  };

  const dialog = document.getElementById("qr-dialog");
  const dialogImage = dialog?.querySelector(".qr-dialog-image");
  const dialogTitle = dialog?.querySelector("#qr-title");
  const dialogCaption = dialog?.querySelector("[data-qr-caption]");
  let qrTrigger = null;

  document.querySelectorAll("[data-qr-open]").forEach((trigger) => {
    trigger.addEventListener("click", () => {
      const data = qrData[trigger.dataset.qrOpen];
      if (!data) return;

      if (!dialog || typeof dialog.showModal !== "function") {
        window.open(data.src, "_blank", "noopener");
        return;
      }

      qrTrigger = trigger;
      if (dialogImage) {
        dialogImage.src = data.src;
        dialogImage.alt = data.alt;
      }
      if (dialogTitle) dialogTitle.textContent = data.title;
      if (dialogCaption) dialogCaption.textContent = data.caption;
      dialog.showModal();
    });
  });

  if (dialog) {
    dialog.addEventListener("click", (event) => {
      if (event.target === dialog) dialog.close();
    });
    dialog.addEventListener("close", () => {
      if (qrTrigger) qrTrigger.focus();
      qrTrigger = null;
    });
  }

  const mobileNav = document.querySelector(".mobile-nav");
  if (mobileNav) {
    mobileNav.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => {
        mobileNav.open = false;
      });
    });

    document.addEventListener("click", (event) => {
      if (mobileNav.open && !mobileNav.contains(event.target)) {
        mobileNav.open = false;
      }
    });

    document.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && mobileNav.open) {
        mobileNav.open = false;
        mobileNav.querySelector("summary")?.focus();
      }
    });
  }

  loadLatestRelease();
})();
