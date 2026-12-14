package com.maverick.launcher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val WOBBLE_SECONDS = 1.0f
private const val WOBBLE_AMPLITUDE = 0.12f

/**
 * Stakleni mehur. U mirovanju je statican i pravilnog organskog oblika; kad dobije fokus
 * zatrese se (~1 s, prigusено) i postane neravan, zatim se vrati u isti oblik i ostane
 * diskretno osvetljen bojom [tint].
 */
/** Tema elemenata (prati izgled pocetnog ekrana): mehurici, plocice ili klizna traka (glatke pilule). */
val LocalSurfaceStyle = androidx.compose.runtime.staticCompositionLocalOf { com.maverick.launcher.data.HomeLayout.BUBBLES }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassBubble(
    onClick: () -> Unit,
    tint: Color,
    seed: Int,
    modifier: Modifier = Modifier,
    focusEnabled: Boolean = true,
    focusedScale: Float = 1.06f,
    droplets: Boolean = false,
    onFocused: () -> Unit = {},
    /** Samo za screenshot/preview: prikazi kao fokusiran. */
    previewHighlight: Boolean = false,
    /** Dugo drzanje OK dugmeta (npr. meni aplikacije u traci). */
    onLongClick: (() -> Unit)? = null,
    /** Jacina drhtanja (1 = puno, npr. 0.5 u traci). */
    wobble: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val inspection = LocalInspectionMode.current
    val style = LocalSurfaceStyle.current
    val organic = style == com.maverick.launcher.data.HomeLayout.BUBBLES || style == com.maverick.launcher.data.HomeLayout.BLOB
    val tilePath = remember { androidx.compose.ui.graphics.Path() }
    val geometry = remember(seed) { BlobGeometry(seed) }
    val outline = remember { OutlineBuilder(48) }
    val dropletAngles = remember(seed) { Random(seed * 31 + 5).let { r -> FloatArray(3) { r.nextFloat() * TAU } } }
    var focused by remember { mutableStateOf(false) }
    var focusTicks by remember { mutableIntStateOf(0) }
    var longFired by remember { mutableStateOf(false) }
    val wobbleTime = remember { mutableFloatStateOf(0f) }
    val wobbleAmp = remember { mutableFloatStateOf(0f) }
    val highlight by animateFloatAsState(if (focused || (inspection && previewHighlight)) 1f else 0f, tween(450), label = "highlight")
    val scale by animateFloatAsState(
        if (focused || (inspection && previewHighlight)) focusedScale else 1f,
        spring(dampingRatio = 0.45f, stiffness = 260f),
        label = "scale",
    )

    LaunchedEffect(focusTicks) {
        if (focusTicks == 0 || !organic) return@LaunchedEffect
        // Fokus koji samo "prodje" kroz mehur (npr. pri zatvaranju trake pa vracanju fokusa)
        // ne pokrece drhtanje – trese se samo mehur koji fokus zadrzi.
        delay(110)
        if (!focused) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            val t = (withFrameNanos { it } - start) / 1_000_000_000f
            if (t >= WOBBLE_SECONDS) break
            val decay = 1f - t / WOBBLE_SECONDS
            wobbleTime.floatValue = t
            wobbleAmp.floatValue = WOBBLE_AMPLITUDE * wobble * decay * decay * min(1f, t * 14f)
        }
        wobbleAmp.floatValue = 0f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .focusProperties { canFocus = focusEnabled }
            .onFocusChanged {
                if (it.isFocused && !focused) {
                    focusTicks++
                    onFocused()
                }
                focused = it.isFocused
            }
            // Dugi OK na daljinskom: sami merimo drzanje (pouzdanije od combinedClickable na TV-u).
            .then(
                if (onLongClick == null) Modifier else Modifier.onPreviewKeyEvent { e ->
                    val center = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                    if (!center) return@onPreviewKeyEvent false
                    val n = e.nativeKeyEvent
                    when (e.type) {
                        KeyEventType.KeyDown -> {
                            if (n.repeatCount == 0) longFired = false
                            else if (!longFired && n.eventTime - n.downTime >= 550) {
                                longFired = true
                                onLongClick()
                            }
                        }
                        KeyEventType.KeyUp -> {
                            if (!longFired) onClick()
                            longFired = false
                        }
                    }
                    true
                },
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .drawBehind {
                // Kvadratna velicina -> mehur; siroka -> organska pilula (kao u mockup-u podesavanja).
                val rx = size.width / 2f * 0.92f
                val ry = size.height / 2f * 0.92f
                val r = min(rx, ry)
                val c = center
                val h = highlight
                if (h > 0.01f) {
                    drawCircle(
                        Brush.radialGradient(
                            0f to tint.copy(alpha = 0.22f * h),
                            0.6f to tint.copy(alpha = 0.07f * h),
                            1f to Color.Transparent,
                            center = c,
                            radius = max(rx, ry) * 1.4f,
                        ),
                        radius = max(rx, ry) * 1.4f,
                        center = c,
                    )
                }
                when (style) {
                    com.maverick.launcher.data.HomeLayout.BUBBLES, com.maverick.launcher.data.HomeLayout.BLOB -> {
                        val t = wobbleTime.floatValue
                        val a = wobbleAmp.floatValue
                        val path = outline.stadium(c.x, c.y, rx, ry) { theta -> geometry.offset(theta, t, a) }
                        drawGlass(path, c.x, c.y, rx, ry, tint, h)
                    }
                    // Klizna traka: glatka pilula / krug, bez drhtanja.
                    com.maverick.launcher.data.HomeLayout.SLIDER ->
                        drawGlass(outline.stadium(c.x, c.y, rx, ry), c.x, c.y, rx, ry, tint, h)
                    // Plocice: zaobljeni pravougaonik.
                    com.maverick.launcher.data.HomeLayout.TILES -> {
                        tilePath.reset()
                        tilePath.addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                c.x - rx, c.y - ry, c.x + rx, c.y + ry,
                                androidx.compose.ui.geometry.CornerRadius(min(rx, ry) * 0.36f),
                            ),
                        )
                        drawGlass(tilePath, c.x, c.y, rx, ry, tint, h, round = false)
                    }
                }
                if (droplets && h > 0.01f) drawDroplets(c, r, dropletAngles, h)
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private val DROPLET_DIST = floatArrayOf(1.14f, 1.22f, 1.10f)
private val DROPLET_SIZE = floatArrayOf(0.10f, 0.05f, 0.075f)

private fun DrawScope.drawDroplets(c: Offset, r: Float, angles: FloatArray, alpha: Float) {
    for (i in angles.indices) {
        val dc = Offset(c.x + cos(angles[i]) * r * DROPLET_DIST[i], c.y + sin(angles[i]) * r * DROPLET_DIST[i])
        val dr = r * DROPLET_SIZE[i]
        drawCircle(Color.White.copy(alpha = 0.10f * alpha), dr, dc)
        drawCircle(Color.White.copy(alpha = 0.45f * alpha), dr, dc, style = Stroke(1.2f * density))
        drawCircle(Color.White.copy(alpha = 0.6f * alpha), dr * 0.25f, dc + Offset(-dr * 0.35f, -dr * 0.35f))
    }
}
