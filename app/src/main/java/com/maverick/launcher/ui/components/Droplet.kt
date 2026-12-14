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

/** Trenutak (0..1) kad se most pokida; tada novi mehur krece da drhti. */
const val TEAR_SNAP = 0.58f

/**
 * Cepanje tecnosti izmedju dva mehura (kao magnetna tecnost): oba mehura izvuku tanke
 * "pipke" jedan ka drugom, spoje se u tanak most, most se istanji i pukne, a ostaci se
 * elasticno uvuku nazad. [p] = 0..1. Crta se iza mehura i samo van njih (beli, stakleni).
 * [xa] i [xb] su ivice mehura (A levo ili desno od B), [cy] zajednicka visina.
 */
fun DrawScope.drawLiquidTear(p: Float, xa: Float, shapeA: Path, xb: Float, shapeB: Path, cy: Float) {
    if (p <= 0f || p >= 1f) return
    val dp = density
    val dir = if (xb >= xa) 1f else -1f
    val gap = (xb - xa) * dir
    val inside = 16f * dp
    // s = rastojanje od ivice A ka B. Polu-debljina u tacki s:
    val half: (Float) -> Float
    val from: Float
    val to: Float
    val grow = 0.30f
    if (p < grow) {
        // 1) Pipci rastu jedan ka drugom (od A duzi), sa zaobljenim vrhom.
        val u = smoothstep(0f, grow, p)
        val meet = 0.56f * gap
        val la = meet * u
        val lb = (gap - meet) * u
        val tip = lerp(7f, 4.5f, u) * dp
        val ba = 17f * dp
        val bb = 15f * dp
        half = { s ->
            val ha = tendril(s, la, ba * (0.5f + 0.5f * u), tip)
            val hb = tendril(gap - s, lb, bb * (0.5f + 0.5f * u), tip)
            maxOf(ha, hb)
        }
        from = -inside; to = gap + inside
    } else if (p < TEAR_SNAP) {
        // 2) Most: vrat se tanji i klizi ka A (tecnost "tece" u novi mehur).
        val v = smoothstep(grow, TEAR_SNAP, p)
        val q = lerp(0.56f, 0.38f, v) * gap
        val n = (4.5f * (1f - v).pow(1.4f)).coerceAtLeast(0.35f) * dp
        val ba = lerp(17f, 11f, v) * dp
        val bb = lerp(15f, 24f, v) * dp
        half = { s ->
            if (s <= q) n + (ba - n) * (1f - (s / q).coerceIn(0f, 1f)).pow(2.4f)
            else n + (bb - n) * ((s - q) / (gap - q)).coerceIn(0f, 1f).pow(2.4f)
        }
        from = -inside; to = gap + inside
    } else {
        // 3) Puklo: ostaci se brzo i elasticno uvuku (prvo malo preko pa nazad).
        val w = ((p - TEAR_SNAP) / (1f - TEAR_SNAP)).coerceIn(0f, 1f)
        val back = 1f - (1f - w).pow(3f)
        val q = 0.38f * gap
        val la = q * (1f - back)
        val lb = (gap - q) * (1f - back)
        val tip = lerp(2.5f, 6f, smoothstep(0f, 0.4f, w)) * dp
        half = { s ->
            maxOf(
                tendril(s, la, 11f * dp * (1f - 0.4f * back), tip),
                tendril(gap - s, lb, 24f * dp * (1f - 0.5f * back), tip),
            )
        }
        from = -inside; to = gap + inside
    }

    // Obris: gornja ivica napred, donja nazad. Delovi gde je debljina ~0 ostaju razdvojeni.
    val path = Path()
    val steps = 90
    var open = false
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
        val s = from + (to - from) * i / steps
        val h = half(s)
        val x = xa + dir * s
        if (h > 0.2f * dp) {
            top += Offset(x, cy - h); bottom += Offset(x, cy + h); open = true
        } else if (open) {
            flush(); open = false
        }
    }
    flush()

    val bubbles = Path().apply { addPath(shapeA); addPath(shapeB) }
    clipPath(bubbles, ClipOp.Difference) {
        drawPath(path, Color.White.copy(alpha = 0.10f))
        drawPath(
            path,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.3f)), startY = cy - 20f * dp, endY = cy + 20f * dp),
            style = Stroke(width = 1.4f * dp),
        )
    }
}

/** Pipak duzine [len] od ivice: siroka osnova [base] koja se konkavno suzava do zaobljenog vrha [tip]. */
private fun tendril(s: Float, len: Float, base: Float, tip: Float): Float {
    if (len <= 0.5f) return if (s < 0f) base * 0.2f else 0f
    if (s < 0f) return base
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
