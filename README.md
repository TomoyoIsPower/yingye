# 萤页 YingYe

> 夜幕里，一页微光。把喜欢的漫画收进安静的夜读空间。

受 CDisplayEx 使用体验启发、**用 Kotlin + Jetpack Compose 全新实现**的精简 Android 漫画阅读器，**原生支持动态 WebP / GIF / APNG 多帧漫画页**，支持 **ZIP/CBZ、RAR/CBR、7z/CB7、TAR/CBT** 归档，并可直接把目录内的散装图片当作漫画阅读。当前版本 **1.1.0**。

<p align="center">
  <a href="docs/screenshots/home.webp"><img src="docs/screenshots/home.webp" alt="萤页书架首页：本地与 SMB 2/3 漫画书库实机截图" width="880"></a>
</p>
<p align="center"><sub>实机截图 · 萤页书架首页：网格书架、SMB 2/3 书源目录与历史记录 / 我的收藏 / 已下载入口</sub></p>

| 项目 | 值 |
|---|---|
| 应用名 / 包名 | 萤页（YingYe） / `com.yingye.comics` |
| 版本 | **1.1.0**（versionCode 36） |
| minSdk / targetSdk / compileSdk | 28 / 35 / 35（Android 9+） |
| 技术栈 | Kotlin 2.0.21 · Jetpack Compose BOM 2024.12.01 · Material 3 · Gradle 8.9 · AGP 8.7.3 · JDK 17 |
| APK（release 正式包） | `dist/YingYe-1.1.0.apk`（**60,699,155** 字节，release 变体、**非 debuggable**、发布密钥 v2 签名） |
| APK SHA-256 | `3625b5a7d8d66aee613c8c21d30f5370c64f786a0ccea90a4c254465e88a164a` |
| 发布签名证书 SHA-256 | `df691d41c01419c964efb8108faf48183c71ba3cc169b5982aeeda44e0290197`（`CN=YingYe, OU=Mobile, O=YingYe, L=Shanghai, ST=Shanghai, C=CN`） |

> 安装说明：1.0.0 起应用包名/包身份改为 `com.yingye.comics`，属于全新应用身份，**不会覆盖旧包名的版本**，旧版本的数据不自动继承；如需保留旧版可先不卸载旧应用。正式包使用专用发布密钥，与之前测试用 debug 包签名不同，**若已装过 debug 测试包，请先卸载对应 debug 应用（会清除其中的测试数据）再安装正式包**，否则会提示签名不一致/无法安装。1.1.0 与 1.0.0～1.0.3 正式版使用同一发布密钥与包名，可直接覆盖升级并保留数据。本版本（1.1.0 / versionCode 36）可直接覆盖此前的 1.0.4 临时构建（versionCode 35）；如本机装过更早的本地临时测试包，建议先卸载再安装本版本，避免混淆。

---

## ✨ 核心亮点

### 1. 会动的漫画页 —— 原生动态 WebP 支持（重点亮点）

萤页不是只能看静态图片的阅读器：**动态 WebP、动态 GIF、APNG 都是可直接阅读的漫画页**，无需拆包、转码或外部播放器。

- **原生多帧播放**：先以文件魔数轻量识别动画格式——WebP 的 `VP8X` 动画标志位、`ANIM` / `ANMF` 块，GIF87a/89a，APNG 的 `acTL` 块；再交给 Android 原生 `ImageDecoder` 解码为 `AnimatedImageDrawable`，进入页面后**静默自动无限循环播放**，只播放当前活动页，切换或离开页面时自动停止并释放。
- **跟手翻页也不黑屏**：为动画页单独维护最多 4 项的 `animatedCache` 与 ≤960px 的静态首帧 `previewBitmap`；双向跟手、跨轴拖动、过渡动画及 Pager 重建时，用静态首帧做轻量预览/衔接，提交后直接复用已解码动画，避免黑屏闪烁，也避免两个视图争抢同一个 `AnimatedImageDrawable` 的播放回调。
- **大动图也控制内存**：动画页解码最长边限制为 **≤1600px**，静态页按视口自适应下采样；书架封面与底部缩略图对动图只取静态首帧，因此书库浏览依然轻快。平台无法按动画解码时自动回退为静态首帧，不崩溃。
- **全链路可用**：本地文件与 SMB 2/3 局域网书源共用同一套页面解码流程；支持的归档/散图目录中混合静态页与动态 WebP 页都可以按页正常阅读。
- **有测试兜底**：`ArchiveLogicTest` 覆盖动态 WebP（`VP8X` 动画标志、`ANIM`/`ANMF`）、GIF、APNG 的识别，以及静态 WebP（含 alpha 标志但无动画块）不会被误判为动画。

### 2. 散图目录即漫画 —— 不打包也能直接看

- **自动聚合**：浏览本地文件夹或 SMB 2/3 目录时，当前目录下直属的散装图片会按自然顺序（`1.jpg < 2.jpg < 10.jpg`，忽略隐藏文件 / `Thumbs.db` / `desktop.ini`）自动聚合成一张虚拟漫画卡片，标题为「目录名（散图）」，副标题显示「本目录散图 · N 张」，与同一目录里的 ZIP/CBZ 漫画并列展示。
- **免转换、免移动**：不需要先把图片重新打成 ZIP，也不复制文件；点击「（散图）」卡片直接进入现有阅读器，图片列表按需读取。
- **复用完整阅读能力**：散图漫画支持单页/双页/双页带封面/连续滚动、双向跟手翻页、各类过渡动画、自动翻页、阅读进度、收藏/历史、缩略图条、自定义封面，以及原生动态 WebP / GIF / APNG 播放。
- **纯散图文件夹也有封面**：当目录/子目录里没有 ZIP/CBZ 时，自动取其中一张散图作为文件夹卡片封面。
- **可直接下载为 ZIP**：多选或直接下载「（散图）」漫画时，会按当前自然页序打包成标准 `.zip` 保存到下载目录，之后可作为普通离线漫画阅读。
- **本地与 SMB 双支持**：本地 SAF 目录使用 `DocumentFile`，SMB 目录通过单条 SMB 2/3 会话读取图片；首次打开只列目录，不预下载全部图片。
- **当前范围**：只聚合「当前目录直属」的图片，不递归合并子目录（子目录仍各自作为文件夹逐层浏览）；全局搜索索引仍只覆盖 ZIP/CBZ 档案（进入目录后的页内搜索可以筛出「（散图）」条目）。

### 3. 多种漫画压缩格式：RAR/CBR、7z/CB7、TAR/CBT（新增）

- **不再局限于 ZIP/CBZ**：本地文件、本地文件夹与 SMB 2/3 书源均支持 `.zip/.cbz`、`.rar/.cbr`、`.7z/.cb7`、`.tar/.cbt`；既支持按扩展名扫描，也会按文件头魔数识别（例如扩展名与真实格式不一致时仍能正确打开）。
- **RAR4 与 RAR5 都支持**：`.cbr` 与 `.rar` 统一由 7-Zip 引擎解析，RAR4（旧式 CBR 常见）与 RAR5 均可阅读；`.7z/.cb7`、`.tar/.cbt` 同理。
- **接入完整阅读链路**：上述归档中的图片条目按自然顺序作为页面，封面取第一页、记录总页数；直接打开即可使用单/双页、连续滚动、双向跟手翻页、自动翻页、过渡动画、缩略图条、阅读进度、收藏/历史/搜索索引与下载；归档内的动态 WebP / GIF / APNG 同样原生播放。
- **本地与 SMB 两种读取方式**：本地新格式归档首次打开时按需复制到本地缓存后由 7-Zip 引擎按页读取；SMB 上的 RAR/7z/TAR 通过自定义的随机访问 `SmbSevenZipArchiveSource`（`IInStream` 直接走 SMB 随机读）按需读取，不必整包下载。SMB 上的 ZIP/CBZ 继续使用原有远程中央目录随机读取。
- **固实归档优化**：默认 7z/CB7 通常是固实（solid）压缩块，随机页必须从头顺序解压。检测到 solid 时首次取页会启动一次后台顺序解压，把每一页实时写入页缓存；当前页、相邻页预载与缩略图共享同一结果，不再各自从归档头重复解压/重复占用 SMB 带宽。首次打开固实 CB7 时仍需等待顺序解压到目标页（之后顺序完成其余页缓存），之后随机跳页与缩略图命中缓存即快；非固实 RAR/CBR/TAR 保持按页直接读取。
- **当前限制**：不支持分卷归档（如 `part1.rar`/`.z01` 等）；不支持带密码/加密的 RAR/7z 与 AES ZIP；暂不支持 `tar.gz/.tgz`（CBT 为未压缩 tar）；固实（solid）RAR/7z 首次打开/首次访问未缓存页时必须顺序解压（有进度缓存后随机跳页才快）；页面图片支持范围与压缩包内相同（jpg/jpeg/png/webp/bmp/gif/apng/avif/heif/heic，后三种取决于系统解码器）。

### 4. 完整的漫画阅读体验

- 单页、双页、双页带封面、横向/纵向连续滚动；本地 + SMB 2/3 书库。
- 双向/点击/滑动翻页，滑动、淡入淡出、立方体、翻转、缩放等多种过渡动画；跨轴跟手且首末页边界自然回弹。
- 内置自动翻页与多套模板（点击/滑动、起止点位、间隔），无需依赖外部连点器。
- 后台下载、离线已下载、收藏/历史、多选批量下载与删除、自定义封面、缩略图进度条。

### 5. 局域网 SMB 书源与连接记忆

- 直接浏览 SMB 2/3 共享中的 ZIP/CBZ，不复制整本到本地；大页支持并行分段读取与页面缓存。
- **首次成功导入后记住 SMB 连接信息**（服务器地址、端口、共享名、用户名、密码），下次导入自动回填；共享内目录/路径**不保存、不回填**。安装包默认不含任何 IP、账号、密码或路径。

### 6. 「夜读琉璃」品牌与夜景阅读

- 应用名 **萤页 YingYe** 取自「萤火落页，暗处暖光伴读」；启动图标为深靛夜色中的磨砂玻璃书页与发光琥珀书签，支持 Android 13+ 单色主题图标。
- 暖纸/深墨阅读主题、四向点击、缩放、快捷工具栏与可定制的自动翻页节奏，照顾长时间夜间阅读。

---

## ★ 1.1.0：紧凑界面与搜索交互优化，新增封面分辨率、页码与「关于」/在线更新

### 修复一：主页与子目录右上角按钮位置不一致

- **现象**：在书架主页与目录页之间来回切换时，右上角的搜索/排序/下载管理/刷新/设置按钮位置会跳动。
- **根因**：两处顶部栏 Row 的内边距不一致：主页 `LibraryHeader` 为 `start=22dp, end=4dp, top=10dp, bottom=4dp`，子目录 `DirectoryScreen` 顶部栏为 `start=4dp, end=6dp, top=4dp, bottom=2dp`。在 2.5 px/dp 的平板上，主页右侧按钮整体比子目录偏右 5px、偏下 15px（`end` 差 2dp、`top` 差 6dp）。
- **修复（`ui/LibraryScreen.kt`）**：主页 `LibraryHeader` 的 Row 内边距改为 `start=22dp, end=6dp, top=4dp, bottom=2dp`，其中 `end/top/bottom` 与子目录顶部栏一致；主页左侧图标/标题保留原布局。
- **真机验证**：1.1.0 在 Xiaomi Pad（型号 25053RP5CC，Android 16，2136×3200）上 UI 自动化读取，主页与 `插画-pixiv` 目录页的五个按钮 `bounds` 逐项完全一致：搜索 `[1551,122][1611,182]`、排序 `[1671,122][1731,182]`、下载管理 `[1791,122][1851,182]`、刷新 `[1911,122][1971,182]`、设置 `[2031,122][2091,182]`（内容描述：搜索 / 排序：名称升序 / 下载管理 / 刷新 / 设置）。

### 修复二：进入子目录瞬间排序按钮短暂消失

- **现象**：点进子目录的瞬间，右上角排序按钮先消失，目录加载完成后才重新出现。
- **根因**：目录页顶部栏在 `DirectoryScreen.kt` 内使用 `if (!loading && error == null && entries.isNotEmpty())` 控制 `SortMenuButton` 的显示；进入子目录或返回上级时 `loading=true`，排序按钮随加载画面一起被移除，加载完成才恢复。
- **修复（`ui/DirectoryScreen.kt`）**：条件改为 `if (loading || entries.isNotEmpty())`，目录加载期间保留排序按钮；加载完成后如果目录为空（或出错后 entries 已清空）才隐藏。加载中修改排序偏好时，排序回顶重置标记仍会保留到加载完成后执行，排序菜单功能不变。
- **真机验证**：在 Xiaomi Pad 上从主页点进 `插画-pixiv` 的瞬间连续截屏，第一帧为“正在读取目录…”的加载中画面，顶部栏中搜索、排序、下载管理、刷新、设置五个按钮全部可见；加载完成后首屏 25 个子目录封面正常显示，进入 `1-test` 后排序按钮存在，全程无崩溃。
- **不改动的部分**：按钮顺序仍为 **搜索 → 排序 → 下载管理 → 刷新 → 设置**；1.0.3 的排序回顶、主页刷新（提示「已刷新书架」）、刷新不清封面缓存等行为保持不变。

### 修复三：子目录上滑后「名/网格」控件与封面间距消失

- **现象**：在子目录页向上滑动后，右侧「名」「网格」显示控件的下边框与封面之间的距离几乎为 0；回到顶部时距离正常。
- **根因**：三个 Lazy 列表的顶部留白写在 `contentPadding`（列表视图 `top = 4.dp`，瀑布/网格 `top = 8.dp`）；该内边距属于滚动内容，向上滑动时会被滚出视口，使首个可见卡片被裁剪在 Lazy 视口顶部（紧贴固定的显示控制条）。
- **修复（`ui/DirectoryScreen.kt`）**：把顶部留白移出滚动内容，作为三个 Lazy 容器外侧固定的 `Modifier.padding(top = ...)`（列表 `4.dp`、瀑布/网格 `8.dp`），`contentPadding` 的 `top` 设为 0；左右 12dp、底部 26dp 的 contentPadding 保持不变。滚动时内容在视口边界被裁剪，顶部留白始终保留，与回到顶部时一致。
- **真机验证（1.1.0，Xiaomi Pad 25053RP5CC / Android 16，`插画-pixiv` 网格视图）**：回到真正顶部时首张封面顶部位于 `y=312`（完整卡片高度 541px）；上滑多屏后首张可见封面顶部仍固定在 `y=312`（修复前滚出顶部后封面会到约 `y=292`，贴近控制条）；对比顶部与滚动后的截图，「名/网格」下边框到封面的视觉间距保持一致。测试结束已回到主页，网格 + 名称升序不变，`logcat` 无崩溃。

### 修复四：书架主页与子目录来回切换时封面短暂闪现默认占位图

- **现象**：在书架主页与子目录（以及目录与更深子目录）之间来回切换时，封面会先短暂显示为没有封面的默认占位图，随后才恢复正常封面；补了初始值后仍反馈：进入 `1-动图-Hajily` 后有些漫画封面瞬间加载、有些先占位再恢复，而且每次来回切换受影响的漫画都不同，返回上一级也有同样现象。
- **原因**：
  1. `App.kt` 以 `when (screen)` 切换页面，Composable 会离开组合并在返回时重新创建；主页 `DirectoryCard` / `DirectoryListRow` 与目录页 `rememberFolderCoverImage` / `rememberComicCoverImage` 的 `produceState` 初始值为 `null` / `CoverLoadState.Loading`，先 `delay(90)` 再异步读取封面缓存，因此即使封面在内存缓存中也会先渲染占位图。
  2. `coverMem` 固定 48MB（约 25–35 张 720px 封面）不足以同时容纳 `插画-pixiv` 的 25 个目录封面与 `1-动图-Hajily` 的 20 本漫画封面；来回切换时 LRU 会把另一页较早加载的封面淘汰，导致仅补初始值后仍有部分封面（且每次不同）从磁盘异步重新解码而闪现占位。
- **修复**：
  - `data/LibraryRepository.kt` 新增同步读取内存封面缓存的 `peekDirectoryCover(dir)`（`dir:<id>`）、`peekFolderCover(dir, subPath)`（`folder:<dirId>:<path>`）、`peekComicCover(comic)`（`comic:<id>`）；只读 `coverMem`，不触发磁盘解码或网络。
  - `ui/LibraryScreen.kt` 的 `DirectoryCard` / `DirectoryListRow` 用 `remember(dir.id)` 同步读取 `repo.peekDirectoryCover(dir)` 作为 `produceState` 的 `initialValue`；`ui/DirectoryScreen.kt` 的 `rememberFolderCoverImage` / `rememberComicCoverImage` 用 `remember` 同步读取 `peekFolderCover` / `peekComicCover`，命中时初始状态直接为 `CoverLoadState.Success(bitmap)`，未命中仍为 `Loading`。原有 `delay(90)` 防抖、IO 加载、失败重试与磁盘缓存逻辑保持不变。
  - `coverMem` 容量从固定 48MB 改为 `coverMemoryBudgetKb()` 动态预算：应用堆上限的 1/4，限制在 48–128MB（512MB 堆 → 128MB，256MB 堆 → 64MB，低堆保持 48MB）；新增 `CoverCacheBudgetTest` 校验。本机分配 128MB，可同时保留两页封面（`插画-pixiv` 25 张 + `1-动图-Hajily` 20 张 + 主页 3 张小目录封面），避免相邻页面封面互相淘汰。
- **真机验证（1.1.0，Xiaomi Pad 25053RP5CC / Android 16）**：
  - **主页 ↔ 插画-pixiv**：先加载目录页 25 个封面再返回，连拍返回后的第 1 帧即为 3 个正常封面的主页（约 1.12MB/帧，UI 树 3 个封面节点）；再次进入目录第 1 帧为 `67KB` 加载画面、第 2 帧起为约 7.71MB 的全部 25 个正常封面，无中间占位帧。
  - **1-动图-Hajily ↔ 插画-pixiv（本次反馈场景）**：`1-动图-Hajily` 屏内可见 20 本漫画封面，上一级 `插画-pixiv` 有 25 个目录封面。新缓存下连续两轮切换快速连拍：
    - 返回上一级：每轮第 1 帧约 `71KB` 加载画面，第 2 帧起约 `7.33MB` 完整封面帧（每轮后续 7 帧稳定），无中间占位帧；
    - 再次进入 `1-动图-Hajily`：每轮第 1 帧约 `71KB` 加载画面，第 2 帧起约 `5.75MB` 完整封面帧（每轮后续 19 帧稳定），无中间占位帧；
    - 两轮结果一致，没有“每次闪的漫画不同”的现象；`logcat` 无崩溃；测试后平板已回到主页（网格 + 名称升序）。
- **说明**：动态预算仍受 LRU 上限约束；若在极大目录内大量滚动/进入很多层后已显示封面被淘汰，个别封面仍会先占位再从磁盘缓存异步加载。当前反馈的两个目录之间以及主页↔目录页来回切换实测不再出现占位闪烁。其他页面的封面加载与页面加载逻辑未改动。

### 新增：封面分辨率设置（480–1080px，默认 720px）

- **入口**：设置 → 存储与缓存 → 「封面分辨率」下拉，可选 **480px / 600px / 720px（默认）/ 840px / 960px / 1080px**；持久化到 `SharedPreferences`（`yingye_cover_prefs` / `cover_edge`）。界面提示数值越高越清晰，但单张封面占用内存与缓存空间也越大。
- **按设置显示封面**：`LibraryRepository.currentCoverEdge()` / `setCoverEdge(edge)` 管理分辨率；`loadComicCover`、`loadComicCoverBlocking`、`loadDirectoryCover`、`loadFolderCover` 未显式指定尺寸时均按当前设置解码（内部调用链透传同一尺寸）；`setDirectoryCoverFromComic/Folder` 也按当前设置生成自定义封面。`PageDecoder` 仍按最长边等比缩小、不放大。
- **修改后的缓存处理**：`setCoverEdge` 先调用 `clearCoverCaches()` 清空旧尺寸的内存（`coverMem`）与磁盘 `covers` 缓存，再保存新值；旧尺寸封面不会残留或混用，返回主页/目录页后按新尺寸重新生成封面。设置页缓存说明同步显示当前分辨率（`<当前>px 压缩小图，不清理`）；切换完成后异步刷新 `cacheUsage`，清除旧缓存后的占用从 `0 B` 重新累计。自定义封面原图保存在 `filesDir/cover_overrides` 不会被清除，`loadCustomCover` 会按当前 `maxEdge` 等比缩小后缓存/显示（不放大原图）。
- **说明**：封面分辨率越高，单张位图内存越大（例如 720px 约 1–2MB，1080px 约为其 2.25 倍像素量）；`coverMem` 继续使用动态预算（`coverMemoryBudgetKb()`，48–128MB）与 LRU，因此高分辨率下可常驻的封面数量相应减少。

### 修复：BitmapFactory 回退路径的降采样不精确

- **问题**：`PageDecoder.decodeCover` 等路径在 `ImageDecoder` 失败后使用 `BitmapFactory`，原实现只用 `inSampleSize`（2 的幂）粗降采样，不保证最长边缩到设定值。例如 `800×1200`、目标 720px 时 `inSampleSize` 仍为 1，得到 `800×1200`（大于目标）的过大位图；`decodeStillBitmap` 同样如此。
- **修复（`data/PageDecoder.kt`）**：
  - 新增纯函数 `scaledWithinMaxEdge(width, height, maxEdge)`：最长边不超过 `maxEdge`、保持宽高比、不放大；`ImageDecoder` 的 `scaleDecoder` 也改用它，统一两条解码路径的尺寸计算。
  - 新增 `decodeBitmapFallback`：`BitmapFactory` 先用 `inSampleSize` 粗采样到目标附近（仍 ≥ 目标值以保留细节），再用 `Bitmap.createScaledBitmap(..., filter = true)` 精确缩放到 `scaledWithinMaxEdge` 计算的长边 ≤ 目标尺寸；若粗采样结果已是目标尺寸则直接返回；成功创建缩放位图后回收中间位图；`decodeCover` 与 `decodeStillBitmap` 回退路径共用。
- **验证**：新增 `CoverScalingTest`（纯 JVM，10 组尺寸断言，覆盖等比缩小、不放大与极小图保护），常规单测通过。该修复针对 BitmapFactory 回退路径，不影响首选 ImageDecoder 正常路径。真机首选 `ImageDecoder` 路径正常，未在真机上强制触发 `BitmapFactory` 回退，该回退的尺寸由 JVM 单测覆盖。

### 修复：从网格切换到列表后拖动「大小」滑块会自动变回网格

- **现象（用户反馈）**：从网格切换到列表后，拖动（或点按）「大小」滑块，视图会自动变回网格。
- **根因**（`ui/DisplayControls.kt` → `ThinSizeSlider`）：滑块用 `pointerInput(widthPx)` 启动手势协程，协程内直接调用的 `onChange` 是首次组合时捕获的 lambda，其中的 `prefs` 仍是当时的网格状态。网格切到列表时滑块宽度未变，手势协程不会重启；拖动或点按轨道触发旧回调，执行 `prefs.copy(itemScale = ...)` 时把旧的 `viewMode = GRID` 一并写回并持久化，所以一碰滑块就切回网格。
- **修复**：在 `ThinSizeSlider` 内用 `rememberUpdatedState(onChange)` 保存最新回调，`detectTapGestures` 与 `detectHorizontalDragGestures` 均改为调用 `currentOnChange`；每次重组后手势都使用最新 `prefs`，拖动只修改 `itemScale`，保持当前的网格/瀑布/列表模式。滑块外观与比例换算未改；`AutoTurnSettingsSection` 复用的同一个 `ThinSizeSlider` 也同步受益。
- **真机验证（1.1.0 前一次构建，Xiaomi Pad 25053RP5CC / Android 16）**：在 `插画-pixiv` 从网格切到列表后拖动滑块，视图始终保持「列表」，相邻文件夹标题垂直间距由初始 `252px` 增至 `275px`（大小确实变化）；反向拖动仍为「列表」、间距 `244px`；补偿微调回初始大小后间距回到 `252px`、视图仍为列表，随后切回网格并返回主页。`1-test` 从网格切列表显示正常，4 本归档漫画的页数/大小/已读仍正确；`logcat` 无崩溃，测试后恢复页面与平板临时设置。

### 优化：显示控制条的「页码 / 大小 / 名称」与关于页版本号

- **按钮改名与新增**（`ui/DisplayControls.kt`、`data/DisplayPrefs.kt`）：显示控制条里的「名」按钮文字改为 **「名称」**；在其左侧新增 **「大小」** 与 **「页码」** 切换按钮（「页码」位于「大小」左侧、紧邻滑块）。三者共用紧凑的 `DisplayToggleChip`：外层 30dp 仅用于行内居中，可点击区域与按压反馈就是内部紧凑色块（仅在文字四周留少量内边距）；开启时以 `primaryContainer` 高亮 + 主色文字、关闭时文字淡显；**列表模式下「名称」开启时同样有背景色块**。当前布局顺序为：左侧「卡片大小」标签 + 滑块 → **页码** · **大小** · **名称** · 视图方式（按钮之间以「·」分隔）。首页、目录/漫画页面以及收藏、历史、已下载等共用控制条的页面都会显示；收藏/历史/已下载等页面在常规浏览时保持原样，在搜索状态下则按「页码」「大小」开关显示漫画统计（详见“搜索交互”小节），退出搜索后恢复。
- **页码显示开关**：`DisplayPrefs` 新增 `showPages: Boolean = true`，持久化键 `manxia_display_prefs` / `show_pages`（默认开启）。关闭后：
  - 网格/瀑布 `ComicCard` 隐藏封面左下角的「N页」角标，保留右下角大小角标、底部已读进度条；`showNames` 开启时标题下的「已读 X%」保留；
  - 列表 `ComicListRow` 不再显示页数或「页数统计中…」，大小与已读进度仍按各自开关显示；页码与大小同时关闭时仅显示「已读 X%」，不会留下多余分隔符；页数尚未统计且页码关闭时该行副标题为空；
  - 页数统计（`total`）仍用于已读进度条与「已读 X%」，页码开关不改变已读进度、大小显示或漫画页数缓存；目录卡片不受影响；收藏/历史/已下载等页面在常规浏览时不显示漫画页数，在搜索状态下按页码开关显示（详见“搜索交互”小节）。
- **大小显示开关**：`DisplayPrefs` 新增 `showSizes: Boolean = true`，持久化键 `manxia_display_prefs` / `show_sizes`。关闭后：
  - 目录页 `FolderCard` 隐藏子目录总大小角标；`ComicCard` 隐藏漫画大小角标（页码「N页」由「页码」开关决定是否显示，已读进度保留）；
  - 列表模式 `FolderListRow` 按「大小」开关只显示/隐藏文件夹大小；不再显示「长按可多选收藏 / 下载」提示（大小关闭或尚未统计时不渲染副标题，长按多选功能保持可用）；`ComicListRow` 去掉大小文本，页数（由「页码」开关决定是否显示）与已读进度仍保留；
  - 目录页大小统计 `LaunchedEffect` 仅在 `showSizes == true` 或排序字段为 `SortField.SIZE` 时执行；隐藏大小且不按大小排序时跳过目录体积索引统计，按大小排序或重新显示大小时自动恢复统计。
- **列表文件夹行副标题**（`ui/DirectoryScreen.kt`、`data/DisplayPrefs.kt`）：列表模式的文件夹行不再显示「长按可多选收藏 / 下载」提示；新增 `folderListSubtitle(showSizes, sizeBytes)` 只按「大小」开关返回文件夹大小文本，大小关闭或尚未统计时为空串，不渲染空的第二行副标题（长按进入多选的功能保持不变）。`SmbPathAndSettingsTest` 补充断言：显示大小且已统计时为 `1.0 KB`，关闭大小或 0 字节时为空串。
- **关于页版本号**（`ui/AppUpdateUi.kt`）：不再显示 `versionCode`，只显示 `当前版本 v1.1.0`（不含 `（36）`）。内部更新比较仍使用 `versionName`，APK 的 `versionCode` 不变。真机设置页关于栏确认显示「当前版本 v1.1.0」，全页无内部版本号。

### 优化：列表模式卡片尺寸整体放大 1.5 倍

- **改动**（`data/DisplayPrefs.kt` → `listCoverHeightDp`）：列表模式封面高度由 `40 + 72 × itemScale`（40–112dp）调整为 `60 + 108 × itemScale`（60–168dp）。最小值 60dp 与最大值 168dp 均为原值的 1.5 倍；默认滑块 `itemScale=0.4` 时由 68.8dp 增至 103.2dp。整个列表卡片行高与左侧缩略图尺寸（保持原宽高比）随封面高度同步变化。
- **作用范围**：首页目录列表 `DirectoryListRow`、子目录文件夹/漫画列表（`FolderListRow` / `ComicListRow`）、收藏/历史/搜索/已下载的漫画列表（`ComicBrowserListRow`）共用 `listCoverHeightDp`，均按新尺寸显示；网格与瀑布使用的 `gridMinSizeDp` / `staggerColumns` 未改动。滑块仍由同一个「大小」控制条调节，0..1 线性对应新的 60–168dp。
- **验证**：`SmbPathAndSettingsTest` 更新为最小 60dp、最大 168dp、默认 103.2dp。真机（1.1.0 前一次构建，Xiaomi Pad 25053RP5CC / Android 16，`插画-pixiv` 列表）：初始/恢复后相邻文件夹行标题中心距为 `359px`，滑块拖到最左端时为 `222px`、拖到最右端时为 `490px`，三档下视图始终保持「列表」；截图确认最小、默认、最大三档的卡片、封面、名称与大小文本完整显示；随后切回网格并返回主页，`logcat` 无崩溃，平板临时常亮设置已恢复。

### 优化：搜索交互（搜索框移至按钮左侧，搜索结果支持显示控制）

- **搜索框位置（`ui/ExtraPageCommon.kt` → `HeaderSearchField`）**：主页、目录页及历史/收藏/已下载/下载管理的搜索激活时，搜索框显示在顶部栏内搜索按钮的左侧，不再作为标题下方的独立整行替换显示控制条：
  - 主页 `LibraryHeader` 与目录页 `DirectoryScreen` 搜索时保留左侧图标/标题（目录名过长时自动省略，末尾显示省略号），在标题与搜索按钮之间显示紧凑的 `HeaderSearchField`（紧邻搜索按钮左侧）；搜索按钮与其他图标位置保持不变，主页的快捷入口行保留。
  - 历史/收藏/已下载/下载管理 `ExtraPageHeader` 搜索时同样保留左侧图标、标题与副标题（过长自动省略）；紧凑搜索框位于搜索按钮左侧，搜索输入框与搜索按钮一起放在下载管理按钮左侧，右端顺序统一为 搜索 → 下载管理 → 设置（与主页相对顺序一致）。
  - 统一 `HeaderSearchField`：自绘紧凑 `BasicTextField`，可见输入框固定为 **280dp 宽 × 28dp 高**（宽约为原填满标题区的 1/2，高为原 56dp 的 1/2；系统无障碍节点因最小触控高度显示为 48dp），进入搜索自动聚焦并弹出软键盘，有内容时显示紧凑清除按钮，退出搜索或关闭页面时自动收起键盘；原来的独立 `ExtraSearchBar` 与主页 `SearchInputBar` 行不再显示。
- **搜索时保留显示控制条**：搜索激活不再隐藏「页码 / 大小 / 名称 / 视图」控制条；只要页面有数据，控制条就在搜索框下方保持显示并可点击（搜索框位于顶部栏，不占用控制条行）。
- **搜索结果遵循显示开关**：
  - 目录页搜索结果继续复用同一套目录/漫画渲染，因此「页码 / 大小 / 名称 / 视图」在瀑布、网格、列表中都直接生效；漫画页数、大小角标与已读进度仍同步更新。
  - 主页全局搜索的漫画命中（`SearchResultsView`）与历史/收藏/已下载/下载管理搜索中的漫画结果（`ComicBrowserContent(showStats = showSearch)`）现支持显示统计：网格/瀑布卡片按「页码」「大小」在封面左下/右下显示页数、大小角标；列表行副标题变为 `页数 · 大小 · 原位置/时间说明`。非搜索状态保持原样（`showStats` 默认 `false`，历史/收藏/已下载常规列表不新增统计）。
  - `ComicBrowserCard` / `ComicBrowserListRow` 新增 `showStats` 能力；`rememberBrowserPageCount` 优先读封面加载时缓存的页数，仅在搜索状态且缺页数时对 SMB 漫画兜底一次；`searchResultSubtitle(showPages, showSizes, totalPages, sizeBytes, detail)` 负责拼接列表副标题，关闭项不会留下多余分隔符。
- **验证**：`SmbPathAndSettingsTest` 新增 `searchResultSubtitle` 7 组断言（页码/大小/位置开关组合、“页数统计中…”与全空）；常规单测 37/37 通过。真机结果见下方“紧凑控制条与搜索交互（1.1.0 前一次构建的真机验证记录）”。

### 优化：紧凑显示控制条、缩小搜索框并保留标题（v1.1.0）

- **版本升级**：自本次构建起版本号为 **v1.1.0（versionCode 36）**；此前未提交的 1.0.4（versionCode 35）临时构建并入本批次，未单独发布。后续同批改动继续使用 v1.1.0，不再重复升版；关于页动态显示「当前版本 v1.1.0」。
- **显示控制条紧凑化**（`ui/DisplayControls.kt`）：
  - 左侧滑块标签由「大小」改为「卡片大小」。
  - 「页码」「大小」「名称」与视图按钮之间加入「·」分隔符并缩短间距；按钮外层 30dp 仅作行内居中，可点击/按压反馈区域改为只比文字略大的紧凑圆角色块（水平 3dp、垂直 2dp 内边距）；视图按钮（网格/瀑布/列表）同样使用紧凑背景，下拉箭头缩小为 12dp，按压反馈与色块同尺寸。
  - **修复列表模式下「名称」没有背景色块**：移除原先只在非列表模式高亮名称的特殊判断，统一由 `selected` 决定背景；列表模式下名称开启时同样显示主色背景块，点击可正常切换名称状态。
  - `ViewMode.STAGGERED` 的显示名称由「瀑布流」改为「瀑布」，视图按钮与下拉菜单统一为「网格 / 瀑布 / 列表」；持久化键 `STAGGERED` 保持不变。`SmbPathAndSettingsTest` 增加 `ViewMode.STAGGERED.label == "瀑布"` 断言。
- **紧凑搜索框与标题保留**（`ui/ExtraPageCommon.kt`、`ui/LibraryScreen.kt`、`ui/DirectoryScreen.kt`）：
  - `HeaderSearchField` 改为 `BasicTextField` 自绘的紧凑胶囊搜索框：280dp 宽 × 28dp 高（视觉尺寸约为原高/宽的一半），仍支持自动聚焦、软键盘输入、清除按钮与退出搜索收起键盘。
  - 主页与目录页搜索时不再用搜索框替换标题：左侧图标、目录名/主页标题与副标题继续显示，其后是紧凑搜索框与搜索按钮；历史/收藏/已下载/下载管理页头亦保留图标、标题与副标题。标题区域使用 `weight(1f)`、`maxLines = 1` + `Ellipsis`，过长目录名在搜索态自动以省略号截断，避免与搜索框重叠；搜索按钮与其他顶部图标位置不变。
- **真机验证（1.1.0 前一次构建，Xiaomi Pad 25053RP5CC / Android 16）**：见下方“紧凑控制条与搜索交互（1.1.0 前一次构建的真机验证记录）”。

### 修复：额外页面页头对齐、顶部图标颜色与点击反馈（v1.1.0）

- **页头右侧按钮对齐与顺序**（`ui/ExtraPageCommon.kt`）：历史/收藏/已下载/下载管理共用页头的 Row 内边距由 `start=4dp, end=4dp, top=6dp, bottom=2dp` 调整为 `start=4dp, end=6dp, top=4dp, bottom=2dp`，使右上角按钮组的右边距与垂直位置与书架主页 `LibraryHeader` 对齐（此前整体偏移约 5px）；右端按钮顺序调整为 搜索 → 下载管理 → 设置，与主页中这三类按钮的相对顺序一致。
- **搜索框/搜索按钮位置**（`ui/ExtraPageCommon.kt`）：历史/收藏/已下载/下载管理页的搜索输入框与搜索按钮一起放在下载管理按钮左侧（搜索激活时顺序为 搜索框 → 搜索按钮 → 下载管理 → 设置；非搜索时为 搜索按钮 → 下载管理 → 设置）；左侧图标、标题、副标题保持显示。
- **顶部按钮颜色统一**（`ui/LibraryScreen.kt`、`ui/DisplayControls.kt`）：主页右上角的搜索、排序、下载管理、刷新、设置按钮默认图标颜色由 `onSurfaceVariant` 改为与子目录、历史记录等页面一致的 `onBackground`；共用 `SortMenuButton` 的默认色也同步为 `onBackground`，仅在搜索激活（搜索按钮）或使用非默认排序字段/方向（排序按钮）时保持 `primary` 高亮。
- **我的收藏页头图标**（`ui/ExtraScreens.kt`）：移除收藏页头红色的 `iconTint = Color(0xFFE0533D)` 覆盖，改用默认 `MaterialTheme.colorScheme.primary`，与书架主页快捷入口「我的收藏」的爱心图标颜色一致。
- **点击反馈色块尺寸**（`ui/DisplayControls.kt`）：`DisplayToggleChip` 与视图按钮的可点击区域/涟漪反馈由外层 30dp 容器移到与激活态色块同尺寸的内部紧凑色块上；点击「页码 / 大小 / 名称 / 网格」时不再短暂出现较高的灰色色块，按压反馈尺寸、圆角与激活色块一致。外层 30dp 仅用于行内居中，不再拦截点击。
- **验证状态（按更新后的默认流程）**：仅运行 `clean testDebugUnitTest assembleRelease`（常规单测 37/37 通过，43 项中 6 项 SMB 集成测试按环境变量跳过）、校验并构建 APK、安装到平板确认成功；本轮没有执行真机 UI 自动化、截图或日志检查。下方“紧凑控制条与搜索交互（1.1.0 前一次构建的真机验证记录）”是页头对齐/图标颜色/点击反馈修复前的构建结果。

### 统一：历史记录、我的收藏、已下载的卡片尺寸（v1.1.0）

- **检查结论**：这三个页面的漫画卡片（历史记录的全部漫画、我的收藏的「收藏的漫画」、已下载目录内的漫画）都通过 `ComicBrowserContent` 渲染，已经与子目录漫画共用 `prefs.gridMinSizeDp`（网格 `GridCells.Adaptive`）、`prefs.staggerColumns`（瀑布固定列数）和 `prefs.listCoverHeightDp`（列表封面高度），不存在尺寸分歧。
- **修复一：我的收藏的「收藏的目录」卡片**（`ui/ExtraPageCommon.kt`、`ui/ExtraScreens.kt`、`data/DisplayPrefs.kt`）：
  - 原实现用 `gridMinSizeDp × 0.85` 并夹在 88–156dp，且无论网格/瀑布/列表都使用同一固定比例与 0.78 宽高比，未完整跟随全局卡片尺寸设置。
  - 新增 `DisplayPrefs.favoriteFolderCardWidthDp(availableWidthDp, viewMode, horizontalPaddingDp=24f, spacingDp=8f)`：网格按与目录页相同的 `GridCells.Adaptive(minSize=gridMinSizeDp)` 规则计算实际列宽（左右各 12dp 留白、列间距 8dp）；瀑布按 `staggerColumns` 等宽分列；列表返回 `listCoverHeightDp × 0.76`，配合 0.76 宽高比使封面高度正好等于全局列表封面高度。
  - `FavoriteFolderCard` 改为接收 `cardWidth` / `aspect`；网格/瀑布模式下，收藏页的目录卡片行使用 `BoxWithConstraints` 获取可用宽度并按当前 `prefs.viewMode` 传入：网格宽高比 0.74（同目录网格文件夹卡片）、瀑布使用 `waterfallAspect(folder.path, "folder")`（空路径回退 `directoryId`），继续用横向 `LazyRow` 排在收藏漫画上方，卡片尺寸随全局设置变化。列表模式下改由 `FavoriteFolderListRow` 列表行展示（见下方“修复：我的收藏在列表模式下仍显示网格/卡片布局”）。
- **修复二：已下载顶层目录列表行**（`ui/DownloadedScreen.kt`）：
  - `DownloadFolderRow` 的目录缩略图原为固定 `56dp` 方形，与全局列表尺寸脱节；现改为 `.height(prefs.listCoverHeightDp.dp).aspectRatio(0.76f)`，与目录页文件夹列表行的缩略图高度规则一致（列表模式下随「卡片大小」滑块在 60–168dp 缩放）。
  - 已下载顶层目录在网格/瀑布模式下原本已使用 `prefs.gridMinSizeDp` 与 `prefs.staggerColumns`，保持不变；目录内漫画通过 `ComicBrowserContent` 使用全局尺寸。
- **验证**：`SmbPathAndSettingsTest` 新增 5 组 `favoriteFolderCardWidthDp` 断言（默认 scale=0.4、854dp 可用宽度下：网格 159.6dp、瀑布 201.5dp、列表 103.2×0.76≈78.43dp；scale=1 瀑布 411dp；scale=0 网格 68.18dp）；常规单测 37/37 通过。按更新后的默认流程，本构建仅完成单测、构建、校验并安装到平板确认成功，未进行真机 UI、截图或日志验证。

### 修复：我的收藏在列表模式下仍显示网格/卡片布局（v1.1.0）

- **现象与根因**（`ui/ExtraScreens.kt`）：收藏页的漫画区已经通过 `ComicBrowserContent` 按 `prefs.viewMode` 切换网格/瀑布/列表，但「收藏的目录」区无论视图模式如何都固定渲染横向 `LazyRow` 的 `FavoriteFolderCard`；切到列表模式后目录仍是卡片，页面看起来仍是网格模式。
- **修复**：
  - `FavoritesScreen` 在 `prefs.viewMode == ViewMode.LIST` 时改用统一的单个 `LazyColumn`（`FavoritesListContent`），在同一列表中依次显示「收藏的目录」与「收藏的漫画」两个分区；目录使用新增的 `FavoriteFolderListRow`（`ui/ExtraPageCommon.kt`），漫画使用 `ComicBrowserListRow`，二者均为整行列表行。
  - `FavoriteFolderListRow` 缩略图高度为 `prefs.listCoverHeightDp`、宽高比 0.76，与文件夹/漫画列表封面高度规则一致；左侧显示目录封面、名称与所在位置，右侧保留爱心取消收藏，点击进入目录；与目录卡片共用 `rememberFavoriteFolderCover` 封面加载（80ms 防抖）。
  - 列表模式保留搜索（搜索结果中的页码/大小统计、空匹配提示）、漫画多选、取消收藏确认对话框、下载等操作；网格/瀑布模式继续使用原有横向目录卡片区与 `ComicBrowserContent`，尺寸规则不变。
- **已下载检查结论**（`ui/DownloadedScreen.kt`）：不存在同类问题，无需修改。顶层按目录分组由 `DownloadFolderContent` 依据 `prefs.viewMode` 切换：列表 → `LazyColumn` + `DownloadFolderRow`，瀑布 → `LazyStaggeredGrid` + `DownloadFolderTile`，网格 → `LazyVerticalGrid` + `DownloadFolderTile`；进入目录后的漫画由 `ComicBrowserContent` 按同一 `prefs.viewMode` 切换。两个层级都没有固定横向卡片区。
- **验证状态（按默认流程）**：`clean testDebugUnitTest assembleRelease` 成功，常规单测 **37/37 通过**（总 43 项，6 项 SMB 集成测试按环境变量跳过）；APK 签名、对齐与版本校验通过；仅覆盖安装到平板并确认成功，未进行真机 UI 自动化、截图或日志检查。

### 新增：设置页「关于」、在线更新与 GitHub 链接

- **关于栏（`ui/AppUpdateUi.kt` → `AboutSection`）**：在设置页最底部新增「关于」区块，卡片显示应用名与当前已安装版本（读取 `PackageManager`：如 `当前版本 v1.1.0`）；提供「自动检查更新」开关（默认关闭，持久化到 `SharedPreferences` 的 `yingye_update_prefs` / `auto_check_enabled`）、「立即检查」按钮。检查/下载时显示「正在检查更新…」「正在下载新版本 vX… xx%」进度；发现新版本可点「下载更新/重试下载」；下载完成可点「立即安装」；已是最新时显示「已是最新版本（v1.1.0）」；失败时显示可读错误原因。
- **GitHub 链接**：在设置页最底部新增「GitHub」区块与三个等宽按钮：**源代码**（`https://github.com/TomoyoIsPower/yingye`）、**问题反馈**（`/issues`）、**版本发布**（`/releases`）；点击通过系统浏览器打开，失败时 Toast 提示。
- **更新管理器（`data/AppUpdates.kt` → `AppUpdateManager`）**：
  - **检查**：访问 GitHub `repos/TomoyoIsPower/yingye/releases/latest`，忽略 draft/prerelease；按语义版本数值比较 Release tag 与当前 `versionName`（`1.1.0` 高于 `1.0.3` 则不视为更新）；只选择 GitHub Release 中的 https `.apk` 资源（优先 `YingYe-<版本>.apk`）；请求带 `User-Agent` 与 GitHub API 版本头，403/429/超时/网络错误转为中文提示。
  - **自动检查**：`AppUpdateManager.onAppLaunch(context)` 在 `App.kt` 的启动 `LaunchedEffect` 中调用；若开关开启则自动检查（发现更新直接下载）；用户在设置中打开开关时也会立即触发一次检查。关闭开关后，下次启动不再自动检查。
  - **下载**：IO 线程下载到应用私有目录 `files/updates/YingYe-<版本>.apk`，先写 `.part` 临时文件；校验资源大小、ZIP/APK 文件头（`PK`）及 GitHub API 提供时的 `sha256` digest，全部通过后原子替换；下载失败清理临时文件并保留「重试下载」。
  - **提醒安装**：下载完成（或启动检查时发现该版本 APK 已完整缓存）→ 全局弹出「更新已下载 / 萤页 vX.Y.Z 已下载完成，是否立即安装？」对话框（「立即安装 / 稍后」），由 `App.kt` 根部的 `AppUpdateDialogs()` 渲染，主页或设置页均可弹出；手动检查发现更新时弹出「发现新版本 vX」对话框（显示版本、大小、更新内容摘要，按钮「下载更新/稍后」）；关闭后「关于」栏仍保留下载/安装入口。
  - **安装**：`AndroidManifest.xml` 新增 `REQUEST_INSTALL_PACKAGES` 权限与 `androidx.core.content.FileProvider`（authority `${applicationId}.fileprovider`，映射 `res/xml/file_paths.xml` 的 `files/updates/`）；点「立即安装」时若尚未允许「安装未知应用」，先跳转系统 `ACTION_MANAGE_UNKNOWN_APP_SOURCES` 授权页，返回后 `MainActivity.onResume` 自动继续调起系统安装器；安装包仅通过带临时读权限的 FileProvider URI 交给系统安装器，由系统校验 APK 签名并让用户确认安装。
- **真机验证（1.1.0 前一次构建，Xiaomi Pad 25053RP5CC / Android 16）**：
  - 设置页底部可见「关于」「萤页 YingYe」「当前版本 v1.1.0」「自动检查更新」（默认关闭）、「立即检查」与 GitHub 三个按钮；
  - 点击「立即检查」成功从 GitHub 获取最新公开 Release（测试当时最新公开版为 1.0.3）并显示「已是最新版本（v1.1.0）」；
  - 打开自动检查开关（`checked=true`）后立即触发检查；强制停止并冷启动应用后，未手动点击检查即在设置页看到「已是最新版本（v1.1.0）」，证明启动自动检查生效；关闭开关并再次冷启动后状态为空、开关保持关闭（测试后已恢复为默认关闭）；
  - 三个 GitHub 按钮点击后均由系统浏览器（`com.android.browser`）打开，返回键回到设置页；全程无崩溃日志。
- **未在真机端到端验证的部分**：当前安装版本 1.1.0 不低于 GitHub 最新公开 Release（验证当时最新公开版为 1.0.3），无法在真机自然触发“发现新版本 → 下载 → 安装提示 → 系统安装授权”链路；下载与校验已由 `AppUpdateLogicTest` 的 5 项 JVM 单测覆盖（包括本地 HTTP 模拟下载成功+SHA-256/进度、校验失败清理 `.part`、版本比较、APK 资源选择、文件名/Release notes 摘要）；FileProvider 与安装授权流程为代码级实现，待发布高于 1.1.0 的版本后实测。

### 1.1.0 构建与验证

- **版本**：**1.1.0（versionCode 36）**；上一提交 `7772f8a`（1.0.3）之后的一批改动，按规则本批只升一次版本，本次发布提交包含全部改动。
- **构建**：`clean testDebugUnitTest assembleRelease` 成功（仅第三方 `lib7-Zip-JBinding.so`、`libandroidx.graphics.path.so` 原样打包提示）；常规单测 **37/37 通过**（`AppUpdateLogicTest` 5 项：版本比较、APK 资源选择、文件名/Release notes 摘要、下载校验成功/失败；`CoverCacheBudgetTest` 1 项：封面内存缓存预算；`CoverScalingTest` 1 项：封面等比缩放最长边且不放大；`SmbPathAndSettingsTest` 补充断言：列表文件夹副标题仅在有大小可显示时返回大小（显示→`1.0 KB`，关闭大小或 0 字节→空串）；列表封面高度断言：最小 60dp、最大 168dp、默认 103.2dp（最小/最大均为原 40–112dp 的 1.5 倍）；`ViewMode.STAGGERED` 显示标签断言为「瀑布」；`favoriteFolderCardWidthDp` 5 组断言：默认/极值下收藏目录卡片宽度（网格自适应列宽、瀑布列宽、列表封面高度×0.76）与共享卡片尺寸规则一致；`searchResultSubtitle` 7 组断言：页码/大小/位置开关组合、页数统计中与全空；`SmbLiveIntegrationTest` 1 项、`SmbZipLiveIntegrationTest` 5 项按环境变量跳过）。
- **APK**：`dist/YingYe-1.1.0.apk`，**60,699,155 字节**，SHA-256 `3625b5a7d8d66aee613c8c21d30f5370c64f786a0ccea90a4c254465e88a164a`；`aapt2` 确认 `com.yingye.comics` / versionCode **36** / versionName **1.1.0** / 应用名「萤页」/ 无 `android:debuggable`；清单含 `REQUEST_INSTALL_PACKAGES`；`apksigner` v2 通过（证书 SHA-256 `df691d41…`）；`zipalign -c -P 16 4` 通过。
- **真机（1.1.0 前一次构建）**：通过无线 ADB 在 Xiaomi Pad（25053RP5CC，Android 16 / SDK 36）覆盖安装该次 1.1.0 构建成功（保留数据）；验证顶部按钮坐标逐项相同、`插画-pixiv` 加载中帧顶部按钮全部存在、加载完成后 25 个子目录封面与 `1-test` 目录正常显示；「关于」栏、手动检查、自动检查开关持久化与启动自动检查、三个 GitHub 链接跳转浏览器均验证通过；测试后应用进程存活，`logcat` 无 FATAL/ANR/原生 abort。测试完成后平板回到主页，保持网格 + 名称升序显示设置，自动检查恢复为默认关闭。
- **1.0.3 真机补充**：同设备已在 1.0.3 上验证过按钮顺序、主页刷新提示、刷新后目录/归档封面缓存命中、网格与列表排序回顶、重复选择当前排序保持位置，以及 CB7/RAR 打开与缩略图加载中退出的并发回归（无崩溃日志）。
- **本轮未重复覆盖**：上述真机验证重点验证顶部栏修复与「关于」/在线更新/GitHub 链接；未在 1.1.0 上重新逐项回归 1.0.3 的排序回顶/封面缓存/阅读器场景（已在同设备 1.0.3 上验证通过）。新版本下载完成后的安装授权链路未在真机自然触发（发布 1.1.0 时最新公开版为 1.0.3，无更高版本可触发），详见上方“未在真机端到端验证的部分”。
- **本轮新增/修复功能的真机验证（1.1.0 前一次构建；页头对齐、图标颜色与点击反馈、卡片尺寸统一与收藏列表模式修复前，Xiaomi Pad 25053RP5CC / Android 16，2136×3200；该次真机验证的 APK 不是当前发布包）**：通过无线 ADB 安装本轮系列 1.1.0 构建（保留原有目录与阅读数据），逐项实测如下；该次构建已覆盖安装并冷启动复测。
  - **封面分辨率**：设置 → 存储与缓存 →「封面分辨率」最初显示 `720px`；点开下拉完整列出 `480px`、`600px`、`720px（默认）`、`840px`、`960px`、`1080px` 六档。选择 `600px` 后按钮变为 `600px`，Snackbar 显示「封面分辨率已设为 600px，旧尺寸封面缓存已清理」，缓存说明同步为「（600px 压缩小图，不清理）」，封面缩略图占用从旧的 `59.6 MB` 清空后按新尺寸重新统计为 `165.3 KB`；覆盖安装后冷启动仍保持 `600px`，主页 3 个目录封面正常加载，说明设置已持久化且封面按新尺寸重新生成。再选回 `720px（默认）` 后按钮恢复 `720px`，600px 旧缓存被清空（统计刷新为 `0 B` 并随页面加载重新累计），返回主页后 3 个目录封面正常加载，进入 `插画-pixiv` 与 `1-test` 均正常；测试结束保持默认 `720px`。
  - **BitmapFactory 回退路径**：真机首选 `ImageDecoder` 正常路径成功，未在真机上强制触发 `BitmapFactory` 回退；该回退的精确缩放由 `CoverScalingTest` 的 10 组 JVM 尺寸断言覆盖。
  - **关于页**：设置页底部「关于」栏显示「当前版本 v1.1.0」，页面文本无 `（36）` / `(36)`；「自动检查更新」开关保持关闭。
  - **显示控制条（1.1.0 前一次构建）**：主页、`插画-pixiv`、`1-test` 页的顺序均为 尺寸滑块 → **页码**（约 x=1631）→ **大小**（约 x=1761）→ **名称**（约 x=1891）→ 当前视图（约 x=2011，网格/列表），无旧的单独「名」按钮；「名称」「页码」「大小」文案与位置符合要求，四个按钮在 2136px 宽度下完整显示且不挤压滑块。
  - **大小开关（网格/卡片）**：`插画-pixiv` 默认可见 30 个 GB 大小角标（如 `5.85 GB`、`39.42 GB`、`103.47 GB`），点击「大小」后大小文本为 0 个、按钮变为未选中，再点恢复 30 个且数值一致；`1-test` 默认显示 4 本 104 页归档漫画的页数与大小（如 `104页`、`266.3 MB`），隐藏大小后大小文本 0 个，而 4 个 `104页` 与已读进度仍保留，恢复后再现（目录页 30 个角标数据来自上一构建；随后包含页码的构建复测了 `1-test` 的大小显隐）。
  - **页码开关（1.1.0 前一次构建）**：`1-test` 网格默认可见 4 个 `104页` 页数角标（CB7/CBR/CBT/RAR 四本 104 页漫画）、4 个大小角标与 4 个已读进度（`已读 83% / 0% / 0% / 86%`）；点「页码」后页数角标为 0 个、不显示「页数统计中…」，4 个大小角标（`266.3 / 265.3 / 269.3 / 266.1 MB`）与 4 个已读进度保留、按钮呈未选中淡色；再点恢复 4 个页数且大小/进度不变。
  - **列表视图（1.1.0 前一次构建）**：在 `1-test` 列表默认 `104页 · 266.3 MB · 已读 83%`、`104页 · 265.3 MB · 已读 0%` 等；关闭「页码」后为 `266.3 MB · 已读 83%` 等（仅移除页数）；再关闭「大小」后仅 `已读 83%` 等；恢复大小 → `266.3 MB · 已读 83%`，恢复页码 → `104页 · 266.3 MB · 已读 83%`，无多余分隔符，已读进度始终保留；随后切回网格正常。
  - **列表文件夹行与大小（1.1.0 前一次构建）**：`插画-pixiv` 切到列表，默认可见 11 个文件夹大小（`5.85 GB`、`1.04 GB`、`6.43 GB` 等），文件夹行只显示「名称 + 大小」，全页没有「长按可多选…」文本；点「大小」后大小文本为 0、文件夹标题仍保留且没有操作提示；恢复大小后 11 个大小恢复、仍无提示。`1-test` 列表第一行文件夹标题后不再有任何提示，4 本归档漫画仍显示 `104页 · 266.3 MB · 已读 83%` 等完整文本。
  - **页码开关持久化（1.1.0 前一次构建）**：关闭「页码」后状态为页数 0、大小 4、已读 4；强制停止并冷启动，进入 `插画-pixiv → 1-test` 后仍为网格、页数角标 0 个、大小 4 个、已读 4 个，确认 `show_pages=false` 已持久化；再点「页码」恢复 4 个页数，返回 `插画-pixiv` 与主页，主页 3 个目录封面正常加载、控制条顺序完整。
  - **大小滑块保持当前视图（1.1.0 前一次构建）**：`插画-pixiv` 网格 → 列表后，在列表视图拖动「大小」滑块：向右拖动后视图按钮仍为「列表」，相邻文件夹标题垂直间距由 `252px` 增至 `275px`；反向拖动后仍为「列表」、间距 `244px`；再次向右补偿微调到初始大小，间距回到 `252px`、视图仍为「列表」。随后切回网格正常，`1-test` 网格/列表切换及页数/大小/已读仍正常。
  - **列表模式卡片尺寸（1.1.0 前一次构建）**：`插画-pixiv` 列表实测相邻文件夹行标题中心距（行距）：初始及恢复后为 `359px`；滑块拖到最左端后为 `222px`、拖到最右端后为 `490px`，三档下视图始终保持「列表」，卡片、封面、名称与大小文本完整显示；随后将滑块调回初始大小，行距回到 `359px`，再切回网格并返回主页。单测断言 `listCoverHeightDp` 最小 `60dp`、最大 `168dp`、默认 `103.2dp`（原最小 40dp、最大 112dp 的 1.5 倍）。
  - **紧凑控制条与搜索交互（1.1.0 前一次构建的真机验证记录）**：
    - **控制条**：主页/目录页显示「卡片大小」滑块 → 页码 · 大小 · 名称 · 视图；放大截图确认 3 个「·」分隔符均可见（UI 无障碍树因合并只暴露其中 1 个「·」节点），色块紧凑且仅比文字略大。「名称」在网格模式点击可隐藏/恢复 3 个目录标题；切到列表模式后放大截图确认「页码 / 大小 / 名称」均有主色背景块（修复列表模式名称无背景）。视图菜单选项为「网格 / 瀑布 / 列表」，选择「瀑布」后按钮文字为「瀑布」，页面不再出现「瀑布流」；`ViewMode.STAGGERED` 标签单测断言通过。
    - **主页搜索**：点击搜索后编辑框 `[821,92][1521,212]`（宽 700px = 280dp；无障碍节点高度 120px，视觉胶囊高 28dp），标题「萤页」保留在左侧 `[200,93][320,173]`；搜索按钮 `[1551,122][1611,182]` 与编辑框中心同为 y=152，编辑框右界 1521 小于按钮左界 1551；快捷入口与下方控制条（y≈330）保留且不重叠。`BasicTextField` 能正常聚焦/输入，输入 `CB` 后显示「匹配的漫画（3）」及 `104页`、大小角标与位置 `插画-pixiv / 1-test`；关闭搜索后恢复 3 个目录封面与空搜索状态。
    - **目录页搜索**：`1-test` 搜索时标题「1-test」保留在左侧 `[140,119][289,185]`，搜索框 `[821,92][1521,212]`，输入 `CB` 仍命中 CB7/CBR/CBT 并显示 `104页`、大小与已读进度；紧凑按钮「页码 / 大小 / 名称」在搜索结果中可独立关闭与恢复（页码 3→0→3、大小 3→0→3、名称 3→0→3，其余信息保留）；关闭搜索后恢复正常目录（4 本归档漫画 + 1 个子目录）。
    - **长目录名**：子目录 `(AI's Neko) Aether x Chiori [AI Generated]` 正常显示时标题 `[140,119][1180,185]`；搜索激活后标题仍保留并限制为 `[140,119][801,185]`，截图可见末尾省略 `(AI's Neko) Aether x Chi...`，与搜索框（左界 821）间距 20px 且无重叠；下方控制条从 y≈235 起，未被遮挡。
    - **历史记录（共用页头抽检）**：搜索时标题「历史记录」保留在 `[205,104][405,170]`，紧凑搜索框 `[1186,97][1886,217]`，搜索按钮 `[1916,127][1976,187]`，控制条从 y≈240 起；输入 `CB` 命中 CB7 并显示 `104页`、`266.3 MB`，关闭搜索后恢复 5 条常规历史列表。
    - **版本与收尾**：设置底部「关于」显示「当前版本 v1.1.0」，无 `（36）` / `(36)`，自动检查更新保持关闭；强制停止并冷启动后主页仍为网格、3 个目录封面与页码/大小/名称高亮开启（`720px`、初始滑块档位）；`logcat` 无 `FATAL EXCEPTION`、`ANR` 或原生 abort，应用进程存活；平板已恢复原息屏超时 `120000ms` 并关闭临时常亮。
  - **收尾与测试中发现并修复的问题**：本轮测试中（修复前的首版含封面分辨率 APK）选择 `600px` 后，缓存说明仍固定写「720px 压缩小图」，且 `cacheUsage` 未刷新（仍显示旧 `59.6 MB`）；已在 `SettingsScreen.kt` 改为动态显示 `<当前>px` 并在切换后异步刷新统计，重建 APK 并覆盖安装后复测通过。该次构建测试结束后应用停在主页（网格、名称升序、页码/大小/名称显示开启、`720px` 默认、滑块大小恢复到初始档位），应用进程存活，`logcat` 无 `FATAL EXCEPTION`、`ANR` 或原生 abort；平板已恢复原息屏超时 `120000ms` 并关闭临时常亮。
- **发布状态**：本批改动对应 1.1.0 正式版（版本号 1.1.0 / versionCode 36）。发布采用 GitHub Release 草稿流程：草稿不会公开，需由维护者手动执行 Publish release；在此之前最新公开版本为 **1.0.3**。

---

## ★ 1.0.3：修改漫画排序后自动回到列表顶部；主页新增刷新按钮并统一顶部按钮顺序

- **用户反馈**：在列表/网格/瀑布中修改漫画排序方式（名称/修改时间/大小，升序/降序）后，当前列表仍停留在原来的滚动位置，不会跳回最顶层。
- **根因**：目录页三个 Lazy 状态以 `(directory.id, currentPath, viewMode)` 为 key，首页三个列表使用各自默认滚动状态；排序字段或升降序变化只会重新计算条目顺序，不会重建或重置滚动状态，所以原来的 `firstVisibleItemIndex` 仍被保留。
- **修复**：
  1. **目录页（`ui/DirectoryScreen.kt`）**：顶部 `SortMenuButton` 检测到排序字段或升降序变化时，保存偏好后设置待重置标记并递增 `scrollResetTick`；恢复滚动位置的 `LaunchedEffect` 以该 tick 为 key 重启，优先执行回到顶部：将当前路径 + 视图模式的 `savedScroll` 与仓库持久化滚动位置都写为 `(0, 0)`，等一帧后对当前视图（列表 `LazyListState` / 瀑布 `LazyStaggeredGridState` / 网格 `LazyGridState`）执行 `scrollToItem(0, 0)`。这样旧的“恢复上次位置”协程被取消，不会再把列表拉回原处；若加载中修改排序，标记会保留到加载完成后执行。
  2. **首页书架（`ui/LibraryScreen.kt`）**：`DirectoryGrid`、`DirectoryStaggered`、`DirectoryList` 分别显式持有 `rememberLazyGridState` / `rememberLazyStaggeredGridState` / `rememberLazyListState` 并传给列表；以 `prefs.sortField`、`prefs.sortAscending` 为 key 的 `LaunchedEffect` 在排序变化后对当前列表调用 `scrollToItem(0, 0)`。
- **触发范围**：只有排序字段（名称/修改时间/大小）或升/降序改变时触发滚顶；尺寸滑块、名称显示开关、网格/瀑布/列表切换等其他显示偏好不会强制回顶。重复点击当前已选中的同一排序选项不改变顺序，也不会触发回顶；搜索结果列表和阅读器缩略图条不受影响。
- **主页刷新按钮与顶部按钮顺序统一（`ui/LibraryScreen.kt`）**：
  - **用户反馈**：主页右上角按钮顺序与子目录不一致，且主页没有刷新按钮。
  - **按钮顺序**：主页顶部栏调整为与子目录一致：**搜索 → 排序（有目录且已加载时显示）→ 下载管理 → 刷新 → 设置**（此前为 搜索 → 下载管理 → 排序 → 设置）。
  - **新增刷新按钮**：位于下载管理与设置之间，使用刷新图标、`contentDescription = "刷新"`；加载中或刷新执行中禁用，避免重复触发。
  - **刷新行为（与子目录刷新一致）**：在 IO 线程重新读取目录列表（`repo.loadDirectories()`），并对所有目录调用 `repo.invalidateDirectoryIndex()` 使档案索引失效；随后更新书架目录数据并递增 `refreshTick`。`refreshTick` 仅作为排序元数据 `LaunchedEffect` 与全局搜索的 key，使按修改时间/大小排序的元数据与搜索结果重新计算；刷新完成后 Snackbar 提示「已刷新书架」。
  - **封面缓存一致（修复）**：此前主页刷新会调用 `repo.clearCoverCaches()` 清空全部封面缓存，并把 `refreshTick` 作为主页目录封面 `produceState` 的 key；结果主页刷新连带清掉了子目录的 `folder:` 封面缓存，进入子目录时每个封面都会重新加载，而封面选择是稳定算法（`stableIndex`），重新生成后仍是同一张；子目录刷新（`reloadTick++`）只重新浏览当前目录，不清封面缓存、也不重建已有封面状态。现在主页刷新已移除全局清封面缓存和封面 `refreshTick` key：两侧刷新都只刷新当前页数据、不触碰封面缓存，因此进入子目录时封面直接命中缓存、不会重新加载，主页已有封面也不会因刷新而闪烁。封面保持稳定选择策略；如需更新封面可在设置中清理缓存或设置自定义封面。
  - **不改变滚动位置**：刷新不改变排序，也不会触发排序回顶逻辑；当前滚动位置保持不变。
- **验证**：`clean testDebugUnitTest assembleRelease` 成功（仅第三方 `lib7-Zip-JBinding.so`、`libandroidx.graphics.path.so` 原样打包提示）；常规单测 **30/30 通过**；`aapt2` 确认为 `com.yingye.comics` / versionCode **34** / versionName **1.0.3** / 应用名「萤页」/ 无 `android:debuggable`；`apksigner` v2 通过（证书 SHA-256 同前）；`zipalign -c -P 16 4` 通过；APK 大小 **60,567,443 字节**、SHA-256 见顶部表格。
- **未在 Android 真机/模拟器验证**：当前无 ADB 设备/模拟器，本次为代码级实现 + 编译/单测验证。请在 Pad 上覆盖安装 1.0.3 后测试：① 首页书架与本地/SMB 目录页在网格、瀑布、列表三种视图下向下滚动较深后，分别切换名称/修改时间/大小以及升序/降序，确认每次排序变化后立即回到最顶层；② 重复选择同一排序不出现异常；③ 修改排序后退出再进入该目录、或从阅读器返回，不应恢复到旧的滚动位置；④ 滚动位置恢复、切换视图/目录、进入阅读器后返回等原有行为保持不变；⑤ 主页顶部按钮顺序应为「搜索 → 排序 → 下载管理 → 刷新 → 设置」，与子目录一致；点击刷新后按钮在刷新期间禁用并出现「已刷新书架」提示，排序元数据与搜索结果重新计算，当前滚动位置保持不变；⑥ 主页刷新后进入任意子目录，子目录封面不应全部重新加载（直接使用已有缓存），与在子目录页刷新后再进入其下级目录时封面不重新加载的行为一致；两侧刷新后已有封面均不应闪烁或重新出现加载占位。

---

## ★ 1.0.2：多格式归档、散图目录、稳定性与固实 CB7 性能修复

> 说明：1.0.2 是已提交发布的版本（提交 `ed3e5b3`，versionCode 33），包含上次 Git 提交 `abe3443`（1.0.1）之后的多格式归档、散图目录、闪退修复与固实 CB7 优化；当时开发过程中误标的 1.0.3/1.0.4 本地临时包已统一归并为 1.0.2。本次顶部新增的 1.0.3（versionCode 34）是之后的新一批更新（排序回顶、主页刷新与顶部按钮统一、刷新时封面缓存处理一致）。

### 新增一：RAR/CBR、7z/CB7、TAR/CBT 漫画归档支持（本地 + SMB）

- **新增归档引擎**：引入 `com.sorrowblue.sevenzipjbinding:7-Zip-JBinding-4Android:16.02-2.03`（LGPL-2.1，包含 arm64-v8a / armeabi-v7a / x86 / x86_64 原生库）。APK 由约 50.4MB 增至约 60.6MB；`zipalign -P 16` 校验通过。
- **格式识别（`data/Archives.kt`）**：`ComicNames.isComicArchiveName` 支持 `.zip/.cbz/.rar/.cbr/.7z/.cb7/.tar/.cbt`；新增 `isZipArchiveName` 与 `ComicArchiveFormats.detect(file)`（ZIP/RAR4/RAR5/7z/TAR 魔数探测，失败回退扩展名），并有纯 JVM 单测。RAR4 与 RAR5 都支持；不支持分卷、加密归档、`tar.gz/.tgz`。
- **本地新格式（`data/SevenZipArchiveSource.kt`）**：7-Zip 引擎打开 RAR/RAR5/7z/TAR，列出图片条目并按自然顺序排序；`openEntry` 按页解压（非固实时 `extractSlow`），固实时走页缓存（见下）。本地 ZIP 仍走原 `ZipArchiveSource`；本地新格式首次打开/封面会整本复制到 `local_books` 缓存后解析。
- **SMB 新格式（`data/SmbSevenZipArchiveSource.kt`）**：实现 `SmbSevenZipInStream : IInStream`，通过 SMBJ 会话按需 `seek/read` 远程归档并由 7-Zip 引擎只取所需数据；封面、页数、搜索索引、下载路径均已接入。
- **界面提示**：本地/多选导入、空书库/空目录、阅读器远程打开提示等更新为支持格式说明。
- **真实测试归档（已保留于 `E:\插画-pixiv\1-test\`，源文件夹与归档均未删除）**：
  - `CBR.cbr`：RAR4（WinRAR 6.24 `Rar.exe -ma4 -m1`），278,142,519 字节；
  - `RAR.rar`：RAR5（WinRAR 7.30 `-ma5 -m1`），279,070,682 字节；
  - `CB7.cb7`：7z（`7z a -t7z -mx=1`，默认固实），279,229,661 字节；
  - `CBT.cbt`：未压缩 TAR（`tar --format=ustar`），282,337,280 字节；
  - 四者均由源文件夹 `(AI's Neko) Aether x Chiori [AI Generated]`（104 张 JPG，约 282MB）生成，归档内含该文件夹及 104 张图片。

### 修复二：7-Zip 原生归档在缩略图后台解码时被并发关闭导致闪退

- **用户反馈（`temp/error.txt`）**：Xiaomi Pad（Android 16）原生 abort：`FORTIFY: pthread_mutex_lock called on a destroyed mutex`。堆栈为 `SmbSevenZipArchiveSource.openEntry → InArchiveImpl.extractSlow → RAR5 解码 → CPPToJavaProgress::SetCompleted → JBindingSession::beginCallback → pthread_mutex_lock`，上层调用者是 `PageDecoder.decodeThumbnail`（缩略图条 `PageThumbnail` 协程）。
- **根因**：阅读器缩略图条在 `Dispatchers.IO` 上执行原生解压时，退出/销毁阅读器触发 `onDispose { archive?.close() }`；`openEntry` 有 `ioLock`，但 `close()` 未取得同一把锁，原生会话被并发销毁，后续进度回调访问已销毁 mutex 导致进程 abort。
- **修复**：`SmbSevenZipArchiveSource` 与 `SevenZipArchiveSource` 的 `openEntry`/`close` 共用 `synchronized(ioLock)`，关闭会等待当前原生调用结束，`closed` 在同一锁内检查/设置且重复关闭幂等；`ReaderScreen` 的 `onDispose` 改为后台守护线程 `reader-archive-close` 执行 `close()`，不阻塞主线程。
- 影响范围：本地/SMB 的 RAR、CBR、7z、CB7、TAR、CBT；ZIP/CBZ 与散图目录不使用该原生会话。

### 修复三（性能）：固实 CB7（7z）随机跳页久等、网速打满、缩略图加载极慢

- **现象**：浏览 SMB 上测试 `CB7.cb7` 时点击滑块跳到随机页，平板网速持续约 16MB/s，当前页长时间黑屏转圈；当前页出现后缩略图仍很慢；其他格式正常。
- **根因**：桌面探测确认 `CB7.cb7` 的 `PropID.SOLID = true`（默认 7z 为固实归档；测试 `RAR.rar`/`CBR.cbr` 为非固实，`CBT` 为 TAR 无 solid）。固实归档内部任意一页都必须从压缩块开头顺序解压；原实现对每次 `openEntry` 调 `extractSlow(index)`，于是当前页、相邻页后台预载、每个缩略图都各自从归档头重新读取并解压，且被 `ioLock` 串行排成一长队 → 同一段数据被反复下载/解压、带宽打满、页面与缩略图越等越久；非固实 RAR/CBT 可直接定位条目，所以不受影响。
- **修复（`data/SolidArchivePageCache.kt` + 两个 7-Zip 归档源）**：
  - 检测到 `archiveSolid == true` 且阅读时提供页缓存目录，`openEntry` 不再各页调用 `extractSlow`；首次取页只启动一个后台线程，调用一次 `archive.extract(全部缺失页索引, false, callback)` 顺序解压。
  - 回调每解完一页立即把完整字节写入独立缓存文件（先写唯一 `.part` 再改名）；当前页读取、相邻页预载、所有缩略图都等待/读取同一份页缓存，不再重复从归档头解压；每完成一页唤醒等待者，目标页一就绪立即可显示，其余页继续在后台顺序完成缓存。
  - 缓存位置：SMB 固实归档写入 `smb_pages`，本地固实归档写入 `local_books`，文件名为 `sha1("solid:<comicId>:<size或本地归档长度>")_<page>.bin`，参与既有缓存容量统计、LRU 裁剪与「清理缓存」；再次打开同一本已完整缓存的固实 CB7 时随机跳页/缩略图直接命中本地磁盘缓存，零网络读取。
  - 非固实 RAR/CBR/TAR 仍走原有 `extractSlow` 按页直接读取，无额外解压/磁盘缓存开销。封面/页数统计仍只读取所需第一页或目录，不触发整本提取。
  - 边界处理：快速重新进入同一本归档时新旧解压任务使用各自唯一 `.part` 且不覆盖已完成缓存；损坏缓存会被删除重建；关闭时 `markClosing()` 先唤醒等待者，再等待正在运行的 `archive.extract` 结束后关闭原生会话，避免前面已修复的并发 close 闪退。
- **固实归档的固有限制**：首次打开或首次访问尚未缓存的页时，7-Zip 必须先顺序解压到该页（CB7 首次会有一次顺序读取/解压等待；页面按顺序陆续产生缓存）；完整缓存后随机跳转与缩略图才即时。100% 消除首次顺序等待需要非固实重打包，不能在固实归档上实现。

### 新增四：散图目录当作漫画阅读（本地 + SMB）

- 进入任一本地/SMB 目录时，当前目录直属的散装图片（jpg/jpeg/png/webp/bmp/gif/apng/avif/heif/heic）按自然顺序聚合成「目录名（散图）」虚拟漫画卡片（副标题「本目录散图 · N 张」），与压缩包并列展示；纯散图文件夹也会用首张散图作文件夹封面。
- 新增 `data/ImageFolderArchiveSource.kt`（本地 SAF 与 SMB 两个归档源）；`ComicRef` 新增 `COMIC_KIND_LOOSE` 与 `looseDir` 并持久化到历史/收藏/下载记录。散图漫画复用现有阅读器：单/双页、连续滚动、双向跟手、过渡动画、自动翻页、进度、收藏/历史、缩略图条、动态 WebP/GIF/APNG 全部可用。
- 下载「（散图）」漫画时按自然页序流式打包为 `.zip`；只聚合当前目录直属图片，不递归合并子目录；全站搜索索引仍只覆盖归档文件（目录内搜索可筛出散图条目）。

### 1.0.2 验证

- `clean testDebugUnitTest assembleRelease` 成功无警告（仅提示第三方 `lib7-Zip-JBinding.so` 原样打包）；常规单测 **30/30 通过**。
- **真实归档桌面校验**（桌面版 7-Zip-JBinding 16.02-2.01）：
  - `ArchiveVerify`：CBR=Rar（RAR4）、RAR=Rar5、CB7=7z、CBT=tar；各 **104 页**，自然排序首张 `001__1.jpg`/次张 `002__2.jpg`/末张 `104__104.jpg` 正确；每本抽测第 1、52、104 页与源 JPG 逐字节一致（`ALL_ARCHIVES_VERIFIED_OK`）。
  - `SolidExtractProbe`（针对固实缓存方案）：`CB7.cb7` 的 `archiveSolid=true`、`selected=104`、一次 `extract` 触发 `callbacks=104` 且索引升序、`pagesExtracted=104`、全部页与源 JPG 逐字节一致（`ALL_SOLID_PAGES_MATCH=true`，桌面单次提取约 10.2 秒）。
- `aapt2`：`com.yingye.comics` / versionCode **33** / versionName **1.0.2** / 应用名「萤页」/无 `android:debuggable`；`apksigner` v2 通过（证书 SHA-256 同前）；`zipalign -c -P 16 4` 通过；APK 内含 4 个 ABI 的 `lib7-Zip-JBinding.so`；APK 大小 **60,551,059 字节**、SHA-256 见顶部表格。
- **未在 Android 真机/模拟器验证**：当前无 ADB 设备/模拟器；以上为 Android 编译、JVM 单测、真实归档桌面 7-Zip 引擎校验及代码级验证。请在 Pad 上覆盖安装最终 1.0.2 后测试：① SMB/本地 CB7 打开后滑块直接跳到随机页：首次应只有一次顺序读取/解压，当前页尽早出现且缩略图/相邻页共享缓存、不再反复打满带宽；再次打开/再次跳页应直接命中磁盘缓存；② 验证 CBR/CB7/CBT/RAR 各 104 页、翻页/封面/进度/动态图正常；③ 打开归档唤出缩略图条并快速返回退出，确认不再闪退；④ 回归散图目录、ZIP/CBZ、无动画点击不闪黑、滑块/缩略图跳页即时响应。

---

## ★ 1.0.1：修复「翻页过渡动画 = 无」点击翻页闪黑，同时保持滑块/缩略图跳页即时响应

- **现象**：翻页过渡动画选择「无（直接翻页）」后，点击屏幕翻到下一页时，新页出现前会短暂黑屏、画面闪一下（暖纸背景下表现为闪一下背景色/转圈）。
- **根因**：`PageTransition.NONE` 点击翻页直接调用 `pagerState.scrollToPage(target)` 瞬时跳页；HorizontalPager/VerticalPager 默认不预组合相邻页，目标页的 `ReaderPage` 在跳转发生后才首次进入组合，此时页面尚未解码，`produceState` 初始值是 `PageLoadState.Loading`（显示转圈/露出 `ReaderBackground` 深墨背景），等异步解码完成后才显示图片，于是产生短暂黑屏/闪烁。其它过渡使用 `animateScrollToPage`，动画期间目标页已在后台组合加载，所以问题不明显。
- **修复（`app/src/main/java/com/yingye/comics/ui/ReaderScreen.kt`）**：
  1. 新增 `preloadSpread(spread)`：在 `Dispatchers.IO` 上先把目标 spread 的全部页面（单页 1 页；双页/双页带封面最多 2 页）通过 `PageDecoder.decode` 解码进内存缓存；解码期间**旧页保持可见**，完成后才调用 `pagerState.scrollToPage(target)` 瞬时切换。新创建的 `ReaderPage` 首帧 `cachedPage` 同步命中缓存，直接进入 `Ready`，不再经过 `Loading` 黑帧。
  2. 点击翻页 `goToSpread` 的 `PageTransition.NONE` 分支接入上述预载；其它过渡仍使用 `animateScrollToPage`，行为不变。`goToSpread`/`jumpToPage` 移入 `BoxWithConstraints` 作用域以使用当前视口对应的 `targetEdge`；点击手势的 `pointerInput` 同步加入 `targetEdge` 作为 key，旋转/尺寸变化后仍使用正确的解码尺寸。
  3. **滑块/缩略图/页码跳页不等待预载（修复同版本早期构建的回归）**：`preloadSpread` 只用于相邻点击翻页（`goToSpread` 的 NONE 分支）。进度条释放、缩略图与页码跳转调用的 `jumpToPage` 恢复 1.0.0 的立即 `pagerState.scrollToPage(sp)`，绝不等待远处目标页解码完成——否则会出现“滑块已经移到中间/结尾，但页面要等目标页解码完成才切过去（约 1–2 秒延迟）”的回归。跳转后由新进入组合的 `ReaderPage` 自行异步解码显示；这条路径恢复原有即时切页手感。
  4. 新增相邻页后台预载：`LaunchedEffect(currentSpread, ...)` 在当前页稳定约 180ms 后，在 IO 线程预解码前后相邻 spread，使之后的点击（含「无动画」）通常可直接命中缓存瞬时切换，拖动与滑动过渡也更顺；换页/离开阅读器时旧预载协程自动取消，取消/失败不阻塞跳转（解码失败仍正常跳到错误占位提示）。后台预载不参与 `jumpToPage` 的同步等待，不影响滑块远距离跳页的响应速度。
- **版本**：升级为 **1.0.1（versionCode 32）**，其它功能与 1.0.0 相同；1.0.1 使用同一发布证书，可直接覆盖安装 1.0.0 正式包。
- **验证**：clean 构建（`testDebugUnitTest assembleRelease`）成功无警告；常规单测 **28/28 通过**；`aapt2` 确认为 `com.yingye.comics` / versionCode 32 / versionName 1.0.1 / 应用名「萤页」且无 `android:debuggable`；`apksigner` v2 通过（证书 SHA-256 同 1.0.0）；`zipalign` 通过；正式 APK 大小 **50,342,765 字节**、SHA-256 见顶部表格。最终本地 1.0.1 包同时包含两项修复：无动画点击翻页不闪黑 + 滑块/缩略图跳页立即切换。**本次环境无 ADB 真机/模拟器，未做真机验证**：请覆盖安装 1.0.1 后测试：① 过渡选「无」点击前后翻页，确认无黑屏闪烁、画面直接切换；② 新开从未读过的漫画，拖动底部滑块到中间/结尾，松手后页面应立即切到目标页（最多显示短暂加载指示，不再等 1–2 秒）；③ 单页/双页/双页带封面、左右/上下/双向模式；④ 本地与 SMB 书源、静态页与动态 WebP；⑤ 缩略图/页码跳转；⑥ 其它过渡动画仍正常。

---

## ★ 1.0.0：正式定名「萤页」、夜读琉璃启动图标、包名迁移与 SMB 默认清理

1. **品牌定名「萤页」**：
   - 应用显示名 `app_name` 由旧品牌改为 **萤页**（桌面/最近任务/系统应用信息显示为「萤页」）。
   - 首页标题栏、后台下载通知标题/内容/渠道描述、相关注释中的可见旧品牌文案统一改为「萤页」；内部类名、主题名、SharedPreferences 键名等不影响用户与资源的内部标识保留，避免无意义改动。
2. **启动图标采用 20 款概念中的 08「夜读琉璃」**：
   - 由该方案 SVG 拆分并生成 Android 自适应图标：`mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_bg.png`（深靛/橙/紫/青光晕全出血背景）与 `ic_launcher_fg.png`（透明前景：磨砂玻璃面板、线框摊书与发光琥珀书签，缩放到自适应安全区）。
   - `mipmap-anydpi-v26/ic_launcher.xml`、`ic_launcher_round.xml` 改为引用 `@mipmap/ic_launcher_bg` / `@mipmap/ic_launcher_fg`；新增 `mipmap-anydpi-v33` 变体，额外包含 `<monochrome>` 引用 `drawable/ic_launcher_monochrome.xml`（摊开书页+书签单色矢量，仅供 Android 13+ 主题图标使用；API 28–32 不解析该标签）。
   - 旧 `drawable/ic_launcher_foreground.xml` 已删除；`ic_launcher_background` 颜色更新为 `#151B31`。概念素材仍在 `design/app-icons/`。
3. **包名迁移 `/ 应用身份`**：`namespace` 与 `applicationId` 均改为 **`com.yingye.comics`**；Kotlin 主代码与测试的包声明/import 全部迁移到 `com.yingye.comics.*`（源码目录移动到 `app/src/{main,test}/java/com/yingye/comics`），AndroidManifest 的 Activity/Service 相对类名、通知 Action 常量同步使用新包名。旧包名应用与数据不会自动迁移；1.0.0 为新包首次安装。版本设为 **1.0.0 / versionCode 31**。
4. **SMB 默认信息全部清除**：
   - `SmbDefaults`：`HOST`、`SHARE`、`START_PATH`、`USERNAME`、`PASSWORD` 全部为空字符串；仅保留通用协议端口 `PORT="445"`。安装包中不再内置任何服务器 IP、共享/路径、账号或密码。
   - SMB 导入对话框：服务器地址/共享名/目录/用户名/密码默认全空，由用户手动填写；共享自动探测只列实际探测到的共享盘符，不再硬塞默认共享 E/F；地址错误提示改为通用示例（nas.local 或局域网 IP），不包含真实内网地址。
   - 相关单测改为断言全部默认敏感字段为空；README 中旧测试凭据与含密码的示例命令已清除（真实 SMB 可选测试需通过本地环境变量自行注入，不随仓库/安装包分发）。
5. **验证**：
   - clean build 成功、无警告；常规单测 **28/28 通过**（新包名下：ArchiveLogicTest 7、AutoTurnTest 4、DirectoryNavigationTest 3、ReaderLayoutTest 3、SearchSortTest 4、SmbPathAndSettingsTest 7），真实 SMB 可选测试按环境变量跳过。
   - `aapt2 dump badging` 确认 `package: name='com.yingye.comics' versionCode='31' versionName='1.0.0'`、`application-label:'萤页'`、launchable activity `com.yingye.comics.MainActivity`、icon 指向 `res/mipmap-anydpi-v26/ic_launcher.xml`；资源表确认 `mipmap/ic_launcher_bg`/`fg` 与 `drawable/ic_launcher_monochrome` 已打包。
   - `apksigner verify --print-certs` v2 通过；APK 二进制扫描确认旧包名、旧 IP、旧密码均无残留（常量池中个别同名短词为第三方依赖自带语言/公共后缀词表，非 SMB 默认值）。
   - **未真机验证**：请在 Pad 上全新安装 `YingYe-1.0.0.apk`（正式包；先卸载此前 debug 测试包），确认桌面图标为夜读琉璃自适应样式、应用名「萤页」、主题图标（如系统支持）正常；检查 SMB 导入默认全空、手动填写后连接下载可用；旧版本数据不会自动带到新包。

### 1.0.0 同版本补充更新：记住最近一次成功的 SMB 连接信息（versionName 1.0.0 / versionCode 31 保持不变）

- **首次/后续成功导入时保存**：`SmbImportDialog.connectAndAdd()` 在 `SmbBrowser.list()` 验证与 `repo.addSmbDirectory()` 都成功后，调用 `repo.saveSmbLastConnection(...)`；连接失败或目录不可读不会写入/覆盖记录。
- **保存内容**：`SmbLastConnection(host, port, share, username, password)`，存入应用私有 SharedPreferences `yingye_smb_last_connection_v1`。该数据结构**刻意不包含目录/路径字段**；密码与已添加的 SMB 目录一样仅以应用私有明文保存，不写入 APK 默认值、不打印日志、不随构建分发。
- **下次打开自动回填**：再次打开「从 SMB 2/3 导入」时，`repo.loadSmbLastConnection()` 自动回填**服务器地址、共享盘符/共享名、用户名、密码**（密码仍默认掩码显示；端口随之恢复，标准为 445）；若记得的主机名存在，会自动尝试探测可用共享盘符。
- **路径除外**：目录输入框 `directory` 每次打开始终初始化为空字符串；保存逻辑与偏好 key 中均不存在目录/路径，用户必须重新填写或选择目标目录（切换共享时也继续清空目录）。
- **无记录时**：全新安装或从未成功导入过，所有字段仍保持空白（`SmbDefaults` 仍全部为空，无内置 IP/账号/密码/路径）。
- 验证：同版本构建成功无警告；常规单测 28/28 通过；`aapt2` 仍为 `com.yingye.comics` / versionCode 31 / versionName 1.0.0 / 应用名「萤页」；`apksigner` v2 通过；APK SHA-256 见顶部表格。**未真机验证**：请安装正式包 `YingYe-1.0.0.apk`（若此前装过 debug 同版本包需先卸载，签名不同），用有效 SMB 账号首次完整添加目录后关闭；再次点「SMB 2/3」确认主机/共享/用户名/密码已回填且目录为空；测试切换共享或改密码再次成功导入后记录更新；测试连接失败时不会覆盖上一次成功记录，以及重启应用后记录仍保留。

### 正式签名打包（release，版本保持 1.0.0 / versionCode 31）

- **发布密钥**：项目 `.signing/yingye-release.p12`（PKCS12，别名 `yingye`，RSA 4096，`SHA256withRSA`，有效期 10000 天）；口令与别名存于 `.signing/keystore.properties`。`.signing/`、`keystore.properties`、`*.jks/*.keystore/*.p12` 已加入 `.gitignore`，不进入 APK/安装包/README 内容，也不会随任何交付 ZIP 分发。**请离线妥善备份 `.signing/` 整个目录**：后续升级必须用同一发布密钥签名，遗失后无法找回，也无法覆盖升级已安装用户。
- **Gradle 配置**：`app/build.gradle.kts` 的 `signingConfigs.create("release")` 从 `.signing/keystore.properties` 读取签名信息；`buildTypes.release` 使用该签名、`isDebuggable = false`、`isMinifyEnabled = false`（不开启 R8 混淆/压缩，避免影响 SMBJ 等反射路径；APK 因此比 debug 包小约 27MB 但未做代码压缩）。
- **构建**：`.\gradlew.bat --no-daemon testDebugUnitTest assembleRelease`，输出 `app/build/outputs/apk/release/app-release.apk`，复制交付为 `dist/YingYe-1.0.0.apk`；dist 中已移除旧 debug 包。
- **正式包验证**：
  - `aapt2 dump badging`：`package: name='com.yingye.comics' versionCode='31' versionName='1.0.0'`、`application-label:'萤页'`、icon 指向编译后的自适应图标资源；`aapt2 dump xmltree AndroidManifest.xml` 确认**不含 `android:debuggable` 属性**（release 非 debuggable）。
  - `apksigner verify --verbose --print-certs`：Verifies；APK Signature Scheme v2 = true；单签名证书 `CN=YingYe, OU=Mobile, O=YingYe, L=Shanghai, ST=Shanghai, C=CN`，SHA-256 指纹 `df691d41c01419c964efb8108faf48183c71ba3cc169b5982aeeda44e0290197`（与 debug 证书不同）。
  - `zipalign -c -v 4`：Verification succesful；APK 二进制扫描旧包名/旧 IP/旧密码均 0 处；常规单测 28/28 通过。**未真机验证**：请卸载旧 debug 测试包后全新安装正式包，验证启动、桌面名/图标/主题图标、本地/SMB 阅读与下载、后台通知及 SMB 自动回填等完整流程；后续正式发布请妥善保管发布密钥，如需上架 Google Play 可按需改用 Play App Signing / 独立正式发布证书。

---

## ★ 0.15.5：修复从「我的收藏」进入收藏子目录后返回误回到父目录

- 复现路径：收藏一个子目录（如 `A/B`）→ 我的收藏 → 点击该收藏目录进入 → 返回（顶部返回箭头/系统返回键）→ 之前会进入 `A`（该子目录的上一级目录），而不是回到「我的收藏」页面。
- 根因：收藏页 `onOpenFolder` 直接打开 `ManXiaScreen.Directory(dir, folder.path)`，但 `ManXiaScreen.Directory` 不携带来源；`DirectoryScreen` 的返回逻辑只看 `currentPath` 是否为空——路径非空一律截取父目录，到根 `""` 后才 `onBack` 回书架。因此把收藏子目录当成普通目录树中间节点。已下载页是独立页面内部浏览逻辑，所以正常。
- 修改：
  1. `ManXiaApp` 新增 `directoryReturn`（来源页面）与 `directoryRootPath`（返回边界/导航根）：主页打开目录时设为 `Library` + `""`；从收藏页 `onOpenFolder` 打开时设为 `Favorites` + `folder.path.trim('/')`。对应 `safeReturnScreen`、App 级系统返回、`DirectoryScreen.onBack` 都回到 `directoryReturn`（Favorites 或 Library）。
  2. `DirectoryScreen` 新增 `rootPath` 参数；用纯函数 `parentPathWithinRoot(currentPath, rootPath)` 计算上一级：
     - 已在导航根（例如收藏打开的 `A/B`）→ 返回 `null`，表示不再向父目录走，直接调用 `onBack()` 回来源页；
     - 若在收藏目录内部继续进入更深的子目录（如 `A/B/nested`）→ 先逐级返回 `A/B/nested` → `A/B`，到达根后再返回「我的收藏」；
     - 普通从主页进入（rootPath=""）行为保持原样：`A/B/C → A/B → A → ""` 后返回书架。
  3. 顶部返回箭头 `goBackOrUp`、系统返回 `BackHandler`（到达根时禁用目录页内向上处理，交给 App 返回 `directoryReturn`）、加载失败页的返回按钮统一使用该边界逻辑；收藏子目录根处返回箭头无障碍描述改为“返回收藏页”。
  4. 从目录页打开阅读器/设置/下载管理再返回时，App 的 `directoryRootPath` 与 `directoryReturn` 仍保留，不受影响；主页目录、历史、已下载等其它导航路径行为不变。
- **验证**：构建成功无警告；常规单测 **28/28 通过**（新增 `DirectoryNavigationTest` 3 项：主页普通逐级返回；收藏子目录为返回边界且不越界到父目录、根内更深子目录逐级返回；斜杠规范化与越界保护）；`aapt2` versionCode 30 / versionName 0.15.5；`apksigner` v2 通过。**未真机验证**：请安装后测试从收藏进入收藏子目录（根目录与多级子目录）按顶部返回和系统返回均回收藏页；在收藏目录内再进入更深子目录后逐级返回；收藏目录内打开漫画/设置返回后再次返回；主页普通目录逐级返回仍正常。

---

## ★ 0.15.4：主页长按多选操作栏移到顶部，与子目录形式一致

- 需求：主页长按后的「全选 / 下载 / 删除」不要放底部，改为放到上方，与子目录页多选栏位置与形式保持一致。
- 修改：
  1. 抽取共用 `SelectionBar`（`ExtraScreens.kt`）：`onHeart` 改为可选（主页目录无收藏爱心），新增可选 `onDelete` 删除按钮；子目录页/收藏页原有调用保持原样。
  2. `LibraryScreen` 移除 Scaffold 的 `bottomBar` 与自定义 `LibrarySelectionBar`，改为在标题栏 `LibraryHeader` 下方、原快捷入口/搜索/显示控制条的位置直接显示与子目录完全相同的 `SelectionBar`：`已选 N 项 | 全选/取消全选 | 下载图标 | 删除图标 | 关闭图标`。
  3. 多选时隐藏顶部快捷入口（历史记录/我的收藏/已下载）、搜索框与显示控制条（与子目录多选时布局一致）；退出多选后恢复显示。批量下载调用 `DownloadService.startMixed`、批量删除确认框等逻辑不变。
- **验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 29 / versionName 0.15.4；`apksigner` v2 通过。**未真机验证**：请安装后长按主页目录确认多选栏位于标题栏下方、样式/图标顺序与子目录多选栏一致，全选/下载/删除/关闭均可用。

---

## ★ 0.15.3：主页目录去掉删除图标，长按改为多选下载/多选删除

1. **去掉主页目录卡片上的删除图标**：
   - 网格/瀑布的 `DirectoryCard` 移除右上角半透明圆形删除按钮（原 `IconButton + DeleteOutline`）；普通状态下右上角不再显示任何删除图标。
   - 列表视图 `DirectoryListRow` 移除行尾删除按钮，保持标题/来源信息整洁。
   - 目录的多选勾选圆点仅在多选模式下显示于右上角（列表行尾），未进入多选时不显示。
2. **长按不再自动下载，改为进入多选**：
   - 长按任意主页目录（网格/瀑布/列表统一）→ 进入多选并选中该目录；随后单击其它目录切换选中/取消，不再进入该目录。
   - 底部出现 `LibrarySelectionBar`：「已选 N 项」+「全选/取消全选」+ 下载按钮 + 删除按钮 + 关闭按钮；多选时隐藏右下角导入 FAB 与显示控制条，避免误操作；进入多选会关闭搜索；系统返回键优先退出多选，全部取消选中或移除后自动退出多选。
3. **多选下载**：点底栏下载按钮时，将所有选中目录组成 `folders = selectedDirs.map { it to "" }` 传给 `DownloadService.startMixed(comics=emptyList(), folders=folders, label="所选目录（N 个）")`。后台 DownloadService 的 KIND_MIXED 路径会对每个目录递归统计全部漫画并合并成一个任务按原目录结构下载（和原有目录下载能力一致）；未设置默认下载文件夹时仍提示先到「设置 → 下载」选择；启动成功后退出多选并在通知栏/下载管理显示进度。
4. **多选删除**：点底栏删除按钮弹出确认框，标题显示将移除的目录数量，正文列出所选目录名（最多展示 8 个再省略），说明只从书架移除目录及阅读进度入口、不删除原始文件；确认后逐个调用 `repo.removeDirectory(id)`，用更新后的目录列表刷新主页并退出多选；取消保留当前选择。单个/多个均使用同一确认流程。
5. **验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 28 / versionName 0.15.3；`apksigner` v2 通过。**未真机验证**：请安装后测试三种展示模式下长按进入多选/单击切换/全选/取消全选/返回退出、下载所选多个目录（本地/SMB 混合、多目录递归）及取消/确认批量删除；若底栏按钮在小屏上过于拥挤请反馈以便改用文字按钮或换行布局。

---

## ★ 0.15.2：真正修复静态/动态页跨轴开始与结束黑屏闪烁（v0.15.1 补丁误应用）

- 用户反馈 v0.15.1 后静态图片与动态 WebP 均仍闪黑。排查发现：v0.15.1 的 `ReaderPage` 同步缓存补丁因 apply_patch 上下文过短，**误应用到了 `ContinuousPage`**（连续滚动阅读），真正的 paged `ReaderPage` 仍然 `initialValue = PageLoadState.Loading`，动态页也没有任何同步缓存。因此 v0.15.1 对跨轴跟手黑屏实际未生效。
- 修复（v0.15.2）：
  1. **正确应用到 `ReaderPage`（分页读取）**：`remember(bookKey, entry.index, targetMaxEdge) { PageDecoder.cachedPage(...) }` 作为首帧初始值；命中则 `PageLoadState.Ready`，协程直接返回不再重复解码。
  2. **静态页**：`PageDecoder.cachedPage` 先同步查 `StillPageCache`。开始跨轴拖动时底层当前页已缓存 → 叠加层首帧同帧直接画当前页；释放动画期间目标静态页已解码缓存 → 新轴 Pager 首帧同步 Ready。
  3. **动态页（GIF/动态 WebP/APNG）**：`PageDecoder` 新增 `animatedCache`（LruCache 4 项），`PageImage.Animated` 新增 `previewBitmap`（解码动画时顺带生成 ≤960px 静态首帧预览）。`cachedPage` 同步返回静态位图或缓存的动画页：
     - 跟手叠加层通过 `preferStaticPreview=true` 用静态首帧预览位图渲染（普通 `Image`），首帧缓存命中即可显示，不重新异步解码动画，也**不会把正在播放的 AnimatedImageDrawable 抢占到第二个 ImageView 导致回调冲突**；取消/回弹后底层动画继续正常播放。
     - 目标动态页在叠加层出现时异步解码为 `Animated(preview)` 并写入缓存；松手动画结束后新 Pager 的 `ReaderPage` 同步命中同一缓存，初始即 `Ready`， `AnimatedPage` 首帧即可用已解码 drawable 播放，不再黑屏。
  4. `ContinuousPage` 误加上的 cachedStill 优化保留（对连续阅读也有益且无害）。
- **验证**：构建成功无警告；常规单测 **25/25 通过**；已 grep 确认 `ReaderPage` 第 1983–1987 行实际含 `cachedPage` 初始值与提前返回；`aapt2` versionCode 27 / versionName 0.15.2；`apksigner` v2 通过。**未真机验证**：请安装 v0.15.2 后重新测试静态图片与动态 WebP 的双向跨轴跟手开始/结束是否不再闪黑；若动态页仍异常请告知文件格式（GIF / 动态 WebP / APNG）与是否仍有底部进度等。

---

## ★ 0.15.1：修复双向跨轴跟手开始拖动/结束时各闪一下黑屏

- 现象（v0.15.0 双向跨轴跟手）：动画本身正常，但开始拖动进入跟手层、以及松手动画结束切到新轴的瞬间，屏幕极短时间变黑再恢复。
- 原因：`ReaderPage` 的 `produceState` 总是以 `PageLoadState.Loading` 初始，随后才在 `Dispatchers.IO` 中调用 `PageDecoder.decode()`（哪怕 `StillPageCache` 已命中也要异步一轮）。v0.15.0 新增了两处全新的 `ReaderPage` 组合：
  1. 开始跨轴拖动时创建的不透明跟手叠加层（背景为黑色阅读底色），当前页要重新走 Loading → 首帧显示黑底/旋转进度，图片就绪后才恢复；
  2. 结束动画提交切轴后 `key(...)` 重建的新 Pager，目标页再次走 Loading → 同样黑一帧。
- 修复：
  1. `PageDecoder` 新增 `cachedStill(bookKey, pageIndex, targetMaxEdge)`：纯同步读取 `StillPageCache` 的已解码静态位图，不触发 IO/解码。
  2. `ReaderPage` 首帧先用 `remember(bookKey, entry.index, targetMaxEdge) { PageDecoder.cachedStill(...) }` 同步查缓存：命中时 `produceState` 的 `initialValue` 直接是 `PageLoadState.Ready(PageImage.Still(bitmap))`，协程也直接返回不再重复解码；首帧立即绘制真实图片，不再先出现 Loading 黑底。
  3. 开始跨轴拖动时：底层正在显示的当前页已由原 `ReaderPage` 解码并写入 `StillPageCache`，叠加层首次组合即同步命中 → 同帧显示当前页，目标页在拖动期间异步解码以供滑入。
  4. 结束时：目标页（双页模式为两页）在跟手/松手动画期间已完成解码并缓存，新轴 Pager 的 `ReaderPage` 首次组合同步命中缓存 → 目标页首帧立即可见，不再闪黑。
- **验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 26 / versionName 0.15.1；`apksigner` v2 通过。**未真机验证**：请安装后再次测试单页/双页双向模式首次上下/左右跟手滑动开始与结束时是否不再黑屏闪烁；上述同步缓存针对静态漫画页（JPG/PNG/静态 WebP）；若当前页/目标页是动态 GIF/动态 WebP 且仍出现短暂加载黑帧，请告知具体文件类型以便进一步为动画页增加同步缓存/复用。

---

## ★ 0.15.0：双向跨轴翻页真正跟手 + 修复双页模式上下滑只显示一页

### 一、单页/双页双向模式首次跨轴滑动：从“松手快速补动画”改为跟手拖动

- 反馈现象：v0.14.5 虽然能在松手后播放动画，但手指按住滑动期间页面完全不动，松手才播放很快的动画；多种过渡动画均如此。
- 根因：当前轴的 Pager 只响应自身方向，跨轴（如横向 Pager 上的竖直滑动）在旧实现中仅由独立手势检测累积，松手后才切轴并调用 `animateScrollToPage()`（默认 spring 很快，且没有手指跟随阶段）。
- 新实现（全部位于 `ReaderScreen.kt` paged 分支）：
  1. **自管理跨轴跟手状态**：`CrossAxisTurnState(toVertical, progress, targetSpread, targetLogical)` 与 `CrossAxisRelease(...)`；在 `BOTH` 模式下，对当前轴 Pager 之外的“另一轴”滑动，`detectVerticalDragGestures` / `detectHorizontalDragGestures` 将每一帧位移累加为 `total`，有符号进度 `progress = (-total / 跨轴尺寸).clamp(-1..1)`（手指上/左滑=下一页前进，下/右滑=上一页）；首末页边界不显示预览；百分比与屏幕像素 1:1 对应，当前页位移与手指完全同步。
  2. **实时过渡叠加层**：拖动/松手动画期间在 Pager 上层绘制 `CrossAxisTurnPage`（当前页 source + 目标页 incoming）。当前页沿新轴平移 `translation = -progress × 轴尺寸`（即跟手位移），目标页从相反方向同步滑入；并按所选 `PageTransition` 应用与正文一致的 FADE/CUBE/FLIP/ZOOM 变换（以及 SLIDE/NONE 的纯跟手滑动），双页模式则用 `ReaderSpreadContent` 同时渲染两张页面（RTL 顺序、带封面模式同样处理）。
  3. **松手缓动补完/回弹**：松手时若累计位移超过 64dp 阈值且目标 spread 存在 → `CrossAxisRelease(commit=true, toProgress=±1)`；否则/取消 → `toProgress=0` 回弹。`LaunchedEffect(crossAxisRelease)` 用 `Animatable` + `tween(durationMillis = (170 + 190 × 剩余比例).coerceIn(150,380), FastOutSlowInEasing)` 从手指当前进度平滑补完/回弹，不再调用快速的 `animateScrollToPage`；松手后页面距离与动画时长与原手感连续，不再“突然很快”。
  4. **动画完成后才提交**：`commit=true` 动画到达 ±1 后才同时设置 `logicalPage = targetLogical` 与 `bothVertical = toVertical`；`key(spreadMode, coverMode, effectiveVertical)` 随之重建新方向 Pager，并以目标页初始化，覆盖层随旧组合销毁，页面无缝落到目标页；未过阈值则回到当前页、轴不变。`crossAxisRelease != null` 期间禁用新一轮跨轴手势，防止动画中误触；已删除旧 `axisTurnRequest / AxisTurnRequest / pagerLaidOut / switchAxis` 代码。
  5. 原有沿当前轴的原生 Pager 拖动、点击翻页、双击缩放、自动点击/滑动模板、工具栏暂停拦截逻辑保持不变；自动翻页若发出跨轴滑动也同样走上述跟手动画（合成触摸由 `detect*DragGestures` 正常识别）。

### 二、双页模式上下滑只显示一页

- 根因：`spreadMode = layoutMode.isSpread && !effectiveVertical` 把“双页排版”与横轴绑定；当翻页方向为上下或在双向模式切到竖轴时 `spreadMode` 变 false，Pager 改为单页条目；另外 `selectLayoutMode()` 在选双页时会把 `VERTICAL` 强制改成 `LTR`。
- 修复：`spreadMode = layoutMode.isSpread`，双页模式（`DOUBLE` / `DOUBLE_COVER`）无论横向、纵向还是双向任意轴，始终按 spread 计算 `spreadCount` 并并排显示两页；`VerticalPager` 每页渲染一个“双页 spread”，上下滑动按整个 spread 翻页。`selectLayoutMode()` 不再强制改方向，仅重置 `bothVertical=false` 并保存所选布局。跨轴叠加层的目标页/当前页也按 spread 渲染两页，因此双向模式下双向都保持双页显示。
- **验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 25 / versionName 0.15.0；`apksigner` v2 通过。**未真机验证**：跨轴手指跟随与松手 150–380ms 动画的实际观感、各过渡动画（淡入淡出/立方体/翻转/缩放/滑动/无）的视觉正确性、单页与双页/双页带封面的双向切轴、首末页边界与中途反向拖动回弹、自动翻页跨轴滑动、纵向双页并排显示及阅读方向/进度是否正确；请安装后实测反馈，如某过渡动画在跟手层与普通翻页观感差异明显请指出具体动画名称。

---

## ★ 0.14.5：修复双向翻页首次跨轴滑动时翻页动画不生效

- 现象：翻页方向为「双向（BOTH）」时，从当前轴首次跨轴滑动（如横向阅读时第一次上下滑，或上下阅读时第一次左右滑），页面直接跳到下一页/上一页，当前选择的过渡动画没有播放；切轴后同方向继续翻页动画正常。
- 原因与修复（`ReaderScreen.kt`）：
  1. **Pager/PagerState 复用问题**：原 `key(spreadMode, coverMode)` 在单页模式下横竖轴切换时 key 不变，同一 `PagerState` 在 `HorizontalPager` 与 `VerticalPager` 之间复用，新方向的首次布局/旧方向滚动状态会吞掉刚发出的 `animateScrollToPage`。现改为 `key(spreadMode, coverMode, effectiveVertical)`：换轴时以当前逻辑页为锚点重建全新的 Pager 与 PagerState（`rememberPagerState(initialPage=logicalPage)`），旧方向状态彻底隔离。
  2. **等待新轴真正布局就绪**：之前只 `withFrameNanos {}` 固定等一帧就调用 `animateScrollToPage`，时序仍可能早于新 Pager 首次测量布局。现在新增 `pagerLaidOut` 状态，横/纵 Pager 都在 `Modifier.onSizeChanged { pagerLaidOut = true }` 报告完成首次布局后，`LaunchedEffect(axisTurnRequest, pagerLaidOut, effectiveVertical)` 才再等一帧播放用户选择的过渡动画（NONE 时仍直接滚动）。`AxisTurnRequest` 新增目标轴 `toVertical` 字段，只有与新 Pager 轴一致才执行，防止错轴/旧请求。
  3. **同步锚点**：`switchAxis()` 在切轴前把 `logicalPage` 显式同步为旧轴当前页（双页模式取当前 spread 起始逻辑页），避免新 Pager 用滞后的逻辑页初始化造成起始页/目标页偏移；随后翻转 `bothVertical` 并记录带唯一 id 的请求。动画完成后清空请求并照常保存进度。
- **验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 24 / versionName 0.14.5；`apksigner` v2 通过。**未真机验证**：请用双向模式+任一带动画过渡（如立方体/淡入淡出/翻转/缩放/滑动）测试横向首次上下滑、上下首次左右滑的首翻动画是否完整播放，以及切轴后后续翻页、进度/页码和双页模式是否正常；若仍有异常请告知具体页面模式（单页/双页/双页带封面）与过渡动画名称。

---

## ★ 0.14.4：翻页设置的滑动控制条样式与外层「大小」控制条一致

- 「翻页设置」里的三个时间控制条（点击间隔、滑动持续时间、两次滑动间隔）原先使用 Material3 默认 `Slider`（粗轨道、大圆滑块）；现全部替换为首页/目录页外层「大小」控制条同款的 `ThinSizeSlider`。
- 具体一致项：1.5dp 细圆角轨道（未激活 `outlineVariant`、已激活 `primary`）、4.5dp 小圆形滑块（`primary`）、轨道左右各内缩 6dp、控件高度 22dp；均支持点击/水平拖动改值。唯一区别是将 0..1 的滑块比例映射到各自毫秒范围（整数四舍五入）。
- 右侧整数毫秒输入框与范围/标签保持不变。未真机验证；请安装后对比外层「大小」与「翻页设置」里三个时间滑块的轨道粗细、圆点大小和颜色是否一致。

**0.14.4 验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 23 / versionName 0.14.4；`apksigner` v2 通过。

---

## ★ 0.14.3：自动点击翻页期间禁用双击放大判定

- 问题：分页阅读页面的手势使用 `detectTapGestures(onDoubleTap = {...})` 切换 1x/2.2x 缩放；自动点击翻页的合成轻点也走同一手势检测，点击间隔较小时（尤其是 0ms/几十毫秒）两次翻页点击落在双击超时窗口内，会被系统当成双击从而放大页面。
- 修复：在 ReaderScreen 计算 `autoClickTurning = autoTurnRunning && autoWorking.mode == AutoTurnMode.CLICK`；将该值加入分页页面点击手势的 `pointerInput` key，并在 `autoClickTurning == true` 时把 `onDoubleTap` 直接设为 `null`。此时 `detectTapGestures` 不再安装双击判定/等待超时，自动合成点击只触发 `onTap` 的翻页区域逻辑，不会触发缩放。
- 范围：仅“自动翻页运行中 + 点击模式”禁用双击；暂停（点击屏幕唤出工具栏、打开设置、切后台）或停止自动翻页后 `autoClickTurning` 变回 false，手势检测重建，手动双击缩放恢复正常；滑动模式与手动阅读不受影响；连续滚动阅读原本无双击缩放逻辑。
- **验证**：构建成功无警告；常规单测 **25/25 通过**；`aapt2` versionCode 22 / versionName 0.14.3；`apksigner` v2 通过。**未真机验证**：请安装后用点击间隔 0ms/较小间隔模板测试自动翻页不再放大页面，并确认暂停/停止后手动双击缩放仍可用。

---

## ★ 0.14.2：自动翻页运行交互与模板创建逻辑调整

1. **移除顶部运行提示**：自动翻页运行且工具栏隐藏时，屏幕上方不再显示半透明「自动翻页 · 模板名」提示条（旧 `.Surface` 提示整体删除），画面保持干净；开启/暂停状态可在工具栏底栏 ▶/⏸ 按钮的选中高亮与「翻页设置」开关中查看。
2. **修复连续滑动时点屏幕中间无法暂停/唤出 UI**：
   - 原因：滑动间隔 0ms 时合成触摸几乎持续占用阅读器手势通道；真实手指的 ACTION_DOWN/MOVE 与合成指针混在同一 Pointer 流里，点击检测被取消，无法触发中间点击显示工具栏。
   - 修复：在自动翻页运行且工具栏隐藏期间，于 `DecorView` 最上层临时挂一个透明触摸拦截 `View`（`elevation=10000`）。真实手指按下会先命中该拦截层，立即 `onTouchEvent` 返回 true 并设置 `chromeVisible = true`；随后 `autoTurnRunning` 变为 false，自动翻页 `LaunchedEffect` 取消循环（若正在滑动，`finally` 补发合成 `ACTION_CANCEL`），拦截层移除并展示工具栏。合成手势仍直接 `view.dispatchTouchEvent` 派发给阅读器 ComposeView，不经过 DecorView 的子 View 分发，因此不会被拦截层挡住，也不会再与真实触摸互相污染。
   - 行为：运行中点击屏幕任意位置（包含中间）会先唤出工具栏并**暂停**自动翻页，自动翻页保持开启（底栏 ▶/⏸ 圆钮高亮为暂停图标）；此时可操作其它 UI/打开设置。再次点击屏幕中间隐藏工具栏（或顶栏/底栏收起按钮、关闭设置弹窗）后，自动翻页从新的间隔重新计时继续；点击底栏 ▶/⏸ 圆钮则停止自动翻页。切后台同样自动暂停并移除拦截层。
3. **翻页模板创建/选择/保存/命名新逻辑**：
   - **新增模板**：模板区新增明确的「新增模板」按钮。点击后以当前工作参数复制创建一个新 id 的模板、按当前参数自动命名，立即加入模板列表、持久化并**选中**该新模板；随后修改翻页方式/参数时，因为新模板处于自动命名状态，模板名称会实时同步更新（如 `点击_5000` → `点击_8000`，`滑动_300_5000` → `滑动_500_0`）。
   - **选择模板后修改**：下拉选择任意已有模板后，修改参数会通过 `updateAutoWorking` 实时调整列表中当前模板（同 id）的参数并持久化；若其名称仍是自动命名则同步更新名称。
   - **保存覆盖**：「保存模板」按钮（旧「保存为模板」）会用当前设置覆盖当前模板——删除旧 id 模板，以新 id 保存为新模板并选中（`autoTemplates.filterNot { it.id == oldId } + saved`）。不再按名称匹配其它模板或额外新建副本。
   - **手动改名保护**：名称输入框直接绑定 `autoWorking.name`；用户一旦手动编辑名称，`autoNameAuto = false`，之后修改方式/时间/点位等任何参数都不会自动改名，沿用用户输入的名称（保存后仍保持自定义名称）。选中旧的自定义命名模板（名称不等于自动规则生成名）同样视为自定义名称，不自动改名；只有新增模板、自动命名的模板及参数自动改名后的模板才会继续随参数自动命名。
4. **滑动默认点位调整**：滑动起始点默认放到**右下方** `(X=85%, Y=85%)`，结束点默认放到**右侧中间** `(X=85%, Y=50%)`。同步更新：`AutoTurnTemplate` 默认值、内置「滑动_300_5000」默认模板；旧版内置默认滑动模板若仍是旧默认点位（80%,50% → 20%,50%，300ms/5000ms，未自定义）会自动迁移到新点位；旧版点击模板里未使用的旧默认滑动点位也迁移为新默认，用户已自定义的滑动模板点位保持不变。此时默认滑动为沿右侧从右下向上滑到右侧中间。

**0.14.2 验证**：构建成功无警告；常规单测 **25/25 通过**（AutoTurnTest 4 项，含新默认点位与自动命名/边界）；`aapt2` versionName 0.14.2 / versionCode 21；`apksigner` v2 通过。**未真机验证**：DecorView 透明拦截层在小米 HyperOS 上是否按预期优先接收真实触摸并唤出工具栏、连续 0ms 滑动点击中间能否立即暂停/唤出 UI 及再次点击恢复、运行中提示条确实消失、模板新增/实时改参/保存替换/自定义改名保护、旧默认模板迁移后点位显示与滑动方向效果；请安装后实测反馈。

---

## ★ 0.14.1：自动翻页设置完善（7 项修改）

1. **设置页面合并**：删除独立的 `AutoTurnDialog` 及顶部「自动翻页设置…」菜单项；自动翻页开关、模板管理、翻页方式、时间与点位全部并入「翻页设置」对话框（滚动查看；顶部「翻页设置…」或底栏 Tune 入口打开；开启自动翻页后点「完成」收起工具栏即开始）。底栏 ▶/⏸ 圆钮保留为一键启动/停止当前模板的快捷开关。
2. **点击间隔**：范围改为 **0–10000 毫秒**，滑块 + 右侧整数输入框；输入框只接受数字字符（0–9，过滤其它字符、最多 5 位），越界自动收敛到 0–10000，失焦时纠正空值/越界，支持手动输入整数。
3. **模板下拉字符串修复**：上一版写成 `$(t.swipeStartXPercent)` 导致下拉出现字面量/乱码；已改为正确 Kotlin 字符串模板，摘要现在显示如 `滑动 · 80%,50% → 20%,50% · 持续 300ms · 间隔 5000ms`。全局检查无残留 `$(`。
4. **滑动两个点位可视化拖动**（`ui/AutoTurnSettingsSection.kt`）：滑动模式提供按当前屏幕纵横比绘制的预览板，带蓝色「起」与橙色「终」两个圆形点位、两点连线与 3×3 网格；手指按住任一点位拖动即可实时改变起点或终点位置（按预览区域百分比坐标 0–100%，拖动中点实时显示 `起点 X%, Y% → 终点 X%, Y%`），松手生效，仍会自动限制在 0–100%。滑动翻页循环按这两个点位计算实际屏幕坐标。
5. **滑动持续时间**：范围改为 **50–10000 毫秒**，整数输入 + 滑块（步进 1ms）；两次滑动间隔：范围改为 **0–10000 毫秒**，整数输入 + 滑块；间隔为 0 时循环中不等待，上一次滑动完成立刻开始下一次（连续滑动不中断）。
6. **模板自动命名**：`AutoTurnTemplate.suggestedName()`：点击模式为 `点击_${clickIntervalMs}`（如 `点击_5000`、`点击_0`）；滑动模式为 `滑动_${swipeDurationMs}_${swipeIntervalMs}`（如 `滑动_300_5000`、`滑动_50_0`）。对话框模板名称输入框在打开/切换模板/修改方式或时间参数时自动填入该名称（仍可手动改名区分不同位置模板）；默认模板名也更新为 `点击_5000` 与 `滑动_300_5000`。保存时同名模板更新并选中，新名称创建新模板。
7. **移除预览图页码**：工具栏下方缩略图条中，`PageThumbnail` 底部原有的半透明页码小标签已删除（当前页仅保留绿色描边高亮，缩略图无障碍描述仍保留“第 n 页缩略图”）。

**0.14.1 验证**：构建成功无警告；常规单测 **24/24 通过**（AutoTurnTest 3 项：默认模板与自动命名、0/50/10000ms 边界值与 `sanitized()`、范围截断）；`aapt2` versionName 0.14.1 / versionCode 20；`apksigner` v2 通过。**未真机验证**：合并弹窗滚动与整数键盘输入、预览板两点位拖动（特别是纵向拖动与弹窗滚动的手势竞争）、0ms 间隔连续点击/连续滑动、旧模板参数在加载时被收敛到新的 10000ms 上限后的表现、模板自动命名保存/更新、缩略图条无页码效果；请安装后实测反馈。

---

## ★ 0.14.0 新增：内置自动翻页（替代连点器）＋ 偶发回顶部修复

### 一、系统跟踪分析结论（为什么连点器导致卡顿）
- 用 Perfetto TraceProcessor 解析了用户提供的 6.78 秒 trace（125 万条 slice，安装版本 0.13.2）：主线程累计 `checkForSemanticsChanges` **147 次 / 955.8ms**（平均 6.5ms，最长 15.06ms），其中 `sendAccessibilitySemanticsStructureChangeEvents` 147 次 / 920.7ms；同时 `AndroidOwner:measureAndLayout` 484 次 / 555ms、`Compose:recompose` 仅 173ms、RenderThread 很轻。
- adb 只读查询确认平板 `accessibility_enabled=1`，启用服务为 `com.shanzhi.clicker/.service.FloatWindowService`（第三方连点器）。只要任何无障碍服务启用，Compose 就会在滚动重组合后执行语义树检查并向其广播结构变化事件，每次占用主线程 6–15ms，超过 120Hz 的 8.3ms 帧预算 → 卡顿。用户关闭该服务后滑动即不卡，验证了根因。
- 因此内置自动翻页直接在应用内合成触摸事件完成，不注册无障碍服务，既不需要连点器也不会触发系统语义广播开销。

### 二、内置自动翻页功能（阅读器内手动开关）
- **入口**：
  - 阅读时显示工具栏（点屏幕中间/四向点击翻页关闭时点任意处）→ 底栏左侧新增圆形 **▶/⏸ 自动翻页按钮**：未开启时点一下用当前模板直接开启并收起工具栏；已开启且工具栏显示（自动翻页暂停）时点一下停止。
  - 顶栏「⋮」菜单新增 **「自动翻页设置…」**（已开启时标注当前已开启），打开完整的自动翻页/模板设置对话框。
- **手动开启/暂停/安全机制**：
  - 每次进入阅读器默认关闭；开启后在收起工具栏时开始计时翻页，顶部显示半透明小提示「自动翻页 · 模板名」（后台暂停时标注）。
  - 显示工具栏、打开「翻页设置/自动翻页设置」对话框、或者应用退到后台/锁屏时**自动暂停**（协程取消；若正滑动到一半会发送 `ACTION_CANCEL` 防止 Pager 卡在拖动中）；关闭弹窗收起工具栏、返回前台后继续（重新按间隔计时）。离开阅读器自动停止且不保存开启状态，下次进入重新手动开启。
- **点击翻页模式**：按设定「**点击间隔**」（0.5–60 秒滑块，步进 0.1 秒）在“下一页”点击区域合成一次轻点（ACTION_DOWN→35ms→ACTION_UP）。下一页点击区域按当前翻页方向选择：LTR/双向横轴=右侧 85% 居中；RTL=左侧 15% 居中；上下/纵向连续/双向竖轴=底部 85% 居中。点击模式依赖「四向点击翻页」，启用时若该选项关闭会自动打开并 Toast 提示。
- **滑动翻页模式**：按设定「**滑动起始位置 X/Y**」「**滑动结束位置 X/Y**」（屏幕宽高百分比 0–100%，0%=最左/最上，100%=最右/最下）、「**滑动持续时间**」（50–3000ms 滑块，10ms 步进）、「**两次滑动的时间间隔**」（0.5–60 秒）合成一次手指滑动：先 ACTION_DOWN 于起点，随后每个显示帧（`withFrameNanos`）线性插值发送 ACTION_MOVE，到达持续时间后在终点 ACTION_UP；默认模板 80%,50% → 20%,50%，300ms，间隔 5 秒（向左滑=下一页）。适合横向/纵向连续滚动或需要拖动翻页的场景；要上下滚动请把起止 Y 设为下→上（如 80%,50%→20%,50%）。
- **模板管理与持久化**（`data/AutoTurnPrefs.kt`）：内置默认模板「默认点击（5秒）」与「默认左滑（5秒）」；设置对话框顶部下拉列出所有模板，点击即可切换（立即生效并记住选中项）。参数修改后填写「模板名称」点「保存为模板」：同名模板会被更新并选中；若改名或使用新名称则创建新模板并选中（不会覆盖原默认模板）；「删除」可删除当前模板（至少保留一个）。模板/选中项保存于 `manxia_auto_turn_v1`，跨阅读器/重启保留。参数范围由 `AutoTurnTemplate.sanitized()` 校验。
- **实现**：合成触摸通过 `MotionEvent.obtain` + `view.dispatchTouchEvent` 直接派发给阅读器自身的 AndroidComposeView，不经过系统无障碍、无需任何权限；带完整取消清理（tap 在 DOWN 后取消发 ACTION_CANCEL；swipe 协程取消时在 finally 发 ACTION_CANCEL）。自动点击/滑动仍走现有四向点击、Pager 拖动、自愈切轴、连续滚动逻辑，和真人操作一致；不另写一套翻页状态机。
- **限制/注意**：仅在阅读器无工具栏、弹窗、且前台活动 RESUMED 时执行；到达最后一页会继续尝试点击/滑动但不会越界，需手动暂停；滑动坐标很接近/距离小于系统触摸阈值可能被识别为点击；不保证自动翻页期间手动触摸的并发行为，建议自动运行时不触碰屏幕；未在真机验证合成 MotionEvent 在不同 ROM/窗口上的接收情况（若某些系统 View 不接收直接 dispatch 需再调整）。

### 三、修复“返回后偶尔回到顶部”
- 原因 1：0.12.3/0.13.x 里 `DisposableEffect.onDispose` 在目录页离开组合时再次调用 `saveCurrentScroll()`；此时 Lazy 状态可能已被分离/回收，读到的索引可能为 0，从而覆盖之前导航前已正确保存的位置 → 偶发回顶部/错位。
- 原因 2：位置仅保存在目录页内存 `savedScroll`，打开漫画/进入设置/下载管理/Activity 重建后目录页销毁重建，内存表清空 → 返回时回到顶部。
- 修复：
  1. 移除 onDispose 的迟到保存；仅在滚动停止时（用 `snapshotFlow { isScrollInProgress }`，只有开始/结束变化时才触发，**不是每帧**）以及所有导航动作前显式保存：进入子目录/返回/顶部返回/打开漫画/打开设置/下载管理/切换网格瀑布列表；打开漫画、设置、下载管理前也保存。
  2. 将滚动位置（`目录id | 视图模式 | 相对路径` → 首个可见条目索引 + 像素偏移）持久化到仓库 `manxia_scroll_positions_v1`（内存缓存 + SharedPreferences）；重建目录页时新 Lazy 状态用保存值作为初始索引/偏移，并在正确数据加载完后一帧 `scrollToItem` 精确校正。从阅读器返回、设置页返回、应用重启后同样能恢复上次位置。
  3. 保留 `loadedPath` 数据门禁：旧子目录 entries 绝不挂到父目录新状态上；新状态不复用旧对象。

**0.14.0 验证**：构建成功无警告；常规单元测试 **23/23 通过**（新增 AutoTurnTest 2 项：默认模板、sanitized 范围校验）；`aapt2` 0.14.0 / versionCode 19；`apksigner` v2 通过。**未真机验证**：自动翻页合成点击/滑动在小米 HyperOS 上是否被 Compose 手势正常接收、四向点击/连续滚动/Pager 的真实翻页效果、暂停恢复/后台暂停/取消清理、模板保存选择删除持久化、以及滚动位置跨阅读器返回/重启恢复；请安装后实测并反馈。

---

## ★ 0.13.2：根据小米 Pad 7S Pro 实测数据做的第二轮卡顿优化

**实测数据（`gfxinfo-scroll.txt` / `gfxinfo-framestats.txt` / `meminfo.txt`，对应 v0.13.1 连续滚动）：**
- 平板当前以 **120Hz** 运行（FrameInterval = 8.33ms，预算约 8.3ms/帧）。
- 应用自启动累计：总帧 3639；官方新口径 Janky 31 帧（0.85%），但 **legacy Janky 2523 帧（69.33%）**；整帧耗时 p50 **12ms**、p90 **28ms**、p95 **36ms**、p99 **73ms**；直方图 >16ms 占 32.8%，>24ms 占 13.8%。
- **GPU 时间极低**：p50 2ms、p90 4ms、p95 5ms、p99 8ms；Slow bitmap uploads 0、Slow issue draw commands 5 → **不是 GPU 绘制或位图上传瓶颈**。
- 最后 120 帧时间线：`Vsync → FrameCompleted` p50 10.18ms、p90 21.84ms、p95 25.55ms、max 29.28ms；分阶段中 **`AnimationStart → PerformTraversalsStart` p50 0.38ms / p90 14.76ms / p95 16.06ms / max 21.30ms**；而 `DrawStart→SyncQueued` p90 1.73ms、`IssueDraw→SwapBuffers` p50 1.56ms、`SwapBuffers→FrameCompleted` p90 6.78ms。→ **瓶颈在 UI 线程的帧内动画/Compose 重组合阶段**，大多数帧无法在 8.3ms 内完成，所以 120Hz 下肉眼看得到卡顿。
- 内存：Total PSS 885MB（Graphics 566MB、Native Heap 79MB、Dalvik Heap 109MB PSS；Native Bitmap malloc 约 52.8MB / 153 张）；未见主线程磁盘解码或频繁换页证据，但 720px 封面纹理使 GPU/Graphics 常驻内存较高。

**0.13.2 优化：**
1. **去掉目录页每帧运行的 `snapshotFlow` 滚动位置收集器**（它会在每个滚动帧唤醒协程/写状态，增加主线程帧内工作）。改为在进入子目录、返回/返回上一级、切换视图或页面销毁时调用 `saveCurrentScroll()` 一次性保存位置；保留 `loadedPath` 数据门禁与新状态初始化 + 挂载后 `scrollToItem` 校正，滚动恢复可靠性不变。
2. **所有封面加载加短暂防抖**：目录页漫画/子目录封面 `delay(90ms)` 后才真正发起加载；首页目录卡片、历史/收藏/已下载通用漫画卡片、收藏目录卡片、已下载目录封面 `delay(80ms)`。快速滑动中只在屏幕停留不足 80–90ms 的卡片会被取消加载，不产生无用的 SMB 连接/磁盘解码/位图分配/状态回调，减少主线程重组合与 IO/CPU 竞争；停下后 0.08–0.09 秒封面即正常加载，肉眼几乎无感。
3. 叠加 v0.13.1 已有的：48MB 封面内存缓存、去掉与封面重复的 SMB 页数请求、Loading/Success/Failed 重试防误判、缓存解码统一 IO 线程。

**验证**：构建成功无警告；常规单测 21/21 通过；`aapt2` 0.13.2 / versionCode 18；`apksigner` v2 通过。**优化后效果未真机复测**。请安装 v0.13.2 后用同样脚本再抓一次 `gfxinfo-scroll.txt`（以及 framestats/meminfo），若仍卡顿，下一步需抓 5–10 秒 Perfetto/系统跟踪（开发者选项 → 系统跟踪/System Tracing）查看主线程具体热点（Compose 重组合/布局/绘制或调试包开销），再决定简化卡片节点、限制并发解码、低内存降级或改用 release/R8 优化构建。

---

## ★ 0.13.1 性能修复：上下滑动浏览漫画/目录卡顿

**可能原因（代码审查定位，未在真机做 systrace，但与 0.12/0.13 改动直接对应）：**
1. **720px 封面内存缓存只有 16MB**（LruCache 按 byteCount/1024 计，约只能存 8 张）：一屏/相邻屏可能有 15–30 张封面，滑动时刚进入屏幕的卡片几乎每张都从磁盘重新 JPEG 解码成约 1.5–2MB 的位图，频繁分配/驱逐导致大量 GC 与 CPU 抖动；往回滑又要重新解码。
2. **每张可见 SMB 漫画卡片同时发起「封面加载」+「pageCountFor 页数统计」两条独立 SMB 连接并各自解析 ZIP 中央目录**（v0.12.0 引入的页数角标）：快速滑动时新卡片不断进入，连接/解析/线程与 CPU 竞争成倍放大；而封面加载本身已经解析中央目录并保存了总页数，页数统计几乎是重复工作。
3. **封面自动重试的误判风暴**：加载函数用 `null` 同时表示“加载中”和“失败”，1.2 秒未完成就尝试重试；SMB 排队较慢或快速滑动时，加载中的请求被误判失败而再次发起，叠加连接/解码/GC。
4. 目录封面 / 子目录封面的 `cachedCover`（含磁盘 JPEG 解码）检查原先在挂起函数调用线程（Main）上执行，虽然主要调用点包了 IO，但仍有在主线程解码的隐患；现已统一强制放入 IO。

**0.13.1 修复：**
- `coverMem` 内存缓存 16MB → **48MB**（约可常驻 25–40 张 720px 缩略图），滚动/回滑优先命中内存，显著减少重复磁盘解码和位图分配；代价是常驻内存提高（现代设备可接受；若设备堆很小可能增加内存压力，后续可改为按屏幕密度自适应解码尺寸）。
- **去掉每张漫画卡片的独立 `pageCountFor` 并行请求**：SMB 封面加载会顺带保存总页数；卡片在封面加载完成后只读取页数缓存（`getTotalPages`），仅对“已有旧缓存封面但缓存中缺页数”的 SMB 漫画在封面就绪后补一次轻量解析。不再与封面双开连接/重复解析中央目录。本地漫画页数仍只在读过/有缓存时显示。
- **封面加载状态区分 Loading / Success / Failed**：只有真正失败才延迟 1.5s/3s 重试最多 2 次，加载中无论多慢都不会重复请求，消除快速滚动时的重试风暴。
- `loadDirectoryCover` / `loadFolderCover` 的缓存命中检查与磁盘解码统一 `withContext(Dispatchers.IO)`，确保主线程零磁盘解码。
- 其余（滚动位置快照、页面角标等）保留。 
- **验证**：构建成功无警告；常规单测 21/21 通过；`aapt2` 0.13.1 / versionCode 17；`apksigner` v2 通过。**卡顿改善尚未真机验证**；如安装后仍明显卡顿，请在真机上用「开发者选项 → GPU 呈现模式分析 / 系统跟踪」或 `adb shell dumpsys gfxinfo com.yingye.comics` 抓一份帧耗时，我可据具体掉帧阶段（首次加载解码 vs 滚动合成）继续优化（例如按屏幕宽度解码更小缩略图、低内存设备降级 480px、限制 SMB 封面并发或滚动时暂停新请求）。

---

## ★ 0.13.0 新增：长按漫画/子目录 →「设置为封面」

- **操作方式**（目录详情页）：
  1. 长按任意漫画或子目录进入多选状态（已有行为）；
  2. 此时每张漫画/子目录缩略图中央出现深色圆角按钮「**设置为封面**」（不遮挡左上已下载/文件夹徽标、右上 ✓、底部页数/大小角标）；列表模式因缩略图较小，在标题下方显示同样文字的「设置为封面」按钮；
  3. 点击后读取该漫画/子目录的封面（720px 缩略图），保存为**当前所在目录**的自定义封面——也就是返回**上一级目录**时，当前目录的缩略图会显示为所选漫画/子目录的封面。例如：在「AI漫画」根目录长按子目录「Arlanmi」→ 设置为封面 → 返回书架后「AI漫画」目录卡片封面变为 Arlanmi 的封面；在「AI漫画/Arlanmi」中长按某本漫画 → 返回上级「AI漫画」后 Arlanmi 文件夹卡片封面变为该漫画封面。
  4. 设置期间 Toast「正在读取封面…」，成功后 Toast 提示并把该封面写入持久化存储/刷新封面缓存，同时退出多选；若来源漫画/空子目录没有可用封面则 Toast「设置封面失败：无法读取…」，保留多选状态可另选一个。
- **实现与持久化**：
  - `LibraryRepository` 新增 `setDirectoryCoverFromComic(directory, targetPath, comic)` / `setDirectoryCoverFromFolder(directory, targetPath, folderPath)`：分别通过 `loadComicCover` / `loadFolderCover` 取得来源缩略图（若来源子目录本身已有自定义封面，则沿用它的自定义封面），以 JPEG86 写入 `filesDir/cover_overrides/<sha1(dirId|targetPath)>.jpg`。
  - 同步更新 `coverMem` 与 `covers` 显示缓存中的对应 key：当前目录为根（`targetPath=""`）时覆盖 `dir:<dirId>`（首页书架目录卡片所用），为子目录路径时覆盖 `folder:<dirId>:<path>`（上级目录中的文件夹卡片及收藏目录卡片所用）；因此返回上级或首页时看到新封面，无需重启。
  - `loadDirectoryCover` 与 `loadFolderCover` 在缓存未命中时优先读取 `cover_overrides` 中的自定义封面（再考虑自动挑选），所以清理应用缓存后仍会从私有目录恢复自定义封面；缓存清理/封面迁移版本不会删除 `cover_overrides`。自定义封面同样为缩放后的 720px JPEG 小图，不保存原图。
  - 自定义封面仅作用于所选“当前目录”的显示封面，不会修改来源漫画/子目录本身或其它目录的封面；覆盖原始目录操作（同步、删除、清理缓存）不会清除已保存的自定义封面文件；当前未提供“恢复默认封面”按钮（如需可后续增加，或清除应用数据重置）。
- **验证**：构建成功无警告；常规单测 21/21 通过；`aapt2` versionName 0.13.0 / versionCode 16；`apksigner` v2 通过。**未在真机验证**：实际长按后按钮显示/点击响应、网格/瀑布/列表三种模式、根目录与多级子目录设置后返回上级封面更新、重启/清缓存后自定义封面持久化、空封面错误提示。请安装后实测确认。

---

## ★ 0.12.3 修正（重做滚动位置恢复，解决 0.12.2 的时好时坏/错位）

**0.12.2 不可靠的原因**：它把同一个 `LazyListState / LazyGridState / LazyStaggeredGridState` 对象按路径缓存并反复复用。返回父目录时：
1. `currentPath` 已切换为新路径，但加载 `LaunchedEffect` 尚未执行、`entries` 仍是旧子目录的数据，父目录状态被挂载到不匹配的子目录条目上一帧，状态可能被条目数夹紧到顶部/错误索引；
2. 加载时列表被移除又重新挂载，同一状态对象的索引按旧的 key/条目数恢复，导致有时正确、有时回顶、有时错位；
3. 只靠状态对象隐式恢复，没有显式像素偏移校正。

**0.12.3 的新实现**：
1. **每次进入某路径+某视图模式都新建 Lazy 状态对象**，不再复用旧对象；创建时用 `savedScroll["${viewMode}|$path"]` 中保存的「首个可见条目索引 + 像素偏移」作为 `LazyListState(初始索引, 初始偏移)` / `LazyGridState(...)` / `LazyStaggeredGridState(...)` 的初始值。
2. **`snapshotFlow` 持续记录**当前激活视图的 `firstVisibleItemIndex` 与 `firstVisibleItemScrollOffset` 到 `savedScroll`（每次滚动/惯性滚动都会更新；不再依赖 `onDispose` 时机），三种视图分别按各自 `视图|路径` 键保存。
3. **路径数据一致性门禁 `loadedPath`**：切换路径后，在新的 `browseDirectory` 成功返回并设置 `loadedPath = currentPath` 之前，一律显示「正在读取目录…」加载中，**绝不把旧的子目录 entries 挂载到父路径的新滚动状态上**，因此不会再被错误条目数夹紧或污染保存位置。
4. 数据加载完成、正确的父目录条目挂载后，再等一帧执行显式 `scrollToItem(saved.index, saved.offset)` 校正（列表/网格/瀑布对应各自状态，带异常保护），保证每次返回都落到保存的索引与像素偏移。
5. 子目录→父目录、多级目录逐级返回、反复进入不同子目录再返回、同一页面切换网格/瀑布/列表后再返回，均按各自路径+视图独立恢复。

> 说明：滚动记忆仍保存在当前目录浏览页面生命周期内；进入阅读器/设置页导致目录页销毁重建时不会保留更早的浏览位置（如需也可改为应用级持久化）。

---

## ★ 0.12.2 修正（已被 0.12.3 取代）

- **修复：从子目录按系统返回/返回上一级时，上级目录滚动位置回到最上方。**
  - 原因：进入子目录时 `currentPath` 改变，目录页所属的列表/网格/瀑布三种 Lazy 视图被重建，滚动状态重置为顶部。
  - 修复：在 `DirectoryScreen` 内按 `directory.id` 分别缓存 `listScrollStates / gridScrollStates / staggeredScrollStates` 三张按「当前相对路径」索引的状态表；三种视图分别把 `state = listScrollStates.getOrPut(currentPath) { LazyListState() }`、`LazyStaggeredGridState()`、`LazyGridState()` 传入。进入 B/C 子目录再返回父目录时复用父目录离开前的同一个状态对象，自动恢复首个可见条目及滚动偏移；在 A→B→C 多级目录逐级返回、切换文件夹再返回同样生效；每种视图各自独立记忆位置。
  - 说明：该位置记忆保存在当前目录浏览页面生命周期内（进入子目录/返回、多级返回均有效）；若离开目录页去阅读器/设置页后重新创建目录页，不保留更早的位置。

---

## ★ 0.12.1 修正

- **子目录不再显示页数，只显示大小**：
  - 网格/瀑布子目录卡片：移除了左下角「N页」角标，仅保留右下角目录大小；文件夹图标徽标、数量徽标、多选 ✓、收藏/下载行为不变。
  - 列表模式子目录行：标题下方不再显示「N页」，仅显示「大小 · 长按可多选收藏 / 下载」（大小尚未统计完时只显示操作提示）。
  - 目录页不再为角标调用 `folderPageCount` 后台统计总页数（方法保留未使用），减少进入含子目录页面时的额外连接与耗时；子目录大小仍在后台按档案索引汇总并自动刷新。
  - **漫画不受影响**：漫画在网格/瀑布仍显示左下「N页」+ 右下大小，列表模式标题下方仍显示「N页 · 大小 · 已读 xx%」。

---

## ★ 0.12.0 更新（对应本次 4 条）

### 1. 已下载目录生成缩略图
- `DownloadedScreen.kt` 新增 `rememberDownloadedFolderCover`：对每个上级目录分组，取组内第一本本地已下载漫画，调用 `repo.loadComicCover(comic)` 解码其首帧并写入 720px/JPEG86 的 covers 缩略图缓存；生成后再次进入无需重新解码。
- 已下载目录卡片（网格/瀑布）与列表行均显示真实缩略图（ContentScale.Crop），不再只是文件夹图标；无封面/加载中/失败时回退文件夹图标。
- 网格/瀑布目录缩略图左上角保留文件夹图标徽标、右下角保留「N 本」数量标记（多选时右上角出现 ✓ 勾选圈）；列表行左侧缩略图为 56dp 封面图。

### 2. 已下载顶层目录支持长按多选 / 全选 / 批量删除
- 在「已下载」根目录列表（上级目录卡片/行）：**长按任意目录**（网格、瀑布、列表均可）进入多选并选中该目录；点击其它目录切换勾选；页头下方多选栏显示 **已选 N 项 / 全选（已全选时为取消全选）/ 红色垃圾桶 / ✕**；也可点页头右侧「多选」按钮进入选择模式。
- **全选**选中当前已下载根目录列表中的全部上级目录；点垃圾桶后汇总这些目录组内**全部已下载漫画**（即每个目录下的所有本地文件与记录），弹出确认框列出将删除的文件数量与部分文件名，确认后在 IO 线程逐条删除设备文件与下载记录，并刷新根目录列表（已清空的目录卡片消失）；原始漫画/收藏/历史不受影响。
- 原有「进入某个已下载目录后长按漫画多选、全选、批量删除」继续保留；两套选择互不干扰，返回键/✕ 均先退出多选。
- 说明：顶层目录的多选计数单位是「已选目录数」，实际删除的是这些目录下全部已下载漫画（确认框显示实际 N 本文件）；批量删除前请确认。

### 3. 目录/漫画缩略图显示页数与大小；列表模式在标题下方显示
- **网格 / 瀑布（目录详情页）**：
  - 漫画卡片缩略图**左下角**显示页数角标（如「1页」「300页」），**右下角**显示文件大小（自动格式化 B/KB/MB/GB）；角标为半透明深色底白字，位于底部阅读进度条上方，不遮挡已下载绿色徽标（左上）与多选 ✓（右上）。
  - 子目录卡片缩略图**只显示大小**（右下角目录大小；0.12.1 起不再显示页数角标）；左上保留文件夹图标徽标、右下角数量徽标、右上多选 ✓ 不重叠。
- **列表模式（目录详情页）**：
  - 漫画行标题下方显示「**N页 · 大小 · 已读 xx%**」（未读过/未统计到页数时显示「页数统计中…」+ 大小，页数解析完成后自动更新；阅读进度仍保留）。
  - 子目录行标题下方显示「**大小 · 长按可多选收藏 / 下载**」（0.12.1 起目录行不再显示页数）。
- 数据来源与计算：
  - **漫画文件大小**：SMB 目录项的文件大小取自 Windows 文件标准信息 `standardInformation.endOfFile`（与资源管理器/Everything 索引的同一 Windows 文件大小元数据）；本地文件取 SAF 文档长度。**直接读取，不额外扫描内容**。
  - **漫画页数**：优先取已缓存的阅读总页数；未曾打开过的 SMB 漫画在卡片可见时异步读取其 ZIP 中央目录统计图片条目数（`repo.pageCountFor`：不下载页面图片、不写 smb_pages 页缓存、复用封面并发门控 6、结果保存到进度偏好 t:<id>，之后秒出）。读取封面时也会顺带记录页数。本地文档在从未打开过时不做整本扫描/复制，显示「页数统计中…」；打开阅读一次后即有准确页数。
  - **目录大小**（0.12.1 仅保留大小显示，不再显示目录总页数）：SMB/文件系统不提供“目录内容总字节”字段（Windows 目录的 endOfFile 恒为 0），Everything 的文件夹大小是它自己扫描 NTFS 索引的统计数据库，普通 SMB 客户端无法直接读取 Everything 的内部统计。因此萤页在进入含子目录的页面时**自动在后台读取档案索引（Windows/SMB 目录列表里的文件大小）并按子目录及全部后代汇总 ZIP/CBZ 大小**（`aggregateFolderSizes`，与原按大小排序同一数据），并非直接显示 Everything 应用里的缓存值；只汇总漫画归档，不含目录里的图片/txt 等非漫画文件。
  - **漫画页数**仍按上文 `pageCountFor` 统计并缓存；目录总页数不再用于界面显示（`folderPageCount` 保留但目录页不再调用）。
- 为了始终显示子目录大小角标，目录页现在**只要存在子文件夹就会在后台加载/建立索引**（不再只在“按大小排序”时才加载）；首次大目录 SMB 索引遍历可能耗时并有进度提示，属预期；加载失败（如离线）不影响进入子目录浏览，角标暂不显示。

### 4. 阅读加载速度再优化：大页面 4 连接分段并行读取
- `SmbBrowser.downloadParallel` 扩展为支持任意 `startOffset` 与 `partSize`（区间读取），`SmbZipArchiveSource.fetchPage`：
  - 正常阅读/预取的页面压缩数据（store/deflate 的压缩字节）≥ **2MB** 时，使用 **4 条独立 SMB 连接 × 1MB 读取块 × 1MB 分块**并行拉取该页面的压缩数据到内存，再由原有 Inflater/store 逻辑解压/缓存；单页读取不再受单 SMB 连接约 20MB/s 的限制，向并行下载吞吐靠拢；小页面（<2MB）仍走单连接 1MB 缓冲顺序读；封面读取与页数统计（persistPageCache=false）不使用多连接，避免并发连接数过高。
  - 任一并行分块失败/字节数不完整：自动回退到已有单连接 1MB 缓冲顺序读取。同一归档实例内 fetchLock 仍保证一次只抓取一页（最多 1 个主连接 + 4 个并行工作连接）；页面解压后按原有逻辑写 smb_pages 缓存，二次查看命中缓存零网络。
- 本机真实 SMB 回环复测（106.7MB ZIP，3MB 左右 PNG 页，现会走并行路径）：首屏（含连接、中央目录解析、首张页读取）**44ms**（0.11 同环境 58ms）；中页+末页两张总计 **97ms**（0.11 为 181ms），约提升 1.9×，读取字节与 PNG 魔数校验正确、页缓存文件数正常（3/36）。
- 仍存在的限制：只有 ≥2MB 压缩页享受多连接并行；小图页/解压 CPU/图片解码/手机 Wi‑Fi 链路本身仍是瓶颈；并行会增加同时 SMB 连接数（每页抓取瞬间最多 5 条），若路由器或服务器限制并发吞吐，提升幅度可能低于回环测试；无法更改 SMB 服务器/Windows 端网卡限制。

---

## 一、当前功能速览（其余沿用 0.11 及更早）

- 书架：本地零拷贝导入、SMB 共享盘符/共享名（E/F… 自动扫描+手输）、切盘清目录、编辑/同步/删除；右上角下载管理；右下角仅加号 FAB。
- 浏览：网格/瀑布/列表 + 细尺寸滑块 + 名称开关 + 排序 + 模糊搜索（自动键盘/返回退出）；缩略图页数/大小角标；长按漫画或子目录统一多选（收藏/取消收藏漫画与目录、混合后台下载）；首页目录长按整目录下载；已下载漫画绿色图标徽标。
- 历史/收藏/已下载：页头搜索+设置+下载管理+显示控制条；全局三视图即时生效。历史按最后浏览时间；收藏含收藏目录与漫画；已下载默认按上级目录分组（目录带真实封面缩略图），支持顶层目录与目录内漫画两类长按多选/全选/批量删除。
- 下载：可暂停/继续/取消的任务队列；立即前台通知（IMMEDIATE）+500ms 节流；≥4MB SMB 文件 4 连接分段并行直写 SAF、失败回退顺序流；按源目录结构自动建文件夹；已下载记录、离线阅读、单个/批量删除。
- 封面：720px/JPEG86 缩略图（migration v3），不保存原图、SMB 封面不写页缓存；缓存清理保留封面；设置页分项显示 SMB 页面 / 本地副本 / 封面缩略图占用。
- 阅读器：沉浸全屏、四向点击、LTR/RTL/上下/BOTH 双向记忆与跨轴首翻动画修复、页面模式子菜单、6 种过渡动画、缩放/双击、缩略图条、动态 WebP；SMB 页面读取 1MB 缓冲，大页（≥2MB）4 连接并行分段读取；预取从当前页向后。
- 设置：目录管理；动画；默认下载路径（完整路径）；存储与缓存（容量上限、清理保留封面）。

---

## 二、验证结果

### ✅ v0.12.0 已验证（本机）
- 构建成功、**无编译警告**；`aapt2`：`com.yingye.comics`、versionName **0.12.0**、versionCode **12**、minSdk 28、targetSdk 35、label「萤页」；`apksigner verify` → v2 签名通过。
- 常规 JVM 单元测试 **21/21 通过**（Archive 7、ReaderLayout 3、SearchSort 4、SmbPathAndSettings 7；真实 SMB 可选测试默认跳过）。
- 真实 SMB 联调 `SmbZipLiveIntegrationTest` **5/5 通过**（约 1.49 秒）：列目录/修改时间/stat/共享探测/索引正常；**含并行大页面读取路径的远程 ZIP 打开、随机页读取（首屏 44ms 含连接解析、中+末页共 97ms，PNG 魔数/字节校验正确）、页缓存写入 3/36 正常**；顺序流/4 连接并行下载与 12 样本封面读取继续通过（v0.10 回环测得 29.6MB 文件顺序 115.4 MiB/s vs 并行 274.4 MiB/s、SHA-256 一致）。

### ⚠️ 尚未在 Android 真机验证的 0.12.0 内容（重点实测）
- **已下载目录缩略图**：首次生成后是否正确显示、加载耗时、局部刷新/重复进入命中缓存、无封面时回退；顶层目录长按⇄点击、选择勾、全选/取消全选、批量删除确认与删除所有组内文件/记录、清空目录后卡片消失。
- **页数/大小角标**：真机网格/瀑布左下页数、右下大小是否清晰且不被圆角/选中/下载徽标遮挡；列表行标题下显示；SMB 未读漫画异步读中央目录得到的页数是否准确；大书库首次进入异步统计的耗时/连接压力（封面并发 6 + 页数统计并发 6 可能同时工作）；目录大小/总页数是否最终出现；本地未打开漫画页数统计中…的表现。
- **Everything 文件夹大小**：当前读取的是 Windows/SMB 文件自身元数据并对 ZIP/CBZ 汇总，并非直接读取 Everything 数据库；如需包含非漫画文件的“资源管理器/Everything 总大小”，需要扩展索引统计所有文件（本版本未做）。
- **阅读并行加速**：真机 Wi‑Fi 上大页（≥2MB 压缩数据）是否从约 20MB/s 明显提升、并发 4 连接是否被路由器/服务器限制、失败回退是否平滑、长时间连续翻页/预取的连接数与耗电/发热；JVM 回环 1.9× 仅为参考。
- 应用首次启动迁移 v3（720px 缩略图）与 v0.12 新角标页面的内存/流畅度。

### 已知限制
1. 本地（SAF 文本文档/本地 ZIP）从未打开过的漫画页数显示「页数统计中…」（实际不会自动统计，打开阅读一次后更新）；SMB 漫画页数解析需网络与一次中央目录读取，失败/离线时保持未统计。目录总页数依赖档案索引与各漫画页数，超大目录首次统计耗时较长且并发受限。
2. 目录大小为该目录（含后代）中 ZIP/CBZ 文件大小之和，不含非漫画文件；不是读取 Everything 的统计结果（SMB 协议不暴露 Everything 数据库；Windows 文件夹本身无大小元数据）。
3. 已下载顶层目录多选删除会删除所选目录组内**全部**已下载漫画文件与记录（不可恢复），确认框会显示文件数量和部分文件名；不删除原始 SMB/本地源漫画。顶层多选计数是目录个数，不是漫画本数。
4. 阅读并行仅适用于 ≥2MB 压缩大小的页面；封面读取与页数统计不使用并行（避免并发连接爆炸）；每页并行抓取瞬间最多 5 条 SMB 连接；小页仍为单连接 1MB 缓冲；预取与当前翻页共用同一归档 fetchLock，预取正在读取的大页可能让当前页稍等该页完成（与 0.11 相同机制）。
5. 其余沿用：仅 ZIP/CBZ；SMB 远程仅非加密 store/deflate（ZIP64）；下载任务内存队列不支持断点续传/进程被杀恢复；SMB 密码仅保存在应用私有存储，安装包不预置任何默认账号/密码（1.0.0 已清空全部 SMB 默认值）；APK 约 66MB debug 未混淆；历史版本的部分改动仅编译、常规单测与真实 SMB 回环联调，**未在 Android 真机运行**；异常请提供 `adb logcat -s AndroidRuntime:E` 与场景。

---

## 三、构建与测试

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
Set-Location D:\Develop\code\ManXia
.\gradlew.bat --daemon assembleDebug
.\gradlew.bat testDebugUnitTest               # 常规 37 项；真实 SMB 可选测试默认跳过
.\gradlew.bat --no-daemon testDebugUnitTest assembleRelease   # 正式签名包：dist/YingYe-1.1.0.apk

$env:MANXIA_SMB_LIVE_TEST='1'; $env:MANXIA_SMB_HOST='<你的SMB主机>'; $env:MANXIA_SMB_SHARE='<共享名>'; $env:MANXIA_SMB_USER='<用户名>'; $env:MANXIA_SMB_PASSWORD='<你的密码>'; $env:MANXIA_SMB_PATH='<起始目录>'
.\gradlew.bat testDebugUnitTest --tests "com.yingye.comics.data.SmbZipLiveIntegrationTest"   # 5 项
```

0.12.0 改动：`data/LibraryRepository.kt`（pageCountMem/saveTotalPages/pageCountFor/folderPageCount，封面加载顺带记录页数）；`data/SmbBrowser.kt`（downloadParallel 支持 startOffset/partSize 区间读取）；`data/SmbZipArchiveSource.kt`（≥2MB 且非封面/统计的页面压缩数据走 4 连接 × 1MB 并行读取，失败回退单连接）；`ui/DirectoryScreen.kt`（目录始终后台加载索引汇总大小；漫画/子目录网格瀑布页数·大小角标与列表标题下页数·大小；漫画总页数异步响应式加载）；`ui/DownloadedScreen.kt`（目录缩略图、顶层目录长按多选/全选/批量删除全部组内漫画）；`app/build.gradle.kts`（0.12.0/12）。

---

## 四、来源与致谢

- 产品灵感与部分界面布局参考自用户持有的 CDisplayEx；**萤页为全新原创实现，未复用原版代码、素材、图标或商标，无签名绕过/注入代码**。
- 开源组件：AndroidX / Jetpack Compose / Material Components / DocumentFile / Core（Apache-2.0）、Kotlin 与协程（Apache-2.0）、SMBJ（Apache-2.0）、BouncyCastle（MIT 类）、SLF4J（MIT）、JUnit（EPL-1.0，仅测试）。
