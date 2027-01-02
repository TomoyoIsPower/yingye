package com.yingye.comics.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.AnimatedImageDrawable
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.yingye.comics.data.ArchiveEntry
import com.yingye.comics.data.ArchiveSource
import com.yingye.comics.data.AutoTurnMode
import com.yingye.comics.data.AutoTurnPrefs
import com.yingye.comics.data.AutoTurnStore
import com.yingye.comics.data.AutoTurnTemplate
import com.yingye.comics.data.COMIC_KIND_LOOSE
import com.yingye.comics.data.ComicNames
import com.yingye.comics.data.ComicRef
import com.yingye.comics.data.LibraryRepository
import com.yingye.comics.data.PageDecoder
import com.yingye.comics.data.PageImage
import com.yingye.comics.data.PageLayoutMode
import com.yingye.comics.data.PageTransition
import com.yingye.comics.data.PageTurnMode
import com.yingye.comics.data.ReaderSettings
import com.yingye.comics.data.ReaderSettingsStore
import com.yingye.comics.data.SmbZipArchiveSource
import com.yingye.comics.ui.theme.ReaderBackground
import com.yingye.comics.ui.theme.ReaderGreen
import com.yingye.comics.ui.theme.ReaderPaper
import com.yingye.comics.ui.theme.ReaderPaperInk
import com.yingye.comics.ui.theme.ReaderTrack
import com.yingye.comics.ui.theme.ReaderWarmBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * v0.5.0 阅读器：
 *  - 默认隐藏 UI、沉浸全屏（隐藏状态栏/导航栏）；
 *  - 四向点击翻页（默认开）：左/上=上一页，右/下=下一页，仅中心 1/3×1/3 显隐 UI；RTL 仅左右镜像；
 *  - 翻页方向：LTR / RTL / 上下 / BOTH（双向）——底栏左侧第一个按钮循环切换 左右→上下→双向；
 *    BOTH 模式下横滑、竖滑都能翻页，并记住上一次翻页方向；点击右/下沿该方向前进、左/上后退；
 *  - 右上第 4 个图标 = 原版页面模式按钮：点按展开子菜单（单页 / 双页带封面 / 双页 / 横向连续 / 纵向连续），
 *    主按钮图标随当前模式变化；连续模式为真实连续滚动的 LazyColumn/LazyRow 阅读；
 *  - 翻页过渡动画（无/滑动/淡入淡出/立方体/翻转/缩放）可在「翻页设置」里即时切换预览，也在设置页中可改；
 *  - SMB 归档异步打开 + 后台逐页缓存；动态 WebP 静默播放；缩略图条/绿色进度条/暖白工具栏保留。
 */
@Composable
fun ReaderScreen(comic: ComicRef, repo: LibraryRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val settingsStore = remember { ReaderSettingsStore(context.applicationContext) }
    var settings by remember { mutableStateOf(settingsStore.load()) }
    val updateSettings: (ReaderSettings) -> Unit = { ns ->
        settings = ns
        settingsStore.save(ns)
    }

    // 内置自动翻页：模板持久化、手动开关（默认每次进入阅读器关闭）；不依赖无障碍服务/外部连点器。
    val autoTurnStore = remember { AutoTurnStore(context.applicationContext) }
    val initialAutoPrefs = remember { autoTurnStore.load() }
    val initialAutoWorking = remember {
        initialAutoPrefs.templates.firstOrNull { it.id == initialAutoPrefs.selectedId } ?: initialAutoPrefs.templates.first()
    }
    var autoTemplates by remember { mutableStateOf(initialAutoPrefs.templates) }
    var autoWorking by remember { mutableStateOf(initialAutoWorking) }
    // true=当前模板名称符合自动命名规则，会随参数自动更新；false=用户手动改过名（或旧模板名不符合规则），保留用户名称不再自动改
    var autoNameAuto by remember { mutableStateOf(initialAutoWorking.name == initialAutoWorking.suggestedName()) }
    var autoTurnEnabled by remember(comic.id) { mutableStateOf(false) }
    val readerWindow = remember(context) { context.findActivity()?.window }
    val readerLifecycleOwner = remember(context) { context.findActivity() as? androidx.lifecycle.LifecycleOwner }
    var appResumed by remember { mutableStateOf(readerLifecycleOwner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true) }
    DisposableEffect(readerLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> appResumed = true
                Lifecycle.Event.ON_PAUSE -> appResumed = false
                else -> {}
            }
        }
        readerLifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { readerLifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    var archive by remember { mutableStateOf<ArchiveSource?>(null) }
    var pages by remember { mutableStateOf<List<ArchiveEntry>>(emptyList()) }
    var opening by remember { mutableStateOf(true) }
    var openError by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }
    var logicalPage by remember(comic.id) { mutableIntStateOf(0) }
    var chromeVisible by remember { mutableStateOf(false) }
    var showTurnSettings by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    /** 仅 BOTH 模式使用：当前激活的滑动手势轴。false=左右，true=上下（即“上一次翻页方向”）。 */
    var bothVertical by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val background: Color = if (settings.warmPaperBackground) ReaderWarmBackground else ReaderBackground
    val foreground: Color = if (settings.warmPaperBackground) ReaderPaperInk else Color.White

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            view.keepScreenOn = false
            controller?.show(WindowInsetsCompat.Type.systemBars())
            controller?.isAppearanceLightStatusBars = prevStatus ?: false
            controller?.isAppearanceLightNavigationBars = prevNav ?: false
        }
    }

    LaunchedEffect(comic.id, retryTick) {
        opening = true
        openError = null
        pages = emptyList()
        val result = runCatching {
            val a = repo.openArchive(comic)
            try {
                a.pages().also { archive = a }
            } catch (t: Throwable) {
                runCatching { a.close() }
                throw t
            }
        }
        result.onSuccess { list ->
            pages = list
            logicalPage = repo.getProgress(comic.id).coerceIn(0, (list.size - 1).coerceAtLeast(0))
        }.onFailure { e ->
            archive = null
            openError = e.message ?: e.javaClass.simpleName
        }
        opening = false
    }

    DisposableEffect(Unit) {
        onDispose {
            // 缩略图条/页面解码可能在 IO 线程仍在进行原生解压：不要在组合销毁时阻塞主线程等待，
            // 也不要在解压中途直接关闭；归档源内部会串行化 close 与正在进行的原生读取。
            val toClose = archive
            if (toClose != null) {
                Thread({ runCatching { toClose.close() } }, "reader-archive-close").apply {
                    isDaemon = true
                    start()
                }
            }
        }
    }

    // 切回/切入其它方向时，重置双向模式的“上次翻页方向”为左右
    LaunchedEffect(settings.pageTurnMode) {
        bothVertical = false
    }

    // SMB：首屏可见后，后台逐页拉取并写入磁盘缓存（离开阅读器即取消；已缓存页面保留，受缓存上限治理）
    LaunchedEffect(archive) {
        val remote = archive as? SmbZipArchiveSource ?: return@LaunchedEffect
        val list = pages
        val startAt = logicalPage.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        withContext(Dispatchers.IO) {
            // 从当前页开始向后预取（不再从第 0 页重复拉取已经翻过的页面，减少与当前页读取争用同一 SMB 连接）
            for (i in startAt until list.size) {
                ensureActive()
                val entry = list[i]
                if (!remote.isCached(entry)) {
                    runCatching { remote.ensureCached(entry) }
                }
            }
        }
    }

    if (archive == null || pages.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(background).statusBarsPadding().navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                if (opening) {
                    CircularProgressIndicator(color = ReaderGreen, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(18.dp))
                    Text("正在打开《${comic.title}》…", color = foreground, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            comic.kind == COMIC_KIND_LOOSE && comic.isSmb -> "正在读取远程散图目录，马上显示第一页…"
                            comic.kind == COMIC_KIND_LOOSE -> "正在准备散图目录，马上显示第一页…"
                            comic.isSmb && ComicNames.isZipArchiveName(comic.remotePath.orEmpty()) -> "正在读取远程 ZIP 目录索引，马上显示第一页…"
                            comic.isSmb -> "正在读取远程压缩包索引，马上显示第一页…"
                            else -> "正在准备本地漫画…"
                        },
                        color = foreground.copy(alpha = 0.66f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = foreground.copy(alpha = 0.65f), modifier = Modifier.size(52.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("无法打开这本漫画", color = foreground, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        openError ?: if (comic.kind == COMIC_KIND_LOOSE) "散图目录可能已被移动、删除，或其中没有可读的图片。" else "压缩包可能已被移动、删除或格式不受支持。",
                        color = foreground.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row {
                        TextButton(onClick = onBack) { Text("返回", color = foreground) }
                        Spacer(Modifier.width(10.dp))
                        Button(onClick = { retryTick++ }) { Text("重试") }
                    }
                }
            }
        }
        return
    }

    val loadedArchive: ArchiveSource = archive ?: return
    val pageCount = pages.size
    val layoutMode = settings.layoutMode

    fun persistAuto(templates: List<AutoTurnTemplate>, selectedId: String) {
        autoTemplates = templates
        runCatching { autoTurnStore.save(AutoTurnPrefs(templates, selectedId)) }
    }

    // 修改当前模板参数：实时调整列表中该模板的参数；若名称仍遵循自动命名规则则同时按新参数更新名称。
    fun updateAutoWorking(updated: AutoTurnTemplate) {
        val withName = if (autoNameAuto) updated.copy(name = updated.suggestedName()) else updated
        autoWorking = withName
        val updatedList = autoTemplates.map { if (it.id == withName.id) withName else it }
        persistAuto(updatedList, withName.id)
    }

    // 用户手动改模板名称：立即标记为自定义名称，之后修改参数不再自动改名，沿用用户输入的名称。
    fun renameAutoWorking(rawName: String) {
        autoNameAuto = false
        val renamed = autoWorking.copy(name = rawName.take(40))
        autoWorking = renamed
        val updatedList = autoTemplates.map { if (it.id == renamed.id) renamed else it }
        persistAuto(updatedList, renamed.id)
    }

    fun selectAutoTemplate(t: AutoTurnTemplate) {
        autoWorking = t
        autoNameAuto = t.name == t.suggestedName()
        persistAuto(autoTemplates, t.id)
    }

    // 新增模板：复制当前参数创建一个新 id 的模板，自动按规则命名并立即选中、持久化。
    fun addAutoTemplate() {
        val created = autoWorking.copy(id = UUID.randomUUID().toString(), name = autoWorking.suggestedName()).sanitized()
        autoNameAuto = true
        autoWorking = created
        persistAuto(autoTemplates + created, created.id)
        Toast.makeText(context, "已新增模板「${created.name}」", Toast.LENGTH_SHORT).show()
    }

    // 保存：用当前设置覆盖当前模板（删除旧模板，保存为新模板），手动自定义名称保持不变。
    fun saveAutoTemplate() {
        val nm = autoWorking.name.trim()
        if (nm.isEmpty()) {
            Toast.makeText(context, "请输入模板名称", Toast.LENGTH_SHORT).show()
            return
        }
        val oldId = autoWorking.id
        val saved = autoWorking.copy(id = UUID.randomUUID().toString(), name = nm).sanitized()
        val updated = autoTemplates.filterNot { it.id == oldId } + saved
        persistAuto(updated, saved.id)
        autoWorking = saved
        autoNameAuto = saved.name == saved.suggestedName()
        Toast.makeText(context, "已保存模板「${saved.name}」", Toast.LENGTH_SHORT).show()
    }

    fun deleteAutoTemplate(t: AutoTurnTemplate) {
        if (autoTemplates.size <= 1) {
            Toast.makeText(context, "至少保留一个模板", Toast.LENGTH_SHORT).show()
            return
        }
        val remaining = autoTemplates.filterNot { it.id == t.id }
        val next = remaining.first()
        persistAuto(remaining, next.id)
        autoWorking = next
        autoNameAuto = next.name == next.suggestedName()
        Toast.makeText(context, "已删除模板「${t.name}」", Toast.LENGTH_SHORT).show()
    }

    // 点击模式依赖四向点击翻页：开启后若该选项关闭则自动打开（否则合成的点击只会切换工具栏而不会翻页）
    LaunchedEffect(autoTurnEnabled, autoWorking.mode, settings.tapToTurnEnabled) {
        if (autoTurnEnabled && autoWorking.mode == AutoTurnMode.CLICK && !settings.tapToTurnEnabled) {
            updateSettings(settings.copy(tapToTurnEnabled = true))
            Toast.makeText(context, "已自动开启四向点击翻页以支持点击模式自动翻页", Toast.LENGTH_SHORT).show()
        }
    }

    val autoTurnRunning = autoTurnEnabled && appResumed && !chromeVisible && !showTurnSettings &&
        archive != null && pages.isNotEmpty()
    // 自动点击翻页期间（仅点击模式且循环实际运行中）禁用双击放大判定：
    // 否则点击间隔较小时，两次翻页自动点击会被 detectTapGestures 识别为双击而触发缩放。
    // 暂停（唤出工具栏/打开设置/切后台）或停止自动翻页后该值为 false，手动双击缩放恢复正常。
    val autoClickTurning = autoTurnRunning && autoWorking.mode == AutoTurnMode.CLICK
    // 连续滑动（尤其间隔 0ms）时合成触摸持续占用阅读器的手势通道，真实手指点击很容易与合成事件冲突而无法唤出工具栏。
    // 因此在自动翻页运行且工具栏隐藏期间，在 DecorView 上临时挂一层透明拦截 View：真实触摸优先命中它并立即
    // 唤出工具栏（chromeVisible=true -> autoTurnRunning=false，自动翻页循环暂停并补发 ACTION_CANCEL）；
    // 合成手势是直接 view.dispatchTouchEvent 给阅读器 ComposeView 的，不经过 DecorView 子 View 分发，故不受拦截影响。
    DisposableEffect(autoTurnRunning, readerWindow) {
        val decor = if (autoTurnRunning) readerWindow?.decorView as? ViewGroup else null
        if (decor == null) {
            onDispose { }
        } else {
            val touchInterceptor = object : View(decor.context) {
                override fun onTouchEvent(event: MotionEvent): Boolean {
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                        chromeVisible = true
                    }
                    return true
                }
            }
            touchInterceptor.isClickable = true
            touchInterceptor.elevation = 10_000f
            decor.addView(
                touchInterceptor,
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
            )
            onDispose {
                (touchInterceptor.parent as? ViewGroup)?.removeView(touchInterceptor)
            }
        }
    }
    // 内置自动翻页循环：综合手势由合成 MotionEvent 派发到阅读器自身 View（不经过系统无障碍），
    // 显示工具栏/打开设置/切后台/离开阅读器时随 LaunchedEffect 取消自动暂停；滑动中取消会发送 ACTION_CANCEL 防止手势卡住。
    LaunchedEffect(autoTurnRunning, autoWorking, settings.pageTurnMode, settings.layoutMode, bothVertical) {
        if (!autoTurnRunning) return@LaunchedEffect
        while (isActive) {
            val tpl = autoWorking
            if (tpl.mode == AutoTurnMode.CLICK) {
                delay(tpl.clickIntervalMs.toLong())
                if (!isActive) break
                var waited = 0
                while (isActive && (view.width <= 0 || view.height <= 0) && waited < 2000) {
                    delay(50)
                    waited += 50
                }
                if (!isActive) break
                if (view.width <= 0 || view.height <= 0) continue
                val effVertical = settings.layoutMode == PageLayoutMode.CONTINUOUS_VERTICAL ||
                    settings.pageTurnMode == PageTurnMode.VERTICAL ||
                    (settings.pageTurnMode == PageTurnMode.BOTH && !settings.layoutMode.isContinuous && bothVertical)
                val rtl = settings.pageTurnMode == PageTurnMode.RTL && !effVertical
                val fx = when {
                    effVertical -> 0.5f
                    rtl -> 0.15f
                    else -> 0.85f
                }
                val fy = if (effVertical) 0.85f else 0.5f
                dispatchSyntheticTap(view, view.width * fx, view.height * fy)
            } else {
                delay(tpl.swipeIntervalMs.toLong())
                if (!isActive) break
                var waited = 0
                while (isActive && (view.width <= 0 || view.height <= 0) && waited < 2000) {
                    delay(50)
                    waited += 50
                }
                if (!isActive) break
                if (view.width <= 0 || view.height <= 0) continue
                val w = view.width.toFloat()
                val h = view.height.toFloat()
                dispatchSyntheticSwipe(
                    view = view,
                    x0 = w * tpl.swipeStartXPercent / 100f,
                    y0 = h * tpl.swipeStartYPercent / 100f,
                    x1 = w * tpl.swipeEndXPercent / 100f,
                    y1 = h * tpl.swipeEndYPercent / 100f,
                    durationMs = tpl.swipeDurationMs,
                )
            }
        }
    }

    fun cycleDirection() {
        val next = when (settings.pageTurnMode) {
            PageTurnMode.LTR, PageTurnMode.RTL -> PageTurnMode.VERTICAL
            PageTurnMode.VERTICAL -> PageTurnMode.BOTH
            PageTurnMode.BOTH -> PageTurnMode.LTR
        }
        updateSettings(settings.copy(pageTurnMode = next))
    }

    fun selectLayoutMode(mode: PageLayoutMode) {
        bothVertical = false
        updateSettings(settings.copy(layoutMode = mode))
    }

    Box(modifier = Modifier.fillMaxSize()) {
    if (layoutMode.isContinuous) {
        // 连续滚动阅读（横向 / 纵向）：真实 LazyRow / LazyColumn；共用同一套阅读工具栏
        key(layoutMode) {
            ContinuousReader(
                archive = loadedArchive,
                pages = pages,
                bookKey = comic.id,
                title = comic.title,
                settings = settings,
                onUpdateSettings = updateSettings,
                chromeVisible = chromeVisible,
                onChromeVisibleChange = { chromeVisible = it },
                onBack = onBack,
                onOpenSettings = { showTurnSettings = true },
                onCycleDirection = { cycleDirection() },
                onSelectLayout = { selectLayoutMode(it) },
                autoTurnEnabled = autoTurnEnabled,
                onToggleAutoTurn = {
                    if (autoTurnEnabled) {
                        autoTurnEnabled = false
                    } else {
                        autoTurnEnabled = true
                        chromeVisible = false
                    }
                },
                initialPage = logicalPage.coerceIn(0, pageCount - 1),
                onSaveProgress = { p -> logicalPage = p; repo.saveProgress(comic.id, p, pageCount) },
                background = background,
                foreground = foreground,
            )
        }
    } else {
        val effectiveVertical = settings.pageTurnMode == PageTurnMode.VERTICAL ||
            (settings.pageTurnMode == PageTurnMode.BOTH && bothVertical)
        val coverMode = layoutMode == PageLayoutMode.DOUBLE_COVER
        // 双页/双页带封面是“排版方式”，与翻页运动轴无关：即使上下滑动或纵向 Pager，也始终按 spread 并排显示两页
        val spreadMode = layoutMode.isSpread
        val spreadCount = if (spreadMode) {
            if (coverMode) 1 + pageCount / 2 else (pageCount + 1) / 2
        } else {
            pageCount
        }.coerceAtLeast(1)

        // 双向模式换轴时重建独立的 Pager/PagerState；跨轴手势由本作用域自管理跟手 overlay，完成后再提交新轴/目标页。
        key(spreadMode, coverMode, effectiveVertical) {
            val initialSpread = (if (spreadMode) spreadOfPage(logicalPage, layoutMode) else logicalPage)
                .coerceIn(0, (spreadCount - 1).coerceAtLeast(0))
            val pagerState = rememberPagerState(initialPage = initialSpread, pageCount = { spreadCount })
            // 双向模式跨轴跟手状态：拖动/回弹/补完动画期间绘制当前页与目标页的实时过渡
            var crossAxisState by remember { mutableStateOf<CrossAxisTurnState?>(null) }
            var crossAxisRelease by remember { mutableStateOf<CrossAxisRelease?>(null) }
            val currentSpread = pagerState.currentPage
            var scrubPage by remember { mutableFloatStateOf(logicalPage.toFloat()) }

            LaunchedEffect(currentSpread, spreadMode, layoutMode) {
                val lp = (if (spreadMode) logicalStartOfSpread(currentSpread, layoutMode) else currentSpread)
                    .coerceIn(0, pageCount - 1)
                logicalPage = lp
                scale = 1f
                offset = Offset.Zero
                repo.saveProgress(comic.id, lp, pageCount)
            }
            LaunchedEffect(logicalPage) { scrubPage = logicalPage.toFloat() }
            // 跨轴松手后的动画：从手指当前进度平滑补完到 ±1（翻页）或缓动回 0（未过阈值/取消），
            // 完成后才提交新轴与目标页；不调用快速的 animateScrollToPage，避免手感突变。
            LaunchedEffect(crossAxisRelease) {
                val release = crossAxisRelease ?: return@LaunchedEffect
                val remaining = abs(release.toProgress - release.fromProgress)
                val durationMs = (170 + (190f * remaining).roundToInt()).coerceIn(150, 380)
                val anim = Animatable(release.fromProgress)
                anim.animateTo(
                    targetValue = release.toProgress,
                    animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                ) {
                    crossAxisState = CrossAxisTurnState(
                        toVertical = release.toVertical,
                        progress = value,
                        targetSpread = release.targetSpread,
                        targetLogical = release.targetLogical,
                    )
                }
                if (release.commit) {
                    // 动画已进行到目标页完全就位：提交新轴与目标逻辑页，新 key 的 Pager 直接以目标页初始化
                    logicalPage = release.targetLogical
                    bothVertical = release.toVertical
                }
                crossAxisState = null
                crossAxisRelease = null
            }

            val pageLabel = if (spreadMode) {
                val ids = pagesOfSpread(currentSpread, pageCount, layoutMode)
                if (ids.size > 1) "${ids.min() + 1}–${ids.max() + 1} / $pageCount" else "${(ids.firstOrNull() ?: 0) + 1} / $pageCount"
            } else {
                "${currentSpread + 1} / $pageCount"
            }
            val fraction = if (pageCount > 1) (scrubPage / (pageCount - 1).toFloat()).coerceIn(0f, 1f) else 0f

            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(background)) {
                val viewport = IntSize(constraints.maxWidth, constraints.maxHeight)
                val targetEdge = remember(viewport) { computeTargetEdge(viewport) }
                val localDensity = LocalDensity.current
                val axisThresholdPx = remember(localDensity) { with(localDensity) { 64.dp.toPx() } }

                fun pageIndicesOfSpread(spread: Int): List<Int> =
                    if (spreadMode) pagesOfSpread(spread, pageCount, layoutMode) else listOf(spread)

                /**
                 * 点击「无（直接翻页）」前先把目标 spread 的全部页面解码进 PageDecoder 内存缓存。
                 * 这样 scrollToPage 之后新建的 ReaderPage 首帧就能同步命中 cachedPage，
                 * 不会先露出 Loading 的背景/黑帧；解码期间旧页保持可见，完成后才直接切换。
                 * 注意：只用于相邻点击翻页；滑块/缩略图远距离跳页绝不能用它阻塞切换。
                 */
                suspend fun preloadSpread(spread: Int) {
                    val entries = pageIndicesOfSpread(spread).mapNotNull { pages.getOrNull(it) }
                    if (entries.isEmpty()) return
                    if (entries.all { PageDecoder.cachedPage(comic.id, it.index, targetEdge) != null }) return
                    withContext(Dispatchers.IO) {
                        entries.forEach { entry ->
                            runCatching { PageDecoder.decode(loadedArchive, entry, comic.id, targetEdge) }
                            ensureActive()
                        }
                    }
                }

                val goToSpread: (Int) -> Unit = { delta ->
                    val target = (pagerState.currentPage + delta).coerceIn(0, spreadCount - 1)
                    if (target != pagerState.currentPage) {
                        scope.launch {
                            if (settings.pageTransition == PageTransition.NONE) {
                                // 「无（直接翻页）」：先等待目标页可绘制，再直接切换，避免瞬时跳到尚未解码的页面而闪黑屏
                                preloadSpread(target)
                                pagerState.scrollToPage(target)
                            } else {
                                pagerState.animateScrollToPage(target)
                            }
                        }
                    }
                }
                val jumpToPage: (Int) -> Unit = { pageIdx ->
                    val sp = (if (spreadMode) spreadOfPage(pageIdx, layoutMode) else pageIdx).coerceIn(0, spreadCount - 1)
                    if (sp != pagerState.currentPage) {
                        scope.launch {
                            // 进度条释放、缩略图/页码跳页：保持 1.0.0 的立即切换行为，直接改变 Pager 当前页，
                            // 不等待目标页异步解码完成（否则滑块已移动但页面会延迟 1–2 秒才切过去）。
                            // 目标页的加载/解码由新进入组合的 ReaderPage 自行异步完成。
                            pagerState.scrollToPage(sp)
                        }
                    }
                }

                // 空闲时后台预载前后相邻 spread（包括「无动画」模式下提前准备好下一页和上一页），
                // 使随后的点击瞬时切换/各类过渡都能直接命中已解码缓存；离开或换页时自动取消旧预载。
                LaunchedEffect(currentSpread, spreadCount, spreadMode, layoutMode, targetEdge, pageCount) {
                    delay(180)
                    val neighbors = listOf(currentSpread + 1, currentSpread - 1).filter { it in 0 until spreadCount }
                    if (neighbors.isEmpty()) return@LaunchedEffect
                    withContext(Dispatchers.IO) {
                        for (neighbor in neighbors) {
                            ensureActive()
                            val entries = pageIndicesOfSpread(neighbor).mapNotNull { pages.getOrNull(it) }
                            for (entry in entries) {
                                runCatching { PageDecoder.decode(loadedArchive, entry, comic.id, targetEdge) }
                                ensureActive()
                            }
                        }
                    }
                }

                val pageContent: @Composable (Int) -> Unit = { spread ->
                    val isCurrent = spread == pagerState.currentPage
                    val pageIndices = if (spreadMode) pagesOfSpread(spread, pageCount, layoutMode) else listOf(spread)
                    val spreadPages = pageIndices.mapNotNull { pages.getOrNull(it) }
                    val displayPages: List<ArchiveEntry> = if (spreadMode && settings.pageTurnMode == PageTurnMode.RTL && spreadPages.size > 1) spreadPages.reversed() else spreadPages
                    var pageSize by remember { mutableStateOf(IntSize.Zero) }
                    val pageScale = if (isCurrent) scale else 1f
                    val pageOffset = if (isCurrent) offset else Offset.Zero
                    val zoomed = isCurrent && scale > 1.001f

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { pageSize = it }
                            .pointerInput(isCurrent, settings.tapToTurnEnabled, settings.pageTurnMode, settings.pageTransition, spreadCount, spreadMode, autoClickTurning, targetEdge) {
                                if (!isCurrent) return@pointerInput
                                detectTapGestures(
                                    onTap = { position ->
                                        if (!settings.tapToTurnEnabled) {
                                            chromeVisible = !chromeVisible
                                        } else {
                                            val w = pageSize.width.toFloat().coerceAtLeast(1f)
                                            val h = pageSize.height.toFloat().coerceAtLeast(1f)
                                            val x = position.x
                                            val y = position.y
                                            val rtl = settings.pageTurnMode == PageTurnMode.RTL
                                            // 四向点击：左/上=上一页，右/下=下一页（RTL 左右镜像）；双向模式不分轴，右/下前进、左/上后退
                                            when {
                                                x < w / 3f -> goToSpread(if (rtl) 1 else -1)
                                                x > w * 2f / 3f -> goToSpread(if (rtl) -1 else 1)
                                                y < h / 3f -> goToSpread(-1)
                                                y > h * 2f / 3f -> goToSpread(1)
                                                else -> chromeVisible = !chromeVisible
                                            }
                                        }
                                    },
                                    onDoubleTap = if (autoClickTurning) {
                                        null
                                    } else {
                                        { _ ->
                                            if (scale > 1.01f) {
                                                scale = 1f
                                                offset = Offset.Zero
                                            } else {
                                                scale = 2.2f
                                                offset = Offset.Zero
                                            }
                                        }
                                    },
                                )
                            }
                            .pointerInput(isCurrent, settings.pageTurnMode, bothVertical, zoomed, spreadMode, layoutMode, pageCount, spreadCount, crossAxisRelease != null) {
                                // BOTH 模式：当前轴由 Pager 原生跟手处理；另一轴由这里自管理跟手 + 过渡动画。
                                if (!isCurrent || settings.pageTurnMode != PageTurnMode.BOTH || zoomed || crossAxisRelease != null) return@pointerInput
                                val targetAxisVertical = !bothVertical
                                val crossDimension = if (targetAxisVertical) {
                                    viewport.height.toFloat().coerceAtLeast(1f)
                                } else {
                                    viewport.width.toFloat().coerceAtLeast(1f)
                                }
                                var total = 0f

                                fun updateCrossDrag(delta: Float) {
                                    total += delta
                                    if (abs(total) < 1f) {
                                        crossAxisState = null
                                        return
                                    }
                                    // 手指上滑(total<0)/左滑(total<0) 为下一页(progress>0)；下滑/右滑为上一页
                                    val target = currentSpread + if (total < 0f) 1 else -1
                                    if (target !in 0 until spreadCount) {
                                        // 已在首/末页，不显示跨轴翻页预览（与 Pager 边界一致）
                                        crossAxisState = null
                                        return
                                    }
                                    val targetLogical = if (spreadMode) {
                                        logicalStartOfSpread(target, layoutMode).coerceIn(0, pageCount - 1)
                                    } else {
                                        target
                                    }
                                    val progress = (-total / crossDimension).coerceIn(-1f, 1f)
                                    crossAxisState = CrossAxisTurnState(
                                        toVertical = targetAxisVertical,
                                        progress = progress,
                                        targetSpread = target,
                                        targetLogical = targetLogical,
                                    )
                                }

                                fun finishCrossDrag(cancelled: Boolean) {
                                    val state = crossAxisState
                                    if (state == null) {
                                        crossAxisRelease = null
                                        return
                                    }
                                    val shouldCommit = !cancelled && abs(total) > axisThresholdPx && state.targetSpread != currentSpread
                                    val targetProgress = when {
                                        shouldCommit -> if (state.progress >= 0f) 1f else -1f
                                        else -> 0f
                                    }
                                    crossAxisRelease = CrossAxisRelease(
                                        toVertical = state.toVertical,
                                        fromProgress = state.progress,
                                        toProgress = targetProgress,
                                        targetSpread = state.targetSpread,
                                        targetLogical = state.targetLogical,
                                        commit = shouldCommit,
                                    )
                                }

                                if (!bothVertical) {
                                    detectVerticalDragGestures(
                                        onDragStart = { total = 0f; crossAxisState = null },
                                        onDragEnd = { finishCrossDrag(false) },
                                        onDragCancel = { finishCrossDrag(true) },
                                        onVerticalDrag = { _, dragAmount -> updateCrossDrag(dragAmount) },
                                    )
                                } else {
                                    detectHorizontalDragGestures(
                                        onDragStart = { total = 0f; crossAxisState = null },
                                        onDragEnd = { finishCrossDrag(false) },
                                        onDragCancel = { finishCrossDrag(true) },
                                        onHorizontalDrag = { _, dragAmount -> updateCrossDrag(dragAmount) },
                                    )
                                }
                            }
                            .pointerInput(zoomed) {
                                if (!zoomed) return@pointerInput
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                                    if (newScale <= 1.001f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        val maxX = (pageSize.width * (newScale - 1f)) / 2f
                                        val maxY = (pageSize.height * (newScale - 1f)) / 2f
                                        offset = Offset(
                                            (offset.x + pan.x).coerceIn(-maxX, maxX),
                                            (offset.y + pan.y).coerceIn(-maxY, maxY),
                                        )
                                        scale = newScale
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val pageTransition = settings.pageTransition
                        Row(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = pageScale
                                scaleY = pageScale
                                translationX = pageOffset.x
                                translationY = pageOffset.y
                            }.graphicsLayer {
                                if (isCurrent && pageTransition != PageTransition.NONE && pageTransition != PageTransition.SLIDE) {
                                    val signed = pagerState.currentPage - spread + pagerState.currentPageOffsetFraction
                                    val off = abs(signed).coerceIn(0f, 1f)
                                    when (pageTransition) {
                                        PageTransition.FADE -> {
                                            alpha = (1f - off * 0.92f).coerceIn(0f, 1f)
                                            val s = 1f - off * 0.08f
                                            scaleX = s
                                            scaleY = s
                                        }

                                        PageTransition.CUBE -> {
                                            val dir = if (signed >= 0f) 1f else -1f
                                            cameraDistance = 14f * localDensity.density
                                            alpha = (1f - off * 0.25f).coerceIn(0f, 1f)
                                            if (effectiveVertical) {
                                                rotationX = 78f * off * dir
                                                transformOrigin = TransformOrigin(0.5f, if (dir > 0f) 0f else 1f)
                                            } else {
                                                rotationY = 78f * off * dir
                                                transformOrigin = TransformOrigin(if (dir > 0f) 1f else 0f, 0.5f)
                                            }
                                        }

                                        PageTransition.FLIP -> {
                                            val dir = if (signed >= 0f) 1f else -1f
                                            cameraDistance = 16f * localDensity.density
                                            alpha = (1f - off * 0.45f).coerceAtLeast(0.25f)
                                            if (effectiveVertical) rotationX = 105f * off * dir else rotationY = 105f * off * dir
                                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        }

                                        PageTransition.ZOOM -> {
                                            val s = 1f - off * 0.25f
                                            scaleX = s
                                            scaleY = s
                                            alpha = (1f - off * 0.65f).coerceAtLeast(0f)
                                        }

                                        else -> {}
                                    }
                                }
                            },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (spreadMode) {
                                val rtl = settings.pageTurnMode == PageTurnMode.RTL
                                if (rtl && displayPages.size == 1) Spacer(Modifier.weight(1f).fillMaxHeight())
                                displayPages.forEach { entry ->
                                    ReaderPage(
                                        archive = loadedArchive,
                                        entry = entry,
                                        bookKey = comic.id,
                                        targetMaxEdge = targetEdge,
                                        isPlaying = isCurrent,
                                        fillScreen = settings.fillScreen,
                                        foreground = foreground,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                                if (displayPages.size == 1 && (!rtl || displayPages.isEmpty())) {
                                    // 单页 spread（如最后一页/封面单独显示）占一半宽度，保持与双页相同的页宽
                                    if (!rtl) Spacer(Modifier.weight(1f).fillMaxHeight())
                                }
                            } else {
                                spreadPages.forEach { entry ->
                                    ReaderPage(
                                        archive = loadedArchive,
                                        entry = entry,
                                        bookKey = comic.id,
                                        targetMaxEdge = targetEdge,
                                        isPlaying = isCurrent,
                                        fillScreen = settings.fillScreen,
                                        foreground = foreground,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }

                if (effectiveVertical) {
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = scale <= 1.001f,
                    ) { page -> pageContent(page) }
                } else {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = scale <= 1.001f,
                        reverseLayout = settings.pageTurnMode == PageTurnMode.RTL,
                    ) { page -> pageContent(page) }
                }

                // 双向模式跨轴跟手/补完动画层：手指拖动期间实时渲染当前页 + 目标页的过渡，绘制在 Pager 之上；
                // 无 pointerInput，不拦截底层 Pager 页面的手势事件。完成后才提交新轴与目标页。
                val crossTurn = crossAxisState
                if (crossTurn != null) {
                    val p = crossTurn.progress.coerceIn(-1f, 1f)
                    val absP = abs(p)
                    val targetSpread = crossTurn.targetSpread.coerceIn(0, spreadCount - 1)
                    val dim = if (crossTurn.toVertical) {
                        viewport.height.toFloat().coerceAtLeast(1f)
                    } else {
                        viewport.width.toFloat().coerceAtLeast(1f)
                    }
                    val slide = -p * dim
                    val direction = if (p >= 0f) 1f else -1f
                    val incomingSlide = slide + direction * dim
                    val crossTransition = settings.pageTransition
                    val densityValue = localDensity.density
                    Box(modifier = Modifier.fillMaxSize().background(background)) {
                        CrossAxisTurnPage(
                            signed = direction * (1f - absP),
                            translationPx = incomingSlide,
                            verticalAxis = crossTurn.toVertical,
                            transition = crossTransition,
                            density = densityValue,
                        ) {
                            ReaderSpreadContent(
                                spread = targetSpread,
                                pages = pages,
                                pageCount = pageCount,
                                spreadMode = spreadMode,
                                layoutMode = layoutMode,
                                pageTurnMode = settings.pageTurnMode,
                                archive = loadedArchive,
                                bookKey = comic.id,
                                targetEdge = targetEdge,
                                isPlaying = false,
                                fillScreen = settings.fillScreen,
                                foreground = foreground,
                                preferStaticPreview = true,
                            )
                        }
                        CrossAxisTurnPage(
                            signed = -p,
                            translationPx = slide,
                            verticalAxis = crossTurn.toVertical,
                            transition = crossTransition,
                            density = densityValue,
                        ) {
                            ReaderSpreadContent(
                                spread = currentSpread,
                                pages = pages,
                                pageCount = pageCount,
                                spreadMode = spreadMode,
                                layoutMode = layoutMode,
                                pageTurnMode = settings.pageTurnMode,
                                archive = loadedArchive,
                                bookKey = comic.id,
                                targetEdge = targetEdge,
                                isPlaying = false,
                                fillScreen = settings.fillScreen,
                                foreground = foreground,
                                preferStaticPreview = true,
                            )
                        }
                    }
                }

                ReaderControlsOverlay(
                    title = comic.title,
                    chromeVisible = chromeVisible,
                    onHideChrome = { chromeVisible = false },
                    settings = settings,
                    onUpdateSettings = updateSettings,
                    onOpenSettings = { showTurnSettings = true },
                    onBack = onBack,
                    pageLabel = pageLabel,
                    fraction = fraction,
                    onScrub = { f -> scrubPage = f * (pageCount - 1).coerceAtLeast(1) },
                    onScrubFinished = {
                        val target = scrubPage.roundToInt().coerceIn(0, pageCount - 1)
                        jumpToPage(target)
                    },
                    pages = pages,
                    archive = loadedArchive,
                    bookKey = comic.id,
                    logicalPage = logicalPage,
                    onJumpPage = { jumpToPage(it) },
                    onStep = { delta -> goToSpread(delta) },
                    onCycleDirection = { cycleDirection() },
                    onSelectLayout = { selectLayoutMode(it) },
                    autoTurnEnabled = autoTurnEnabled,
                    onToggleAutoTurn = {
                        if (autoTurnEnabled) {
                            autoTurnEnabled = false
                        } else {
                            autoTurnEnabled = true
                            chromeVisible = false
                        }
                    },
                )
            }
        }
    }
    }

    if (showTurnSettings) {
        TurnSettingsDialog(
            settings = settings,
            onChange = updateSettings,
            autoWorking = autoWorking,
            autoTemplates = autoTemplates,
            autoEnabled = autoTurnEnabled,
            onChangeAuto = { updateAutoWorking(it.sanitized()) },
            onRenameAuto = { renameAutoWorking(it) },
            onAddAutoTemplate = { addAutoTemplate() },
            onSelectAutoTemplate = { selectAutoTemplate(it) },
            onSaveAutoTemplate = { saveAutoTemplate() },
            onDeleteAutoTemplate = { deleteAutoTemplate(it) },
            onToggleAutoTurn = { enabled ->
                autoTurnEnabled = enabled
                if (enabled) chromeVisible = false
            },
            onDismiss = {
                showTurnSettings = false
                // 已开启自动翻页时收起工具栏并开始/继续；未开启时保持工具栏可见
                if (autoTurnEnabled) chromeVisible = false
            },
        )
    }
}

// ───────────────────────── 连续滚动阅读（横向 / 纵向） ─────────────────────────

@Composable
private fun ContinuousReader(
    archive: ArchiveSource,
    pages: List<ArchiveEntry>,
    bookKey: String,
    title: String,
    settings: ReaderSettings,
    onUpdateSettings: (ReaderSettings) -> Unit,
    chromeVisible: Boolean,
    onChromeVisibleChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleDirection: () -> Unit,
    onSelectLayout: (PageLayoutMode) -> Unit,
    autoTurnEnabled: Boolean,
    onToggleAutoTurn: () -> Unit,
    initialPage: Int,
    onSaveProgress: (Int) -> Unit,
    background: Color,
    foreground: Color,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val vertical = settings.layoutMode == PageLayoutMode.CONTINUOUS_VERTICAL
    val rtl = settings.pageTurnMode == PageTurnMode.RTL
    var ready by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(initialPage) }
    var scrubPage by remember { mutableFloatStateOf(initialPage.toFloat()) }

    LaunchedEffect(Unit) {
        runCatching { listState.scrollToItem(initialPage.coerceIn(0, pages.size - 1)) }
        ready = true
    }
    val firstVisible by remember { derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, pages.size - 1) } }
    LaunchedEffect(firstVisible, ready) {
        if (ready && firstVisible != currentPage) {
            currentPage = firstVisible
            onSaveProgress(firstVisible)
            scrubPage = firstVisible.toFloat()
        }
    }
    LaunchedEffect(currentPage) {
        if (abs(scrubPage - currentPage) > 0.01f && !listState.isScrollInProgress) scrubPage = currentPage.toFloat()
    }

    fun jumpToPage(idx: Int) {
        val target = idx.coerceIn(0, pages.size - 1)
        scope.launch {
            listState.scrollToItem(target)
            currentPage = target
            onSaveProgress(target)
            scrubPage = target.toFloat()
        }
    }
    fun step(delta: Int) {
        val target = (listState.firstVisibleItemIndex + delta).coerceIn(0, pages.size - 1)
        scope.launch {
            listState.animateScrollToItem(target)
            currentPage = target
            onSaveProgress(target)
            scrubPage = target.toFloat()
        }
    }

    val fraction = if (pages.size > 1) (scrubPage / (pages.size - 1).toFloat()).coerceIn(0f, 1f) else 0f

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(background)) {
        val viewport = IntSize(constraints.maxWidth, constraints.maxHeight)
        val targetEdge = remember(viewport) { computeTargetEdge(viewport) }

        Box(
            modifier = Modifier.fillMaxSize().pointerInput(settings.tapToTurnEnabled, chromeVisible, pages.size, rtl, vertical) {
                detectTapGestures(onTap = { position ->
                    if (!settings.tapToTurnEnabled) {
                        onChromeVisibleChange(!chromeVisible)
                    } else {
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val x = position.x
                        val y = position.y
                        when {
                            x < w / 3f -> step(if (rtl) 1 else -1)
                            x > w * 2f / 3f -> step(if (rtl) -1 else 1)
                            y < h / 3f -> step(-1)
                            y > h * 2f / 3f -> step(1)
                            else -> onChromeVisibleChange(!chromeVisible)
                        }
                    }
                })
            },
        ) {
            if (vertical) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    itemsIndexed(pages, key = { idx, e -> "$idx:${e.name}" }) { idx, entry ->
                        ContinuousPage(
                            archive = archive,
                            entry = entry,
                            bookKey = bookKey,
                            targetMaxEdge = targetEdge,
                            fillScreen = settings.fillScreen,
                            foreground = foreground,
                            isPlaying = idx == firstVisible,
                            verticalList = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = rtl,
                ) {
                    itemsIndexed(pages, key = { idx, e -> "$idx:${e.name}" }) { idx, entry ->
                        ContinuousPage(
                            archive = archive,
                            entry = entry,
                            bookKey = bookKey,
                            targetMaxEdge = targetEdge,
                            fillScreen = settings.fillScreen,
                            foreground = foreground,
                            isPlaying = idx == firstVisible,
                            verticalList = false,
                            modifier = Modifier.fillParentMaxHeight(),
                        )
                    }
                }
            }
        }

        ReaderControlsOverlay(
            title = title,
            chromeVisible = chromeVisible,
            onHideChrome = { onChromeVisibleChange(false) },
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onOpenSettings = onOpenSettings,
            onBack = onBack,
            pageLabel = "${firstVisible + 1} / ${pages.size}",
            fraction = fraction,
            onScrub = { f -> scrubPage = f * (pages.size - 1).coerceAtLeast(1) },
            onScrubFinished = {
                val target = scrubPage.roundToInt().coerceIn(0, pages.size - 1)
                jumpToPage(target)
            },
            pages = pages,
            archive = archive,
            bookKey = bookKey,
            logicalPage = firstVisible,
            onJumpPage = { jumpToPage(it) },
            onStep = { delta -> step(delta) },
            onCycleDirection = onCycleDirection,
            onSelectLayout = onSelectLayout,
            autoTurnEnabled = autoTurnEnabled,
            onToggleAutoTurn = onToggleAutoTurn,
        )
    }
}

/** 连续滚动中的一页：解码后按图片真实宽高比占位（不裁切页面内容，除非用户选择了裁切填满）。 */
@Composable
private fun ContinuousPage(
    archive: ArchiveSource,
    entry: ArchiveEntry,
    bookKey: String,
    targetMaxEdge: Int,
    fillScreen: Boolean,
    foreground: Color,
    isPlaying: Boolean,
    verticalList: Boolean,
    modifier: Modifier = Modifier,
) {
    // 首帧优先同步命中仍然存在的静态页缓存：跨轴叠加层/换轴重建 Pager 时不再先显示一帧 Loading（黑屏闪烁）
    val cachedStill = remember(bookKey, entry.index, targetMaxEdge) {
        PageDecoder.cachedStill(bookKey, entry.index, targetMaxEdge)
    }
    val state by produceState<PageLoadState>(
        initialValue = cachedStill?.let { PageLoadState.Ready(it) } ?: PageLoadState.Loading,
        key1 = "$bookKey:${entry.index}",
        key2 = targetMaxEdge,
    ) {
        if (cachedStill != null) {
            value = PageLoadState.Ready(cachedStill)
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching { PageDecoder.decode(archive, entry, bookKey, targetMaxEdge) }
                .fold(
                    onSuccess = { PageLoadState.Ready(it) },
                    onFailure = { PageLoadState.Failed(it.message ?: "解码失败") },
                )
        }
    }
    when (val s = state) {
        is PageLoadState.Loading -> Box(
            modifier = modifier.then(if (verticalList) Modifier.height(460.dp) else Modifier.width(320.dp)),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ReaderGreen, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
        }

        is PageLoadState.Failed -> Box(
            modifier = modifier.then(if (verticalList) Modifier.height(300.dp) else Modifier.width(240.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = foreground.copy(alpha = 0.65f), modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("这一页无法显示\n${entry.name}", color = foreground.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }

        is PageLoadState.Ready -> when (val image = s.image) {
            is PageImage.Still -> {
                val aspect = (image.bitmap.width.toFloat() / image.bitmap.height.coerceAtLeast(1)).coerceIn(0.2f, 5f)
                val box = if (verticalList) Modifier.aspectRatio(aspect) else Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = true)
                Image(
                    bitmap = image.bitmap.asImageBitmap(),
                    contentDescription = "漫画第 ${entry.index + 1} 页",
                    contentScale = if (fillScreen) ContentScale.Crop else ContentScale.Fit,
                    modifier = modifier.then(box),
                )
            }

            is PageImage.Animated -> {
                val aspect = if (image.drawable.intrinsicWidth > 0 && image.drawable.intrinsicHeight > 0) {
                    (image.drawable.intrinsicWidth.toFloat() / image.drawable.intrinsicHeight).coerceIn(0.2f, 5f)
                } else {
                    0.72f
                }
                val box = if (verticalList) Modifier.aspectRatio(aspect) else Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = true)
                Box(modifier = modifier.then(box)) {
                    AnimatedPage(drawable = image.drawable, isPlaying = isPlaying, fillScreen = fillScreen, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

// ───────────────────────── 共享阅读工具栏（顶栏 / 右侧圆钮+页面模式子菜单 / 底栏） ─────────────────────────

@Composable
private fun BoxScope.ReaderControlsOverlay(
    title: String,
    chromeVisible: Boolean,
    onHideChrome: () -> Unit,
    settings: ReaderSettings,
    onUpdateSettings: (ReaderSettings) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    pageLabel: String,
    fraction: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    pages: List<ArchiveEntry>,
    archive: ArchiveSource,
    bookKey: String,
    logicalPage: Int,
    onJumpPage: (Int) -> Unit,
    onStep: (Int) -> Unit,
    onCycleDirection: () -> Unit,
    onSelectLayout: (PageLayoutMode) -> Unit,
    autoTurnEnabled: Boolean,
    onToggleAutoTurn: () -> Unit,
) {
    var showTopMenu by remember { mutableStateOf(false) }
    var showPageModes by remember { mutableStateOf(false) }
    val thumbState = rememberLazyListState()
    LaunchedEffect(chromeVisible) { if (!chromeVisible) showPageModes = false }
    LaunchedEffect(logicalPage, chromeVisible) {
        if (chromeVisible) runCatching { thumbState.scrollToItem((logicalPage - 1).coerceAtLeast(0)) }
    }

    // ── 顶部暖白圆角工具栏（返回 / 书名 / ⋮）──
    AnimatedVisibility(
        visible = chromeVisible,
        enter = fadeIn() + slideInVertically { -it / 3 },
        exit = fadeOut() + slideOutVertically { -it / 3 },
        modifier = Modifier.align(Alignment.TopStart),
    ) {
        Box(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 10.dp, end = 10.dp, top = 6.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ReaderPaper,
                shadowElevation = 6.dp,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回目录", tint = ReaderPaperInk)
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ReaderPaperInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 52.dp),
                    )
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "更多选项", tint = ReaderPaperInk)
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }, containerColor = ReaderPaper) {
                            DropdownMenuItem(
                                text = { Text("翻页设置…", color = ReaderPaperInk) },
                                onClick = { showTopMenu = false; onOpenSettings() },
                            )
                            DropdownMenuItem(
                                text = { Text(if (settings.fillScreen) "切换为整页适应（Fit）" else "切换为裁切填满（Crop）", color = ReaderPaperInk) },
                                onClick = { showTopMenu = false; onUpdateSettings(settings.copy(fillScreen = !settings.fillScreen)) },
                            )
                            DropdownMenuItem(
                                text = { Text(if (settings.warmPaperBackground) "切换为深墨背景" else "切换为暖纸背景", color = ReaderPaperInk) },
                                onClick = { showTopMenu = false; onUpdateSettings(settings.copy(warmPaperBackground = !settings.warmPaperBackground)) },
                            )
                        }
                    }
                }
            }
        }
    }

    // ── 右侧竖排 4 个圆形按钮 ──
    AnimatedVisibility(
        visible = chromeVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopEnd),
    ) {
        Column(
            modifier = Modifier.statusBarsPadding().padding(end = 10.dp, top = 76.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RoundChromeButton(
                icon = Icons.Rounded.Palette,
                contentDescription = if (settings.warmPaperBackground) "切换为深墨背景" else "切换为暖纸背景",
                active = settings.warmPaperBackground,
                onClick = { onUpdateSettings(settings.copy(warmPaperBackground = !settings.warmPaperBackground)) },
            )
            RoundChromeButton(
                icon = Icons.Rounded.SwapHoriz,
                contentDescription = "翻页设置",
                active = false,
                onClick = onOpenSettings,
            )
            RoundChromeButton(
                icon = Icons.Rounded.CenterFocusStrong,
                contentDescription = if (settings.fillScreen) "切换为整页适应" else "切换为裁切填满",
                active = settings.fillScreen,
                onClick = { onUpdateSettings(settings.copy(fillScreen = !settings.fillScreen)) },
            )
            RoundChromeButton(
                icon = layoutModeIcon(settings.layoutMode),
                contentDescription = "页面模式：${settings.layoutMode.label}（点按展开页面模式菜单）",
                active = showPageModes || settings.layoutMode != PageLayoutMode.SINGLE,
                onClick = { showPageModes = !showPageModes },
            )
        }
    }

    // ── 第 4 个按钮展开的页面模式子菜单（对应原版 toolbar_submenu）──
    AnimatedVisibility(
        visible = chromeVisible && showPageModes,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopEnd),
    ) {
        Column(
            modifier = Modifier.statusBarsPadding().padding(end = 10.dp, top = 300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            PageLayoutMode.entries.forEach { mode ->
                LayoutModeMenuItem(mode = mode, selected = settings.layoutMode == mode) {
                    onSelectLayout(mode)
                    showPageModes = false
                }
            }
        }
    }

    // ── 底部暖白面板：工具卡片 + 进度条 + 缩略图条 ──
    AnimatedVisibility(
        visible = chromeVisible,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        Column(modifier = Modifier.fillMaxWidth().background(ReaderPaper).navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, shadowElevation = 2.dp) {
                    Row(modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)) {
                        DirectionCycleButton(settings.pageTurnMode, onCycleDirection)
                        SmallChromeButton(Icons.Rounded.Tune, "翻页设置") { onOpenSettings() }
                        SmallChromeButton(
                            icon = if (autoTurnEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (autoTurnEnabled) "停止自动翻页" else "自动翻页",
                            active = autoTurnEnabled,
                        ) { onToggleAutoTurn() }
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, shadowElevation = 2.dp) {
                    Row(modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "‹#",
                            style = MaterialTheme.typography.titleMedium,
                            color = ReaderPaperInk,
                            modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable { onStep(-1) }.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                        Text(
                            "#›",
                            style = MaterialTheme.typography.titleMedium,
                            color = ReaderPaperInk,
                            modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable { onStep(1) }.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                        IconButton(onClick = onHideChrome, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "收起工具", tint = ReaderPaperInk)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReaderProgressBar(
                    progress = fraction,
                    onScrub = onScrub,
                    onScrubFinished = onScrubFinished,
                    modifier = Modifier.weight(1f).height(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(pageLabel, style = MaterialTheme.typography.titleSmall, color = ReaderPaperInk)
            }
            LazyRow(
                state = thumbState,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(pages, key = { _, e -> "${e.index}:${e.name}" }) { idx, entry ->
                    PageThumbnail(
                        archive = archive,
                        entry = entry,
                        bookKey = bookKey,
                        index = idx,
                        isCurrent = idx == logicalPage,
                        onClick = { onJumpPage(idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectionCycleButton(mode: PageTurnMode, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(10.dp), color = Color.Transparent, modifier = Modifier.size(40.dp)) {
        Box(contentAlignment = Alignment.Center) {
            when (mode) {
                PageTurnMode.LTR, PageTurnMode.RTL -> Icon(Icons.Rounded.SwapHoriz, contentDescription = "翻页方向：左右（点按切换为上下）", tint = ReaderPaperInk, modifier = Modifier.size(22.dp))
                PageTurnMode.VERTICAL -> Icon(Icons.Rounded.SwapVert, contentDescription = "翻页方向：上下（点按切换为双向）", tint = ReaderPaperInk, modifier = Modifier.size(22.dp))
                PageTurnMode.BOTH -> Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = ReaderPaperInk, modifier = Modifier.size(22.dp).graphicsLayer { alpha = 0.9f })
                    Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = ReaderPaperInk, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun LayoutModeMenuItem(mode: PageLayoutMode, selected: Boolean, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick)) {
        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xF2FFF9EF), shadowElevation = 2.dp) {
            Text(
                mode.label,
                color = ReaderPaperInk,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(shape = CircleShape, color = if (selected) Color(0xFFFFE2B8) else ReaderPaper, shadowElevation = 4.dp, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(layoutModeIcon(mode), contentDescription = mode.label, tint = ReaderPaperInk, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun RoundChromeButton(icon: ImageVector, contentDescription: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) Color(0xFFFFE2B8) else ReaderPaper,
        shadowElevation = 4.dp,
        modifier = Modifier.size(46.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = ReaderPaperInk, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SmallChromeButton(icon: ImageVector, contentDescription: String, active: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) Color(0xFFFFE2B8) else Color.Transparent,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = ReaderPaperInk, modifier = Modifier.size(22.dp))
        }
    }
}

/** 细轨道 + 绿色圆形滑块的进度条（点击或拖动定位；位置用 0..1 表示）。 */
@Composable
private fun ReaderProgressBar(progress: Float, onScrub: (Float) -> Unit, onScrubFinished: () -> Unit, modifier: Modifier = Modifier) {
    var widthPx by remember { mutableIntStateOf(0) }
    Canvas(
        modifier = modifier
            .onSizeChanged { widthPx = it.width }
            .pointerInput(widthPx) {
                if (widthPx <= 0) return@pointerInput
                detectTapGestures { pos ->
                    onScrub((pos.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    onScrubFinished()
                }
            }
            .pointerInput(widthPx) {
                if (widthPx <= 0) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { pos -> onScrub((pos.x / widthPx.toFloat()).coerceIn(0f, 1f)) },
                    onDragEnd = { onScrubFinished() },
                    onDragCancel = { onScrubFinished() },
                    onHorizontalDrag = { change, _ ->
                        onScrub((change.position.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    },
                )
            },
    ) {
        val cy = size.height / 2f
        val inset = 7.dp.toPx()
        val startX = inset
        val endX = size.width - inset
        drawLine(ReaderTrack, Offset(startX, cy), Offset(endX, cy), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
        val x = startX + (endX - startX) * progress.coerceIn(0f, 1f)
        if (x > startX) drawLine(ReaderGreen, Offset(startX, cy), Offset(x, cy), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(ReaderGreen, radius = 7.dp.toPx(), center = Offset(x, cy))
    }
}

@Composable
private fun PageThumbnail(archive: ArchiveSource, entry: ArchiveEntry, bookKey: String, index: Int, isCurrent: Boolean, onClick: () -> Unit) {
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = bookKey, key2 = entry.index) {
        value = withContext(Dispatchers.IO) {
            runCatching { PageDecoder.decodeThumbnail(archive, entry, bookKey, 300).asImageBitmap() }.getOrNull()
        }
    }
    Box(
        modifier = Modifier.width(104.dp).height(148.dp).clip(RoundedCornerShape(10.dp)).background(ReaderTrack).clickable(onClick = onClick),
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = "第 ${index + 1} 页缩略图", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(26.dp))
            }
        }
        if (isCurrent) {
            Box(modifier = Modifier.matchParentSize().border(2.dp, ReaderGreen, RoundedCornerShape(10.dp)))
        }
    }
}

// ───────────────────────── 翻页设置对话框（阅读中可选翻页方向与过渡动画，即时生效） ─────────────────────────

@Composable
private fun TurnSettingsDialog(
    settings: ReaderSettings,
    onChange: (ReaderSettings) -> Unit,
    autoWorking: AutoTurnTemplate,
    autoTemplates: List<AutoTurnTemplate>,
    autoEnabled: Boolean,
    onChangeAuto: (AutoTurnTemplate) -> Unit,
    onRenameAuto: (String) -> Unit,
    onAddAutoTemplate: () -> Unit,
    onSelectAutoTemplate: (AutoTurnTemplate) -> Unit,
    onSaveAutoTemplate: () -> Unit,
    onDeleteAutoTemplate: (AutoTurnTemplate) -> Unit,
    onToggleAutoTurn: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 6.dp) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp)) {
                Text("翻页设置", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "翻页方式、过渡动画、自动翻页都在这里统一设置；修改立即生效并自动记住。关闭后翻页预览，开启自动翻页时收起工具栏即开始。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Text("翻页方式", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                PageTurnMode.entries.forEach { mode ->
                    val selected = settings.pageTurnMode == mode
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .selectable(selected = selected, onClick = { onChange(settings.copy(pageTurnMode = mode)) })
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(mode.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("四向点击翻页（默认开启）", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "点击屏幕左/上/右/下区域翻页：左、上 = 上一页，右、下 = 下一页（日漫 RTL 模式左右镜像；双向模式按上次翻页方向）。只有点击中间区域才显示或隐藏界面。关闭后点击任意位置只切换界面。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = settings.tapToTurnEnabled, onCheckedChange = { enabled -> onChange(settings.copy(tapToTurnEnabled = enabled)) })
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                Text("翻页过渡动画（即时生效，可直接预览）", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PageTransition.entries.forEach { tr ->
                        val selected = settings.pageTransition == tr
                        Surface(
                            onClick = { onChange(settings.copy(pageTransition = tr)) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                tr.label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${settings.pageTransition.label}：${settings.pageTransition.description}。选择「无（直接翻页）」后点击翻页立即切换页面；手动滑动仍跟手。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "页面模式（单页 / 双页 / 连续滚动）请点击右侧第 4 个圆钮展开选择；「无」只影响翻页过渡，不影响滑动。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
                AutoTurnSettingsSection(
                    working = autoWorking,
                    templates = autoTemplates,
                    enabled = autoEnabled,
                    onChangeWorking = onChangeAuto,
                    onRenameWorking = onRenameAuto,
                    onAddTemplate = onAddAutoTemplate,
                    onSelectTemplate = onSelectAutoTemplate,
                    onSaveTemplate = onSaveAutoTemplate,
                    onDeleteTemplate = onDeleteAutoTemplate,
                    onToggleEnabled = onToggleAutoTurn,
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("完成") }
                }
            }
        }
    }
}

// ───────────────────────── 内置自动翻页：合成触摸手势（不经过系统无障碍） ─────────────────────────

private fun obtainSyntheticTouch(downTime: Long, eventTime: Long, action: Int, x: Float, y: Float): MotionEvent =
    MotionEvent.obtain(downTime, eventTime, action, x, y, 0).apply {
        source = InputDevice.SOURCE_TOUCHSCREEN
    }

/** 在阅读器 View 上模拟一次轻点（用于自动翻页的“点击”模式；坐标基于阅读区域像素）。 */
private suspend fun dispatchSyntheticTap(view: View, x: Float, y: Float) {
    val downTime = SystemClock.uptimeMillis()
    val down = obtainSyntheticTouch(downTime, downTime, MotionEvent.ACTION_DOWN, x, y)
    var active = false
    try {
        view.dispatchTouchEvent(down)
        active = true
    } finally {
        down.recycle()
    }
    try {
        delay(35)
        val up = obtainSyntheticTouch(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y)
        try {
            view.dispatchTouchEvent(up)
        } finally {
            up.recycle()
        }
        active = false
    } finally {
        if (active) {
            val cancel = obtainSyntheticTouch(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL, x, y)
            runCatching { view.dispatchTouchEvent(cancel) }
            cancel.recycle()
        }
    }
}

/** 在阅读器 View 上模拟一次从 (x0,y0) 匀速滑到 (x1,y1) 的拖动，持续 durationMs 毫秒。 */
private suspend fun dispatchSyntheticSwipe(view: View, x0: Float, y0: Float, x1: Float, y1: Float, durationMs: Int) {
    val downTime = SystemClock.uptimeMillis()
    val startTime = downTime
    var lastX = x0
    var lastY = y0
    var active = false
    val down = obtainSyntheticTouch(downTime, downTime, MotionEvent.ACTION_DOWN, x0, y0)
    try {
        view.dispatchTouchEvent(down)
        active = true
    } finally {
        down.recycle()
    }
    try {
        val duration = durationMs.coerceAtLeast(10)
        while (true) {
            withFrameNanos { }
            val now = SystemClock.uptimeMillis()
            val fraction = ((now - startTime).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            lastX = x0 + (x1 - x0) * fraction
            lastY = y0 + (y1 - y0) * fraction
            val move = obtainSyntheticTouch(downTime, now, MotionEvent.ACTION_MOVE, lastX, lastY)
            try {
                view.dispatchTouchEvent(move)
            } finally {
                move.recycle()
            }
            if (fraction >= 1f) break
        }
        val up = obtainSyntheticTouch(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x1, y1)
        try {
            view.dispatchTouchEvent(up)
        } finally {
            up.recycle()
        }
        active = false
    } finally {
        if (active) {
            // 协程取消（关闭自动翻页/弹出工具栏/退到后台）时补发 CANCEL，避免 Pager 停留在按下的拖动状态
            val cancel = obtainSyntheticTouch(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL, lastX, lastY)
            runCatching { view.dispatchTouchEvent(cancel) }
            cancel.recycle()
        }
    }
}

/** 双向模式跨轴跟手状态：progress 为有符号进度（正=上一页方向滑动产生的下一页前进；范围 -1..1）。 */
private data class CrossAxisTurnState(
    val toVertical: Boolean,
    val progress: Float,
    val targetSpread: Int,
    val targetLogical: Int,
)

/** 跨轴松手后的缓动参数：从 fromProgress 到 toProgress（±1 完成翻页 / 0 回弹）；commit=true 时动画完成后提交切轴与目标页。 */
private data class CrossAxisRelease(
    val toVertical: Boolean,
    val fromProgress: Float,
    val toProgress: Float,
    val targetSpread: Int,
    val targetLogical: Int,
    val commit: Boolean,
)

/** 跨轴跟手/补完动画中使用的一“层”页面（当前页或目标页）：负责沿新轴平移 + 与 Pager 相同的过渡视觉效果。 */
@Composable
private fun CrossAxisTurnPage(
    signed: Float,
    translationPx: Float,
    verticalAxis: Boolean,
    transition: PageTransition,
    density: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().graphicsLayer {
            if (verticalAxis) translationY = translationPx else translationX = translationPx
            if (transition != PageTransition.NONE && transition != PageTransition.SLIDE) {
                val off = abs(signed).coerceIn(0f, 1f)
                val dir = if (signed >= 0f) 1f else -1f
                when (transition) {
                    PageTransition.FADE -> {
                        alpha = (1f - off * 0.92f).coerceIn(0f, 1f)
                        val s = 1f - off * 0.08f
                        scaleX = s
                        scaleY = s
                    }

                    PageTransition.CUBE -> {
                        cameraDistance = 14f * density
                        alpha = (1f - off * 0.25f).coerceIn(0f, 1f)
                        if (verticalAxis) {
                            rotationX = 78f * off * dir
                            transformOrigin = TransformOrigin(0.5f, if (dir > 0f) 0f else 1f)
                        } else {
                            rotationY = 78f * off * dir
                            transformOrigin = TransformOrigin(if (dir > 0f) 1f else 0f, 0.5f)
                        }
                    }

                    PageTransition.FLIP -> {
                        cameraDistance = 16f * density
                        alpha = (1f - off * 0.45f).coerceAtLeast(0.25f)
                        if (verticalAxis) rotationX = 105f * off * dir else rotationY = 105f * off * dir
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }

                    PageTransition.ZOOM -> {
                        val s = 1f - off * 0.25f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - off * 0.65f).coerceAtLeast(0f)
                    }

                    else -> {}
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** 渲染一个 spread：单页模式一页；双页/双页带封面模式始终并排两页（上下滑动时也一样），RTL 时双页顺序反转。 */
@Composable
private fun ReaderSpreadContent(
    spread: Int,
    pages: List<ArchiveEntry>,
    pageCount: Int,
    spreadMode: Boolean,
    layoutMode: PageLayoutMode,
    pageTurnMode: PageTurnMode,
    archive: ArchiveSource,
    bookKey: String,
    targetEdge: Int,
    isPlaying: Boolean,
    fillScreen: Boolean,
    foreground: Color,
    modifier: Modifier = Modifier,
    preferStaticPreview: Boolean = false,
) {
    val pageIndices = if (spreadMode) pagesOfSpread(spread, pageCount, layoutMode) else listOf(spread)
    val spreadPages = pageIndices.mapNotNull { pages.getOrNull(it) }
    val displayPages: List<ArchiveEntry> = if (spreadMode && pageTurnMode == PageTurnMode.RTL && spreadPages.size > 1) {
        spreadPages.reversed()
    } else {
        spreadPages
    }
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (spreadMode) {
            val rtl = pageTurnMode == PageTurnMode.RTL
            if (rtl && displayPages.size == 1) Spacer(Modifier.weight(1f).fillMaxHeight())
            displayPages.forEach { entry ->
                ReaderPage(
                    archive = archive,
                    entry = entry,
                    bookKey = bookKey,
                    targetMaxEdge = targetEdge,
                    isPlaying = isPlaying,
                    fillScreen = fillScreen,
                    foreground = foreground,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    preferStaticPreview = preferStaticPreview,
                )
            }
            if (displayPages.size == 1 && !rtl) {
                // 单页 spread（如最后一页/封面单独显示）占一半宽度，保持与双页相同的页宽
                Spacer(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            spreadPages.forEach { entry ->
                ReaderPage(
                    archive = archive,
                    entry = entry,
                    bookKey = bookKey,
                    targetMaxEdge = targetEdge,
                    isPlaying = isPlaying,
                    fillScreen = fillScreen,
                    foreground = foreground,
                    modifier = Modifier.fillMaxSize(),
                    preferStaticPreview = preferStaticPreview,
                )
            }
        }
    }
}

private sealed interface PageLoadState {
    data object Loading : PageLoadState
    data class Ready(val image: PageImage) : PageLoadState
    data class Failed(val message: String) : PageLoadState
}

@Composable
private fun ReaderPage(
    archive: ArchiveSource,
    entry: ArchiveEntry,
    bookKey: String,
    targetMaxEdge: Int,
    isPlaying: Boolean,
    fillScreen: Boolean,
    foreground: Color,
    modifier: Modifier = Modifier,
    preferStaticPreview: Boolean = false,
) {
    // 首帧优先同步命中仍然存在的已解码页缓存（静态位图或动画页）：跨轴叠加层/换轴重建 Pager 时
    // 不再先显示一帧 Loading（黑屏闪烁），也不会重复走异步解码。
    val cachedPage = remember(bookKey, entry.index, targetMaxEdge) {
        PageDecoder.cachedPage(bookKey, entry.index, targetMaxEdge)
    }
    val state by produceState<PageLoadState>(
        initialValue = cachedPage?.let { PageLoadState.Ready(it) } ?: PageLoadState.Loading,
        key1 = "$bookKey:${entry.index}",
        key2 = targetMaxEdge,
    ) {
        if (cachedPage != null) {
            value = PageLoadState.Ready(cachedPage)
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching { PageDecoder.decode(archive, entry, bookKey, targetMaxEdge) }
                .fold(
                    onSuccess = { PageLoadState.Ready(it) },
                    onFailure = { PageLoadState.Failed(it.message ?: "解码失败") },
                )
        }
    }

    when (val s = state) {
        is PageLoadState.Loading -> Box(modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ReaderGreen, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
        }

        is PageLoadState.Failed -> Box(modifier, contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = foreground.copy(alpha = 0.65f), modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text("这一页无法显示", color = foreground, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${entry.name}\n${s.message}",
                    color = foreground.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }

        is PageLoadState.Ready -> when (val image = s.image) {
            is PageImage.Still -> Image(
                bitmap = image.bitmap.asImageBitmap(),
                contentDescription = "漫画第 ${entry.index + 1} 页",
                contentScale = if (fillScreen) ContentScale.Crop else ContentScale.Fit,
                modifier = modifier,
            )

            is PageImage.Animated -> {
                val preview = image.previewBitmap
                if (preferStaticPreview && preview != null) {
                    // 跟手叠加层用静态首帧预览绘制，避免与正在播放的 AnimatedImageDrawable 争抢回调
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "漫画第 ${entry.index + 1} 页预览",
                        contentScale = if (fillScreen) ContentScale.Crop else ContentScale.Fit,
                        modifier = modifier,
                    )
                } else {
                    AnimatedPage(
                        drawable = image.drawable,
                        isPlaying = isPlaying,
                        fillScreen = fillScreen,
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedPage(drawable: AnimatedImageDrawable, isPlaying: Boolean, fillScreen: Boolean, modifier: Modifier = Modifier) {
    DisposableEffect(drawable) {
        onDispose { runCatching { drawable.stop() } }
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = if (fillScreen) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                setImageDrawable(drawable)
            }
        },
        update = { imageView ->
            imageView.scaleType = if (fillScreen) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
            if (isPlaying) {
                if (!drawable.isRunning) drawable.start()
            } else {
                if (drawable.isRunning) drawable.stop()
            }
        },
    )
}

// ───────────────────────── 页面模式映射与工具函数 ─────────────────────────

private fun layoutModeIcon(mode: PageLayoutMode): ImageVector = when (mode) {
    PageLayoutMode.SINGLE -> Icons.Rounded.Smartphone
    PageLayoutMode.DOUBLE_COVER -> Icons.Rounded.AutoStories
    PageLayoutMode.DOUBLE -> Icons.AutoMirrored.Rounded.MenuBook
    PageLayoutMode.CONTINUOUS_HORIZONTAL -> Icons.Rounded.SwapHoriz
    PageLayoutMode.CONTINUOUS_VERTICAL -> Icons.Rounded.SwapVert
}

/** 某一页所在的 spread 序号（按页面布局模式）。 */
internal fun spreadOfPage(page: Int, layout: PageLayoutMode): Int {
    if (layout == PageLayoutMode.DOUBLE_COVER) return if (page <= 0) 0 else 1 + (page - 1) / 2
    return page / 2
}

/** 某个 spread 的第一页（逻辑页号）；双页带封面模式：spread0=[0]，之后 spread k 起始于 1+(k-1)*2。 */
internal fun logicalStartOfSpread(spread: Int, layout: PageLayoutMode): Int {
    if (layout == PageLayoutMode.DOUBLE_COVER) return if (spread <= 0) 0 else 1 + (spread - 1) * 2
    return spread * 2
}

/** 某个 spread 包含的页号列表。 */
internal fun pagesOfSpread(spread: Int, pageCount: Int, layout: PageLayoutMode): List<Int> {
    if (pageCount <= 0) return emptyList()
    if (layout == PageLayoutMode.DOUBLE_COVER) {
        if (spread <= 0) return listOf(0)
        val start = 1 + (spread - 1) * 2
        return listOfNotNull(start.takeIf { it < pageCount }, (start + 1).takeIf { it < pageCount })
    }
    val start = spread * 2
    return listOfNotNull(start.takeIf { it < pageCount }, (start + 1).takeIf { it < pageCount })
}

/** 双页带封面模式的 spread 总数。 */
internal fun doubleCoverSpreadCount(pageCount: Int): Int = if (pageCount <= 0) 0 else 1 + pageCount / 2

private fun computeTargetEdge(viewport: IntSize): Int {
    val maxDim = max(viewport.width, viewport.height)
    if (maxDim <= 0) return 1920
    return (maxDim * 1.25f).toInt().coerceIn(1080, 2560)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
