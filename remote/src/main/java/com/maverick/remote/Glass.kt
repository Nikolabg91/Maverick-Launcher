package com.maverick.remote

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Pozadina: tamni gradijent sa mekim, bojama jedva obojenim mrljama (kao na mockup-u). */
fun Modifier.remoteBackground(): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF283037), Color(0xFF1B2025), Color(0xFF161A1E))))
    drawCircle(
        Brush.radialGradient(listOf(Color(0x334A6670), Color.Transparent), center = Offset(size.width * 0.85f, size.height * 0.12f), radius = size.width * 0.9f),
        radius = size.width * 0.9f, center = Offset(size.width * 0.85f, size.height * 0.12f),
    )
    drawCircle(
        Brush.radialGradient(listOf(Color(0x30705A55), Color.Transparent), center = Offset(size.width * 0.1f, size.height * 0.82f), radius = size.width),
        radius = size.width, center = Offset(size.width * 0.1f, size.height * 0.82f),
    )
    drawCircle(
        Brush.radialGradient(listOf(Color(0x22806A70), Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.6f), radius = size.width * 0.6f),
        radius = size.width * 0.6f, center = Offset(size.width * 0.95f, size.height * 0.6f),
    )
}

/** Matirano staklo: providno telo, svetlija ivica gore-levo, tamnija dole-desno. */
fun Modifier.glass(shape: Shape, pressed: Float = 0f, strength: Float = 1f): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (0.16f + 0.14f * pressed) * strength),
                Color.White.copy(alpha = (0.06f + 0.10f * pressed) * strength),
            ),
        ),
        shape,
    )
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f + 0.3f * pressed),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.22f + 0.2f * pressed),
            ),
        ),
        shape,
    )

/**
 * Taster daljinskog: na dodir odmah salje "dole" (D), kratko zavibrira i blago se utisne;
 * drzanje salje ponavljanja (R) kao pravi daljinski, pustanje salje "gore" (U).
 */
@Composable
fun RemoteKey(
    shape: Shape,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
    onRepeat: (() -> Unit)? = null,
    strength: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val down0 = androidx.compose.runtime.rememberUpdatedState(onDown)
    val up0 = androidx.compose.runtime.rememberUpdatedState(onUp)
    val rep0 = androidx.compose.runtime.rememberUpdatedState(onRepeat)
    var down by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (down) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = if (down) 2200f else 500f), label = "press")
    Box(
        modifier = modifier
            .graphicsLayer {
                val s = 1f - 0.07f * press
                scaleX = s; scaleY = s
            }
            .glass(shape, press, strength)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    down = true
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    down0.value()
                    var repeater: Job? = null
                    if (rep0.value != null) repeater = scope.launch {
                        delay(420)
                        while (true) { rep0.value?.invoke(); delay(75) }
                    }
                    waitForUpOrCancellation()
                    repeater?.cancel()
                    down = false
                    up0.value()
                }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Tanka linija koja deli sekcije. */
@Composable
fun Hairline(modifier: Modifier = Modifier, vertical: Boolean = false, thickness: Dp = 1.dp) {
    Box(
        modifier.then(
            if (vertical) Modifier.drawBehind {
                drawLine(Color.White.copy(alpha = 0.14f), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), thickness.toPx())
            } else Modifier.drawBehind {
                drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), thickness.toPx())
            },
        ),
    )
}

/** Mala svetla tacka (dekoracija sa mockup-a). */
fun Modifier.glowDot(alpha: Float = 0.9f): Modifier = drawBehind {
    val r = size.minDimension / 2
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = alpha * 0.45f), Color.Transparent), radius = r * 3f, center = center), radius = r * 3f)
    drawCircle(Color.White.copy(alpha = alpha), radius = r)
}
