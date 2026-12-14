package com.maverick.launcher.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maverick.launcher.ui.components.topFade
import com.maverick.launcher.ui.components.LocalHeaderBackground
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.maverick.launcher.data.Shelf
import com.maverick.launcher.ui.i18n.LocalStrings
import com.maverick.launcher.ui.components.OriginBadge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import com.maverick.launcher.data.MediaTab
import com.maverick.launcher.ui.LauncherActions
import com.maverick.launcher.ui.LauncherUiState
import com.maverick.launcher.ui.Screen
import com.maverick.launcher.ui.components.GlassBubble
import com.maverick.launcher.ui.components.GlassTabs
import com.maverick.launcher.ui.components.LiveClock
import com.maverick.launcher.ui.components.MediaCard
import com.maverick.launcher.ui.components.SectionHeader
import com.maverick.launcher.ui.theme.Accents

/**
 * BIOSKOP: Filmovi / Serije / YouTube (SmartTube).
 * Novo (veliko) -> Nastavi da gledas -> Popularno -> kanali aplikacija u istom formatu.
 */
@Composable
fun MediaScreen(state: LauncherUiState, actions: LauncherActions, focusEnabled: Boolean) {
    val strings = LocalStrings.current
    val firstCard = remember { FocusRequester() }
    val tabsFocus = remember { FocusRequester() }
    val feed = state.mediaFeed
    val shelves = buildList {
        if (feed.new.isNotEmpty()) add(Shelf(strings.shelfNew, feed.new))
        if (feed.continueWatching.isNotEmpty()) add(Shelf(strings.shelfContinue, feed.continueWatching))
        if (feed.popular.isNotEmpty()) add(Shelf(strings.shelfPopular, feed.popular))
        addAll(feed.channels)
    }
    RestoreFocus(firstCard, focusEnabled, shelves.isNotEmpty())

    Column(Modifier.fillMaxSize()) {
        SectionHeader(
            screen = Screen.MEDIA,
            center = {
                GlassTabs(
                    labels = listOf(strings.tabMovies, strings.tabSeries, strings.tabYoutube),
                    selected = state.mediaTab.ordinal,
                    onSelect = { actions.selectMediaTab(MediaTab.entries[it]) },
                    focusEnabled = focusEnabled,
                    selectedRequester = tabsFocus,
                )
                Spacer(Modifier.width(14.dp))
                SearchButton(focusEnabled) { actions.openScreen(Screen.SEARCH) }
            },
            trailing = { LiveClock() },
        )
        if (state.mediaTab == MediaTab.YOUTUBE) {
            YoutubeAppRow(state, actions, focusEnabled, tabsFocus)
        }
        if (shelves.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 90.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (feed.loading) "…" else if (state.mediaTab == MediaTab.YOUTUBE) strings.emptyYoutube else strings.emptyFeed,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(560.dp),
                )
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().topFade(LocalHeaderBackground.current, 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(shelves, key = { i, shelf -> "$i-${shelf.title}" }) { i, shelf ->
                val large = i == 0 && shelf.items === feed.new
                ShelfRow(
                    shelf = shelf,
                    // Novo je istaknuto (vece), ostali redovi su kompaktniji.
                    width = if (large) 448.dp else 212.dp,
                    height = if (large) 252.dp else 119.dp,
                    large = large,
                    focusEnabled = focusEnabled,
                    actions = actions,
                    firstFocus = if (i == 0) firstCard else null,
                    // Sa prvog reda "gore" ide na tabove (Filmovi/Serije/YouTube), ne na pretragu.
                    upTarget = if (i == 0 && state.mediaTab != MediaTab.YOUTUBE) tabsFocus else null,
                )
            }
        }
    }
}

@Composable
fun SearchButton(focusEnabled: Boolean, onClick: () -> Unit) {
    GlassBubble(
        onClick = onClick,
        tint = Accents.Neutral,
        seed = 77,
        focusEnabled = focusEnabled,
        focusedScale = 1.12f,
        modifier = Modifier.size(52.dp),
    ) {
        Icon(Icons.Filled.Search, contentDescription = LocalStrings.current.search, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ShelfRow(
    shelf: Shelf,
    width: Dp,
    height: Dp,
    large: Boolean,
    focusEnabled: Boolean,
    actions: LauncherActions,
    firstFocus: FocusRequester? = null,
    upTarget: FocusRequester? = null,
) {
    Column {
        Row(Modifier.padding(start = 48.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = shelf.title.uppercase(),
                color = Color.White.copy(alpha = 0.7f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
            )
            // Red kanala neke aplikacije: mali bedz te aplikacije pored naslova.
            shelf.provider?.let {
                Spacer(Modifier.width(10.dp))
                OriginBadge(it, small = true)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (large) 24.dp else 18.dp),
        ) {
            itemsIndexed(shelf.items, key = { _, it -> it.id }) { i, item ->
                MediaCard(
                    item = item,
                    width = width,
                    height = height,
                    large = large,
                    focusEnabled = focusEnabled,
                    onClick = { actions.openContent(item, null) },
                    modifier = (if (i == 0 && firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier)
                        .then(if (upTarget != null) Modifier.focusProperties { up = upTarget } else Modifier),
                )
            }
        }
    }
}

/** YouTube kartica: u kojoj aplikaciji se otvara + promena (isti izbor kao u Podesavanja -> Aplikacije). */
@Composable
private fun YoutubeAppRow(state: LauncherUiState, actions: LauncherActions, focusEnabled: Boolean, tabsFocus: FocusRequester) {
    val strings = LocalStrings.current
    val pkg = state.settings.youtubeApp
    val app = pkg?.let { p -> state.apps.find { it.packageName == p } }
    Row(
        Modifier.padding(start = 48.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${strings.opensIn}:", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
        Spacer(Modifier.width(12.dp))
        com.maverick.launcher.ui.components.GlassChip(
            selected = false,
            onClick = { actions.pickApp(com.maverick.launcher.ui.AppPickerKind.YOUTUBE) },
            focusEnabled = focusEnabled,
            modifier = Modifier.focusProperties { up = tabsFocus },
        ) {
            app?.let { androidx.compose.foundation.Image(it.icon, null, modifier = Modifier.size(22.dp)) }
            Text(app?.label ?: strings.autoSmartTube, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("• ${strings.change}", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
    }
}
