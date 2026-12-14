package com.maverick.launcher.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Cinemeta (Stremio-ov besplatni katalog, bez API kljuca): popularno, novo po godini, pretraga.
 * Daje IMDb ID-jeve, postere i pozadine.
 */
class CinemetaSource {
    data class Meta(
        val imdbId: String,
        val type: ContentType,
        val name: String,
        val year: Int?,
        val poster: String?,
        val background: String?,
        val genre: String? = null,
    )

    /** Prvi zanr naslova (meta endpoint), za stavke iz kanala koje imaju samo IMDb id. */
    suspend fun genreOf(type: ContentType, imdbId: String): String? = withContext(Dispatchers.IO) {
        val t = if (type == ContentType.SERIES) "series" else "movie"
        val m = JSONObject(Http.get("$BASE/meta/$t/$imdbId.json")).optJSONObject("meta") ?: return@withContext null
        firstGenre(m)
    }

    private fun firstGenre(m: JSONObject): String? =
        (m.optJSONArray("genres") ?: m.optJSONArray("genre"))?.let { a -> (0 until a.length()).map { a.optString(it) }.firstOrNull { it.isNotBlank() } }

    private val cache = HashMap<String, Pair<Long, List<Meta>>>()

    suspend fun popular(type: ContentType) = catalog(type, "top", null)

    suspend fun newest(type: ContentType, year: Int) = catalog(type, "year", "genre=$year")

    suspend fun search(type: ContentType, query: String) = catalog(type, "top", "search=${Http.encode(query)}", cacheable = false)

    private suspend fun catalog(type: ContentType, catalog: String, extra: String?, cacheable: Boolean = true): List<Meta> =
        withContext(Dispatchers.IO) {
            val t = if (type == ContentType.SERIES) "series" else "movie"
            val url = "$BASE/catalog/$t/$catalog${extra?.let { "/$it" }.orEmpty()}.json"
            cache[url]?.takeIf { cacheable && System.currentTimeMillis() - it.first < CACHE_MS }?.let { return@withContext it.second }
            val metas = JSONObject(Http.get(url)).optJSONArray("metas") ?: return@withContext emptyList()
            val list = (0 until metas.length()).mapNotNull { i ->
                val m = metas.getJSONObject(i)
                val id = m.optString("imdb_id").ifBlank { m.optString("id") }
                if (!id.startsWith("tt")) return@mapNotNull null
                Meta(
                    imdbId = id,
                    type = type,
                    name = m.optString("name"),
                    year = Regex("\\d{4}").find(m.optString("releaseInfo"))?.value?.toIntOrNull(),
                    poster = m.optString("poster").ifBlank { null },
                    background = m.optString("background").ifBlank { null },
                    genre = firstGenre(m),
                )
            }
            if (cacheable) cache[url] = System.currentTimeMillis() to list
            list
        }

    private companion object {
        const val BASE = "https://v3-cinemeta.strem.io"
        const val CACHE_MS = 30 * 60_000L
    }
}
