# -*- coding: utf-8 -*-
"""漫匣图标概念 16-20：低多边形、水彩、极简剪影、蓝图 HUD、可爱贴纸。"""


def register(add):
    # ───────────────────────── 16 折光多面体 · 低多边形 ─────────────────────────
    add(
        "16-lowpoly-origami-book", "折光多面体", "低多边形 / 晶面折纸", "Low-Poly / Faceted Gem",
        "深青蓝底上的低多边形折纸摊书：左页暖金珊瑚晶面、右页薄荷青绿晶面，棱边高光与晶面书签，科幻又灵动。",
        ["#0C2238", "#123C4A", "#FFD27A", "#E98A43", "#4ECDC4", "#2A9D8F"],
        r'''
<defs>
  <linearGradient id="b16" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0C2238"/><stop offset=".55" stop-color="#10374A"/><stop offset="1" stop-color="#124850"/></linearGradient>
  <radialGradient id="glow16" cx=".5" cy=".47" r=".6"><stop offset="0" stop-color="#4FD8CE" stop-opacity=".24"/><stop offset="1" stop-color="#4FD8CE" stop-opacity="0"/></radialGradient>
  <filter id="sh16" x="-30%" y="-30%" width="160%" height="170%"><feDropShadow dx="0" dy="16" stdDeviation="14" flood-color="#03121D" flood-opacity=".65"/></filter>
  <linearGradient id="l1_16" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFF0C8"/><stop offset="1" stop-color="#F4C97C"/></linearGradient>
  <linearGradient id="l2_16" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F6B45A"/><stop offset="1" stop-color="#D98738"/></linearGradient>
  <linearGradient id="l3_16" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#E78B57"/><stop offset="1" stop-color="#C96242"/></linearGradient>
  <linearGradient id="l4_16" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFD6A1"/><stop offset="1" stop-color="#E8A664"/></linearGradient>
  <linearGradient id="r1_16" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#D8FFF5"/><stop offset="1" stop-color="#8AE5D8"/></linearGradient>
  <linearGradient id="r2_16" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#63D9CC"/><stop offset="1" stop-color="#34B3AC"/></linearGradient>
  <linearGradient id="r3_16" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3CB4B2"/><stop offset="1" stop-color="#237E91"/></linearGradient>
  <linearGradient id="r4_16" x1="1" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#7CE0D3"/><stop offset="1" stop-color="#2B9298"/></linearGradient>
</defs>
<rect width="512" height="512" fill="url(#b16)"/>
<rect width="512" height="512" fill="url(#glow16)"/>
<g opacity=".2">
  <path d="M16 112 L150 16 L116 154 Z" fill="#3CC6C0"/><path d="M400 16 L496 116 L440 150 Z" fill="#F6BD60"/>
  <path d="M16 436 L96 496 L16 496 Z" fill="#E98A43"/><path d="M496 380 L496 496 L398 496 Z" fill="#2A9D8F"/>
  <path d="M204 16 L300 16 L256 62 Z" fill="#FFF0C8"/>
</g>
<ellipse cx="256" cy="398" rx="164" ry="24" fill="#03121D" opacity=".5"/>
<g filter="url(#sh16)">
  <path d="M328 98 L376 112 L370 248 L350 226 L330 252 Z" fill="#FFB84D"/>
  <path d="M328 98 L350 128 L350 226 L330 252 Z" fill="#FFD98F"/>
  <path d="M350 128 L376 112 L370 248 L350 226 Z" fill="#F29C3D"/>
</g>
<path d="M350 128 L350 226" stroke="#FFF2CE" stroke-width="3" opacity=".55"/>
<g filter="url(#sh16)" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="2.5" stroke-linejoin="round">
  <path d="M256 196 L86 150 L160 262 Z" fill="url(#l4_16)"/>
  <path d="M86 150 L86 350 L160 262 Z" fill="url(#l1_16)"/>
  <path d="M86 350 L256 382 L160 262 Z" fill="url(#l2_16)"/>
  <path d="M256 382 L256 196 L160 262 Z" fill="url(#l3_16)"/>
  <path d="M256 196 L426 150 L352 262 Z" fill="url(#r4_16)"/>
  <path d="M426 150 L426 350 L352 262 Z" fill="url(#r1_16)"/>
  <path d="M426 350 L256 382 L352 262 Z" fill="url(#r2_16)"/>
  <path d="M256 382 L256 196 L352 262 Z" fill="url(#r3_16)"/>
</g>
<path d="M256 196 L256 382" stroke="#FFF6DC" stroke-width="5" stroke-linecap="round" opacity=".9"/>
<path d="M256 196 L160 262 L256 382" fill="none" stroke="#FFF6DC" stroke-width="3" stroke-linejoin="round" opacity=".5"/>
<path d="M256 196 L352 262 L256 382" fill="none" stroke="#E5FFF9" stroke-width="3" stroke-linejoin="round" opacity=".55"/>
<g fill="none" stroke="#FFF5DD" stroke-linecap="round" opacity=".72">
  <path d="M126 196 L206 238" stroke-width="6"/><path d="M126 244 L198 286" stroke-width="6"/><path d="M126 292 L178 326" stroke-width="6"/>
  <path d="M386 196 L306 238" stroke-width="6"/><path d="M386 244 L314 286" stroke-width="6"/><path d="M386 292 L334 326" stroke-width="6"/>
</g>
<g fill="#FFF4D6"><circle cx="122" cy="112" r="6"/><circle cx="404" cy="272" r="4"/><circle cx="144" cy="384" r="4"/><circle cx="400" cy="386" r="5" opacity=".8"/></g>
<path d="M384 82 L390 100 L408 106 L390 112 L384 130 L378 112 L360 106 L378 100 Z" fill="#FFE08D"/>
''')

    # ───────────────────────── 17 水彩手账书 · 水彩插画 ─────────────────────────
    add(
        "17-watercolor-journal", "水彩手账书", "水彩手绘 / 温暖手账", "Watercolor / Hand-drawn Journal",
        "暖白画纸上的水彩晕染摊书：陶土橘、蜂蜜黄与鼠尾草绿自然渗色，墨水手绘轮廓、飞溅水珠与小枝叶，像一本私人的阅读手账。",
        ["#FAF3E6", "#D97A52", "#F2B65A", "#A3B18A", "#4B3A2F"],
        r'''
<defs>
  <linearGradient id="wl17" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F4B183"/><stop offset=".55" stop-color="#E58A63"/><stop offset="1" stop-color="#D46F58"/></linearGradient>
  <linearGradient id="wr17" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFE6A8"/><stop offset=".55" stop-color="#F5C369"/><stop offset="1" stop-color="#E9AA55"/></linearGradient>
  <filter id="wc17" x="-25%" y="-25%" width="150%" height="150%">
    <feTurbulence type="fractalNoise" baseFrequency=".014 .02" numOctaves="2" seed="8" result="n"/>
    <feDisplacementMap in="SourceGraphic" in2="n" scale="34" xChannelSelector="R" yChannelSelector="G" result="d"/>
    <feGaussianBlur in="d" stdDeviation="1.4"/>
  </filter>
</defs>
<rect width="512" height="512" fill="#FAF3E6"/>
<g fill="#C7B49B" opacity=".28">
  <circle cx="64" cy="72" r="1.6"/><circle cx="434" cy="92" r="1.3"/><circle cx="92" cy="400" r="1.5"/><circle cx="448" cy="420" r="1.8"/>
  <circle cx="154" cy="54" r="1.2"/><circle cx="372" cy="454" r="1.3"/><circle cx="48" cy="252" r="1.2"/><circle cx="462" cy="262" r="1.4"/>
</g>
<g stroke="#D8C8B3" stroke-width="2" stroke-linecap="round" opacity=".5">
  <path d="M70 108 L112 98"/><path d="M392 72 L438 86"/><path d="M72 438 L126 448"/><path d="M374 462 L430 436"/><path d="M396 194 L456 180"/>
</g>
<g filter="url(#wc17)">
  <ellipse cx="144" cy="156" rx="108" ry="76" fill="#F6C7A5" opacity=".55"/>
  <ellipse cx="392" cy="386" rx="112" ry="86" fill="#C8D8B6" opacity=".55"/>
  <ellipse cx="394" cy="132" rx="82" ry="58" fill="#F7D78C" opacity=".55"/>
  <ellipse cx="112" cy="380" rx="74" ry="58" fill="#EAB0A2" opacity=".45"/>
</g>
<g filter="url(#wc17)">
  <path d="M256 206 C206 168 144 160 82 182 C98 240 98 300 80 358 C146 334 210 344 256 380 Z" fill="url(#wl17)" opacity=".93"/>
  <path d="M256 206 C306 168 368 160 430 182 C414 240 414 300 432 358 C366 334 302 344 256 380 Z" fill="url(#wr17)" opacity=".93"/>
</g>
<g filter="url(#wc17)" opacity=".38">
  <path d="M102 336 C154 322 204 330 244 354 L244 372 C202 350 154 342 92 356 Z" fill="#B95440"/>
  <path d="M412 342 C360 326 308 334 268 354 L268 372 C310 350 358 342 420 356 Z" fill="#C88936"/>
</g>
<g fill="none" stroke="#4B3A2F" stroke-width="6" stroke-linecap="round" stroke-linejoin="round" opacity=".88">
  <path d="M256 206 C208 170 146 160 84 182 C100 240 100 300 82 356 C148 334 210 344 256 380 Z"/>
  <path d="M256 206 C304 170 366 160 428 182 C412 240 412 300 430 356 C364 334 302 344 256 380 Z"/>
  <path d="M256 206 L256 380" stroke-width="5"/>
</g>
<g fill="none" stroke="#6E4B39" stroke-width="5" stroke-linecap="round" opacity=".72">
  <path d="M122 232 C158 218 194 222 224 238"/><path d="M122 264 C154 252 188 254 214 266"/><path d="M122 296 C148 288 176 288 198 298"/>
  <path d="M390 232 C354 218 318 222 288 238"/><path d="M390 264 C358 252 324 254 298 266"/><path d="M390 296 C364 288 336 288 314 298"/>
</g>
<g filter="url(#wc17)">
  <path d="M322 114 L374 106 L382 238 L350 218 L330 248 Z" fill="#D9604E" opacity=".95"/>
</g>
<path d="M342 128 L346 196" stroke="#FFE0D2" stroke-width="6" stroke-linecap="round" opacity=".5"/>
<g fill="#D97A52"><circle cx="78" cy="134" r="7" opacity=".55"/><circle cx="66" cy="158" r="3.5" opacity=".5"/><circle cx="438" cy="294" r="5" opacity=".5"/><circle cx="418" cy="270" r="3" opacity=".4"/></g>
<g fill="#8FA783"><circle cx="112" cy="316" r="5" opacity=".55"/><circle cx="424" cy="224" r="4" opacity=".5"/></g>
<g fill="#F2B65A"><circle cx="402" cy="184" r="4" opacity=".7"/><circle cx="150" cy="130" r="3.5" opacity=".55"/></g>
<g fill="none" stroke="#6F8A6C" stroke-width="5" stroke-linecap="round">
  <path d="M74 420 C90 400 104 386 126 372"/><path d="M440 420 C424 402 406 392 386 382"/>
</g>
<g fill="#9DB596">
  <ellipse cx="88" cy="402" rx="15" ry="8" transform="rotate(-40 88 402)"/><ellipse cx="106" cy="380" rx="14" ry="7.5" transform="rotate(-48 106 380)"/>
  <ellipse cx="426" cy="402" rx="15" ry="8" transform="rotate(38 426 402)"/><ellipse cx="406" cy="382" rx="14" ry="7.5" transform="rotate(44 406 382)"/>
</g>
<g fill="none" stroke="#D9A441" stroke-width="4" stroke-linecap="round"><path d="M390 104 L390 124 M380 114 L400 114"/><path d="M120 108 L120 122 M113 115 L127 115"/></g>
''')

    # ───────────────────────── 18 墨玉徽记 · 极简剪影 ─────────────────────────
    add(
        "18-monochrome-glyph", "墨玉徽记", "极简高对比剪影", "Minimal Monochrome Glyph",
        "近黑墨玉底上，用一笔圆头奶油粗线写出像两座书脊页峰的「M」，中央垂下琥珀色书签；48px 小尺寸也一眼可辨。",
        ["#14110E", "#FFF4E2", "#FFB84D", "#E7D2B5"],
        r'''
<defs>
  <radialGradient id="b18" cx=".5" cy=".42" r=".7"><stop offset="0" stop-color="#2A221B"/><stop offset="1" stop-color="#11100D"/></radialGradient>
  <linearGradient id="bm18" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFD47F"/><stop offset="1" stop-color="#FF9E3D"/></linearGradient>
  <filter id="glow18" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="0" dy="10" stdDeviation="12" flood-color="#000000" flood-opacity=".55"/></filter>
  <filter id="amber18" x="-60%" y="-30%" width="220%" height="170%"><feDropShadow dx="0" dy="0" stdDeviation="11" flood-color="#FFB84D" flood-opacity=".42"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b18)"/>
<circle cx="256" cy="252" r="202" fill="none" stroke="#FFF4E2" stroke-opacity=".1" stroke-width="3"/>
<g fill="none" stroke-linecap="round" stroke-linejoin="round" filter="url(#glow18)">
  <path d="M96 390 L96 250 C96 170 148 124 208 124 C240 124 256 150 256 204" stroke="#FFF4E2" stroke-width="58"/>
  <path d="M416 390 L416 250 C416 170 364 124 304 124 C272 124 256 150 256 204" stroke="#EAD8C0" stroke-width="58"/>
</g>
<path d="M96 258 C96 180 146 130 206 130" fill="none" stroke="#FFFFFF" stroke-opacity=".38" stroke-width="11" stroke-linecap="round"/>
<g filter="url(#amber18)">
  <path d="M236 214 Q236 198 252 198 L260 198 Q276 198 276 214 L276 420 L256 398 L236 422 Z" fill="url(#bm18)"/>
</g>
<path d="M248 218 L248 372" stroke="#FFF1CE" stroke-width="6" stroke-linecap="round" opacity=".55"/>
<circle cx="400" cy="404" r="9" fill="#FFF4E2" opacity=".85"/>
<circle cx="112" cy="404" r="5" fill="#FFB84D" opacity=".8"/>
''', recommend=True)

    # ───────────────────────── 19 蓝图漫读 · 技术 HUD ─────────────────────────
    add(
        "19-blueprint-hud", "蓝图漫读", "工程蓝图 / HUD 线框", "Blueprint / Technical HUD",
        "墨蓝坐标纸上的奶油线框摊书、青色标注、琥珀自动翻页双箭头与 SMB 信号节点，功能极客感与精密工程美学。",
        ["#0A1D32", "#143A59", "#E8F4FF", "#67E8F9", "#FFB84D"],
        r'''
<defs>
  <linearGradient id="b19" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0A1B2E"/><stop offset=".55" stop-color="#0F2B44"/><stop offset="1" stop-color="#123E56"/></linearGradient>
  <pattern id="g19" width="32" height="32" patternUnits="userSpaceOnUse">
    <path d="M32 0 H0 V32" fill="none" stroke="#7DD3FC" stroke-opacity=".10" stroke-width="1.5"/>
  </pattern>
  <pattern id="g19b" width="128" height="128" patternUnits="userSpaceOnUse">
    <path d="M128 0 H0 V128" fill="none" stroke="#7DD3FC" stroke-opacity=".2" stroke-width="2"/>
  </pattern>
  <filter id="neon19" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="7" result="b"/><feMerge><feMergeNode in="b"/><feMergeNode in="SourceGraphic"/></feMerge></filter>
</defs>
<rect width="512" height="512" fill="url(#b19)"/>
<rect width="512" height="512" fill="url(#g19)"/>
<rect width="512" height="512" fill="url(#g19b)"/>
<g fill="none" stroke="#67E8F9" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" opacity=".8">
  <path d="M66 100 L66 66 L100 66"/><path d="M412 66 L446 66 L446 100"/><path d="M66 412 L66 446 L100 446"/><path d="M412 446 L446 446 L446 412"/>
</g>
<g fill="none" stroke="#67E8F9" opacity=".28" stroke-width="3">
  <circle cx="256" cy="256" r="194" stroke-dasharray="5 14"/><circle cx="256" cy="256" r="170"/>
  <path d="M256 54 L256 74 M256 438 L256 458 M54 256 L74 256 M438 256 L458 256"/>
</g>
<g font-family="'Consolas','Courier New',monospace" font-weight="700" fill="#A5F3FC">
  <text x="88" y="102" font-size="17" letter-spacing="3" opacity=".9">MANXIA // READER</text>
  <text x="88" y="122" font-size="13" letter-spacing="2" opacity=".55">LOCAL + SMB · GRID 8PX · AUTO TURN</text>
</g>
<circle cx="408" cy="94" r="5" fill="#FFB84D"/><circle cx="390" cy="94" r="4" fill="#67E8F9" opacity=".7"/>
<g fill="none" stroke="#67E8F9" stroke-width="4" stroke-linecap="round">
  <circle cx="426" cy="154" r="8"/><circle cx="452" cy="130" r="5"/><circle cx="456" cy="184" r="5"/>
  <path d="M420 148 L446 132"/><path d="M432 158 L450 182"/>
</g>
<text x="396" y="214" font-family="'Consolas','Courier New',monospace" font-size="15" fill="#67E8F9" opacity=".8">SMB-01</text>
<g fill="none" stroke-linecap="round" stroke-linejoin="round">
  <path d="M256 204 C208 170 146 162 84 182 L84 356 C146 336 208 344 256 378 Z" fill="#E8F4FF" fill-opacity=".06" stroke="#E8F4FF" stroke-width="6"/>
  <path d="M256 204 C304 170 366 162 428 182 L428 356 C366 336 304 344 256 378 Z" fill="#E8F4FF" fill-opacity=".06" stroke="#E8F4FF" stroke-width="6"/>
  <path d="M256 204 L256 378" stroke="#67E8F9" stroke-width="6"/>
</g>
<g fill="none" stroke="#67E8F9" stroke-width="5" stroke-linecap="round" opacity=".8">
  <path d="M116 226 C152 214 190 218 222 234"/><path d="M116 256 C150 245 186 248 214 262"/><path d="M116 286 C144 278 172 280 196 290"/>
  <path d="M396 226 C360 214 322 218 290 234"/><path d="M396 256 C362 245 326 248 298 262"/><path d="M396 286 C368 278 340 280 316 290"/>
</g>
<g filter="url(#neon19)">
  <path d="M322 112 L374 112 L374 242 L348 220 L322 244 Z" fill="#FFB84D" fill-opacity=".9" stroke="#FFD48A" stroke-width="4" stroke-linejoin="round"/>
  <path d="M404 224 L426 244 L404 264" fill="none" stroke="#FFB84D" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>
  <path d="M430 224 L452 244 L430 264" fill="none" stroke="#FFB84D" stroke-width="7" stroke-linecap="round" stroke-linejoin="round" opacity=".65"/>
</g>
<g fill="none" stroke="#67E8F9" stroke-width="3" opacity=".65">
  <path d="M84 398 L428 398"/><path d="M84 390 L84 406"/><path d="M428 390 L428 406"/>
</g>
<rect x="222" y="384" width="68" height="28" rx="7" fill="#0F2B44" stroke="#67E8F9" stroke-opacity=".6" stroke-width="2"/>
<text x="256" y="404" text-anchor="middle" font-family="'Consolas','Courier New',monospace" font-size="16" fill="#A5F3FC">512 PX</text>
<text x="88" y="428" font-family="'Consolas','Courier New',monospace" font-size="14" fill="#67E8F9" opacity=".65">AUTO: ON</text>
<text x="372" y="428" font-family="'Consolas','Courier New',monospace" font-size="14" fill="#FFB84D" opacity=".8">PAGE 01</text>
<g stroke="#E8F4FF" stroke-width="2.5" stroke-linecap="round" opacity=".35">
  <path d="M80 140 L80 152 M80 166 L80 178"/><path d="M432 300 L432 312 M432 326 L432 338"/><path d="M212 74 L228 74 M242 74 L258 74"/>
</g>
''')

    # ───────────────────────── 20 团子书宝 · 可爱贴纸 ─────────────────────────
    add(
        "20-kawaii-sticker-book", "团子书宝", "可爱贴纸 / Kawaii Doodle", "Kawaii Sticker",
        "奶油黄放射底上的白色模切贴纸：圆滚滚的摊书宝宝带腮红微笑、头顶琥珀书签与星星彩纸，轻松亲和，适合年轻用户。",
        ["#FFE9A8", "#FFD166", "#FFF7E6", "#5B3A29", "#FFB84D", "#FF9AA2"],
        r'''
<defs>
  <linearGradient id="b20" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFF0B8"/><stop offset=".55" stop-color="#FFE08F"/><stop offset="1" stop-color="#FFCF7D"/></linearGradient>
  <linearGradient id="pl20" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFDF7"/><stop offset="1" stop-color="#FFF0D5"/></linearGradient>
  <linearGradient id="pr20" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFF0D2"/><stop offset="1" stop-color="#FFD59E"/></linearGradient>
  <linearGradient id="bm20" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFD166"/><stop offset="1" stop-color="#FFA53D"/></linearGradient>
  <filter id="st20" x="-30%" y="-30%" width="160%" height="180%"><feDropShadow dx="0" dy="16" stdDeviation="12" flood-color="#9A5A1E" flood-opacity=".32"/></filter>
  <filter id="st20s" x="-40%" y="-40%" width="180%" height="180%"><feDropShadow dx="0" dy="6" stdDeviation="4" flood-color="#A86425" flood-opacity=".28"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b20)"/>
<g opacity=".4">
  <path d="M256 256 L256 -120 L344 -120 Z" fill="#FFF8DA"/><path d="M256 256 L472 -40 L560 28 Z" fill="#FFF8DA"/><path d="M256 256 L650 156 L652 280 Z" fill="#FFF8DA"/>
  <path d="M256 256 L256 632 L168 632 Z" fill="#FFF8DA"/><path d="M256 256 L40 552 L-48 484 Z" fill="#FFF8DA"/><path d="M256 256 L-138 356 L-140 232 Z" fill="#FFF8DA"/>
</g>
<g fill="#FFFFFF" opacity=".55">
  <circle cx="90" cy="120" r="9"/><circle cx="428" cy="98" r="6"/><circle cx="430" cy="408" r="10"/><circle cx="88" cy="398" r="6"/><circle cx="256" cy="70" r="4"/>
</g>
<g filter="url(#st20s)">
  <path d="M112 114 L120 128 L136 130 L124 141 L126 157 L112 149 L98 157 L100 141 L88 130 L104 128 Z" fill="#FFFDF5" stroke="#5B3A29" stroke-width="6" stroke-linejoin="round"/>
  <path d="M398 180 C388 164 398 146 416 148 C422 132 446 130 454 148 C470 150 476 170 462 180 Z" fill="#FF9AA2" stroke="#5B3A29" stroke-width="6" stroke-linejoin="round"/>
  <circle cx="118" cy="392" r="13" fill="#7CC7BA" stroke="#5B3A29" stroke-width="6"/>
  <circle cx="404" cy="368" r="10" fill="#FFFDF5" stroke="#5B3A29" stroke-width="5"/>
  <path d="M404 122 L410 136 L426 140 L412 148 L408 164 L398 150 L382 148 L394 138 Z" fill="#FFD166" stroke="#5B3A29" stroke-width="5" stroke-linejoin="round"/>
</g>
<g fill="none" stroke="#FFFDF5" stroke-width="46" stroke-linejoin="round" stroke-linecap="round" filter="url(#st20)">
  <path d="M256 190 C214 152 154 146 100 170 C86 176 80 190 80 204 L80 342 C80 368 100 382 124 376 C166 364 214 372 256 400 Z"/>
  <path d="M256 190 C298 152 358 146 412 170 C426 176 432 190 432 204 L432 342 C432 368 412 382 388 376 C346 364 298 372 256 400 Z"/>
  <path d="M310 112 Q310 94 328 94 L366 94 Q384 94 384 112 L384 230 Q384 246 368 238 L347 224 L326 238 Q310 246 310 230 Z"/>
</g>
<g filter="url(#st20s)">
  <path d="M312 110 Q312 96 326 96 L364 96 Q378 96 378 110 L378 230 Q378 244 364 236 L345 224 L326 236 Q312 244 312 230 Z" fill="url(#bm20)" stroke="#5B3A29" stroke-width="10" stroke-linejoin="round"/>
</g>
<path d="M330 118 Q330 110 338 110 L356 110" fill="none" stroke="#FFF2C4" stroke-width="7" stroke-linecap="round" opacity=".8"/>
<g transform="translate(350 88) rotate(10)" filter="url(#st20s)">
  <path d="M0 0 C-20 -18 -34 -4 -28 10 C-22 20 -8 14 0 8 C8 14 22 20 28 10 C34 -4 20 -18 0 0 Z" fill="#FF8C94" stroke="#5B3A29" stroke-width="6" stroke-linejoin="round"/>
  <circle r="8" fill="#FFB3B8" stroke="#5B3A29" stroke-width="6"/>
</g>
<g filter="url(#st20s)">
  <path d="M256 190 C214 152 154 146 100 170 C86 176 80 190 80 204 L80 342 C80 368 100 382 124 376 C166 364 214 372 256 400 Z" fill="url(#pl20)" stroke="#5B3A29" stroke-width="11" stroke-linejoin="round"/>
  <path d="M256 190 C298 152 358 146 412 170 C426 176 432 190 432 204 L432 342 C432 368 412 382 388 376 C346 364 298 372 256 400 Z" fill="url(#pr20)" stroke="#5B3A29" stroke-width="11" stroke-linejoin="round"/>
</g>
<path d="M256 192 L256 398" stroke="#5B3A29" stroke-width="11" stroke-linecap="round"/>
<ellipse cx="164" cy="304" rx="22" ry="12" fill="#FF9AA2" opacity=".62"/>
<ellipse cx="348" cy="304" rx="22" ry="12" fill="#FF9AA2" opacity=".62"/>
<circle cx="208" cy="274" r="15" fill="#5B3A29"/><circle cx="304" cy="274" r="15" fill="#5B3A29"/>
<circle cx="213" cy="268" r="5.5" fill="#FFFFFF"/><circle cx="309" cy="268" r="5.5" fill="#FFFFFF"/>
<circle cx="203" cy="280" r="2.4" fill="#FFFFFF" opacity=".8"/><circle cx="299" cy="280" r="2.4" fill="#FFFFFF" opacity=".8"/>
<path d="M240 304 Q256 324 272 304" fill="none" stroke="#5B3A29" stroke-width="8" stroke-linecap="round"/>
<path d="M250 314 Q256 320 262 314" fill="none" stroke="#FF8C94" stroke-width="5" stroke-linecap="round" opacity=".8"/>
<path d="M102 190 C140 170 184 172 216 192" fill="none" stroke="#FFFFFF" stroke-width="9" stroke-linecap="round" opacity=".75"/>
<path d="M296 192 C328 172 372 170 410 190" fill="none" stroke="#FFFFFF" stroke-width="8" stroke-linecap="round" opacity=".55"/>
<path d="M234 118 L240 132 L254 138 L240 144 L234 160 L228 144 L214 138 L228 132 Z" fill="#FFFDF5" stroke="#5B3A29" stroke-width="5" stroke-linejoin="round"/>
''')
