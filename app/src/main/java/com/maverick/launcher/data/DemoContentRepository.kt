package com.maverick.launcher.data

import com.maverick.launcher.data.ContentType.MOVIE
import com.maverick.launcher.data.ContentType.MUSIC
import com.maverick.launcher.data.ContentType.SERIES
import com.maverick.launcher.data.ContentType.VIDEO
import com.maverick.launcher.data.Providers.APPLE
import com.maverick.launcher.data.Providers.CINEMA
import com.maverick.launcher.data.Providers.DEEZER
import com.maverick.launcher.data.Providers.DISNEY
import com.maverick.launcher.data.Providers.EON
import com.maverick.launcher.data.Providers.HULU
import com.maverick.launcher.data.Providers.IRIS
import com.maverick.launcher.data.Providers.MAX
import com.maverick.launcher.data.Providers.MOVE
import com.maverick.launcher.data.Providers.NETFLIX
import com.maverick.launcher.data.Providers.PRIME
import com.maverick.launcher.data.Providers.SMARTTUBE
import com.maverick.launcher.data.Providers.SPOTIFY
import com.maverick.launcher.data.Providers.STREMIO
import com.maverick.launcher.data.Providers.TUNEIN
import com.maverick.launcher.data.Providers.YOUTUBE

/** Demo podaci (screenshot testovi / razvoj UI-ja bez uredjaja). */
class DemoContentRepository : ContentRepository {

    override suspend fun feed(tab: MediaTab, settings: LauncherSettings, installed: Map<String, String>) = feedNow(tab)
    override suspend fun search(query: String, settings: LauncherSettings, installed: Map<String, String>) = searchNow(query)
    override suspend fun music(settings: LauncherSettings, installed: Map<String, String>) = musicNow()
    override suspend fun searchMusic(query: String, settings: LauncherSettings, installed: Map<String, String>) =
        musicNow().let { listOfNotNull(it.nowPlaying) + it.recent + it.playlists + it.genres }
            .filter { it.title.contains(query.trim(), true) || it.subtitle?.contains(query.trim(), true) == true }
            .map { SearchResult(it, it.source ?: it.origin) }
    override suspend fun sources(installed: Map<String, String>) = listOf(STREMIO, SMARTTUBE, NETFLIX, EON, SPOTIFY, DEEZER)

    fun feedNow(tab: MediaTab): MediaFeed {
        val type = when (tab) { MediaTab.MOVIES -> MOVIE; MediaTab.SERIES -> SERIES; MediaTab.YOUTUBE -> VIDEO }
        val items = ITEMS.filter { it.type == type }
        return MediaFeed(
            new = items.filter { it.isNew },
            continueWatching = items.filter { it.progress != null },
            popular = items.filter { it.isPopular },
            channels = if (tab == MediaTab.MOVIES) listOf(Shelf("EON • Preporuka", CHANNEL_ITEMS, EON)) else emptyList(),
        )
    }

    fun searchNow(query: String): List<SearchResult> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val hits = ITEMS.filter { it.title.contains(q, ignoreCase = true) }
            .flatMap { item -> item.availableOn.map { SearchResult(item, it) } }
        val yt = ContentItem(YOUTUBE_SEARCH_ID, q, VIDEO, null, YOUTUBE, SMARTTUBE)
        return hits + SearchResult(yt, SMARTTUBE)
    }

    fun musicNow() = MusicFeed(
        nowPlaying = music("np", "Neon Drive", "Synthwave Radio", SPOTIFY, 0xFF2A0F3A, 0xFFE0407A, progress = 0.42f),
        recent = listOf(
            music("r1", "Random Access", "Daft Punk", SPOTIFY, 0xFF1A1A1A, 0xFFB0B0B0),
            music("r2", "Demon Days", "Gorillaz", DEEZER, 0xFF2A3A1A, 0xFFA0C060),
            music("r3", "Jutarnji program", "Radio Beograd 202", TUNEIN, 0xFF0E2A3A, 0xFF60B0D0),
            music("r4", "Kid A", "Radiohead", SPOTIFY, 0xFF1A2430, 0xFFC0D0E0),
        ),
        playlists = listOf(
            music("p1", "Noćna vožnja", "Playlista", SPOTIFY, 0xFF140A2A, 0xFFE0407A),
            music("p2", "Relax & Chill", "Playlista", DEEZER, 0xFF1A2A3A, 0xFFE0B090),
            music("p3", "Retro Synth", "Playlista", SPOTIFY, 0xFF2A0A3A, 0xFFFF8A3C),
            music("p4", "Rock klasici", "Playlista", DEEZER, 0xFF2A1A0E, 0xFFD08040),
            music("p5", "Naxi Radio", "Uživo", TUNEIN, 0xFF0A2A2A, 0xFF40D0C0),
        ),
        genres = listOf(
            music("g1", "Electronic", "Novo", SPOTIFY, 0xFF0A1A3A, 0xFF6080FF),
            music("g2", "Hip-Hop", "Novo", DEEZER, 0xFF3A1A0A, 0xFFFF9040),
            music("g3", "Rock & Indie", "Novo", SPOTIFY, 0xFF1A0E0E, 0xFFC04040),
            music("g4", "Pop", "Novo", DEEZER, 0xFF3A0A2A, 0xFFFF60B0),
            music("g5", "Jazz", "Uživo", TUNEIN, 0xFF0E2A1A, 0xFF60C090),
        ),
    )

    private fun music(id: String, title: String, sub: String, origin: Provider, c1: Long, c2: Long, progress: Float? = null) =
        ContentItem(id, title, MUSIC, null, origin, origin, palette = c1 to c2, subtitle = sub, progress = progress)

    private companion object {
        fun item(
            id: String, title: String, type: ContentType, year: Int, origin: Provider,
            available: List<Provider>, c1: Long, c2: Long,
            new: Boolean = false, popular: Boolean = false, progress: Float? = null, remaining: Int? = null, subtitle: String? = null,
        ) = ContentItem(
            id = id, title = title, type = type, year = year, origin = origin, source = available.first(), availableOn = available,
            palette = c1 to c2, subtitle = subtitle, progress = progress, remainingMinutes = remaining, isNew = new, isPopular = popular,
        )

        val CHANNEL_ITEMS = listOf(
            item("ch1", "RTS 1 — Dnevnik", VIDEO, 2025, EON, listOf(EON), 0xFF0E1A3A, 0xFF4070C0, subtitle = "Uživo"),
            item("ch2", "Arena Sport 1", VIDEO, 2025, EON, listOf(EON), 0xFF0A2A1A, 0xFF40C070, subtitle = "Uživo"),
            item("ch3", "Nova S — Film", VIDEO, 2025, EON, listOf(EON), 0xFF2A0A0A, 0xFFC04040, subtitle = "20:00"),
        )

        val ITEMS = listOf(
            item("dune2", "Dune: Part Two", MOVIE, 2024, CINEMA, listOf(STREMIO, MAX, EON), 0xFF8A4B1C, 0xFFE8A54B, new = true, popular = true),
            item("rebel-ridge", "Rebel Ridge", MOVIE, 2024, NETFLIX, listOf(STREMIO, NETFLIX), 0xFF3B2A1A, 0xFFB5562B, new = true),
            item("wolfs", "Wolfs", MOVIE, 2024, APPLE, listOf(STREMIO, APPLE), 0xFF101820, 0xFF6B7A8F, new = true),
            item("deadpool3", "Deadpool & Wolverine", MOVIE, 2024, CINEMA, listOf(STREMIO, DISNEY, EON), 0xFF5A0F14, 0xFFE0B020, new = true),
            item("godzilla-m1", "Godzilla Minus One", MOVIE, 2023, CINEMA, listOf(STREMIO, NETFLIX, MOVE), 0xFF0F1F2E, 0xFF4E8FB0, new = true, popular = true),
            item("oppenheimer", "Oppenheimer", MOVIE, 2023, CINEMA, listOf(STREMIO, PRIME, IRIS), 0xFF2B1A12, 0xFFD9622B, popular = true, progress = 0.62f, remaining = 68),
            item("flower-moon", "Killers of the Flower Moon", MOVIE, 2023, APPLE, listOf(STREMIO, APPLE), 0xFF3A1F1A, 0xFF9C6B3C, progress = 0.3f, remaining = 145),
            item("tomorrow-war", "The Tomorrow War", MOVIE, 2021, PRIME, listOf(STREMIO, PRIME), 0xFF2A2F3A, 0xFF7FA6C9, progress = 0.85f, remaining = 21),
            item("glass-onion", "Glass Onion", MOVIE, 2022, NETFLIX, listOf(STREMIO, NETFLIX), 0xFF1F6F8B, 0xFFE2B33C, popular = true),
            item("gray-man", "The Gray Man", MOVIE, 2022, NETFLIX, listOf(STREMIO, NETFLIX), 0xFF1B2735, 0xFF5C7C99, popular = true),
            item("prey", "Prey", MOVIE, 2022, HULU, listOf(STREMIO, DISNEY), 0xFF1E3B2B, 0xFFA8B36B, popular = true),
            item("the-boys", "The Boys", SERIES, 2019, PRIME, listOf(STREMIO, PRIME), 0xFF0D1B2A, 0xFFD32F2F, new = true, popular = true),
            item("severance", "Severance", SERIES, 2022, APPLE, listOf(STREMIO, APPLE), 0xFF0E2A3A, 0xFF8FB8C9, new = true),
            item("shogun", "Shōgun", SERIES, 2024, HULU, listOf(STREMIO, DISNEY), 0xFF2A0F0F, 0xFFB8322A, new = true, popular = true),
            item("fallout", "Fallout", SERIES, 2024, PRIME, listOf(STREMIO, PRIME), 0xFF2C2410, 0xFFE0B23C, new = true, popular = true),
            item("andor", "Andor", SERIES, 2022, DISNEY, listOf(STREMIO, DISNEY), 0xFF1A1E24, 0xFFB0772F, new = true),
            item("squid-game", "Squid Game", SERIES, 2021, NETFLIX, listOf(STREMIO, NETFLIX), 0xFF0E3B36, 0xFFE6417A, new = true, popular = true),
            item("stranger-things", "Stranger Things", SERIES, 2016, NETFLIX, listOf(STREMIO, NETFLIX), 0xFF3A0B0B, 0xFFD8302F, popular = true, progress = 0.4f, remaining = 41, subtitle = "S04E03"),
            item("tlou", "The Last of Us", SERIES, 2023, MAX, listOf(STREMIO, MAX, EON), 0xFF22301F, 0xFF8C9A5B, progress = 0.7f, remaining = 18, subtitle = "S01E06"),
            item("hotd", "House of the Dragon", SERIES, 2022, MAX, listOf(STREMIO, MAX, IRIS), 0xFF1A0E0A, 0xFFB5481F, progress = 0.15f, remaining = 58, subtitle = "S02E01"),
            item("slow-horses", "Slow Horses", SERIES, 2022, APPLE, listOf(STREMIO, APPLE), 0xFF1F1F1A, 0xFF8F8A5A, progress = 0.5f, remaining = 26, subtitle = "S04E02"),
            item("the-bear", "The Bear", SERIES, 2022, HULU, listOf(STREMIO, DISNEY), 0xFF1E2A33, 0xFF6FA0C8, popular = true),
            item("wednesday", "Wednesday", SERIES, 2022, NETFLIX, listOf(STREMIO, NETFLIX), 0xFF101010, 0xFF6A5ACD, popular = true),
            item("yt-launcher", "Android TV launcher od nule", VIDEO, 2025, YOUTUBE, listOf(SMARTTUBE), 0xFF14213D, 0xFF3D8BFF, new = true, subtitle = "Dev Radionica"),
            item("yt-kopaonik", "Kopaonik iz vazduha", VIDEO, 2025, YOUTUBE, listOf(SMARTTUBE), 0xFF1D3B2A, 0xFFA7D3E8, new = true, popular = true, subtitle = "Srbija iz drona"),
            item("yt-projektor", "Kako izabrati projektor", VIDEO, 2025, YOUTUBE, listOf(SMARTTUBE), 0xFF202020, 0xFF8A8A8A, new = true, subtitle = "Tech Lab"),
            item("yt-beograd", "Istorija Beograda za 15 minuta", VIDEO, 2025, YOUTUBE, listOf(SMARTTUBE), 0xFF3B2A1E, 0xFFD9A066, new = true, popular = true, subtitle = "Priče grada"),
            item("yt-pljeskavica", "Savršena pljeskavica", VIDEO, 2024, YOUTUBE, listOf(SMARTTUBE), 0xFF3A1A0E, 0xFFE07A3C, popular = true, progress = 0.35f, remaining = 9, subtitle = "Kuhinja 381"),
            item("yt-trikovi", "10 trikova za Android TV", VIDEO, 2024, YOUTUBE, listOf(SMARTTUBE), 0xFF101A2A, 0xFF5AC8FA, progress = 0.6f, remaining = 5, subtitle = "Tech Lab"),
            item("yt-jazz", "Jazz veče u Beogradu", VIDEO, 2024, YOUTUBE, listOf(SMARTTUBE), 0xFF1A102A, 0xFFB06AE0, popular = true, subtitle = "Muzički kutak"),
        )
    }
}
