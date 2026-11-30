// SPDX-License-Identifier: GPL-3.0-only

package com.gerstudio.cleanbot.data.model

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Dock layout styling mapped onto CleanYourTV v3.4 (`Config.java`) properties.
 */
enum class TvDockStyle(val label: String, val description: String) {
    GLASS_FROST("Frosted Glass", "Translucent frosted dock with ambient blur and soft glow"),
    FLOATING_PILL("Floating Pill", "Clean solid dock band with rounded focus highlight"),
    OLED_MINIMAL("OLED Minimal", "True pitch-black background with borderless floating tiles"),
    MODERN_OUTLINE("Rim Focus", "Sharp rim-only highlight contour with focused app glow"),
}

/**
 * Clock presentation supported by CleanYourTV v3.4 (`ClockFormat.java`).
 */
enum class TvClockStyle(val label: String, val configValue: String, val idleClockMinutes: Int) {
    TWELVE_HOUR("12-Hour (AM/PM)", "12", 5),
    TWENTY_FOUR_HOUR("24-Hour Clock", "24", 5),
    SYSTEM_DEFAULT("Follow TV Clock", "system", 3),
}

/**
 * A curated TV UI Theme targeting CleanYourTV Launcher (`com.gathin.tvhome` v3.4).
 * All emitted keys correspond directly to `Config.java` in `Gathin23/cleanyourtv`.
 */
data class TvTheme(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val backgroundColor: Color,
    val gradientColors: List<Color>,
    val dockStyle: TvDockStyle = TvDockStyle.GLASS_FROST,
    val dockOpacity: Float = 0.85f,
    val cornerRadiusDp: Int = 18,
    val clockStyle: TvClockStyle = TvClockStyle.TWENTY_FOUR_HOUR,
    val columns: Int = 5,
    val rowsBelowDock: Int = 1,
    val skyIntensity: Int = 0,
    val appLibraryPill: Boolean = true,
    val tileMenu: Boolean = true,
    val isOledOptimized: Boolean = false,
    val showGreeting: Boolean = true,
    val headerWhite: Boolean = false,
    val dockTitle: Boolean = true,
    val dockBand: Boolean? = null,
    val ambientGlow: Boolean = !isOledOptimized,
    val clockGlow: Boolean = !isOledOptimized,
    val fadeRows: Boolean = false,
    val focusOvershoot: Boolean = !isOledOptimized,
    val idleClockMinutes: Int? = null,
) {
    /**
     * Serializes this theme into valid `config.json` read by CleanYourTV `Config.java` / `ThemeProvider.java`.
     */
    fun toCleanYourTvJson(): String {
        val bgHex = if (isOledOptimized) "#000000" else String.format("#%06X", 0xFFFFFF and backgroundColor.value.toInt())
        val accentHex = String.format("#%06X", 0xFFFFFF and primaryAccent.value.toInt())
        val opacityPct = (dockOpacity * 100f).toInt().coerceIn(30, 100)
        val glassStyle = when (dockStyle) {
            TvDockStyle.MODERN_OUTLINE -> "rim"
            TvDockStyle.FLOATING_PILL -> "halo"
            else -> "glass"
        }
        val effectiveDockBand = dockBand ?: (dockStyle != TvDockStyle.OLED_MINIMAL)
        return JSONObject().apply {
            put("background_color", bgHex)
            put("accent_color", accentHex)
            put("accent", accentHex)
            put("sky_intensity", skyIntensity.coerceIn(0, 100))
            put("columns", columns.coerceIn(1, 8))
            put("rows_below_dock", rowsBelowDock.coerceIn(0, 3))
            put("dock_row", true)
            put("dock_title", dockTitle)
            put("dock_glass", dockStyle == TvDockStyle.GLASS_FROST || dockStyle == TvDockStyle.FLOATING_PILL)
            put("dock_band", effectiveDockBand)
            put("dock_even_padding", dockStyle == TvDockStyle.FLOATING_PILL)
            put("dock_opacity", opacityPct)
            put("cinematic_home", !isOledOptimized && dockStyle == TvDockStyle.GLASS_FROST)
            put("ambient_glow", ambientGlow)
            put("app_glow", dockStyle == TvDockStyle.MODERN_OUTLINE || glassStyle == "halo")
            put("glow_style", if (dockStyle == TvDockStyle.FLOATING_PILL) "horizon" else "radial")
            put("glass_style", glassStyle)
            put("icon_only_buttons", true)
            put("always_show_names", false)
            put("uniform_tiles", false)
            put("app_library", appLibraryPill)
            put("tile_menu", tileMenu)
            put("clock_format", clockStyle.configValue)
            put("home_idle_clock_minutes", idleClockMinutes ?: clockStyle.idleClockMinutes)
            put("animations", true)
            put("focus_overshoot", focusOvershoot)
            put("reduced_motion", false)
            put("show_greeting", showGreeting)
            put("header_white", headerWhite)
            put("clock_glow", clockGlow)
            put("fade_rows", fadeRows)
        }.toString(2)
    }

    /**
     * Generates a smooth 1920x1080 JPEG wallpaper matching this theme's gradient colors.
     * CleanYourTV renders `wallpaper.jpg` as the full-screen background if present.
     */
    fun generateWallpaperJpg(): ByteArray? = runCatching {
        val width = 1920
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val colorList = if (gradientColors.isNotEmpty()) gradientColors else listOf(backgroundColor, primaryAccent)
        val argbColors = colorList.map { it.toArgb() }.toIntArray()
        val finalColors = if (argbColors.size == 1) intArrayOf(argbColors[0], argbColors[0]) else argbColors
        val shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            finalColors,
            null,
            Shader.TileMode.CLAMP,
        )
        val paint = Paint().apply { this.shader = shader }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bitmap.recycle()
        out.toByteArray()
    }.getOrNull()

    companion object {
        val CURATED_THEMES: List<TvTheme> = listOf(
            TvTheme(
                id = "cLeanBot_tactical",
                name = "Desert & Olive Signature",
                subtitle = "cLeanBot Tactical Edition",
                description = "Warm olive twilight canvas with signal-gold focus glow, 5-column glass dock, and idle clock screensaver.",
                primaryAccent = Color(0xFFF5B700),
                secondaryAccent = Color(0xFF5E6D36),
                backgroundColor = Color(0xFF1A1F12),
                gradientColors = listOf(Color(0xFF232B17), Color(0xFF343F1B), Color(0xFF1A1F12)),
                dockStyle = TvDockStyle.GLASS_FROST,
                dockOpacity = 0.85f,
                columns = 5,
                rowsBelowDock = 1,
                skyIntensity = 45,
            ),
            TvTheme(
                id = "aurora",
                name = "CleanYourTV Aurora",
                subtitle = "Upstream Official Preset",
                description = "Deep navy horizon with subtle evening sky gradient, 6-column frosted dock, and atmospheric glow.",
                primaryAccent = Color(0xFF00E5FF),
                secondaryAccent = Color(0xFF4F8FF7),
                backgroundColor = Color(0xFF06141D),
                gradientColors = listOf(Color(0xFF051B2C), Color(0xFF0A2A3B), Color(0xFF06141D)),
                dockStyle = TvDockStyle.GLASS_FROST,
                dockOpacity = 0.80f,
                columns = 6,
                rowsBelowDock = 1,
                skyIntensity = 60,
            ),
            TvTheme(
                id = "oled_black",
                name = "OLED Minimal Black",
                subtitle = "Zero Glow & Pure Black",
                description = "True #000000 pixel-off canvas with rim focus highlight and no ambient backdrop fade for OLED TVs.",
                primaryAccent = Color(0xFFF5B700),
                secondaryAccent = Color(0xFF8C9E5E),
                backgroundColor = Color(0xFF000000),
                gradientColors = listOf(Color(0xFF000000), Color(0xFF050505), Color(0xFF000000)),
                dockStyle = TvDockStyle.OLED_MINIMAL,
                dockOpacity = 0.90f,
                columns = 6,
                rowsBelowDock = 0,
                isOledOptimized = true,
            ),
            TvTheme(
                id = "cinematic",
                name = "Cinematic Lounge",
                subtitle = "Hero Artwork Shelf",
                description = "Wide 6-column frosted dock with cinematic hero focus band and 2-minute idle ambient clock.",
                primaryAccent = Color(0xFFFFCF2B),
                secondaryAccent = Color(0xFF7D9248),
                backgroundColor = Color(0xFF0D0E12),
                gradientColors = listOf(Color(0xFF171922), Color(0xFF20232F), Color(0xFF0D0E12)),
                dockStyle = TvDockStyle.FLOATING_PILL,
                dockOpacity = 0.72f,
                columns = 6,
                rowsBelowDock = 1,
                clockStyle = TvClockStyle.SYSTEM_DEFAULT,
            ),
            TvTheme(
                id = "rim_graphite",
                name = "Quiet Rim Focus",
                subtitle = "Distraction-Free Grid",
                description = "Muted graphite background with clean rim-only card outline, 5 columns, and calm zero-overshoot glide.",
                primaryAccent = Color(0xFFE5D7C3),
                secondaryAccent = Color(0xFF9E947E),
                backgroundColor = Color(0xFF141513),
                gradientColors = listOf(Color(0xFF1D1F1B), Color(0xFF262923), Color(0xFF141513)),
                dockStyle = TvDockStyle.MODERN_OUTLINE,
                dockOpacity = 0.78f,
                columns = 5,
                rowsBelowDock = 1,
            ),
            TvTheme(
                id = "ridgelines_dusk",
                name = "Sunset Horizon",
                subtitle = "Warm Evening Sky",
                description = "Warm dusk sky gradient under a 5-column dock built for cozy evening viewing.",
                primaryAccent = Color(0xFFFF9100),
                secondaryAccent = Color(0xFFC27229),
                backgroundColor = Color(0xFF170E0A),
                gradientColors = listOf(Color(0xFF2B1810), Color(0xFF3E2216), Color(0xFF170E0A)),
                dockStyle = TvDockStyle.GLASS_FROST,
                dockOpacity = 0.85f,
                columns = 5,
                rowsBelowDock = 1,
                skyIntensity = 75,
            ),
            TvTheme(
                id = "onyx",
                name = "Onyx Dark",
                subtitle = "CleanYourTV v3.6 Preset",
                description = "Deep #0E0F12 OLED dark canvas with floating 5-column rim-focus tiles, no greeting, and App Library.",
                primaryAccent = Color(0xFF9FB4C7),
                secondaryAccent = Color(0xFF475569),
                backgroundColor = Color(0xFF0E0F12),
                gradientColors = listOf(Color(0xFF0E0F12), Color(0xFF151820), Color(0xFF0E0F12)),
                dockStyle = TvDockStyle.MODERN_OUTLINE,
                dockOpacity = 0.85f,
                columns = 5,
                rowsBelowDock = 1,
                showGreeting = false,
                dockTitle = false,
                dockBand = false,
                ambientGlow = false,
                clockGlow = false,
                focusOvershoot = false,
            ),
            TvTheme(
                id = "orba",
                name = "Orba Horizon",
                subtitle = "CleanYourTV v3.6 Halo",
                description = "Midnight-blue canvas with cyan-to-violet light halo focus, faded grid rows, and 10-minute idle clock.",
                primaryAccent = Color(0xFF22D3EE),
                secondaryAccent = Color(0xFF8B5CF6),
                backgroundColor = Color(0xFF070B18),
                gradientColors = listOf(Color(0xFF070B18), Color(0xFF132248), Color(0xFF1E1B4B)),
                dockStyle = TvDockStyle.FLOATING_PILL,
                dockOpacity = 0.80f,
                columns = 5,
                rowsBelowDock = 1,
                showGreeting = false,
                dockTitle = false,
                dockBand = false,
                fadeRows = true,
                focusOvershoot = false,
                idleClockMinutes = 10,
            ),
            TvTheme(
                id = "minimal",
                name = "Minimal Graphite",
                subtitle = "CleanYourTV v3.6 Quiet",
                description = "Flat dark graphite canvas with floating tiles, crisp full-white header date, and calm glide without overshoot.",
                primaryAccent = Color(0xFFD6DAE2),
                secondaryAccent = Color(0xFF6B7280),
                backgroundColor = Color(0xFF16181D),
                gradientColors = listOf(Color(0xFF16181D), Color(0xFF1E2229), Color(0xFF16181D)),
                dockStyle = TvDockStyle.GLASS_FROST,
                dockOpacity = 0.80f,
                columns = 5,
                rowsBelowDock = 1,
                showGreeting = false,
                headerWhite = true,
                dockTitle = false,
                dockBand = false,
                ambientGlow = false,
                focusOvershoot = false,
            ),
        )
    }
}
