# -*- coding: utf-8 -*-
"""漫匣图标概念 11-15：粘土、新拟态、复古漫画刊、剪纸、包豪斯。"""


def register(add):
    # ───────────────────────── 11 奶油粘土书 · 粘土拟物 ─────────────────────────
    add(
        "11-clay-frosted-book", "奶油粘土书", "粘土拟物 3D", "Claymorphism",
        "蜜桃粉紫渐变底上的软糯粘土摊书，圆润奶油页、橘粉书签、白色高光与蓬松投影，亲和又治愈。",
        ["#FFE9E2", "#F4D7F0", "#FFD8AE", "#F5A85B", "#7CC7BA"],
        r'''
<defs>
  <linearGradient id="b11" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFEDE5"/><stop offset=".52" stop-color="#FCE1EA"/><stop offset="1" stop-color="#ECD9F5"/></linearGradient>
  <linearGradient id="cl11" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFDF8"/><stop offset="1" stop-color="#FFE8CE"/></linearGradient>
  <linearGradient id="cr11" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE7C8"/><stop offset="1" stop-color="#FFC48F"/></linearGradient>
  <linearGradient id="bm11" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFB987"/><stop offset="1" stop-color="#F28A62"/></linearGradient>
  <filter id="clay11" x="-35%" y="-35%" width="170%" height="190%">
    <feDropShadow dx="0" dy="20" stdDeviation="14" flood-color="#8A4B72" flood-opacity=".28"/>
    <feDropShadow dx="0" dy="4" stdDeviation="3" flood-color="#FFFFFF" flood-opacity=".5"/>
  </filter>
  <filter id="blur11" x="-40%" y="-60%" width="180%" height="220%"><feGaussianBlur stdDeviation="14"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b11)"/>
<circle cx="112" cy="116" r="96" fill="#FFE9B7" opacity=".65"/>
<circle cx="414" cy="148" r="78" fill="#D9C1F4" opacity=".5"/>
<circle cx="116" cy="404" r="88" fill="#BDE6DF" opacity=".55"/>
<ellipse cx="256" cy="398" rx="168" ry="27" fill="#9B5D85" opacity=".26" filter="url(#blur11)"/>
<g filter="url(#clay11)">
  <path d="M306 122 Q306 104 324 104 L358 104 Q376 104 376 122 L376 258 Q376 274 360 264 L340 250 L320 266 Q306 274 306 258 Z" fill="url(#bm11)"/>
</g>
<path d="M323 122 Q323 114 331 114 L349 114" fill="none" stroke="#FFE7D6" stroke-width="7" stroke-linecap="round" opacity=".7"/>
<g filter="url(#clay11)">
  <path d="M256 190 C212 154 150 146 102 174 C86 184 80 200 80 220 L80 342 C80 370 102 388 128 382 C170 370 216 376 256 398 Z" fill="url(#cl11)" stroke="#FFF8EE" stroke-width="6" stroke-linejoin="round"/>
  <path d="M256 190 C300 154 362 146 410 174 C426 184 432 200 432 220 L432 342 C432 370 410 388 384 382 C342 370 296 376 256 398 Z" fill="url(#cr11)" stroke="#FFF3E1" stroke-width="6" stroke-linejoin="round"/>
</g>
<path d="M108 194 C148 172 196 174 228 194" fill="none" stroke="#FFFFFF" stroke-width="10" stroke-linecap="round" opacity=".85"/>
<path d="M284 194 C316 174 364 172 404 194" fill="none" stroke="#FFFFFF" stroke-width="9" stroke-linecap="round" opacity=".55"/>
<path d="M112 230 C148 214 188 218 216 232" fill="none" stroke="#EDBA8C" stroke-width="11" stroke-linecap="round" opacity=".7"/>
<path d="M112 270 C146 256 180 258 206 270" fill="none" stroke="#EDBA8C" stroke-width="11" stroke-linecap="round" opacity=".55"/>
<path d="M400 230 C364 214 324 218 296 232" fill="none" stroke="#E7A26B" stroke-width="11" stroke-linecap="round" opacity=".72"/>
<path d="M400 270 C366 256 332 258 306 270" fill="none" stroke="#E7A26B" stroke-width="11" stroke-linecap="round" opacity=".55"/>
<path d="M256 192 C252 258 252 326 256 394" fill="none" stroke="#D88B5B" stroke-width="13" stroke-linecap="round" opacity=".9"/>
<path d="M247 210 C244 258 244 310 248 356" fill="none" stroke="#FFF3E4" stroke-width="5" stroke-linecap="round" opacity=".72"/>
<circle cx="128" cy="352" r="17" fill="#7CC7BA"/><circle cx="122" cy="346" r="6" fill="#C8F2EB" opacity=".8"/>
<circle cx="410" cy="352" r="12" fill="#FFD166"/><circle cx="406" cy="348" r="4" fill="#FFF2C4"/>
<path d="M394 102 L401 118 L418 124 L401 131 L394 148 L387 131 L370 124 L387 118 Z" fill="#FFFFFF" opacity=".8"/>
''')

    # ───────────────────────── 12 浮雕奶油 · 新拟态 ─────────────────────────
    add(
        "12-neumorphic-cream", "浮雕奶油", "新拟态 / 柔和立体", "Neumorphism",
        "暖米色同色系浮雕：通过左上有光、右下投影的柔和挤出效果雕出摊书与淡橘书签，触感温润克制。",
        ["#EFE4D6", "#F7EFE4", "#BBA58E", "#D9AE83", "#8B6B52"],
        r'''
<defs>
  <radialGradient id="b12" cx=".28" cy=".22" r="1"><stop offset="0" stop-color="#F8F0E5"/><stop offset=".55" stop-color="#EFE4D6"/><stop offset="1" stop-color="#E7DACB"/></radialGradient>
  <linearGradient id="pg12" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F8F1E7"/><stop offset="1" stop-color="#EDE1D2"/></linearGradient>
  <linearGradient id="pg12b" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F2E8DB"/><stop offset="1" stop-color="#E6D8C7"/></linearGradient>
  <filter id="neu12" x="-35%" y="-35%" width="170%" height="180%">
    <feDropShadow dx="14" dy="15" stdDeviation="13" flood-color="#B49D86" flood-opacity=".62"/>
    <feDropShadow dx="-12" dy="-12" stdDeviation="12" flood-color="#FFFFFF" flood-opacity=".95"/>
  </filter>
  <filter id="neu12s" x="-40%" y="-40%" width="180%" height="190%">
    <feDropShadow dx="8" dy="9" stdDeviation="7" flood-color="#B49D86" flood-opacity=".55"/>
    <feDropShadow dx="-7" dy="-7" stdDeviation="7" flood-color="#FFFFFF" flood-opacity=".9"/>
  </filter>
</defs>
<rect width="512" height="512" fill="url(#b12)"/>
<circle cx="256" cy="256" r="208" fill="none" stroke="#FFFFFF" stroke-opacity=".42" stroke-width="3"/>
<circle cx="256" cy="256" r="211" fill="none" stroke="#B7A18B" stroke-opacity=".18" stroke-width="3"/>
<g filter="url(#neu12)">
  <path d="M256 192 C212 158 150 150 92 174 L92 360 C150 338 210 346 256 384 Z" fill="url(#pg12)"/>
  <path d="M256 192 C300 158 362 150 420 174 L420 360 C362 338 302 346 256 384 Z" fill="url(#pg12b)"/>
</g>
<path d="M256 194 L256 382" stroke="#C2AC94" stroke-width="8" stroke-linecap="round" opacity=".75"/>
<path d="M252 196 L252 378" stroke="#FFF9F0" stroke-width="4" stroke-linecap="round" opacity=".8"/>
<g fill="none" stroke-linecap="round">
  <g stroke="#C5AF97" stroke-width="8" opacity=".7">
    <path d="M120 226 C154 214 190 218 218 232"/><path d="M120 258 C152 247 186 250 212 262"/><path d="M120 290 C148 281 176 283 198 293"/>
    <path d="M392 226 C358 214 322 218 294 232"/><path d="M392 258 C360 247 326 250 300 262"/><path d="M392 290 C364 281 336 283 314 293"/>
  </g>
  <g stroke="#FFF9F0" stroke-width="4" opacity=".86" transform="translate(1 3)">
    <path d="M120 226 C154 214 190 218 218 232"/><path d="M120 258 C152 247 186 250 212 262"/><path d="M120 290 C148 281 176 283 198 293"/>
    <path d="M392 226 C358 214 322 218 294 232"/><path d="M392 258 C360 247 326 250 300 262"/><path d="M392 290 C364 281 336 283 314 293"/>
  </g>
</g>
<g filter="url(#neu12s)">
  <path d="M312 120 Q312 106 326 106 L354 106 Q368 106 368 120 L368 250 Q368 266 352 256 L340 246 L328 258 Q312 266 312 250 Z" fill="#E7BC93"/>
</g>
<path d="M331 126 L331 208" stroke="#FFF1DF" stroke-width="6" stroke-linecap="round" opacity=".65"/>
<circle cx="396" cy="112" r="15" fill="#EFE4D6" stroke="#FFFFFF" stroke-width="3" filter="url(#neu12s)"/>
<circle cx="396" cy="112" r="5" fill="#D9AE83"/>
<circle cx="116" cy="382" r="9" fill="#EFE4D6" stroke="#FFFFFF" stroke-width="2" filter="url(#neu12s)"/>
''')

    # ───────────────────────── 13 复古漫画刊 · 复古印刷 ─────────────────────────
    add(
        "13-retro-comic-zine", "复古漫画刊", "70s 复古印刷 / 杂志封面", "Retro Zine / Print",
        "芥末黄底上一本微微倾斜的漫画杂志：珊瑚刊头「漫匣」、粗描边、网点太阳、薄荷绿刊带与书签，像旧书摊淘到的独立漫画。",
        ["#F4D35E", "#1E1A16", "#E76F51", "#2A9D8F", "#FFF4DF"],
        r'''
<defs>
  <pattern id="dots13" width="17" height="17" patternUnits="userSpaceOnUse" patternTransform="rotate(20)">
    <circle cx="4" cy="4" r="3.4" fill="#1E1A16"/>
  </pattern>
  <clipPath id="cover13"><rect x="126" y="74" width="270" height="346" rx="14"/></clipPath>
  <clipPath id="sun13"><circle cx="278" cy="262" r="66"/></clipPath>
  <filter id="sh13" x="-20%" y="-20%" width="150%" height="160%"><feDropShadow dx="12" dy="14" stdDeviation="0" flood-color="#1E1A16"/></filter>
</defs>
<rect width="512" height="512" fill="#F4D35E"/>
<rect x="16" y="16" width="480" height="480" fill="url(#dots13)" opacity=".28"/>
<circle cx="92" cy="398" r="86" fill="#F7DE82" opacity=".65"/>
<circle cx="420" cy="104" r="76" fill="#F7DE82" opacity=".65"/>
<g fill="#2A9D8F"><path d="M88 104 L104 128 L132 122 L116 148 L128 172 L102 164 L82 184 L86 156 L64 140 L90 136 Z"/></g>
<g fill="#E76F51"><path d="M424 384 L436 402 L458 402 L440 418 L446 440 L424 428 L402 440 L410 418 L392 402 L414 400 Z"/></g>
<g transform="rotate(-8 256 256)" filter="url(#sh13)">
  <rect x="126" y="74" width="270" height="346" rx="14" fill="#FFF4DF"/>
  <g clip-path="url(#cover13)">
    <rect x="126" y="74" width="270" height="112" fill="#E76F51"/>
    <rect x="126" y="74" width="270" height="16" fill="#C9583F"/>
    <text x="276" y="151" text-anchor="middle" font-family="'Microsoft YaHei','Noto Sans SC',sans-serif" font-weight="900" font-size="62" fill="#FFF4DF" letter-spacing="4">漫匣</text>
    <text x="276" y="176" text-anchor="middle" font-family="'Consolas','Courier New',monospace" font-weight="700" font-size="16" fill="#FFF4DF" letter-spacing="5">MANXIA COMICS</text>
    <rect x="126" y="186" width="270" height="164" fill="#FFF4DF"/>
    <circle cx="278" cy="262" r="68" fill="#F4B942" stroke="#1E1A16" stroke-width="8"/>
    <g clip-path="url(#sun13)"><rect x="300" y="192" width="82" height="152" fill="url(#dots13)" opacity=".85"/></g>
    <path d="M254 246 C234 230 206 226 176 236 L176 310 C206 300 234 304 254 320 Z" fill="#FFFDF8" stroke="#1E1A16" stroke-width="8" stroke-linejoin="round"/>
    <path d="M262 246 C282 230 310 226 340 236 L340 310 C310 300 282 304 262 320 Z" fill="#FFE7C8" stroke="#1E1A16" stroke-width="8" stroke-linejoin="round"/>
    <path d="M258 246 L258 318" stroke="#1E1A16" stroke-width="8"/>
    <g fill="none" stroke="#1E1A16" stroke-width="5" stroke-linecap="round">
      <path d="M192 254 L232 262"/><path d="M192 278 L232 286"/><path d="M284 262 L324 254"/><path d="M284 286 L324 278"/>
    </g>
    <rect x="126" y="350" width="270" height="70" fill="#2A9D8F"/>
    <text x="276" y="394" text-anchor="middle" font-family="'Consolas','Courier New',monospace" font-weight="700" font-size="27" fill="#FFF4DF" letter-spacing="2">VOL.01 · 漫读</text>
    <rect x="126" y="74" width="22" height="346" fill="#1E1A16" opacity=".16"/>
  </g>
  <rect x="126" y="74" width="270" height="346" rx="14" fill="none" stroke="#1E1A16" stroke-width="12"/>
  <path d="M332 412 L380 412 L378 478 L354 458 L334 480 Z" fill="#FFC857" stroke="#1E1A16" stroke-width="10" stroke-linejoin="round"/>
</g>
<g fill="none" stroke="#1E1A16" stroke-width="5" stroke-linecap="round">
  <path d="M72 240 L108 226"/><path d="M76 278 L108 268"/><path d="M430 300 L454 276"/><path d="M438 332 L456 318"/>
</g>
<g fill="#FFF4DF" stroke="#1E1A16" stroke-width="4"><circle cx="94" cy="318" r="7"/><circle cx="426" cy="196" r="6"/><circle cx="116" cy="80" r="5"/></g>
''')

    # ───────────────────────── 14 层叠纸境 · 剪纸光影 ─────────────────────────
    add(
        "14-papercut-sunrise", "层叠纸境", "剪纸艺术 / 层叠光影", "Layered Paper Cut",
        "深松石绿底上层层叠起的彩纸山丘、奶油纸太阳与一本剪纸摊书，每层带柔和投影，像立体的纸雕书灯。",
        ["#173F3A", "#F7EDE2", "#F6BD60", "#F28482", "#84A59D"],
        r'''
<defs>
  <linearGradient id="b14" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#22564F"/><stop offset="1" stop-color="#12332F"/></linearGradient>
  <filter id="pc14" x="-20%" y="-20%" width="140%" height="150%"><feDropShadow dx="0" dy="8" stdDeviation="6" flood-color="#041A17" flood-opacity=".5"/></filter>
  <filter id="pc14s" x="-20%" y="-20%" width="140%" height="150%"><feDropShadow dx="0" dy="5" stdDeviation="4" flood-color="#041A17" flood-opacity=".42"/></filter>
</defs>
<rect width="512" height="512" fill="url(#b14)"/>
<g filter="url(#pc14)">
  <circle cx="366" cy="148" r="78" fill="#F6BD60"/>
  <circle cx="366" cy="148" r="56" fill="none" stroke="#FFF0C2" stroke-width="5" stroke-dasharray="3 14" stroke-linecap="round"/>
</g>
<g fill="#F7EDE2" opacity=".55"><circle cx="112" cy="116" r="5"/><circle cx="166" cy="76" r="3.5"/><circle cx="436" cy="234" r="4"/><circle cx="88" cy="216" r="3.5"/><circle cx="304" cy="84" r="4"/></g>
<g filter="url(#pc14)">
  <path d="M16 356 C110 318 188 334 256 362 C330 392 416 360 496 326 L496 516 L16 516 Z" fill="#84A59D"/>
</g>
<g filter="url(#pc14)">
  <path d="M16 396 C100 360 188 372 264 400 C344 430 430 408 496 376 L496 516 L16 516 Z" fill="#F6BD60"/>
</g>
<g filter="url(#pc14)">
  <path d="M16 436 C116 404 208 424 286 446 C358 466 430 446 496 420 L496 516 L16 516 Z" fill="#F28482"/>
</g>
<g filter="url(#pc14s)">
  <path d="M16 466 C128 446 228 458 304 472 C386 486 446 470 496 454 L496 516 L16 516 Z" fill="#F7EDE2"/>
</g>
<g fill="#F7EDE2" filter="url(#pc14s)">
  <path d="M92 192 C96 176 116 170 128 184 C140 174 160 182 160 200 L66 200 C66 182 82 174 92 192 Z"/>
  <path d="M402 276 C402 264 418 258 428 268 C440 262 452 270 450 284 L380 284 C380 270 392 266 402 276 Z" opacity=".8"/>
</g>
<g filter="url(#pc14)">
  <path d="M256 204 C208 170 146 162 84 182 L84 356 C146 336 208 344 256 378 Z" fill="#F7EDE2"/>
  <path d="M256 204 C304 170 366 162 428 182 L428 356 C366 336 304 344 256 378 Z" fill="#F6BD60"/>
</g>
<g fill="none" stroke="#1C4943" stroke-linecap="round">
  <path d="M256 206 L256 376" stroke-width="10"/>
  <path d="M112 224 C150 212 190 218 222 234" stroke-width="10"/>
  <path d="M112 258 C148 247 186 252 214 266" stroke-width="10"/>
  <path d="M112 292 C142 284 174 286 198 296" stroke-width="10"/>
  <path d="M400 224 C362 212 322 218 290 234" stroke-width="10"/>
  <path d="M400 258 C364 247 326 252 298 266" stroke-width="10"/>
  <path d="M400 292 C370 284 338 286 314 296" stroke-width="10"/>
</g>
<g filter="url(#pc14s)">
  <path d="M322 112 Q322 102 332 102 L368 102 Q378 102 378 112 L376 248 L349 226 L324 250 Z" fill="#F28482"/>
</g>
<path d="M340 120 L340 208" stroke="#FFD9D4" stroke-width="6" stroke-linecap="round" opacity=".65"/>
<g fill="#1C4943" opacity=".85">
  <path d="M76 434 C84 412 100 404 116 404 C108 422 96 434 76 434 Z"/><path d="M438 446 C430 424 414 416 398 416 C406 434 418 446 438 446 Z"/>
</g>
<circle cx="132" cy="410" r="6" fill="#FFF4E2"/><circle cx="386" cy="432" r="5" fill="#FFF4E2"/>
<path d="M124 146 L131 162 L148 168 L131 174 L124 190 L117 174 L100 168 L117 162 Z" fill="#F7EDE2" opacity=".9"/>
''')

    # ───────────────────────── 15 包豪斯几何页 · 瑞士海报 ─────────────────────────
    add(
        "15-bauhaus-geometric", "包豪斯几何页", "包豪斯 / 瑞士国际主义", "Bauhaus / Swiss Poster",
        "奶油底、朱红大圆、钴蓝书签与黑墨几何字行：用最少的形状、强网格和对比色，现代、理性、过目不忘。",
        ["#F5EBDD", "#D9532F", "#1E1B18", "#2557A7", "#FFF8EF"],
        r'''
<defs>
  <pattern id="grid15" width="64" height="64" patternUnits="userSpaceOnUse">
    <path d="M64 0 H0 V64" fill="none" stroke="#1E1B18" stroke-opacity=".09" stroke-width="1.5"/>
  </pattern>
</defs>
<rect width="512" height="512" fill="#F5EBDD"/>
<rect width="512" height="512" fill="url(#grid15)"/>
<circle cx="256" cy="254" r="174" fill="#D9532F"/>
<circle cx="408" cy="104" r="34" fill="#2557A7"/>
<path d="M72 92 L124 92 L98 140 Z" fill="#1E1B18"/>
<path d="M52 418 L112 418" stroke="#1E1B18" stroke-width="8" stroke-linecap="butt"/>
<circle cx="126" cy="418" r="6" fill="#1E1B18"/>
<path d="M256 176 L110 144 L110 332 L256 360 Z" fill="#FFF8EF"/>
<path d="M256 176 L402 144 L402 332 L256 360 Z" fill="#FFE1C4"/>
<g fill="none" stroke="#1E1B18" stroke-width="10" stroke-linecap="butt">
  <path d="M134 198 L224 216"/><path d="M134 234 L206 248"/><path d="M134 270 L224 288"/>
  <path d="M378 198 L288 216"/><path d="M378 234 L306 248"/><path d="M378 270 L288 288"/>
</g>
<path d="M256 178 L256 358" stroke="#1E1B18" stroke-width="10"/>
<circle cx="256" cy="268" r="17" fill="#D9532F"/>
<path d="M316 94 L362 94 L362 214 L339 192 L316 214 Z" fill="#2557A7"/>
<path d="M330 108 L330 186" stroke="#8EB1E8" stroke-width="5" stroke-linecap="round" opacity=".8"/>
<rect x="68" y="152" width="18" height="72" fill="#D9532F"/>
<rect x="426" y="346" width="20" height="46" fill="#2557A7"/>
<circle cx="110" cy="372" r="12" fill="#1E1B18"/>
''')
