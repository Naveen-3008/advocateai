/**
 * NYAYA AI – Public Download Website Configuration
 *
 * After pushing a release tag (e.g. v1.0.0) so GitHub Actions builds and signs
 * app-release.apk, update `apkDownloadUrl`, `apkSizeLabel`, `apkSha256`, and
 * set `isSignedRelease: true`.
 *
 * Do NOT place API keys, Firebase credentials, or keystore secrets in this file.
 */
window.NYAYA_CONFIG = Object.freeze({
  appName: "NYAYA AI",
  tagline: "Your Personal Pocket Advocate.",
  subTagline: "Know Your Rights. Understand Your Law.",
  version: "1.0",
  versionCode: 1,
  packageId: "com.aistudio.nyayaai.kqmzxp",
  minAndroid: "Android 7.0 (API 24)",
  targetAndroid: "Android 16 (API 36)",
  releaseDate: "December 18, 2026",

  /**
   * Public HTTPS URL to the signed release APK (for example, a GitHub Release
   * asset URL ending in /releases/latest/download/app-release.apk).
   * Leave empty until the signed release APK is uploaded.
   */
  apkDownloadUrl: "",
  apkFileName: "NYAYA-AI-v1.0-release.apk",
  isSignedRelease: false,

  /**
   * Verified metadata from the compiled debug APK in this project
   * (app/build/outputs/apk/debug/app-debug.apk). Update after signing a release APK.
   */
  apkSizeLabel: "28.6 MB",
  apkSizeBytes: 30040303,
  apkSha256: "8e125467c409a18d0d330b5c9afea388189cf40befa193ccd8052dbc641ccc93",
  buildStatusLabel: "Debug APK verified locally — Signed Release APK pending keystore setup",

  /**
   * Online web preview / shared application URL.
   * Note: Access depends on publishing/sharing permissions configured in AI Studio.
   */
  onlineAppUrl: "https://ais-pre-qusay6ca6jxj27fhb6msdy-785826588131.asia-southeast1.run.app",

  /** Public support contact */
  supportEmail: "naveenuvuv@gmail.com"
});
