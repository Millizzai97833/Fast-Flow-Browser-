# FreeFlow — Fast & Secure Android Browser

Built by **Team Millizai**. All rights reserved to Team Millizai.

## Features
- **DNS Filtering & Custom Ad-Blocking Lists**: Real-time request interception and user-editable custom host/domain rules.
- **Automatic DNS Switching (DoH)**: Automatically switches to DNS-over-HTTPS (Cloudflare, Google, Quad9, AdGuard, or Custom) when system DNS fails or is blocked, without needing an external VPN.
- **Built-in DNS VPN Shield**: Local Android `VpnService` DNS filter tunnel for system-level DNS protection.
- **Real-Time Privacy & Data Dashboard**: Live tracking of blocked ads, trackers, DNS switches, and app network data usage.
- **Multi-Engine Search**: Switch seamlessly between Google, DuckDuckGo, Brave Search, Bing, Yahoo, Startpage, Qwant, Ecosia, and Wikipedia.
- **Incognito Mode & Desktop Mode**: Isolated private tabs with no persisted history/cookies, plus one-tap Desktop User-Agent switching.
- **Multi-Threaded Download Manager**: Parallel range-request downloader with configurable thread count, live speed/progress tracking, pause/cancel, and file opening.
- **Storage & Cache Manager**: Inspect cache, cookies, history, and downloads with one-tap cache clearing.
- **Bookmarks & 18+ Private Vault**: Quick-access popular bookmarks plus an age-gated private vault supporting LGBTQ+, General 18+, and user-added bookmarks.
- **Custom Themes & Languages**: Multiple curated browser themes (Oceanic Teal, Midnight Obsidian, Solaris Amber, Cyber Violet, System Dynamic) and instant in-app language switching.

## Building on GitHub Actions
Push to `main` or `master` (or trigger `Build FreeFlow Android APK` manually under the **Actions** tab) to build `app/build/outputs/apk/debug/*.apk` automatically using `.github/workflows/build-apk.yml`.

## Local Build
```bash
gradle assembleDebug
```
