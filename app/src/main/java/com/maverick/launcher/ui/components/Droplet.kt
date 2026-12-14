package com.maverick.launcher.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Samo za screenshot testove: zamrzni animaciju (kapljica, vrtlog trake) na ovom napretku 0..1. */
val LocalAnimPreview = staticCompositionLocalOf<Float?> { null }

private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * "Vrat" izmedju dva kruga (metaball spoj). Kako se krugovi razmicu, vrat se tanji
 * i na kraju pukne (null), kao kad se kapljica odvaja od vece kapi.
 */
fun metaballNeck(c1: Offset, r1: Float, c2: Offset, r2: Float, reach: Float, handle: Float = 2.4f): Path? {
    val d = hypot(c2.x - c1.x, c2.y - c1.y)
    if (d <= abs(r1 - r2) || d < 0.01f) return null
    val gap = d - r1 - r2
    if (gap > reach) return null
    val v = 0.5f * (1f - smoothstep(-r2, reach, gap))
    // Pretanak vrat bi izgledao kao petlja: tada je kapljica vec odvojena.
    if (v < 0.07f) return null
    val u1: Float
    val u2: Float
    if (d < r1 + r2) {
        u1 = acos(((r1 * r1 + d * d - r2 * r2) / (2 * r1 * d)).coerceIn(-1f, 1f))
        u2 = acos(((r2 * r2 + d * d - r1 * r1) / (2 * r2 * d)).coerceIn(-1f, 1f))
    } else { u1 = 0f; u2 = 0f }
    val between = atan2(c2.y - c1.y, c2.x - c1.x)
    val spread = acos(((r1 - r2) / d).coerceIn(-1f, 1f))
    val pi = PI.toFloat()
    // Na velikom krugu je osnova vrata uska (kapljica se izvlaci iz jedne tacke, ne iz pola mehura).
    val v1 = v * min(1f, 1.3f * r2 / r1)
    val a1 = between + u1 + (spread - u1) * v1
    val a2 = between - u1 - (spread - u1) * v1
    val a3 = between + pi - u2 - (pi - u2 - spread) * v
    val a4 = between - pi + u2 + (pi - u2 - spread) * v
    fun at(c: Offset, r: Float, a: Float) = Offset(c.x + r * cos(a), c.y + r * sin(a))
    val p1 = at(c1, r1, a1); val p2 = at(c1, r1, a2); val p3 = at(c2, r2, a3); val p4 = at(c2, r2, a4)
    val total = r1 + r2
    val d2 = min(v * handle, hypot(p3.x - p1.x, p3.y - p1.y) / total) * min(1f, d * 2f / total)
    val h1 = at(p1, r1 * d2, a1 - pi / 2); val h2 = at(p2, r1 * d2, a2 + pi / 2)
    val h3 = at(p3, r2 * d2, a3 + pi / 2); val h4 = at(p4, r2 * d2, a4 - pi / 2)
    return Path().apply {
        moveTo(p1.x, p1.y)
        cubicTo(h1.x, h1.y, h3.x, h3.y, p3.x, p3.y)
        lineTo(p4.x, p4.y)
        cubicTo(h4.x, h4.y, h2.x, h2.y, p2.x, p2.y)
        close()
    }
}

/**
 * Kapljica koja se odvaja od mehura [a] (krug ca/ra), u luku preleti i stopi se sa mehurom [b].
 * [p] = 0..1. Crta se iza mehura i samo van njih, staklena (bela) kao i mehurici.
 */
fun DrawScope.drawDropletTransfer(
    p: Float,
    ca: Offset, rimA: (Float) -> Float, shapeA: Path,
    cb: Offset, rimB: (Float) -> Float, shapeB: Path,
    rd: Float, lift: Float,
) {
    if (p <= 0f || p >= 1f) return
    val dx = cb.x - ca.x
    val dy = cb.y - ca.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val ra = rimA(atan2(uy, ux))
    val rb = rimB(atan2(-uy, -ux))
    // Start i kraj su unutar mehura (kapljica "izraste" iz jednog i "utone" u drugi).
    val sx = ca.x + ux * (ra - rd * 0.9f); val sy = ca.y + uy * (ra - rd * 0.9f)
    val ex = cb.x - ux * (rb - rd * 0.9f); val ey = cb.y - uy * (rb - rd * 0.9f)
    // Sporo izrastanje, brz let, sporo utapanje.
    val e = smoothstep(0f, 1f, p).let { smoothstep(0f, 1f, it) * 0.6f + it * 0.4f }
    val arc = sin(PI.toFloat() * e)
    val c = Offset(sx + (ex - sx) * e, sy + (ey - sy) * e - lift * arc)
    val r = rd * (0.72f + 0.28f * sin(PI.toFloat() * p))

    val shape = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    // Vrat se racuna prema poluprecniku mehura u smeru kapljice, a sece pravim oblikom mehura.
    val ra2 = rimA(atan2(c.y - ca.y, c.x - ca.x))
    val rb2 = rimB(atan2(c.y - cb.y, c.x - cb.x))
    metaballNeck(ca, ra2, c, r, reach = rd * 1.1f)?.let { shape.op(shape, it, PathOperation.Union) }
    metaballNeck(cb, rb2, c, r, reach = rd * 1.1f)?.let { shape.op(shape, it, PathOperation.Union) }
    val bubbles = Path().apply {
        addPath(shapeA)
        addPath(shapeB)
    }
    clipPath(bubbles, ClipOp.Difference) {
        drawPath(shape, Color.White.copy(alpha = 0.10f))
        drawPath(
            shape,
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.25f)),
                start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r),
            ),
            style = Stroke(width = 1.5f * density),
        )
        // mali odsjaj na kapljici
        drawCircle(Color.White.copy(alpha = 0.5f), r * 0.22f, Offset(c.x - r * 0.38f, c.y - r * 0.4f))
    }
}

/** Varnice vrtloga: unapred izracunate (bez alokacija po frejmu). */
class SwirlSparks(count: Int = 34, seed: Int = 41) {
    private val r = kotlin.random.Random(seed)
    val born = FloatArray(count) { 0.03f + r.nextFloat() * 0.6f }
    val life = FloatArray(count) { 0.16f + r.nextFloat() * 0.18f }
    val angle = FloatArray(count) { r.nextFloat() * (2 * PI).toFloat() }
    val speed = FloatArray(count) { 0.55f + r.nextFloat() * 0.9f }
    val size = FloatArray(count) { 0.8f + r.nextFloat() * 0.9f }
}

/**
 * Vrtlog: iz strelice ([originY]) se zavrti beli portal sa varnicama, nabubri u krug
 * pa se razvuce u traku punih dimenzija. [p] = 0..1. Samo belo (kao staklo trake).
 */
fun DrawScope.drawSwirlDock(p: Float, originY: Float, outline: OutlineBuilder, sparks: SwirlSparks) {
    if (p <= 0.001f) return
    val w = size.width / 2f
    val h = size.height / 2f
    val cx = center.x
    val open = smoothstep(0f, 0.36f, p)
    val travel = smoothstep(0f, 0.42f, p)
    val cy = originY + (center.y - originY) * travel
    val halfH = (h * open).coerceAtLeast(2f * density)
    val sq = ((p - 0.3f) / 0.55f).coerceIn(0f, 1f)
    // easeOutBack: traka se razvuce malo preko mere pa vrati.
    val back = 1f + 2.2f * (sq - 1f).let { it * it * it } + 1.2f * (sq - 1f).let { it * it }
    val halfW = if (sq <= 0f) halfH else maxOf(halfH, h + (w - h) * back)
    val spin = 7f * PI.toFloat() * (1f - (1f - p).let { it * it })
    val swirl = 1f - smoothstep(0.55f, 0.95f, p)

    val body = outline.stadium(cx, cy, halfW, halfH)
    drawGlass(body, cx, cy, halfW, halfH, Color.White, 0f, baseFill = Color(0xFF0B111B).copy(alpha = 0.55f))
    if (swirl > 0.01f) {
        drawPath(
            body,
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.35f * swirl),
                0.5f to Color.White.copy(alpha = 0.08f * swirl),
                1f to Color.Transparent,
                center = Offset(cx, cy), radius = halfW.coerceAtLeast(1f),
            ),
        )
        // Spiralni krakovi portala.
        clipPath(body) {
            val stretch = halfW / halfH
            val arm = Path()
            for (k in 0 until 4) {
                arm.reset()
                for (j in 0..28) {
                    val t = j / 28f
                    val rr = halfH * (0.06f + 1.0f * t)
                    val a = spin + k * PI.toFloat() / 2f + t * 2.8f
                    val x = cx + cos(a) * rr * stretch
                    val y = cy + sin(a) * rr
                    if (j == 0) arm.moveTo(x, y) else arm.lineTo(x, y)
                }
                drawPath(
                    arm,
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        0.25f to Color.White.copy(alpha = 0.25f * swirl),
                        1f to Color.White.copy(alpha = 0.8f * swirl),
                        center = Offset(cx, cy), radius = halfW.coerceAtLeast(1f),
                    ),
                    style = Stroke(width = 1.8f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
        }
    }
    // Varnice: izlecu sa oboda u smeru okretanja i gase se.
    val reach = 30f * density
    for (i in sparks.born.indices) {
        val q = (p - sparks.born[i]) / sparks.life[i]
        if (q <= 0f || q >= 1f) continue
        val a = spin * 0.9f + sparks.angle[i]
        val ox = cos(a); val oy = sin(a)
        val rx = cx + ox * halfW; val ry = cy + oy * halfH
        val dirX = ox * 0.7f - oy * 0.75f
        val dirY = oy * 0.7f + ox * 0.75f
        val dist = reach * sparks.speed[i] * q
        val pos = Offset(rx + dirX * dist, ry + dirY * dist)
        val tail = min(dist, 11f * density)
        val alpha = (1f - q).let { it * kotlin.math.sqrt(it) }
        drawLine(
            Color.White.copy(alpha = 0.55f * alpha),
            Offset(pos.x - dirX * tail, pos.y - dirY * tail), pos,
            strokeWidth = 1.3f * density * sparks.size[i], cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawCircle(Color.White.copy(alpha = 0.95f * alpha), 1.4f * density * sparks.size[i], pos)
    }
}
