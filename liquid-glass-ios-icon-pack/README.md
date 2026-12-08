# Liquid Glass iOS Icon Pack (`com.tahirlabs.liquidglass.ios.pack`)

Production Android Icon Pack & Jetpack Glance Stretched Widget APK (`v1.0.0`, `minSdk 26`, `targetSdk 35`) built from the **Liquid Glass iOS Realme Icon Pack** true semi-transparent RGBA assets.

## What's Inside
- **167 Clear Light Glass + 167 Smoked Obsidian Dark Glass 1×1 Icons** (`drawable-nodpi/` & `drawable-night-nodpi/`): hard-cornered true semi-transparent RGBA PNGs so Realme UI squircle-clips them cleanly while your wallpaper shines through the glass rim and frosted plate.
- **246 Component Mappings** in `res/xml/appfilter.xml` (all 167 unique icons, shared `ic_android_generic` & `ic_flutter_generic` groups, and all 13 distinct similar-app pairs).
- **3-Layer Glass Fallback for New / Unthemed Apps**:
  1. **Layer 1 (`appfilter.xml` Masking):** `iconback`, `iconmask`, `iconupon`, `<scale factor="0.72" />`.
  2. **Layer 2 (Unthemed Apps Scanner):** Scans installed launcher apps, previews each inside the translucent Liquid Glass plate + diagonal specular sheen (`iconback`/`iconmask`/`iconupon`), and provides 1-tap **Export Unthemed List**.
  3. **Layer 3 (1-Line Icon Addition):**
     1. Drop Clear Light RGBA PNG into `app/src/main/res/drawable-nodpi/ic_<app_slug>.png`
     2. Drop Smoked Dark RGBA PNG into `app/src/main/res/drawable-night-nodpi/ic_<app_slug>.png`
     3. Add 1 line to `app/src/main/res/xml/appfilter.xml` (and `assets/appfilter.xml`):
        `<item component="ComponentInfo{com.example.pkg/com.example.pkg.MainActivity}" drawable="ic_<app_slug>" />`
- **Stretched Liquid Glass Jetpack Glance Widgets (8 Flagship + 2 Custom)**:
  - **1×2 Vertical:** `Clock`, `My Files`, `Notes`, `Weather` (`83` total `1x2` tiles available via `Custom 1x2`)
  - **2×1 Horizontal:** `Gallery`, `Music`, `Gemini`, `WhatsApp` (`84` total `2x1` tiles available via `Custom 2x1`)

## Build
```bash
ANDROID_HOME=/opt/android-sdk ./gradlew testDebugUnitTest assembleDebug
```
