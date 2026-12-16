package com.maverick.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreHoriz
import com.maverick.launcher.ui.theme.Accents
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import kotlin.math.max
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import com.maverick.launcher.data.DockSize
import kotlin.math.min

data class DockEntry(
    val key: String,
    val label: String,
    val tint: Color,
    val icon: ImageVector? = null,
    val bitmap: ImageBitmap? = null,
    /** Dugo drzanje OK: meni aplikacije (info, pomeranje, ikonica). */
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit,
)

private const val DOCK_WOBBLE_SECONDS = 1.3f
private const val DOCK_WOBBLE_AMPLITUDE = 0.14f

/**
 * Dock na dnu ekrana. Pri otvaranju se "naduva" kao balon: krene od malog kruga,
 * elasticno se razvuce u pilulu (sa prebacajem) i ivica mu se smiri posle talasanja.
 */
@Composable
fun Dock(
    visible: Boolean,
    navEntries: List<DockEntry>,
    appEntries: List<DockEntry>,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    /** Otvoren na zahtev -> preuzmi fokus. Uvek otvoren -> ne diraj fokus. */
    grabFocus: Boolean = true,
    dockSize: DockSize = DockSize.MEDIUM,
    /** Balon ili vrtlog (portal iz strelice). */
    animation: com.maverick.launcher.data.DockAnimation = com.maverick.launcher.data.DockAnimation.INFLATE,
    /** false dok je otvoren meni aplikacije (stavke trake ne primaju fokus). */
    interactive: Boolean = true,
    /** D-pad gore zatvara traku. */
    onClose: (() -> Unit)? = null,
    /** Posle zatvaranja menija fokus se vraca na ovu stavku. */
    focusKey: String? = null,
    /** Aplikacija koja se upravo premesta (◀ ▶ pomeraju, OK/Nazad zavrsava). */
    reorderKey: String? = null,
    onReorderMove: (Int) -> Unit = {},
    onReorderDone: () -> Unit = {},
) {
    val inspection = LocalInspectionMode.current
    val preview = LocalAnimPreview.current.takeIf { inspection }
    val swirl = animation == com.maverick.launcher.data.DockAnimation.SWIRL
    val inflate = remember { Animatable(if (inspection && visible) 1f else 0f) }
    val progress = { preview ?: inflate.value }
    val wobbleTime = remember { mutableFloatStateOf(0f) }
    val wobbleAmp = remember { mutableFloatStateOf(0f) }
    var rendered by remember { mutableStateOf(inspection && visible) }
    var focusedLabel by remember { mutableStateOf(if (inspection) (navEntries + appEntries).firstOrNull()?.label.orEmpty() else "") }
    val geometry = remember { BlobGeometry(seed = 7, irregularity = 0f) }
    val outline = remember { OutlineBuilder(120) }
    val allEntries = navEntries + appEntries
    // Stabilni po kljucu (preziveli promenu redosleda).
    val requesterMap = remember { HashMap<String, FocusRequester>() }
    val requesters = allEntries.associate { it.key to requesterMap.getOrPut(it.key) { FocusRequester() } }
    val firstItem = allEntries.firstOrNull()?.let { requesters[it.key] } ?: remember { FocusRequester() }
    val organic = LocalSurfaceStyle.current == com.maverick.launcher.data.HomeLayout.BUBBLES
    val bubble = dockSize.bubble.dp

    LaunchedEffect(visible, animated) {
        if (visible && inflate.value >= 1f && rendered) return@LaunchedEffect
        if (!animated) {
            rendered = visible
            inflate.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        if (visible) {
            rendered = true
            inflate.snapTo(0f)
            if (swirl) {
                inflate.animateTo(1f, tween(950, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
                return@LaunchedEffect
            }
            launch {
                val start = withFrameNanos { it }
                while (true) {
                    val t = (withFrameNanos { it } - start) / 1_000_000_000f
                    if (t >= DOCK_WOBBLE_SECONDS) break
                    val decay = 1f - t / DOCK_WOBBLE_SECONDS
                    wobbleTime.floatValue = t
                    wobbleAmp.floatValue = if (organic) DOCK_WOBBLE_AMPLITUDE * decay * decay else 0f
                }
                wobbleAmp.floatValue = 0f
            }
            inflate.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 140f))
        } else if (rendered) {
            inflate.animateTo(0f, tween(200, easing = FastOutLinearInEasing))
            rendered = false
        }
    }
    if (!rendered) return

    LaunchedEffect(visible) {
        if (visible && grabFocus) {
            withFrameNanos { }
            runCatching { firstItem.requestFocus() }
        }
    }
    LaunchedEffect(reorderKey, appEntries.map { it.key }) {
        if (visible && reorderKey != null) {
            withFrameNanos { }
            runCatching { requesters[reorderKey]?.requestFocus() }
        }
    }
    LaunchedEffect(focusKey, interactive) {
        if (visible && interactive && focusKey != null) {
            withFrameNanos { }
            runCatching { requesters[focusKey]?.requestFocus() }
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (reorderKey != null) "◀  $focusedLabel  ▶" else focusedLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .graphicsLayer { alpha = ((progress() - if (swirl) 0.7f else 0.55f) / (if (swirl) 0.3f else 0.45f)).coerceIn(0f, 1f) }
                .padding(bottom = 10.dp),
        )
        Row(
            modifier = Modifier
                .drawBehind {
                    val p = progress()
                    if (p <= 0.001f) return@drawBehind
                    if (swirl && p < 1f) {
                        // Strelica (DockHandle) je 28dp iznad dna ekrana, a traka 24dp.
                        drawSwirlDock(p, size.height - 4.dp.toPx(), outline)
                        return@drawBehind
                    }
                    // Balon: prvo se naduva u visinu (malo preko mere), pa se razvuce u sirinu.
                    val hp = (min(p * 1.6f, 1f) * (1f - 0.7f * (p - 1f))).coerceIn(0f, 1.25f)
                    val halfH = size.height / 2f * hp
                    val halfW = max(halfH, size.width / 2f * p)
                    val t = wobbleTime.floatValue
                    val a = wobbleAmp.floatValue
                    val path = outline.stadium(center.x, center.y, halfW, halfH) { th -> geometry.offset(th, t, a) }
                    drawGlass(
                        path, center.x, center.y, halfW, halfH, Color.White, 0f,
                        baseFill = Color(0xFF0B111B).copy(alpha = 0.55f),
                    )
                }
                .padding(horizontal = bubble * 0.33f, vertical = bubble * 0.2f)
                .graphicsLayer { alpha = ((progress() - if (swirl) 0.62f else 0.55f) / (if (swirl) 0.38f else 0.45f)).coerceIn(0f, 1f) }
                .onPreviewKeyEvent { e ->
                    if (reorderKey != null) {
                        if (e.type == KeyEventType.KeyDown) when (e.key) {
                            Key.DirectionLeft -> onReorderMove(-1)
                            Key.DirectionRight -> onReorderMove(1)
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> onReorderDone()
                            else -> Unit
                        }
                        return@onPreviewKeyEvent e.key != Key.Back && e.key != Key.Escape
                    }
                    if (onClose != null && visible && e.type == KeyEventType.KeyDown && e.key == Key.DirectionUp) {
                        onClose()
                        true
                    } else false
                },
            horizontalArrangement = Arrangement.spacedBy(bubble * 0.27f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navEntries.forEachIndexed { i, entry ->
                DockItem(
                    entry = entry,
                    seed = 100 + i * 7,
                    enabled = visible && interactive,
                    bubble = bubble,
                    modifier = Modifier.focusRequester(requesters.getValue(entry.key)),
                    previewHighlight = i == 0 && grabFocus,
                    onFocused = { focusedLabel = entry.label },
                )
            }
            if (appEntries.isNotEmpty() && navEntries.isNotEmpty()) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(bubble * 0.6f)
                        .background(Color.White.copy(alpha = 0.2f)),
                )
            }
            appEntries.forEachIndexed { i, entry ->
                key(entry.key) {
                    val moving = entry.key == reorderKey
                    Box(contentAlignment = Alignment.Center) {
                        DockItem(
                            entry = entry,
                            seed = 200 + entry.key.hashCode() % 50,
                            enabled = visible && (interactive || moving),
                            bubble = bubble,
                            modifier = Modifier.focusRequester(requesters.getValue(entry.key)),
                            previewHighlight = (i == 0 && navEntries.isEmpty() && grabFocus) || moving,
                            onFocused = { focusedLabel = entry.label },
                        )
                        if (moving) {
                            // Strelice levo/desno: aplikacija se pomera.
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = Color.White, modifier = Modifier.align(Alignment.CenterStart).offset(x = -bubble * 0.32f).size(bubble * 0.36f))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White, modifier = Modifier.align(Alignment.CenterEnd).offset(x = bubble * 0.32f).size(bubble * 0.36f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockItem(
    entry: DockEntry,
    seed: Int,
    enabled: Boolean,
    onFocused: () -> Unit,
    bubble: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    previewHighlight: Boolean = false,
) {
    GlassBubble(
        onClick = entry.onClick,
        tint = entry.tint,
        seed = seed,
        focusEnabled = enabled,
        focusedScale = 1.18f,
        onFocused = onFocused,
        previewHighlight = previewHighlight,
        onLongClick = entry.onLongClick,
        wobble = 0.45f,
        modifier = modifier.size(bubble),
    ) {
        when {
            // Ikonica zadrzava svoje proporcije (Fit) i dovoljno mesta unutar mehura.
            entry.bitmap != null -> {
                // Siroki logo (baner) koristi skoro celu sirinu mehura, kvadratna ikonica ~64% – uvek u svojim proporcijama.
                val ratio = entry.bitmap.width.toFloat() / entry.bitmap.height.coerceAtLeast(1)
                val w = if (ratio > 1.3f) bubble * 0.84f else bubble * 0.64f
                Image(
                    bitmap = entry.bitmap,
                    contentDescription = entry.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(w)
                        .height(if (ratio > 1.3f) w / ratio else w)
                        .clip(RoundedCornerShape(bubble * 0.1f)),
                )
            }
            entry.icon != null -> Icon(
                imageVector = entry.icon,
                contentDescription = entry.label,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(bubble * 0.46f),
            )
        }
    }
}

/**
 * Mali mehur na dnu ekrana. Kad se D-padom "spustis" do njega (dobije fokus), otvara dock.
 */
@Composable
fun DockHandle(onOpen: () -> Unit, focusEnabled: Boolean, modifier: Modifier = Modifier) {
    GlassBubble(
        onClick = onOpen,
        tint = Accents.Neutral,
        seed = 99,
        focusEnabled = focusEnabled,
        focusedScale = 1.25f,
        onFocused = onOpen,
        modifier = modifier.size(36.dp),
    ) {
        // tri tackice (kao "vise"), umesto strelice
        Icon(
            imageVector = Icons.Filled.MoreHoriz,
            contentDescription = com.maverick.launcher.ui.i18n.LocalStrings.current.openDock,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
        )
    }
}
