package com.yingye.comics.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.SortField
import com.yingye.comics.data.ViewMode

/** 细轨道 + 小圆形滑块的尺寸滑块（更细更轻；替代原来粗大的 Material Slider）。 */
@Composable
fun ThinSizeSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    var widthPx by remember { mutableIntStateOf(0) }
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    // pointerInput(widthPx) 的手势协程不会随每次重组重启；必须通过 rememberUpdatedState 调用最新回调，
    // 否则会一直沿用首次组合时捕获的 lambda（含旧的 prefs），例如网格→列表后拖动滑块会把 viewMode 写回 GRID。
    val currentOnChange by rememberUpdatedState(onChange)
    fun fractionOf(x: Float): Float = if (widthPx <= 0) 0f else (x / widthPx.toFloat()).coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .onSizeChanged { widthPx = it.width }
            .pointerInput(widthPx) {
                if (widthPx <= 0) return@pointerInput
                detectTapGestures { pos -> currentOnChange(fractionOf(pos.x)) }
            }
            .pointerInput(widthPx) {
                if (widthPx <= 0) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { pos -> currentOnChange(fractionOf(pos.x)) },
                    onHorizontalDrag = { change, _ -> currentOnChange(fractionOf(change.position.x)) },
                )
            },
    ) {
        val cy = size.height / 2f
        val inset = 6.dp.toPx()
        val startX = inset
        val endX = size.width - inset
        val stroke = 1.5.dp.toPx()
        drawLine(trackColor, Offset(startX, cy), Offset(endX, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        val x = startX + (endX - startX) * value.coerceIn(0f, 1f)
        if (x > startX) drawLine(activeColor, Offset(startX, cy), Offset(x, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(activeColor, radius = 4.5.dp.toPx(), center = Offset(x, cy))
    }
}

/**
 * 页头显示控制条（首页、子目录、子目录里的漫画共用）——紧凑版：
 *  - 左侧「卡片大小」标签 + 可拖动细滑块：调整封面/条目大小（最小更小）；
 *  - 「页码」「大小」「名称」切换按钮：开启时显示紧凑主色背景块，关闭时文字淡显；按钮之间用「·」分隔；
 *  - 最右「网格/瀑布/列表」按钮：点开选择展示方式，同样使用紧凑背景块。
 */
@Composable
fun DisplayControlsBar(prefs: DisplayPrefs, onChange: (DisplayPrefs) -> Unit, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("卡片大小", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(2.dp))
        ThinSizeSlider(
            value = prefs.itemScale,
            onChange = { onChange(prefs.copy(itemScale = it)) },
            modifier = Modifier.weight(1f).height(22.dp),
        )
        Spacer(Modifier.width(4.dp))
        DisplayToggleChip(
            label = "页码",
            selected = prefs.showPages,
            onClick = { onChange(prefs.copy(showPages = !prefs.showPages)) },
        )
        ControlSeparator()
        DisplayToggleChip(
            label = "大小",
            selected = prefs.showSizes,
            onClick = { onChange(prefs.copy(showSizes = !prefs.showSizes)) },
        )
        ControlSeparator()
        DisplayToggleChip(
            label = "名称",
            selected = prefs.showNames,
            onClick = { onChange(prefs.copy(showNames = !prefs.showNames)) },
        )
        ControlSeparator()
        Box {
            Box(
                modifier = Modifier.height(30.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { menuOpen = true }
                        .padding(start = 4.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(prefs.viewMode.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "选择显示方式", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                ViewMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = prefs.viewMode == mode, onClick = null)
                                Spacer(Modifier.width(4.dp))
                                Text(mode.label)
                            }
                        },
                        onClick = { menuOpen = false; onChange(prefs.copy(viewMode = mode)) },
                    )
                }
            }
        }
    }
}

/** 页码/大小/名称/视图四个按钮之间的紧凑分隔符。 */
@Composable
private fun ControlSeparator() {
    Text(
        "·",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
    )
}

/**
 * 显示控制条的紧凑切换按钮（「页码」「大小」「名称」共用）：外层 30dp 仅用于行内居中对齐，
 * 可点击区域与按压反馈即为内部紧凑色块（水平 3dp、垂直 2dp 内边距），尺寸与激活状态背景块一致；
 * 选中时始终显示主色背景块（含列表模式的「名称」），关闭时文字淡显。
 */
@Composable
private fun DisplayToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.height(30.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 3.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 1,
            )
        }
    }
}

/** 页头排序按钮（首页/目录页共用）：名称、修改时间、大小 × 升序/降序。 */
@Composable
fun SortMenuButton(prefs: DisplayPrefs, onChange: (DisplayPrefs) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val options = listOf(
        Triple(SortField.NAME, true, "按名称 · 升序（A→Z）"),
        Triple(SortField.NAME, false, "按名称 · 降序（Z→A）"),
        Triple(SortField.MODIFIED, true, "按修改时间 · 升序（旧→新）"),
        Triple(SortField.MODIFIED, false, "按修改时间 · 降序（新→旧）"),
        Triple(SortField.SIZE, true, "按大小 · 升序（小→大）"),
        Triple(SortField.SIZE, false, "按大小 · 降序（大→小）"),
    )
    Box {
        IconButton(onClick = { open = true }) {
            Icon(
                Icons.Rounded.SwapVert,
                contentDescription = "排序：${prefs.sortField.label}${if (prefs.sortAscending) "升序" else "降序"}",
                tint = if (prefs.sortField != SortField.NAME || !prefs.sortAscending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (field, asc, label) ->
                val selected = prefs.sortField == field && prefs.sortAscending == asc
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(4.dp))
                            Text(label)
                        }
                    },
                    onClick = {
                        open = false
                        onChange(prefs.copy(sortField = field, sortAscending = asc))
                    },
                )
            }
        }
    }
}
