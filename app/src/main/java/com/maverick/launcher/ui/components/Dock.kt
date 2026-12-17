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
    // Tema Neon: svoja traka (siljati krajevi, neonski uglovi), brzo otvaranje iz centra, bez vrtloga.
    val neon = LocalSurfaceStyle.current == com.maverick.launcher.data.HomeLayout.NEON
    val neonPaths = remember { NeonPaths() }
    val swirl = animation == com.maverick.launcher.data.DockAnimation.SWIRL && !neon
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
            if (neon) {
                inflate.animateTo(1f, tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                return@LaunchedEffect
            }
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
            inflate.animateTo(0f, tween(if (neon) 150 else 200, easing = FastOutLinearInEasing))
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
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = if (neon) 2.5.sp else 1.sp),
            color = if (neon) Color(0xFFDFFAFF) else Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .graphicsLayer { alpha = ((progress() - if (swirl) 0.7f else 0.55f) / (if (swirl) 0.3f else 0.45f)).coerceIn(0f, 1f) }
                .padding(bottom = 10.dp),
        )
        Row(
            modifier = Modifier
                .drawBehind {
                    val p = progress()
                    if (p <= 0.001f) return@drawBehind
                    if (neon) {
                        drawNeonDock(neonPaths, p, bubble.toPx())
                        return@drawBehind
                    }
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
                .padding(horizontal = if (neon) bubble * NEON_DOCK_SIDE else bubble * 0.33f, vertical = if (neon) bubble * 0.24f else bubble * 0.2f)
                .graphicsLayer { alpha = if (neon) 1f else ((progress() - if (swirl) 0.62f else 0.55f) / (if (swirl) 0.38f else 0.45f)).coerceIn(0f, 1f) }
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
            val total = navEntries.size + appEntries.size
            // Neon: stavke se pojavljuju od centra ka krajevima (kratko, ostro).
            fun reveal(idx: Int): Modifier = if (!neon) Modifier else Modifier.graphicsLayer {
                val d = kotlin.math.abs(idx - (total - 1) / 2f)
                val a = ((progress() - 0.3f - d * 0.04f) / 0.3f).coerceIn(0f, 1f)
                alpha = a
                translationY = (1f - a) * 8.dp.toPx()
            }
            navEntries.forEachIndexed { i, entry ->
                DockItem(
                    entry = entry,
                    seed = 100 + i * 7,
                    enabled = visible && interactive,
                    bubble = bubble,
                    modifier = reveal(i).focusRequester(requesters.getValue(entry.key)),
                    neon = neon,
                    previewHighlight = i == 0 && grabFocus,
                    onFocused = { focusedLabel = entry.label },
                )
            }
            if (appEntries.isNotEmpty() && navEntries.isNotEmpty()) {
                Box(
                    Modifier
                        .then(reveal((total - 1) / 2))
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
                            modifier = reveal(navEntries.size + i).focusRequester(requesters.getValue(entry.key)),
                            neon = neon,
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
    neon: Boolean = false,
) {
    val neonColor = Neon.forKey(entry.key)
    val neonIcon = if (neon && entry.icon != null) Neon.Icons.forKey(entry.key) else null
    GlassBubble(
        onClick = entry.onClick,
        tint = entry.tint,
        seed = seed,
        focusEnabled = enabled,
        focusedScale = if (neon) 1.1f else 1.18f,
        neonRing = neon,
        neonColor = neonColor,
        onFocused = onFocused,
        previewHighlight = previewHighlight,
        onLongClick = entry.onLongClick,
        wobble = 0.45f,
        modifier = modifier.size(bubble),
    ) {
        when {
            neonIcon != null -> NeonIcon(neonIcon, neonColor, bubble * 0.5f)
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
        modifier = modifier.then(if (LocalSurfaceStyle.current == com.maverick.launcher.data.HomeLayout.NEON) Modifier.size(64.dp, 30.dp) else Modifier.size(36.dp)),
    ) {
        // tri tackice (kao "vise"), umesto strelice
        Icon(
            imageVector = Icons.Filled.MoreHoriz,
            contentDescription = com.maverick.launcher.ui.i18n.LocalStrings.current.openDock,
            tint = if (LocalSurfaceStyle.current == com.maverick.launcher.data.HomeLayout.NEON) Neon.Cyan else Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Bocni prostor neonske trake (siljati kraj + tamna ploca), u velicinama mehura. */
private const val NEON_DOCK_SIDE = 1.1f

/**
 * Neonska traka: metalno telo sa siljatim krajevima koje se otvara iz centra ([p] 0..1),
 * tamne kose ploce na krajevima i neonski uglovi (cyan levo, magenta desno) koji putuju sa krajevima.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNeonDock(paths: NeonPaths, p: Float, bubble: Float) {
    val d = density
    val h = size.height
    val cx = size.width / 2f
    val c = h * 0.42f
    val halfW = max(c * 1.2f, size.width / 2f * p)
    val l = cx - halfW
    val r = cx + halfW
    paths.body.hexBar(l, 0f, r, h, c)
    val ii = 6f * d
    paths.inner.hexBar(l + ii * 1.5f, ii, r - ii * 1.5f, h - ii, c - ii * 0.6f)
    neonBody(paths.body, paths.inner, 0f, h)

    val plateA = ((p - 0.55f) / 0.35f).coerceIn(0f, 1f)
    if (plateA > 0f) {
        val y0 = h * 0.16f
        val y1 = h * 0.84f
        val off = 10f * d
        val e = c * (1f - 0.16f / 0.5f)
        val pw = bubble * (NEON_DOCK_SIDE - 0.2f) - c * 0.35f
        val brush = androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFF202226).copy(alpha = plateA), Color(0xFF2E3137).copy(alpha = plateA)),
        )
        for (side in 0..1) {
            val sx = if (side == 0) 1f else -1f
            val ox = if (side == 0) l else r
            paths.extra.apply {
                reset()
                moveTo(ox + sx * (e + off), y0)
                lineTo(ox + sx * (c + pw), y0)
                lineTo(ox + sx * (c + pw - h * 0.3f), y1)
                lineTo(ox + sx * (e + off), y1)
                lineTo(ox + sx * off, h / 2f)
                close()
            }
            drawPath(paths.extra, brush)
            drawPath(paths.extra, Color.White.copy(alpha = 0.07f * plateA), style = androidx.compose.ui.graphics.drawscope.Stroke(1f * d))
        }
    }

    val accA = ((p - 0.3f) / 0.4f).coerceIn(0f, 1f)
    if (accA > 0f) {
        val g = 4f * d
        val m = h / 2f
        val seg = bubble * 1.4f
        val w = 2.4f * d
        paths.left.apply {
            reset()
            moveTo(l + c + seg, -g); lineTo(l + c - g * 0.4f, -g); lineTo(l - g, m); lineTo(l + c - g * 0.4f, h + g); lineTo(l + c + seg * 0.45f, h + g)
        }
        paths.right.apply {
            reset()
            moveTo(r - c - seg, -g); lineTo(r - c + g * 0.4f, -g); lineTo(r + g, m); lineTo(r - c + g * 0.4f, h + g); lineTo(r - c - seg * 0.45f, h + g)
        }
        neonStroke(paths.left, Neon.Cyan, accA, w)
        neonStroke(paths.right, Neon.Magenta, accA, w)
        // tanki dodatni segmenti na vrhu (kao na referenci), samo kad je traka dovoljno siroka
        if (l + c + seg + bubble * 1.3f < cx - bubble * 0.3f) {
        paths.extra.apply {
            reset()
            moveTo(l + c + seg + bubble * 0.3f, -g); lineTo(l + c + seg + bubble * 1.3f, -g)
        }
        neonStroke(paths.extra, Neon.Cyan, accA * 0.8f, w * 0.6f)
        paths.extra.apply {
            reset()
            moveTo(r - c - seg - bubble * 0.3f, -g); lineTo(r - c - seg - bubble * 1.3f, -g)
        }
        neonStroke(paths.extra, Neon.Magenta, accA * 0.8f, w * 0.6f)
        }
    }
}
