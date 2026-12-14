package com.maverick.remote

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tastatura: sve sto se kuca odmah se salje na TV (u polje koje je tamo u fokusu).
 * Brisanje salje DEL, "Enter" salje ENTER (npr. pokrece pretragu).
 */
@Composable
fun KeyboardScreen(tv: Tv, send: (String) -> Unit, onClose: () -> Unit) {
    var value by remember { mutableStateOf(TextFieldValue("")) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    fun update(next: TextFieldValue) {
        val old = value.text
        val new = next.text
        // Razlika: obrisi ono sto se promenilo pa dokucaj ostatak.
        val common = old.commonPrefixWith(new).length
        repeat(old.length - common) { send("K ${KeyEvent.KEYCODE_DEL}") }
        if (new.length > common) send("T " + new.substring(common).replace('\n', ' '))
        value = next
    }
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(84.dp)) {
            RemoteKey(CircleShape, onDown = {}, onUp = { keyboard?.hide(); onClose() }, modifier = Modifier.size(52.dp)) {
                Glyph(Icons.AutoMirrored.Filled.ArrowBack, 24.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                BasicText("TASTATURA", style = TextStyle(Color.White, 19.sp, FontWeight.Bold, letterSpacing = 0.8.sp))
                BasicText(tv.name.uppercase(), style = TextStyle(Color.White.copy(alpha = 0.6f), 12.sp, letterSpacing = 0.8.sp), maxLines = 1)
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .glass(RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.text.isEmpty()) {
                BasicText("Kucaj ovde…", style = TextStyle(Color.White.copy(alpha = 0.38f), 22.sp))
            }
            BasicTextField(
                value = value,
                onValueChange = ::update,
                singleLine = true,
                textStyle = TextStyle(Color.White, 22.sp, FontWeight.Medium),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onAny = { send("K ${KeyEvent.KEYCODE_ENTER}") }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            RemoteKey(RoundedCornerShape(50), onDown = {}, onUp = {
                repeat(value.text.length) { send("K ${KeyEvent.KEYCODE_DEL}") }
                value = TextFieldValue("")
            }, modifier = Modifier.weight(1f).height(60.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Icons.Filled.Close, 20.dp); Spacer(Modifier.width(8.dp))
                    BasicText("OBRIŠI", style = TextStyle(Color.White, 15.sp, FontWeight.Medium, letterSpacing = 0.8.sp))
                }
            }
            RemoteKey(RoundedCornerShape(50), onDown = { send("D ${KeyEvent.KEYCODE_DEL}") }, onRepeat = {
                send("R ${KeyEvent.KEYCODE_DEL}")
                if (value.text.isNotEmpty()) value = TextFieldValue(value.text.dropLast(1), TextRange(value.text.length - 1))
            }, onUp = {
                send("U ${KeyEvent.KEYCODE_DEL}")
                if (value.text.isNotEmpty()) value = TextFieldValue(value.text.dropLast(1), TextRange(value.text.length - 1))
            }, modifier = Modifier.size(76.dp, 60.dp)) { Glyph(Icons.Filled.Backspace, 22.dp) }
            RemoteKey(RoundedCornerShape(50), onDown = {}, onUp = { send("K ${KeyEvent.KEYCODE_ENTER}") }, modifier = Modifier.weight(1f).height(60.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Icons.AutoMirrored.Filled.KeyboardReturn, 20.dp); Spacer(Modifier.width(8.dp))
                    BasicText("ENTER", style = TextStyle(Color.White, 15.sp, FontWeight.Medium, letterSpacing = 0.8.sp))
                }
            }
        }
    }
}
