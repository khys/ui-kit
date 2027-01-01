package io.github.khys.uikit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 線画アイコン集。
 *
 * 絵柄は既製の線画セット Lucide（ISC License, https://lucide.dev）の
 * 約束に合わせ、必要な分だけを取り込む：24 の格子、線の太さ 2、
 * 線の端と角は丸く、塗りはなし。足りない絵柄は同じ約束で足す。
 * アイコン自体は色を持たず、色は呼び出し側が役割で決める
 * （未選択は補助文字色、選択中はアプリ色など）。絵文字フォントに
 * 依存しないため、明暗テーマでも色が追従する。
 */
enum class FlatIconKind { Sun, ChartColumn, Calendar, Settings, Heart }

/** 線画アイコン1つ。読み上げは隣のラベルが担うため装飾として扱う。 */
@Composable
fun FlatIcon(
    kind: FlatIconKind,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 24.dp,
) {
    val color = tint ?: flatPalette().muted
    Canvas(
        modifier = modifier.size(size).clearAndSetSemantics { },
    ) {
        val s = this.size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        val stroke = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float = 2f) {
            drawLine(color, p(x1, y1), p(x2, y2), strokeWidth = width * s, cap = StrokeCap.Round)
        }
        fun circle(cx: Float, cy: Float, r: Float) {
            drawCircle(color, radius = r * s, center = p(cx, cy), style = stroke)
        }
        when (kind) {
            FlatIconKind.Sun -> {
                circle(12f, 12f, 4f)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    line(
                        12f + 6.5f * cos(a).toFloat(), 12f + 6.5f * sin(a).toFloat(),
                        12f + 8.5f * cos(a).toFloat(), 12f + 8.5f * sin(a).toFloat(),
                    )
                }
            }
            FlatIconKind.ChartColumn -> {
                // 軸（左と下）と3本の棒
                val axis = Path().apply {
                    moveTo(4f * s, 3f * s)
                    lineTo(4f * s, 20f * s)
                    lineTo(21f * s, 20f * s)
                }
                drawPath(axis, color, style = stroke)
                line(8.5f, 17f, 8.5f, 12f, width = 2.4f)
                line(12.5f, 17f, 12.5f, 8f, width = 2.4f)
                line(16.5f, 17f, 16.5f, 14f, width = 2.4f)
            }
            FlatIconKind.Calendar -> {
                drawRoundRect(
                    color = color,
                    topLeft = p(3f, 5f),
                    size = Size(18f * s, 16f * s),
                    cornerRadius = CornerRadius(2f * s, 2f * s),
                    style = stroke,
                )
                line(8f, 3f, 8f, 7f)
                line(16f, 3f, 16f, 7f)
                line(3f, 10f, 21f, 10f)
            }
            FlatIconKind.Settings -> {
                // 歯車：短く太い歯8つ＋輪＋中心の円。
                // 外形の下端は他アイコン（太陽21.5／カレンダー22）と
                // 揃える。歯を長く太くすると下端だけ21.6を超えて
                // 下のラベルへ寄り、ラベルが下がって見える。
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    line(
                        12f + 6.0f * cos(a).toFloat(), 12f + 6.0f * sin(a).toFloat(),
                        12f + 8.2f * cos(a).toFloat(), 12f + 8.2f * sin(a).toFloat(),
                        width = 2.8f,
                    )
                }
                circle(12f, 12f, 6.0f)
                circle(12f, 12f, 3f)
            }
            FlatIconKind.Heart -> {
                val heart = Path().apply {
                    moveTo(12f * s, 20.5f * s)
                    cubicTo(5f * s, 15.5f * s, 3f * s, 12f * s, 3f * s, 8.8f * s)
                    cubicTo(3f * s, 5.8f * s, 5.2f * s, 3.5f * s, 8f * s, 3.5f * s)
                    cubicTo(9.8f * s, 3.5f * s, 11.2f * s, 4.4f * s, 12f * s, 5.6f * s)
                    cubicTo(12.8f * s, 4.4f * s, 14.2f * s, 3.5f * s, 16f * s, 3.5f * s)
                    cubicTo(18.8f * s, 3.5f * s, 21f * s, 5.8f * s, 21f * s, 8.8f * s)
                    cubicTo(21f * s, 12f * s, 19f * s, 15.5f * s, 12f * s, 20.5f * s)
                    close()
                }
                drawPath(heart, color, style = stroke)
            }
        }
    }
}
