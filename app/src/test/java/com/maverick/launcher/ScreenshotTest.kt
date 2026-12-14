package com.maverick.launcher

import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.Keyboard
import com.android.resources.Navigation
import com.android.resources.ScreenOrientation
import com.android.resources.ScreenRatio
import com.android.resources.ScreenSize
import com.android.resources.TouchScreen
import com.maverick.launcher.data.AppInfo
import com.maverick.launcher.data.BluetoothStatus
import com.maverick.launcher.data.DemoContentRepository
import com.maverick.launcher.data.MediaTab
import com.maverick.launcher.data.NetworkStatus
import com.maverick.launcher.data.Weather
import com.maverick.launcher.data.HomeApp
import com.maverick.launcher.data.Language
import com.maverick.launcher.data.LauncherSettings
import com.maverick.launcher.data.Profile
import com.maverick.launcher.data.GradientPreset
import com.maverick.launcher.ui.PinRequest
import com.maverick.launcher.ui.PinMode
import com.maverick.launcher.data.SystemState
import com.maverick.launcher.data.StockLauncher
import com.maverick.launcher.ui.i18n.LocalStrings
import com.maverick.launcher.ui.i18n.Strings
import android.content.ComponentName
import kotlinx.coroutines.runBlocking
import com.maverick.launcher.ui.LauncherActions
import com.maverick.launcher.ui.LauncherApp
import com.maverick.launcher.ui.LauncherUiState
import com.maverick.launcher.ui.Screen
import com.maverick.launcher.ui.theme.MaverickTheme
import org.junit.Rule
import org.junit.Test

/** Renderuje ekrane na JVM-u (bez emulatora). `./gradlew recordPaparazziDebug` -> app/src/test/snapshots/images */
class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            // 960x540 px po delu (ispod Paparazzi limita od 1000 px), 4 dela = 1920x1080.
            screenWidth = 960,
            screenHeight = 540,
            xdpi = 320,
            ydpi = 320,
            orientation = ScreenOrientation.LANDSCAPE,
            density = Density.XHIGH,
            ratio = ScreenRatio.LONG,
            size = ScreenSize.XLARGE,
            keyboard = Keyboard.NOKEY,
            touchScreen = TouchScreen.NOTOUCH,
            navigation = Navigation.DPAD,
            softButtons = false,
        ),
        theme = "android:Theme.DeviceDefault.NoActionBar",
        maxPercentDifference = 0.1,
    )

    private val demo = DemoContentRepository()

    private val apps by lazy {
        listOf(
        "YouTube" to 0xFFFF0033, "Netflix" to 0xFFE50914, "Stremio" to 0xFF7B5BF5,
        "Prime Video" to 0xFF1A98FF, "EON" to 0xFF00A0DF, "Spotify" to 0xFF1DB954,
        ).map { (name, color) -> fakeApp(name, color.toInt()) }
    }

    private val base by lazy {
        LauncherUiState(
        apps = apps,
        weather = Weather(temperature = 8, code = 3, city = ""),
        network = NetworkStatus.WIFI,
        bluetooth = BluetoothStatus.ON,
        settings = LauncherSettings(),
        profiles = listOf(Profile("a", "Profil"), Profile("b", "Deca")),
        activeProfileId = "a",
        )
    }

    @Test
    fun home() = shot(base)

    @Test
    fun homeDockOpen() = shot(base.copy(dockVisible = true))

    @Test
    fun media() = shot(base.copy(screen = Screen.MEDIA, mediaTab = MediaTab.MOVIES, mediaFeed = demo.feedNow(MediaTab.MOVIES)))

    @Test
    fun mediaSeries() = shot(base.copy(screen = Screen.MEDIA, mediaTab = MediaTab.SERIES, mediaFeed = demo.feedNow(MediaTab.SERIES)))

    @Test
    fun mediaYoutube() = shot(base.copy(screen = Screen.MEDIA, mediaTab = MediaTab.YOUTUBE, mediaFeed = demo.feedNow(MediaTab.YOUTUBE)))

    @Test
    fun search() = shot(base.copy(screen = Screen.SEARCH, searchQuery = "the", searchResults = demo.searchNow("the")))

    @Test
    fun music() = shot(base.copy(screen = Screen.MUSIC, musicFeed = demo.musicNow()))

    @Test
    fun settings() = shot(base.copy(screen = Screen.SETTINGS))

    @Test
    fun settingsGeneral() = shot(
        base.copy(
            screen = Screen.SET_GENERAL,
            system = SystemState(
                isDefaultLauncher = false,
                accessibilityEnabled = true,
                launchers = listOf(HomeApp("com.example.launcher", "Drugi launcher", ComponentName("a", "b"))),
                stockLaunchers = listOf(
                    StockLauncher("com.google.android.apps.tv.launcherx", "Google TV Home", true),
                    StockLauncher("com.google.android.tvlauncher", "Android TV Home", false),
                ),
                previousHomeLabel = "Drugi launcher",
                adbAvailable = true,
            ),
        ),
    )

    @Test
    fun settingsAppearance() = shot(base.copy(screen = Screen.SET_APPEARANCE))

    @Test
    fun settingsApps() = shot(base.copy(screen = Screen.SET_APPS, sources = runBlocking { demo.sources(emptyMap()) }))

    @Test
    fun homeNoProfile() = shot(base.copy(profiles = emptyList(), activeProfileId = "default", settings = LauncherSettings(gradient = GradientPreset.MIDNIGHT)))

    @Test
    fun settingsProfile() = shot(base.copy(screen = Screen.SET_PROFILE))

    @Test
    fun pinDialog() = shot(base.copy(screen = Screen.APPS, pinRequest = PinRequest(PinMode.UNLOCK)))

    @Test
    fun setupPrompt() = shot(base.copy(showSetupPrompt = true))

    @Test
    fun appPicker() = shot(base.copy(appPicker = com.maverick.launcher.ui.AppPickerRequest(com.maverick.launcher.ui.AppPickerKind.TV, true)))

    @Test
    fun settingsAppsLock() = shot(
        base.copy(
            screen = Screen.SET_APPS,
            device = com.maverick.launcher.data.DeviceState(pinHash = "x", lockedApps = setOf("netflix")),
            settings = LauncherSettings(tvApp = "eon"),
        ),
    )

    @Test
    fun homeSlider() = shot(base.copy(settings = LauncherSettings(homeLayout = com.maverick.launcher.data.HomeLayout.SLIDER)))

    
    
    
    @Test
    fun settingsSlideBar() = shot(base.copy(screen = Screen.SETTINGS, settings = LauncherSettings(homeLayout = com.maverick.launcher.data.HomeLayout.SLIDER)))

    @Test
    fun dockSlider() = shot(base.copy(dockVisible = true, settings = LauncherSettings(homeLayout = com.maverick.launcher.data.HomeLayout.SLIDER)))

    @Test
    fun dockSwirl() = shot(base.copy(dockVisible = true, settings = LauncherSettings(dock = com.maverick.launcher.data.DockSettings(animation = com.maverick.launcher.data.DockAnimation.SWIRL))), preview = 0.4f)

    @Test
    fun remoteQr() = shot(base.copy(showRemoteQr = true))

    @Test
    fun bubblesDroplet() = shot(base, preview = 0.42f)

    @Test
    fun homeBigBubble() = shot(base.copy(settings = LauncherSettings(homeLayout = com.maverick.launcher.data.HomeLayout.BLOB)))

    @Test
    fun musicSources() = shot(base.copy(apps = apps + listOf(fakeApp("Deezer", 0xFFA238FF.toInt()), fakeApp("YouTube Music", 0xFFFF0033.toInt())),
        musicSourcePicker = com.maverick.launcher.ui.MusicSourcePicker(listOf("spotify", "deezer", "youtube music"), setOf("spotify", "deezer"), true)))

    @Test
    fun homeEnglish() = shot(base, Language.EN)

    /**
     * Paparazzi svaku sliku smanji na najvise 1000 px, pa ekran 1920x1080 (960x540 dp)
     * renderujemo u 4 dela i spajamo ih skriptom tools/stitch_screenshots.py.
     */
    private fun shot(input: LauncherUiState, language: Language = Language.SR, preview: Float? = null) {
        // Javne slike: bez lokacije (grada) u gornjoj traci.
        val state = input.copy(settings = input.settings.copy(status = input.settings.status.copy(location = false)))
        for (row in 0..1) for (col in 0..1) {
            paparazzi.snapshot(name = "r${row}c$col") {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .wrapContentSize(Alignment.TopStart, unbounded = true),
                    ) {
                        Box(
                            Modifier
                                .offset(x = (-480 * col).dp, y = (-270 * row).dp)
                                .requiredSize(960.dp, 540.dp),
                        ) {
                            CompositionLocalProvider(LocalStrings provides Strings.of(language)) {
                                CompositionLocalProvider(com.maverick.launcher.ui.components.LocalAnimPreview provides preview) {
                                    MaverickTheme { LauncherApp(state = state, actions = LauncherActions()) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun fakeApp(name: String, color: Int): AppInfo {
        val bmp = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawCircle(72f, 72f, 72f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        canvas.drawText(
            name.take(1),
            72f,
            92f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = android.graphics.Color.WHITE
                textSize = 60f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            },
        )
        val image = bmp.asImageBitmap()
        return AppInfo(name.lowercase(), name, image, image, Intent())
    }
}

