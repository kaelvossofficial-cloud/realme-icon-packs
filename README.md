# Realme Icon Packs

Android icon pack projects & installable APKs for Realme / ColorOS and custom Android launchers.

## Download APKs

Download the latest APKs directly from the **[Releases page](https://github.com/kaelvossofficial-cloud/realme-icon-packs/releases/latest)**:

- **Liquid Glass iOS Icon Pack (`v1.0.0`)** — `LiquidGlassIosIconPack-v1.0.0.apk`
  - 167 Day + 167 Night `1x1` icons
  - 167 Day + 167 Night stretched `1x2` / `2x1` tiles
  - 5 new-app templates & 10 widget presets
- **Starry Caveat Icon Pack (`v2.1.0`)** — `StarryCaveatIconPack-v2.1.0.apk`

## Repository Structure

- [`liquid-glass-ios-icon-pack/`](liquid-glass-ios-icon-pack/) — Liquid Glass iOS Icon Pack Android project
- [`starry-caveat-icon-pack/`](starry-caveat-icon-pack/) — Starry Caveat Icon Pack Android project (also provides shared `APP_MAPPINGS` for `sync_assets.py`)

## Build Locally

```bash
cd liquid-glass-ios-icon-pack
ANDROID_HOME=/opt/android-sdk ./gradlew testDebugUnitTest assembleDebug --no-daemon
```
