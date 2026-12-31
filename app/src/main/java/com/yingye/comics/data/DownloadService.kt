package com.yingye.comics.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.yingye.comics.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * 后台下载前台服务（dataSync）：
 *  - 任务：漫画清单 / 单个目录（递归）/ 混合（漫画+目录）；任务队列串行执行，每个任务可在下载管理页暂停、继续、取消；
 *  - 任务状态实时保存在 DownloadCenter.tasks（等待/下载中/已暂停/已完成/失败），完成/失败记录在服务停止后仍保留；
 *  - 暂停/取消通过协作式中止信号在读取回调处中断当前文件并清理半成品，暂停后继续从该文件重新开始（已完成的文件保留）；
 *  - 通知：立即调用 startForeground + NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE（Android 12+ 默认会延迟约 10 秒显示前台通知），
 *    进度更新节流到约每 500ms 一次（避免 50MB/s 下载时每秒几十次 notify 导致系统限流/卡顿），状态变化强制立即更新。
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val jobs = ArrayList<Job>()

    private class Job(
        val id: Long,
        val label: String,
        val intent: Intent,
        val createdAt: Long,
    ) {
        val abort = DownloadAbortSignal()
        var state: DownloadTaskState = DownloadTaskState.WAITING
        var requests: List<DownloadRequest>? = null
        var index: Int = 0
        var saved: Int = 0
        var failed: Int = 0
        var firstError: String? = null
        var totalCount: Int = 0
        var cancelled: Boolean = false
        /** 暂停信号已发出但当前文件尚未中断回退完成：期间忽略恢复请求，避免把取消中的文件误记失败。 */
        var pauseRequested: Boolean = false
    }

    private var processing = false
    private var currentJobId: Long? = null
    private var foregrounded = false
    private var lastFinalText: String = "下载任务已结束"
    @Volatile private var lastNotifyAt: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                // 进入服务后立刻处于前台（配合 IMMEDIATE 行为，通知立即显示，不受系统约 10 秒延迟影响）
                enterForeground(buildNotification("已加入后台下载队列", -1, ongoing = true))
                val label = intent.getStringExtra(EXTRA_LABEL)?.takeIf { it.isNotBlank() } ?: "下载任务"
                val id = DownloadCenter.nextTaskId()
                val job = Job(id, label, intent, System.currentTimeMillis())
                jobs.add(job)
                DownloadCenter.upsertTask(
                    DownloadTaskInfo(
                        id = id,
                        label = label,
                        state = DownloadTaskState.WAITING,
                        detail = "已加入队列，等待下载…",
                        progress = -1,
                        createdAt = job.createdAt,
                    )
                )
                updateServiceNotification(force = true)
                processNext()
            }

            ACTION_RESUME -> {
                val id = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val job = jobs.firstOrNull { it.id == id }
                if (job == null) {
                    if (!processing) finishServiceIfIdle(forceStop = true)
                } else {
                    enterForeground(buildNotification("继续下载：${job.label}", -1, ongoing = true))
                    if (job.state == DownloadTaskState.PAUSED && !job.pauseRequested) {
                        job.abort.paused = false
                        job.state = DownloadTaskState.WAITING
                        DownloadCenter.updateTask(job.id) { it.copy(state = DownloadTaskState.WAITING, detail = "等待继续下载…") }
                        updateServiceNotification(force = true)
                        processNext()
                    }
                }
            }

            ACTION_PAUSE -> {
                val id = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val job = jobs.firstOrNull { it.id == id }
                if (job == null) {
                    if (jobs.isEmpty() && !processing) runCatching { stopSelf() }
                } else if (job.state == DownloadTaskState.RUNNING || job.state == DownloadTaskState.WAITING) {
                    val wasRunning = job.state == DownloadTaskState.RUNNING
                    job.abort.paused = true
                    job.pauseRequested = wasRunning
                    job.state = DownloadTaskState.PAUSED
                    DownloadCenter.updateTask(job.id) {
                        it.copy(
                            state = DownloadTaskState.PAUSED,
                            detail = if (wasRunning) "正在暂停（中断当前文件并清理半成品）…" else "已暂停",
                            progress = if (wasRunning) it.progress else -1,
                        )
                    }
                    updateServiceNotification(force = true)
                }
            }

            ACTION_CANCEL -> {
                val id = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val job = jobs.firstOrNull { it.id == id }
                if (job == null) {
                    if (jobs.isEmpty() && !processing) runCatching { stopSelf() }
                } else if (job.state == DownloadTaskState.WAITING || job.state == DownloadTaskState.PAUSED) {
                    job.cancelled = true
                    job.abort.cancelled = true
                    job.abort.paused = false
                    jobs.remove(job)
                    DownloadCenter.removeTask(job.id)
                    lastFinalText = "已取消下载：${job.label}"
                    updateServiceNotification(force = true)
                    if (!processing) processNext()
                } else if (job.state == DownloadTaskState.RUNNING) {
                    // 运行中的任务：设置取消信号，当前文件的读取回调尽快抛出取消并删除半成品；已完成文件保留
                    job.cancelled = true
                    job.abort.cancelled = true
                    job.abort.paused = false
                    lastFinalText = "已取消下载：${job.label}"
                    DownloadCenter.updateTask(job.id) { it.copy(detail = "正在取消（清理未完成文件）…") }
                    updateServiceNotification(force = true)
                }
            }

            else -> {
                if (!processing && jobs.none { it.state == DownloadTaskState.PAUSED }) runCatching { stopSelf() }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        DownloadCenter.setRunning(false, "")
        if (foregrounded) runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    // ---------------- 任务调度（全部在主线程作用域执行） ----------------

    private fun processNext() {
        if (processing) return
        val job = jobs.firstOrNull { it.state == DownloadTaskState.WAITING }
        if (job == null) {
            finishServiceIfIdle()
            return
        }
        processing = true
        currentJobId = job.id
        job.state = DownloadTaskState.RUNNING
        DownloadCenter.updateTask(job.id) { it.copy(state = DownloadTaskState.RUNNING, detail = "正在准备下载…", progress = -1) }
        updateServiceNotification(force = true)
        scope.launch {
            try {
                runJob(job)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                failJob(job, t.message ?: t.javaClass.simpleName)
            } finally {
                // 完成/失败/已取消的任务从内部调度列表移除；DownloadCenter.tasks 中保留完成任务/失败记录供管理页显示
                jobs.removeAll { it.id == job.id && (it.state == DownloadTaskState.COMPLETED || it.state == DownloadTaskState.FAILED || it.cancelled) }
                processing = false
                currentJobId = null
                if (isActive) processNext()
            }
        }
    }

    /** 无可运行任务时：有暂停任务则保持前台并提示已暂停；否则结束服务并保留最终结果通知。 */
    private fun finishServiceIfIdle(forceStop: Boolean = false) {
        if (processing) return
        val pausedJobs = jobs.filter { it.state == DownloadTaskState.PAUSED }
        if (pausedJobs.isNotEmpty() && !forceStop) {
            val text = "已暂停 ${pausedJobs.size} 个任务，点按打开萤页下载管理继续或取消"
            DownloadCenter.setRunning(false, text)
            updateServiceNotification(force = true, pausedCount = pausedJobs.size)
            return
        }
        // 不再有暂停任务：若还有等待任务交给 processNext；否则通知+停止
        if (!forceStop && jobs.any { it.state == DownloadTaskState.WAITING }) {
            processNext()
            return
        }
        DownloadCenter.setRunning(false, lastFinalText)
        postFinalNotification(lastFinalText)
        stopSelf()
    }

    private suspend fun runJob(job: Job) {
        val repo = LibraryRepository(applicationContext)
        if (job.requests == null) {
            updateDetail(job, "正在准备下载任务…", force = true)
            val resolved = resolveRequests(repo, job) { msg -> updateDetail(job, msg, force = true) }
            if (job.cancelled || job.abort.cancelled) {
                jobs.remove(job)
                DownloadCenter.removeTask(job.id)
                return
            }
            if (job.abort.paused) {
                markPaused(job, 0)
                return
            }
            job.requests = resolved
            job.totalCount = resolved.size
            DownloadCenter.updateTask(job.id) { it.copy(totalCount = resolved.size, doneCount = 0) }
            if (resolved.isEmpty()) {
                completeJob(job, "所选内容中没有可下载的漫画")
                return
            }
        }
        val requests = job.requests!!
        job.totalCount = requests.size
        while (job.index < requests.size) {
            if (job.cancelled || job.abort.cancelled) {
                jobs.remove(job)
                DownloadCenter.removeTask(job.id)
                return
            }
            if (job.abort.paused) {
                markPaused(job, requests.size)
                return
            }
            val req = requests[job.index]
            val title = req.comic.title
            updateDetail(job, "正在下载 ${job.index + 1}/${requests.size}：$title", force = true, progress = -1, total = requests.size)
            var lastPct = -1
            val result = repo.downloadComics(
                requests = listOf(req),
                onProgress = { msg ->
                    if (!job.abort.cancelled && !job.abort.paused && currentJobId == job.id) {
                        val pct = Regex("(\\d+)%$").find(msg)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
                        if (pct != lastPct) {
                            lastPct = pct
                            updateDetail(job, msg, force = false, progress = pct, total = requests.size)
                        }
                    }
                },
                abort = job.abort,
            )
            if (job.cancelled || job.abort.cancelled) {
                jobs.remove(job)
                DownloadCenter.removeTask(job.id)
                return
            }
            if (job.abort.paused) {
                if (result.isSuccess) {
                    // 暂停请求到达前这一本恰好已完整保存：计入完成，继续时从下一本开始
                    job.index++
                    job.saved++
                    DownloadCenter.updateTask(job.id) { it.copy(doneCount = job.index, savedCount = job.saved) }
                }
                markPaused(job, requests.size)
                return
            }
            result.onSuccess { s ->
                job.index++
                job.saved += s.saved
                job.failed += s.failed
                if (s.firstError != null && job.firstError == null) job.firstError = s.firstError
            }.onFailure { e ->
                job.index++
                job.failed++
                if (job.firstError == null) job.firstError = "$title：${e.message ?: e.javaClass.simpleName}"
            }
            updateDetail(
                job,
                "已处理 ${job.index}/${requests.size}（成功 ${job.saved}，失败 ${job.failed}）",
                force = true,
                progress = if (job.index >= requests.size) 100 else -1,
                total = requests.size,
            )
        }
        val text = if (job.failed == 0) "已下载 ${job.saved} 本 · ${job.label}"
        else "已下载 ${job.saved} 本，失败 ${job.failed} 本 · ${job.label}" + (job.firstError?.let { "：$it" } ?: "")
        completeJob(job, text)
    }

    private suspend fun resolveRequests(repo: LibraryRepository, job: Job, onDetail: (String) -> Unit): List<DownloadRequest> {
        val intent = job.intent
        return when (intent.getStringExtra(EXTRA_KIND) ?: KIND_COMICS) {
            KIND_DIRECTORY -> {
                val dirId = intent.getStringExtra(EXTRA_DIRECTORY_ID) ?: error("缺少目录信息")
                val subPath = intent.getStringExtra(EXTRA_SUB_PATH) ?: ""
                val dir = repo.loadDirectories().firstOrNull { it.id == dirId } ?: error("找不到该目录（可能已被移除）")
                onDetail("正在统计目录：${dir.name}${if (subPath.isNotBlank()) " / ${subPath.substringAfterLast('/')}" else ""}")
                repo.buildDirectoryDownloadRequests(dir, subPath) { msg -> onDetail(msg) }.getOrThrow()
            }

            KIND_MIXED -> {
                val all = parseRequests(intent.getStringExtra(EXTRA_REQUESTS_JSON) ?: "[]").toMutableList()
                val foldersJson = JSONArray(intent.getStringExtra(EXTRA_FOLDERS_JSON) ?: "[]")
                val allDirs = repo.loadDirectories()
                for (i in 0 until foldersJson.length()) {
                    if (job.abort.paused || job.abort.cancelled) break
                    val fo = foldersJson.getJSONObject(i)
                    val dirId = fo.optString("directoryId")
                    val subPath = fo.optString("subPath")
                    val label = fo.optString("label").ifBlank { subPath.ifBlank { dirId } }
                    val dir = allDirs.firstOrNull { it.id == dirId } ?: error("找不到目录「$label」（可能已被移除）")
                    onDetail("正在统计目录：$label")
                    all.addAll(repo.buildDirectoryDownloadRequests(dir, subPath) { msg -> onDetail(msg) }.getOrThrow())
                }
                all
            }

            else -> parseRequests(intent.getStringExtra(EXTRA_REQUESTS_JSON) ?: "[]")
        }
    }

    private fun updateDetail(job: Job, text: String, force: Boolean, progress: Int = -1, total: Int = 0) {
        DownloadCenter.updateTask(job.id) {
            it.copy(
                detail = text,
                progress = progress,
                doneCount = job.index,
                totalCount = if (total > 0) total else it.totalCount,
                savedCount = job.saved,
                failedCount = job.failed,
            )
        }
        if (job.state == DownloadTaskState.RUNNING && currentJobId == job.id) {
            DownloadCenter.setRunning(true, text)
            if (foregrounded) postProgressNotification(text, progress, force = force)
        }
    }

    private fun markPaused(job: Job, total: Int) {
        job.state = DownloadTaskState.PAUSED
        job.pauseRequested = false
        val text = if (job.requests == null) "已暂停（恢复后将重新统计目录）"
        else "已暂停：继续后从第 ${job.index + 1}/${job.requests!!.size} 本重新开始（已完成的保留）"
        DownloadCenter.updateTask(job.id) {
            it.copy(state = DownloadTaskState.PAUSED, detail = text, progress = -1, doneCount = job.index, totalCount = job.requests?.size ?: total.takeIf { t -> t > 0 } ?: it.totalCount, savedCount = job.saved, failedCount = job.failed)
        }
        if (currentJobId == job.id) DownloadCenter.setRunning(false, text)
        updateServiceNotification(force = true)
    }

    private fun completeJob(job: Job, message: String) {
        val failed = job.failed > 0 && job.saved == 0
        job.state = if (failed) DownloadTaskState.FAILED else DownloadTaskState.COMPLETED
        DownloadCenter.updateTask(job.id) {
            it.copy(
                state = job.state,
                detail = message,
                message = message,
                progress = if (failed) it.progress else 100,
                doneCount = job.index,
                totalCount = job.totalCount,
                savedCount = job.saved,
                failedCount = job.failed,
                error = job.firstError ?: if (failed) message else null,
            )
        }
        lastFinalText = message
        DownloadCenter.setRunning(false, message)
        updateServiceNotification(force = true)
    }

    private fun failJob(job: Job, error: String) {
        job.state = DownloadTaskState.FAILED
        val text = "下载失败：$error"
        DownloadCenter.updateTask(job.id) {
            it.copy(state = DownloadTaskState.FAILED, detail = text, message = text, error = error, doneCount = job.index, totalCount = job.totalCount, savedCount = job.saved, failedCount = job.failed)
        }
        lastFinalText = text
        DownloadCenter.setRunning(false, text)
        updateServiceNotification(force = true)
    }

    // ---------------- 通知 ----------------

    private fun enterForeground(notification: Notification) {
        try {
            startForeground(NOTIFICATION_ID, notification)
            foregrounded = true
        } catch (_: Throwable) {
        }
    }

    /** 根据当前任务状态刷新前台通知（状态变化用 force=true 立即显示）。 */
    private fun updateServiceNotification(force: Boolean = false, pausedCount: Int = -1) {
        if (!foregrounded) return
        val runningJob = jobs.firstOrNull { it.state == DownloadTaskState.RUNNING }
        if (runningJob != null) {
            val task = DownloadCenter.task(runningJob.id)
            val text = task?.detail?.takeIf { it.isNotBlank() } ?: "正在下载：${runningJob.label}"
            val pct = task?.progress ?: -1
            postProgressNotification(text, pct, force = force || pausedCount < 0)
            return
        }
        val paused = if (pausedCount >= 0) pausedCount else jobs.count { it.state == DownloadTaskState.PAUSED }
        if (paused > 0) {
            postProgressNotification("已暂停 $paused 个任务，打开萤页下载管理可继续或取消", -1, force = true)
            return
        }
        val waiting = jobs.firstOrNull { it.state == DownloadTaskState.WAITING }
        if (waiting != null) {
            postProgressNotification("等待下载：${waiting.label}", -1, force = true)
        } else {
            DownloadCenter.setRunning(false, "")
        }
    }

    /** 节流进度通知：最多约每 500ms 一次；到达 100% 或状态变化时立即刷新。 */
    private fun postProgressNotification(text: String, percent: Int, force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && percent in 1..99 && now - lastNotifyAt < 500L) return
        lastNotifyAt = now
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, buildNotification(text, percent, ongoing = true))
        }
    }

    private fun postFinalNotification(text: String) {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("萤页 · 后台下载结束")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setOngoing(false)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(contentIntent())
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build()
            nm?.notify(NOTIFICATION_ID, notification)
        }
        try {
            stopForeground(STOP_FOREGROUND_DETACH)
        } catch (_: Throwable) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        }
        foregrounded = false
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun buildNotification(text: String, percent: Int, ongoing: Boolean): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("萤页 · 后台下载")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent())
            // 关键：Android 12+ 前台服务通知默认允许系统延迟约 10 秒展示；IMMEDIATE 让其立即出现
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (percent in 0..100) builder.setProgress(100, percent, false) else builder.setProgress(0, 0, true)
        return builder.build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "后台下载", NotificationManager.IMPORTANCE_LOW).apply {
                description = "显示萤页后台下载进度、暂停状态与完成通知"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_START = "com.yingye.comics.action.START_DOWNLOAD"
        private const val ACTION_PAUSE = "com.yingye.comics.action.PAUSE_DOWNLOAD"
        private const val ACTION_RESUME = "com.yingye.comics.action.RESUME_DOWNLOAD"
        private const val ACTION_CANCEL = "com.yingye.comics.action.CANCEL_DOWNLOAD"
        private const val CHANNEL_ID = "manxia_downloads"
        const val NOTIFICATION_ID = 4201
        private const val EXTRA_KIND = "kind"
        private const val KIND_COMICS = "comics"
        private const val KIND_DIRECTORY = "directory"
        private const val KIND_MIXED = "mixed"
        private const val EXTRA_REQUESTS_JSON = "requests"
        private const val EXTRA_FOLDERS_JSON = "folders"
        private const val EXTRA_DIRECTORY_ID = "directory_id"
        private const val EXTRA_SUB_PATH = "sub_path"
        private const val EXTRA_LABEL = "label"
        private const val EXTRA_TASK_ID = "task_id"

        private fun startFgs(context: Context, intent: Intent) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** 把一批漫画/收藏/已选漫画交给后台服务下载。 */
        fun startComics(context: Context, requests: List<DownloadRequest>, label: String = "漫画") {
            val arr = JSONArray()
            for (r in requests) {
                arr.put(
                    JSONObject()
                        .put("comic", comicToJson(r.comic))
                        .put("parentPath", r.parentPath)
                        .put("sourceFolder", r.sourceFolder ?: "")
                )
            }
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_KIND, KIND_COMICS)
                .putExtra(EXTRA_REQUESTS_JSON, arr.toString())
                .putExtra(EXTRA_LABEL, label)
            startFgs(context, intent)
        }

        /** 混合批量任务：所选漫画 + 所选目录（目录递归其全部后代）；后台服务统一统计与下载。 */
        fun startMixed(context: Context, comics: List<DownloadRequest>, folders: List<Pair<LibraryDirectory, String>>, label: String = "所选内容") {
            val arr = JSONArray()
            for (r in comics) {
                arr.put(
                    JSONObject()
                        .put("comic", comicToJson(r.comic))
                        .put("parentPath", r.parentPath)
                        .put("sourceFolder", r.sourceFolder ?: "")
                )
            }
            val foldersArr = JSONArray()
            for ((dir, path) in folders) {
                val norm = path.trim('/')
                val folderLabel = if (norm.isEmpty()) dir.name else "${dir.name} / ${norm.substringAfterLast('/')}"
                foldersArr.put(JSONObject().put("directoryId", dir.id).put("subPath", norm).put("label", folderLabel))
            }
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_KIND, KIND_MIXED)
                .putExtra(EXTRA_REQUESTS_JSON, arr.toString())
                .putExtra(EXTRA_FOLDERS_JSON, foldersArr.toString())
                .putExtra(EXTRA_LABEL, label)
            startFgs(context, intent)
        }

        /** 长按目录/整个目录下载：交给后台服务统计该目录（含后代）并逐本下载。 */
        fun startDirectory(context: Context, directory: LibraryDirectory, subPath: String, label: String) {
            val intent = Intent(context, DownloadService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_KIND, KIND_DIRECTORY)
                .putExtra(EXTRA_DIRECTORY_ID, directory.id)
                .putExtra(EXTRA_SUB_PATH, subPath)
                .putExtra(EXTRA_LABEL, label)
            startFgs(context, intent)
        }

        /** 下载管理页：暂停运行中/等待中的任务（中断当前文件并清理半成品，已完成文件保留）。 */
        fun pause(context: Context, taskId: Long) {
            val intent = Intent(context, DownloadService::class.java).setAction(ACTION_PAUSE).putExtra(EXTRA_TASK_ID, taskId)
            runCatching { context.startService(intent) }
        }

        /** 下载管理页：继续已暂停任务（从暂停时所在文件重新下载）。 */
        fun resume(context: Context, taskId: Long) {
            val intent = Intent(context, DownloadService::class.java).setAction(ACTION_RESUME).putExtra(EXTRA_TASK_ID, taskId)
            runCatching { startFgs(context, intent) }
        }

        /** 下载管理页：取消任务（运行中的中断当前文件并清理半成品；已完成文件保留在“已下载”）。 */
        fun cancel(context: Context, taskId: Long) {
            val intent = Intent(context, DownloadService::class.java).setAction(ACTION_CANCEL).putExtra(EXTRA_TASK_ID, taskId)
            runCatching { context.startService(intent) }
        }

        private fun parseRequests(json: String): List<DownloadRequest> {
            val arr = JSONArray(json)
            val out = ArrayList<DownloadRequest>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val comic = comicFromJson(o.getJSONObject("comic"))
                out.add(
                    DownloadRequest(
                        comic = comic,
                        parentPath = o.optString("parentPath"),
                        sourceFolder = o.optString("sourceFolder").takeIf { it.isNotEmpty() },
                    )
                )
            }
            return out
        }
    }
}
