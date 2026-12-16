package com.maverick.remote

/** Natpisi na telefonu; jezik prati launcher na TV-u (`L sr|en`). */
data class RStrings(
    val tv: String,
    val cinema: String,
    val music: String,
    val movies: String,
    val series: String,
    val tube: String,
    val recent: String,
    val playlists: String,
    val genres: String,
    val search: String,
    val typeHint: String,
    val scopeMedia: String,
    val scopeTube: String,
    val scopeMusic: String,
    val hintMedia: String,
    val hintTube: String,
    val hintMusic: String,
    val searching: String,
    val noResults: String,
    val rescan: String,
    val disconnect: String,
    val rescanNeeded: String,
    val updateAvailable: String = "New version",
    val updateNow: String = "Update",
    val updateDownloading: String = "Downloading",
    val updateFailed: String = "Download failed, try again.",
    val updateCheck: String = "Check for updates",
    val updateNone: String = "You have the latest version",
    val updateCheckFailed: String = "Couldn't check, no internet?",
) {
    companion object {
        val SR = RStrings(
            tv = "TV", cinema = "BIOSKOP", music = "MUZIKA", search = "PRETRAGA", typeHint = "Kucaj na TV-u",
            movies = "FILMOVI", series = "SERIJE", tube = "TUBE", recent = "ISTORIJA", playlists = "PLEJLISTE", genres = "ŽANROVI",
            scopeMedia = "BIOSKOP", scopeTube = "TUBE", scopeMusic = "MUZIKA",
            hintMedia = "Film ili serija", hintTube = "Pretraži YouTube", hintMusic = "Pesma, izvođač ili radio",
            searching = "Tražim…", noResults = "Nema rezultata",
            rescan = "Skeniraj kod ponovo", disconnect = "Prekini vezu", rescanNeeded = "Skeniraj kod ponovo",
            updateAvailable = "Nova verzija", updateNow = "Ažuriraj", updateDownloading = "Preuzimam",
            updateFailed = "Preuzimanje nije uspelo, probaj ponovo.",
            updateCheck = "Proveri ažuriranja", updateNone = "Imaš najnoviju verziju", updateCheckFailed = "Provera nije uspela, ima li interneta?",
        )
        val EN = RStrings(
            tv = "TV", cinema = "CINEMA", music = "MUSIC", search = "SEARCH", typeHint = "Type on the TV",
            movies = "MOVIES", series = "SERIES", tube = "TUBE", recent = "HISTORY", playlists = "PLAYLISTS", genres = "GENRES",
            scopeMedia = "CINEMA", scopeTube = "TUBE", scopeMusic = "MUSIC",
            hintMedia = "Movie or series", hintTube = "Search YouTube", hintMusic = "Song, artist or radio",
            searching = "Searching…", noResults = "No results",
            rescan = "Scan code again", disconnect = "Disconnect", rescanNeeded = "Scan the code again",
        )

        fun of(lang: String) = if (lang == "en") EN else SR
    }
}
