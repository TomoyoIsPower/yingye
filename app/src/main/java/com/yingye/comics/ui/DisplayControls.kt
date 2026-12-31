package com.yingye.comics.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.DisplayPrefs
import com.yingye.comics.data.SortField
import com.yingye.comics.data.ViewMode

/** 细轨道 + 小圆形滑块的尺寸滑块（更细更轻；替代原来粗大的 Material Slider）。 */
@Composable
fun ThinSizeSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    var widthPx by remember { mutableIntStateOf(0) }
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    fun fractionOf(x: Float): Float = if (widthPx <= 0) 0f else (x / widthPx.toFloat()).coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .onSizeChanged { widthPx = it.width }
            .pointerInput(widthPx) {
                if (widthPx <= 0) return@pointerInput
                detectTapGestures { pos -> onChange(fractionOf(pos.x)) }
            }
            .pointerInput(widthPx) {
                if (widthPx <= 0) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { pos -> onChange(fractionOf(pos.x)) },
                    onHorizontalDrag = { change, _ -> onChange(fractionOf(change.position.x)) },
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
 * 页头显示控制条（首页、子目录、子目录里的漫画共用）——细窄版：
 *  - 可拖动细滑块：调整封面/条目大小（最小更小）；
 *  - 「名」按钮：网格/瀑布流是否在卡片下方显示名称（列表始终显示）；
 *  - 最右「网格/瀑布流/列表」按钮：点开选择展示方式。
 */
@Composable
fun DisplayControlsBar(prefs: DisplayPrefs, onChange: (DisplayPrefs) -> Unit, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("大小", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(2.dp))
        ThinSizeSlider(
            value = prefs.itemScale,
            onChange = { onChange(prefs.copy(itemScale = it)) },
            modifier = Modifier.weight(1f).height(22.dp),
        )
        Spacer(Modifier.width(4.dp))
        Surface(
            onClick = { onChange(prefs.copy(showNames = !prefs.showNames)) },
            shape = RoundedCornerShape(8.dp),
            color = if (prefs.showNames && prefs.viewMode != ViewMode.LIST) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "名",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (prefs.showNames) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Box {
            Surface(
                onClick = { menuOpen = true },
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.height(30.dp),
            ) {
                Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(prefs.viewMode.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "选择显示方式", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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
                tint = if (prefs.sortField != SortField.NAME || !prefs.sortAscending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
