package com.maverick.remote

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Pretraga na TV-u (Maverick): klizac gore bira Filmovi/Serije (Bioskop → Pretraga)
 * ili Tube (samo YouTube). Upit se salje uzivo dok kucas; Pretrazi = fokus na rezultate na TV-u.
 */
@Composable
fun KeyboardScreen(tv: Tv, send: (String) -> Unit, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var tube by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    fun push() = send("S ${if (tube) "t" else "m"} $query")
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    // Uzivo, ali ne na svaki taster: kratka pauza spoji brzo kucanje u jednu poruku.
    LaunchedEffect(query, tube) {
        delay(if (query.isEmpty()) 0 else 120)
        push()
    }
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(70.dp)) {
            RemoteKey(CircleShape, onDown = {}, onUp = { keyboard?.hide(); onClose() }, modifier = Modifier.size(54.dp)) {
                Glyph(Icons.AutoMirrored.Filled.ArrowBack, 24.dp)
            }
            Spacer(Modifier.width(12.dp))
            ScopeSlider(tube, { tube = it }, Modifier.weight(1f).height(54.dp))
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .glass(RoundedCornerShape(36.dp))
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icons.Filled.Search, 24.dp, 0.7f)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        BasicText(if (tube) "Pretraži YouTube…" else "Film ili serija…", style = TextStyle(Color.White.copy(alpha = 0.38f), 20.sp))
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it.replace('\n', ' ') },
                        singleLine = true,
                        textStyle = TextStyle(Color.White, 20.sp, FontWeight.Medium),
                        cursorBrush = SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { push(); send("SG"); keyboard?.hide() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (query.isNotEmpty()) {
                    RemoteKey(CircleShape, onDown = {}, onUp = { query = "" }, modifier = Modifier.size(38.dp), strength = 0.6f) {
                        Glyph(Icons.Filled.Close, 18.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        RemoteKey(
            RoundedCornerShape(50),
            onDown = {},
            onUp = { push(); send("SG"); keyboard?.hide() },
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icons.Filled.Search, 22.dp); Spacer(Modifier.width(10.dp))
                BasicText("PRETRAŽI", style = TextStyle(Color.White, 16.sp, FontWeight.SemiBold, letterSpacing = 1.sp))
            }
        }
    }
}

/** Klizac sa dve opcije (kao tabovi u Bioskopu): stakleni kruzic klizi oprugom ispod izabrane. */
@Composable
private fun ScopeSlider(tube: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val density = LocalDensity.current
    var width by remember { mutableStateOf(0) }
    val pos by animateFloatAsState(if (tube) 1f else 0f, spring(dampingRatio = 0.72f, stiffness = 520f), label = "scope")
    Box(
        modifier
            .glass(RoundedCornerShape(50), strength = 0.75f)
            .onSizeChanged { width = it.width }
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    val t = o.x > size.width / 2f
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onChange(t)
                }
            },
    ) {
        val inset = with(density) { 5.dp.toPx() }
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.5f)
                .padding(5.dp)
                .graphicsLayer { translationX = (width / 2f - inset * 0f) * pos }
                .glass(RoundedCornerShape(50), 1f, strength = 1.2f),
        )
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BasicText("FILMOVI / SERIJE", style = TextStyle(Color.White.copy(alpha = 0.5f + 0.5f * (1f - pos)), 13.sp, FontWeight.SemiBold, letterSpacing = 0.8.sp))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BasicText("TUBE", style = TextStyle(Color.White.copy(alpha = 0.5f + 0.5f * pos), 13.sp, FontWeight.SemiBold, letterSpacing = 0.8.sp))
            }
        }
    }
}
