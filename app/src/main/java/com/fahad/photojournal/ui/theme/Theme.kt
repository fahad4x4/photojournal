package com.fahad.photojournal.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Mood
import kotlin.math.PI

/*
 * ملف الثيم الوحيد: الألوان، المسافات، الحواف، الخطوط، والحركة.
 * كل شاشة تقرأ من هنا — لا أرقام مبعثرة في الكود.
 */

// ---------- الألوان ----------

/** ألوان دافئة هادئة (طين، رمل، زيتون) بدل الأزرق التقني. */
private object Palette {
    // فاتح
    val LightBackground = Color(0xFFFAF6F1)
    val LightSurface = Color(0xFFFFFDFA)
    val LightFill = Color(0xFFF0EAE2)
    val LightPrimary = Color(0xFFA65E3A)
    val LightSecondary = Color(0xFF7C8F76)
    val LightTextPrimary = Color(0xFF1F1B17)
    val LightTextSecondary = Color(0xFF6E655C)
    val LightTextTertiary = Color(0xFF9C9288)
    val LightHairline = Color(0x14000000)

    // داكن
    val DarkBackground = Color(0xFF121110)
    val DarkSurface = Color(0xFF1C1A18)
    val DarkFill = Color(0xFF2A2724)
    val DarkPrimary = Color(0xFFE0A17A)
    val DarkSecondary = Color(0xFF9DB097)
    val DarkTextPrimary = Color(0xFFF2EEE9)
    val DarkTextSecondary = Color(0xFFA9A199)
    val DarkTextTertiary = Color(0xFF7A736C)
    val DarkHairline = Color(0x26FFFFFF)
}

/** ألوان دلالية إضافية لا تغطيها Material ColorScheme. */
@Immutable
data class PhotoColors(
    val background: Color,
    val surface: Color,
    val fill: Color,
    val primary: Color,
    val secondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val hairline: Color,
    val barBackground: Color,
    val scrim: Color,
    val moodHappy: Color,
    val moodSad: Color,
    val moodExcited: Color,
    val moodCalm: Color,
    val moodTired: Color,
    val moodGrateful: Color,
) {
    /** لون المزاج مع دعم الوضعين. */
    fun moodColor(mood: Mood): Color = when (mood) {
        Mood.HAPPY -> moodHappy
        Mood.SAD -> moodSad
        Mood.EXCITED -> moodExcited
        Mood.CALM -> moodCalm
        Mood.TIRED -> moodTired
        Mood.GRATEFUL -> moodGrateful
    }
}

private val LightPhotoColors = PhotoColors(
    background = Palette.LightBackground,
    surface = Palette.LightSurface,
    fill = Palette.LightFill,
    primary = Palette.LightPrimary,
    secondary = Palette.LightSecondary,
    textPrimary = Palette.LightTextPrimary,
    textSecondary = Palette.LightTextSecondary,
    textTertiary = Palette.LightTextTertiary,
    hairline = Palette.LightHairline,
    barBackground = Palette.LightBackground,
    scrim = Color(0xCC1F1B17),
    moodHappy = Color(0xFFE4A63C),
    moodSad = Color(0xFF6E8CA8),
    moodExcited = Color(0xFFD2694F),
    moodCalm = Color(0xFF7C9E86),
    moodTired = Color(0xFF8A7BA8),
    moodGrateful = Color(0xFFC08F5E),
)

private val DarkPhotoColors = PhotoColors(
    background = Palette.DarkBackground,
    surface = Palette.DarkSurface,
    fill = Palette.DarkFill,
    primary = Palette.DarkPrimary,
    secondary = Palette.DarkSecondary,
    textPrimary = Palette.DarkTextPrimary,
    textSecondary = Palette.DarkTextSecondary,
    textTertiary = Palette.DarkTextTertiary,
    hairline = Palette.DarkHairline,
    barBackground = Palette.DarkBackground,
    scrim = Color(0xE6121110),
    moodHappy = Color(0xFFF0B95C),
    moodSad = Color(0xFF8FA9C2),
    moodExcited = Color(0xFFE2836A),
    moodCalm = Color(0xFF96B8A0),
    moodTired = Color(0xFFA79BC0),
    moodGrateful = Color(0xFFD5A87A),
)

private val LightScheme = lightColorScheme(
    primary = Palette.LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E2D6),
    onPrimaryContainer = Color(0xFF3B2418),
    secondary = Palette.LightSecondary,
    onSecondary = Color.White,
    background = Palette.LightBackground,
    onBackground = Palette.LightTextPrimary,
    surface = Palette.LightSurface,
    onSurface = Palette.LightTextPrimary,
    surfaceVariant = Palette.LightFill,
    onSurfaceVariant = Palette.LightTextSecondary,
    outline = Palette.LightTextTertiary,
    outlineVariant = Palette.LightHairline,
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = Palette.DarkPrimary,
    onPrimary = Color(0xFF2C1A10),
    primaryContainer = Color(0xFF4A3122),
    onPrimaryContainer = Color(0xFFF7DCC8),
    secondary = Palette.DarkSecondary,
    onSecondary = Color(0xFF1B241A),
    background = Palette.DarkBackground,
    onBackground = Palette.DarkTextPrimary,
    surface = Palette.DarkSurface,
    onSurface = Palette.DarkTextPrimary,
    surfaceVariant = Palette.DarkFill,
    onSurfaceVariant = Palette.DarkTextSecondary,
    outline = Palette.DarkTextTertiary,
    outlineVariant = Palette.DarkHairline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

val LocalPhotoColors = staticCompositionLocalOf { LightPhotoColors }

/** اختصار للوصول إلى ألوان التطبيق: `PhotoTheme.colors`. */
object PhotoTheme {
    val colors: PhotoColors
        @Composable get() = LocalPhotoColors.current
}

// ---------- المسافات والحواف ----------

/** سلّم مسافات واحد (٤ نقاط). */
object Space {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val s: Dp = 8.dp
    val m: Dp = 12.dp
    val l: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 28.dp
    val xxxl: Dp = 40.dp
}

/** زوايا دائرية كبيرة كما في iOS. */
object Radius {
    val chip: Dp = 12.dp
    val field: Dp = 14.dp
    val card: Dp = 20.dp
    val photo: Dp = 24.dp
    val sheet: Dp = 32.dp
    val pill: Dp = 999.dp
}

private val PhotoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

// ---------- الخطوط ----------

/**
 * خط واحد في كل التطبيق: IBM Plex Sans Arabic (رخصة OFL).
 * الملفات مدموجة (عربي + لاتيني) في كل وزن، فلا يقفز حرف إلى خط النظام.
 */
private val Arabic = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)
private const val TRACKING = 0f

/**
 * العربية حروف متصلة: تتبّع الحروف (tracking) يقطع الوصل ويفسد الكلمة،
 * لذلك نضبط صفراً في كل الأنماط ونبني التسلسل من الوزن والحجم وارتفاع السطر.
 */

object PhotoType {
    val largeTitle = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = TRACKING.sp,
    )

    val navTitle = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = TRACKING.sp,
    )

    val sectionTitle = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 27.sp,
        letterSpacing = TRACKING.sp,
    )

    val headline = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 25.sp,
        letterSpacing = TRACKING.sp,
    )

    val body = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 27.sp,
        letterSpacing = TRACKING.sp,
    )

    val bodySecondary = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 25.sp,
        letterSpacing = TRACKING.sp,
    )

    val caption = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = TRACKING.sp,
    )

    val footnote = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = TRACKING.sp,
    )

    /** للأرقام الكبيرة في الإحصائيات لاحقاً. */
    val number = TextStyle(
        fontFamily = Arabic,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = TRACKING.sp,
    )
}

private val PhotoTypography = Typography(
    displayLarge = PhotoType.largeTitle,
    headlineSmall = PhotoType.sectionTitle,
    titleLarge = PhotoType.headline,
    titleMedium = PhotoType.navTitle,
    bodyLarge = PhotoType.body,
    bodyMedium = PhotoType.bodySecondary,
    labelLarge = PhotoType.caption,
    labelSmall = PhotoType.footnote,
)

// ---------- الحركة ----------

/**
 * حركة بأسلوب Apple: ننطلق من قيمة الشاشة الحالية، والزنبرك هو الأساس
 * لأنه قابل للمقاطعة. `response` بالثواني (0.3 سريع، 0.4 متزن)،
 * و`damping` = 1.0 يعني بلا تجاوز، وأقل من ذلك ارتداد خفيف عند الدفع بالإصبع.
 */
object PhotoMotion {
    /** منحنى iOS المعتاد للانتقالات غير المرتبطة بالإصبع. */
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    val EmphasizedEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

    /** تحويل `response` (ثوانٍ) إلى صلابة زنبرك. */
    fun stiffnessFor(response: Float): Float {
        val w = (2 * PI / response).toFloat()
        return (w * w).coerceAtLeast(1f)
    }

    fun floatSpring(response: Float = 0.35f, damping: Float = 1f) = spring<Float>(
        dampingRatio = damping,
        stiffness = stiffnessFor(response),
    )

    fun layoutSpring(response: Float = 0.3f, damping: Float = Spring.DampingRatioNoBouncy) =
        spring<androidx.compose.ui.unit.IntOffset>(
            dampingRatio = damping,
            stiffness = stiffnessFor(response),
        )
}

/** يعيد true عندما يطلب المستخدم تقليل الحركة (مقياس حركة النظام = 0). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/** زنبرك واعٍ لتقليل الحركة: يتحول إلى قطع فوري بدل الحركة. */
@Composable
fun <T> rememberSpring(response: Float = 0.35f, damping: Float = 1f): AnimationSpec<T> {
    val reduced = rememberReducedMotion()
    return remember(response, damping, reduced) {
        if (reduced) {
            snap()
        } else {
            spring(dampingRatio = damping, stiffness = PhotoMotion.stiffnessFor(response))
        }
    }
}

// ---------- الثيم ----------

@Composable
fun PhotoJournalTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // لا نستخدم الألوان الديناميكية (Material You) عمداً: اللوحة الدافئة هي هوية التطبيق.
    val photoColors = if (darkTheme) DarkPhotoColors else LightPhotoColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalPhotoColors provides photoColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = PhotoTypography,
            shapes = PhotoShapes,
            content = content,
        )
    }
}
