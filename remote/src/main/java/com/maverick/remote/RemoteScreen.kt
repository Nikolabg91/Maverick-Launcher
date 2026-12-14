package com.maverick.remote

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter

private val White = Color.White
private fun label(size: Float, weight: FontWeight = FontWeight.Medium, alpha: Float = 1f, spacing: Float = 0.6f) =
    TextStyle(color = White.copy(alpha = alpha), fontSize = size.sp, fontWeight = weight, letterSpacing = spacing.sp)

@Composable
fun Glyph(icon: ImageVector, size: Dp, alpha: Float = 1f, modifier: Modifier = Modifier) {
    Image(rememberVectorPainter(icon), null, colorFilter = ColorFilter.tint(White.copy(alpha = alpha)), modifier = modifier.size(size))
}

/** Dizajn je za 380x780 dp; na drugim ekranima se ceo daljinski proporcionalno skalira. */
private const val DESIGN_W = 380f
private const val DESIGN_H = 780f

@Composable
fun RemoteScreen(
    tv: Tv,
    link: Link,
    volume: Float,
    send: (String) -> Unit,
    onSearch: () -> Unit,
    onDisconnect: () -> Unit,
    onRescan: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth.value / DESIGN_W, maxHeight.value / DESIGN_H)
        Box(
            Modifier
                .requiredSize(DESIGN_W.dp, DESIGN_H.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale },
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp)) {
                Header(tv, link, onDisconnect, onRescan)
                Spacer(Modifier.height(16.dp))
                Hairline(Modifier.fillMaxWidth().height(1.dp))
                Row(Modifier.fillMaxWidth().height(470.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) { DPad(send) }
                        Hairline(Modifier.fillMaxWidth().height(1.dp).padding(end = 8.dp))
                        Spacer(Modifier.height(24.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Pill(Icons.Filled.Menu, "MENU", KeyEvent.KEYCODE_MENU, send, Modifier.width(122.dp))
                            SmallSquare(Icons.Filled.SkipPrevious, "PREVIOUS", KeyEvent.KEYCODE_MEDIA_PREVIOUS, send)
                            SmallSquare(Icons.Filled.SkipNext, "NEXT", KeyEvent.KEYCODE_MEDIA_NEXT, send)
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Pill(Icons.AutoMirrored.Filled.ArrowBack, "BACK", KeyEvent.KEYCODE_BACK, send, Modifier.width(122.dp))
                            Pill(Icons.Filled.Home, "HOME", KeyEvent.KEYCODE_HOME, send, Modifier.width(122.dp))
                        }
                    }
                    Hairline(Modifier.width(1.dp).fillMaxHeight(), vertical = true)
                    Box(Modifier.width(84.dp).fillMaxHeight().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                        VolumeSlider(volume, send)
                    }
                }
                Hairline(Modifier.fillMaxWidth().height(1.dp))
                Spacer(Modifier.height(30.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(Modifier.size(7.dp).glowDot(0.9f))
                    PlayPause(send)
                    Box(Modifier.size(6.dp).glowDot(0.35f))
                }
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(Modifier.size(6.dp).glowDot(0.35f))
                    SearchPill(onSearch)
                    Box(Modifier.size(7.dp).glowDot(0.9f))
                }
            }
        }
    }
}

@Composable
private fun Header(tv: Tv, link: Link, onDisconnect: () -> Unit, onRescan: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(0.25f, 1f, infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "p")
    Box(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            .glass(RoundedCornerShape(20.dp)),
    ) {
        Column(Modifier.align(Alignment.CenterStart).padding(start = 20.dp, end = 64.dp)) {
            BasicText((tv.wifi ?: "Wi-Fi").uppercase(), style = label(19f, FontWeight.Bold, spacing = 0.8f), maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Tacka stanja veze: puna = povezano, pulsira = povezivanje.
                val a = when (link) { Link.CONNECTED -> 0.95f; Link.CONNECTING -> pulse.value; else -> 0.25f }
                Box(Modifier.size(6.dp).background(White.copy(alpha = a), CircleShape))
                Spacer(Modifier.width(7.dp))
                BasicText(
                    if (link == Link.DENIED) "KOD JE ISTEKAO · SKENIRAJ PONOVO" else tv.name.uppercase(),
                    style = label(12f, alpha = 0.62f, spacing = 0.8f), maxLines = 1,
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(44.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null) { menu = true },
            contentAlignment = Alignment.Center,
        ) {
            Glyph(Icons.Filled.MoreVert, 24.dp, 0.9f)
            if (menu) {
                Popup(alignment = Alignment.TopEnd, offset = androidx.compose.ui.unit.IntOffset(0, 120), onDismissRequest = { menu = false }, properties = PopupProperties(focusable = true)) {
                    var shown by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { shown = true }
                    AnimatedVisibility(
                        shown,
                        enter = fadeIn(tween(140)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 900f), initialScale = 0.9f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f)),
                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.9f),
                    ) {
                        Column(
                            Modifier
                                .width(210.dp)
                                .background(Color(0xF0262B31), RoundedCornerShape(18.dp))
                                .glass(RoundedCornerShape(18.dp), strength = 0.6f)
                                .padding(vertical = 6.dp),
                        ) {
                            MenuItem("Skeniraj kod ponovo") { menu = false; onRescan() }
                            Hairline(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 14.dp))
                            MenuItem("Prekini vezu") { menu = false; onDisconnect() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
    ) { BasicText(text, style = label(15f)) }
}

@Composable
private fun DPad(send: (String) -> Unit) {
    val ring = 236.dp
    val btn = 78.dp
    Box(Modifier.size(ring + 30.dp), contentAlignment = Alignment.Center) {
        // Prsten: stakleni krug sa unutrasnjom ivicom i cetiri tacke izmedju strelica.
        Box(
            Modifier
                .size(ring)
                .glass(CircleShape, strength = 0.55f)
                .drawBehind {
                    val r = size.minDimension / 2
                    drawCircle(White.copy(alpha = 0.14f), radius = r * 0.56f, style = Stroke(1.dp.toPx()))
                    val d = r * 0.8f
                    for (k in 0 until 4) {
                        val a = Math.toRadians(45.0 + 90.0 * k)
                        val c = Offset(center.x + (d * Math.cos(a)).toFloat(), center.y + (d * Math.sin(a)).toFloat())
                        drawCircle(Brush.radialGradient(listOf(White.copy(alpha = 0.35f), Color.Transparent), center = c, radius = 9.dp.toPx()), 9.dp.toPx(), c)
                        drawCircle(White.copy(alpha = 0.85f), 2.6.dp.toPx(), c)
                    }
                },
        )
        val off = (ring - btn) / 2 + 12.dp
        ArrowKey(Icons.Filled.KeyboardArrowUp, "UP", KeyEvent.KEYCODE_DPAD_UP, send, Modifier.offset(y = -off))
        ArrowKey(Icons.Filled.KeyboardArrowDown, "DOWN", KeyEvent.KEYCODE_DPAD_DOWN, send, Modifier.offset(y = off), iconTop = false)
        ArrowKey(Icons.Filled.KeyboardArrowLeft, "LEFT", KeyEvent.KEYCODE_DPAD_LEFT, send, Modifier.offset(x = -off))
        ArrowKey(Icons.Filled.KeyboardArrowRight, "RIGHT", KeyEvent.KEYCODE_DPAD_RIGHT, send, Modifier.offset(x = off))
        RemoteKey(
            CircleShape,
            onDown = { send("D ${KeyEvent.KEYCODE_DPAD_CENTER}") },
            onRepeat = { send("R ${KeyEvent.KEYCODE_DPAD_CENTER}") },
            onUp = { send("U ${KeyEvent.KEYCODE_DPAD_CENTER}") },
            modifier = Modifier.size(btn + 6.dp),
        ) { BasicText("OK", style = label(21f, FontWeight.SemiBold)) }
    }
}

@Composable
private fun ArrowKey(icon: ImageVector, text: String, code: Int, send: (String) -> Unit, modifier: Modifier, iconTop: Boolean = true) {
    RemoteKey(
        CircleShape,
        onDown = { send("D $code") },
        onRepeat = { send("R $code") },
        onUp = { send("U $code") },
        modifier = modifier.size(78.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (iconTop) Glyph(icon, 30.dp)
            BasicText(text, style = label(12f, alpha = 0.85f))
            if (!iconTop) Glyph(icon, 30.dp)
        }
    }
}

@Composable
private fun Pill(icon: ImageVector, text: String, code: Int, send: (String) -> Unit, modifier: Modifier = Modifier) {
    RemoteKey(RoundedCornerShape(50), onDown = { send("D $code") }, onUp = { send("U $code") }, modifier = modifier.height(68.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(icon, 24.dp)
            Spacer(Modifier.width(10.dp))
            BasicText(text, style = label(17f))
        }
    }
}

@Composable
private fun SmallSquare(icon: ImageVector, text: String, code: Int, send: (String) -> Unit) {
    RemoteKey(RoundedCornerShape(20.dp), onDown = { send("D $code") }, onUp = { send("U $code") }, modifier = Modifier.size(56.dp, 68.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Glyph(icon, 24.dp)
            BasicText(text, style = label(7.5f, alpha = 0.8f, spacing = 0.3f))
        }
    }
}

@Composable
private fun PlayPause(send: (String) -> Unit) {
    Box(Modifier.size(210.dp, 72.dp).glass(RoundedCornerShape(50), strength = 0.7f)) {
        RemoteKey(
            RoundedCornerShape(50),
            onDown = { send("D ${KeyEvent.KEYCODE_MEDIA_PLAY}") },
            onUp = { send("U ${KeyEvent.KEYCODE_MEDIA_PLAY}") },
            modifier = Modifier.align(Alignment.CenterStart).padding(4.dp).size(140.dp, 64.dp),
            strength = 0.01f,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icons.Filled.PlayArrow, 28.dp)
                Spacer(Modifier.width(8.dp))
                BasicText("PLAY", style = label(18f))
            }
        }
        RemoteKey(
            CircleShape,
            onDown = { send("D ${KeyEvent.KEYCODE_MEDIA_PAUSE}") },
            onUp = { send("U ${KeyEvent.KEYCODE_MEDIA_PAUSE}") },
            modifier = Modifier.align(Alignment.CenterEnd).padding(5.dp).size(60.dp),
        ) { Glyph(Icons.Filled.Pause, 26.dp) }
    }
}

@Composable
private fun SearchPill(onSearch: () -> Unit) {
    RemoteKey(RoundedCornerShape(50), onDown = {}, onUp = onSearch, modifier = Modifier.size(210.dp, 72.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(Icons.Filled.Search, 26.dp)
            Spacer(Modifier.width(10.dp))
            BasicText("SEARCH", style = label(18f))
        }
    }
}

/**
 * Jacina: vertikalni stakleni klizac. Prevlacenje salje nivo TV-u (najvise ~25 puta u sekundi),
 * dodir na zvucnik = mute.
 */
@Composable
private fun VolumeSlider(initial: Float, send: (String) -> Unit) {
    val view = LocalView.current
    var level by remember { mutableFloatStateOf(initial) }
    var dragging by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var lastSent by remember { mutableLongStateOf(0L) }
    var lastStep by remember { mutableStateOf((initial * 15).toInt()) }
    LaunchedEffect(initial) { if (!dragging) level = initial }
    val thumbScale by animateFloatAsState(if (dragging) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "thumb")
    var trackH by remember { mutableFloatStateOf(1f) }
    Column(
        Modifier.fillMaxHeight().width(70.dp).glass(RoundedCornerShape(50), strength = 0.8f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .padding(top = 16.dp)
                .size(44.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    muted = !muted
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    send("K ${KeyEvent.KEYCODE_VOLUME_MUTE}")
                },
            contentAlignment = Alignment.Center,
        ) { Glyph(if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, 26.dp, 0.9f) }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 26.dp)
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
                        onDragEnd = { dragging = false; send("V ${(level * 1000).toInt()}") },
                        onDragCancel = { dragging = false },
                    ) { change, _ -> update(change.position.y) }
                }
                .pointerInput(Unit) {
                    detectTapGestures { level = (1f - it.y / trackH).coerceIn(0f, 1f); send("V ${(level * 1000).toInt()}") }
                }
                .drawBehind {
                    val w = 4.dp.toPx()
                    val x = center.x
                    drawRoundRect(White.copy(alpha = 0.12f), Offset(x - w / 2, 0f), Size(w, size.height), CornerRadius(w))
                    val y = size.height * (1f - level)
                    drawRoundRect(
                        Brush.verticalGradient(listOf(White.copy(alpha = 0.9f), White.copy(alpha = 0.5f)), startY = y, endY = size.height),
                        Offset(x - w / 2, y), Size(w, size.height - y), CornerRadius(w),
                    )
                },
        ) {
            val thumbH = 58.dp
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = (trackH * (1f - level)) - thumbH.toPx() / 2
                        scaleX = thumbScale; scaleY = thumbScale
                    }
                    .size(30.dp, thumbH)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFDCE0E4), Color(0xFF8F969C), Color(0xFFC9CED2))),
                        RoundedCornerShape(50),
                    )
                    .glass(RoundedCornerShape(50), strength = 0.5f),
            )
        }
    }
}
