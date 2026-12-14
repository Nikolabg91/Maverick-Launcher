package com.maverick.launcher.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/** Kad sadrzaj ekrana ponovo sme da ima fokus (npr. zatvoren dock), vrati fokus na [requester]. */
@Composable
fun RestoreFocus(requester: FocusRequester, enabled: Boolean, vararg keys: Any?) {
    LaunchedEffect(enabled, *keys) {
        if (enabled) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
    }
}
