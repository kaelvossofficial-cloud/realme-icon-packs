package com.tahirlabs.starrycaveat.pack.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import com.tahirlabs.starrycaveat.pack.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.util.Locale

data class PackIcon(
    val slug: String,
    val drawableName: String,
    val displayName: String,
    val category: String,
    val mappedPackages: List<String>,
)

data class StretchedTile(
    val appSlug: String,
    val orientation: String,
    val drawableName: String,
    val displayName: String,
    val defaultPackages: List<String>,
)

data class UnthemedApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val suggestedSlug: String,
    val resolveInfo: ResolveInfo,
)

data class InstalledAppSummary(
    val label: String,
    val packageName: String,
    val activityName: String,
)

data class PackData(
    val version: String,
    val icons: List<PackIcon>,
    val categories: List<String>,
    val stretchedTiles: List<StretchedTile>,
    val themedComponents: Set<String>,
    val themedPackages: Set<String>,
)

data class LauncherOption(
    val id: String,
    val name: String,
    val packages: List<String>,
    val applyAction: String? = null,
    val extraKey: String? = null,
    val subtitle: String,
)

object PackRepository {

    val SUPPORTED_LAUNCHERS = listOf(
        LauncherOption(
            id = "nova",
            name = "Nova Launcher",
            packages = listOf("com.teslacoilsw.launcher"),
            applyAction = "com.teslacoilsw.launcher.APPLY_ICON_THEME",
            extraKey = "com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE",
            subtitle = "Instant 1-tap theme apply",
        ),
        LauncherOption(
            id = "lawnchair",
            name = "Lawnchair",
            packages = listOf("app.lawnchair", "ch.deletescape.lawnchair.plah"),
            subtitle = "Open Lawnchair Home Settings -> Icon Pack",
        ),
        LauncherOption(
            id = "niagara",
            name = "Niagara Launcher",
            packages = listOf("bitpit.launcher"),
            subtitle = "Open Niagara Settings -> Look -> Icon Pack",
        ),
        LauncherOption(
            id = "smart",
            name = "Smart Launcher",
            packages = listOf("ginlemon.flowerfree", "ginlemon.flowerpro"),
            applyAction = "ginlemon.smartlauncher.setGSLTHEME",
            extraKey = "package",
            subtitle = "1-tap Global Theme / Icon Pack",
        ),
        LauncherOption(
            id = "action",
            name = "Action Launcher",
            packages = listOf("com.actionlauncher.playstore"),
            applyAction = "com.actionlauncher.playstore.APPLY_ICON_PACK",
            extraKey = "packageName",
            subtitle = "Apply via Action Launcher Display",
        ),
        LauncherOption(
            id = "adw",
            name = "ADW Launcher",
            packages = listOf("org.adw.launcher", "org.adwfreak.launcher"),
            applyAction = "org.adw.launcher.SET_THEME",
            extraKey = "org.adw.launcher.theme.NAME",
            subtitle = "ADW Icon Pack Theme Intent",
        ),
        LauncherOption(
            id = "apex",
            name = "Apex Launcher",
            packages = listOf("com.anddoes.launcher"),
            applyAction = "com.anddoes.launcher.SET_THEME",
            extraKey = "com.anddoes.launcher.THEME_PACKAGE_NAME",
            subtitle = "Apex Icon Theme Intent",
        ),
    )

    private val DISPLAY_OVERRIDES = mapOf(
        "acode" to "Acode",
        "ai_studio" to "Google AI Studio",
        "arts_and_culture" to "Arts & Culture",
        "chatgpt" to "ChatGPT",
        "cricscorer" to "CricScorer",
        "dawnproof" to "DawnProof",
        "deepseek" to "DeepSeek",
        "doodlewake" to "Doodlewake",
        "easypaisa" to "easypaisa",
        "eshare" to "EShare",
        "faizan_e_hadees" to "Faizan e Hadees",
        "github" to "GitHub",
        "ic_android_generic" to "Android Generic",
        "ic_fallback_generic" to "Fallback Tile",
        "ic_flutter_generic" to "Flutter Generic",
        "jazzcash" to "JazzCash",
        "jotpad" to "JotPad",
        "keep_notes" to "Keep Notes",
        "linkedin" to "LinkedIn",
        "meta_ai" to "Meta AI",
        "netmirror" to "NetMirror",
        "notebook_lm" to "NotebookLM",
        "notes_realme" to "Realme Notes",
        "pdf_drive" to "PDF Drive",
        "phone_google" to "Google Phone",
        "phone_realme" to "Realme Dialer",
        "photos_google" to "Google Photos",
        "photos_realme" to "Realme Photos",
        "pixellab" to "PixelLab",
        "productive_os" to "Productive OS",
        "pydroid_3" to "Pydroid 3",
        "readera" to "ReadEra",
        "sadapay" to "SadaPay",
        "scrollsnap" to "ScrollSnap",
        "simosa" to "SIMOSA",
        "sira_tul_jinan" to "Sirat ul Jinan",
        "study_os" to "Study OS",
        "ubl_digital" to "UBL Digital",
        "wa_business" to "WhatsApp Business",
        "whatsapp" to "WhatsApp",
        "x_twitter" to "X (Twitter)",
    )

    fun toDrawableName(slug: String): String =
        if (slug.startsWith("ic_")) slug else "ic_$slug"

    fun formatDisplayName(slug: String): String {
        DISPLAY_OVERRIDES[slug]?.let { return it }
        val clean = slug.removePrefix("ic_")
        return clean.split("_")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                when (part.lowercase(Locale.US)) {
                    "ai" -> "AI"
                    "pk" -> "PK"
                    "os" -> "OS"
                    "tv" -> "TV"
                    "ubl" -> "UBL"
                    "wa" -> "WA"
                    "pdf" -> "PDF"
                    "lm" -> "LM"
                    else -> part.replaceFirstChar { c ->
                        if (c.isLowerCase()) c.titlecase(Locale.US) else c.toString()
                    }
                }
            }
    }

    fun sanitizeSlug(appName: String): String {
        val raw = appName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        val candidate = if (raw.isEmpty()) "custom_app" else raw
        return if (candidate.first().isDigit()) "app_$candidate" else candidate
    }

    fun formatAppFilterExport(unthemedApps: List<UnthemedApp>): String {
        if (unthemedApps.isEmpty()) return ""
        return unthemedApps.joinToString("\n") { app ->
            val safeLabel = app.label.replace("--", "-")
            val slug = app.suggestedSlug
            "<!-- $safeLabel -->\n" +
                "<item component=\"ComponentInfo{${app.packageName}/${app.activityName}}\" drawable=\"ic_$slug\" />"
        }
    }

    fun formatSingleAppFilterLine(label: String, packageName: String, activityName: String): String {
        val safeLabel = label.replace("--", "-")
        val slug = sanitizeSlug(label)
        return "<!-- $safeLabel -->\n" +
            "<item component=\"ComponentInfo{$packageName/$activityName}\" drawable=\"ic_$slug\" />"
    }

    suspend fun loadPackData(context: Context): PackData = withContext(Dispatchers.IO) {
        val manifestText = context.assets.open("manifest.json").bufferedReader().use { it.readText() }
        val manifest = JSONObject(manifestText)
        val version = manifest.optString("version", "2.1.0")

        // Parse drawable.xml for category assignments
        val drawableCategoryMap = linkedMapOf<String, String>()
        val categories = mutableListOf<String>()
        context.resources.getXml(R.xml.drawable).use { parser ->
            var currentCategory = "General"
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "category" -> {
                            currentCategory = parser.getAttributeValue(null, "title") ?: "General"
                            if (currentCategory !in categories) categories.add(currentCategory)
                        }
                        "item" -> {
                            val d = parser.getAttributeValue(null, "drawable")
                            if (!d.isNullOrBlank()) {
                                drawableCategoryMap[d] = currentCategory
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }

        // Parse appfilter.xml for themed components and packages
        val themedComponents = hashSetOf<String>()
        val themedPackages = hashSetOf<String>()
        val drawableToPackages = hashMapOf<String, MutableList<String>>()
        context.resources.getXml(R.xml.appfilter).use { parser ->
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val compRaw = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!compRaw.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        val inner = compRaw
                            .removePrefix("ComponentInfo{")
                            .removeSuffix("}")
                        themedComponents.add(inner)
                        val pkg = inner.substringBefore("/")
                        if (pkg.isNotEmpty()) {
                            themedPackages.add(pkg)
                            val list = drawableToPackages.getOrPut(drawable) { mutableListOf() }
                            if (pkg !in list) list.add(pkg)
                        }
                    }
                }
                event = parser.next()
            }
        }

        val iconsArray = manifest.getJSONArray("icons_1x1")
        val icons = buildList(iconsArray.length()) {
            for (i in 0 until iconsArray.length()) {
                val slug = iconsArray.getString(i)
                val drawableName = toDrawableName(slug)
                add(
                    PackIcon(
                        slug = slug,
                        drawableName = drawableName,
                        displayName = formatDisplayName(slug),
                        category = drawableCategoryMap[drawableName] ?: "Other",
                        mappedPackages = drawableToPackages[drawableName]?.toList().orEmpty(),
                    ),
                )
            }
        }

        val stretchedArray = manifest.getJSONArray("icons_stretched")
        val stretchedTiles = buildList(stretchedArray.length()) {
            for (i in 0 until stretchedArray.length()) {
                val obj = stretchedArray.getJSONObject(i)
                val appSlug = obj.getString("app")
                val orientation = obj.getString("orientation")
                val lightPath = obj.getString("light")
                val fileStem = lightPath.substringAfterLast("/").removeSuffix(".png")
                val iconDrawable = toDrawableName(appSlug)
                add(
                    StretchedTile(
                        appSlug = appSlug,
                        orientation = orientation,
                        drawableName = "st_$fileStem",
                        displayName = formatDisplayName(appSlug),
                        defaultPackages = drawableToPackages[iconDrawable]?.toList().orEmpty(),
                    ),
                )
            }
        }

        PackData(
            version = version,
            icons = icons,
            categories = categories,
            stretchedTiles = stretchedTiles,
            themedComponents = themedComponents,
            themedPackages = themedPackages,
        )
    }

    suspend fun scanUnthemedApps(
        context: Context,
        packData: PackData,
    ): List<UnthemedApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = queryLauncherActivities(pm, intent)
        val seen = hashSetOf<String>()
        val result = mutableListOf<UnthemedApp>()

        for (ri in activities) {
            val actInfo = ri.activityInfo ?: continue
            val pkg = actInfo.packageName ?: continue
            val cls = actInfo.name ?: continue
            if (pkg == context.packageName) continue
            val compFull = "$pkg/$cls"
            if (!seen.add(compFull)) continue

            val shortCls = if (cls.startsWith(pkg)) cls.removePrefix(pkg) else cls
            val compShort = "$pkg/$shortCls"
            val isThemed = compFull in packData.themedComponents ||
                compShort in packData.themedComponents ||
                pkg in packData.themedPackages

            if (!isThemed) {
                val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
                result.add(
                    UnthemedApp(
                        label = label,
                        packageName = pkg,
                        activityName = cls,
                        suggestedSlug = sanitizeSlug(label),
                        resolveInfo = ri,
                    ),
                )
            }
        }
        result.sortedBy { it.label.lowercase(Locale.US) }
    }

    suspend fun listInstalledApps(context: Context): List<InstalledAppSummary> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = queryLauncherActivities(pm, intent)
        val seen = hashSetOf<String>()
        val result = mutableListOf<InstalledAppSummary>()
        for (ri in activities) {
            val act = ri.activityInfo ?: continue
            val pkg = act.packageName ?: continue
            val cls = act.name ?: continue
            if (pkg == context.packageName) continue
            if (!seen.add(pkg)) continue
            val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
            result.add(InstalledAppSummary(label, pkg, cls))
        }
        result.sortedBy { it.label.lowercase(Locale.US) }
    }

    private fun queryLauncherActivities(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun loadDrawableBitmapForMode(
        context: Context,
        drawableName: String,
        isNight: Boolean,
        maxDimPx: Int = 512,
    ): Bitmap? {
        val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
        if (resId == 0) return null
        val config = Configuration(context.resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
            if (isNight) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val modeContext = context.createConfigurationContext(config)
        val drawable = modeContext.resources.getDrawable(resId, modeContext.theme) ?: return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxDimPx && src.height <= maxDimPx) return src
            val ratio = minOf(maxDimPx.toFloat() / src.width, maxDimPx.toFloat() / src.height)
            return Bitmap.createScaledBitmap(
                src,
                (src.width * ratio).toInt().coerceAtLeast(1),
                (src.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxDimPx
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxDimPx
        val scale = minOf(1f, maxDimPx.toFloat() / maxOf(w, h))
        val outW = (w * scale).toInt().coerceAtLeast(1)
        val outH = (h * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        return bmp
    }
}
