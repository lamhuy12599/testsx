package com.antamxe.motioncues.model

import android.content.Context
import android.content.SharedPreferences

enum class LayoutMode {
    EDGES, // Hai cạnh trái/phải giống iOS 18 Vehicle Motion Cues
    GRID   // Lưới ngoại vi toàn màn hình cho đường đèo nhiều khúc cua
}

enum class DotTheme {
    ADAPTIVE, // Lõi sáng + viền tối để nổi bật trên cả nền trắng lẫn nền tối
    AMBER,    // Hổ phách dịu mắt ban đêm
    SKY       // Xanh dương nhạt nhẹ nhàng
}

data class MotionConfig(
    val isOverlayActive: Boolean = false,
    val dotCount: Int = 6,
    val dotSizeDp: Float = 11.0f,
    val opacity: Float = 0.88f,
    val sensitivity: Float = 1.25f,
    val smoothing: Float = 0.16f,
    val deadzone: Float = 0.22f,
    val layoutMode: LayoutMode = LayoutMode.EDGES,
    val dotTheme: DotTheme = DotTheme.ADAPTIVE,
    val showTrails: Boolean = false
)

object MotionConfigStore {
    const val PREFS_NAME = "an_tam_xe_prefs"
    private const val KEY_ACTIVE = "overlay_active"
    private const val KEY_DOT_COUNT = "dot_count"
    private const val KEY_DOT_SIZE = "dot_size_dp"
    private const val KEY_OPACITY = "opacity"
    private const val KEY_SENSITIVITY = "sensitivity"
    private const val KEY_SMOOTHING = "smoothing"
    private const val KEY_DEADZONE = "deadzone"
    private const val KEY_LAYOUT = "layout_mode"
    private const val KEY_THEME = "dot_theme"
    private const val KEY_TRAILS = "show_trails"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): MotionConfig {
        val p = prefs(context)
        val defaults = MotionConfig()
        return MotionConfig(
            isOverlayActive = p.getBoolean(KEY_ACTIVE, defaults.isOverlayActive),
            dotCount = p.getInt(KEY_DOT_COUNT, defaults.dotCount),
            dotSizeDp = p.getFloat(KEY_DOT_SIZE, defaults.dotSizeDp),
            opacity = p.getFloat(KEY_OPACITY, defaults.opacity),
            sensitivity = p.getFloat(KEY_SENSITIVITY, defaults.sensitivity),
            smoothing = p.getFloat(KEY_SMOOTHING, defaults.smoothing),
            deadzone = p.getFloat(KEY_DEADZONE, defaults.deadzone),
            layoutMode = runCatching {
                LayoutMode.valueOf(p.getString(KEY_LAYOUT, defaults.layoutMode.name) ?: defaults.layoutMode.name)
            }.getOrDefault(defaults.layoutMode),
            dotTheme = runCatching {
                DotTheme.valueOf(p.getString(KEY_THEME, defaults.dotTheme.name) ?: defaults.dotTheme.name)
            }.getOrDefault(defaults.dotTheme),
            showTrails = p.getBoolean(KEY_TRAILS, defaults.showTrails)
        )
    }

    fun save(context: Context, config: MotionConfig) {
        prefs(context).edit()
            .putBoolean(KEY_ACTIVE, config.isOverlayActive)
            .putInt(KEY_DOT_COUNT, config.dotCount)
            .putFloat(KEY_DOT_SIZE, config.dotSizeDp)
            .putFloat(KEY_OPACITY, config.opacity)
            .putFloat(KEY_SENSITIVITY, config.sensitivity)
            .putFloat(KEY_SMOOTHING, config.smoothing)
            .putFloat(KEY_DEADZONE, config.deadzone)
            .putString(KEY_LAYOUT, config.layoutMode.name)
            .putString(KEY_THEME, config.dotTheme.name)
            .putBoolean(KEY_TRAILS, config.showTrails)
            .apply()
    }

    fun setOverlayActive(context: Context, active: Boolean) {
        prefs(context).edit().putBoolean(KEY_ACTIVE, active).apply()
    }
}
