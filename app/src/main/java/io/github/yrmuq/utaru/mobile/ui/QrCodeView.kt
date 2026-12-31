package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private data class QrMatrix(val dim: Int, val modules: List<Pair<Int, Int>>)

private val viewBoxRegex = Regex("""viewBox="0 0 (\d+) (\d+)"""")
private val moveRegex = Regex("""M(\d+),(\d+)h1v1h-1z""")

private fun parseQrSvg(svg: String): QrMatrix? {
    val vb = viewBoxRegex.find(svg) ?: return null
    val dim = vb.groupValues[1].toIntOrNull() ?: return null
    if (dim <= 0 || dim > 200) return null
    val points = moveRegex.findAll(svg).map {
        it.groupValues[1].toInt() to it.groupValues[2].toInt()
    }.toList()
    if (points.isEmpty()) return null
    return QrMatrix(dim, points)
}

/**
 * Pure Compose Canvas renderer for Utaru's server-generated TOTP QR SVG.
 * Uses no WebView and no external image/network calls.
 */
@Composable
fun QrCodeView(
    qrSvg: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
) {
    val matrix = remember(qrSvg) { parseQrSvg(qrSvg) } ?: return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(8.dp),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val cell = this.size.minDimension / matrix.dim.toFloat()
            for ((x, y) in matrix.modules) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(x * cell, y * cell),
                    size = Size(cell + 0.5f, cell + 0.5f),
                )
            }
        }
    }
}
