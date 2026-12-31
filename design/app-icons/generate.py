# -*- coding: utf-8 -*-
"""生成漫匣 ManXia 20 款应用图标概念素材。

输出：
  svg/NN-slug.svg      512×512 矢量源（圆角 tile、透明四角）
  png/NN-slug.png      512×512 PNG（Chrome headless 无头渲染）
  preview/gallery.html 可交互浏览画廊
  preview/contact-sheet.html / .png  1920 宽总览板
  icons.json           设计规格与文件清单
  README.md            设计说明
运行：python generate.py  （需要本机 Chrome；可用 CHROME 环境变量覆盖路径）
"""
import html
import json
import os
import shutil
import subprocess
import sys
import tempfile
import time
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))
import icon_specs  # noqa: E402

SPECS = icon_specs.SPECS
assert len(SPECS) == 20, len(SPECS)
CHROME = os.environ.get("CHROME", r"C:\Program Files\Google\Chrome\Application\chrome.exe")
SVG_DIR = ROOT / "svg"
PNG_DIR = ROOT / "png"
PREVIEW_DIR = ROOT / "preview"

SVG_TEMPLATE = """<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <title>漫匣 ManXia · {number:02d} {name}（{style}）</title>
  <desc>{concept}</desc>
  <defs>
    <clipPath id="tile"><rect x="16" y="16" width="480" height="480" rx="112"/></clipPath>
  </defs>
  <g clip-path="url(#tile)">
{body}
  </g>
</svg>
"""


def full_svg(spec):
    return SVG_TEMPLATE.format(number=spec["number"], name=html.escape(spec["name"]),
                               style=html.escape(spec["style"]), concept=html.escape(spec["concept"]),
                               body=spec["svg"])


def chrome_screenshot(html_path, png_path, width, height, transparent=False, profile_dir=None):
    args = [CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars",
            "--force-device-scale-factor=1", "--no-first-run", "--no-default-browser-check",
            f"--window-size={width},{height}", "--virtual-time-budget=1800",
            f"--user-data-dir={profile_dir or (ROOT / '.render-profile')}"]
    if transparent:
        args.append("--default-background-color=00000000")
    args += [f"--screenshot={png_path}", html_path.as_uri()]
    subprocess.run(args, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=90)
    for _ in range(30):
        if png_path.exists() and png_path.stat().st_size > 1000:
            return True
        time.sleep(0.2)
    return False


def render_pngs(work):
    png_dir = PNG_DIR
    for f in png_dir.glob("*.png"):
        f.unlink()
    for spec in SPECS:
        slug = spec["slug"]
        svg = SVG_DIR / f"{slug}.svg"
        png = png_dir / f"{slug}.png"
        page = work / f"render-{spec['number']:02d}.html"
        page.write_text(
            "<!doctype html><html><head><meta charset='utf-8'><style>"
            "html,body{margin:0;padding:0;width:512px;height:512px;overflow:hidden;background:transparent}"
            "img{display:block;width:512px;height:512px}</style></head><body>"
            f"<img src='{svg.as_uri()}'></body></html>", encoding="utf-8")
        ok = chrome_screenshot(page, png, 512, 512, transparent=True, profile_dir=work / "chrome-profile")
        if not ok:
            raise RuntimeError(f"PNG render failed: {slug}")
        print(f"rendered {png.name} ({png.stat().st_size} bytes)")


def gallery_html():
    cards = []
    for s in SPECS:
        swatches = "".join(
            f'<span class="sw" style="background:{c}" title="{c}"></span>' for c in s["colors"])
        rec = '<span class="rec">★ 推荐</span>' if s["recommend"] else ""
        cards.append(f"""
        <article class="card" data-search="{html.escape((s['name'] + ' ' + s['style'] + ' ' + s['style_en'] + ' ' + s['concept']).lower())}">
          <div class="top"><span class="num">{s['number']:02d}</span>{rec}</div>
          <div class="hero"><a href="../svg/{s['slug']}.svg" target="_blank" title="打开 SVG 矢量源"><img src="../png/{s['slug']}.png" width="512" height="512" alt="{html.escape(s['name'])}"></a></div>
          <h2>{html.escape(s['name'])}</h2>
          <div class="style">{html.escape(s['style'])} <small>{html.escape(s['style_en'])}</small></div>
          <p>{html.escape(s['concept'])}</p>
          <div class="meta"><div class="swatches">{swatches}</div>
            <div class="sizes"><img src="../png/{s['slug']}.png" width="64" height="64" alt="64px"><img src="../png/{s['slug']}.png" width="44" height="44" alt="44px"><img src="../png/{s['slug']}.png" width="30" height="30" alt="30px"></div>
          </div>
        </article>""")
    gallery = f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>漫匣 ManXia · 20 款应用图标概念</title>
<style>
:root{{--paper:#f6efe4;--ink:#241b14;--muted:#766556;--line:#e5d6c3;--amber:#b45309}}
*{{box-sizing:border-box}} body{{margin:0;background:var(--paper);color:var(--ink);font-family:"Microsoft YaHei","Noto Sans SC",system-ui,sans-serif}}
header{{padding:48px 6vw 22px;max-width:1480px;margin:0 auto}}
.kicker{{color:var(--amber);font-size:13px;font-weight:700;letter-spacing:.22em;text-transform:uppercase}}
h1{{font-size:clamp(30px,4vw,52px);line-height:1.1;margin:10px 0 12px;font-weight:800}}
.lead{{max-width:900px;color:var(--muted);font-size:16px;line-height:1.75;margin:0}}
.toolbar{{display:flex;flex-wrap:wrap;gap:10px;margin-top:22px;align-items:center}}
.toolbar input{{flex:1;min-width:230px;max-width:360px;padding:11px 16px;border-radius:999px;border:1px solid var(--line);background:#fffaf2;font:inherit;color:var(--ink);outline:none}}
.toolbar input:focus{{border-color:var(--amber)}}
.chips{{display:flex;gap:8px;flex-wrap:wrap}}
.chip{{padding:7px 14px;border-radius:999px;border:1px solid var(--line);background:#fffaf2;color:var(--muted);font:inherit;font-size:13px;cursor:pointer}}
.chip.on{{background:#241b14;color:#fff4e2;border-color:#241b14}}
.count{{margin-left:auto;color:var(--muted);font-size:13px}}
main{{max-width:1480px;margin:0 auto;padding:14px 6vw 70px}}
.grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:22px}}
.card{{background:#fffaf2;border:1px solid var(--line);border-radius:26px;padding:20px 22px 20px;box-shadow:0 12px 34px rgba(90,55,22,.07);display:flex;flex-direction:column}}
.card[hidden]{{display:none}}
.top{{display:flex;justify-content:space-between;align-items:center}}
.num{{font:700 13px/1 Consolas,monospace;letter-spacing:.14em;color:#a19080}}
.rec{{font-size:11px;font-weight:700;letter-spacing:.06em;color:#fff4d6;background:#b45309;padding:5px 10px;border-radius:999px}}
.hero{{margin:10px auto 6px;width:230px;height:230px;display:flex;align-items:center;justify-content:center}}
.hero img{{width:230px;height:230px;display:block;filter:drop-shadow(0 16px 20px rgba(70,35,8,.18));transition:transform .2s ease}}
.hero a:hover img{{transform:translateY(-3px) scale(1.025)}}
h2{{font-size:22px;margin:4px 0 4px;font-weight:800}}
.style{{font-size:13px;color:var(--amber);font-weight:700;margin-bottom:8px}}
.style small{{color:#a19080;font-weight:500;margin-left:5px;letter-spacing:.02em}}
p{{margin:0;color:var(--muted);font-size:13.5px;line-height:1.72;flex:1}}
.meta{{display:flex;align-items:center;justify-content:space-between;margin-top:16px;padding-top:14px;border-top:1px dashed var(--line)}}
.swatches{{display:flex;gap:5px}} .sw{{width:17px;height:17px;border-radius:50%;display:inline-block;border:1px solid rgba(36,27,20,.12)}}
.sizes{{display:flex;gap:9px;align-items:center}} .sizes img{{display:block;border-radius:8px}}
footer{{text-align:center;color:#9a8876;font-size:12px;padding:0 20px 40px}}
@media(max-width:560px){{header{{padding-top:30px}}.hero,.hero img{{width:190px;height:190px}}}}
</style></head><body>
<header>
  <div class="kicker">MANXIA · APP ICON EXPLORATION</div>
  <h1>漫匣 · 20 款应用图标概念</h1>
  <p class="lead">围绕「书架 / 摊开的漫画 / 书签收藏 / SMB 局域网书源 / 双向跟手翻页 / 自动翻页 / 下载管理」设计的 20 种视觉方向。从左到右覆盖品牌扁平、拟物、线稿、东方国风、像素、日漫网点、水墨、玻璃、霓虹、等距、剪纸、水彩与可爱贴纸；点击任意图标可打开对应 SVG 矢量源。所有素材均为 512×512 透明圆角原创矢量，图中标注 ★ 的为推荐优先试装的方向。</p>
  <div class="toolbar">
    <input id="q" type="search" placeholder="搜索名称 / 风格 / 关键词…" aria-label="搜索图标">
    <div class="chips">
      <button class="chip on" data-filter="all">全部 20</button>
      <button class="chip" data-filter="rec">★ 推荐</button>
      <button class="chip" data-filter="warm">暖色 / 手绘</button>
      <button class="chip" data-filter="cool">冷色 / 科技</button>
      <button class="chip" data-filter="bold">高对比 / 图形</button>
    </div>
    <span class="count" id="count">显示 20 / 20</span>
  </div>
</header>
<main><section class="grid" id="grid">{''.join(cards)}</section></main>
<footer>漫匣 ManXia · 设计交付 · PNG 512×512（透明四角） · SVG 可无损缩放 · 可用 generate.py 重新生成</footer>
<script>
const GROUPS = {{
  rec: [1,2,4,8,18],
  warm: [1,2,4,7,11,12,13,14,17,20],
  cool: [3,5,6,8,9,10,15,16,18,19],
  bold: [4,5,6,9,13,15,16,18,19]
}};
const cards=[...document.querySelectorAll('.card')];
const q=document.getElementById('q'); let active='all';
function apply(){{const term=q.value.trim().toLowerCase();let shown=0;
  cards.forEach((c,i)=>{{const n=i+1;const okGroup=active==='all'||GROUPS[active].includes(n);const okTerm=!term||c.dataset.search.includes(term)||String(n).padStart(2,'0')===term;const ok=okGroup&&okTerm;c.hidden=!ok;if(ok)shown++;}});
  document.getElementById('count').textContent='显示 '+shown+' / 20';
}}
q.addEventListener('input',apply);
document.querySelectorAll('.chip').forEach(b=>b.addEventListener('click',()=>{{document.querySelectorAll('.chip').forEach(x=>x.classList.remove('on'));b.classList.add('on');active=b.dataset.filter;apply();}}));
</script></body></html>"""
    (PREVIEW_DIR / "gallery.html").write_text(gallery, encoding="utf-8")


def contact_sheet_html():
    cards = []
    for s in SPECS:
        rec = '<span class="badge">★ 首发推荐</span>' if s["recommend"] else ""
        swatches = "".join(f'<span style="background:{c}"></span>' for c in s["colors"])
        cards.append(f"""
        <div class="card">
          <div class="top"><span class="num">{s['number']:02d}</span>{rec}</div>
          <div class="icon"><img src="../png/{s['slug']}.png" width="512" height="512" alt=""></div>
          <div class="name">{html.escape(s['name'])}</div>
          <div class="style">{html.escape(s['style'])}<small>{html.escape(s['style_en'])}</small></div>
          <div class="desc">{html.escape(s['concept'])}</div>
          <div class="swatches">{swatches}</div>
        </div>""")
    sheet = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<style>
*{{box-sizing:border-box}} html,body{{margin:0;padding:0;background:#f3ece1;color:#241b14;font-family:"Microsoft YaHei","Noto Sans SC",sans-serif}}
body{{width:1920px;padding:44px 54px 50px}}
.bg{{position:fixed;inset:0;background:radial-gradient(circle at 12% 4%,rgba(255,220,178,.55),transparent 34%),radial-gradient(circle at 89% 93%,rgba(180,83,9,.10),transparent 30%),#f3ece1;z-index:-1}}
header{{display:flex;align-items:center;justify-content:space-between;height:138px;margin-bottom:26px}}
.brand{{display:flex;align-items:center;gap:22px}}
.brand img{{width:102px;height:102px;filter:drop-shadow(0 14px 18px rgba(74,36,8,.22))}}
.kicker{{font:700 14px/1 Consolas,"Courier New",monospace;letter-spacing:.24em;color:#b45309;margin-bottom:10px}}
h1{{margin:0;font-size:44px;line-height:1.12;font-weight:800;letter-spacing:.01em}}
.sub{{margin-top:8px;font-size:17px;color:#756453;letter-spacing:.01em}}
.right{{text-align:right;color:#756453;font-size:15px;line-height:1.8}}
.right b{{color:#241b14}}
.legend{{display:inline-flex;align-items:center;gap:7px;background:#b45309;color:#fff4d6;padding:6px 15px;border-radius:999px;font-weight:700;font-size:13px;letter-spacing:.04em;margin-bottom:8px}}
.grid{{display:grid;grid-template-columns:repeat(4,1fr);gap:22px}}
.card{{position:relative;background:rgba(255,252,246,.94);border:1px solid #e6d8c5;border-radius:26px;padding:20px 22px 18px;box-shadow:0 14px 34px rgba(94,58,24,.075);min-height:438px;display:flex;flex-direction:column}}
.top{{display:flex;justify-content:space-between;align-items:center;height:26px}}
.num{{font:700 14px/1 Consolas,"Courier New",monospace;letter-spacing:.14em;color:#a18e7b}}
.badge{{font-size:12px;font-weight:700;color:#fff4d6;background:#b45309;padding:5px 11px;border-radius:999px;letter-spacing:.04em}}
.icon{{display:flex;justify-content:center;align-items:center;height:236px;margin-top:2px}}
.icon img{{width:224px;height:224px;display:block;filter:drop-shadow(0 16px 17px rgba(75,38,10,.17))}}
.name{{font-size:24px;font-weight:800;line-height:1.25;margin-top:2px}}
.style{{margin-top:5px;font-size:13.5px;font-weight:700;color:#b45309;letter-spacing:.02em}}
.style small{{font-weight:500;color:#9c8977;margin-left:7px;font-size:12px;letter-spacing:.01em}}
.desc{{margin-top:9px;font-size:14px;line-height:1.66;color:#6f5f50;flex:1}}
.swatches{{display:flex;gap:6px;margin-top:11px}} .swatches span{{width:17px;height:17px;border-radius:50%;border:1px solid rgba(36,27,20,.13)}}
footer{{display:flex;justify-content:space-between;align-items:center;margin-top:24px;color:#8f7d6b;font-size:13.5px;letter-spacing:.02em}}
footer b{{color:#4e3e31}}
</style></head><body><div class="bg"></div>
<header>
  <div class="brand"><img src="../png/01-amber-tome.png" alt=""><div><div class="kicker">MANXIA · 20 APP ICON CONCEPTS</div><h1>漫匣 · 应用图标概念总览</h1><div class="sub">20 款原创图标 · 20 种视觉语言 · 围绕阅读 / 书架 / 收藏 / SMB / 自动翻页 / 下载</div></div></div>
  <div class="right"><span class="legend">★ 首发试装推荐</span><br><b>512 × 512</b> 矢量 SVG + 透明 PNG · <b>圆角 112</b> · 统一光学视觉重量</div>
</header>
<section class="grid">{''.join(cards)}</section>
<footer><span><b>漫匣 ManXia</b> · Icon Design Exploration · 全矢量原创绘制，无外部图库/字体依赖</span><span>SVG 可无损缩放 · PNG 可直接用于应用商店 / 启动页预览 · 01–20</span></footer>
</body></html>"""
    (PREVIEW_DIR / "contact-sheet.html").write_text(sheet, encoding="utf-8")


def write_readme():
    rows = []
    for s in SPECS:
        star = " ★" if s["recommend"] else ""
        rows.append(f"| {s['number']:02d} | [{s['name']}{star}](svg/{s['slug']}.svg) | {s['style']} / {s['style_en']} | {s['concept']} |")
    table = "\n".join(rows)
    readme = f"""# 漫匣 ManXia · 20 款应用图标概念设计

> 交付日期：2026-12-31 · 设计范围：软件应用图标（Launcher Icon）概念探索
> 规格：**512 × 512** 矢量 SVG + 512 × 512 透明 PNG（圆角矩形 tile，圆角半径 112，四角透明）

## 一眼预览

- 总览板：[`preview/contact-sheet.png`](preview/contact-sheet.png)（1920 宽总览大图）
- 交互画廊：[`preview/gallery.html`](preview/gallery.html)（支持按关键词/风格筛选，点击图标打开 SVG）
- 全部图标已逐一通过 Chrome 无头渲染与 SVG XML 校验。

## 设计出发点

漫匣是「本地 + SMB 漫画书架 + 沉浸式多模式阅读器」：核心识别符号来自现有启动图标「摊开的奶油书页 + 琥珀书签」，产品特质是**暖纸墨色的阅读温度**、**多模式翻页（LTR/RTL/上下/双向跟手）**、**自动翻页模板**、**SMB 局域网书源**、**收藏书签与离线下载**。20 款方案不是 20 次换色，而是 20 种不同的视觉语言与隐喻：

- **书页/摊书**：最直接的「漫画阅读」符号；不同风格用折纸、墨线、像素、网点、水墨、剪纸、水彩、粘土等重新诠释。
- **书签**：对应「我的收藏」与阅读进度；在多数方案中以 Amber #FFB84D 作为唯一高饱和焦点色。
- **M 形书脊 / 折叠页**：品牌名 ManXia 的首字母与打开的书脊同构。
- **翻页箭头 / 方向感**：03 的循环弧线、06 的速度线、09 的赛博双箭头、19 的 HUD 翻页 chevron 对应自动翻页/翻页方向。
- **网络节点 / 坐标标注**：10 的悬浮方块、19 的 SMB-01 节点对应局域网 SMB 书源与技术感。
- **下载/离线**：整体「匣」的收纳隐喻 + 书签保存动作，与下载管理、离线书库功能呼应（避免直接画烂大街的下载箭头）。

## 20 款图标清单

| # | 名称 | 风格 | 设计说明与功能呼应 |
|---:|---|---|---|
{table}

★ = 编辑推荐优先试装（01 / 02 / 04 / 08 / 18）。

## 风格矩阵

| 大类 | 方案 |
|---|---|
| 品牌 / 扁平 / 材质 | 01 琥珀摊书（品牌升级）、02 纸页折光（Material 折纸）、11 奶油粘土书（Clay 3D）、12 浮雕奶油（Neumorphism） |
| 极简 / 线性 | 03 墨线书签（暗底细线）、18 墨玉徽记（高对比剪影 M 字 + 书签） |
| 国风 / 手绘 | 04 漫印（朱砂篆刻印章）、07 水墨漫卷（宣纸水墨）、14 层叠纸境（剪纸）、17 水彩手账书（水彩手绘） |
| 漫画 / 复古 / 流行 | 05 像素漫画匣（8-bit）、06 网点冲击（日漫网点）、13 复古漫画刊（70s 杂志）、15 包豪斯几何页（瑞士海报） |
| 未来 / 科技 / 空间 | 08 夜读琉璃（暗色玻璃拟态）、09 霓虹翻页（赛博霓虹）、10 等距漫匣（2.5D 等距）、16 折光多面体（Low-Poly）、19 蓝图漫读（工程 HUD） |
| 可爱 / 亲和 | 20 团子书宝（Kawaii 模切贴纸） |

## 推荐与适用场景

| 优先 | 方案 | 理由 |
|---|---|---|
| 1 | **01 琥珀摊书** | 对现有启动图标最平滑的升级，保留用户认知；暖陶土 + 奶油 + 琥珀与 App Material 3 主题色板完美一致，深浅背景都清晰。 |
| 2 | **02 纸页折光** | 更现代、更轻盈；折纸书页的 M 形轮廓有品牌专属感，粉彩背景适合作为长期主图标或 Material You 主题款。 |
| 3 | **04 漫印** | 文化辨识度最高；「漫」字印章直接强化中文名，新中式阅读器物感强，适合作为国风版/限时主题图标。 |
| 4 | **08 夜读琉璃** | 暗色玻璃 + 暖橙书签很符合夜间护眼阅读与现代化应用商店首屏；在小图标上对比强。 |
| 5 | **18 墨玉徽记** | 最简、最易在 48px 甚至更小尺寸识别；适合通知栏小图标、Android 单色主题图标（Monochrome）原型。 |

> 其余方案各有明确受众：05/06/13 偏年轻漫画社区；07/14/17 偏文艺阅读；09/10/16/19 偏科技极客；20 偏轻松可爱。

## 文件结构与规格

```
design/app-icons/
├── icon_specs.py / icon_specs_11_15.py / icon_specs_16_20.py   设计源（SVG 路径与元数据）
├── generate.py             一键生成 SVG / PNG / 画廊 / 总览板 / README / ZIP
├── icons.json              机器可读清单（名称、风格、概念、色板、文件路径）
├── svg/01-amber-tome.svg … svg/20-kawaii-sticker-book.svg       20 个矢量源（512×512）
├── png/01-amber-tome.png … png/20-kawaii-sticker-book.png       20 个透明 PNG（512×512，RGBA）
├── preview/contact-sheet.html / contact-sheet.png               总览板网页与 PNG
├── preview/gallery.html                                         可搜索、可按分类筛选的交互画廊
└── README.md                                                    本说明
```

- 画布：`512 × 512`，图标主体圆角 tile：`x=16 y=16 w=480 h=480 rx=112`，四角 alpha=0。
- 主色延续漫匣品牌：陶土 `#9A4A12 / #B45309`、奶油纸 `#FFF8EF / #FFF4E2`、琥珀 `#FFB84D / #FFC857`、墨 `#241B14`；各风格方案独立扩展色板。
- 无外部图片、无 emoji、无第三方图标库；SVG 全为原创贝塞尔/几何路径。04/07/13/19 的少量文字使用系统字体（楷体/微软雅黑/Consolas）并带回退字体，其他图形完全不依赖字体。
- PNG 为 Chrome 无头渲染的 RGBA 透明图，适合应用商店、文档、演示或桌面快捷方式；如需 Android 自适应图标，可再将选定方案的背景层与前景图形拆分为 `ic_launcher_foreground.xml` + 纯色背景资源（本次未改动 App 内现有图标资源）。

## 重新生成

```powershell
Set-Location D:\\Develop\\code\\ManXia\\design\\app-icons
python generate.py
```
默认使用 `C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe`，可通过环境变量 `CHROME` 指定其他 Chrome/Chromium 路径。生成器会同时输出 `preview/contact-sheet.png` 与打包好的 ZIP。
"""
    (ROOT / "README.md").write_text(readme, encoding="utf-8")


def write_manifest():
    data = []
    for s in SPECS:
        d = {k: s[k] for k in ("number", "slug", "name", "style", "style_en", "concept", "colors", "recommend")}
        d["svg"] = f"svg/{s['slug']}.svg"
        d["png"] = f"png/{s['slug']}.png"
        data.append(d)
    (ROOT / "icons.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")


def make_zip(out_zip):
    if out_zip.exists():
        out_zip.unlink()
    with zipfile.ZipFile(out_zip, "w", zipfile.ZIP_DEFLATED) as z:
        for path in sorted(ROOT.rglob("*")):
            if not path.is_file():
                continue
            rel = path.relative_to(ROOT)
            if any(part.startswith(".") or part == "__pycache__" for part in rel.parts):
                continue
            if path.suffix.lower() == ".zip":
                continue
            z.write(path, f"ManXia-20-icon-concepts/{rel.as_posix()}")
    print(f"zip: {out_zip} ({out_zip.stat().st_size} bytes)")


def main():
    for d in (SVG_DIR, PNG_DIR, PREVIEW_DIR):
        d.mkdir(parents=True, exist_ok=True)
    # 1) SVG 写出 + XML 校验
    from xml.etree import ElementTree as ET
    for spec in SPECS:
        svg = full_svg(spec)
        ET.fromstring(svg.encode("utf-8"))
        (SVG_DIR / f"{spec['slug']}.svg").write_text(svg, encoding="utf-8")
    print(f"svg: {len(SPECS)} ok")
    # 2) PNG 渲染
    work = ROOT / ".render-work"
    work.mkdir(exist_ok=True)
    try:
        render_pngs(work)
    finally:
        shutil.rmtree(work, ignore_errors=True)
    # 3) 画廊 / 总览 / 清单 / 说明
    gallery_html()
    contact_sheet_html()
    write_manifest()
    write_readme()
    sheet_png = PREVIEW_DIR / "contact-sheet.png"
    work2 = ROOT / ".render-sheet"
    work2.mkdir(exist_ok=True)
    try:
        ok = chrome_screenshot(PREVIEW_DIR / "contact-sheet.html", sheet_png, 1920, 2720,
                               transparent=False, profile_dir=work2 / "profile")
        if not ok:
            raise RuntimeError("contact sheet render failed")
        print(f"contact sheet: {sheet_png} ({sheet_png.stat().st_size} bytes)")
    finally:
        shutil.rmtree(work2, ignore_errors=True)
    # 4) 打包
    dist = ROOT.parent.parent / "dist"
    dist.mkdir(exist_ok=True)
    make_zip(dist / "ManXia-20-icon-concepts.zip")
    shutil.copy2(sheet_png, dist / "ManXia-20-icon-concepts-preview.png")


if __name__ == "__main__":
    main()
