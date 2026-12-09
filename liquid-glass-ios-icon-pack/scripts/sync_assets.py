#!/usr/bin/env python3
"""
Asset & XML synchronization script for Liquid Glass iOS Icon Pack (com.tahirlabs.liquidglass.ios.pack).
Raw-copies all 167 Clear Light + 167 Smoked Obsidian Night 1x1 RGBA icons, 5 fallback templates,
167 Light + 167 Night stretched Liquid Glass tiles, enriches manifest.json with icons_stretched,
and generates appfilter.xml, drawable.xml, iconpack.xml, theme_resources.xml, frost backdrops,
adaptive launcher icons, and 10 Glance widget_info XMLs.
"""
import importlib.util
import json
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path
from xml.sax.saxutils import escape
from PIL import Image, ImageDraw

SRC_ROOT = Path(
    "/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/"
    "a6fce0b0-0813-4a4a-a027-588ea589dfa3/scratch/liquid_glass_src"
)
P1 = SRC_ROOT / "extracted_p1"
P2 = SRC_ROOT / "extracted_p2"
P3 = SRC_ROOT / "extracted_p3"
P5_ADDON = Path(
    "/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/"
    "a6fce0b0-0813-4a4a-a027-588ea589dfa3/scratch/addons/liquid_p5"
)

PROJECT_ROOT = Path("/home/antigravity/liquid-glass-ios-icon-pack")
MAIN_DIR = PROJECT_ROOT / "app" / "src" / "main"
RES_DIR = MAIN_DIR / "res"
ASSETS_DIR = MAIN_DIR / "assets"

DRAWABLE_DIR = RES_DIR / "drawable"
DRAWABLE_NIGHT_DIR = RES_DIR / "drawable-night"
NODPI_DIR = RES_DIR / "drawable-nodpi"
NIGHT_NODPI_DIR = RES_DIR / "drawable-night-nodpi"
XML_DIR = RES_DIR / "xml"
VALUES_DIR = RES_DIR / "values"
VALUES_NIGHT_DIR = RES_DIR / "values-night"
MIPMAP_ANY_DIR = RES_DIR / "mipmap-anydpi-v26"
MIPMAP_XXXHDPI_DIR = RES_DIR / "mipmap-xxxhdpi"


def load_mapping_tables():
    # Load verified 167-icon mapping table from starry-caveat-icon-pack script cleanly
    spec = importlib.util.spec_from_file_location(
        "caveat_sync",
        "/home/antigravity/starry-caveat-icon-pack/scripts/sync_assets.py",
    )
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod.APP_MAPPINGS, mod.CATEGORIES_ORDER


def to_drawable_name(slug: str) -> str:
    return slug if slug.startswith("ic_") else f"ic_{slug}"


def ensure_dirs():
    for d in [
        DRAWABLE_DIR,
        DRAWABLE_NIGHT_DIR,
        NODPI_DIR,
        NIGHT_NODPI_DIR,
        XML_DIR,
        VALUES_DIR,
        VALUES_NIGHT_DIR,
        MIPMAP_ANY_DIR,
        MIPMAP_XXXHDPI_DIR,
        ASSETS_DIR,
    ]:
        d.mkdir(parents=True, exist_ok=True)


def copy_png_assets_and_enrich_manifest(manifest: dict) -> dict:
    light_1x1 = sorted((P1 / "light_mode").glob("*.png"))
    night_1x1 = sorted((P1 / "night_mode").glob("*.png"))
    assert len(light_1x1) == 167, f"Expected 167 light 1x1 icons, got {len(light_1x1)}"
    assert len(night_1x1) == 167, f"Expected 167 night 1x1 icons, got {len(night_1x1)}"

    # Raw bit-for-bit copy preserves indexed palette tRNS semi-transparency
    for src in light_1x1:
        shutil.copy2(src, NODPI_DIR / f"{to_drawable_name(src.stem)}.png")
    for src in night_1x1:
        shutil.copy2(src, NIGHT_NODPI_DIR / f"{to_drawable_name(src.stem)}.png")

    # Layer 1 Fallback Templates (use 100% transparent iconmask so ColorOS never erases centers)
    tpl = P1 / "new_app_templates"
    shutil.copy2(tpl / "iconback_light.png", NODPI_DIR / "iconback.png")
    shutil.copy2(tpl / "iconback_night.png", NIGHT_NODPI_DIR / "iconback.png")
    transparent_mask = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    transparent_mask.save(NODPI_DIR / "iconmask.png", "PNG")
    transparent_mask.save(NIGHT_NODPI_DIR / "iconmask.png", "PNG")
    shutil.copy2(tpl / "iconupon_light.png", NODPI_DIR / "iconupon.png")
    shutil.copy2(tpl / "iconupon_night.png", NIGHT_NODPI_DIR / "iconupon.png")

    # Stretched Liquid Glass Mode Tiles (part2 = light, part3 = night)
    st_light = sorted((P2 / "stretched_mode" / "light").glob("*.png"))
    st_night = sorted((P3 / "stretched_mode" / "night").glob("*.png"))
    assert len(st_light) == 167, f"Expected 167 stretched light tiles, got {len(st_light)}"
    assert len(st_night) == 167, f"Expected 167 stretched night tiles, got {len(st_night)}"
    assert [p.name for p in st_light] == [p.name for p in st_night], "Light/Night stretched file mismatch"

    manifest_slugs = set(manifest["icons_1x1"])
    stretched_entries = []
    for src_l, src_n in zip(st_light, st_night):
        shutil.copy2(src_l, NODPI_DIR / f"st_{src_l.stem}.png")
        shutil.copy2(src_n, NIGHT_NODPI_DIR / f"st_{src_n.stem}.png")
        app_slug, orientation = src_l.stem.rsplit("_", 1)
        assert app_slug in manifest_slugs, f"Unknown stretched app slug: {app_slug}"
        assert orientation in ("1x2", "2x1"), f"Unexpected orientation: {orientation}"
        stretched_entries.append(
            {
                "app": app_slug,
                "orientation": orientation,
                "light": f"stretched_mode/light/{src_l.name}",
                "night": f"stretched_mode/night/{src_n.name}",
            }
        )

    # Wallpaper preview hero asset
    shutil.copy2(P1 / "WALLPAPER_PREVIEW.png", NODPI_DIR / "wallpaper_preview_hero.png")

    # Part 5 Add-on: Wallpapers, QS Icons, UI Components, System UI Preview
    for sub in ["wallpapers", "qs_icons", "ui_components"]:
        dst = ASSETS_DIR / sub
        if dst.exists():
            shutil.rmtree(dst)
        shutil.copytree(P5_ADDON / sub, dst)
    shutil.copy2(
        P5_ADDON / "previews" / "liquid_glass_system_ui_day_night_preview.png",
        ASSETS_DIR / "system_ui_preview.png",
    )

    # Generate monochrome alpha-only white TileService icons (96x96) from qs_icons/night_active
    qs_map = {
        "ic_qs_auto_wallpaper": "dark_mode.png",
        "ic_qs_torch": "torch.png",
        "ic_qs_dnd": "dnd_moon.png",
        "ic_qs_focus": "focus.png",
        "ic_qs_eye_comfort": "eye_comfort.png",
        "ic_qs_gt_mode": "gt_mode.png",
        "ic_qs_screen_record": "screen_record.png",
    }
    for res_name, fname in qs_map.items():
        with Image.open(P5_ADDON / "qs_icons" / "night_active" / fname).convert("RGBA") as im:
            w, h = im.size
            px = im.load()
            mono = Image.new("RGBA", (w, h), (0, 0, 0, 0))
            mpx = mono.load()
            for y in range(h):
                for x in range(w):
                    r, g, b, a = px[x, y]
                    if a < 20:
                        continue
                    dist_center = ((x - w / 2) ** 2 + (y - h / 2) ** 2) ** 0.5
                    # Bright white glyph inside center icon disk
                    if dist_center < w * 0.34 and r > 215 and g > 215 and b > 215:
                        mpx[x, y] = (255, 255, 255, a)
            mono.resize((96, 96), Image.Resampling.LANCZOS).save(DRAWABLE_DIR / f"{res_name}.png", "PNG")

    # Enrich manifest.json with icons_stretched
    enriched = dict(manifest)
    enriched["icons_stretched"] = stretched_entries
    enriched["stretched_1x2_count"] = sum(1 for e in stretched_entries if e["orientation"] == "1x2")
    enriched["stretched_2x1_count"] = sum(1 for e in stretched_entries if e["orientation"] == "2x1")
    (ASSETS_DIR / "manifest.json").write_text(json.dumps(enriched, indent=2), encoding="utf-8")
    return enriched


def create_launcher_icons_and_frost_drawables():
    src_path = P1 / "night_mode" / "liquid_glass_app.png"
    with Image.open(src_path).convert("RGBA") as im:
        # Extract luminous white crystal squircle glyph from liquid_glass_app.png
        fg = Image.new("RGBA", im.size, (0, 0, 0, 0))
        src_px = im.load()
        fg_px = fg.load()
        for y in range(im.height):
            for x in range(im.width):
                r, g, b, _a = src_px[x, y]
                lum = 0.299 * r + 0.587 * g + 0.114 * b
                if lum >= 165:
                    alpha = int(min(255, max(0, (lum - 155) / 70.0 * 255)))
                    fg_px[x, y] = (246, 250, 255, alpha)

        # Center inside 432x432 adaptive foreground safe zone
        fg_canvas = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
        scaled_fg = fg.resize((288, 288), Image.Resampling.LANCZOS)
        fg_canvas.paste(scaled_fg, ((432 - 288) // 2, (432 - 288) // 2), scaled_fg)
        fg_canvas.save(NODPI_DIR / "ic_launcher_fg.png", "PNG")

        # Build legacy 192x192 xxxhdpi launcher icon composited over sapphire gradient
        bg = Image.new("RGBA", (192, 192))
        bg_px = bg.load()
        for y in range(192):
            for x in range(192):
                t = (x + y) / 382.0
                r = int(13 * (1 - t) + 26 * t)
                g = int(36 * (1 - t) + 59 * t)
                b = int(72 * (1 - t) + 115 * t)
                bg_px[x, y] = (r, g, b, 255)

        legacy_icon = im.resize((192, 192), Image.Resampling.LANCZOS)
        composited = Image.alpha_composite(bg, legacy_icon)
        composited.save(MIPMAP_XXXHDPI_DIR / "ic_launcher.png", "PNG")

        mask = Image.new("L", (192, 192), 0)
        ImageDraw.Draw(mask).ellipse((4, 4, 188, 188), fill=255)
        round_im = Image.new("RGBA", (192, 192), (0, 0, 0, 0))
        round_im.paste(composited, (0, 0), mask)
        round_im.save(MIPMAP_XXXHDPI_DIR / "ic_launcher_round.png", "PNG")

    bg_xml = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <gradient
        android:angle="135"
        android:startColor="#0D2448"
        android:centerColor="#1A3B73"
        android:endColor="#091428"
        android:type="linear" />
</shape>
"""
    (DRAWABLE_DIR / "bg_launcher_liquid_glass.xml").write_text(bg_xml, encoding="utf-8")

    adaptive_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/bg_launcher_liquid_glass" />
    <foreground android:drawable="@drawable/ic_launcher_fg" />
    <monochrome android:drawable="@drawable/ic_launcher_fg" />
</adaptive-icon>
"""
    (MIPMAP_ANY_DIR / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
    (MIPMAP_ANY_DIR / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")

    # Translucent Glass Frost Backdrops for Jetpack Glance Widgets
    frost_light = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="#22FFFFFF" />
    <corners android:radius="28dp" />
    <stroke
        android:width="1dp"
        android:color="#55FFFFFF" />
</shape>
"""
    (DRAWABLE_DIR / "bg_glass_widget_frost.xml").write_text(frost_light, encoding="utf-8")

    frost_night = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="#330A1324" />
    <corners android:radius="28dp" />
    <stroke
        android:width="1dp"
        android:color="#40DCE6FF" />
</shape>
"""
    (DRAWABLE_NIGHT_DIR / "bg_glass_widget_frost.xml").write_text(frost_night, encoding="utf-8")


def generate_xml_files(manifest: dict, app_mappings: dict, categories_order: list):
    manifest_slugs = set(manifest["icons_1x1"])
    mapped_slugs = set(app_mappings.keys())
    assert manifest_slugs == mapped_slugs, (
        f"Mismatch! Missing: {manifest_slugs - mapped_slugs}, Extra: {mapped_slugs - manifest_slugs}"
    )

    seen_components = set()
    appfilter_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<resources>",
        '    <iconback img1="iconback" />',
        '    <iconupon img1="iconupon" />',
        '    <scale factor="0.68" />',
        "",
    ]

    for slug in manifest["icons_1x1"]:
        label, _cat, components = app_mappings[slug]
        res_name = to_drawable_name(slug)
        safe_label = label.replace("--", "-")
        appfilter_lines.append(f"    <!-- {safe_label} -->")
        for comp in components:
            assert comp not in seen_components, f"Duplicate component: {comp}"
            seen_components.add(comp)
            appfilter_lines.append(
                f'    <item component="ComponentInfo{{{escape(comp)}}}" drawable="{escape(res_name)}" />'
            )

    appfilter_lines.append("</resources>")
    appfilter_content = "\n".join(appfilter_lines) + "\n"
    (XML_DIR / "appfilter.xml").write_text(appfilter_content, encoding="utf-8")
    (ASSETS_DIR / "appfilter.xml").write_text(appfilter_content, encoding="utf-8")

    # drawable.xml
    drawable_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<resources>",
        "    <version>1</version>",
        "",
    ]
    by_cat = {c: [] for c in categories_order}
    for slug in manifest["icons_1x1"]:
        _label, cat, _comps = app_mappings[slug]
        by_cat[cat].append(to_drawable_name(slug))

    for cat in categories_order:
        drawable_lines.append(f'    <category title="{escape(cat)}" />')
        for res_name in sorted(by_cat[cat]):
            drawable_lines.append(f'    <item drawable="{escape(res_name)}" />')
        drawable_lines.append("")

    drawable_lines.append("</resources>")
    drawable_content = "\n".join(drawable_lines) + "\n"
    (XML_DIR / "drawable.xml").write_text(drawable_content, encoding="utf-8")
    (ASSETS_DIR / "drawable.xml").write_text(drawable_content, encoding="utf-8")

    # values/iconpack.xml
    all_drawables = [to_drawable_name(s) for s in manifest["icons_1x1"]]
    iconpack_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<resources>",
        '    <string-array name="icon_pack" translatable="false">',
    ]
    for d in all_drawables:
        iconpack_lines.append(f"        <item>{d}</item>")
    iconpack_lines.append("    </string-array>")
    iconpack_lines.append('    <string-array name="theme_iconpack" translatable="false">')
    for d in all_drawables:
        iconpack_lines.append(f"        <item>{d}</item>")
    iconpack_lines.append("    </string-array>")
    iconpack_lines.append("</resources>")
    (VALUES_DIR / "iconpack.xml").write_text("\n".join(iconpack_lines) + "\n", encoding="utf-8")

    # theme_resources.xml
    theme_res = """<?xml version="1.0" encoding="utf-8"?>
<Theme version="1">
    <Label value="Liquid Glass iOS Icon Pack" />
    <Wallpaper image="wallpaper_preview_hero" />
    <LockScreenWallpaper image="st_clock_1x2" />
    <ThemePreview image="st_clock_1x2" />
    <ThemePreviewWork image="st_my_files_1x2" />
    <ThemePreviewMenu image="st_gemini_2x1" />
    <DockMenuAppIcon selector="ic_fallback_generic" />
</Theme>
"""
    (XML_DIR / "theme_resources.xml").write_text(theme_res, encoding="utf-8")
    (ASSETS_DIR / "theme_resources.xml").write_text(theme_res, encoding="utf-8")

    acc_xml = """<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagRequestFilterKeyEvents"
    android:canRequestFilterKeyEvents="true"
    android:description="@string/volume_hud_service_desc"
    android:notificationTimeout="50" />
"""
    (XML_DIR / "accessibility_volume_config.xml").write_text(acc_xml, encoding="utf-8")

    colors_xml = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="glass_obsidian_bg">#0B1220</color>
    <color name="glass_obsidian_surface">#162238</color>
    <color name="glass_frost_ink">#E9F0FF</color>
    <color name="glass_mist_bg">#EEF3FA</color>
    <color name="glass_crystal_surface">#FFFFFF</color>
    <color name="glass_slate_ink">#0F1A2E</color>
</resources>
"""
    (VALUES_DIR / "colors.xml").write_text(colors_xml, encoding="utf-8")

    strings_xml = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Liquid Glass iOS Icon Pack</string>
    <string name="theme_title">Liquid Glass iOS Icon Pack</string>
    <string name="theme_description">167 true semi-transparent RGBA Clear Light &amp; Smoked Obsidian Glass icons, 167 Stretched Liquid Glass tiles, Auto Day/Night Wallpapers, and Custom System UI.</string>
    <string name="theme_author">Tahir Labs</string>
    <string name="widget_clock_label">Liquid Glass Clock (1x2)</string>
    <string name="widget_files_label">Liquid Glass Files (1x2)</string>
    <string name="widget_notes_label">Liquid Glass Notes (1x2)</string>
    <string name="widget_weather_label">Liquid Glass Weather (1x2)</string>
    <string name="widget_gallery_label">Liquid Glass Gallery (2x1)</string>
    <string name="widget_music_label">Liquid Glass Music (2x1)</string>
    <string name="widget_gemini_label">Liquid Glass Gemini (2x1)</string>
    <string name="widget_whatsapp_label">Liquid Glass WhatsApp (2x1)</string>
    <string name="widget_custom_1x2_label">Liquid Glass Custom Tile (1x2)</string>
    <string name="widget_custom_2x1_label">Liquid Glass Custom Tile (2x1)</string>
    <string name="qs_auto_wallpaper">Liquid Glass Wallpaper</string>
    <string name="qs_torch">Glass Torch</string>
    <string name="qs_dnd">Glass DND</string>
    <string name="qs_focus">Glass Focus</string>
    <string name="qs_eye_comfort">Eye Comfort</string>
    <string name="qs_gt_mode">GT / Performance</string>
    <string name="qs_screen_record">Screen Record</string>
    <string name="volume_hud_service_label">Liquid Glass Volume HUD</string>
    <string name="volume_hud_service_desc">Optional translucent Liquid Glass Volume Panel overlay synced to Day/Night mode when pressing volume keys.</string>
</resources>
"""
    (VALUES_DIR / "strings.xml").write_text(strings_xml, encoding="utf-8")

    themes_light = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.LiquidGlassIos" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/glass_mist_bg</item>
        <item name="android:statusBarColor">@color/glass_mist_bg</item>
        <item name="android:navigationBarColor">@color/glass_mist_bg</item>
        <item name="android:windowLightStatusBar">true</item>
    </style>
</resources>
"""
    (VALUES_DIR / "themes.xml").write_text(themes_light, encoding="utf-8")

    themes_night = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.LiquidGlassIos" parent="android:Theme.Material.NoActionBar">
        <item name="android:windowBackground">@color/glass_obsidian_bg</item>
        <item name="android:statusBarColor">@color/glass_obsidian_bg</item>
        <item name="android:navigationBarColor">@color/glass_obsidian_bg</item>
        <item name="android:windowLightStatusBar">false</item>
    </style>
</resources>
"""
    (VALUES_NIGHT_DIR / "themes.xml").write_text(themes_night, encoding="utf-8")


def generate_widget_info_xmls():
    cfg_cls = "com.tahirlabs.liquidglass.ios.pack.widgets.StretchedWidgetConfigActivity"
    widgets = [
        ("widget_info_clock_1x2.xml", "st_clock_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_files_1x2.xml", "st_my_files_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_notes_1x2.xml", "st_notes_realme_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_weather_1x2.xml", "st_weather_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_custom_1x2.xml", "st_clock_1x2", "56dp", "110dp", "1", "2", cfg_cls),
        ("widget_info_gallery_2x1.xml", "st_photos_realme_2x1", "110dp", "56dp", "2", "1", None),
        ("widget_info_music_2x1.xml", "st_music_note_2x1", "110dp", "56dp", "2", "1", None),
        ("widget_info_gemini_2x1.xml", "st_gemini_2x1", "110dp", "56dp", "2", "1", None),
        ("widget_info_whatsapp_2x1.xml", "st_whatsapp_2x1", "110dp", "56dp", "2", "1", None),
        ("widget_info_custom_2x1.xml", "st_music_note_2x1", "110dp", "56dp", "2", "1", cfg_cls),
    ]
    for fname, preview, min_w, min_h, cw, ch, cfg in widgets:
        cfg_attr = f'\n    android:configure="{cfg}"\n    android:widgetFeatures="reconfigurable"' if cfg else ""
        content = f"""<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="{min_w}"
    android:minHeight="{min_h}"
    android:targetCellWidth="{cw}"
    android:targetCellHeight="{ch}"
    android:updatePeriodMillis="0"
    android:resizeMode="horizontal|vertical"
    android:widgetCategory="home_screen"
    android:previewImage="@drawable/{preview}"
    android:initialLayout="@layout/glance_default_loading_layout"{cfg_attr} />
"""
        (XML_DIR / fname).write_text(content, encoding="utf-8")


def verify_all(manifest: dict):
    nodpi_files = {p.stem for p in NODPI_DIR.glob("*.png")}
    night_files = {p.stem for p in NIGHT_NODPI_DIR.glob("*.png")}

    for slug in manifest["icons_1x1"]:
        res_name = to_drawable_name(slug)
        assert res_name in nodpi_files, f"Missing light 1x1: {res_name}"
        assert res_name in night_files, f"Missing night 1x1: {res_name}"
        assert not res_name.startswith("ic_ic_"), f"Double prefix: {res_name}"

    for entry in manifest["icons_stretched"]:
        stem = Path(entry["light"]).stem
        st_name = f"st_{stem}"
        assert st_name in nodpi_files, f"Missing light stretched: {st_name}"
        assert st_name in night_files, f"Missing night stretched: {st_name}"

    for tpl in ["iconback", "iconupon", "iconmask"]:
        assert tpl in nodpi_files and tpl in night_files
    assert "wallpaper_preview_hero" in nodpi_files

    for xml_path in sorted(XML_DIR.glob("*.xml")):
        ET.parse(xml_path)
    for xml_path in [
        ASSETS_DIR / "appfilter.xml",
        ASSETS_DIR / "drawable.xml",
        VALUES_DIR / "iconpack.xml",
        DRAWABLE_DIR / "bg_glass_widget_frost.xml",
        DRAWABLE_NIGHT_DIR / "bg_glass_widget_frost.xml",
    ]:
        ET.parse(xml_path)

    af_root = ET.parse(XML_DIR / "appfilter.xml").getroot()
    items = af_root.findall("item")
    comps = [i.attrib["component"] for i in items]
    assert len(comps) == len(set(comps)), "Duplicate component in appfilter.xml"
    expected = {to_drawable_name(s) for s in manifest["icons_1x1"]}
    assert expected == {i.attrib["drawable"] for i in items}

    dx_root = ET.parse(XML_DIR / "drawable.xml").getroot()
    assert expected == {i.attrib["drawable"] for i in dx_root.findall("item")}

    # Verify semi-transparency preserved in sample PNGs
    for sample in [NODPI_DIR / "ic_gemini.png", NIGHT_NODPI_DIR / "ic_gemini.png", NODPI_DIR / "st_clock_1x2.png"]:
        with Image.open(sample) as im:
            ext = im.convert("RGBA").getextrema()
            assert ext[3][0] < 255, f"Expected semi-transparency in {sample}, got alpha extrema {ext[3]}"

    print(
        f"LIQUID GLASS SYNC OK: {len(nodpi_files)} light PNGs, {len(night_files)} night PNGs, "
        f"{len(comps)} appfilter mappings, {len(manifest['icons_stretched'])} stretched tiles "
        f"({manifest['stretched_1x2_count']} 1x2 + {manifest['stretched_2x1_count']} 2x1)."
    )


def main():
    ensure_dirs()
    app_mappings, categories_order = load_mapping_tables()
    with open(P1 / "manifest.json", encoding="utf-8") as f:
        manifest = json.load(f)
    enriched = copy_png_assets_and_enrich_manifest(manifest)
    create_launcher_icons_and_frost_drawables()
    generate_xml_files(enriched, app_mappings, categories_order)
    generate_widget_info_xmls()
    verify_all(enriched)


if __name__ == "__main__":
    main()
