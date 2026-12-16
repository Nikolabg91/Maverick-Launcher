@file:OptIn(kotlinx.coroutines.FlowPreview::class)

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
import kotlinx.coroutines.flow.debounce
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
import com.maverick.launcher.data.MUSIC_SEARCH_PREFIX
import com.maverick.launcher.data.RadioPlayer
import com.maverick.launcher.data.isRadio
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

    /** Tekstovi za odgovor na zahtev za ulogu HOME (jezik u trenutku pritiska). */
    private var homeRoleTexts: Pair<String, com.maverick.launcher.ui.i18n.SetupStrings>? = null
    private val homeRoleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        homeRoleTexts?.let { (ok, msg) -> viewModel.onHomeRoleResult(ok, msg) }
    }

    /**
     * Sistemski zahtev za ulogu HOME. Mora "for result": bez pozivaoca se prozor odmah sam zatvori
     * (zato ranije dugme nije radilo nista). true = prozor je otvoren.
     */
    private fun requestHomeRole(ok: String, msg: com.maverick.launcher.ui.i18n.SetupStrings): Boolean {
        homeRoleTexts = ok to msg
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                if (runCatching { homeRoleRequest.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME)) }.isSuccess) return true
            }
        }
        return runCatching { homeRoleRequest.launch(Intent(Settings.ACTION_HOME_SETTINGS)) }.isSuccess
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
        // Ostale komande sa telefona (TV / Bioskop / Muzika, pusti rezultat pretrage).
        lifecycleScope.launch {
            com.maverick.launcher.remote.RemoteServer.actions.collect { a ->
                if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) runRemote(a)
                else {
                    if (pendingSearch == null && pendingAction == null) com.maverick.launcher.remote.RemoteServer.pressHome()
                    pendingAction = a
                }
            }
        }
        // Telefon prati jezik launchera i rezultate pretrage.
        lifecycleScope.launch {
            viewModel.settings.collect { com.maverick.launcher.remote.RemoteServer.setLanguage(if (it.language == com.maverick.launcher.data.Language.SR) "sr" else "en") }
        }
        lifecycleScope.launch {
            kotlinx.coroutines.flow.combine(viewModel.searchQuery, viewModel.searchResults, viewModel.searching) { q, r, busy -> Triple(q, r, busy) }
                .debounce(150)
                .collect { (q, results, busy) -> com.maverick.launcher.remote.RemoteServer.publishResults(remoteResultsJson(q, results, busy)) }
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
            val musicJump by vm.musicJump.collectAsStateWithLifecycle()
            val systemAction by vm.systemAction.collectAsStateWithLifecycle()
            val audio by vm.audio.collectAsStateWithLifecycle()
            val update by vm.update.collectAsStateWithLifecycle()
            val debugLog by com.maverick.launcher.data.DebugLog.state.collectAsStateWithLifecycle()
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
                    chooseDefaultLauncher = { vm.makeDefault(strings.done, strings.setup) { requestHomeRole(strings.done, strings.setup) } },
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
                    disableOtherLauncherServices = { vm.disableOtherLauncherServices(strings.done, strings.setup) },
                    refreshAudio = vm::refreshAudio,
                    checkUpdate = { vm.checkUpdate(manual = true) },
                    installUpdate = vm::installUpdate,
                    skipUpdate = vm::skipUpdate,
                    dismissHomeSetup = vm::dismissHomeSetup,
                    setAudioOutput = { vm.setAudioOutput(it, strings.done) },
                    setAudioMixer = { vm.setAudioMixer(it, strings.done) },
                    changeVolume = vm::changeVolume,
                    testSound = vm::testSound,
                    setDebugLog = com.maverick.launcher.data.DebugLog::setEnabled,
                    showLogOnPhone = { vm.showLogOnPhone(strings.dbg) },
                    saveLog = { vm.saveLog(strings.dbg) },
                    clearLog = { vm.clearLog(strings.dbg) },
                    openTv = { vm.openTv(::launch) },
                    openMusic = { vm.openMusic(::launch) },
                    pickApp = vm::pickApp,
                    chooseApp = { kind, pkg -> vm.chooseApp(kind, pkg, ::launch) },
                    closeAppPicker = vm::closeAppPicker,
                    pickMusicSources = { vm.pickMusicSources() },
                    toggleMusicSource = vm::toggleMusicSource,
                    confirmMusicSources = { vm.confirmMusicSources(::launch) },
                    closeMusicSources = vm::closeMusicSources,
                    checkAdb = { vm.checkAdb(strings.adbOk, strings.setup) },
                    setStockLauncher = { enabled -> vm.setStockLauncher(enabled, strings.done, strings.setup) },
                    revertLauncher = { vm.revertLauncher(strings.done, ::openPreviousHome) },
                    optimize = ::optimizeNow,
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
                            musicJump = musicJump,
                            systemAction = systemAction,
                            audio = audio,
                            update = update,
                            debugLog = debugLog,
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
            val already = !stopped && hasWindowFocus() && !broughtToFront && sinceResume > 700
            com.maverick.launcher.data.DebugLog.log("home", "Home intent (launcher already on screen: $already)")
            viewModel.onHomePressed(alreadyOnHome = already)
        }
    }

    private var pendingSearch: com.maverick.launcher.remote.RemoteSearch? = null
    private var pendingAction: com.maverick.launcher.remote.RemoteAction? = null

    /** Optimizacija (dock / telefon): poruka na TV-u pre i posle. */
    private fun optimizeNow() {
        val strings = Strings.of(viewModel.settings.value.language)
        viewModel.closeDock()
        toast(strings.optimizing)
        lifecycleScope.launch {
            val r = viewModel.optimize()
            toast(if (r.usedAdb) strings.optimizeDone(r.stoppedApps, r.freedMb) else strings.optimizeNoAdb(r.freedMb))
        }
    }

    private fun runRemote(a: com.maverick.launcher.remote.RemoteAction) {
        when (a) {
            is com.maverick.launcher.remote.RemoteAction.Open -> when (a.section) {
                "tv" -> { viewModel.closeDock(); viewModel.openTv(::launch) }
                "cinema" -> viewModel.openScreen(com.maverick.launcher.ui.Screen.MEDIA)
                "music" -> { viewModel.closeDock(); viewModel.openMusic(::launch) }
                "movies" -> viewModel.remoteMediaTab(com.maverick.launcher.data.MediaTab.MOVIES)
                "series" -> viewModel.remoteMediaTab(com.maverick.launcher.data.MediaTab.SERIES)
                "tube" -> viewModel.remoteMediaTab(com.maverick.launcher.data.MediaTab.YOUTUBE)
                "recent", "playlists", "genres" -> viewModel.remoteMusicJump(a.section)
                "optimize" -> optimizeNow()
            }
            is com.maverick.launcher.remote.RemoteAction.OpenResult -> {
                val r = viewModel.searchResults.value.firstOrNull { "${it.item.id}-${it.source.id}" == a.key } ?: return
                when {
                    r.item.isRadio() -> viewModel.playRadio(r.item)
                    r.item.type == com.maverick.launcher.data.ContentType.MUSIC -> {
                        openContent(r.item, r.source)
                        // Muzika svira u pozadini, launcher se vraca na ekran Muzika.
                        lifecycleScope.launch {
                            kotlinx.coroutines.delay(3500)
                            if (stopped) {
                                pendingAction = com.maverick.launcher.remote.RemoteAction.Open("music")
                                com.maverick.launcher.remote.RemoteServer.pressHome()
                            } else viewModel.openScreen(com.maverick.launcher.ui.Screen.MUSIC)
                        }
                    }
                    else -> openContent(r.item, r.source)
                }
            }
        }
    }

    /** Rezultati za telefon: kljuc, naslov, podnaslov (godina · zanr/opis), izvor, slika. */
    private fun remoteResultsJson(query: String, results: List<com.maverick.launcher.data.SearchResult>, busy: Boolean): String {
        val items = org.json.JSONArray()
        results.take(40).forEach { r ->
            val sub = listOfNotNull(r.item.year?.toString(), r.item.subtitle ?: r.item.genre).joinToString(" · ")
            items.put(
                org.json.JSONObject()
                    .put("k", "${r.item.id}-${r.source.id}")
                    .put("t", r.item.title)
                    .put("s", sub)
                    .put("b", r.source.name)
                    .put("i", r.item.imageUrl ?: ""),
            )
        }
        return org.json.JSONObject().put("q", query).put("busy", busy).put("items", items).toString()
    }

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
        pendingAction?.let { runRemote(it); pendingAction = null }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        when (event.keyCode) {
            // MENU na daljinskom otvara/zatvara dock.
            KeyEvent.KEYCODE_MENU -> {
                if (event.action == KeyEvent.ACTION_UP) viewModel.toggleDock()
                return true
            }
            // Play/Pause dok radio svira u launcheru.
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE -> if (RadioPlayer.playing.value != null) {
                if (event.action == KeyEvent.ACTION_UP) RadioPlayer.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_STOP -> if (RadioPlayer.playing.value != null) {
                if (event.action == KeyEvent.ACTION_UP) RadioPlayer.stop()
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
        if (item.origin == Providers.YOUTUBE && item.id != YOUTUBE_SEARCH_ID) ytHistory.add(item)
        val music = item.type == com.maverick.launcher.data.ContentType.MUSIC && !item.isRadio() && !item.id.startsWith(MUSIC_SEARCH_PREFIX)
        viewModel.launchGuarded(pkg) { if (music) playMusic(item, source) else openContentNow(item, source) }
    }

    private val ytHistory by lazy { com.maverick.launcher.data.YoutubeHistory(this) }

    /**
     * Muzika bez ulaska u aplikaciju: prvo u pozadini preko MediaSession-a aplikacije; ako ga ne dozvoli,
     * otvori stavku i vrati launcher (Muzika) cim zvuk krene.
     */
    private fun playMusic(item: ContentItem, source: Provider?) {
        RadioPlayer.stop()
        lifecycleScope.launch {
            if (com.maverick.launcher.data.BackgroundPlay.tryPlay(this@MainActivity, item)) {
                viewModel.openScreen(com.maverick.launcher.ui.Screen.MUSIC)
                return@launch
            }
            openContentNow(item, source)
            com.maverick.launcher.data.BackgroundPlay.waitForAudio(this@MainActivity)
            bringLauncherBack()
        }
    }

    /** Vrati launcher na ekran Muzika posle pokretanja muzike u drugoj aplikaciji. */
    private fun bringLauncherBack() {
        if (!stopped) { viewModel.openScreen(com.maverick.launcher.ui.Screen.MUSIC); return }
        viewModel.openScreen(com.maverick.launcher.ui.Screen.MUSIC)
        // Iz pozadine aktivnost ne moze sama da se pokrene: preko lokalnog ADB-a (kao HOME sa telefona),
        // a ako to ne uspe, obican startActivity (radi kad je Maverick podrazumevani launcher).
        lifecycleScope.launch {
            val ok = com.maverick.launcher.data.LocalAdb.get(this@MainActivity)
                .shellOrNull("am start -n $packageName/.MainActivity --activity-no-animation") != null
            if (!ok) runCatching {
                startActivity(Intent(this@MainActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
            }
        }
    }

    private fun openContentNow(item: ContentItem, source: Provider?) {
        if (item.isRadio()) {
            if (RadioPlayer.playing.value?.id == item.id) RadioPlayer.stop() else viewModel.playRadio(item)
            return
        }
        if (item.id.startsWith(MUSIC_SEARCH_PREFIX)) {
            // Aplikacija sama nadje i pusti upit (kao "pusti X na Spotify-u" preko Asistenta).
            RadioPlayer.stop()
            val play = Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
                .setPackage(item.launchPackage)
                .putExtra(android.app.SearchManager.QUERY, item.title)
                .putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            if (!tryStart(play)) item.source?.let { launchProviderIfInstalled(it) }
            return
        }
        if (item.type == com.maverick.launcher.data.ContentType.MUSIC) RadioPlayer.stop()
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
        toast(notInstalled(target?.name ?: item.origin.name))
    }

    private fun launchProvider(provider: Provider) {
        val pkg = provider.packageNames.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null || packageManager.getLeanbackLaunchIntentForPackage(it) != null }
        viewModel.launchGuarded(pkg) { launchProviderNow(provider) }
    }

    private fun launchProviderNow(provider: Provider) {
        if (!launchProviderIfInstalled(provider)) toast(notInstalled(provider.name))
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
        com.maverick.launcher.service.HomeButtonService.allowOthersUntil = System.currentTimeMillis() + 30_000L
        val target = pkg?.let { p ->
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(p)
                .takeIf { packageManager.resolveActivity(it, 0) != null }
        }
        if (target != null && tryStart(target)) return@runOnUiThread
        if (!tryStart(Intent(Settings.ACTION_HOME_SETTINGS))) chooseDefaultLauncher()
    }

    private fun openHomeApp(home: HomeApp) {
        // Rucno izabran drugi launcher: Home servis ga ne preskace narednih 30 s.
        com.maverick.launcher.service.HomeButtonService.allowOthersUntil = System.currentTimeMillis() + 30_000L
        start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home.component))
    }

    private fun start(intent: Intent) {
        if (!tryStart(intent)) toast(if (serbian) "Nije podržano na ovom uređaju" else "Not supported on this device")
    }

    private fun tryStart(intent: Intent): Boolean = try {
        startActivity(com.maverick.launcher.data.FlutterCompat.apply(this, intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        com.maverick.launcher.data.DebugLog.log("launch", "no activity for $intent")
        false
    } catch (e: SecurityException) {
        com.maverick.launcher.data.DebugLog.log("launch", "not allowed: $intent", e)
        false
    }

    private val serbian get() = viewModel.settings.value.language == com.maverick.launcher.data.Language.SR
    private fun notInstalled(app: String) = if (serbian) "$app nije instaliran na ovom uređaju" else "$app is not installed on this device"
    private fun toast(text: String) {
        com.maverick.launcher.data.DebugLog.log("toast", text)
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}

/** Id YouTube videa iz deep linka (watch?v=, youtu.be/, video_id=...). */
private val YT_ID = Regex("(?:[?&]v=|youtu\\.be/|/watch/|/embed/|video_?id=)([A-Za-z0-9_-]{11})")
