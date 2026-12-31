package com.yingye.comics.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.AutoTurnMode
import com.yingye.comics.data.AutoTurnTemplate
import kotlin.math.roundToInt

/**
 * 合并到「翻页设置」里的自动翻页区：手动开关、模板选择/保存/删除、点击/滑动方式与时间设置、可拖动起止点位。
 * 仅使用应用内合成手势（由 ReaderScreen 派发），不依赖系统无障碍服务。
 */
@Composable
fun AutoTurnSettingsSection(
    working: AutoTurnTemplate,
    templates: List<AutoTurnTemplate>,
    enabled: Boolean,
    onChangeWorking: (AutoTurnTemplate) -> Unit,
    onRenameWorking: (String) -> Unit,
    onAddTemplate: () -> Unit,
    onSelectTemplate: (AutoTurnTemplate) -> Unit,
    onSaveTemplate: () -> Unit,
    onDeleteTemplate: (AutoTurnTemplate) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
) {
    var templateMenuOpen by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("自动翻页", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (enabled) "已开启：点下方「完成」收起设置后即开始按模板翻页；运行中点击屏幕会暂停并唤出工具栏，切到后台也会暂停。"
                    else "开启后按所选模板自动翻到下一页（内置手势模拟，无需无障碍服务或连点器）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(checked = enabled, onCheckedChange = onToggleEnabled)
        }

        Spacer(Modifier.height(8.dp))
        Text("翻页模板", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(onClick = { templateMenuOpen = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(working.name, maxLines = 1, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "选择模板")
                }
                DropdownMenu(expanded = templateMenuOpen, onDismissRequest = { templateMenuOpen = false }) {
                    templates.forEach { t ->
                        val summary = if (t.mode == AutoTurnMode.CLICK) {
                            "点击 · 间隔 ${t.clickIntervalMs}ms"
                        } else {
                            "滑动 · ${t.swipeStartXPercent}%,${t.swipeStartYPercent}% → ${t.swipeEndXPercent}%,${t.swipeEndYPercent}% · 持续 ${t.swipeDurationMs}ms · 间隔 ${t.swipeIntervalMs}ms"
                        }
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        t.name + if (t.id == working.id) "  ✓" else "",
                                        fontWeight = if (t.id == working.id) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    Text(
                                        summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            onClick = {
                                templateMenuOpen = false
                                onSelectTemplate(t)
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onAddTemplate,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) { Text("新增模板") }
            Spacer(Modifier.width(6.dp))
            OutlinedButton(
                onClick = { onDeleteTemplate(working) },
                enabled = templates.size > 1,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) { Text("删除") }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "「新增模板」会新建并选中一个自动命名模板；下拉可选择已有模板，选择后修改参数会实时调整该模板。点「保存模板」会用当前设置覆盖它（删除旧模板保存新模板）。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))
        Text("翻页方式", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AutoTurnMode.entries.forEach { mode ->
                val selected = working.mode == mode
                Surface(
                    onClick = { onChangeWorking(working.copy(mode = mode).sanitized()) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        if (mode == AutoTurnMode.CLICK) "点击翻页" else "滑动翻页",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        if (working.mode == AutoTurnMode.CLICK) {
            Text(
                "点击模式：按当前翻页方向在“下一页”点击区域自动点按（LTR 右侧、RTL 左侧、上下翻页底部；双向按当前轴）。若四向点击翻页被关闭，开启自动点击时会自动打开。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AutoTimeSliderRow(
                label = "点击间隔",
                value = working.clickIntervalMs,
                range = AutoTurnTemplate.MIN_INTERVAL_MS..AutoTurnTemplate.MAX_INTERVAL_MS,
            ) { v -> onChangeWorking(working.copy(clickIntervalMs = v).sanitized()) }
        } else {
            Text(
                "滑动模式：拖动下方预览里的「起」「终」两个点位设置起点/终点，点住圆点拖动即可。位置为相对阅读区域的百分比（X：0%=最左，100%=最右；Y：0%=最上，100%=最下）。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            SwipePointPicker(working = working, onChange = { onChangeWorking(it.sanitized()) })
            Spacer(Modifier.height(4.dp))
            Text(
                "起点 ${working.swipeStartXPercent}%, ${working.swipeStartYPercent}%  →  终点 ${working.swipeEndXPercent}%, ${working.swipeEndYPercent}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            AutoTimeSliderRow(
                label = "滑动持续时间",
                value = working.swipeDurationMs,
                range = AutoTurnTemplate.MIN_SWIPE_DURATION_MS..AutoTurnTemplate.MAX_SWIPE_DURATION_MS,
            ) { v -> onChangeWorking(working.copy(swipeDurationMs = v).sanitized()) }
            AutoTimeSliderRow(
                label = "两次滑动间隔（0 = 连续滑动不中断）",
                value = working.swipeIntervalMs,
                range = AutoTurnTemplate.MIN_INTERVAL_MS..AutoTurnTemplate.MAX_INTERVAL_MS,
            ) { v -> onChangeWorking(working.copy(swipeIntervalMs = v).sanitized()) }
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = working.name,
            onValueChange = { onRenameWorking(it) },
            label = { Text("模板名称（自动生成，可修改）") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "自动命名规则（毫秒）：点击_间隔 / 滑动_持续时间_间隔；当前参数对应「${working.suggestedName()}」。手动改名后将保留你输入的名称，不再自动改名。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onSaveTemplate, shape = RoundedCornerShape(12.dp)) { Text("保存模板") }
            Spacer(Modifier.width(8.dp))
            Text(
                "覆盖当前模板：删除旧模板，保存为新模板",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 整数毫秒输入 + 滑块：只允许输入数字；失焦/越界时收敛到 [range] 内的整数。支持 0ms。 */
@Composable
private fun AutoTimeSliderRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    LaunchedEffect(value) {
        if (text.toIntOrNull() != value) text = value.toString()
    }
    val span = (range.last - range.first).toFloat().coerceAtLeast(1f)
    val fraction = ((value - range.first).toFloat() / span).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text("${range.first}–${range.last} ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // 与外层「大小」控制条保持完全一致的细轨道 + 小圆点样式（同用 ThinSizeSlider：1.5dp 轨道、4.5dp 圆点）
            ThinSizeSlider(
                value = fraction,
                onChange = { f ->
                    val v = range.first + (f.coerceIn(0f, 1f) * span).roundToInt()
                    onChange(v.coerceIn(range))
                },
                modifier = Modifier.weight(1f).height(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it in '0'..'9' }.take(5)
                    text = digits
                    digits.toIntOrNull()?.let { n -> onChange(n.coerceIn(range)) }
                },
                label = { Text("整数毫秒") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(112.dp).onFocusChanged { state ->
                    if (!state.isFocused) {
                        val n = text.toIntOrNull()
                        if (n == null) {
                            text = value.toString()
                        } else {
                            val clamped = n.coerceIn(range)
                            if (clamped != n) onChange(clamped)
                            text = clamped.toString()
                        }
                    }
                },
            )
        }
    }
}

/** 可拖动的滑动起止点位预览板：按当前屏幕纵横比展示，按住「起」或「终」圆点拖到目标位置。 */
@Composable
private fun SwipePointPicker(working: AutoTurnTemplate, onChange: (AutoTurnTemplate) -> Unit) {
    val config = LocalConfiguration.current
    val aspect = remember(config.screenWidthDp, config.screenHeightDp) {
        if (config.screenHeightDp > 0) (config.screenWidthDp.toFloat() / config.screenHeightDp.toFloat()).coerceIn(0.45f, 2.4f) else 1.6f
    }
    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 34.dp.toPx() }
    val latestWorking by rememberUpdatedState(working)
    val latestOnChange by rememberUpdatedState(onChange)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF241C16))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                var target = 0 // 1 = 拖动起点；2 = 拖动终点
                fun update(pos: Offset, start: Boolean) {
                    if (size.width <= 0 || size.height <= 0) return
                    val x = (pos.x / size.width.toFloat() * 100f).roundToInt().coerceIn(0, 100)
                    val y = (pos.y / size.height.toFloat() * 100f).roundToInt().coerceIn(0, 100)
                    val w = latestWorking
                    latestOnChange(
                        if (start) w.copy(swipeStartXPercent = x, swipeStartYPercent = y).sanitized()
                        else w.copy(swipeEndXPercent = x, swipeEndYPercent = y).sanitized(),
                    )
                }
                detectDragGestures(
                    onDragStart = { pos ->
                        val w = latestWorking
                        val startPos = Offset(size.width * w.swipeStartXPercent / 100f, size.height * w.swipeStartYPercent / 100f)
                        val endPos = Offset(size.width * w.swipeEndXPercent / 100f, size.height * w.swipeEndYPercent / 100f)
                        val ds = (pos - startPos).getDistance()
                        val de = (pos - endPos).getDistance()
                        target = when {
                            ds <= hitRadiusPx && ds <= de -> 1
                            de <= hitRadiusPx -> 2
                            else -> 0
                        }
                        if (target == 1) update(pos, true) else if (target == 2) update(pos, false)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (target == 1) update(change.position, true) else if (target == 2) update(change.position, false)
                    },
                    onDragEnd = { target = 0 },
                    onDragCancel = { target = 0 },
                )
            },
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val startOffset = Offset(wPx * working.swipeStartXPercent / 100f, hPx * working.swipeStartYPercent / 100f)
        val endOffset = Offset(wPx * working.swipeEndXPercent / 100f, hPx * working.swipeEndYPercent / 100f)
        val markerRadiusPx = with(density) { 16.dp.toPx() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridColor = Color.White.copy(alpha = 0.10f)
            for (i in 1..2) {
                val gx = size.width * i / 3f
                val gy = size.height * i / 3f
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }
            if ((endOffset - startOffset).getDistance() > 1f) {
                drawLine(
                    color = Color(0xFFFFD18A),
                    start = startOffset,
                    end = endOffset,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        AutoTurnPointMarker("起", Color(0xFF1976D2), startOffset.x, startOffset.y, markerRadiusPx)
        AutoTurnPointMarker("终", Color(0xFFE64A19), endOffset.x, endOffset.y, markerRadiusPx)
    }
}

@Composable
private fun AutoTurnPointMarker(label: String, color: Color, centerX: Float, centerY: Float, radiusPx: Float) {
    Box(
        modifier = Modifier
            .offset { IntOffset((centerX - radiusPx).roundToInt(), (centerY - radiusPx).roundToInt()) }
            .size(32.dp)
            .background(color, CircleShape)
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
