package com.maverick.launcher.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.maverick.launcher.ui.Screen
import com.maverick.launcher.ui.i18n.LocalStrings

/** Mirni krug sa nazivom sekcije (u njega se "spusti" mehur sa pocetnog ekrana). Bez efekata. */
@Composable
fun SectionCircle(screen: Screen, modifier: Modifier = Modifier, size: Dp = 92.dp) {
    val outline = remember { OutlineBuilder(48) }
    val tiles = LocalSurfaceStyle.current == com.maverick.launcher.data.HomeLayout.TILES
    val title = LocalStrings.current.title(screen)
    Box(
        modifier = modifier
            .sharedSection(screen.sharedKey)
            .size(size)
            .drawBehind {
                val r = this.size.minDimension / 2f
                if (tiles) {
                    // Tema plocica: zaobljeni kvadrat umesto kruga.
                    val p = androidx.compose.ui.graphics.Path().apply {
                        addRoundRect(androidx.compose.ui.geometry.RoundRect(center.x - r, center.y - r, center.x + r, center.y + r, androidx.compose.ui.geometry.CornerRadius(r * 0.36f)))
                    }
                    drawGlass(p, center.x, center.y, r, r, screen.accent, highlight = 0.35f, round = false)
                } else {
                    val path = outline.stadium(center.x, center.y, r, r)
                    drawGlass(path, center.x, center.y, r, r, screen.accent, highlight = 0.35f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (title.length > 8) 11.sp else 14.sp,
            letterSpacing = 1.sp,
            maxLines = 1,
        )
    }
}

/** Gornji red pod-ekrana: krug sekcije, srednji sadrzaj (tabovi...), desno sat/ikonice. */
@Composable
fun SectionHeader(
    screen: Screen,
    modifier: Modifier = Modifier,
    center: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 40.dp, end = 48.dp, top = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionCircle(screen)
        Spacer(Modifier.width(24.dp))
        center()
        Spacer(Modifier.weight(1f))
        trailing()
    }
}
