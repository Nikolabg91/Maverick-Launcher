package com.maverick.launcher.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Samo za screenshot testove: zamrzni animaciju (cepanje tecnosti, vrtlog trake) na ovom napretku 0..1. */
val LocalAnimPreview = staticCompositionLocalOf<Float?> { null }

private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Trenutak (0..1) kad se most pokida; tada novi mehur odmah krece da drhti. */
const val TEAR_SNAP = 0.55f

/** Trajanje prelaza tecnosti izmedju mehurica (ms). */
const val TEAR_MS = 540

/**
 * Profil "tecnosti" koja tece iz mehura A u mehur B (kao magnetna tecnost): iz A izraste
 * pipak i dohvati B, spoje se u most koji se istanji i pukne blizu A, a ostatak se
 * elasticno uvuce (najvise u B). Vraca polu-debljinu u tacki s (rastojanje od ivice A ka B)
 * ili null kad nema sta da se crta. [gap] = razmak izmedju ivica.
 */
fun tearProfile(p: Float, gap: Float, dp: Float, radius: Float): ((Float) -> Float)? {
    val R = radius
    if (p <= 0f || p >= 1f) return null
    val grow = 0.32f
    return if (p < grow) {
        val u = smoothstep(0f, grow, p).let { 1f - (1f - it) * (1f - it) }
        val tip = lerp(12f, 8f, u) * dp
        val la = (gap + tip * 0.6f) * u
        val ba = 30f * dp * (0.6f + 0.4f * u)
        // B tek pred dodir "pruzi" malu izbocinu ka pipku.
        val lb = 0.22f * gap * smoothstep(0.72f, 1f, u)
        val bb = 22f * dp
        { s -> maxOf(tendril(s, la, ba, tip, R), tendril(gap - s, lb, bb, tip, R)) }
    } else if (p < TEAR_SNAP) {
        val v = smoothstep(grow, TEAR_SNAP, p)
        val q = lerp(0.6f, 0.26f, v) * gap
        val n = (8f * (1f - v).pow(1.3f)).coerceAtLeast(0.4f) * dp
        val ba = lerp(30f, 16f, v) * dp
        val bb = lerp(22f, 38f, v) * dp
        { s ->
            if (s < 0f) root(s, ba, R)
            else if (s > gap) root(gap - s, bb, R)
            else if (s <= q) n + (ba - n) * (1f - (s / q).coerceIn(0f, 1f)).pow(2.2f)
            else n + (bb - n) * ((s - q) / (gap - q)).coerceIn(0f, 1f).pow(2.2f)
        }
    } else {
        val w = ((p - TEAR_SNAP) / (1f - TEAR_SNAP)).coerceIn(0f, 1f)
        val back = 1f - (1f - w).pow(3f)
        val q = 0.26f * gap
        val la = q * (1f - back)
        val lb = (gap - q) * (1f - back)
        val tip = lerp(3f, 9f, smoothstep(0f, 0.35f, w)) * dp
        { s ->
            maxOf(
                tendril(s, la, 16f * dp * (1f - 0.5f * back), tip, R),
                tendril(gap - s, lb, 38f * dp * (1f - 0.6f * back), tip, R),
            )
        }
    }
}

/**
 * Obris tecnosti: tacke (s, y) se preslikavaju kroz [map] (iz ose A→B u koordinate crtanja),
 * pa isti oblik moze da se nacrta i da se njime "iseče" ivica mehura na spoju.
 */
fun tearPath(half: (Float) -> Float, gap: Float, dp: Float, map: (Float, Float) -> Offset): Path {
    val path = Path()
    val inside = 22f * dp
    val steps = 96
    val top = ArrayList<Offset>(steps + 1)
    val bottom = ArrayList<Offset>(steps + 1)
    fun flush() {
        if (top.size >= 2) {
            path.moveTo(top[0].x, top[0].y)
            for (k in 1 until top.size) path.lineTo(top[k].x, top[k].y)
            for (k in bottom.indices.reversed()) path.lineTo(bottom[k].x, bottom[k].y)
            path.close()
        }
        top.clear(); bottom.clear()
    }
    for (i in 0..steps) {
        val s = -inside + (gap + 2 * inside) * i / steps
        val h = half(s)
        if (h > 0.2f * dp) {
            top += map(s, -h); bottom += map(s, h)
        } else flush()
    }
    flush()
    return path
}

/** Crta tecnost (iza mehura, samo van njih) istim staklom kao mehur, da spoj izgleda kao jedno telo. */
fun DrawScope.drawLiquidTear(path: Path, shapeA: Path, shapeB: Path, xa: Float, xb: Float) {
    val bubbles = Path().apply { addPath(shapeA); addPath(shapeB) }
    clipPath(bubbles, ClipOp.Difference) {
        drawPath(path, Color.White.copy(alpha = 0.06f))
        drawPath(
            path,
            Brush.horizontalGradient(
                0f to Color.White.copy(alpha = 0.35f),
                0.5f to Color.White.copy(alpha = 0.7f),
                1f to Color.White.copy(alpha = 0.5f),
                startX = xa, endX = xb,
            ),
            style = Stroke(width = 1.5f * density),
        )
    }
}

/**
 * Unutar mehura (s < 0) obris prati krivinu ivice mehura (poluprecnik [R]) malo ispod nje,
 * pa se spoj ne vidi kao stepenik ni klin: ivica mehura prelazi pravo u ivicu tecnosti.
 */
private fun root(s: Float, base: Float, R: Float): Float {
    val d = (-s - base * base / (2f * R)).coerceAtLeast(0f)
    return sqrt(base * base + 2f * R * 0.9f * d)
}

/** Pipak duzine [len] od ivice: siroka osnova [base] koja se konkavno suzava do zaobljenog vrha [tip]. */
private fun tendril(s: Float, len: Float, base: Float, tip: Float, R: Float): Float {
    if (len <= 0.5f) return 0f
    if (s < 0f) return root(s, base, R)
    if (s <= len) return tip + (base - tip) * (1f - s / len).pow(2.4f)
    val d = s - len
    return if (d < tip) sqrt(tip * tip - d * d) else 0f
}

/**
 * Vrtlog: iz strelice ([originY]) se mirno zavrti beli portal, nabubri u krug i glatko
 * se razvuce u traku. [p] = 0..1. Samo belo, bez varnica, dva tanka kraka koja se utope.
 */
fun DrawScope.drawSwirlDock(p: Float, originY: Float, outline: OutlineBuilder) {
    if (p <= 0.001f) return
    val w = size.width / 2f
    val h = size.height / 2f
    val cx = center.x
    val open = smoothstep(0f, 0.4f, p)
    val travel = smoothstep(0f, 0.45f, p)
    val cy = originY + (center.y - originY) * travel
    val halfH = (h * open).coerceAtLeast(2f * density)
    val sq = smoothstep(0.3f, 0.95f, p)
    val halfW = if (sq <= 0f) halfH else maxOf(halfH, h + (w - h) * sq)
    val spin = 3f * PI.toFloat() * (1f - (1f - p).let { it * it * it })
    val swirl = smoothstep(0f, 0.2f, p) * (1f - smoothstep(0.45f, 0.9f, p))

    val body = outline.stadium(cx, cy, halfW, halfH)
    drawGlass(body, cx, cy, halfW, halfH, Color.White, 0f, baseFill = Color(0xFF0B111B).copy(alpha = 0.55f))
    if (swirl > 0.01f) {
        drawPath(
            body,
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.14f * swirl),
                1f to Color.Transparent,
                center = Offset(cx, cy), radius = halfW.coerceAtLeast(1f),
            ),
        )
        clipPath(body) {
            val stretch = halfW / halfH
            val arm = Path()
            for (k in 0 until 2) {
                arm.reset()
                for (j in 0..32) {
                    val t = j / 32f
                    val rr = halfH * (0.15f + 0.8f * t)
                    val a = spin + k * PI.toFloat() + t * 2.4f
                    val x = cx + cos(a) * rr * stretch
                    val y = cy + sin(a) * rr
                    if (j == 0) arm.moveTo(x, y) else arm.lineTo(x, y)
                }
                drawPath(
                    arm,
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        0.3f to Color.White.copy(alpha = 0.12f * swirl),
                        1f to Color.White.copy(alpha = 0.38f * swirl),
                        center = Offset(cx, cy), radius = halfW.coerceAtLeast(1f),
                    ),
                    style = Stroke(width = 1.1f * density, cap = StrokeCap.Round),
                )
            }
        }
    }
}
