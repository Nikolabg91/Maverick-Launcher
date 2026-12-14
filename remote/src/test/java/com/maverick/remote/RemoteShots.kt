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

    private val tv = Tv("10.0.0.20", 8642, "x", "Dnevna soba TV", "Kucna mreza")

    @Test
    fun remote() = paparazzi.snapshot {
        Box(Modifier.fillMaxSize().remoteBackground()) {
            RemoteScreen(tv, Link.CONNECTED, 0.45f, {}, {}, {}, {})
        }
    }

    @Test
    fun keyboard() = paparazzi.snapshot {
        Box(Modifier.fillMaxSize().remoteBackground()) { KeyboardScreen(tv, {}, {}) }
    }
}
