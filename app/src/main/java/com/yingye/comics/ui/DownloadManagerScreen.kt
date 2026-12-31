package com.yingye.comics.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yingye.comics.data.DownloadCenter
import com.yingye.comics.data.DownloadService
import com.yingye.comics.data.DownloadTaskInfo
import com.yingye.comics.data.DownloadTaskState

private fun stateLabel(state: DownloadTaskState): String = when (state) {
    DownloadTaskState.WAITING -> "等待中"
    DownloadTaskState.RUNNING -> "下载中"
    DownloadTaskState.PAUSED -> "已暂停"
    DownloadTaskState.COMPLETED -> "已完成"
    DownloadTaskState.FAILED -> "失败"
}

private fun stateColor(state: DownloadTaskState): Color = when (state) {
    DownloadTaskState.RUNNING -> Color(0xFF2E7D32)
    DownloadTaskState.WAITING -> Color(0xFF757575)
    DownloadTaskState.PAUSED -> Color(0xFFE08A00)
    DownloadTaskState.COMPLETED -> Color(0xFF2E7D32)
    DownloadTaskState.FAILED -> Color(0xFFD9534F)
}

/** 下载管理：查看等待/下载中/已暂停/已完成/失败任务；支持暂停（中断并清理当前半成品）、继续、取消、清除已结束记录。 */
@Composable
fun DownloadManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val tasks by DownloadCenter.tasks.collectAsState()
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = MaterialTheme.colorScheme.onBackground)
            }
            Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("下载管理", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                val active = tasks.count { it.state == DownloadTaskState.RUNNING || it.state == DownloadTaskState.WAITING || it.state == DownloadTaskState.PAUSED }
                val paused = tasks.count { it.state == DownloadTaskState.PAUSED }
                Text("活动任务 $active 个${if (paused > 0) "（已暂停 $paused）" else ""} · 共 ${tasks.size} 条记录", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val finished = tasks.filter { it.state == DownloadTaskState.COMPLETED || it.state == DownloadTaskState.FAILED }
            if (finished.isNotEmpty()) {
                TextButton(onClick = { finished.forEach { DownloadCenter.removeTask(it.id) } }) { Text("清除已结束") }
            }
        }
        if (tasks.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(52.dp))
                Spacer(Modifier.height(12.dp))
                Text("暂无下载任务", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(6.dp))
                Text("在目录中长按漫画或子目录多选后点击下载，任务会显示在这里，可暂停、继续或取消。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(tasks, key = { it.id }) { task -> DownloadTaskCard(task) }
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(task: DownloadTaskInfo) {
    val context = LocalContext.current
    val pausing = task.detail.startsWith("正在暂停")
    val cancelling = task.detail.startsWith("正在取消")
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(task.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text(stateLabel(task.state), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = stateColor(task.state))
            }
            Spacer(Modifier.height(8.dp))
            val showDeterminate = task.progress in 0..100 && (task.state == DownloadTaskState.RUNNING || task.state == DownloadTaskState.PAUSED || task.state == DownloadTaskState.COMPLETED || task.state == DownloadTaskState.FAILED)
            if (showDeterminate) {
                val fraction = (task.progress.coerceIn(0, 100) / 100f)
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(6.dp))
            } else if (task.state == DownloadTaskState.RUNNING || task.state == DownloadTaskState.WAITING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp))
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(3.dp)))
            }
            if (task.detail.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(task.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (task.totalCount > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "已处理 ${task.doneCount}/${task.totalCount} · 成功 ${task.savedCount} · 失败 ${task.failedCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (task.state == DownloadTaskState.FAILED && !task.error.isNullOrBlank() && task.detail != task.message) {
                Spacer(Modifier.height(4.dp))
                Text(task.error, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD9534F), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                when (task.state) {
                    DownloadTaskState.WAITING, DownloadTaskState.RUNNING -> {
                        OutlinedButton(onClick = { DownloadService.pause(context.applicationContext, task.id) }, enabled = !pausing && !cancelling) { Text("暂停") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { DownloadService.cancel(context.applicationContext, task.id) }, enabled = !cancelling) { Text("取消") }
                    }
                    DownloadTaskState.PAUSED -> {
                        OutlinedButton(onClick = { DownloadService.resume(context.applicationContext, task.id) }, enabled = !pausing && !cancelling) { Text("继续下载") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { DownloadService.cancel(context.applicationContext, task.id) }, enabled = !cancelling) { Text("取消") }
                    }
                    DownloadTaskState.COMPLETED, DownloadTaskState.FAILED -> {
                        TextButton(onClick = { DownloadCenter.removeTask(task.id) }) { Text("移除记录") }
                    }
                }
            }
        }
    }
}
