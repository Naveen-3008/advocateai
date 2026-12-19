(function () {
  "use strict";

  const cfg = window.NYAYA_CONFIG;
  if (!cfg) return;

  function isSafeHttpsUrl(value) {
    if (typeof value !== "string" || !value.trim()) return false;
    try {
      const parsed = new URL(value, window.location.origin);
      return parsed.protocol === "https:";
    } catch {
      return false;
    }
  }

  function setText(id, value) {
    const el = document.getElementById(id);
    if (el && typeof value === "string") {
      el.textContent = value;
    }
  }

  function formatBytes(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) return "";
    const mb = bytes / (1024 * 1024);
    return mb.toFixed(1) + " MB";
  }

  function showStatus(message, tone, progressPercent) {
    const box = document.getElementById("download-status");
    const text = document.getElementById("download-status-text");
    const track = document.getElementById("download-progress-track");
    const bar = document.getElementById("download-progress-bar");
    if (!box || !text) return;

    box.hidden = false;
    box.classList.remove("is-warn", "is-success");
    if (tone === "warn") box.classList.add("is-warn");
    if (tone === "success") box.classList.add("is-success");
    text.textContent = message;

    if (track && bar) {
      if (typeof progressPercent === "number") {
        track.hidden = false;
        const clamped = Math.max(0, Math.min(100, progressPercent));
        bar.style.width = clamped + "%";
      } else {
        track.hidden = true;
        bar.style.width = "0%";
      }
    }
  }

  // Populate verified metadata safely via textContent
  setText("meta-version", "v" + cfg.version + " (code " + cfg.versionCode + ")");
  setText("hero-version", "Version " + cfg.version);
  setText("hero-size", cfg.apkSizeLabel);
  setText("hero-android", cfg.minAndroid);
  setText("spec-version", cfg.version + " (Build " + cfg.versionCode + ")");
  setText("spec-release-date", cfg.releaseDate);
  setText("spec-package", cfg.packageId);
  setText("spec-size", cfg.apkSizeLabel + " (" + cfg.apkSizeBytes.toLocaleString("en-US") + " bytes)");
  setText("spec-min-android", cfg.minAndroid);
  setText("spec-target-android", cfg.targetAndroid);
  setText("spec-sha256", cfg.apkSha256);

  const supportLinks = document.querySelectorAll("[data-support-email]");
  supportLinks.forEach(function (link) {
    link.textContent = cfg.supportEmail;
    link.setAttribute("href", "mailto:" + cfg.supportEmail);
  });

  // Configure Online Web App button
  const onlineBtn = document.getElementById("open-online-btn");
  if (onlineBtn) {
    if (isSafeHttpsUrl(cfg.onlineAppUrl)) {
      onlineBtn.setAttribute("href", cfg.onlineAppUrl);
      onlineBtn.setAttribute("rel", "noopener noreferrer");
      onlineBtn.setAttribute("target", "_blank");
    } else {
      onlineBtn.hidden = true;
    }
  }

  // Signed release vs pending release indicator
  const statusBanner = document.getElementById("spec-status-banner");
  const statusBannerText = document.getElementById("spec-status-text");
  const hasLiveApk = isSafeHttpsUrl(cfg.apkDownloadUrl);

  if (statusBanner && statusBannerText) {
    if (hasLiveApk && cfg.isSignedRelease) {
      statusBanner.classList.add("is-signed");
      statusBannerText.textContent =
        "Signed Android Release APK available over HTTPS. Verify the SHA-256 checksum below after downloading.";
    } else if (hasLiveApk) {
      statusBannerText.textContent =
        "APK hosted over HTTPS (non-production build). Verify the SHA-256 checksum below before installing.";
    } else {
      statusBannerText.textContent = cfg.buildStatusLabel;
    }
  }

  // Configure Download button
  const downloadBtn = document.getElementById("download-apk-btn");
  const downloadBtnLabel = document.getElementById("download-apk-label");
  let isDownloading = false;

  if (downloadBtn && downloadBtnLabel) {
    if (!hasLiveApk) {
      downloadBtn.classList.add("is-pending");
      downloadBtnLabel.textContent = "DOWNLOAD NYAYA AI FOR ANDROID";
    }

    downloadBtn.addEventListener("click", async function (event) {
      event.preventDefault();
      if (isDownloading) return;

      if (!hasLiveApk) {
        showStatus(
          "Signed Release APK is not uploaded to a public HTTPS host yet. Run the GitHub Actions release workflow (tag v1.0.0) with signing secrets and add the resulting release URL in website/config.js. Verified debug APK metadata is listed in Release Details below.",
          "warn",
          null
        );
        const releaseSection = document.getElementById("release-details");
        if (releaseSection) {
          releaseSection.scrollIntoView({ behavior: "smooth", block: "start" });
        }
        return;
      }

      isDownloading = true;
      downloadBtn.setAttribute("aria-busy", "true");
      showStatus("Connecting to secure download host...", "info", 5);

      try {
        const response = await fetch(cfg.apkDownloadUrl, { mode: "cors" });
        if (!response.ok) {
          throw new Error("HTTP " + response.status);
        }

        const totalHeader = response.headers.get("Content-Length");
        const totalBytes = totalHeader ? parseInt(totalHeader, 10) : cfg.apkSizeBytes;

        if (!response.body || !response.body.getReader) {
          // Fallback to direct navigation if streaming reader unavailable
          window.location.assign(cfg.apkDownloadUrl);
          showStatus("Download started in your browser.", "success", 100);
          return;
        }

        const reader = response.body.getReader();
        const chunks = [];
        let receivedBytes = 0;

        while (true) {
          const result = await reader.read();
          if (result.done) break;
          chunks.push(result.value);
          receivedBytes += result.value.byteLength;

          if (totalBytes > 0) {
            const pct = Math.min(99, Math.round((receivedBytes / totalBytes) * 100));
            showStatus(
              "Downloading " +
                formatBytes(receivedBytes) +
                " of " +
                formatBytes(totalBytes) +
                " (" +
                pct +
                "%)",
              "info",
              pct
            );
          } else {
            showStatus("Downloading " + formatBytes(receivedBytes) + "...", "info", 45);
          }
        }

        const blob = new Blob(chunks, {
          type: "application/vnd.android.package-archive"
        });
        const objectUrl = URL.createObjectURL(blob);
        const anchor = document.createElement("a");
        anchor.href = objectUrl;
        anchor.download = cfg.apkFileName || "NYAYA-AI.apk";
        document.body.appendChild(anchor);
        anchor.click();
        anchor.remove();
        setTimeout(function () {
          URL.revokeObjectURL(objectUrl);
        }, 60000);

        showStatus(
          "Download complete (" +
            formatBytes(receivedBytes) +
            "). Open the APK file to install and verify the SHA-256 checksum.",
          "success",
          100
        );
      } catch (_err) {
        // Cross-origin hosts like GitHub Releases may block fetch CORS; open direct HTTPS download cleanly.
        const anchor = document.createElement("a");
        anchor.href = cfg.apkDownloadUrl;
        anchor.rel = "noopener noreferrer";
        anchor.setAttribute("download", cfg.apkFileName || "NYAYA-AI.apk");
        document.body.appendChild(anchor);
        anchor.click();
        anchor.remove();
        showStatus(
          "Direct HTTPS download started in your browser. If it does not begin, check your browser downloads panel.",
          "info",
          null
        );
      } finally {
        isDownloading = false;
        downloadBtn.removeAttribute("aria-busy");
      }
    });
  }

  // Copy SHA-256 checksum button
  const copyBtn = document.getElementById("copy-sha256-btn");
  if (copyBtn) {
    copyBtn.addEventListener("click", async function () {
      try {
        await navigator.clipboard.writeText(cfg.apkSha256);
        const original = copyBtn.textContent;
        copyBtn.textContent = "Copied";
        setTimeout(function () {
          copyBtn.textContent = original;
        }, 2000);
      } catch {
        const range = document.createRange();
        const shaEl = document.getElementById("spec-sha256");
        if (shaEl) {
          range.selectNodeContents(shaEl);
          const sel = window.getSelection();
          if (sel) {
            sel.removeAllRanges();
            sel.addRange(range);
          }
        }
      }
    });
  }
})();
