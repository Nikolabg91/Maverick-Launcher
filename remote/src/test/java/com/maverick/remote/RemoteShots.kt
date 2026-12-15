package com.maverick.remote

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import org.junit.Rule
import org.junit.Test

class RemoteShots {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(screenWidth = 400, screenHeight = 820, xdpi = 160, ydpi = 160, density = Density.MEDIUM),
        maxPercentDifference = 1.0,
    )

    private fun shot(content: @androidx.compose.runtime.Composable () -> Unit) = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalInspectionMode provides true) { content() }
    }

    private val tv = Tv("10.0.0.20", 8642, "x", "Dnevna soba TV", "Kucna mreza")

    @Test
    fun remote() = shot {
        Box(Modifier.fillMaxSize().remoteBackground()) {
            RemoteScreen(tv, Link.CONNECTED, 0.45f, "sr", {}, {}, {}, {})
        }
    }

    @Test
    fun keyboard() = shot {
        Box(Modifier.fillMaxSize().remoteBackground()) { KeyboardScreen(tv, "sr", Results(), {}, {}, {}) }
    }

    @Test
    fun results() = shot {
        val items = listOf(
            TvResult("1", "Dina: Drugi deo", "2024 · Naučna fantastika", "Stremio", null),
            TvResult("2", "Dina", "2021 · Naučna fantastika", "Stremio", null),
            TvResult("3", "Peščana planeta", "1984 · Avantura", "Netflix", null),
            TvResult("4", "Dina: Proročanstvo", "2024 · Serija", "HBO Max", null),
            TvResult("5", "Pretraži „Dina“ na YouTube-u", "", "SmartTube", null),
        )
        Box(Modifier.fillMaxSize().remoteBackground()) {
            KeyboardScreen(tv, "sr", Results("Dina", false, items), {}, {}, {}, initialQuery = "Dina")
        }
    }

    @Test
    fun subSections() = shot {
        Box(Modifier.fillMaxSize().remoteBackground()) {
            androidx.compose.foundation.layout.Column {
                SectionBubbles(RStrings.SR, Sections.MAIN, {}, {})
                SectionBubbles(RStrings.SR, Sections.CINEMA, {}, {})
                SectionBubbles(RStrings.SR, Sections.MUSIC, {}, {})
                SectionBubbles(RStrings.EN, Sections.MUSIC, {}, {})
            }
        }
    }

    @Test
    fun remoteEnglish() = shot {
        Box(Modifier.fillMaxSize().remoteBackground()) {
            RemoteScreen(tv, Link.CONNECTED, 0.45f, "en", {}, {}, {}, {})
        }
    }
}
