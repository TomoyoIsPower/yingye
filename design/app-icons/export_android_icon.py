# -*- coding: utf-8 -*-
"""把「08 夜读琉璃」导出为 Android 自适应图标图层（背景/前景 PNG 各密度）。"""
import os
import shutil
import subprocess
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent
PROJECT = ROOT.parent.parent
RES = PROJECT / "app" / "src" / "main" / "res"
CHROME = os.environ.get("CHROME", r"C:\Program Files\Google\Chrome\Application\chrome.exe")


DENSITIES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}

BG_SVG = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
<defs>
  <linearGradient id="b08" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#18213C"/><stop offset=".5" stop-color="#191428"/><stop offset="1" stop-color="#25123A"/></linearGradient>
  <filter id="blur08" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="46"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b08)"/>
<circle cx="132" cy="142" r="148" fill="#FF9B52" opacity=".72" filter="url(#blur08)"/>
<circle cx="386" cy="348" r="160" fill="#6D4FE0" opacity=".7" filter="url(#blur08)"/>
<circle cx="392" cy="124" r="102" fill="#FF6B81" opacity=".55" filter="url(#blur08)"/>
<circle cx="108" cy="390" r="112" fill="#2BC7C1" opacity=".48" filter="url(#blur08)"/>
</svg>"""

FG_SVG = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
<defs>
  <linearGradient id="book08" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".30"/><stop offset="1" stop-color="#FFFFFF" stop-opacity=".08"/></linearGradient>
  <linearGradient id="bm08" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE08D"/><stop offset=".6" stop-color="#FFB84D"/><stop offset="1" stop-color="#FF8A3D"/></linearGradient>
  <linearGradient id="edge08" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".8"/><stop offset=".4" stop-color="#FFFFFF" stop-opacity=".16"/><stop offset="1" stop-color="#FFFFFF" stop-opacity=".42"/></linearGradient>
  <filter id="sh08" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="18" stdDeviation="18" flood-color="#050716" flood-opacity=".55"/></filter>
  <filter id="glow08" x="-50%" y="-50%" width="200%" height="220%"><feDropShadow dx="0" dy="0" stdDeviation="14" flood-color="#FFB84D" flood-opacity=".62"/></filter>
</defs>
<g transform="translate(256 256) scale(0.74) translate(-256 -256)">
  <g filter="url(#sh08)">
    <rect x="84" y="104" width="344" height="312" rx="64" fill="#FFFFFF" fill-opacity=".10" stroke="url(#edge08)" stroke-width="3"/>
  </g>
  <path d="M116 138 C140 120 172 116 198 120" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" opacity=".35"/>
  <g filter="url(#sh08)">
    <path d="M250 214 C206 180 152 170 100 188 L100 350 C152 334 204 342 250 374 Z" fill="url(#book08)" stroke="url(#edge08)" stroke-width="4" stroke-linejoin="round"/>
    <path d="M262 214 C306 180 360 170 412 188 L412 350 C360 334 308 342 262 374 Z" fill="url(#book08)" stroke="url(#edge08)" stroke-width="4" stroke-linejoin="round"/>
    <path d="M256 214 L256 374" stroke="#FFFFFF" stroke-opacity=".72" stroke-width="5" stroke-linecap="round"/>
  </g>
  <g fill="none" stroke="#FFFFFF" stroke-width="6" stroke-linecap="round" opacity=".42">
    <path d="M132 228 C160 218 190 220 216 234"/><path d="M132 260 C160 250 188 252 212 268"/><path d="M132 292 C156 284 180 284 198 292"/>
    <path d="M380 228 C352 218 322 220 296 234"/><path d="M380 260 C352 250 324 252 300 268"/><path d="M380 292 C356 284 332 284 314 292"/>
  </g>
  <g filter="url(#glow08)">
    <path d="M318 120 Q318 110 328 110 L366 110 Q376 110 376 120 L372 252 L346 230 L322 254 Z" fill="url(#bm08)"/>
  </g>
  <path d="M338 124 L338 212" stroke="#FFF4D1" stroke-width="5" stroke-linecap="round" opacity=".62"/>
  <g fill="#FFFFFF">
    <path d="M124 116 L129 130 L143 135 L129 140 L124 154 L119 140 L105 135 L119 130 Z" opacity=".9"/>
    <circle cx="408" cy="276" r="5" opacity=".65"/><circle cx="144" cy="368" r="4" opacity=".55"/><circle cx="392" cy="382" r="3" opacity=".6"/>
  </g>
  <circle cx="122" cy="378" r="7" fill="#34D3C8" opacity=".9"/>
  <circle cx="404" cy="420" r="6" fill="#FFB84D" opacity=".8"/>
</g>
</svg>"""


def render(svg_path, png_path, size, transparent):
    page = png_path.with_suffix(".html")
    page.write_text(
        "<!doctype html><html><head><meta charset='utf-8'><style>"
        f"html,body{{margin:0;padding:0;width:{size}px;height:{size}px;overflow:hidden;background:transparent}}"
        f"img{{display:block;width:{size}px;height:{size}px}}</style></head><body>"
        f"<img src='{svg_path.as_uri()}'></body></html>", encoding="utf-8")
    args = [CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
            f"--window-size={size},{size}", "--virtual-time-budget=1500",
            f"--user-data-dir={ROOT / '.adaptive-profile'}"]
    if transparent:
        args.append("--default-background-color=00000000")
    args += [f"--screenshot={png_path}", page.as_uri()]
    subprocess.run(args, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=90)
    page.unlink(missing_ok=True)
    for _ in range(30):
        if png_path.exists() and png_path.stat().st_size > 500:
            return
        time.sleep(0.2)
    raise RuntimeError(f"render failed {png_path}")


def main():
    work = ROOT / ".adaptive-work"
    work.mkdir(exist_ok=True)
    try:
        bg_svg = work / "bg.svg"
        fg_svg = work / "fg.svg"
        bg_svg.write_text(BG_SVG, encoding="utf-8")
        fg_svg.write_text(FG_SVG, encoding="utf-8")
        for name, px in DENSITIES.items():
            d = RES / f"mipmap-{name}"
            d.mkdir(parents=True, exist_ok=True)
            render(bg_svg, d / "ic_launcher_bg.png", px, transparent=False)
            render(fg_svg, d / "ic_launcher_fg.png", px, transparent=True)
            print("exported", name, px)
        shutil.copy2(bg_svg, ROOT / "android-adaptive-bg.svg")
        shutil.copy2(fg_svg, ROOT / "android-adaptive-fg.svg")
    finally:
        shutil.rmtree(work, ignore_errors=True)
        shutil.rmtree(ROOT / ".adaptive-profile", ignore_errors=True)


if __name__ == "__main__":
    main()
