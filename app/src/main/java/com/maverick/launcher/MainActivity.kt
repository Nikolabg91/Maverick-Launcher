package com.maverick.launcher

import android.Manifest
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maverick.launcher.data.AppInfo
import com.maverick.launcher.data.ContentItem
import com.maverick.launcher.data.HomeApp
import com.maverick.launcher.data.Provider
import com.maverick.launcher.data.Providers
import com.maverick.launcher.data.TvProviderSource
import com.maverick.launcher.data.YOUTUBE_SEARCH_ID
import com.maverick.launcher.ui.LauncherActions
import com.maverick.launcher.ui.LauncherApp
import com.maverick.launcher.ui.LauncherUiState
import com.maverick.launcher.ui.i18n.LocalStrings
import com.maverick.launcher.ui.i18n.Strings
import com.maverick.launcher.ui.theme.MaverickTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val permissionRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onResume()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Launcher je pocetni ekran: Back zatvara dock / ide nivo gore, ali nikad ne izlazi.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = viewModel.onBack()
        })

        // Pretraga sa telefona: ako je launcher u pozadini, prvo Home (dovede ga napred), pa pretraga.
        lifecycleScope.launch {
            com.maverick.launcher.remote.RemoteServer.searches.collect { req ->
                if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) viewModel.remoteSearch(req)
                else {
                    if (pendingSearch == null) com.maverick.launcher.remote.RemoteServer.pressHome()
                    pendingSearch = req
                }
            }
        }

        setContent {
            val vm = viewModel
            val settings by vm.settings.collectAsStateWithLifecycle()
            val screen by vm.screen.collectAsStateWithLifecycle()
            val dockVisible by vm.dockVisible.collectAsStateWithLifecycle()
            val apps by vm.apps.collectAsStateWithLifecycle()
            val weather by vm.weather.collectAsStateWithLifecycle()
            val network by vm.network.collectAsStateWithLifecycle()
            val bluetooth by vm.bluetooth.collectAsStateWithLifecycle()
            val mediaTab by vm.mediaTab.collectAsStateWithLifecycle()
            val mediaFeed by vm.mediaFeed.collectAsStateWithLifecycle()
            val musicFeed by vm.musicFeed.collectAsStateWithLifecycle()
            val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
            val searchResults by vm.searchResults.collectAsStateWithLifecycle()
            val sources by vm.sources.collectAsStateWithLifecycle()
            val iconPacks by vm.iconPacks.collectAsStateWithLifecycle()
            val system by vm.system.collectAsStateWithLifecycle()
            val battery by vm.battery.collectAsStateWithLifecycle()
            val profiles by vm.profiles.collectAsStateWithLifecycle()
            val activeProfileId by vm.activeProfileId.collectAsStateWithLifecycle()
            val device by vm.device.collectAsStateWithLifecycle()
            val pinRequest by vm.pinRequest.collectAsStateWithLifecycle()
            val iconPicker by vm.iconPicker.collectAsStateWithLifecycle()
            val appPicker by vm.appPicker.collectAsStateWithLifecycle()
            val musicSourcePicker by vm.musicSourcePicker.collectAsStateWithLifecycle()
            val searching by vm.searching.collectAsStateWithLifecycle()
            val searchGo by vm.searchGo.collectAsStateWithLifecycle()
            val systemAction by vm.systemAction.collectAsStateWithLifecycle()
            val strings = Strings.of(settings.language)

            val actions = remember(strings) {
                LauncherActions(
                    openScreen = vm::openScreen,
                    openDock = vm::openDock,
                    launchApp = ::launch,
                    launchPackage = ::launchProvider,
                    openSystemSettings = { start(Intent(Settings.ACTION_SETTINGS)) },
                    selectMediaTab = vm::selectMediaTab,
                    openContent = ::openContent,
                    search = vm::search,
                    updateSettings = vm::updateSettings,
                    chooseDefaultLauncher = { vm.makeDefault(strings.done, ::chooseDefaultLauncher) },
                    openAccessibilitySettings = { start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    openHomeApp = ::openHomeApp,
                    requestTvPermission = { permissionRequest.launch(arrayOf(TvProviderSource.PERMISSION)) },
                    requestImagePermission = {
                        permissionRequest.launch(
                            arrayOf(
                                if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
                                else Manifest.permission.READ_EXTERNAL_STORAGE,
                            ),
                        )
                    },
                    closeDock = vm::closeDock,
                    appInfo = { pkg ->
                        vm.closeDock()
                        start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                    },
                    moveDockApp = vm::moveDockApp,
                    removeFromDock = vm::removeFromDock,
                    openIconPicker = { pkg -> vm.openIconPicker(pkg, strings.iconOriginal, strings.iconBanner) },
                    setCustomIcon = vm::setCustomIcon,
                    closeIconPicker = vm::closeIconPicker,
                    addProfile = vm::addProfile,
                    editProfile = vm::editProfile,
                    switchProfile = vm::switchProfile,
                    deleteProfile = vm::deleteProfile,
                    submitPin = { code -> vm.submitPin(code, strings.pinWrong, strings.pinMismatch) },
                    cancelPin = vm::cancelPin,
                    setPin = vm::setPin,
                    removePin = vm::removePin,
                    toggleLockedApp = vm::toggleLockedApp,
                    autoSetup = { vm.autoSetup(strings.setupDone) },
                    dismissSetup = vm::dismissSetup,
                    openTv = { vm.openTv(::launch) },
                    openMusic = { vm.openMusic(::launch) },
                    pickApp = vm::pickApp,
                    chooseApp = { kind, pkg -> vm.chooseApp(kind, pkg, ::launch) },
                    closeAppPicker = vm::closeAppPicker,
                    pickMusicSources = { vm.pickMusicSources() },
                    toggleMusicSource = vm::toggleMusicSource,
                    confirmMusicSources = { vm.confirmMusicSources(::launch) },
                    closeMusicSources = vm::closeMusicSources,
                    checkAdb = { vm.checkAdb(strings.adbOk) },
                    setStockLauncher = { enabled -> vm.setStockLauncher(enabled, strings.done) },
                    revertLauncher = { vm.revertLauncher(strings.done, ::openPreviousHome) },
                    optimize = {
                        vm.closeDock()
                        toast(strings.optimizing)
                        lifecycleScope.launch {
                            val r = vm.optimize()
                            toast(if (r.usedAdb) strings.optimizeDone(r.stoppedApps, r.freedMb) else strings.optimizeNoAdb(r.freedMb))
                        }
                    },
                )
            }
            CompositionLocalProvider(LocalStrings provides strings) {
                MaverickTheme {
                    LauncherApp(
                        state = LauncherUiState(
                            screen = screen,
                            dockVisible = dockVisible,
                            settings = settings,
                            apps = apps,
                            weather = weather,
                            network = network,
                            bluetooth = bluetooth,
                            mediaTab = mediaTab,
                            mediaFeed = mediaFeed,
                            musicFeed = musicFeed,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            sources = sources,
                            iconPacks = iconPacks,
                            system = system,
                            battery = battery,
                            profiles = profiles,
                            activeProfileId = activeProfileId,
                            device = device,
                            pinRequest = pinRequest,
                            iconPicker = iconPicker,
                            appPicker = appPicker,
                            musicSourcePicker = musicSourcePicker,
                            searching = searching,
                            searchGo = searchGo,
                            showSetupPrompt = !device.setupPromptShown,
                            systemAction = systemAction,
                        ),
                        actions = actions,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            // Isti trik kao AOSP Launcher3: ako smo vec imali fokus i nismo "dovuceni napred",
            // korisnik je pritisnuo Home dok je launcher vec bio na ekranu.
            // Pouzdanije: ako je launcher bio zaustavljen (druga aplikacija preko njega), Home samo vraca
            // na pocetni ekran. Traka se otvara samo kad je launcher vec bio vidljiv i u fokusu.
            val broughtToFront = intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT != 0
            val sinceResume = android.os.SystemClock.uptimeMillis() - resumedAt
            viewModel.onHomePressed(alreadyOnHome = !stopped && hasWindowFocus() && !broughtToFront && sinceResume > 700)
        }
    }

    private var pendingSearch: com.maverick.launcher.remote.RemoteSearch? = null

    /** true dok je launcher sakriven iza druge aplikacije (onStop -> onStart). */
    private var stopped = false
    private var resumedAt = 0L

    override fun onStart() {
        super.onStart()
        stopped = false
    }

    override fun onStop() {
        super.onStop()
        stopped = true
    }

    override fun onResume() {
        super.onResume()
        resumedAt = android.os.SystemClock.uptimeMillis()
        viewModel.onResume()
        // Pretraga sa telefona koja je stigla dok je bila otvorena druga aplikacija.
        pendingSearch?.let { viewModel.remoteSearch(it); pendingSearch = null }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        when (event.keyCode) {
            // MENU na daljinskom otvara/zatvara dock.
            KeyEvent.KEYCODE_MENU -> {
                if (event.action == KeyEvent.ACTION_UP) viewModel.toggleDock()
                return true
            }
            // Esc (tastatura) radi kao Back: zatvara dock / ide nivo gore.
            KeyEvent.KEYCODE_ESCAPE -> {
                if (event.action == KeyEvent.ACTION_UP) onBackPressedDispatcher.onBackPressed()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun launch(app: AppInfo) {
        viewModel.closeDock()
        viewModel.launchGuarded(app.packageName) { start(app.launchIntent) }
    }

    /**
     * Pusta naslov: 1) deep link koji je dala aplikacija (Watch Next / kanal / Stremio),
     * 2) otvara aplikaciju izabranog izvora, 3) bilo koju aplikaciju na kojoj je dostupno.
     */
    private fun openContent(item: ContentItem, source: Provider?) {
        val pkg = item.launchPackage ?: (source ?: item.source)?.packageNames?.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null || packageManager.getLeanbackLaunchIntentForPackage(it) != null }
        viewModel.launchGuarded(pkg) { openContentNow(item, source) }
    }

    private fun openContentNow(item: ContentItem, source: Provider?) {
        // YouTube video, a korisnik je izabrao drugu aplikaciju za YouTube -> otvori isti video u njoj.
        val ytApp = viewModel.settings.value.youtubeApp
        if (ytApp != null && item.origin == Providers.YOUTUBE && item.launchPackage != ytApp) {
            val videoId = YT_ID.find(item.launchUri.orEmpty())?.groupValues?.get(1)
            val url = if (videoId != null) "https://www.youtube.com/watch?v=$videoId"
            else item.launchUri?.takeIf { it.startsWith("https://www.youtube.com/") }
            if (url != null && tryStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(ytApp))) return
        }
        val target = source ?: item.source
        if (item.id == YOUTUBE_SEARCH_ID || target == null || target == item.source) {
            item.launchUri?.let { uri ->
                val intent = runCatching {
                    if (uri.startsWith("intent:")) Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
                    else Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                }.getOrNull()
                if (intent != null) {
                    item.launchPackage?.let { intent.setPackage(it) }
                    if (tryStart(intent)) return
                }
            }
        }
        for (provider in listOfNotNull(target) + item.availableOn + listOfNotNull(item.origin.takeIf { it != Providers.CINEMA })) {
            if (launchProviderIfInstalled(provider)) return
        }
        toast("${target?.name ?: item.origin.name} nije instaliran na ovom uređaju")
    }

    private fun launchProvider(provider: Provider) {
        val pkg = provider.packageNames.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null || packageManager.getLeanbackLaunchIntentForPackage(it) != null }
        viewModel.launchGuarded(pkg) { launchProviderNow(provider) }
    }

    private fun launchProviderNow(provider: Provider) {
        if (!launchProviderIfInstalled(provider)) toast("${provider.name} nije instaliran na ovom uređaju")
    }

    private fun launchProviderIfInstalled(provider: Provider): Boolean {
        for (pkg in provider.packageNames) {
            val intent = packageManager.getLeanbackLaunchIntentForPackage(pkg)
                ?: packageManager.getLaunchIntentForPackage(pkg)
                ?: continue
            if (tryStart(intent)) return true
        }
        return false
    }

    /** Izbor podrazumevanog launchera: Android 10+ preko RoleManager-a, inace sistemska podesavanja. */
    private fun chooseDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                if (tryStart(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))) return
            }
        }
        if (tryStart(Intent(Settings.ACTION_HOME_SETTINGS))) return
        start(Intent(Settings.ACTION_SETTINGS))
    }

    /** Posle vracanja: otvori prethodni launcher; ako se ne zna (ili nema ADB-a) -> sistemski izbor launchera. */
    private fun openPreviousHome(pkg: String?) = runOnUiThread {
        val target = pkg?.let { p ->
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(p)
                .takeIf { packageManager.resolveActivity(it, 0) != null }
        }
        if (target != null && tryStart(target)) return@runOnUiThread
        if (!tryStart(Intent(Settings.ACTION_HOME_SETTINGS))) chooseDefaultLauncher()
    }

    private fun openHomeApp(home: HomeApp) {
        start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home.component))
    }

    private fun start(intent: Intent) {
        if (!tryStart(intent)) toast("Nije podržano na ovom uređaju")
    }

    private fun tryStart(intent: Intent): Boolean = try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

/** Id YouTube videa iz deep linka (watch?v=, youtu.be/, video_id=...). */
private val YT_ID = Regex("(?:[?&]v=|youtu\\.be/|/watch/|/embed/|video_?id=)([A-Za-z0-9_-]{11})")
