package com.talkbuddy.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

enum class ChartRange(val label: String, val ms: Long?) {
    M10("10min", 10 * 60_000L),
    M30("30min", 30 * 60_000L),
    H1("1ora", 3_600_000L),
    H12("12ore", 12 * 3_600_000L),
    D1("1giorno", 86_400_000L),
    FULL("Full", null)
}

/** Grafico punteggi: scala 10min/30min/1ora/12ore/1giorno/full, navigazione avanti/indietro e tooltip al tocco/trascinamento. */
@Composable
fun ScoreChart(scores: List<ScoreEntry>, modifier: Modifier = Modifier) {
    var range by remember { mutableStateOf(ChartRange.H1) }
    var shift by remember { mutableIntStateOf(0) }
    var selX by remember { mutableStateOf<Float?>(null) }
    val tm = rememberTextMeasurer()

    val now = remember(scores.size, range, shift) { System.currentTimeMillis() }
    val ms = range.ms
    val from: Long
    val to: Long
    if (ms == null) {
        from = scores.firstOrNull()?.ts ?: (now - 60_000L)
        to = max(now, from + 1000L)
    } else {
        from = now - ms * (shift + 1)
        to = now - ms * shift
    }
    val pts = remember(scores.size, from, to) { scores.filter { it.ts in from..to } }
    val span = max(1L, to - from).toFloat()

    val fmtWin = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val axisFmt = remember(span) {
        SimpleDateFormat(
            when { span < 2 * 3_600_000f -> "HH:mm"; span < 2 * 86_400_000f -> "dd HH:mm"; else -> "dd/MM" },
            Locale.getDefault()
        )
    }
    val tipFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }

    Column(modifier) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartRange.values().forEach { r ->
                FilterChip(
                    selected = r == range,
                    onClick = { range = r; shift = 0; selX = null },
                    label = { Text(r.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Violet, selectedLabelColor = Color.White
                    )
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (range != ChartRange.FULL) {
                IconButton(onClick = { shift++; selX = null }) { Icon(Icons.Default.ChevronLeft, "Indietro") }
            }
            Text(
                "${fmtWin.format(Date(from))}  →  ${fmtWin.format(Date(to))}",
                color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f)
            )
            if (range != ChartRange.FULL) {
                IconButton(onClick = { if (shift > 0) shift--; selX = null }, enabled = shift > 0) {
                    Icon(Icons.Default.ChevronRight, "Avanti")
                }
            }
        }

        Canvas(
            Modifier.fillMaxWidth().height(230.dp).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    selX = down.position.x
                    do {
                        val ev = awaitPointerEvent()
                        ev.changes.firstOrNull()?.let { selX = it.position.x; it.consume() }
                    } while (ev.changes.any { it.pressed })
                }
            }
        ) {
            val left = 34.dp.toPx(); val right = 10.dp.toPx(); val top = 12.dp.toPx(); val bottom = 24.dp.toPx()
            val w = size.width - left - right
            val h = size.height - top - bottom
            fun xOf(t: Long) = left + (t - from) / span * w
            fun yOf(s: Int) = top + (1f - s / 100f) * h
            val lab = TextStyle(color = Muted, fontSize = 10.sp)

            // griglia + asse Y
            for (v in listOf(0, 25, 50, 75, 100)) {
                val y = yOf(v)
                drawLine(Color(0x22FFFFFF), Offset(left, y), Offset(left + w, y), 1.dp.toPx())
                drawText(tm, v.toString(), Offset(0f, y - 7.dp.toPx()), lab)
            }
            // asse X
            for (i in 0..3) {
                val t = from + ((to - from) * i / 3f).toLong()
                val txt = axisFmt.format(Date(t))
                val tw = tm.measure(txt, lab).size.width
                val x = (xOf(t) - tw / 2f).coerceIn(0f, size.width - tw)
                drawText(tm, txt, Offset(x, top + h + 6.dp.toPx()), lab)
            }

            if (pts.isEmpty()) {
                val msg = "Nessun dato in questo intervallo"
                val sz = tm.measure(msg, TextStyle(color = Muted, fontSize = 13.sp)).size
                drawText(tm, msg, Offset((size.width - sz.width) / 2f, (size.height - sz.height) / 2f),
                    TextStyle(color = Muted, fontSize = 13.sp))
                return@Canvas
            }

            val line = Path()
            pts.forEachIndexed { i, p ->
                val x = xOf(p.ts); val y = yOf(p.score)
                if (i == 0) line.moveTo(x, y) else {
                    val px = xOf(pts[i - 1].ts); val py = yOf(pts[i - 1].score); val cx = (px + x) / 2f
                    line.cubicTo(cx, py, cx, y, x, y)
                }
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(xOf(pts.last().ts), top + h)
                lineTo(xOf(pts.first().ts), top + h)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(Violet.copy(alpha = 0.45f), Color.Transparent), startY = top, endY = top + h))
            drawPath(line, Brush.horizontalGradient(listOf(Violet, Cyan), startX = left, endX = left + w),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            pts.forEach {
                drawCircle(scoreColor(it.score), 3.5.dp.toPx(), Offset(xOf(it.ts), yOf(it.score)))
            }

            // tooltip
            val sx = selX
            if (sx != null) {
                val n = pts.minByOrNull { abs(xOf(it.ts) - sx) } ?: return@Canvas
                val cx = xOf(n.ts); val cy = yOf(n.score)
                drawLine(Color(0x88FFFFFF), Offset(cx, top), Offset(cx, top + h), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
                drawCircle(Color.White, 7.dp.toPx(), Offset(cx, cy))
                drawCircle(scoreColor(n.score), 4.5.dp.toPx(), Offset(cx, cy))
                val txt = "Punteggio ${n.score}\n${tipFmt.format(Date(n.ts))}"
                val style = TextStyle(color = Color.White, fontSize = 11.sp)
                val sz = tm.measure(txt, style).size
                val pad = 8.dp.toPx()
                val bw = sz.width + pad * 2; val bh = sz.height + pad * 2
                val bx = (cx - bw / 2f).coerceIn(0f, size.width - bw)
                val by = if (cy - bh - 12.dp.toPx() > 0f) cy - bh - 12.dp.toPx() else cy + 14.dp.toPx()
                drawRoundRect(Color(0xEE2A2750), Offset(bx, by), Size(bw, bh), CornerRadius(10.dp.toPx()))
                drawRoundRect(Violet, Offset(bx, by), Size(bw, bh), CornerRadius(10.dp.toPx()), style = Stroke(1.dp.toPx()))
                drawText(tm, txt, Offset(bx + pad, by + pad), style)
            }
        }
        if (pts.isNotEmpty()) {
            Text(
                "${pts.size} risposte · media ${pts.map { it.score }.average().toInt()} · tocca o trascina per i dettagli",
                color = Muted, fontSize = 12.sp
            )
        }
    }
}
