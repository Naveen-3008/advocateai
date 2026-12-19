# NYAYA AI – Public Download Website

Standalone, static, mobile-first public website for distributing **NYAYA AI** without exposing Google AI Studio, GitHub, or developer dashboards to ordinary visitors.

This folder (`website/`) is isolated from the native Android Gradle build (`app/`).

## Structure

- `download/index.html` – Public `/download` landing page (also served at `/` via `vercel.json`)
- `privacy/index.html` – Public `/privacy` Privacy Policy & AI Processing Disclosure
- `config.js` – App version, metadata, online URL, and HTTPS APK download URL (no secrets)
- `app.js` – Safe DOM binding, SHA-256 copy button, and real streaming APK download progress
- `styles.css` – Responsive light-first styling
- `assets/` – Bundled NYAYA AI logo and visual artwork
- `vercel.json` – Clean URLs, root rewrite, and security headers

## Deploy on Vercel (1 Repo, Zero Changes to Android Build)

1. Push this repository to GitHub.
2. Go to Vercel → **Add New Project** → import this repository.
3. Set **Root Directory** to `website`.
4. Leave **Framework Preset** as **Other** and **Build Command** empty.
5. Click **Deploy**. Your public landing page is now live at `https://<your-project>.vercel.app/download` (and `/`).

## Build & Host a Signed Release APK (GitHub Actions)

1. Ensure you have a release keystore whose key alias is `upload` (matching `signingConfigs.release` in `app/build.gradle.kts`).
2. Add these secrets in GitHub → **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64` — base64-encoded contents of your `.jks` keystore (`base64 -w 0 upload-keystore.jks`)
   - `STORE_PASSWORD` — keystore password
   - `KEY_PASSWORD` — key password
   - `GOOGLE_SERVICES_JSON` — *(optional if already committed)* raw contents of `app/google-services.json`
3. Push a tag such as `v1.0.0` (or run **Actions → Build & Publish Signed Android Release APK → Run workflow**).
4. Copy the stable HTTPS URL of the published asset:
   `https://github.com/<owner>/<repo>/releases/latest/download/app-release.apk`
5. Update `website/config.js` with that URL, the release `apkSizeLabel`, `apkSizeBytes`, `apkSha256` from `app-release.apk.sha256`, and set `isSignedRelease: true`.
6. Commit & push — Vercel redeploys automatically and the download button becomes active with real progress tracking.
7. Verify both `/download` and the direct APK URL in an incognito browser window on mobile and desktop.

## Security Notes

- Never copy `.env`, `debug.keystore*`, `google-services.json`, or `public/assets/aistudio/` into `website/`.
- Do not place any Gemini API keys or Firebase Admin credentials in `website/config.js`.
