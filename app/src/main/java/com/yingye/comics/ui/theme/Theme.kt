package com.yingye.comics.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * 萤页 ManXia 视觉语言：暖纸墨色 + 琥珀陶土。
 * 色板来自设计检索的 "暖墨 + 琥珀 + 奶油纸底" 方向，并扩展为完整的 Material 3 明暗两套令牌。
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFF9A4A12),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCC4),
    onPrimaryContainer = Color(0xFF351000),
    inversePrimary = Color(0xFFFFB77D),
    secondary = Color(0xFF765A3E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDDC0),
    onSecondaryContainer = Color(0xFF2B1A07),
    tertiary = Color(0xFF55663C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9ECBE),
    onTertiaryContainer = Color(0xFF14270A),
    background = Color(0xFFFFF8EF),
    onBackground = Color(0xFF211B14),
    surface = Color(0xFFFFF8EF),
    onSurface = Color(0xFF211B14),
    surfaceVariant = Color(0xFFF2E5D7),
    onSurfaceVariant = Color(0xFF52463A),
    surfaceTint = Color(0xFF9A4A12),
    inverseSurface = Color(0xFF362F28),
    inverseOnSurface = Color(0xFFFBEFE4),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF857569),
    outlineVariant = Color(0xFFD7C8B9),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8EF),
    surfaceContainer = Color(0xFFF7EDE2),
    surfaceContainerHigh = Color(0xFFF1E7DC),
    surfaceContainerHighest = Color(0xFFEBE1D6),
    surfaceContainerLow = Color(0xFFFDF2E7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE8DED3),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB77D),
    onPrimary = Color(0xFF522300),
    primaryContainer = Color(0xFF753A08),
    onPrimaryContainer = Color(0xFFFFDCC4),
    inversePrimary = Color(0xFF9A4A12),
    secondary = Color(0xFFE6C198),
    onSecondary = Color(0xFF422C12),
    secondaryContainer = Color(0xFF5C4026),
    onSecondaryContainer = Color(0xFFFFDDC0),
    tertiary = Color(0xFFBDD4A2),
    onTertiary = Color(0xFF283415),
    tertiaryContainer = Color(0xFF3E4E2A),
    onTertiaryContainer = Color(0xFFD9ECBE),
    background = Color(0xFF16120D),
    onBackground = Color(0xFFECE0D4),
    surface = Color(0xFF16120D),
    onSurface = Color(0xFFECE0D4),
    surfaceVariant = Color(0xFF3B3026),
    onSurfaceVariant = Color(0xFFD7C4B3),
    surfaceTint = Color(0xFFFFB77D),
    inverseSurface = Color(0xFFECE0D4),
    inverseOnSurface = Color(0xFF362F28),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFFA08E7E),
    outlineVariant = Color(0xFF52463A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3B332B),
    surfaceContainer = Color(0xFF221C16),
    surfaceContainerHigh = Color(0xFF2D261F),
    surfaceContainerHighest = Color(0xFF393028),
    surfaceContainerLow = Color(0xFF1D1813),
    surfaceContainerLowest = Color(0xFF100C08),
    surfaceDim = Color(0xFF16120D),
)

/** 阅读器固定使用的深墨底与遮罩色（让漫画画面更沉静）。 */
val ReaderBackground = Color(0xFF0E0C0A)
val ReaderBarScrim = Color(0xE61A1512)
val ReaderAccent = Color(0xFFFFB84D)

// 0.3.0 阅读器暖白工具栏（贴近原版截图的观感）+ 绿色阅读进度
val ReaderPaper = Color(0xFFFFF9EF)
val ReaderPaperInk = Color(0xFF231B14)
val ReaderPaperMuted = Color(0xFF7A6A5C)
val ReaderGreen = Color(0xFF4CAF50)
val ReaderTrack = Color(0xFFD8D0C4)
val ReaderWarmBackground = Color(0xFFFFF7EA)

val ManXiaTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun ManXiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ManXiaTypography,
        content = content,
    )
}
