# Tube Downloader

A native Android starter app built with Kotlin and Jetpack Compose.

## Features
- Dark Material 3 interface
- YouTube video search using the official YouTube Data API v3
- Opens search results in the official YouTube app/site
- Downloads authorized direct HTTP(S) media URLs through Android Download Manager
- APK build through GitHub Actions

## Important download limitation
The YouTube Data API provides search metadata, not downloadable video files. This app does not extract or bypass YouTube's streaming protections. Use YouTube's official download features where available, or direct media URLs for content you own or are licensed/authorized to download.

The quality selector is a label/choice for the direct file URL you provide. It does not transcode a file or discover alternate YouTube stream qualities. To download a different quality, provide the corresponding authorized direct URL.

## Enable YouTube search
1. Create a Google Cloud project.
2. Enable **YouTube Data API v3**.
3. Create an API key and restrict it to the YouTube Data API.
4. In your GitHub repository, open **Settings → Secrets and variables → Actions**.
5. Add a repository secret named `YOUTUBE_API_KEY` with your API key.
6. Run the **Build Android APK** workflow (Actions → Build Android APK → Run workflow), or push a commit.

Search returns no results until the API key is configured.

## Build locally
Requires JDK 17 and Gradle 8.9:
```bash
gradle assembleDebug
```
Optional local API key:
```bash
gradle assembleDebug -PYOUTUBE_API_KEY=YOUR_API_KEY
```
APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## GitHub setup
Create a new empty repository named `Tube-Downloader`, upload/push the contents of this project, then open the Actions tab. The workflow builds a debug APK and uploads it as an artifact.

## Package details
- Application ID: `com.example.tubedownloader`
- Minimum Android: Android 6.0 (API 23)
- Target/compile SDK: 35
- Version: 1.0.0
