package com.yingye.comics.data

import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicLong

/** 下载任务状态（下载管理页显示）。 */
enum class DownloadTaskState { WAITING, RUNNING, PAUSED, COMPLETED, FAILED }

/** 下载管理页任务快照。 */
data class DownloadTaskInfo(
    val id: Long,
    val label: String,
    val state: DownloadTaskState,
    /** 当前文件/阶段的提示文字（如“正在下载 2/5：标题 45%”）。 */
    val detail: String = "",
    /** 当前文件百分比 0..100；-1 表示正在统计/连接中（不确定进度）。 */
    val progress: Int = -1,
    /** 已完成处理的文件数（含失败）。 */
    val doneCount: Int = 0,
    val totalCount: Int = 0,
    val savedCount: Int = 0,
    val failedCount: Int = 0,
    val error: String? = null,
    /** 结束时的汇总文字（完成/失败）。 */
    val message: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/** 协作式中止信号：置 paused 或 cancelled 后，下载循环在下一个读取回调处中断并删除未完成文件。 */
class DownloadAbortSignal {
    @Volatile var paused: Boolean = false
    @Volatile var cancelled: Boolean = false
}

/**
 * 下载相关状态总线：
 *  - revision：已下载记录发生变化（新增/删除）时递增，界面用 collectAsState 监听后刷新“已下载”标记与列表；
 *  - running/statusText：当前是否正在下载及提示文字（已下载页顶部横幅）；
 *  - tasks：下载管理页的任务列表（等待/下载中/已暂停/已完成/失败），由 DownloadService 更新；服务结束后保留已完成/失败记录供查看与清除。
 */
object DownloadCenter {
    val revision = MutableStateFlow(0)
    val running = MutableStateFlow(false)
    val statusText = MutableStateFlow("")
    val tasks = MutableStateFlow<List<DownloadTaskInfo>>(emptyList())
    private val idGenerator = AtomicLong(System.currentTimeMillis())

    fun nextTaskId(): Long = idGenerator.incrementAndGet()

    fun notifyDownloadedChanged() {
        revision.value = revision.value + 1
    }

    fun setRunning(isRunning: Boolean, status: String) {
        running.value = isRunning
        statusText.value = status
    }

    @Synchronized
    fun task(id: Long): DownloadTaskInfo? = tasks.value.firstOrNull { it.id == id }

    @Synchronized
    fun upsertTask(task: DownloadTaskInfo) {
        val current = tasks.value
        val next = if (current.any { it.id == task.id }) current.map { if (it.id == task.id) task else it } else current + task
        // 最新任务在最上方；保持顺序稳定
        tasks.value = next.sortedByDescending { it.createdAt }
    }

    @Synchronized
    fun updateTask(id: Long, transform: (DownloadTaskInfo) -> DownloadTaskInfo) {
        val current = tasks.value
        if (current.none { it.id == id }) return
        tasks.value = current.map { if (it.id == id) transform(it) else it }
    }

    @Synchronized
    fun removeTask(id: Long) {
        tasks.value = tasks.value.filterNot { it.id == id }
    }
}
