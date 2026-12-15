package com.maverick.remote

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Koji red mehurica je prikazan: glavne sekcije ili podsekcije Bioskopa / Muzike. */
enum class Sections { MAIN, CINEMA, MUSIC }

/**
 * Sekcije launchera kao mehurici. BIOSKOP / MUZIKA otvore sekciju na TV-u i red se
 * pretvori u njene podsekcije (Filmovi/Serije/Tube, Istorija/Plejliste/Zanrovi); taster Nazad / Pocetna vraca glavni red.
 * Novi mehurici se naduvaju jedan za drugim, dodir ih zatrese (wobble).
 */
@Composable
fun SectionBubbles(s: RStrings, mode: Sections, onMode: (Sections) -> Unit, send: (String) -> Unit) {
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            fadeIn(tween(60)) togetherWith (fadeOut(tween(140)) + scaleOut(tween(160), targetScale = 0.8f)) using SizeTransform(clip = false)
        },
        modifier = Modifier.fillMaxWidth().height(100.dp),
        label = "sections",
    ) { m ->
        var selected by remember { mutableStateOf<String?>(null) }
        Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            if (m == Sections.MAIN) {
                Bubble(96.dp, 0, false, { send("O tv") }) { BubbleLabel(s.tv) }
                Bubble(96.dp, 1, false, { send("O cinema"); onMode(Sections.CINEMA) }) { BubbleLabel(s.cinema) }
                Bubble(96.dp, 2, false, { send("O music"); onMode(Sections.MUSIC) }) { BubbleLabel(s.music) }
            } else {
                val subs = if (m == Sections.CINEMA) listOf("movies" to s.movies, "series" to s.series, "tube" to s.tube)
                else listOf("recent" to s.recent, "playlists" to s.playlists, "genres" to s.genres)
                subs.forEachIndexed { i, (key, text) ->
                    Bubble(92.dp, i, selected == key, { selected = key; send("O $key") }) { BubbleLabel(text, small = true) }
                }
            }
        }
    }
}

@Composable
private fun BubbleLabel(text: String, small: Boolean = false) {
    BasicText(text, style = label(if (small) 10.5f else 11.5f, alpha = 0.9f, spacing = if (small) 1.2f else 1.6f), maxLines = 1)
}

/**
 * Stakleni mehur: pri pojavi se naduva (opruga sa prebacajem, redom po [index]),
 * dodir ga zatrese kao zele (~1 s) i posalje komandu.
 */
@Composable
private fun Bubble(size: Dp, index: Int, selected: Boolean, onTap: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val view = LocalView.current
    val inspection = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val tap by rememberUpdatedState(onTap)
    val appear = remember { Animatable(if (inspection) 1f else 0f) }
    val jelly = remember { Animatable(0f) }
    var down by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (down) 0.93f else 1f, spring(dampingRatio = 0.5f, stiffness = if (down) 2200f else 600f), label = "bubblePress")
    val sel by animateFloatAsState(if (selected) 1f else 0f, tween(220), label = "bubbleSel")
    LaunchedEffect(Unit) {
        if (inspection) return@LaunchedEffect
        delay(index * 65L)
        appear.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 320f))
    }
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                val a = appear.value
                val j = jelly.value
                scaleX = a * press * (1f + j)
                scaleY = a * press * (1f - j)
                alpha = a.coerceIn(0f, 1f)
            }
            .bubble(CircleShape, sel)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        down = true
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        tryAwaitRelease()
                        down = false
                    },
                    onTap = {
                        scope.launch { jelly.wobble() }
                        tap()
                    },
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
