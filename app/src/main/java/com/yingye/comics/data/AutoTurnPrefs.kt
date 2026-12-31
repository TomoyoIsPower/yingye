package com.yingye.comics.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** 自动翻页方式：点击（每隔一段时间在“下一页”点击区域点一下）或滑动（按起点→终点与持续时间模拟手指滑动）。 */
enum class AutoTurnMode(val label: String) {
    CLICK("点击"),
    SWIPE("滑动"),
}

/**
 * 自动翻页模板：包含翻页方式、点击间隔、滑动起止位置（屏幕宽高百分比 0–100）、滑动持续时间与两次滑动间隔。
 * 所有时间单位毫秒；模板会持久化，可在阅读器「翻页设置」的自动翻页区中选择、编辑并保存为新模板。
 */
data class AutoTurnTemplate(
    val id: String,
    val name: String,
    val mode: AutoTurnMode = AutoTurnMode.CLICK,
    val clickIntervalMs: Int = 5000,
    val swipeStartXPercent: Int = 85,
    val swipeStartYPercent: Int = 85,
    val swipeEndXPercent: Int = 85,
    val swipeEndYPercent: Int = 50,
    val swipeDurationMs: Int = 300,
    val swipeIntervalMs: Int = 5000,
) {
    fun sanitized(): AutoTurnTemplate = copy(
        name = name.trim().ifBlank { "未命名模板" }.take(40),
        clickIntervalMs = clickIntervalMs.coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS),
        swipeStartXPercent = swipeStartXPercent.coerceIn(0, 100),
        swipeStartYPercent = swipeStartYPercent.coerceIn(0, 100),
        swipeEndXPercent = swipeEndXPercent.coerceIn(0, 100),
        swipeEndYPercent = swipeEndYPercent.coerceIn(0, 100),
        swipeDurationMs = swipeDurationMs.coerceIn(MIN_SWIPE_DURATION_MS, MAX_SWIPE_DURATION_MS),
        swipeIntervalMs = swipeIntervalMs.coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS),
    )

    /** 保存模板时输入框自动显示的默认名称：点击_点击间隔；滑动_滑动持续时间_两次滑动间隔（单位 ms）。 */
    fun suggestedName(): String = when (mode) {
        AutoTurnMode.CLICK -> "${mode.label}_$clickIntervalMs"
        AutoTurnMode.SWIPE -> "${mode.label}_${swipeDurationMs}_$swipeIntervalMs"
    }

    companion object {
        const val MIN_INTERVAL_MS = 0
        const val MAX_INTERVAL_MS = 10_000
        const val MIN_SWIPE_DURATION_MS = 50
        const val MAX_SWIPE_DURATION_MS = 10_000
    }
}

data class AutoTurnPrefs(val templates: List<AutoTurnTemplate>, val selectedId: String)

/** 自动翻页模板存储（SharedPreferences / JSON）；首次使用返回内置的点击与左滑两套默认模板。 */
class AutoTurnStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("manxia_auto_turn_v1", Context.MODE_PRIVATE)

    fun load(): AutoTurnPrefs {
        val defaults = defaultTemplates()
        val raw = prefs.getString(KEY_TEMPLATES, null)
        var templates: List<AutoTurnTemplate> = emptyList()
        var migrated = false
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val out = ArrayList<AutoTurnTemplate>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    var t = AutoTurnTemplate(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = o.optString("name", "未命名模板"),
                        mode = if (o.optString("mode") == AutoTurnMode.SWIPE.name) AutoTurnMode.SWIPE else AutoTurnMode.CLICK,
                        clickIntervalMs = o.optInt("clickIntervalMs", 5000),
                        swipeStartXPercent = o.optInt("swipeStartXPercent", 80),
                        swipeStartYPercent = o.optInt("swipeStartYPercent", 50),
                        swipeEndXPercent = o.optInt("swipeEndXPercent", 20),
                        swipeEndYPercent = o.optInt("swipeEndYPercent", 50),
                        swipeDurationMs = o.optInt("swipeDurationMs", 300),
                        swipeIntervalMs = o.optInt("swipeIntervalMs", 5000),
                    ).sanitized()
                    // 0.14.2 默认点位移到「右下方 → 右侧中间」（85%,85% → 85%,50%）。
                    // 旧版内置默认滑动模板或点击模板里未使用的旧默认点位自动迁移；用户自定义模板保持不动。
                    val oldDefaultPoints = t.swipeStartXPercent == 80 && t.swipeStartYPercent == 50 &&
                        t.swipeEndXPercent == 20 && t.swipeEndYPercent == 50
                    if (oldDefaultPoints) {
                        val isLegacyDefaultSwipe = t.id == "default-swipe" && t.mode == AutoTurnMode.SWIPE &&
                            t.swipeDurationMs == 300 && t.swipeIntervalMs == 5000 &&
                            (t.name == "默认左滑（5秒）" || t.name == "滑动_300_5000")
                        if (isLegacyDefaultSwipe || t.mode == AutoTurnMode.CLICK) {
                            t = t.copy(swipeStartXPercent = 85, swipeStartYPercent = 85, swipeEndXPercent = 85, swipeEndYPercent = 50)
                            migrated = true
                        }
                    }
                    out.add(t)
                }
                templates = out
            } catch (_: Throwable) {
                templates = emptyList()
            }
        }
        if (templates.isEmpty()) templates = defaults
        val savedSelected = prefs.getString(KEY_SELECTED, null)
        val selected = templates.firstOrNull { it.id == savedSelected }?.id ?: templates.first().id
        if (migrated) save(AutoTurnPrefs(templates, selected))
        return AutoTurnPrefs(templates, selected)
    }

    fun save(prefsData: AutoTurnPrefs) {
        val arr = JSONArray()
        for (t in prefsData.templates) {
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("mode", t.mode.name)
                    .put("clickIntervalMs", t.clickIntervalMs)
                    .put("swipeStartXPercent", t.swipeStartXPercent)
                    .put("swipeStartYPercent", t.swipeStartYPercent)
                    .put("swipeEndXPercent", t.swipeEndXPercent)
                    .put("swipeEndYPercent", t.swipeEndYPercent)
                    .put("swipeDurationMs", t.swipeDurationMs)
                    .put("swipeIntervalMs", t.swipeIntervalMs)
            )
        }
        prefs.edit().putString(KEY_TEMPLATES, arr.toString()).putString(KEY_SELECTED, prefsData.selectedId).apply()
    }

    companion object {
        private const val KEY_TEMPLATES = "templates_json_v1"
        private const val KEY_SELECTED = "selected_id_v1"

        fun defaultTemplates(): List<AutoTurnTemplate> = listOf(
            AutoTurnTemplate(
                id = "default-click",
                name = "点击_5000",
                mode = AutoTurnMode.CLICK,
                clickIntervalMs = 5000,
            ),
            AutoTurnTemplate(
                id = "default-swipe",
                name = "滑动_300_5000",
                mode = AutoTurnMode.SWIPE,
                swipeStartXPercent = 85,
                swipeStartYPercent = 85,
                swipeEndXPercent = 85,
                swipeEndYPercent = 50,
                swipeDurationMs = 300,
                swipeIntervalMs = 5000,
            ),
        )
    }
}
