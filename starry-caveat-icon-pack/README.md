# Starry Caveat Icon Pack (`com.tahirlabs.starrycaveat.pack`)

Production Android Icon Pack & Jetpack Glance Stretched Widget APK (`v2.1.0`, `minSdk 26`, `targetSdk 35`) built from the **Starry Caveat Complete Realme Icon Pack** assets.

## What's Inside
- **167 Light + 167 Night 1×1 Icons** (`drawable-nodpi/` & `drawable-night-nodpi/`): automatically switch between Light (`#F5E9CE` bg / `#0E1E38` ink) and Night (`#0E1E38` bg / `#F2DFB2` ink) with system Dark Mode.
- **246 Component Mappings** in `res/xml/appfilter.xml` (covering all 167 unique icons, shared `ic_android_generic` & `ic_flutter_generic` groups, and all 13 distinct similar-app pairs).
- **3-Layer Fallback for New / Unthemed Apps**:
  1. **Layer 1 (`appfilter.xml` Masking):** `iconback`, `iconmask`, `iconupon`, `<scale factor="0.72" />`.
  2. **Layer 2 (Unthemed Apps Tab):** Scans installed launcher apps, renders live **Caveat Monochrome Previews** via `AdaptiveIconDrawable.monochrome` / `ColorMatrixColorFilter`, and provides 1-tap **Export Unthemed List**.
  3. **Layer 3 (1-Line Icon Addition):**
     1. Drop Light PNG into `app/src/main/res/drawable-nodpi/ic_<app_slug>.png`
     2. Drop Night PNG into `app/src/main/res/drawable-night-nodpi/ic_<app_slug>.png`
     3. Add 1 line to `app/src/main/res/xml/appfilter.xml` (and `assets/appfilter.xml`):
        `<item component="ComponentInfo{com.example.pkg/com.example.pkg.MainActivity}" drawable="ic_<app_slug>" />`
- **Creative Stretched Mode Jetpack Glance Widgets**:
  - **1×2 Vertical:** `Clock`, `My Files`, `Notes`
  - **2×1 Horizontal:** `Gallery`, `Music`, `Weather`
  - **Custom 1×2 & Custom 2×1:** Configurable widgets letting you choose any of the 167 stretched tiles (`82` vertical + `85` horizontal) and bind any installed app.

## Installing & Applying on Realme UI / ColorOS
1. Install `StarryCaveatIconPack-v2.1.0.apk` on your phone (enable "Install unknown apps" if prompted).
2. Long-press an empty area on your home screen -> tap **Icons** -> scroll to **Custom / Third-party icon packs** -> choose **Starry Caveat Icon Pack** (or apply via Nova / Lawnchair / Niagara / Smart Launcher).
3. To add Stretched Mode tiles: long-press home screen -> **Widgets** -> **Starry Caveat Icon Pack** -> drag `Clock`, `My Files`, `Notes`, `Gallery`, `Music`, `Weather`, or `Custom Tile` onto your screen.

## Build
```bash
ANDROID_HOME=/opt/android-sdk ./gradlew testDebugUnitTest assembleDebug
```
