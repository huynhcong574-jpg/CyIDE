package dev.cyide.ui

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import dev.cyide.app.R
import dev.cyide.files.provider.ThemeManager
import java.util.Random
import kotlin.math.ceil

/** CyIDE palette: purple, dark cyan, blue. */
object CyColors {
    val Purple = Color(0xFF8B5CF6)
    val PurpleDeep = Color(0xFF4C2FA8)
    val Lavender = Color(0xFFA78BFA)
    val DarkCyan = Color(0xFF0E7F8C)
    val Cyan = Color(0xFF22C3D6)
    val Blue = Color(0xFF3B82F6)
    val BlueDeep = Color(0xFF1E4DA8)
    val Ink = Color(0xFF0A0818)
}

private val DarkScheme = darkColorScheme(
    primary = CyColors.Lavender,
    onPrimary = Color(0xFF1B0B4A),
    primaryContainer = CyColors.PurpleDeep,
    onPrimaryContainer = Color(0xFFE7DDFF),
    secondary = CyColors.Cyan,
    onSecondary = Color(0xFF00323A),
    secondaryContainer = Color(0xFF0B5560),
    onSecondaryContainer = Color(0xFFC6F1F7),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0A2A5C),
    tertiaryContainer = CyColors.BlueDeep,
    onTertiaryContainer = Color(0xFFDCE7FF),
    background = CyColors.Ink,
    onBackground = Color(0xFFECE9FF),
    surface = Color(0xFF12102A),
    onSurface = Color(0xFFECE9FF),
    surfaceVariant = Color(0xFF1C1A3D),
    onSurfaceVariant = Color(0xFFB6B1D9),
    surfaceContainerLowest = Color(0xFF080616),
    surfaceContainerLow = Color(0xFF0E0C24),
    surfaceContainer = Color(0xFF14122D),
    surfaceContainerHigh = Color(0xFF1B1838),
    surfaceContainerHighest = Color(0xFF231F45),
    outline = Color(0xFF6B66A3),
    outlineVariant = Color(0xFF2E2A5A),
    error = Color(0xFFFF6B8A)
)

private val BlackScheme = DarkScheme.copy(
    background = Color.Black,
    surface = Color(0xFF05040E),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF07061A),
    surfaceContainer = Color(0xFF0B0A1F)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DDFF),
    onPrimaryContainer = Color(0xFF230A63),
    secondary = Color(0xFF0E7490),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC6F1F7),
    onSecondaryContainer = Color(0xFF00343C),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE7FF),
    onTertiaryContainer = Color(0xFF0A2A5C),
    background = Color(0xFFF7F5FF),
    onBackground = Color(0xFF1A1530),
    surface = Color.White,
    onSurface = Color(0xFF1A1530),
    surfaceVariant = Color(0xFFECE8FA),
    onSurfaceVariant = Color(0xFF4A4570),
    outline = Color(0xFF7A74A8)
)

/** Chamfered ("cut corner") shapes give every component a faceted, low-poly silhouette. */
val LowPolyShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(8.dp),
    medium = CutCornerShape(12.dp),
    large = CutCornerShape(16.dp),
    extraLarge = CutCornerShape(24.dp)
)

@Composable
fun CyIdeTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val system = isSystemInDarkTheme()
    val mode = remember { ThemeManager.getTheme(context) }
    val dark = when (mode) {
        ThemeManager.THEME_LIGHT -> false
        ThemeManager.THEME_SYSTEM -> system
        else -> true
    }
    val scheme = when {
        !dark -> LightScheme
        mode == ThemeManager.THEME_BLACK -> BlackScheme
        else -> DarkScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = scheme, shapes = LowPolyShapes, content = content)
}

private val LowPolyGradient = listOf(CyColors.PurpleDeep, CyColors.Purple, CyColors.Blue, CyColors.DarkCyan)

private fun gradientAt(colors: List<Color>, t: Float): Color {
    val x = t.coerceIn(0f, 1f) * (colors.size - 1)
    val i = x.toInt().coerceAtMost(colors.size - 2)
    return lerp(colors[i], colors[i + 1], x - i)
}

/**
 * Procedural low-poly mesh: a jittered grid split into triangles, each flat-shaded from a
 * purple -> blue -> dark-cyan gradient. Deterministic for a given [seed].
 */
@Composable
fun LowPolyBackground(
    modifier: Modifier = Modifier,
    seed: Long = 7L,
    cell: Dp = 40.dp,
    colors: List<Color> = LowPolyGradient,
    alpha: Float = 1f
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val cols = ceil(w / cell.toPx()).toInt().coerceAtLeast(1)
        val rows = ceil(h / cell.toPx()).toInt().coerceAtLeast(1)
        val cw = w / cols
        val ch = h / rows
        val rnd = Random(seed)
        val pts = Array(rows + 1) { r ->
            Array(cols + 1) { c ->
                val edgeX = c == 0 || c == cols
                val edgeY = r == 0 || r == rows
                val jx = if (edgeX) 0f else (rnd.nextFloat() - 0.5f) * cw * 0.7f
                val jy = if (edgeY) 0f else (rnd.nextFloat() - 0.5f) * ch * 0.7f
                Offset(c * cw + jx, r * ch + jy)
            }
        }
        fun tri(a: Offset, b: Offset, c: Offset) {
            val cx = (a.x + b.x + c.x) / 3f
            val cy = (a.y + b.y + c.y) / 3f
            val base = gradientAt(colors, (cx / w) * 0.65f + (cy / h) * 0.35f)
            val shade = (rnd.nextFloat() - 0.5f) * 0.28f
            val color = if (shade >= 0f) lerp(base, Color.White, shade) else lerp(base, Color.Black, -shade)
            val path = Path().apply {
                moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
            }
            drawPath(path, color.copy(alpha = alpha))
        }
        for (r in 0 until rows) for (c in 0 until cols) {
            val p00 = pts[r][c]; val p10 = pts[r][c + 1]
            val p01 = pts[r + 1][c]; val p11 = pts[r + 1][c + 1]
            if (rnd.nextBoolean()) {
                tri(p00, p10, p11); tri(p00, p11, p01)
            } else {
                tri(p00, p10, p01); tri(p10, p11, p01)
            }
        }
    }
}

/** Avatar clipped to a chamfered square, used in headers. */
@Composable
fun CyAvatar(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Image(
        painter = painterResource(R.drawable.cyide_avatar),
        contentDescription = "CyIDE",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CutCornerShape(size / 4))
    )
}

/** Low-poly banner with avatar + app name, used at the top of the drawer / empty states. */
@Composable
fun CyHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(148.dp)) {
        LowPolyBackground(Modifier.matchParentSize())
        Row(
            Modifier.align(Alignment.BottomStart).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CyAvatar(size = 68.dp)
            Column {
                Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
        }
    }
}
