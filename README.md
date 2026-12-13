# Max View

Native obsidian-dark Android trading and charting terminal built with Kotlin and Jetpack Compose, featuring interactive candlestick charts, a multi-market screener, AI stock intelligence, and paper portfolio management.

## Download Android APK

Download the latest installable Android APK from the **Releases** section of this GitHub repository:

1. Open **Releases** on the right sidebar of this GitHub page.
2. Download **`MaxView-latest.apk`** from the latest release.
3. Open the downloaded `.apk` on your Android device (Android 7.0 / API 24 or higher) to install.

## Publishing an APK Release on GitHub

This repository includes an automated GitHub Actions workflow (`.github/workflows/release-apk.yml`) that builds the Android APK and attaches it to a GitHub Release.

### Option 1: One-click release in GitHub Actions
1. Open the **Actions** tab on your GitHub repository.
2. Select **Build and Release APK**.
3. Click **Run workflow**, enter a version tag (for example `v1.0.0`), and click **Run workflow**.

### Option 2: Push a version tag
```bash
git tag v1.0.0
git push origin v1.0.0
```

## Optional GitHub Actions Secrets

Without extra secrets, the workflow builds a ready-to-install debug-signed APK automatically. To publish a production-signed release APK and include your Gemini API key, add these secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded `.jks` upload keystore (`base64 -w 0 my-upload-key.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for the `upload` key alias |
| `GEMINI_API_KEY` | Optional Gemini API key injected at build time |
