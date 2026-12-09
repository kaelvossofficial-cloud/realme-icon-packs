#!/usr/bin/env python3
"""
Asset & XML synchronization script for Starry Caveat Icon Pack (com.tahirlabs.starrycaveat.pack).
Copies all 167 Light + 167 Night 1x1 icons, 5 fallback templates, 167 Light + 167 Night stretched tiles,
and generates appfilter.xml, drawable.xml, iconpack.xml, theme_resources.xml, and adaptive launcher icons.
"""
import json
import os
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image

SRC_ROOT = Path(
    "/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/"
    "a6fce0b0-0813-4a4a-a027-588ea589dfa3/scratch/drive_src"
)
P1 = SRC_ROOT / "extracted_p1"
P2 = SRC_ROOT / "extracted_p2"

P4_ADDON = Path(
    "/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/"
    "a6fce0b0-0813-4a4a-a027-588ea589dfa3/scratch/addons/starry_p4"
)

PROJECT_ROOT = Path("/home/antigravity/starry-caveat-icon-pack")
MAIN_DIR = PROJECT_ROOT / "app" / "src" / "main"
RES_DIR = MAIN_DIR / "res"
ASSETS_DIR = MAIN_DIR / "assets"

DRAWABLE_DIR = RES_DIR / "drawable"
NODPI_DIR = RES_DIR / "drawable-nodpi"
NIGHT_NODPI_DIR = RES_DIR / "drawable-night-nodpi"
XML_DIR = RES_DIR / "xml"
VALUES_DIR = RES_DIR / "values"
VALUES_NIGHT_DIR = RES_DIR / "values-night"
MIPMAP_ANY_DIR = RES_DIR / "mipmap-anydpi-v26"
MIPMAP_XXXHDPI_DIR = RES_DIR / "mipmap-xxxhdpi"


def to_drawable_name(slug: str) -> str:
    return slug if slug.startswith("ic_") else f"ic_{slug}"


def ensure_dirs():
    for d in [
        DRAWABLE_DIR,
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


def copy_png_assets(manifest: dict):
    light_1x1 = sorted((P1 / "light_mode").glob("*.png"))
    night_1x1 = sorted((P1 / "night_mode").glob("*.png"))
    assert len(light_1x1) == 167, f"Expected 167 light icons, got {len(light_1x1)}"
    assert len(night_1x1) == 167, f"Expected 167 night icons, got {len(night_1x1)}"

    for src in light_1x1:
        res_name = to_drawable_name(src.stem)
        shutil.copy2(src, NODPI_DIR / f"{res_name}.png")

    for src in night_1x1:
        res_name = to_drawable_name(src.stem)
        shutil.copy2(src, NIGHT_NODPI_DIR / f"{res_name}.png")

    # Layer 1 Fallback Templates (use 100% transparent iconmask so ColorOS never erases centers)
    tpl = P1 / "new_app_templates"
    shutil.copy2(tpl / "iconback_light.png", NODPI_DIR / "iconback.png")
    shutil.copy2(tpl / "iconback_night.png", NIGHT_NODPI_DIR / "iconback.png")
    transparent_mask = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    transparent_mask.save(NODPI_DIR / "iconmask.png", "PNG")
    transparent_mask.save(NIGHT_NODPI_DIR / "iconmask.png", "PNG")
    shutil.copy2(tpl / "iconupon_light.png", NODPI_DIR / "iconupon.png")
    shutil.copy2(tpl / "iconupon_night.png", NIGHT_NODPI_DIR / "iconupon.png")

    # Stretched Mode Tiles (167 light + 167 night)
    st_light = sorted((P2 / "stretched_mode" / "light").glob("*.png"))
    st_night = sorted((P2 / "stretched_mode" / "night").glob("*.png"))
    assert len(st_light) == 167, f"Expected 167 stretched light tiles, got {len(st_light)}"
    assert len(st_night) == 167, f"Expected 167 stretched night tiles, got {len(st_night)}"

    for src in st_light:
        shutil.copy2(src, NODPI_DIR / f"st_{src.stem}.png")
    for src in st_night:
        shutil.copy2(src, NIGHT_NODPI_DIR / f"st_{src.stem}.png")

    # Copy manifest.json to assets
    shutil.copy2(P1 / "manifest.json", ASSETS_DIR / "manifest.json")

    # Part 4 Add-on: Wallpapers, QS Icons, UI Components, System UI Preview
    for sub in ["wallpapers", "qs_icons", "ui_components"]:
        dst = ASSETS_DIR / sub
        if dst.exists():
            shutil.rmtree(dst)
        shutil.copytree(P4_ADDON / sub, dst)
    shutil.copy2(
        P4_ADDON / "previews" / "starry_caveat_system_ui_day_night_preview.png",
        ASSETS_DIR / "system_ui_preview.png",
    )

    # Generate monochrome alpha-only white TileService icons (96x96) from qs_icons/day_active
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
        with Image.open(P4_ADDON / "qs_icons" / "day_active" / fname).convert("RGBA") as im:
            w, h = im.size
            px = im.load()
            mono = Image.new("RGBA", (w, h), (0, 0, 0, 0))
            mpx = mono.load()
            # In starry day_active, glyph is cream/light on dark circle or dark on cream circle:
            # Extract foreground glyph relative to corner pixel
            corner_lum = sum(px[2, 2][:3]) / 3.0
            for y in range(h):
                for x in range(w):
                    r, g, b, a = px[x, y]
                    if a < 20:
                        continue
                    lum = (r + g + b) / 3.0
                    dist_center = ((x - w / 2) ** 2 + (y - h / 2) ** 2) ** 0.5
                    # Keep only contrasting glyph pixels inside the inner 76% circle
                    if dist_center < w * 0.36 and abs(lum - corner_lum) > 55:
                        mpx[x, y] = (255, 255, 255, a)
            mono.resize((96, 96), Image.Resampling.LANCZOS).save(DRAWABLE_DIR / f"{res_name}.png", "PNG")



def create_launcher_icons():
    """Create adaptive icon foreground + legacy xxxhdpi launcher icons from ic_fallback_generic_night."""
    src_path = P1 / "new_app_templates" / "ic_fallback_generic_night.png"
    with Image.open(src_path).convert("RGBA") as im:
        # Build transparent foreground (432x432) where dark navy background (#0E1E38) becomes transparent
        fg = Image.new("RGBA", im.size, (0, 0, 0, 0))
        src_px = im.load()
        fg_px = fg.load()
        bg_r, bg_g, bg_b = 14, 30, 56
        for y in range(im.height):
            for x in range(im.width):
                r, g, b, a = src_px[x, y]
                dist = abs(r - bg_r) + abs(g - bg_g) + abs(b - bg_b)
                if dist > 45:
                    # Preserve warm cream ink (#F2DFB2) cleanly
                    fg_px[x, y] = (r, g, b, a)
        # Fit into safe zone of 432x432 adaptive foreground canvas (~64% size centered)
        fg_canvas = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
        scaled = fg.resize((276, 276), Image.Resampling.LANCZOS)
        fg_canvas.paste(scaled, ((432 - 276) // 2, (432 - 276) // 2), scaled)
        fg_canvas.save(NODPI_DIR / "ic_launcher_fg.png", "PNG")

        # Legacy xxxhdpi 192x192 launcher icons
        legacy = im.resize((192, 192), Image.Resampling.LANCZOS)
        legacy.save(MIPMAP_XXXHDPI_DIR / "ic_launcher.png", "PNG")
        # Round variant masked to circle
        mask = Image.new("L", (192, 192), 0)
        from PIL import ImageDraw
        draw = ImageDraw.Draw(mask)
        draw.ellipse((4, 4, 188, 188), fill=255)
        round_im = Image.new("RGBA", (192, 192), (0, 0, 0, 0))
        round_im.paste(legacy, (0, 0), mask)
        round_im.save(MIPMAP_XXXHDPI_DIR / "ic_launcher_round.png", "PNG")

    adaptive_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/starry_night_bg" />
    <foreground android:drawable="@drawable/ic_launcher_fg" />
    <monochrome android:drawable="@drawable/ic_launcher_fg" />
</adaptive-icon>
"""
    (MIPMAP_ANY_DIR / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
    (MIPMAP_ANY_DIR / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")


# Complete mappings for ALL 167 1x1 icons.
# Key = manifest slug; Value = (label, category, list of ComponentInfo{pkg/activity})
APP_MAPPINGS = {
    # === Shared Generic Mappings (Prompt Section A.3) ===
    "ic_android_generic": (
        "Android Generic (ECOLASH / StandBy Desk / WaveDrop)",
        "Generic & Fallback",
        [
            "com.ecolash.app/com.ecolash.app.MainActivity",
            "com.standbydesk.app/com.standbydesk.app.MainActivity",
            "com.wavedrop.app/com.wavedrop.app.MainActivity",
        ],
    ),
    "ic_flutter_generic": (
        "Flutter Generic (Creaseball / Finale Task Core / Sticky)",
        "Generic & Fallback",
        [
            "com.creaseball.app/com.creaseball.app.MainActivity",
            "com.finaletaskcore.app/com.finaletaskcore.app.MainActivity",
            "com.sticky.notes.flutter/com.sticky.notes.flutter.MainActivity",
        ],
    ),
    "ic_fallback_generic": (
        "Starry Caveat Fallback Tile",
        "Generic & Fallback",
        [
            "com.tahirlabs.starrycaveat.fallback/com.tahirlabs.starrycaveat.fallback.MainActivity",
        ],
    ),

    # === 13 Distinct Similar-Looking Pairs (Prompt Section A.4) ===
    "calendar_google": (
        "Google Calendar",
        "Google Suite",
        [
            "com.google.android.calendar/com.android.calendar.AllInOneActivity",
            "com.google.android.calendar/com.android.calendar.LaunchActivity",
        ],
    ),
    "calendar_realme": (
        "Realme Calendar",
        "Realme & System",
        [
            "com.coloros.calendar/com.android.calendar.AllInOneActivity",
            "com.oplus.calendar/com.android.calendar.AllInOneActivity",
            "com.android.calendar/com.android.calendar.AllInOneActivity",
            "com.oneplus.calendar/com.android.calendar.AllInOneActivity",
        ],
    ),
    "contacts_google": (
        "Google Contacts",
        "Google Suite",
        [
            "com.google.android.contacts/com.android.contacts.activities.PeopleActivity",
        ],
    ),
    "contacts_realme": (
        "Realme Contacts",
        "Realme & System",
        [
            "com.android.contacts/com.android.contacts.activities.PeopleActivity",
            "com.android.contacts/com.android.contacts.activities.DialtactsActivity",
            "com.coloros.contacts/com.android.contacts.activities.PeopleActivity",
            "com.coloros.contacts/com.coloros.contacts.activities.PeopleActivity",
            "com.oplus.contacts/com.android.contacts.activities.PeopleActivity",
            "com.oplus.contacts/com.oplus.contacts.activities.PeopleActivity",
        ],
    ),
    "copilot": (
        "Microsoft Copilot",
        "AI & Assistants",
        [
            "com.microsoft.copilot/com.microsoft.copilot.MainActivity",
            "com.microsoft.copilot/com.microsoft.copilot.main.MainActivity",
            "com.microsoft.copilot/com.microsoft.copilot.LauncherActivity",
            "com.microsoft.copilot/com.microsoft.sapphire.app.MainActivity",
            "com.microsoft.copilot/com.microsoft.sapphire.app.SapphireActivity",
            "com.microsoft.copilot/com.microsoft.sapphire.app.LauncherActivity",
            "com.microsoft.copilot/com.microsoft.sapphire.app.SplashActivity",
            "com.microsoft.copilot/com.microsoft.copilot.SplashActivity",
            "com.microsoft.copilot/com.microsoft.copilot.ui.MainActivity",
        ],
    ),
    "copilot_legacy": (
        "Copilot Legacy (Bing)",
        "AI & Assistants",
        [
            "com.microsoft.bing/com.microsoft.sapphire.app.MainActivity",
            "com.microsoft.bing/com.microsoft.clients.bing.app.MainActivity",
        ],
    ),
    "blockit_lock": (
        "Blockit (Lock Variant)",
        "Productivity & Dev",
        [
            "com.hypenet.focused/com.hypenet.focused.MainActivity",
        ],
    ),
    "blockit_square": (
        "Blockit (Square Variant)",
        "Productivity & Dev",
        [
            "com.hypenet.focused.pro/com.hypenet.focused.pro.MainActivity",
            "com.blockit.timer/com.blockit.timer.MainActivity",
        ],
    ),
    "messages_google": (
        "Google Messages",
        "Google Suite",
        [
            "com.google.android.apps.messaging/com.google.android.apps.messaging.ui.ConversationListActivity",
            "com.google.android.apps.messaging/com.google.android.apps.messaging.main.MainActivity",
        ],
    ),
    "messages_realme": (
        "Realme Messages",
        "Realme & System",
        [
            "com.android.mms/com.android.mms.ui.ConversationList",
            "com.coloros.mms/com.android.mms.ui.ConversationList",
            "com.oplus.mms/com.android.mms.ui.ConversationList",
        ],
    ),
    "phone_google": (
        "Google Phone",
        "Google Suite",
        [
            "com.google.android.dialer/com.google.android.dialer.extensions.GoogleDialtactsActivity",
            "com.google.android.dialer/com.android.dialer.main.impl.MainActivity",
        ],
    ),
    "phone_realme": (
        "Realme Dialer (ODialer)",
        "Realme & System",
        [
            "com.oplus.dialer/com.android.dialer.main.impl.MainActivity",
            "com.coloros.dialer/com.android.dialer.main.impl.MainActivity",
            "com.android.dialer/com.android.dialer.main.impl.MainActivity",
            "com.oneplus.dialer/com.android.dialer.main.impl.MainActivity",
            "com.android.incallui/com.android.incallui.DialtactsActivity",
        ],
    ),
    "photos_google": (
        "Google Photos",
        "Google Suite",
        [
            "com.google.android.apps.photos/com.google.android.apps.photos.home.HomeActivity",
        ],
    ),
    "photos_realme": (
        "Realme Photos",
        "Realme & System",
        [
            "com.coloros.gallery3d/com.oppo.gallery3d.app.Gallery",
            "com.coloros.gallery3d/com.oppo.gallery3d.app.GalleryActivity",
            "com.coloros.gallery3d/com.coloros.gallery3d.app.Gallery",
            "com.coloros.gallery3d/com.coloros.gallery3d.app.GalleryActivity",
            "com.oplus.gallery3d/com.oplus.gallery3d.app.Gallery",
            "com.oplus.gallery3d/com.oplus.gallery3d.app.GalleryActivity",
            "com.oneplus.gallery/com.oneplus.gallery.OPGalleryActivity",
            "com.oneplus.gallery/com.oneplus.gallery.OPGalleryMainActivity",
        ],
    ),
    "payoneer": (
        "Payoneer",
        "Finance & Pakistan",
        [
            "com.payoneer.android/com.payoneer.android.MainActivity",
            "com.payoneer.android/com.payoneer.mobile.app.MainActivity",
        ],
    ),
    "payoneer_papa": (
        "Payoneer (Dual / Cloned)",
        "Finance & Pakistan",
        [
            "com.payoneer.android.dual/com.payoneer.android.MainActivity",
            "com.payoneer.papa/com.payoneer.papa.MainActivity",
        ],
    ),
    "qwen": (
        "Qwen",
        "AI & Assistants",
        [
            "com.aliyun.tongyi/com.aliyun.tongyi.MainActivity",
            "com.aliyun.tongyi/com.aliyun.tongyi.SplashActivity",
            "com.tongyi.intl/com.tongyi.intl.MainActivity",
            "com.tongyi.intl/com.tongyi.intl.SplashActivity",
            "com.tongyi.intl/com.alibaba.tongyi.MainActivity",
            "ai.qwen.app/ai.qwen.app.MainActivity",
            "com.qwen2dot5max.qwenaibot/com.qwen2dot5max.qwenaibot.MainActivity",
        ],
    ),
    "qwen_studio": (
        "Qwen Studio",
        "AI & Assistants",
        [
            "ai.qwenlm.chat.android/ai.qwenlm.chat.android.MainActivity",
            "ai.qwenlm.chat.android/ai.qwenlm.chat.android.SplashActivity",
            "com.alibaba.qwen/com.alibaba.qwen.MainActivity",
        ],
    ),
    "whatsapp": (
        "WhatsApp",
        "Social & Messaging",
        [
            "com.whatsapp/com.whatsapp.Main",
            "com.whatsapp/com.whatsapp.HomeActivity",
        ],
    ),
    "wa_business": (
        "WhatsApp Business",
        "Social & Messaging",
        [
            "com.whatsapp.w4b/com.whatsapp.Main",
            "com.whatsapp.w4b/com.whatsapp.HomeActivity",
        ],
    ),
    "files_google": (
        "Files by Google",
        "Google Suite",
        [
            "com.google.android.apps.nbu.files/com.google.android.apps.nbu.files.home.HomeActivity",
        ],
    ),
    "my_files": (
        "Realme My Files",
        "Realme & System",
        [
            "com.coloros.filemanager/com.coloros.filemanager.Main",
            "com.coloros.filemanager/com.coloros.filemanager.MainActivity",
            "com.coloros.filemanager/com.coloros.filemanager.main.MainActivity",
            "com.oplus.filemanager/com.oplus.filemanager.Main",
            "com.oplus.filemanager/com.oplus.filemanager.main.MainActivity",
            "com.oneplus.filemanager/com.oneplus.filemanager.HomePageActivity",
        ],
    ),
    "camera": (
        "Realme Camera",
        "Realme & System",
        [
            "com.oplus.camera/com.oplus.camera.Camera",
            "com.oppo.camera/com.oppo.camera.Camera",
            "com.oneplus.camera/com.oneplus.camera.OPCameraActivity",
            "com.android.camera/com.android.camera.Camera",
            "com.android.camera2/com.android.camera.CameraLauncher",
        ],
    ),
    "open_camera": (
        "Open Camera",
        "Media & Reading",
        [
            "net.sourceforge.opencamera/net.sourceforge.opencamera.MainActivity",
        ],
    ),
    "music_note": (
        "Music Note",
        "Media & Reading",
        [
            "com.google.android.music/com.android.music.activitymanagement.TopLevelActivity",
            "com.android.music/com.android.music.MusicBrowserActivity",
        ],
    ),
    "music_vinyl": (
        "Realme Music",
        "Realme & System",
        [
            "com.heytap.music/com.heytap.music.MainActivity",
            "com.oppo.music/com.oppo.music.MainActivity",
            "com.coloros.music/com.coloros.music.MainActivity",
        ],
    ),
    "premium_music": (
        "YouTube Music",
        "Media & Reading",
        [
            "com.google.android.apps.youtube.music/com.google.android.apps.youtube.music.activities.MusicActivity",
        ],
    ),

    # === Realme / ColorOS / System Apps ===
    "app_market": (
        "App Market",
        "Realme & System",
        [
            "com.heytap.market/com.heytap.market.MainActivity",
            "com.heytap.market/com.oppo.cdo.card.main.ui.MainActivity",
            "com.heytap.market/com.heytap.cdo.client.MainActivity",
            "com.oppo.market/com.oppo.market.MainActivity",
            "com.oplus.market/com.oplus.market.MainActivity",
        ],
    ),
    "apps": (
        "App Drawer / Apps",
        "Realme & System",
        [
            "com.tahirlabs.apps/com.tahirlabs.apps.MainActivity",
            "com.tahirlabs.starrycaveat.pack/com.tahirlabs.starrycaveat.pack.MainActivity",
        ],
    ),
    "browser": (
        "Realme Internet Browser",
        "Realme & System",
        [
            "com.heytap.browser/com.heytap.browser.MainActivity",
            "com.coloros.browser/com.coloros.browser.MainActivity",
            "com.oppo.browser/com.oppo.browser.MainActivity",
        ],
    ),
    "calculator": (
        "Calculator",
        "Realme & System",
        [
            "com.coloros.calculator/com.android.calculator2.Calculator",
            "com.oneplus.calculator/com.oneplus.calculator.Calculator",
            "com.google.android.calculator/com.android.calculator2.Calculator",
            "com.android.calculator2/com.android.calculator2.Calculator",
        ],
    ),
    "clock": (
        "Clock",
        "Realme & System",
        [
            "com.coloros.alarmclock/com.coloros.alarmclock.AlarmClock",
            "com.coloros.alarmclock/com.coloros.alarmclock.AlarmClockActivity",
            "com.coloros.alarmclock/com.coloros.alarmclock.MainActivity",
            "com.coloros.alarmclock/com.oppo.alarmclock.AlarmClock",
            "com.oplus.alarmclock/com.oplus.alarmclock.AlarmClock",
            "com.oplus.alarmclock/com.oplus.alarmclock.AlarmClockActivity",
            "com.oneplus.deskclock/com.oneplus.deskclock.DeskClock",
            "com.google.android.deskclock/com.android.deskclock.DeskClock",
            "com.android.deskclock/com.android.deskclock.DeskClock",
        ],
    ),
    "clone_phone": (
        "Clone Phone",
        "Realme & System",
        [
            "com.coloros.backuprestore/com.coloros.backuprestore.activity.BootActivity",
            "com.coloros.backuprestore/com.coloros.backuprestore.activity.MainActivity",
            "com.coloros.backuprestore/com.coloros.backuprestore.activity.SplashActivity",
            "com.oplus.backuprestore/com.oplus.backuprestore.activity.BootActivity",
            "com.oneplus.backuprestore/com.oneplus.backuprestore.activity.BootActivity",
        ],
    ),
    "compass": (
        "Compass",
        "Realme & System",
        [
            "com.coloros.compass2/com.coloros.compass2.CompassActivity",
            "com.coloros.compass2/com.coloros.compass.flat.FlatCompassActivity",
            "com.coloros.compass/com.coloros.compass.CompassActivity",
            "com.oplus.compass2/com.oplus.compass2.CompassActivity",
            "com.oplus.compass/com.oplus.compass.CompassActivity",
        ],
    ),
    "documents": (
        "Documents",
        "Realme & System",
        [
            "cn.wps.moffice_eng/cn.wps.moffice.documentmanager.PreStartActivity",
            "cn.wps.moffice_eng/cn.wps.moffice.main.local.home.PadHomeActivity",
            "com.android.documentsui/com.android.documentsui.LauncherActivity",
            "com.android.documentsui/com.android.documentsui.files.FilesActivity",
            "com.android.documentsui/com.android.documentsui.files.LauncherActivity",
            "com.google.android.documentsui/com.android.documentsui.LauncherActivity",
            "com.google.android.documentsui/com.android.documentsui.files.FilesActivity",
            "com.google.android.documentsui/com.android.documentsui.files.LauncherActivity",
            "com.coloros.documentsui/com.android.documentsui.files.FilesActivity",
            "com.coloros.documentsui/com.android.documentsui.LauncherActivity",
            "com.oplus.documentsui/com.android.documentsui.files.FilesActivity",
            "com.tahirlabs.documents/com.tahirlabs.documents.MainActivity",
        ],
    ),
    "gallery_flower": (
        "Gallery (Classic)",
        "Realme & System",
        [
            "com.android.gallery3d/com.android.gallery3d.app.GalleryActivity",
            "com.realme.gallery/com.realme.gallery.MainActivity",
        ],
    ),
    "games": (
        "Games",
        "Realme & System",
        [
            "com.oplus.games/com.oplus.games.MainActivity",
            "com.coloros.gamespace/com.coloros.gamespace.MainActivity",
            "com.google.android.play.games/com.google.android.gms.games.ui.destination.main.MainActivity",
        ],
    ),
    "notes_realme": (
        "Realme Notes",
        "Realme & System",
        [
            "com.coloros.note/com.nearme.note.main.MainActivity",
            "com.oplus.note/com.oplus.note.main.MainActivity",
            "com.oneplus.note/com.oneplus.note.ui.MainActivity",
        ],
    ),
    "phone_manager": (
        "Phone Manager",
        "Realme & System",
        [
            "com.coloros.phonemanager/com.coloros.phonemanager.MainActivity",
            "com.oplus.phonemanager/com.oplus.phonemanager.MainActivity",
            "com.coloros.safecenter/com.coloros.safecenter.MainActivity",
        ],
    ),
    "recorder": (
        "Recorder",
        "Realme & System",
        [
            "com.coloros.soundrecorder/com.coloros.soundrecorder.SoundRecorder",
            "com.coloros.soundrecorder/oppo.multimedia.soundrecorder.RecorderActivity",
            "com.coloros.soundrecorder/com.coloros.soundrecorder.RecorderActivity",
            "com.oplus.soundrecorder/com.oplus.soundrecorder.RecorderActivity",
            "com.oneplus.soundrecorder/com.oneplus.soundrecorder.SoundRecorder",
            "com.google.android.apps.recorder/com.google.android.apps.recorder.ui.MainActivity",
        ],
    ),
    "settings": (
        "Settings",
        "Realme & System",
        [
            "com.android.settings/com.android.settings.Settings",
        ],
    ),
    "theme_store": (
        "Theme Store",
        "Realme & System",
        [
            "com.oplus.themestore/com.nearme.themespace.activities.ThemeActivity",
            "com.heytap.themestore/com.nearme.themespace.activities.ThemeActivity",
            "com.nearme.themestore/com.nearme.themespace.activities.ThemeActivity",
        ],
    ),
    "videos": (
        "Videos",
        "Realme & System",
        [
            "com.coloros.video/com.coloros.video.VideoActivity",
            "com.heytap.video/com.heytap.video.MainActivity",
            "com.oplus.video/com.oplus.video.MainActivity",
        ],
    ),
    "weather": (
        "Weather",
        "Realme & System",
        [
            "com.coloros.weather2/com.coloros.weather.main.view.WeatherMainActivity",
            "com.coloros.weather/com.coloros.weather.main.view.WeatherMainActivity",
            "com.oplus.weather/com.oplus.weather.MainActivity",
        ],
    ),

    # === Google Suite ===
    "arts_and_culture": (
        "Google Arts & Culture",
        "Google Suite",
        ["com.google.android.apps.cultural/com.google.android.apps.cultural.activities.MainActivity"],
    ),
    "assistant": (
        "Google Assistant",
        "Google Suite",
        ["com.google.android.apps.googleassistant/com.google.android.apps.googleassistant.AssistantActivity"],
    ),
    "authenticator": (
        "Google Authenticator",
        "Google Suite",
        ["com.google.android.apps.authenticator2/com.google.android.apps.authenticator.AuthenticatorActivity"],
    ),
    "chat": (
        "Google Chat",
        "Google Suite",
        ["com.google.android.apps.dynamite/com.google.android.apps.dynamite.startup.StartUpActivity"],
    ),
    "chrome": (
        "Google Chrome",
        "Google Suite",
        ["com.android.chrome/com.google.android.apps.chrome.Main"],
    ),
    "classroom": (
        "Google Classroom",
        "Google Suite",
        ["com.google.android.apps.classroom/com.google.android.apps.classroom.SplashActivity"],
    ),
    "digital_wellbeing": (
        "Digital Wellbeing",
        "Google Suite",
        [
            "com.google.android.apps.wellbeing/com.google.android.apps.wellbeing.settings.TopLevelSettingsActivity",
            "com.oplus.digitalwellbeing/com.oplus.digitalwellbeing.MainActivity",
        ],
    ),
    "docs": (
        "Google Docs",
        "Google Suite",
        ["com.google.android.apps.docs.editors.docs/com.google.android.apps.docs.app.NewMainProxyActivity"],
    ),
    "drive": (
        "Google Drive",
        "Google Suite",
        ["com.google.android.apps.docs/com.google.android.apps.docs.app.NewMainProxyActivity"],
    ),
    "family_link": (
        "Google Family Link",
        "Google Suite",
        ["com.google.android.apps.kids.familylink/com.google.android.apps.kids.familylink.home.HomeActivity"],
    ),
    "find_hub": (
        "Google Find Hub",
        "Google Suite",
        ["com.google.android.apps.adm/com.google.android.apps.adm.activities.MainActivity"],
    ),
    "gmail": (
        "Gmail",
        "Google Suite",
        ["com.google.android.gm/com.google.android.gm.ConversationListActivityGmail"],
    ),
    "google": (
        "Google",
        "Google Suite",
        ["com.google.android.googlequicksearchbox/com.google.android.googlequicksearchbox.SearchActivity"],
    ),
    "google_earth": (
        "Google Earth",
        "Google Suite",
        ["com.google.earth/com.google.earth.EarthActivity"],
    ),
    "google_one": (
        "Google One",
        "Google Suite",
        ["com.google.android.apps.subscriptions.red/com.google.android.apps.subscriptions.red.LauncherActivity"],
    ),
    "google_tv": (
        "Google TV",
        "Google Suite",
        ["com.google.android.videos/com.google.android.youtube.videos.EntryPoint"],
    ),
    "health": (
        "Health Connect / Google Fit",
        "Google Suite",
        [
            "com.google.android.apps.fitness/com.google.android.apps.fitness.welcome.WelcomeActivity",
            "com.google.android.apps.healthdata/com.google.android.apps.healthdata.MainActivity",
        ],
    ),
    "home": (
        "Google Home",
        "Google Suite",
        ["com.google.android.apps.chromecast.app/com.google.android.apps.chromecast.app.DiscoveryActivity"],
    ),
    "keep_notes": (
        "Google Keep",
        "Google Suite",
        ["com.google.android.keep/com.google.android.keep.activities.BrowseActivity"],
    ),
    "lens": (
        "Google Lens",
        "Google Suite",
        ["com.google.ar.lens/com.google.vr.apps.ornament.app.lens.LensLauncherActivity"],
    ),
    "maps": (
        "Google Maps",
        "Google Suite",
        ["com.google.android.apps.maps/com.google.android.maps.MapsActivity"],
    ),
    "meet": (
        "Google Meet",
        "Google Suite",
        ["com.google.android.apps.tachyon/com.google.android.apps.tachyon.MainActivity"],
    ),
    "news": (
        "Google News",
        "Google Suite",
        ["com.google.android.apps.magazines/com.google.apps.dots.android.app.activity.CurrentsStartActivity"],
    ),
    "passwords": (
        "Google Password Manager",
        "Google Suite",
        ["com.google.android.gms/com.google.android.gms.credential.manager.PasswordManagerActivity"],
    ),
    "play_console": (
        "Google Play Console",
        "Google Suite",
        ["com.google.android.apps.playconsole/com.google.android.apps.playconsole.activity.MainActivity"],
    ),
    "play_store": (
        "Google Play Store",
        "Google Suite",
        ["com.android.vending/com.android.vending.AssetBrowserActivity"],
    ),
    "safety": (
        "Personal Safety",
        "Google Suite",
        ["com.google.android.apps.safetyhub/com.google.android.apps.safetyhub.LauncherActivity"],
    ),
    "sheets": (
        "Google Sheets",
        "Google Suite",
        ["com.google.android.apps.docs.editors.sheets/com.google.android.apps.docs.app.NewMainProxyActivity"],
    ),
    "slides": (
        "Google Slides",
        "Google Suite",
        ["com.google.android.apps.docs.editors.slides/com.google.android.apps.docs.app.NewMainProxyActivity"],
    ),
    "tasks": (
        "Google Tasks",
        "Google Suite",
        ["com.google.android.apps.tasks/com.google.android.apps.tasks.ui.TaskListsActivity"],
    ),
    "translate": (
        "Google Translate",
        "Google Suite",
        ["com.google.android.apps.translate/com.google.android.apps.translate.TranslateActivity"],
    ),
    "wallet": (
        "Google Wallet",
        "Google Suite",
        ["com.google.android.apps.walletnfcrel/com.google.commerce.tapandpay.android.wallet.WalletActivity"],
    ),
    "premium_youtube": (
        "YouTube",
        "Media & Reading",
        [
            "com.google.android.youtube/com.google.android.youtube.app.honeycomb.Shell$HomeActivity",
            "app.revanced.android.youtube/com.google.android.youtube.app.honeycomb.Shell$HomeActivity",
        ],
    ),

    # === AI & Assistants ===
    "ai_studio": (
        "Google AI Studio",
        "AI & Assistants",
        [
            "com.google.android.apps.aistudio/com.google.android.apps.aistudio.MainActivity",
            "com.google.android.apps.aistudio/com.google.android.apps.aistudio.SplashActivity",
            "com.mynimalistic.aistudio/com.mynimalistic.aistudio.MainActivity",
        ],
    ),
    "chatgpt": (
        "ChatGPT",
        "AI & Assistants",
        ["com.openai.chatgpt/com.openai.chatgpt.MainActivity"],
    ),
    "claude": (
        "Claude",
        "AI & Assistants",
        ["com.anthropic.claude/com.anthropic.claude.main.MainActivity"],
    ),
    "deepseek": (
        "DeepSeek",
        "AI & Assistants",
        [
            "com.deepseek.chat/com.deepseek.chat.MainActivity",
            "com.deepseek.chat/com.deepseek.chat.SplashActivity",
        ],
    ),
    "edge_gallery": (
        "Google AI Edge Gallery",
        "AI & Assistants",
        ["com.google.ai.edge.gallery/com.google.ai.edge.gallery.MainActivity"],
    ),
    "flow": (
        "Google Flow",
        "AI & Assistants",
        ["com.google.android.apps.labs.whisk/com.google.android.apps.labs.whisk.MainActivity"],
    ),
    "gemini": (
        "Google Gemini",
        "AI & Assistants",
        ["com.google.android.apps.bard/com.google.android.apps.bard.shellapp.BardEntryPointActivity"],
    ),
    "genspark": (
        "Genspark",
        "AI & Assistants",
        ["ai.genspark.app/ai.genspark.app.MainActivity"],
    ),
    "grok": (
        "Grok",
        "AI & Assistants",
        ["ai.x.grok/ai.x.grok.MainActivity"],
    ),
    "kimi": (
        "Kimi",
        "AI & Assistants",
        ["com.moonshot.kimichat/com.moonshot.kimichat.MainActivity"],
    ),
    "lovable": (
        "Lovable",
        "AI & Assistants",
        ["dev.lovable.app/dev.lovable.app.MainActivity"],
    ),
    "magnific": (
        "Magnific AI",
        "AI & Assistants",
        ["ai.magnific.app/ai.magnific.app.MainActivity"],
    ),
    "meta_ai": (
        "Meta AI",
        "AI & Assistants",
        ["com.facebook.stella/com.facebook.stella.MainActivity"],
    ),
    "microsoft_designer": (
        "Microsoft Designer",
        "AI & Assistants",
        ["com.microsoft.designer/com.microsoft.designer.MainActivity"],
    ),
    "notebook_lm": (
        "NotebookLM",
        "AI & Assistants",
        ["com.google.android.apps.labs.language.tailwind/com.google.android.apps.labs.language.tailwind.MainActivity"],
    ),
    "stitch": (
        "Google Stitch",
        "AI & Assistants",
        ["com.google.android.apps.stitch/com.google.android.apps.stitch.MainActivity"],
    ),
    "wan": (
        "Wan AI",
        "AI & Assistants",
        ["com.alibaba.wan/com.alibaba.wan.MainActivity"],
    ),

    # === Social & Messaging ===
    "business_suite": (
        "Meta Business Suite",
        "Social & Messaging",
        ["com.facebook.pages.app/com.facebook.pages.app.activity.PagesManagerChromeActivity"],
    ),
    "facebook": (
        "Facebook",
        "Social & Messaging",
        [
            "com.facebook.katana/com.facebook.katana.LoginActivity",
            "com.facebook.lite/com.facebook.lite.MainActivity",
        ],
    ),
    "instagram": (
        "Instagram",
        "Social & Messaging",
        ["com.instagram.android/com.instagram.android.activity.MainTabActivity"],
    ),
    "linkedin": (
        "LinkedIn",
        "Social & Messaging",
        ["com.linkedin.android/com.linkedin.android.authenticator.LaunchActivity"],
    ),
    "pinterest": (
        "Pinterest",
        "Social & Messaging",
        ["com.pinterest/com.pinterest.activity.PinterestActivity"],
    ),
    "reddit": (
        "Reddit",
        "Social & Messaging",
        ["com.reddit.frontpage/com.reddit.frontpage.StartActivity"],
    ),
    "slack": (
        "Slack",
        "Social & Messaging",
        ["com.Slack/com.Slack.ui.HomeActivity"],
    ),
    "threads": (
        "Threads",
        "Social & Messaging",
        ["com.instagram.barcelona/com.instagram.barcelona.mainactivity.BarcelonaActivity"],
    ),
    "vibe": (
        "Vibe",
        "Social & Messaging",
        ["com.vibe.app/com.vibe.app.MainActivity"],
    ),
    "vibes": (
        "Vibes",
        "Social & Messaging",
        ["com.vibes.social/com.vibes.social.MainActivity"],
    ),
    "x_twitter": (
        "X (Twitter)",
        "Social & Messaging",
        ["com.twitter.android/com.twitter.android.StartActivity"],
    ),

    # === Finance, Shopping & Pakistan Apps ===
    "amazon_shopping": (
        "Amazon Shopping",
        "Finance & Pakistan",
        ["com.amazon.mShop.android.shopping/com.amazon.mShop.home.HomeActivity"],
    ),
    "binance": (
        "Binance",
        "Finance & Pakistan",
        ["com.binance.dev/com.binance.dev.SplashActivity"],
    ),
    "cricscorer": (
        "CricScorer",
        "Finance & Pakistan",
        [
            "com.g12.cric.scorer/com.g12.cric.scorer.MainActivity",
            "com.stridedge.stridedge_scoring/com.stridedge.stridedge_scoring.MainActivity",
            "io.cricketscorerk.cricscorerkmatch/io.cricketscorerk.cricscorerkmatch.MainActivity",
        ],
    ),
    "daraz": (
        "Daraz",
        "Finance & Pakistan",
        ["com.daraz.android/com.daraz.android.MainActivity"],
    ),
    "easypaisa": (
        "easypaisa",
        "Finance & Pakistan",
        ["pk.com.telenor.phoenix/pk.com.telenor.phoenix.SplashActivity"],
    ),
    "faizan_e_hadees": (
        "Faizan e Hadees",
        "Finance & Pakistan",
        ["com.dawateislami.islam.sunnah.hadees/com.dawateislami.islam.sunnah.hadees.MainActivity"],
    ),
    "fiverr": (
        "Fiverr",
        "Finance & Pakistan",
        ["com.fiverr.fiverr/com.fiverr.fiverr.MainActivity"],
    ),
    "green_electro": (
        "Green Electro",
        "Finance & Pakistan",
        [
            "com.shahzaib.rykelectro/com.shahzaib.rykelectro.MainActivity",
            "com.orizonsol.greenelectro/com.orizonsol.greenelectro.MainActivity",
        ],
    ),
    "jazz_toolkit": (
        "Jazz SIM Toolkit",
        "Finance & Pakistan",
        ["com.android.stk/com.android.stk.StkMain"],
    ),
    "jazzcash": (
        "JazzCash",
        "Finance & Pakistan",
        ["com.techlogix.mobilinkcustomer/com.techlogix.mobilinkcustomer.MainActivity"],
    ),
    "markaz": (
        "Markaz",
        "Finance & Pakistan",
        ["com.markaz.app/com.markaz.app.MainActivity"],
    ),
    "mashreq_pk": (
        "Mashreq Pakistan",
        "Finance & Pakistan",
        ["com.mashreq.pakistan/com.mashreq.pakistan.MainActivity"],
    ),
    "sadapay": (
        "SadaPay",
        "Finance & Pakistan",
        ["com.sadapay.app/com.sadapay.app.MainActivity"],
    ),
    "simosa": (
        "SIMOSA (Jazz World)",
        "Finance & Pakistan",
        ["com.jazz.jazzworld/com.jazz.jazzworld.MainActivity"],
    ),
    "sira_tul_jinan": (
        "Sirat ul Jinan Quran & Tafsir",
        "Finance & Pakistan",
        ["com.dawateislami.AlQuran.Translation/com.dawateislami.AlQuran.Translation.MainActivity"],
    ),
    "tamasha": (
        "Tamasha",
        "Finance & Pakistan",
        [
            "com.spbtv.mobilinktv/com.spbtv.mobilinktv.MainActivity",
            "com.bd.tamashatv/com.bd.tamashatv.MainActivity",
        ],
    ),
    "ubl_digital": (
        "UBL Digital",
        "Finance & Pakistan",
        ["app.com.brd/app.com.brd.MainActivity"],
    ),
    "whop": (
        "Whop",
        "Finance & Pakistan",
        ["com.whop.whopapp/com.whop.whopapp.MainActivity"],
    ),

    # === Productivity, Dev & Creative Tools ===
    "acode": (
        "Acode",
        "Productivity & Dev",
        [
            "com.foxdebug.acodefree/com.foxdebug.acodefree.MainActivity",
            "com.foxdebug.acode/com.foxdebug.acode.MainActivity",
        ],
    ),
    "bitwarden": (
        "Bitwarden",
        "Productivity & Dev",
        ["com.x8bit.bitwarden/com.x8bit.bitwarden.MainActivity"],
    ),
    "brainpal": (
        "BrainPal",
        "Productivity & Dev",
        ["com.brainpal.app/com.brainpal.app.MainActivity"],
    ),
    "canva": (
        "Canva",
        "Productivity & Dev",
        ["com.canva.editor/com.canva.app.editor.MainActivity"],
    ),
    "cue": (
        "Cue",
        "Productivity & Dev",
        ["com.cue.app/com.cue.app.MainActivity"],
    ),
    "dawnproof": (
        "DawnProof",
        "Productivity & Dev",
        ["com.dawnproof.app/com.dawnproof.app.MainActivity"],
    ),
    "dictionary": (
        "Dictionary",
        "Productivity & Dev",
        [
            "com.merriamwebster/com.merriamwebster.MainActivity",
            "com.merriamwebster/com.merriamwebster.SplashActivity",
            "com.dictionary/com.dictionary.SplashActivity",
            "com.dictionary/com.dictionary.MainActivity",
            "com.coloros.dictionary/com.coloros.dictionary.MainActivity",
            "com.oplus.dictionary/com.oplus.dictionary.MainActivity",
            "com.vocabulary.app/com.vocabulary.app.MainActivity",
            "livio.pack.lang.en_US/livio.pack.lang.en_US.Dictionary",
        ],
    ),
    "doodlewake": (
        "Doodlewake",
        "Productivity & Dev",
        ["com.locgoods.riseup/com.locgoods.riseup.MainActivity"],
    ),
    "duolingo": (
        "Duolingo",
        "Productivity & Dev",
        ["com.duolingo/com.duolingo.app.LoginActivity"],
    ),
    "edits": (
        "Edits (Instagram)",
        "Productivity & Dev",
        ["com.instagram.basel/com.instagram.basel.main.MainActivity"],
    ),
    "eshare": (
        "EShare",
        "Productivity & Dev",
        ["com.eshare.clientv2/com.eshare.clientv2.MainActivity"],
    ),
    "figma": (
        "Figma",
        "Productivity & Dev",
        ["com.figma.mirror/com.figma.mirror.MainActivity"],
    ),
    "github": (
        "GitHub",
        "Productivity & Dev",
        ["com.github.android/com.github.android.activities.MainActivity"],
    ),
    "jotpad": (
        "JotPad",
        "Productivity & Dev",
        ["com.jotpad.app/com.jotpad.app.MainActivity"],
    ),
    "kipsian": (
        "Kipsian",
        "Productivity & Dev",
        ["com.kipsian.app/com.kipsian.app.MainActivity"],
    ),
    "link_to_windows": (
        "Link to Windows",
        "Productivity & Dev",
        ["com.microsoft.appmanager/com.microsoft.appmanager.StartActivity"],
    ),
    "liquid_glass_app": (
        "Liquid Glass",
        "Productivity & Dev",
        [
            "com.tahirlabs.liquidglass.ios.pack/com.tahirlabs.liquidglass.ios.pack.MainActivity",
            "com.liquidglass.app/com.liquidglass.app.MainActivity",
        ],
    ),
    "mobile_harness": (
        "Mobile Harness",
        "Productivity & Dev",
        ["com.mobileharness.app/com.mobileharness.app.MainActivity"],
    ),
    "notion": (
        "Notion",
        "Productivity & Dev",
        ["notion.id/notion.id.MainActivity"],
    ),
    "obsidian": (
        "Obsidian",
        "Productivity & Dev",
        ["md.obsidian/md.obsidian.MainActivity"],
    ),
    "obsidian_glass": (
        "Obsidian (Glass)",
        "Productivity & Dev",
        ["md.obsidian.glass/md.obsidian.glass.MainActivity"],
    ),
    "outlook": (
        "Microsoft Outlook",
        "Productivity & Dev",
        ["com.microsoft.office.outlook/com.microsoft.office.outlook.MainActivity"],
    ),
    "pixellab": (
        "PixelLab",
        "Productivity & Dev",
        ["com.imaginstudio.imagetools.pixellab/com.imaginstudio.imagetools.pixellab.MainActivity"],
    ),
    "productive_os": (
        "Productive OS",
        "Productivity & Dev",
        ["com.productiveos.app/com.productiveos.app.MainActivity"],
    ),
    "pydroid_3": (
        "Pydroid 3",
        "Productivity & Dev",
        ["ru.iiec.pydroid3/ru.iiec.pydroid3.MainActivity"],
    ),
    "respiro": (
        "Respiro",
        "Productivity & Dev",
        ["com.respiro.app/com.respiro.app.MainActivity"],
    ),
    "rev": (
        "Rev",
        "Productivity & Dev",
        ["com.rev.app/com.rev.app.MainActivity"],
    ),
    "ringside_launcher": (
        "Ringside Launcher",
        "Productivity & Dev",
        ["com.ringside.launcher/com.ringside.launcher.MainActivity"],
    ),
    "scrollsnap": (
        "ScrollSnap",
        "Productivity & Dev",
        ["com.scrollsnap.app/com.scrollsnap.app.MainActivity"],
    ),
    "study_os": (
        "Study OS",
        "Productivity & Dev",
        ["com.studyos.app/com.studyos.app.MainActivity"],
    ),
    "time_balance": (
        "Time Balance",
        "Productivity & Dev",
        ["com.timebalance.app/com.timebalance.app.MainActivity"],
    ),
    "windows_app": (
        "Windows App",
        "Productivity & Dev",
        [
            "com.microsoft.rdc.androidx/com.microsoft.rdc.ui.activities.HomeActivity",
            "com.microsoft.rdc.androidx/com.microsoft.rdc.ui.activities.MainActivity",
            "com.microsoft.rdc.androidx/com.microsoft.rdc.ui.activities.SplashActivity",
            "com.microsoft.rdc.androidx/com.microsoft.rdc.ui.activities.LauncherActivity",
            "com.microsoft.rdc.androidx.beta/com.microsoft.rdc.ui.activities.HomeActivity",
        ],
    ),

    # === Media, Entertainment & Reading ===
    "flow_music": (
        "Flow Music",
        "Media & Reading",
        ["com.flowmusic.app/com.flowmusic.app.MainActivity"],
    ),
    "hollyaudio": (
        "HollyAudio",
        "Media & Reading",
        ["com.hollyland.larkc1/com.hollyland.larkc1.MainActivity"],
    ),
    "nasa": (
        "NASA",
        "Media & Reading",
        ["gov.nasa/gov.nasa.MainActivity"],
    ),
    "netflix": (
        "Netflix",
        "Media & Reading",
        ["com.netflix.mediaclient/com.netflix.mediaclient.ui.launch.UIWebViewActivity"],
    ),
    "netmirror": (
        "NetMirror",
        "Media & Reading",
        ["com.netmirror.app/com.netmirror.app.MainActivity"],
    ),
    "pdf_drive": (
        "PDF Drive",
        "Media & Reading",
        ["com.pdfdrive.app/com.pdfdrive.app.MainActivity"],
    ),
    "readera": (
        "ReadEra",
        "Media & Reading",
        [
            "org.readera/org.readera.MainActivity",
            "org.readera.premium/org.readera.MainActivity",
        ],
    ),
    "shazam": (
        "Shazam",
        "Media & Reading",
        ["com.shazam.android/com.shazam.android.activities.SplashActivity"],
    ),
    "wikipedia": (
        "Wikipedia",
        "Media & Reading",
        ["org.wikipedia/org.wikipedia.main.MainActivity"],
    ),
}

CATEGORIES_ORDER = [
    "Realme & System",
    "Google Suite",
    "AI & Assistants",
    "Social & Messaging",
    "Finance & Pakistan",
    "Productivity & Dev",
    "Media & Reading",
    "Generic & Fallback",
]


def generate_xml_files(manifest: dict):
    manifest_slugs = set(manifest["icons_1x1"])
    mapped_slugs = set(APP_MAPPINGS.keys())
    assert manifest_slugs == mapped_slugs, (
        f"Mismatch! Missing: {manifest_slugs - mapped_slugs}, Extra: {mapped_slugs - manifest_slugs}"
    )

    # 1. appfilter.xml (no DST_OUT iconmask so ColorOS/Realme UI never erases icon centers!)
    seen_components = set()
    appfilter_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<resources>",
        '    <iconback img1="iconback" />',
        '    <iconupon img1="iconupon" />',
        '    <scale factor="0.68" />',
        "",
    ]

    from xml.sax.saxutils import escape

    for slug in manifest["icons_1x1"]:
        label, _cat, components = APP_MAPPINGS[slug]
        res_name = to_drawable_name(slug)
        safe_label = label.replace("--", "-")
        appfilter_lines.append(f"    <!-- {safe_label} -->")
        for comp in components:
            assert comp not in seen_components, f"Duplicate component in appfilter: {comp}"
            seen_components.add(comp)
            appfilter_lines.append(
                f'    <item component="ComponentInfo{{{escape(comp)}}}" drawable="{escape(res_name)}" />'
            )

    appfilter_lines.append("</resources>")
    appfilter_content = "\n".join(appfilter_lines) + "\n"
    (XML_DIR / "appfilter.xml").write_text(appfilter_content, encoding="utf-8")
    (ASSETS_DIR / "appfilter.xml").write_text(appfilter_content, encoding="utf-8")

    # 2. drawable.xml (categorized, all 167 icons)
    drawable_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<resources>",
        "    <version>1</version>",
        "",
    ]
    by_cat = {c: [] for c in CATEGORIES_ORDER}
    for slug in manifest["icons_1x1"]:
        _label, cat, _comps = APP_MAPPINGS[slug]
        by_cat[cat].append(to_drawable_name(slug))

    for cat in CATEGORIES_ORDER:
        drawable_lines.append(f'    <category title="{escape(cat)}" />')
        for res_name in sorted(by_cat[cat]):
            drawable_lines.append(f'    <item drawable="{escape(res_name)}" />')
        drawable_lines.append("")

    drawable_lines.append("</resources>")
    drawable_content = "\n".join(drawable_lines) + "\n"
    (XML_DIR / "drawable.xml").write_text(drawable_content, encoding="utf-8")
    (ASSETS_DIR / "drawable.xml").write_text(drawable_content, encoding="utf-8")

    # 3. values/iconpack.xml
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

    # 4. theme_resources.xml (additional compatibility)
    theme_res_lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<Theme version=\"1\">",
        "    <Label value=\"Starry Caveat Icon Pack\" />",
        "    <Wallpaper image=\"st_weather_2x1\" />",
        "    <LockScreenWallpaper image=\"st_clock_1x2\" />",
        "    <ThemePreview image=\"st_clock_1x2\" />",
        "    <ThemePreviewWork image=\"st_my_files_1x2\" />",
        "    <ThemePreviewMenu image=\"st_notes_realme_1x2\" />",
        "    <DockMenuAppIcon selector=\"ic_fallback_generic\" />",
        "</Theme>",
    ]
    theme_res_content = "\n".join(theme_res_lines) + "\n"
    (XML_DIR / "theme_resources.xml").write_text(theme_res_content, encoding="utf-8")
    (ASSETS_DIR / "theme_resources.xml").write_text(theme_res_content, encoding="utf-8")

    # Accessibility service XML for optional Themed Volume Panel HUD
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

    # 5. values/colors.xml, strings.xml, themes.xml, values-night/themes.xml
    colors_xml = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="starry_night_bg">#0E1E38</color>
    <color name="starry_night_ink">#F2DFB2</color>
    <color name="starry_light_bg">#F5E9CE</color>
    <color name="starry_light_ink">#0E1E38</color>
    <color name="starry_surface_night">#162A4C</color>
    <color name="starry_surface_light">#EBDCC0</color>
</resources>
"""
    (VALUES_DIR / "colors.xml").write_text(colors_xml, encoding="utf-8")

    strings_xml = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Starry Caveat Icon Pack</string>
    <string name="theme_title">Starry Caveat Icon Pack</string>
    <string name="theme_description">167 hand-drawn Caveat Light &amp; Night icons, Creative Stretched Mode tiles, Auto Day/Night Wallpapers, and Custom System UI for Realme UI &amp; ColorOS.</string>
    <string name="theme_author">Tahir Labs</string>
    <string name="widget_clock_label">Starry Clock (1x2)</string>
    <string name="widget_files_label">Starry My Files (1x2)</string>
    <string name="widget_notes_label">Starry Notes (1x2)</string>
    <string name="widget_gallery_label">Starry Gallery (2x1)</string>
    <string name="widget_music_label">Starry Music (2x1)</string>
    <string name="widget_weather_label">Starry Weather (2x1)</string>
    <string name="widget_custom_1x2_label">Starry Custom Tile (1x2)</string>
    <string name="widget_custom_2x1_label">Starry Custom Tile (2x1)</string>
    <string name="qs_auto_wallpaper">Starry Wallpaper Mode</string>
    <string name="qs_torch">Starry Torch</string>
    <string name="qs_dnd">Starry DND</string>
    <string name="qs_focus">Starry Focus</string>
    <string name="qs_eye_comfort">Eye Comfort</string>
    <string name="qs_gt_mode">GT / Performance</string>
    <string name="qs_screen_record">Screen Record</string>
    <string name="volume_hud_service_label">Starry Caveat Volume HUD</string>
    <string name="volume_hud_service_desc">Optional themed Starry Caveat Volume Panel overlay synced to Day/Night mode when pressing volume keys.</string>
</resources>
"""
    (VALUES_DIR / "strings.xml").write_text(strings_xml, encoding="utf-8")

    themes_light = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.StarryCaveat" parent="android:Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/starry_light_bg</item>
        <item name="android:statusBarColor">@color/starry_light_bg</item>
        <item name="android:navigationBarColor">@color/starry_light_bg</item>
        <item name="android:windowLightStatusBar">true</item>
    </style>
</resources>
"""
    (VALUES_DIR / "themes.xml").write_text(themes_light, encoding="utf-8")

    themes_night = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.StarryCaveat" parent="android:Theme.Material.NoActionBar">
        <item name="android:windowBackground">@color/starry_night_bg</item>
        <item name="android:statusBarColor">@color/starry_night_bg</item>
        <item name="android:navigationBarColor">@color/starry_night_bg</item>
        <item name="android:windowLightStatusBar">false</item>
    </style>
</resources>
"""
    (VALUES_NIGHT_DIR / "themes.xml").write_text(themes_night, encoding="utf-8")


def generate_widget_info_xmls():
    widgets = [
        ("widget_info_clock_1x2.xml", "st_clock_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_files_1x2.xml", "st_my_files_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_notes_1x2.xml", "st_notes_realme_1x2", "56dp", "110dp", "1", "2", None),
        ("widget_info_gallery_2x1.xml", "st_photos_realme_2x1", "110dp", "56dp", "2", "1", None),
        ("widget_info_music_2x1.xml", "st_music_note_2x1", "110dp", "56dp", "2", "1", None),
        ("widget_info_weather_2x1.xml", "st_weather_2x1", "110dp", "56dp", "2", "1", None),
        (
            "widget_info_custom_1x2.xml",
            "st_clock_1x2",
            "56dp",
            "110dp",
            "1",
            "2",
            "com.tahirlabs.starrycaveat.pack.widgets.StretchedWidgetConfigActivity",
        ),
        (
            "widget_info_custom_2x1.xml",
            "st_weather_2x1",
            "110dp",
            "56dp",
            "2",
            "1",
            "com.tahirlabs.starrycaveat.pack.widgets.StretchedWidgetConfigActivity",
        ),
    ]
    for fname, preview, min_w, min_h, cells_w, cells_h, cfg in widgets:
        cfg_attr = f'\n    android:configure="{cfg}"\n    android:widgetFeatures="reconfigurable"' if cfg else ""
        content = f"""<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="{min_w}"
    android:minHeight="{min_h}"
    android:targetCellWidth="{cells_w}"
    android:targetCellHeight="{cells_h}"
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

    # Verify all 167 1x1 + 167 stretched + iconback + iconupon in both modes
    for slug in manifest["icons_1x1"]:
        res_name = to_drawable_name(slug)
        assert res_name in nodpi_files, f"Missing light 1x1: {res_name}"
        assert res_name in night_files, f"Missing night 1x1: {res_name}"
        assert not res_name.startswith("ic_ic_"), f"Double prefix found: {res_name}"

    for entry in manifest["icons_stretched"]:
        stem = Path(entry["light"]).stem
        st_name = f"st_{stem}"
        assert st_name in nodpi_files, f"Missing light stretched: {st_name}"
        assert st_name in night_files, f"Missing night stretched: {st_name}"

    for tpl_name in ["iconback", "iconupon", "iconmask"]:
        assert tpl_name in nodpi_files, f"Missing light {tpl_name}"
        assert tpl_name in night_files, f"Missing night {tpl_name}"

    # Parse all generated XMLs and cross-check drawable references
    for xml_path in sorted(XML_DIR.glob("*.xml")):
        ET.parse(xml_path)
    for xml_path in [ASSETS_DIR / "appfilter.xml", ASSETS_DIR / "drawable.xml", VALUES_DIR / "iconpack.xml"]:
        ET.parse(xml_path)

    appfilter_tree = ET.parse(XML_DIR / "appfilter.xml").getroot()
    items = appfilter_tree.findall("item")
    comps = [i.attrib["component"] for i in items]
    assert len(comps) == len(set(comps)), "Duplicate component in appfilter.xml!"
    drawables_in_af = {i.attrib["drawable"] for i in items}
    for d in drawables_in_af:
        assert d in nodpi_files and d in night_files, f"appfilter drawable missing in res: {d}"

    expected_1x1 = {to_drawable_name(s) for s in manifest["icons_1x1"]}
    assert expected_1x1 == drawables_in_af, (
        f"appfilter coverage mismatch! missing={expected_1x1 - drawables_in_af}"
    )

    drawable_tree = ET.parse(XML_DIR / "drawable.xml").getroot()
    drawables_in_dx = {i.attrib["drawable"] for i in drawable_tree.findall("item")}
    assert expected_1x1 == drawables_in_dx, (
        f"drawable.xml coverage mismatch! missing={expected_1x1 - drawables_in_dx}"
    )

    print(
        f"SYNC & VERIFY OK: {len(nodpi_files)} light PNGs, {len(night_files)} night PNGs, "
        f"{len(comps)} appfilter mappings across all {len(expected_1x1)} unique icons."
    )


def main():
    ensure_dirs()
    with open(P1 / "manifest.json", encoding="utf-8") as f:
        manifest = json.load(f)
    copy_png_assets(manifest)
    create_launcher_icons()
    generate_xml_files(manifest)
    generate_widget_info_xmls()
    verify_all(manifest)


if __name__ == "__main__":
    main()
