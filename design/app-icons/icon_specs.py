# -*- coding: utf-8 -*-
"""漫匣 ManXia · 20 款应用图标概念设计源（512×512 SVG 主体）。

每个方案都围绕漫匣的真实功能：书架/目录、SMB 局域网书源、漫画阅读、
翻页方向与过渡、自动翻页、收藏书签、下载管理等。
所有图形均为原创矢量绘制，无外部图片/字体依赖（印章字使用系统楷体回退）。
"""

SPECS = []


def add(slug, name, style, style_en, concept, colors, svg, recommend=False):
    SPECS.append({
        "number": len(SPECS) + 1,
        "slug": slug,
        "name": name,
        "style": style,
        "style_en": style_en,
        "concept": concept,
        "colors": colors,
        "svg": svg.strip(),
        "recommend": recommend,
    })


# ───────────────────────── 01 琥珀摊书 · 品牌经典扁平 ─────────────────────────
add(
    "01-amber-tome", "琥珀摊书", "品牌经典扁平", "Warm Brand Flat",
    "延续现版「摊开的奶油书页 + 琥珀书签」，陶土渐变底加纸纹颗粒与柔影，是品牌识别最稳的升级版。",
    ["#C96A1E", "#7B3510", "#FFF4E2", "#FFC15E"],
    r'''
<defs>
  <linearGradient id="b01" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#CE7225"/><stop offset=".55" stop-color="#A85017"/><stop offset="1" stop-color="#73310D"/>
  </linearGradient>
  <radialGradient id="g01" cx=".22" cy=".12" r=".9">
    <stop offset="0" stop-color="#FFD79C" stop-opacity=".62"/><stop offset="1" stop-color="#FFD79C" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="pl01" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#FFFBF2"/><stop offset="1" stop-color="#FBE8CE"/>
  </linearGradient>
  <linearGradient id="pr01" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#FFEBCF"/><stop offset="1" stop-color="#FFD6A4"/>
  </linearGradient>
  <linearGradient id="bm01" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#FFE08D"/><stop offset=".5" stop-color="#FFB84D"/><stop offset="1" stop-color="#F28C28"/>
  </linearGradient>
  <filter id="f01" x="-30%" y="-30%" width="160%" height="170%">
    <feDropShadow dx="0" dy="16" stdDeviation="14" flood-color="#351303" flood-opacity=".38"/>
  </filter>
  <filter id="blur01" x="-30%" y="-60%" width="160%" height="220%"><feGaussianBlur stdDeviation="11"/></filter>
  <pattern id="grain01" width="46" height="46" patternUnits="userSpaceOnUse">
    <circle cx="8" cy="10" r="1.6" fill="#FFE2B8"/><circle cx="30" cy="26" r="1.2" fill="#FFE2B8"/><circle cx="16" cy="38" r="1.1" fill="#FFE2B8"/>
  </pattern>
</defs>
<rect width="512" height="512" fill="url(#b01)"/>
<rect width="512" height="512" fill="url(#g01)"/>
<rect width="512" height="512" fill="url(#grain01)" opacity=".26"/>
<ellipse cx="256" cy="392" rx="172" ry="25" fill="#2E1002" opacity=".42" filter="url(#blur01)"/>
<!-- 书壳厚度 -->
<path d="M86 199 C148 173 212 181 256 209 L256 379 C212 353 148 343 86 367 Z" fill="#6B2F0D"/>
<path d="M426 199 C364 173 300 181 256 209 L256 379 C300 353 364 343 426 367 Z" fill="#5C270A"/>
<!-- 奶油书页 -->
<g filter="url(#f01)">
  <path d="M86 184 C148 158 212 166 256 194 L256 366 C212 340 148 330 86 354 Z" fill="url(#pl01)"/>
  <path d="M426 184 C364 158 300 166 256 194 L256 366 C300 340 364 330 426 354 Z" fill="url(#pr01)"/>
</g>
<!-- 纸面高光与文字行 -->
<path d="M100 196 C152 176 206 181 243 200" fill="none" stroke="#FFFFFF" stroke-opacity=".7" stroke-width="5" stroke-linecap="round"/>
<g fill="none" stroke="#C38A5D" stroke-width="6" stroke-linecap="round" opacity=".72">
  <path d="M118 226 C154 213 192 214 226 227"/>
  <path d="M118 254 C154 241 192 242 226 255"/>
  <path d="M118 282 C150 271 178 271 205 280"/>
</g>
<g fill="none" stroke="#D09462" stroke-width="6" stroke-linecap="round" opacity=".78">
  <path d="M394 226 C358 213 320 214 286 227"/>
  <path d="M394 254 C358 241 320 242 286 255"/>
  <path d="M394 282 C362 271 334 271 307 280"/>
</g>
<path d="M256 194 L256 366" stroke="#A85B22" stroke-width="5" stroke-linecap="round" opacity=".85"/>
<!-- 琥珀书签 -->
<g filter="url(#f01)">
  <path d="M318 112 Q318 102 328 102 L374 102 Q384 102 384 112 L380 250 L358 227 L332 252 Z" fill="url(#bm01)"/>
</g>
<path d="M337 118 L337 222" stroke="#FFF0C2" stroke-width="6" stroke-linecap="round" opacity=".55"/>
<!-- 点缀星光 -->
<g fill="#FFE9BD">
  <path d="M126 118 L132 134 L148 140 L132 146 L126 162 L120 146 L104 140 L120 134 Z" opacity=".9"/>
  <path d="M418 286 L422 296 L432 300 L422 304 L418 314 L414 304 L404 300 L414 296 Z" opacity=".75"/>
  <circle cx="166" cy="132" r="4" opacity=".55"/><circle cx="398" cy="150" r="3" opacity=".5"/>
</g>
''', recommend=True)


# ───────────────────────── 02 纸页折光 · 柔和几何折纸 ─────────────────────────
add(
    "02-paper-fold", "纸页折光", "柔和几何 / 折纸", "Soft Origami / Material",
    "奶油纸底上的折纸书页：外层琥珀、内页奶油，两翼像翻开的「M」与蝴蝶，红陶书签点亮收藏/阅读。",
    ["#FFF8EE", "#F2A65A", "#E0533D", "#9BC1A0"],
    r'''
<defs>
  <linearGradient id="b02" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#FFFBF4"/><stop offset=".6" stop-color="#FFF2E3"/><stop offset="1" stop-color="#FFE3CA"/>
  </linearGradient>
  <linearGradient id="ol02" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F7B267"/><stop offset="1" stop-color="#D97B2B"/></linearGradient>
  <linearGradient id="or02" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#C46520"/><stop offset="1" stop-color="#934113"/></linearGradient>
  <linearGradient id="in02" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFDF8"/><stop offset="1" stop-color="#FFE7C4"/></linearGradient>
  <linearGradient id="bm02" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F4765F"/><stop offset="1" stop-color="#D94C37"/></linearGradient>
  <filter id="s02" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="14" stdDeviation="13" flood-color="#8C4A1A" flood-opacity=".25"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b02)"/>
<circle cx="404" cy="112" r="148" fill="#FFD3B2" opacity=".58"/>
<circle cx="102" cy="408" r="158" fill="#D7E7C3" opacity=".66"/>
<circle cx="424" cy="416" r="58" fill="#FFE6A7" opacity=".6"/>
<ellipse cx="256" cy="414" rx="160" ry="24" fill="#B77B4C" opacity=".22"/>
<!-- 书签 -->
<g filter="url(#s02)">
  <path d="M300 96 Q300 84 312 84 L344 84 Q356 84 356 96 L356 206 L328 184 L300 206 Z" fill="url(#bm02)"/>
</g>
<path d="M316 98 L316 176" stroke="#FFD0C2" stroke-width="5" stroke-linecap="round" opacity=".55"/>
<!-- 折纸书页：外层两翼 -->
<g filter="url(#s02)">
  <path d="M256 212 L82 152 L82 350 L256 398 Z" fill="url(#ol02)"/>
  <path d="M256 212 L430 152 L430 350 L256 398 Z" fill="url(#or02)"/>
  <!-- 内折页 -->
  <path d="M256 212 L158 180 L158 356 L256 398 Z" fill="url(#in02)"/>
  <path d="M256 212 L354 180 L354 356 L256 398 Z" fill="#FFF0D8"/>
</g>
<!-- 折线高光与书脊 -->
<path d="M256 212 L158 180 M256 212 L354 180" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" opacity=".72"/>
<path d="M256 212 L256 398" stroke="#B85C1D" stroke-width="6" stroke-linecap="round"/>
<path d="M256 212 L158 180 L82 152" fill="none" stroke="#FFE2B8" stroke-width="4" stroke-linejoin="round" opacity=".6"/>
<path d="M256 212 L354 180 L430 152" fill="none" stroke="#5F2A0A" stroke-width="4" stroke-linejoin="round" opacity=".35"/>
<!-- 内页文字示意（极简短划） -->
<g fill="none" stroke="#E7AE75" stroke-width="7" stroke-linecap="round" opacity=".75">
  <path d="M180 254 L232 272"/><path d="M180 290 L232 308"/><path d="M280 272 L332 254"/><path d="M280 308 L332 290"/>
</g>
<!-- 装饰圆点与星芒 -->
<circle cx="122" cy="120" r="18" fill="#9BC1A0"/>
<circle cx="106" cy="106" r="6" fill="#FFF9F0" opacity=".85"/>
<path d="M400 286 L408 306 L428 314 L408 322 L400 342 L392 322 L372 314 L392 306 Z" fill="#B45309" opacity=".85"/>
<circle cx="395" cy="122" r="7" fill="#E0533D" opacity=".75"/>
<circle cx="132" cy="398" r="8" fill="#F4A261"/>
''', recommend=True)


# ───────────────────────── 03 墨线书签 · 极简线性 ─────────────────────────
add(
    "03-ink-line-bookmark", "墨线书签", "暗底线性极简", "Minimal Line Art",
    "深墨底 + 奶油细线条勾出摊开的书，琥珀色书签作为唯一亮色；细线暗示自动翻页的轻量与沉浸阅读。",
    ["#201813", "#FFF3E2", "#FFB84D"],
    r'''
<defs>
  <linearGradient id="b03" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2D231B"/><stop offset="1" stop-color="#17110D"/></linearGradient>
  <radialGradient id="g03" cx=".5" cy=".46" r=".55"><stop offset="0" stop-color="#FFB84D" stop-opacity=".14"/><stop offset="1" stop-color="#FFB84D" stop-opacity="0"/></radialGradient>
  <linearGradient id="bm03" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFD47F"/><stop offset="1" stop-color="#FFA93A"/></linearGradient>
  <filter id="glow03" x="-40%" y="-40%" width="180%" height="180%"><feDropShadow dx="0" dy="0" stdDeviation="10" flood-color="#FFB84D" flood-opacity=".35"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b03)"/>
<rect width="512" height="512" fill="url(#g03)"/>
<!-- 外圈细弧：自动翻页的循环轨迹 -->
<path d="M114 152 A170 170 0 0 1 408 166" fill="none" stroke="#FFB84D" stroke-width="5" stroke-linecap="round" opacity=".55"/>
<path d="M397 142 L410 168 L382 166" fill="none" stroke="#FFB84D" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" opacity=".8"/>
<!-- 线性摊开书 -->
<g fill="none" stroke="#FFF3E2" stroke-width="15" stroke-linecap="round" stroke-linejoin="round">
  <path d="M90 196 C152 171 216 178 256 214 L256 380 C216 348 152 338 90 360 Z"/>
  <path d="M422 196 C360 171 296 178 256 214 L256 380 C296 348 360 338 422 360 Z"/>
  <path d="M256 214 L256 380" stroke-width="11" opacity=".72"/>
</g>
<!-- 内页行 -->
<g fill="none" stroke="#FFD9A4" stroke-width="7" stroke-linecap="round" opacity=".62">
  <path d="M126 234 C160 223 194 224 224 238"/><path d="M126 268 C156 258 186 258 212 268"/><path d="M126 302 C150 294 176 294 198 300"/>
  <path d="M386 234 C352 223 318 224 288 238"/><path d="M386 268 C356 258 326 258 300 268"/><path d="M386 302 C362 294 336 294 314 300"/>
</g>
<!-- 琥珀书签 -->
<g filter="url(#glow03)">
  <path d="M328 112 L378 112 L378 246 L353 224 L328 246 Z" fill="url(#bm03)"/>
</g>
<path d="M344 124 L344 204" stroke="#FFF1D0" stroke-width="5" stroke-linecap="round" opacity=".52"/>
<circle cx="256" cy="92" r="7" fill="#FFF3E2" opacity=".85"/>
<circle cx="256" cy="422" r="6" fill="#FFB84D" opacity=".8"/>
''')


# ───────────────────────── 04 漫印 · 新中式印章 ─────────────────────────
add(
    "04-man-seal", "漫印", "新中式印章", "Neo-Chinese Seal",
    "琥珀金线框内的朱砂方印，中央一枚「漫」字，下方金色书签流苏；东方文化气质与品牌名直接绑定。",
    ["#1C1511", "#C84B31", "#F5E6CF", "#E8B86A"],
    r'''
<defs>
  <radialGradient id="b04" cx=".5" cy=".42" r=".75"><stop offset="0" stop-color="#33261D"/><stop offset="1" stop-color="#17110D"/></radialGradient>
  <linearGradient id="seal04" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#DC5A3B"/><stop offset=".55" stop-color="#C2452B"/><stop offset="1" stop-color="#9E2F1D"/></linearGradient>
  <linearGradient id="gold04" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFE3A6"/><stop offset="1" stop-color="#D69A45"/></linearGradient>
  <filter id="sh04" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="12" stdDeviation="12" flood-color="#000000" flood-opacity=".42"/></filter>
  <filter id="rough04" x="-10%" y="-10%" width="120%" height="120%">
    <feTurbulence type="fractalNoise" baseFrequency=".035" numOctaves="2" seed="11" result="n"/>
    <feDisplacementMap in="SourceGraphic" in2="n" scale="5" xChannelSelector="R" yChannelSelector="G"/>
  </filter>
</defs>
<rect width="512" height="512" fill="url(#b04)"/>
<!-- 祥云/远山暗纹 -->
<g fill="none" stroke="#E8B86A" stroke-opacity=".18" stroke-width="4" stroke-linecap="round">
  <path d="M50 372 C86 340 112 356 132 334 C146 318 168 324 176 344"/>
  <path d="M448 150 C420 128 394 146 376 126 C362 110 340 116 332 134"/>
  <circle cx="256" cy="256" r="202" stroke-opacity=".12"/>
</g>
<!-- 金色外框 -->
<rect x="62" y="62" width="388" height="388" rx="86" fill="none" stroke="url(#gold04)" stroke-width="5" opacity=".9"/>
<rect x="82" y="82" width="348" height="348" rx="72" fill="none" stroke="#E8B86A" stroke-width="2.5" opacity=".45"/>
<!-- 朱砂印 -->
<g filter="url(#sh04)">
  <rect x="126" y="112" width="260" height="260" rx="56" fill="url(#seal04)"/>
</g>
<g filter="url(#rough04)">
  <rect x="140" y="126" width="232" height="232" rx="46" fill="none" stroke="#FFE9CE" stroke-width="5" opacity=".78"/>
</g>
<!-- 印面纹理 -->
<g fill="#7A1E10" opacity=".22">
  <circle cx="166" cy="166" r="3"/><circle cx="352" cy="156" r="2.5"/><circle cx="346" cy="346" r="3"/>
  <circle cx="162" cy="340" r="2.4"/><circle cx="196" cy="140" r="2"/><circle cx="324" cy="354" r="2"/>
</g>
<!-- 漫字 -->
<text x="256" y="316" text-anchor="middle" font-family="'KaiTi','STKaiti','Microsoft YaHei','Noto Serif SC',serif" font-size="188" font-weight="700" fill="#FFF2DD">漫</text>
<!-- 金色小书签流苏 -->
<g filter="url(#sh04)">
  <path d="M300 372 L336 372 L336 442 L318 426 L300 442 Z" fill="url(#gold04)"/>
</g>
<circle cx="318" cy="384" r="5" fill="#7A2F16" opacity=".65"/>
<circle cx="112" cy="118" r="5" fill="#E8B86A" opacity=".8"/>
<circle cx="404" cy="400" r="4" fill="#E8B86A" opacity=".65"/>
''', recommend=True)


# ───────────────────────── 05 像素漫画匣 · 8-bit 复古 ─────────────────────────
add(
    "05-pixel-cartridge", "像素漫画匣", "8-bit 像素艺术", "Retro Pixel Art",
    "深夜蓝底上的像素摊书、金色像素书签与彩色星点，像掌机里的漫画卡带，俏皮又极客。",
    ["#1D1B3A", "#FFF1D6", "#E76F51", "#4ECDC4", "#FFC857"],
    r'''
<defs>
  <pattern id="pxgrid05" width="32" height="32" patternUnits="userSpaceOnUse">
    <path d="M32 0 L0 0 0 32" fill="none" stroke="#FFFFFF" stroke-opacity=".045" stroke-width="2"/>
  </pattern>
</defs>
<rect width="512" height="512" fill="#1D1B3A"/>
<rect width="512" height="512" fill="url(#pxgrid05)"/>
<!-- 角落像素点缀 -->
<g fill="#2B2960">
  <rect x="48" y="64" width="32" height="32"/><rect x="80" y="96" width="16" height="16"/><rect x="432" y="80" width="16" height="16"/><rect x="416" y="96" width="32" height="48"/>
  <rect x="48" y="400" width="32" height="48"/><rect x="80" y="432" width="16" height="16"/><rect x="432" y="384" width="32" height="32"/>
</g>
<!-- 像素光晕/星 -->
<g fill="#4ECDC4"><rect x="112" y="112" width="16" height="16"/><rect x="96" y="128" width="16" height="16"/><rect x="128" y="128" width="16" height="16"/><rect x="112" y="144" width="16" height="16"/></g>
<g fill="#FFC857"><rect x="368" y="112" width="16" height="16"/><rect x="384" y="128" width="16" height="16"/><rect x="352" y="128" width="16" height="16"/><rect x="368" y="144" width="16" height="16"/><rect x="368" y="128" width="16" height="16"/></g>
<g fill="#E76F51"><rect x="400" y="192" width="16" height="16"/><rect x="384" y="208" width="16" height="16"/><rect x="416" y="208" width="16" height="16"/><rect x="400" y="224" width="16" height="16"/></g>
<!-- 像素书背后阴影 -->
<rect x="80" y="192" width="352" height="224" fill="#0E0D24"/>
<!-- 陶土封面块 -->
<g fill="#E76F51">
  <rect x="96" y="160" width="144" height="32"/><rect x="272" y="160" width="144" height="32"/>
  <rect x="80" y="192" width="160" height="208"/><rect x="272" y="192" width="160" height="208"/>
</g>
<!-- 书页块 -->
<g fill="#FFF1D6">
  <rect x="112" y="160" width="112" height="16"/><rect x="288" y="160" width="112" height="16"/>
  <rect x="96" y="192" width="144" height="176"/><rect x="272" y="192" width="144" height="176"/>
</g>
<g fill="#FFE2B8">
  <rect x="288" y="192" width="112" height="176"/>
</g>
<!-- 像素书脊 -->
<rect x="240" y="176" width="32" height="208" fill="#2B2140"/><rect x="248" y="192" width="16" height="176" fill="#B45309"/>
<!-- 左页文字像素线 -->
<g fill="#D9825B">
  <rect x="128" y="232" width="80" height="16"/><rect x="128" y="264" width="96" height="16"/><rect x="128" y="296" width="64" height="16"/>
</g>
<g fill="#E29A72">
  <rect x="304" y="232" width="80" height="16"/><rect x="304" y="264" width="96" height="16"/><rect x="304" y="296" width="64" height="16"/>
</g>
<!-- 金色像素书签 -->
<rect x="368" y="112" width="32" height="128" fill="#FFC857"/>
<rect x="368" y="112" width="32" height="16" fill="#FFE6A3"/><rect x="384" y="128" width="16" height="16" fill="#FFE6A3"/>
<rect x="376" y="240" width="16" height="16" fill="#FFC857"/>
<!-- 底部像素高亮 -->
<g fill="#4ECDC4" opacity=".9"><rect x="96" y="384" width="32" height="16"/><rect x="128" y="384" width="16" height="16"/><rect x="368" y="384" width="32" height="16"/><rect x="352" y="384" width="16" height="16"/></g>
''')


# ───────────────────────── 06 网点冲击 · 日漫分镜 ─────────────────────────
add(
    "06-manga-halftone", "网点冲击", "日漫网点 / 波普分镜", "Manga Screentone",
    "珊瑚红日轮 + 黑色漫画网点 + 速度线，中央粗描边摊书与页角翻飞，热血少年漫的封面冲击感。",
    ["#FFF4E4", "#1C1714", "#E4572E", "#FFC857"],
    r'''
<defs>
  <pattern id="dots06" width="18" height="18" patternUnits="userSpaceOnUse" patternTransform="rotate(24)">
    <circle cx="5" cy="5" r="4.4" fill="#1C1714"/>
  </pattern>
  <pattern id="dots06b" width="14" height="14" patternUnits="userSpaceOnUse" patternTransform="rotate(24)">
    <circle cx="4" cy="4" r="2.6" fill="#1C1714"/>
  </pattern>
  <clipPath id="sun06"><circle cx="270" cy="238" r="165"/></clipPath>
  <filter id="sh06" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="8" dy="10" stdDeviation="0" flood-color="#1C1714"/></filter>
</defs>
<rect width="512" height="512" fill="#FFF4E4"/>
<!-- 斜向分镜色块 -->
<path d="M16 16 H250 L128 496 H16 Z" fill="#FFE2C4"/>
<path d="M360 16 H496 V238 L424 198 Z" fill="#1C1714"/>
<!-- 速度线 -->
<g stroke="#1C1714" stroke-width="5" stroke-linecap="round" opacity=".85">
  <path d="M54 128 L138 180"/><path d="M42 192 L110 218"/><path d="M42 322 L120 302"/><path d="M74 410 L154 360"/>
  <path d="M454 294 L396 274"/><path d="M446 352 L386 322"/><path d="M406 432 L360 380"/>
</g>
<g stroke="#E4572E" stroke-width="4" stroke-linecap="round" opacity=".8">
  <path d="M214 74 L246 118"/><path d="M308 62 L290 112"/><path d="M390 78 L358 124"/>
</g>
<!-- 太阳与网点 -->
<circle cx="270" cy="238" r="165" fill="#E4572E"/>
<g clip-path="url(#sun06)">
  <rect x="300" y="70" width="160" height="340" fill="url(#dots06)" opacity=".88"/>
  <path d="M80 300 L460 140 L460 360 L80 470 Z" fill="#1C1714" opacity=".12"/>
</g>
<circle cx="270" cy="238" r="165" fill="none" stroke="#1C1714" stroke-width="10"/>
<!-- 右上黑底里的白色星星 -->
<path d="M438 76 L446 96 L466 104 L446 112 L438 132 L430 112 L410 104 L430 96 Z" fill="#FFF4E4"/>
<circle cx="388" cy="152" r="7" fill="#FFC857"/>
<!-- 中央摊书（粗描边） -->
<g transform="rotate(-3 256 300)" filter="url(#sh06)">
  <path d="M252 206 C206 174 148 166 84 186 L84 358 C148 338 204 344 252 378 Z" fill="#FFFDF8" stroke="#1C1714" stroke-width="12" stroke-linejoin="round"/>
  <path d="M260 206 C306 174 364 166 428 186 L428 358 C364 338 308 344 260 378 Z" fill="#FFF4E4" stroke="#1C1714" stroke-width="12" stroke-linejoin="round"/>
  <path d="M256 206 L256 378" stroke="#1C1714" stroke-width="12" stroke-linecap="round"/>
</g>
<!-- 页内线条 -->
<g fill="none" stroke="#1C1714" stroke-width="7" stroke-linecap="round" opacity=".88">
  <path d="M112 230 C150 220 188 224 218 240"/><path d="M112 262 C150 252 188 256 218 272"/><path d="M112 294 C146 285 176 287 200 298"/>
  <path d="M300 240 C330 224 368 220 406 230"/><path d="M300 272 C330 256 368 252 406 262"/><path d="M300 294 C326 286 354 285 382 292"/>
</g>
<!-- 琥珀书签 -->
<path d="M326 116 L376 122 L374 236 L348 216 L326 240 Z" fill="#FFC857" stroke="#1C1714" stroke-width="10" stroke-linejoin="round"/>
<!-- 速度线/爆炸小角 -->
<path d="M74 220 L116 234 L88 252 Z" fill="#1C1714"/>
<path d="M448 394 L410 380 L432 366 Z" fill="#1C1714"/>
<g fill="#1C1714"><circle cx="96" cy="424" r="8"/><circle cx="424" cy="68" r="8"/><circle cx="130" cy="86" r="5"/></g>
''')


# ───────────────────────── 07 水墨漫卷 · 新中式水墨 ─────────────────────────
add(
    "07-sumi-ink-scroll", "水墨漫卷", "新中式水墨 / 写意", "Sumi-e Ink Scroll",
    "宣纸底色上的墨色摊书与朱砂落日，飞白笔触、墨点与一抹朱红书签，像展开一卷画册。",
    ["#F1E5D1", "#2A221D", "#8B4A35", "#C34A32"],
    r'''
<defs>
  <linearGradient id="b07" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F8EFE0"/><stop offset=".55" stop-color="#F0E2CD"/><stop offset="1" stop-color="#E6D3B9"/></linearGradient>
  <radialGradient id="ink07" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#241D19" stop-opacity=".55"/><stop offset=".65" stop-color="#3A2E26" stop-opacity=".28"/><stop offset="1" stop-color="#3A2E26" stop-opacity="0"/></radialGradient>
  <radialGradient id="ink07b" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#4A3A30" stop-opacity=".45"/><stop offset="1" stop-color="#4A3A30" stop-opacity="0"/></radialGradient>
  <filter id="blur07" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="10"/></filter>
  <filter id="dry07" x="-10%" y="-10%" width="120%" height="120%">
    <feTurbulence type="fractalNoise" baseFrequency=".04 .09" numOctaves="2" seed="7" result="n"/>
    <feDisplacementMap in="SourceGraphic" in2="n" scale="9" xChannelSelector="R" yChannelSelector="G"/>
  </filter>
</defs>
<rect width="512" height="512" fill="url(#b07)"/>
<!-- 宣纸纤维与颗粒 -->
<g stroke="#B8A081" stroke-opacity=".25" stroke-width="2" stroke-linecap="round">
  <path d="M54 88 L108 74"/><path d="M392 80 L456 96"/><path d="M60 422 L134 440"/><path d="M368 444 L454 418"/>
  <path d="M82 286 L112 280"/><path d="M426 260 L462 268"/><path d="M220 74 L262 66"/><path d="M242 450 L274 460"/>
</g>
<!-- 淡墨晕染 -->
<circle cx="146" cy="154" r="130" fill="url(#ink07)"/>
<circle cx="388" cy="382" r="140" fill="url(#ink07b)"/>
<ellipse cx="256" cy="398" rx="188" ry="38" fill="#4A3A30" opacity=".2" filter="url(#blur07)"/>
<!-- 朱砂落日 -->
<circle cx="388" cy="138" r="62" fill="#C34A32" opacity=".92"/>
<circle cx="388" cy="138" r="62" fill="none" stroke="#8E2D1E" stroke-width="3" opacity=".35"/>
<!-- 飞鸟笔触 -->
<g fill="none" stroke="#2A221D" stroke-width="7" stroke-linecap="round" opacity=".8">
  <path d="M92 106 Q108 94 122 104 Q136 92 152 102"/><path d="M160 72 Q170 65 180 71 Q190 64 200 70" stroke-width="5"/>
</g>
<!-- 墨色摊书：左页深墨，右页淡墨 -->
<g filter="url(#dry07)">
  <path d="M256 214 C208 180 148 172 84 192 C100 244 102 304 82 360 C144 336 206 344 256 382 Z" fill="#2A211C"/>
  <path d="M256 214 C304 180 364 172 428 192 C412 244 410 304 430 360 C368 336 306 344 256 382 Z" fill="#4B3B30"/>
</g>
<!-- 飞白高光/书页笔意 -->
<g fill="none" stroke="#F3E6D2" stroke-linecap="round" opacity=".72">
  <path d="M114 222 C158 212 198 218 230 234" stroke-width="7"/>
  <path d="M114 252 C154 244 192 248 220 262" stroke-width="6"/>
  <path d="M114 282 C146 276 178 278 198 288" stroke-width="5"/>
  <path d="M296 236 C330 220 368 216 408 226" stroke-width="7"/>
  <path d="M300 264 C334 252 368 250 404 258" stroke-width="6"/>
  <path d="M314 288 C342 280 370 280 394 286" stroke-width="5"/>
</g>
<path d="M256 214 L256 382" stroke="#DCC5A6" stroke-width="5" stroke-linecap="round" opacity=".85"/>
<!-- 朱砂书签与闲章 -->
<path d="M330 118 L372 116 L376 228 L352 208 L332 232 Z" fill="#C34A32"/>
<path d="M346 136 L348 196" stroke="#F6D7C4" stroke-width="5" stroke-linecap="round" opacity=".5"/>
<rect x="80" y="386" width="62" height="62" rx="10" fill="#B23E2A" opacity=".92" transform="rotate(-5 111 417)"/>
<text x="111" y="430" text-anchor="middle" font-family="'KaiTi','STKaiti','Microsoft YaHei',serif" font-weight="700" font-size="42" fill="#F6E5D0">匣</text>
<!-- 墨点 -->
<g fill="#2A221D" opacity=".7">
  <circle cx="72" cy="128" r="5"/><circle cx="88" cy="144" r="2.6"/><circle cx="442" cy="292" r="4"/><circle cx="420" cy="316" r="2.4"/><circle cx="152" cy="410" r="3"/>
</g>
''')


# ───────────────────────── 08 夜读琉璃 · 玻璃拟态 ─────────────────────────
add(
    "08-glass-night-reader", "夜读琉璃", "暗色玻璃拟态", "Dark Glassmorphism",
    "深靛夜色中的暖橙/珊瑚/青色光晕，磨砂玻璃书页与发光琥珀书签；适合夜间护眼阅读与现代化商店展示。",
    ["#151B31", "#8B5CF6", "#FFB84D", "#FF7A6B", "#34D3C8"],
    r'''
<defs>
  <linearGradient id="b08" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#18213C"/><stop offset=".5" stop-color="#191428"/><stop offset="1" stop-color="#25123A"/></linearGradient>
  <linearGradient id="book08" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".30"/><stop offset="1" stop-color="#FFFFFF" stop-opacity=".08"/></linearGradient>
  <linearGradient id="bm08" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE08D"/><stop offset=".6" stop-color="#FFB84D"/><stop offset="1" stop-color="#FF8A3D"/></linearGradient>
  <linearGradient id="edge08" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".8"/><stop offset=".4" stop-color="#FFFFFF" stop-opacity=".16"/><stop offset="1" stop-color="#FFFFFF" stop-opacity=".42"/></linearGradient>
  <filter id="blur08" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="46"/></filter>
  <filter id="feed08" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="7"/></filter>
  <filter id="sh08" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="18" stdDeviation="18" flood-color="#050716" flood-opacity=".55"/></filter>
  <filter id="glow08" x="-50%" y="-50%" width="200%" height="220%"><feDropShadow dx="0" dy="0" stdDeviation="14" flood-color="#FFB84D" flood-opacity=".62"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b08)"/>
<!-- 背光光晕 -->
<circle cx="132" cy="142" r="148" fill="#FF9B52" opacity=".72" filter="url(#blur08)"/>
<circle cx="386" cy="348" r="160" fill="#6D4FE0" opacity=".7" filter="url(#blur08)"/>
<circle cx="392" cy="124" r="102" fill="#FF6B81" opacity=".55" filter="url(#blur08)"/>
<circle cx="108" cy="390" r="112" fill="#2BC7C1" opacity=".48" filter="url(#blur08)"/>
<!-- 磨砂玻璃大圆角面板 -->
<g filter="url(#sh08)">
  <rect x="84" y="104" width="344" height="312" rx="64" fill="#FFFFFF" fill-opacity=".10" stroke="url(#edge08)" stroke-width="3"/>
</g>
<path d="M116 138 C140 120 172 116 198 120" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" opacity=".35"/>
<!-- 玻璃摊书 -->
<g filter="url(#sh08)">
  <path d="M250 214 C206 180 152 170 100 188 L100 350 C152 334 204 342 250 374 Z" fill="url(#book08)" stroke="url(#edge08)" stroke-width="4" stroke-linejoin="round"/>
  <path d="M262 214 C306 180 360 170 412 188 L412 350 C360 334 308 342 262 374 Z" fill="url(#book08)" stroke="url(#edge08)" stroke-width="4" stroke-linejoin="round"/>
  <path d="M256 214 L256 374" stroke="#FFFFFF" stroke-opacity=".72" stroke-width="5" stroke-linecap="round"/>
</g>
<!-- 半透明内页行 -->
<g fill="none" stroke="#FFFFFF" stroke-width="6" stroke-linecap="round" opacity=".42">
  <path d="M132 228 C160 218 190 220 216 234"/><path d="M132 260 C160 250 188 252 212 264"/><path d="M132 292 C156 284 180 284 198 292"/>
  <path d="M380 228 C352 218 322 220 296 234"/><path d="M380 260 C352 250 324 252 300 264"/><path d="M380 292 C356 284 332 284 314 292"/>
</g>
<!-- 发光琥珀书签 -->
<g filter="url(#glow08)">
  <path d="M318 120 Q318 110 328 110 L366 110 Q376 110 376 120 L372 252 L346 230 L322 254 Z" fill="url(#bm08)"/>
</g>
<path d="M338 124 L338 212" stroke="#FFF4D1" stroke-width="5" stroke-linecap="round" opacity=".62"/>
<!-- 高光星点 -->
<g fill="#FFFFFF">
  <path d="M124 116 L129 130 L143 135 L129 140 L124 154 L119 140 L105 135 L119 130 Z" opacity=".9"/>
  <circle cx="408" cy="276" r="5" opacity=".65"/><circle cx="144" cy="368" r="4" opacity=".55"/><circle cx="392" cy="382" r="3" opacity=".6"/>
</g>
<!-- 玻璃面板小圆点按钮装饰 -->
<circle cx="122" cy="378" r="7" fill="#34D3C8" opacity=".9"/>
<circle cx="404" cy="420" r="6" fill="#FFB84D" opacity=".8"/>
''', recommend=True)


# ───────────────────────── 09 霓虹翻页 · 赛博霓虹 ─────────────────────────
add(
    "09-neon-night-reader", "霓虹翻页", "赛博朋克霓虹", "Cyberpunk Neon",
    "墨黑底上的青/品红霓虹书页与琥珀翻页箭头，透视网格和 SMB 信号节点，表现自动翻页、无线书源与夜间模式。",
    ["#090B1A", "#4DE8FF", "#FF4FD8", "#FFB84D"],
    r'''
<defs>
  <linearGradient id="b09" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#070916"/><stop offset=".55" stop-color="#120B25"/><stop offset="1" stop-color="#200A2B"/></linearGradient>
  <radialGradient id="glow09" cx=".5" cy=".45" r=".62"><stop offset="0" stop-color="#3B1D6E" stop-opacity=".55"/><stop offset="1" stop-color="#0A0B1A" stop-opacity="0"/></radialGradient>
  <filter id="neon09" x="-40%" y="-40%" width="180%" height="180%">
    <feGaussianBlur in="SourceGraphic" stdDeviation="8" result="b1"/><feGaussianBlur in="SourceGraphic" stdDeviation="3" result="b2"/>
    <feMerge><feMergeNode in="b1"/><feMergeNode in="b2"/><feMergeNode in="SourceGraphic"/></feMerge>
  </filter>
  <filter id="soft09" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="2.4" result="b"/><feMerge><feMergeNode in="b"/><feMergeNode in="SourceGraphic"/></feMerge></filter>
  <linearGradient id="cyan09" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#8CF6FF"/><stop offset="1" stop-color="#25D6F2"/></linearGradient>
  <linearGradient id="pink09" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FF7BE5"/><stop offset="1" stop-color="#FF3FCB"/></linearGradient>
</defs>
<rect width="512" height="512" fill="url(#b09)"/>
<rect width="512" height="512" fill="url(#glow09)"/>
<!-- 透视网格地面 -->
<g stroke="#4DE8FF" stroke-opacity=".24" stroke-width="2" fill="none">
  <path d="M54 392 L458 392"/><path d="M70 408 L442 408"/><path d="M92 428 L420 428"/><path d="M122 452 L390 452"/>
  <path d="M256 392 L256 472"/><path d="M196 392 L138 472"/><path d="M316 392 L374 472"/><path d="M120 392 L46 472"/><path d="M392 392 L466 472"/>
</g>
<g stroke="#FF4FD8" stroke-opacity=".28" stroke-width="2"><path d="M54 392 H458"/><path d="M86 416 H426"/></g>
<!-- 扫描线 -->
<g fill="#4DE8FF" opacity=".06"><rect x="0" y="86" width="512" height="6"/><rect x="0" y="150" width="512" height="3"/><rect x="0" y="358" width="512" height="4"/></g>
<!-- SMB 信号节点 -->
<g fill="none" stroke="#4DE8FF" stroke-width="4" stroke-linecap="round" opacity=".85">
  <circle cx="396" cy="146" r="8"/><circle cx="428" cy="118" r="5"/><circle cx="434" cy="176" r="5"/>
  <path d="M390 136 L382 118"/><path d="M404 146 L422 120"/><path d="M404 152 L428 174"/>
</g>
<g fill="#FFB84D"><circle cx="382" cy="118" r="4"/></g>
<!-- 霓虹摊书：左青右粉 -->
<g fill="none" stroke-linejoin="round" stroke-linecap="round">
  <g filter="url(#neon09)">
    <path d="M254 208 C208 172 148 164 92 184 L92 354 C148 334 206 342 254 376 Z" stroke="url(#cyan09)" stroke-width="10"/>
    <path d="M258 208 C304 172 364 164 420 184 L420 354 C364 334 306 342 258 376 Z" stroke="url(#pink09)" stroke-width="10"/>
    <path d="M256 208 L256 376" stroke="#FFB84D" stroke-width="8"/>
  </g>
  <g stroke-width="6" opacity=".9">
    <path d="M122 224 C158 212 194 216 224 234" stroke="#4DE8FF"/><path d="M122 258 C156 248 190 250 216 264" stroke="#4DE8FF" opacity=".7"/><path d="M122 292 C148 284 174 286 196 296" stroke="#4DE8FF" opacity=".5"/>
    <path d="M390 224 C354 212 318 216 288 234" stroke="#FF4FD8"/><path d="M390 258 C356 248 322 250 296 264" stroke="#FF4FD8" opacity=".7"/><path d="M390 292 C364 284 338 286 316 296" stroke="#FF4FD8" opacity=".5"/>
  </g>
</g>
<!-- 发光书签 -->
<g filter="url(#neon09)">
  <path d="M324 116 L372 110 L374 238 L350 218 L326 244 Z" fill="#FFB84D"/>
</g>
<path d="M342 126 L342 202" stroke="#FFF6D9" stroke-width="5" stroke-linecap="round" opacity=".65"/>
<!-- 自动翻页双箭头 -->
<g fill="none" stroke="#FFB84D" stroke-width="9" stroke-linecap="round" stroke-linejoin="round" filter="url(#soft09)">
  <path d="M124 104 L154 126 L124 148"/><path d="M164 104 L194 126 L164 148"/>
</g>
<!-- 小星芒 -->
<g fill="#8CF6FF" opacity=".9"><path d="M406 260 L410 272 L422 276 L410 280 L406 292 L402 280 L390 276 L402 272 Z"/></g>
<circle cx="110" cy="390" r="5" fill="#FF4FD8"/><circle cx="416" cy="390" r="4" fill="#4DE8FF"/>
''')


# ───────────────────────── 10 等距漫匣 · 2.5D 等距 ─────────────────────────
add(
    "10-isometric-comic-box", "等距漫匣", "等距 2.5D 立体", "Isometric 3D / 2.5D",
    "等距视角的奶油摊书与悬浮的 SMB/本地漫画方块，虚线连接成局域网书源；几何明暗面自带空间感。",
    ["#FFF1DF", "#FFE1BD", "#9A4A12", "#3C9D95", "#ED7B52"],
    r'''
<defs>
  <linearGradient id="b10" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFF8EE"/><stop offset=".6" stop-color="#FFEBD2"/><stop offset="1" stop-color="#FFDDB9"/></linearGradient>
  <linearGradient id="pl10" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFFCF5"/><stop offset="1" stop-color="#FFE8C8"/></linearGradient>
  <linearGradient id="pr10" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFEBCF"/><stop offset="1" stop-color="#FFCB98"/></linearGradient>
  <linearGradient id="bm10" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE08D"/><stop offset="1" stop-color="#F59A2B"/></linearGradient>
  <filter id="sh10" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="16" stdDeviation="14" flood-color="#8C4316" flood-opacity=".25"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b10)"/>
<!-- 等距背景网格 -->
<g stroke="#D99B67" stroke-width="2" opacity=".2">
  <path d="M16 184 L256 76 L496 184"/><path d="M16 292 L256 184 L496 292"/><path d="M16 400 L256 292 L496 400"/>
  <path d="M144 16 L48 480"/><path d="M256 16 L160 480"/><path d="M368 16 L272 480"/><path d="M480 16 L384 480"/>
</g>
<circle cx="256" cy="248" r="188" fill="#FFF8EE" opacity=".74"/>
<!-- 连接虚线：SMB 节点 → 书 -->
<g fill="none" stroke="#9A4A12" stroke-width="4" stroke-dasharray="4 10" stroke-linecap="round" opacity=".55">
  <path d="M126 164 L188 230"/><path d="M390 154 L330 222"/>
</g>
<!-- 左上青色小方块（SMB / 云） -->
<g transform="translate(88 122)">
  <path d="M0 24 L24 12 L48 24 L24 36 Z" fill="#8FDCD4"/><path d="M0 24 L24 36 L24 64 L0 52 Z" fill="#3C9D95"/><path d="M48 24 L24 36 L24 64 L48 52 Z" fill="#2A7E78"/>
  <path d="M18 24 L24 21 L30 24 L24 27 Z" fill="#FFF8EE" opacity=".75"/>
</g>
<!-- 右上珊瑚小方块（本地漫画） -->
<g transform="translate(386 112)">
  <path d="M0 22 L22 11 L44 22 L22 33 Z" fill="#FFB28C"/><path d="M0 22 L22 33 L22 60 L0 49 Z" fill="#ED7B52"/><path d="M44 22 L22 33 L22 60 L44 49 Z" fill="#C55A36"/>
  <path d="M16 22 L22 19 L28 22 L22 25 Z" fill="#FFF8EE" opacity=".7"/>
</g>
<!-- 地面投影 -->
<ellipse cx="256" cy="412" rx="164" ry="26" fill="#8C4316" opacity=".2" filter="url(#sh10)"/>
<!-- 等距摊书（下层厚度） -->
<path d="M256 314 L86 238 L86 372 L256 448 Z" fill="#D28A4E"/>
<path d="M256 314 L426 238 L426 372 L256 448 Z" fill="#B56D38"/>
<path d="M256 296 L82 218 L82 346 L256 424 Z" fill="#8C4316"/>
<path d="M256 296 L430 218 L430 346 L256 424 Z" fill="#6E3210"/>
<!-- 书签（悬浮在书脊上方） -->
<g filter="url(#sh10)">
  <path d="M300 116 L360 142 L352 254 L326 236 L300 252 Z" fill="url(#bm10)"/>
</g>
<path d="M318 130 L348 144" stroke="#FFF2CE" stroke-width="5" stroke-linecap="round" opacity=".6"/>
<!-- 等距摊书（上层书页） -->
<g filter="url(#sh10)">
  <path d="M256 292 L84 214 L84 344 L256 424 Z" fill="url(#pl10)"/>
  <path d="M256 292 L428 214 L428 344 L256 424 Z" fill="url(#pr10)"/>
</g>
<path d="M256 292 L84 214" stroke="#FFFFFF" stroke-width="4" opacity=".8"/>
<path d="M256 292 L256 424" stroke="#A85B22" stroke-width="6" stroke-linecap="round"/>
<!-- 透视文字行 -->
<g fill="none" stroke="#C68A58" stroke-width="6" stroke-linecap="round" opacity=".7">
  <path d="M234 326 L116 274"/><path d="M234 354 L116 302"/><path d="M234 382 L134 337"/>
</g>
<g fill="none" stroke="#D99A66" stroke-width="6" stroke-linecap="round" opacity=".8">
  <path d="M278 326 L396 274"/><path d="M278 354 L396 302"/><path d="M278 382 L378 337"/>
</g>
<!-- 书页边角高光 -->
<path d="M256 292 L428 214 L428 344" fill="none" stroke="#FFF4E2" stroke-width="4" opacity=".55"/>
<!-- 装饰小菱形 -->
<g fill="#FFC857"><path d="M118 326 L126 338 L118 350 L110 338 Z"/><path d="M404 356 L410 366 L404 376 L398 366 Z"/></g>
<circle cx="176" cy="128" r="5" fill="#ED7B52"/><circle cx="340" cy="126" r="4" fill="#3C9D95"/>
''')


# 后 10 款分别位于两个子模块，避免单文件过长；统一注册到本模块的 SPECS。
from icon_specs_11_15 import register as _register_11_15  # noqa: E402
from icon_specs_16_20 import register as _register_16_20  # noqa: E402

_register_11_15(add)
_register_16_20(add)
