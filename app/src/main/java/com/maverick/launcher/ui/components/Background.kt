package com.maverick.launcher.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.maverick.launcher.data.GradientPreset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Boja pozadine na visini zaglavlja (za meki prelaz liste ispod zaglavlja). */
val LocalHeaderBackground = staticCompositionLocalOf { Color(0xFF1A1C1F) }

fun GradientPreset.headerColor(): Color = lerp(Color(top), Color(bottom), 0.2f)

/**
 * Staticna tamna pozadina izabranog gradijenta sa par mekih belih odsjaja.
 * Cetke se prave jednom po velicini (drawWithCache), pa crtanje skoro nista ne kosta.
 */
fun Modifier.launcherBackground(preset: GradientPreset = GradientPreset.GRAPHITE): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val base = Brush.verticalGradient(listOf(Color(preset.top), Color(preset.bottom)))
    fun glow(alpha: Float, center: Offset, radius: Float) =
        Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent), center = center, radius = radius)
    val g1 = glow(0.06f, Offset(w * 0.15f, h * 0.05f), w * 0.55f)
    val g2 = glow(0.04f, Offset(w * 0.85f, h * 0.35f), w * 0.40f)
    onDrawBehind {
        drawRect(base)
        drawRect(g1)
        drawRect(g2)
    }
}

/**
 * Meki prelaz na vrhu liste: sadrzaj koji ode gore postepeno postaje providan (alfa maska),
 * pa se kroz njega vidi prava pozadina – bez "odsecene" ivice ispod zaglavlja, za svaki gradijent.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.topFade(color: Color, height: Dp = 40.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val heightPx = height.toPx()
        val mask = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = heightPx)
        onDrawWithContent {
            drawContent()
            drawRect(mask, size = size.copy(height = heightPx), blendMode = BlendMode.DstIn)
        }
    }
