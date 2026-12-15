package com.maverick.remote

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private val White = Color.White
internal fun label(size: Float, weight: FontWeight = FontWeight.Medium, alpha: Float = 1f, spacing: Float = 0.6f) =
    TextStyle(color = White.copy(alpha = alpha), fontSize = size.sp, fontWeight = weight, letterSpacing = spacing.sp)

@Composable
fun Glyph(icon: ImageVector, size: Dp, alpha: Float = 1f, modifier: Modifier = Modifier) {
    Image(rememberVectorPainter(icon), null, colorFilter = ColorFilter.tint(White.copy(alpha = alpha)), modifier = modifier.size(size))
}

/** Dizajn je za 380x780 dp; na drugim ekranima se ceo daljinski proporcionalno skalira. */
private const val DESIGN_W = 380f
private const val DESIGN_H = 780f

/** Sirina desne kolone (jacina + play/pause). */
private val SIDE = 64.dp

/**
 * Raspored u dve kolone: levo navigacija (D-pad, Nazad, Pocetna), desno medij (jacina, play/pause).
 * Gore sekcije launchera, dole pretraga.
 */
@Composable
fun RemoteScreen(
    tv: Tv,
    link: Link,
    volume: Float,
    lang: String,
    send: (String) -> Unit,
    onSearch: () -> Unit,
    onDisconnect: () -> Unit,
    onRescan: () -> Unit,
) {
    val s = RStrings.of(lang)
    var sections by rememberSaveable { mutableStateOf(Sections.MAIN) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth.value / DESIGN_W, maxHeight.value / DESIGN_H)
        Box(
            Modifier
                .requiredSize(DESIGN_W.dp, DESIGN_H.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale },
        ) {
            Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 20.dp)) {
                Header(tv, link, s, send, onDisconnect, onRescan)
                Spacer(Modifier.weight(0.7f))
                SectionBubbles(s, sections, { sections = it }, send)
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth().height(348.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Nazad vraca i red mehurica (Bioskop/Muzika → glavni), kao sto TV ide nivo gore.
                            IconKey(Icons.AutoMirrored.Rounded.ArrowBack, KeyEvent.KEYCODE_BACK, send, Modifier.weight(1f)) { sections = Sections.MAIN }
                            IconKey(Icons.Rounded.Home, KeyEvent.KEYCODE_HOME, send, Modifier.weight(1f)) { sections = Sections.MAIN }
                        }
                        Spacer(Modifier.weight(1f))
                        DPad(send, Modifier.size(264.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    VolumeSlider(volume, send, Modifier.width(SIDE).fillMaxHeight())
                }
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RemoteKey(RoundedCornerShape(50), onDown = {}, onUp = onSearch, modifier = Modifier.weight(1f).height(SIDE)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glyph(Icons.Rounded.Search, 21.dp, 0.9f)
                            Spacer(Modifier.width(10.dp))
                            BasicText(s.search, style = label(13.5f, alpha = 0.9f, spacing = 1.8f))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    PlayPause(send)
                }
            }
        }
    }
}

@Composable
private fun Header(tv: Tv, link: Link, s: RStrings, send: (String) -> Unit, onDisconnect: () -> Unit, onRescan: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val dot by animateFloatAsState(
        when (link) { Link.CONNECTED -> 0.9f; Link.CONNECTING -> 0.45f; else -> 0.18f },
        tween(400), label = "dot",
    )
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
        // Tacka stanja veze: puna = povezano, prigusena = povezivanje.
        Box(Modifier.size(6.dp).background(White.copy(alpha = dot), CircleShape))
        Spacer(Modifier.width(12.dp))
        BasicText(
            if (link == Link.DENIED) s.rescanNeeded else tv.name,
            style = label(16f, FontWeight.SemiBold, alpha = 0.92f, spacing = 0.2f),
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        // Optimizacija TV-a (kao u docku): oslobadja memoriju, poruka se vidi na TV-u.
        RemoteKey(CircleShape, onDown = {}, onUp = { send("O optimize") }, modifier = Modifier.size(40.dp), strength = 0.8f) {
            Glyph(Icons.Rounded.CleaningServices, 19.dp, 0.75f)
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.size(44.dp).clickable(remember { MutableInteractionSource() }, indication = null) { menu = true },
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Icons.Rounded.MoreVert, 22.dp, 0.7f)
            if (menu) {
                Popup(alignment = Alignment.TopEnd, offset = IntOffset(0, 120), onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                    var shown by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { shown = true }
                    androidx.compose.animation.AnimatedVisibility(
                        shown,
                        enter = fadeIn(tween(140)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 900f), initialScale = 0.94f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)),
                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.94f),
                    ) {
                        Column(
                            Modifier
                                .width(220.dp)
                                .background(Color(0xF71C1E21), RoundedCornerShape(16.dp))
                                .glass(RoundedCornerShape(16.dp), strength = 0.8f)
                                .padding(vertical = 6.dp),
                        ) {
                            MenuItem(s.rescan) { menu = false; onRescan() }
                            MenuItem(s.disconnect) { menu = false; onDisconnect() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 15.dp)) {
        BasicText(text, style = label(15f, alpha = 0.92f, spacing = 0.2f))
    }
}

/** Nazad / Pocetna: izduzeni mehur (pilula, ne krug) koji se pri pustanju zatrese. */
@Composable
private fun IconKey(icon: ImageVector, code: Int, send: (String) -> Unit, modifier: Modifier, onUp: () -> Unit = {}) {
    RemoteKey(RoundedCornerShape(50), onDown = { send("D $code") }, onUp = { send("U $code"); onUp() }, modifier = modifier.height(56.dp), bubble = true) {
        Glyph(icon, 24.dp, 0.9f)
    }
}

/**
 * D-pad: jedan veliki mehur sa cetiri tanke strelice i manjim mehurom OK u sredini.
 * Pritisnuti smer se blago osvetli (cetvrtina prstena), drzanje salje ponavljanja;
 * pustanje zatrese veliki mehur u pravcu pritiska, a OK svoj mehur.
 */
@Composable
private fun DPad(send: (String) -> Unit, modifier: Modifier) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val sendNow by rememberUpdatedState(send)
    var active by remember { mutableIntStateOf(0) }
    var lastActive by remember { mutableIntStateOf(0) }
    val glow by animateFloatAsState(if (active != 0) 1f else 0f, spring(stiffness = if (active != 0) 2500f else 400f), label = "dpad")
    val outerJelly = remember { androidx.compose.animation.core.Animatable(0f) }
    val okJelly = remember { androidx.compose.animation.core.Animatable(0f) }
    val innerFrac = 0.37f
    val diameter = 264.dp
    Box(
        modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val r = size.width / 2f
                    val dx = down.position.x - r
                    val dy = down.position.y - size.height / 2f
                    val d = hypot(dx, dy)
                    val code = when {
                        d > r * 1.05f -> 0
                        d < r * innerFrac -> KeyEvent.KEYCODE_DPAD_CENTER
                        abs(dx) > abs(dy) -> if (dx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                        else -> if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP
                    }
                    if (code == 0) return@awaitEachGesture
                    active = code; lastActive = code
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    sendNow("D $code")
                    val repeater: Job = scope.launch {
                        delay(420)
                        while (true) { sendNow("R $code"); delay(75) }
                    }
                    waitForUpOrCancellation()
                    repeater.cancel()
                    active = 0
                    sendNow("U $code")
                    scope.launch {
                        when (code) {
                            KeyEvent.KEYCODE_DPAD_CENTER -> { launch { okJelly.wobble(0.12f) }; outerJelly.wobble(0.02f) }
                            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> outerJelly.wobble(0.045f)
                            else -> outerJelly.wobble(-0.045f)
                        }
                    }
                }
            }
            .graphicsLayer { val j = outerJelly.value; scaleX = 1f + j; scaleY = 1f - j }
            .bubble(CircleShape)
            .drawBehind {
                // Osvetljen smer
                val dir = lastActive
                if (glow > 0.01f && dir != KeyEvent.KEYCODE_DPAD_CENTER && dir != 0) {
                    val r = size.minDimension / 2f
                    val line = 1.dp.toPx()
                    val mid = when (dir) {
                        KeyEvent.KEYCODE_DPAD_RIGHT -> 0f
                        KeyEvent.KEYCODE_DPAD_DOWN -> 90f
                        KeyEvent.KEYCODE_DPAD_LEFT -> 180f
                        else -> 270f
                    }
                    val p = Path().apply {
                        arcTo(Rect(center, r - line), mid - 45f, 90f, forceMoveTo = true)
                        arcTo(Rect(center, r * innerFrac + line * 6), mid + 45f, -90f, forceMoveTo = false)
                        close()
                    }
                    drawPath(p, White.copy(alpha = 0.07f * glow))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val off = diameter * 0.5f * (1f + innerFrac) / 2f + 2.dp
        fun a(code: Int) = 0.55f + 0.45f * (if (lastActive == code) glow else 0f)
        Glyph(Icons.Rounded.KeyboardArrowUp, 30.dp, a(KeyEvent.KEYCODE_DPAD_UP), Modifier.offset(y = -off))
        Glyph(Icons.Rounded.KeyboardArrowDown, 30.dp, a(KeyEvent.KEYCODE_DPAD_DOWN), Modifier.offset(y = off))
        Glyph(Icons.Rounded.KeyboardArrowLeft, 30.dp, a(KeyEvent.KEYCODE_DPAD_LEFT), Modifier.offset(x = -off))
        Glyph(Icons.Rounded.KeyboardArrowRight, 30.dp, a(KeyEvent.KEYCODE_DPAD_RIGHT), Modifier.offset(x = off))
        val okPress = if (lastActive == KeyEvent.KEYCODE_DPAD_CENTER) glow else 0f
        Box(
            Modifier
                .size(diameter * innerFrac)
                .graphicsLayer { val j = okJelly.value; val p = 1f - 0.05f * okPress; scaleX = p * (1f + j); scaleY = p * (1f - j) }
                .bubble(CircleShape, okPress),
            contentAlignment = Alignment.Center,
        ) {
            BasicText("OK", style = label(16f, FontWeight.SemiBold, alpha = a(KeyEvent.KEYCODE_DPAD_CENTER) + 0.2f, spacing = 1.6f))
        }
    }
}

/** Play/Pause: jedno okruglo dugme; simbol pokazuje sta ce sledeci dodir uraditi. */
@Composable
private fun PlayPause(send: (String) -> Unit) {
    var playing by remember { mutableStateOf(false) }
    RemoteKey(
        CircleShape,
        onDown = {},
        onUp = {
            playing = !playing
            send("K ${if (playing) KeyEvent.KEYCODE_MEDIA_PLAY else KeyEvent.KEYCODE_MEDIA_PAUSE}")
        },
        modifier = Modifier.size(SIDE),
    ) {
        Glyph(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 28.dp, 0.92f)
    }
}

/**
 * Jacina: tanka vertikalna linija sa kruzicem, bez okvira. Prevlacenje salje nivo TV-u
 * (najvise ~25 puta u sekundi), dodir na zvucnik = mute.
 */
@Composable
private fun VolumeSlider(initial: Float, send: (String) -> Unit, modifier: Modifier) {
    val view = LocalView.current
    var level by remember { mutableFloatStateOf(initial) }
    var dragging by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var lastSent by remember { mutableLongStateOf(0L) }
    var lastStep by remember { mutableIntStateOf((initial * 15).toInt()) }
    LaunchedEffect(initial) { if (!dragging) level = initial }
    // Dok se vuce, kruzic raste sa jacinom; pusten se vrati na osnovnu velicinu oprugom (wobble).
    val thumbR by animateFloatAsState(
        if (dragging) 8f + 13f * level else 9f,
        if (dragging) spring(dampingRatio = 0.75f, stiffness = 900f) else spring(dampingRatio = 0.3f, stiffness = 260f),
        label = "thumb",
    )
    val jelly = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()
    fun wobble() = scope.launch {
        jelly.snapTo(0.2f)
        jelly.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 240f))
    }
    var trackH by remember { mutableFloatStateOf(1f) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(44.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    muted = !muted
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    send("K ${KeyEvent.KEYCODE_VOLUME_MUTE}")
                },
            contentAlignment = Alignment.Center,
        ) { Glyph(if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, 22.dp, 0.75f) }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 14.dp)
                .onSizeChanged { trackH = it.height.toFloat() }
                .pointerInput(Unit) {
                    fun update(y: Float) {
                        level = (1f - y / trackH).coerceIn(0f, 1f)
                        val step = (level * 15).toInt()
                        if (step != lastStep) { lastStep = step; view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                        val now = System.currentTimeMillis()
                        if (now - lastSent > 40) { lastSent = now; send("V ${(level * 1000).toInt()}") }
                    }
                    detectVerticalDragGestures(
                        onDragStart = { dragging = true; update(it.y) },
                        onDragEnd = { dragging = false; wobble(); send("V ${(level * 1000).toInt()}") },
                        onDragCancel = { dragging = false; wobble() },
                    ) { change, _ -> update(change.position.y) }
                }
                .pointerInput(Unit) {
                    detectTapGestures { level = (1f - it.y / trackH).coerceIn(0f, 1f); wobble(); send("V ${(level * 1000).toInt()}") }
                }
                .drawBehind {
                    val w = 3.dp.toPx()
                    val x = center.x
                    val y = size.height * (1f - level)
                    drawRoundRect(White.copy(alpha = 0.10f), Offset(x - w / 2, 0f), Size(w, size.height), CornerRadius(w))
                    drawRoundRect(White.copy(alpha = 0.78f), Offset(x - w / 2, y), Size(w, size.height - y), CornerRadius(w))
                    val tr = thumbR.dp.toPx()
                    val j = jelly.value
                    val rx = tr * (1f + j)
                    val ry = tr * (1f - j)
                    val sh = 3.dp.toPx()
                    drawOval(Color.Black.copy(alpha = 0.35f), Offset(x - rx - sh, y - ry - sh), Size(2 * (rx + sh), 2 * (ry + sh)))
                    drawOval(White.copy(alpha = 0.95f), Offset(x - rx, y - ry), Size(2 * rx, 2 * ry))
                },
        )
    }
}
