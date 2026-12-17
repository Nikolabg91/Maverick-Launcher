package com.maverick.launcher.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.core.animateFloat
import com.maverick.launcher.ui.components.drawNeonPanel
import com.maverick.launcher.ui.components.neonCircle
import com.maverick.launcher.ui.components.FitText
import com.maverick.launcher.ui.components.BlobGeometry
import com.maverick.launcher.ui.components.OutlineBuilder
import com.maverick.launcher.ui.components.drawGlass
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.maverick.launcher.data.HomeLayout
import com.maverick.launcher.ui.LauncherActions
import com.maverick.launcher.ui.LauncherUiState
import com.maverick.launcher.ui.Screen
import com.maverick.launcher.ui.components.GlassBubble
import com.maverick.launcher.ui.components.HomeTopBar
import com.maverick.launcher.ui.components.sharedSection
import com.maverick.launcher.ui.i18n.LocalStrings
import com.maverick.launcher.ui.theme.Accents

/** Stavka pocetnog ekrana (TV, Bioskop, Muzika). */
private data class HomeItem(val key: String, val label: String, val icon: ImageVector, val accent: Color, val seed: Int, val sharedKey: String?, val hint: String = "", val onClick: () -> Unit)

private val TvAccent = Color(0xFF7BD88F)

@Composable
fun HomeScreen(
    state: LauncherUiState,
    actions: LauncherActions,
    focusEnabled: Boolean,
    focusedIndex: Int,
    onFocusedIndex: (Int) -> Unit,
    /** Traka je otvorena: meni se podigne i malo smanji da ga traka ne prekriva. */
    dockOpen: Boolean = false,
    /** QR za daljinski na telefonu. */
    onRemote: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val tvLabel = state.settings.tvApp?.let { p -> state.apps.find { it.packageName == p }?.label }
    val musicLabel = state.settings.musicApp?.let { p -> state.apps.find { it.packageName == p }?.label }
    val items = remember(strings, actions, tvLabel, musicLabel) {
        listOf(
            HomeItem("tv", strings.tv, Icons.Filled.LiveTv, TvAccent, 5, null, tvLabel ?: strings.chooseApp, actions.openTv),
            HomeItem("media", strings.title(Screen.MEDIA), Icons.Filled.Movie, Screen.MEDIA.accent, 11, Screen.MEDIA.sharedKey,
                "${strings.tabMovies} · ${strings.tabSeries} · ${strings.tabYoutube}") { actions.openScreen(Screen.MEDIA) },
            HomeItem("music", strings.title(Screen.MUSIC), Icons.Filled.MusicNote, Screen.MUSIC.accent, 23, Screen.MUSIC.sharedKey, musicLabel.orEmpty(), actions.openMusic),
        )
    }
    val requesters = remember { List(items.size) { FocusRequester() } }
    val index = focusedIndex.coerceIn(items.indices)
    // Povratak iz podesavanja / QR prozora: fokus na dugme iz gornje trake kojim se izaslo.
    val qrReq = remember { FocusRequester() }
    val gearReq = remember { FocusRequester() }
    val showQr = state.settings.status.qr
    RestoreFocus(
        when (FocusMemory[Screen.HOME.name]) {
            "qr" -> if (showQr) qrReq else requesters[index]
            "settings" -> gearReq
            else -> requesters[index]
        },
        focusEnabled,
    )
    val onBubbleFocused = { i: Int -> FocusMemory[Screen.HOME.name] = null; onFocusedIndex(i) }

    var topBarHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        HomeTopBar(
            modifier = Modifier.onSizeChanged { topBarHeight = it.height },
            weather = state.weather, network = state.network, bluetooth = state.bluetooth,
            profileName = state.activeProfile?.name, battery = state.battery,
            trailing = {
                if (showQr) RemoteButton(focusEnabled, qrReq, onRemote)
                SettingsButton(focusEnabled, gearReq) { actions.openScreen(Screen.SETTINGS) }
            },
        )
        // Koliko se meni podigne/smanji zavisi od izgleda (klizna traka i veliki mehur su visi).
        val (liftTo, scaleTo) = when (state.settings.homeLayout) {
            HomeLayout.BUBBLES -> 58.dp to 0.9f
            HomeLayout.SLIDER -> 78.dp to 0.86f
            HomeLayout.BLOB -> 76.dp to 0.86f
            HomeLayout.NEON -> 64.dp to 0.88f
        }
        val open by animateFloatAsState(if (dockOpen) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 300f), label = "lift")
        val lift = liftTo * open
        val shrink = 1f - (1f - scaleTo) * open
        Box(
            Modifier.weight(1f).fillMaxSize().graphicsLayer {
                translationY = -lift.toPx()
                scaleX = shrink
                scaleY = shrink
            },
            contentAlignment = Alignment.Center,
        ) {
            when (state.settings.homeLayout) {
                HomeLayout.BUBBLES -> Bubbles(items, requesters, index, focusEnabled, onBubbleFocused)
                HomeLayout.SLIDER -> SlideBar(items, requesters, index, focusEnabled, onBubbleFocused)
                HomeLayout.BLOB -> BigBubble(items, requesters, index, focusEnabled, onBubbleFocused)
                // Centrirano na ekran (ne samo na prostor ispod gornje trake).
                HomeLayout.NEON -> Box(Modifier.padding(bottom = with(androidx.compose.ui.platform.LocalDensity.current) { topBarHeight.toDp() })) {
                    NeonMenu(items, requesters, index, focusEnabled, onBubbleFocused)
                }
            }
        }
    }
}

/** QR dugme (levo od podesavanja, sat je skroz desno): povezivanje telefona kao daljinskog. */
@Composable
private fun RemoteButton(focusEnabled: Boolean, requester: FocusRequester, onClick: () -> Unit) {
    Spacer(Modifier.width(10.dp))
    GlassBubble(
        onClick = onClick,
        tint = Accents.Neutral,
        seed = 41,
        focusEnabled = focusEnabled,
        focusedScale = 1.15f,
        wobble = 0.6f,
        modifier = Modifier.focusRequester(requester).onFocusChanged { if (it.isFocused) FocusMemory[Screen.HOME.name] = "qr" }.size(48.dp),
    ) {
        Icon(androidx.compose.material.icons.Icons.Filled.QrCode2, contentDescription = LocalStrings.current.remoteButton, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

/** Podesavanja u gornjoj traci (levo od sata), mali stakleni krug sa zupcanikom. */
@Composable
private fun SettingsButton(focusEnabled: Boolean, requester: FocusRequester, onClick: () -> Unit) {
    Spacer(Modifier.width(10.dp))
    GlassBubble(
        onClick = onClick,
        tint = Accents.Settings,
        seed = 37,
        focusEnabled = focusEnabled,
        focusedScale = 1.15f,
        wobble = 0.6f,
        modifier = Modifier.sharedSection(Screen.SETTINGS.sharedKey).focusRequester(requester)
            .onFocusChanged { if (it.isFocused) FocusMemory[Screen.HOME.name] = "settings" }.size(48.dp),
    ) {
        Icon(Icons.Filled.Settings, contentDescription = LocalStrings.current.settings, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

/**
 * 1) Mehurici: svaki se zatrese kad dobije fokus (drhtanje krece tek kad fokus ostane 110 ms).
 * Bez prelivanja tecnosti izmedju mehurica.
 */
@Composable
private fun Bubbles(items: List<HomeItem>, requesters: List<FocusRequester>, index: Int, focusEnabled: Boolean, onFocused: (Int) -> Unit) {
    Row(
        modifier = Modifier.padding(bottom = 64.dp),
        horizontalArrangement = Arrangement.spacedBy(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { i, item ->
            GlassBubble(
                onClick = item.onClick,
                tint = item.accent,
                seed = item.seed,
                focusEnabled = focusEnabled,
                previewHighlight = focusEnabled && i == index,
                onFocused = { onFocused(i) },
                modifier = Modifier
                    .then(item.sharedKey?.let { Modifier.sharedSection(it) } ?: Modifier)
                    .size(220.dp)
                    .focusRequester(requesters[i]),
            ) {
                BubbleLabel(item.icon, item.label)
            }
        }
    }
}

/**
 * 2) Klizna traka: velika staklena traka (kao Filmovi/Serije/Tube) sa kapljicom u boji sekcije
 * koja klizi za fokusom; iznad nje veliki prikaz izabrane sekcije. OK otvara sekciju.
 */
@Composable
private fun SlideBar(items: List<HomeItem>, requesters: List<FocusRequester>, index: Int, focusEnabled: Boolean, onFocused: (Int) -> Unit) {
    var current by remember { mutableStateOf(index) }
    var barFocused by remember { mutableStateOf(false) }
    val starts = remember { mutableStateListOf(*Array(items.size) { -1f }) }
    val ends = remember { mutableStateListOf(*Array(items.size) { -1f }) }
    var rowCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val left = remember { Animatable(-1f) }
    val right = remember { Animatable(-1f) }
    val wobbleTime = remember { mutableFloatStateOf(0f) }
    val wobbleAmp = remember { mutableFloatStateOf(0f) }
    val geometry = remember { BlobGeometry(seed = 9, irregularity = 0f) }
    val outline = remember { OutlineBuilder(72) }
    val accent = com.maverick.launcher.ui.components.FocusGrey
    val glow by animateFloatAsState(if (barFocused || LocalInspectionMode.current) 1f else 0.45f, tween(300), label = "glow")

    val ts = starts.getOrElse(current) { -1f }
    val te = ends.getOrElse(current) { -1f }
    LaunchedEffect(current, ts, te) {
        if (ts < 0f) return@LaunchedEffect
        if (left.value < 0f) { left.snapTo(ts); right.snapTo(te); return@LaunchedEffect }
        val toRight = ts > left.value
        launch { left.animateTo(ts, spring(dampingRatio = 0.62f, stiffness = if (toRight) 200f else 620f)) }
        launch { right.animateTo(te, spring(dampingRatio = 0.62f, stiffness = if (toRight) 620f else 200f)) }
        launch {
            val start = withFrameNanos { it }
            while (true) {
                val t = (withFrameNanos { it } - start) / 1_000_000_000f
                if (t >= 0.9f) break
                val d = 1f - t / 0.9f
                wobbleTime.floatValue = t
                wobbleAmp.floatValue = 0.08f * d * d
            }
            wobbleAmp.floatValue = 0f
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 56.dp)) {
        // Prikaz izabrane sekcije: veliki znak u mekom sjaju + naziv + kratak opis.
        val item = items[current]
        Box(
            Modifier
                .size(200.dp)
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(
                            0f to accent.copy(alpha = 0.34f * glow),
                            0.55f to accent.copy(alpha = 0.10f * glow),
                            1f to Color.Transparent,
                        ),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(item.icon, animationSpec = tween(260), label = "icon") { icon ->
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(92.dp))
            }
        }
        Crossfade(item.label to item.hint, animationSpec = tween(260), label = "text") { (label, hint) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FitText(label, androidx.compose.ui.text.TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp), color = Color.White, modifier = Modifier.padding(horizontal = 24.dp))
                Text(hint, color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp).height(22.dp))
            }
        }
        Spacer(Modifier.height(34.dp))

        Row(
            modifier = Modifier
                .onGloballyPositioned { rowCoords = it }
                .onFocusChanged { barFocused = it.hasFocus }
                .drawBehind {
                    val hw = size.width / 2f
                    val hh = size.height / 2f
                    drawGlass(outline.stadium(center.x, center.y, hw, hh), center.x, center.y, hw, hh, Color.White, 0f)
                    val l = if (left.value >= 0f) left.value else starts.getOrElse(current) { -1f }
                    val r = if (right.value >= 0f) right.value else ends.getOrElse(current) { -1f }
                    if (l >= 0f && r > l) {
                        val inset = 7.dp.toPx()
                        val ih = hh - inset
                        val iw = ((r - l) / 2f).coerceAtLeast(ih)
                        val cx = (l + r) / 2f
                        val path = outline.stadium(cx, center.y, iw, ih) { th -> geometry.offset(th, wobbleTime.floatValue, wobbleAmp.floatValue) }
                        // Kapljica: boja sekcije odozgo, providno ka dnu, svetla ivica i odsjaj.
                        drawPath(path, Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f * glow + 0.1f), accent.copy(alpha = 0.16f * glow)), startY = center.y - ih, endY = center.y + ih))
                        drawPath(path, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f * glow + 0.1f), Color.White.copy(alpha = 0.15f)), startY = center.y - ih, endY = center.y + ih), style = Stroke(1.4f * density))
                        drawRoundRect(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f * glow), Color.Transparent), startY = center.y - ih, endY = center.y - ih * 0.2f),
                            topLeft = Offset(cx - iw + ih * 0.5f, center.y - ih + 3.dp.toPx()),
                            size = Size(2 * iw - ih, ih * 0.7f),
                            cornerRadius = CornerRadius(ih * 0.35f),
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            items.forEachIndexed { i, it ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .then(it.sharedKey?.let { k -> Modifier.sharedSection(k) } ?: Modifier)
                        .onGloballyPositioned { c ->
                            val row = rowCoords ?: return@onGloballyPositioned
                            val x = c.positionInRoot().x - row.positionInRoot().x
                            starts[i] = x
                            ends[i] = x + c.size.width
                        }
                        .focusRequester(requesters[i])
                        .focusProperties { canFocus = focusEnabled }
                        .onFocusChanged { f -> if (f.isFocused) { current = i; onFocused(i) } }
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClick = it.onClick)
                        // Sve sekcije iste sirine (traka je simetricna, izabrana je tacno na svom mestu).
                        .width(250.dp)
                        .padding(vertical = 22.dp),
                ) {
                    val on = i == current
                    Icon(it.icon, null, tint = Color.White.copy(alpha = if (on) 1f else 0.6f), modifier = Modifier.size(30.dp))
                    FitText(
                        it.label,
                        androidx.compose.ui.text.TextStyle(fontSize = 20.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, letterSpacing = 1.5.sp),
                        color = Color.White.copy(alpha = if (on) 1f else 0.6f),
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
            }
        }
    }
}

/**
 * 4) Veliki mehur: jedan stakleni mehur preko sve tri sekcije. Tamo gde je fokus, mehur se
 * nadima gore i dole (glatko, bez vidljivih granica), a ispupcenje "teče" za fokusom kao zele.
 */
@Composable
private fun BigBubble(items: List<HomeItem>, requesters: List<FocusRequester>, index: Int, focusEnabled: Boolean, onFocused: (Int) -> Unit) {
    var current by remember { mutableStateOf(index) }
    var hasFocus by remember { mutableStateOf(false) }
    val inspection = LocalInspectionMode.current
    val center = remember { Animatable(index.toFloat()) }
    val swell = remember { Animatable(1f) }
    val outline = remember { OutlineBuilder(160) }
    val glow by animateFloatAsState(if (hasFocus || inspection) 1f else 0.5f, tween(300), label = "blobGlow")
    LaunchedEffect(current) {
        if (center.value == current.toFloat()) return@LaunchedEffect
        launch { center.animateTo(current.toFloat(), spring(dampingRatio = 0.72f, stiffness = 260f)) }
        // Zele: ispupcenje se malo spusti dok putuje, pa nabubri sa blagim odskokom.
        swell.snapTo(0.7f)
        swell.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 170f))
    }
    val segment = 280.dp
    val barHalf = 62.dp   // traka izmedju mehura (tanja od krajnjih krugova)
    val endR = 84.dp      // krajnji mehuri: uvek savrseni krugovi
    val bigR = 130.dp     // izabrana sekcija: krug ovog poluprecnika

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 40.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(segment * (items.size - 1) + bigR * 2 + 40.dp, bigR * 2 + 50.dp)
                .onFocusChanged { hasFocus = it.hasFocus }
                .drawBehind {
                    val seg = segment.toPx()
                    val rb = barHalf.toPx()
                    val re = endR.toPx()
                    val rBig = bigR.toPx()
                    val cy = size.height / 2f
                    val firstC = size.width / 2f - seg * (items.size - 1) / 2f
                    val lastC = firstC + seg * (items.size - 1)
                    val k = 40.dp.toPx()
                    // Poluprecnik kruga svake sekcije: krajnje su uvek krug (endR), srednje su deo trake;
                    // izabrana (prema animiranom centru) naraste do bigR.
                    val radii = FloatArray(items.size) { i ->
                        val sel = (1f - kotlin.math.abs(center.value - i)).coerceIn(0f, 1f) * swell.value
                        val rest = if (i == 0 || i == items.lastIndex) re else rb
                        rest + (rBig - rest) * sel
                    }
                    fun smax(a: Float, b: Float, kk: Float): Float {
                        if (kk < 0.5f) return maxOf(a, b)
                        val h = (0.5f + 0.5f * (b - a) / kk).coerceIn(0f, 1f)
                        return a + (b - a) * h + kk * h * (1f - h)
                    }
                    fun half(x: Float): Float {
                        // Traka postoji samo izmedju centara krajnjih krugova, pa nikad ne izlazi van njih.
                        val inside = x in firstC..lastC
                        var hh = if (inside) rb else 0f
                        for (i in radii.indices) {
                            val dx = kotlin.math.abs(x - (firstC + seg * i))
                            val rr = radii[i]
                            // Srednja sekcija koja nije izabrana je samo traka (bez izbocine).
                            if (i != 0 && i != radii.lastIndex && rr <= rb + 0.5f) continue
                            val circ = if (dx >= rr) 0f else kotlin.math.sqrt(rr * rr - dx * dx)
                            // Meki "vrat" samo tamo gde se krug spaja sa trakom (ne u centru kruga ni na spoljnoj strani),
                            // pa krajnji krugovi ostaju cisti krugovi bez zareza.
                            // kk < (rr - rb): na liniji centra krug je uvek visi od trake za vise od kk,
                            // pa je oblik neprekidan i krug cist (bez zareza i izbocina).
                            val kk = minOf(k, 0.9f * (rr - rb))
                            hh = if (inside && circ > 0f) smax(hh, circ, kk) else maxOf(hh, circ)
                        }
                        return hh
                    }
                    val from = firstC - radii.first()
                    val to = lastC + radii.last()
                    val n = 80
                    val path = outline.custom { xs, ys ->
                        for (i in 0 until n) {
                            val t = i.toFloat() / n
                            val x = (from + to) / 2f - (to - from) / 2f * kotlin.math.cos(Math.PI.toFloat() * t)
                            xs[i] = x; ys[i] = cy - half(x)
                            val xb = (from + to) / 2f + (to - from) / 2f * kotlin.math.cos(Math.PI.toFloat() * t)
                            xs[n + i] = xb; ys[n + i] = cy + half(xb)
                        }
                    }
                    val c = firstC + seg * center.value
                    val R = radii.max()
                    drawGlass(path, (from + to) / 2f, cy, (to - from) / 2f, R, Color.White, glow, baseFill = Color.White.copy(alpha = 0.03f), innerGlow = false)
                    // Kao ranije, ali bez boje sekcije: mek beli sjaj u izabranom krugu.
                    drawPath(
                        path,
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.16f * glow),
                            0.65f to Color.White.copy(alpha = 0.05f * glow),
                            1f to Color.Transparent,
                            center = Offset(c, cy),
                            radius = R * 1.25f,
                        ),
                    )
                    drawOval(
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.045f * glow), Color.Transparent), startY = cy - R * 0.86f, endY = cy - R * 0.35f),
                        topLeft = Offset(c - R * 0.55f, cy - R * 0.86f),
                        size = Size(R * 1.1f, R * 0.5f),
                    )
                },
        ) {
            Row {
                items.forEachIndexed { i, item ->
                    val on = i == current
                    val scale by animateFloatAsState(if (on) 1.22f else 0.92f, spring(dampingRatio = 0.55f, stiffness = 260f), label = "blobItem")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .then(item.sharedKey?.let { Modifier.sharedSection(it) } ?: Modifier)
                            .size(segment, endR * 2)
                            .focusRequester(requesters[i])
                            .focusProperties { canFocus = focusEnabled }
                            .onFocusChanged { f -> if (f.isFocused) { current = i; onFocused(i) } }
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = item.onClick)
                            .graphicsLayer { scaleX = scale; scaleY = scale },
                    ) {
                        Icon(item.icon, null, tint = Color.White.copy(alpha = if (on) 1f else 0.55f), modifier = Modifier.size(46.dp))
                        Spacer(Modifier.height(8.dp))
                        FitText(
                            item.label,
                            androidx.compose.ui.text.TextStyle(fontSize = 20.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, letterSpacing = 1.5.sp),
                            color = Color.White.copy(alpha = if (on) 1f else 0.55f),
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
        Crossfade(items[current].hint, animationSpec = tween(260), label = "blobHint") { hint ->
            Text(hint, color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp).height(22.dp))
        }
    }
}

/** Neon boje sekcija: levi ugao / ikonica, desni ugao. */
private fun neonColors(key: String): Pair<Color, Color> = when (key) {
    "tv" -> com.maverick.launcher.ui.components.Neon.Cyan to com.maverick.launcher.ui.components.Neon.Blue
    "media" -> com.maverick.launcher.ui.components.Neon.Orange to com.maverick.launcher.ui.components.Neon.Magenta
    else -> com.maverick.launcher.ui.components.Neon.Pink to com.maverick.launcher.ui.components.Neon.Purple
}

/**
 * 5) Neon: tri zakosena metalna panela. Fokus: panel se brzo uveca (140 ms), neonski uglovi se
 * "upale" sa dva kratka treptaja, oko ikonice se pojavi neonski krug, ispod njega ekvilajzer.
 */
@Composable
private fun NeonMenu(items: List<HomeItem>, requesters: List<FocusRequester>, index: Int, focusEnabled: Boolean, onFocused: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(44.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, item ->
            NeonSection(item, requesters[i], focusEnabled, previewFocus = focusEnabled && i == index) { onFocused(i) }
        }
    }
}

@Composable
private fun NeonSection(item: HomeItem, requester: FocusRequester, focusEnabled: Boolean, previewFocus: Boolean, onFocused: () -> Unit) {
    val inspection = LocalInspectionMode.current
    var focused by remember { mutableStateOf(false) }
    val on = focused || (inspection && previewFocus)
    val (c1, c2) = neonColors(item.key)
    val ignite by com.maverick.launcher.ui.components.rememberNeonIgnite(on)
    val t by animateFloatAsState(if (on) 1f else 0f, tween(140, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "neonFocus")
    val paths = remember { com.maverick.launcher.ui.components.NeonPaths() }
    val iconData = when (item.key) {
        "tv" -> com.maverick.launcher.ui.components.Neon.Icons.TV
        "media" -> com.maverick.launcher.ui.components.Neon.Icons.CLAP
        else -> com.maverick.launcher.ui.components.Neon.Icons.WAVE
    }
    Box(
        modifier = Modifier
            .then(item.sharedKey?.let { Modifier.sharedSection(it) } ?: Modifier)
            .size(224.dp, 212.dp)
            .focusRequester(requester)
            .focusProperties { canFocus = focusEnabled }
            .onFocusChanged { f ->
                if (f.isFocused && !focused) onFocused()
                focused = f.isFocused
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = item.onClick)
            .graphicsLayer {
                val s = 1f + 0.07f * t
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val tt = t
                if (tt > 0.003f) {
                    val rr = size.maxDimension * 0.72f
                    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = 0.13f * tt), Color.Transparent), center, rr), rr, center)
                }
                drawNeonPanel(paths, size, 26.dp.toPx(), ignite, left = c1, right = c2, strokeWidth = 2.4f * density)
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(92.dp).drawBehind {
                    val tt = t
                    if (tt > 0.003f) {
                        val r = size.minDimension / 2f * (0.86f + 0.14f * tt)
                        drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = 0.16f * tt), Color.Black.copy(alpha = 0.22f * tt)), center, r), r, center)
                        neonCircle(center, r, c1, ignite, 2.4f * density)
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                com.maverick.launcher.ui.components.NeonIcon(iconData, if (on) c1 else c1.copy(alpha = 0.8f), 48.dp, glow = { t }, stroke = 1.6f)
            }
            NeonWave(c1, on, Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(6.dp))
            FitText(
                item.label.uppercase(),
                androidx.compose.ui.text.TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp),
                color = if (on) Color.White else Color(0xFFC3C8D2),
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            Text(
                item.hint.uppercase(),
                color = com.maverick.launcher.ui.components.Neon.Dim,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp).height(16.dp),
            )
        }
    }
}

/**
 * Ekvilajzer ispod fokusirane ikonice: posle fokusa se talasa ~4 s i usporeno stane
 * (ne crta 60 fps satima dok TV miruje na pocetnom ekranu).
 */
@Composable
private fun NeonWave(color: Color, on: Boolean, modifier: Modifier = Modifier) {
    val box = modifier.size(96.dp, 14.dp)
    if (!on) { Spacer(box); return }
    val inspection = LocalInspectionMode.current
    val phase = remember { androidx.compose.animation.core.Animatable(if (inspection) 0.3f else 0f) }
    if (!inspection) LaunchedEffect(Unit) {
        phase.animateTo(WAVE_CYCLES + 0.3f, tween(WAVE_MS, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
    }
    Box(
        box.drawBehind {
            val n = 29
            val gap = size.width / n
            val ph = phase.value * 2f * Math.PI.toFloat()
            for (i in 0 until n) {
                val u = i / (n - 1f)
                val env = kotlin.math.sin(u * Math.PI.toFloat())
                val a = env * (0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(ph + i * 0.75f)))
                val hh = (1.5f + a * 6f) * density
                val x = gap * (i + 0.5f)
                drawLine(color.copy(alpha = 0.25f * (0.3f + a)), Offset(x, size.height / 2 - hh), Offset(x, size.height / 2 + hh), strokeWidth = 4f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(color.copy(alpha = 0.35f + 0.65f * a), Offset(x, size.height / 2 - hh), Offset(x, size.height / 2 + hh), strokeWidth = 1.6f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        },
    )
}

private const val WAVE_CYCLES = 4f
private const val WAVE_MS = 4400
