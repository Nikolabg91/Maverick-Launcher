package com.maverick.launcher.ui

import androidx.compose.ui.graphics.Color
import com.maverick.launcher.ui.theme.Accents

/** Ekrani launchera. Naslovi su u [com.maverick.launcher.ui.i18n.Strings.title]. Back vodi na [parent]. */
enum class Screen(val accent: Color, val parent: Screen?) {
    HOME(Accents.Neutral, null),
    MEDIA(Accents.Media, HOME),
    MUSIC(Accents.Music, HOME),
    SETTINGS(Accents.Settings, HOME),
    SET_GENERAL(Accents.Settings, SETTINGS),
    SET_PROFILE(Accents.Settings, SETTINGS),
    SET_APPEARANCE(Accents.Settings, SETTINGS),
    SET_APPS(Accents.Settings, SETTINGS),
    SET_LANGUAGE(Accents.Settings, SETTINGS),
    APPS(Accents.Apps, HOME),
    SEARCH(Accents.Media, MEDIA),
    ;

    /** Kljuc za deljenu tranziciju mehur -> krug u gornjem levom uglu. */
    val sharedKey: String get() = "section-$name"

    /** Podesavanja: traka tu ne postoji (ni prikaz ni fokus). */
    val isSettings: Boolean get() = this == SETTINGS || parent == SETTINGS

    /** Ekrani bez trake: podesavanja i Bioskop (Filmovi/Serije/Tube) sa pretragom. */
    val noDock: Boolean get() = isSettings || this == MEDIA || this == SEARCH
}
