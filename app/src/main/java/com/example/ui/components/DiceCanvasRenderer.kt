package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.domain.model.DiceSkin
import com.example.domain.model.DieType
import com.example.physics.DiceBody
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawPolyhedralDie(
    body: DiceBody,
    skin: DiceSkin,
    typeface: Typeface,
    timeSec: Float
) {
    val cx = body.x + body.jitterX
    val cy = body.y + body.jitterY
    val elevationScale = 1f + (body.z / 240f).coerceIn(0f, 0.34f)
    val r = body.radius * elevationScale

    // Crisp contact shadow beneath the die
    val shadowOffset = 6f + body.z * 0.45f
    drawCircle(
        color = Color.Black.copy(alpha = (0.42f - body.z / 400f).coerceIn(0.14f, 0.45f)),
        radius = r * 0.94f,
        center = Offset(cx + shadowOffset * 0.45f, cy + shadowOffset)
    )

    // Cooked visual effect: crisp orbital heat arcs & ember ring around the die (no blurry blob)
    if (body.isCooked || body.cookHeat > 0.05f) {
        val heatAlpha = if (body.isCooked) 0.92f else body.cookHeat.coerceIn(0f, 1f)
        val arcStart = (timeSec * 220f + body.id * 45f) % 360f
        drawArc(
            color = Color(0xFFF59E0B).copy(alpha = heatAlpha),
            startAngle = arcStart,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.24f, cy - r * 1.24f),
            size = Size(r * 2.48f, r * 2.48f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFEF4444).copy(alpha = heatAlpha * 0.85f),
            startAngle = arcStart + 180f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.24f, cy - r * 1.24f),
            size = Size(r * 2.48f, r * 2.48f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color(0xFFFBBF24).copy(alpha = heatAlpha * 0.55f),
            radius = r * 1.12f,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )
    }

    val isMaxFace = !body.isRolling && body.currentValue == body.dieType.sides && body.dieType.sides >= 6
    val outlineColor = when {
        body.isCooked -> Color(0xFFFBBF24)
        isMaxFace -> skin.maxAccentColor
        else -> skin.bevelColor
    }

    rotate(degrees = body.angleDeg, pivot = Offset(cx, cy)) {
        val faceBrush = Brush.linearGradient(
            colors = listOf(skin.facePrimary, skin.faceSecondary),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )

        when (body.dieType) {
            DieType.D4 -> drawD4Shape(cx, cy, r, faceBrush, outlineColor)
            DieType.D6 -> drawD6Shape(cx, cy, r, faceBrush, outlineColor)
            DieType.D8 -> drawD8Shape(cx, cy, r, faceBrush, outlineColor)
            DieType.D10, DieType.D100 -> drawD10Shape(cx, cy, r, faceBrush, outlineColor)
            DieType.D12 -> drawD12Shape(cx, cy, r, faceBrush, outlineColor)
            DieType.D20 -> drawD20Shape(cx, cy, r, faceBrush, outlineColor)
        }

        // Draw face numeral using the user's selected custom Typeface
        val label = if (body.dieType == DieType.D100) {
            body.currentValue.toString()
        } else {
            body.currentValue.toString()
        }
        val textSizePx = when {
            body.dieType == DieType.D100 && label.length >= 3 -> r * 0.54f
            label.length >= 2 -> r * 0.64f
            else -> r * 0.78f
        }
        val textCenterYOffset = if (body.dieType == DieType.D4) r * 0.16f else 0f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (if (isMaxFace) skin.maxAccentColor else skin.inkColor).toArgb()
            textAlign = Paint.Align.CENTER
            textSize = textSizePx
            this.typeface = typeface
        }
        val fm = paint.fontMetrics
        val baseline = cy + textCenterYOffset - (fm.ascent + fm.descent) / 2f
        drawContext.canvas.nativeCanvas.drawText(label, cx, baseline, paint)

        // Small die type indicator or underline for 6 / 9 disambiguation on d10/d12/d20
        if ((body.currentValue == 6 || body.currentValue == 9) && body.dieType.sides >= 10) {
            drawLine(
                color = outlineColor.copy(alpha = 0.85f),
                start = Offset(cx - r * 0.16f, cy + textSizePx * 0.44f),
                end = Offset(cx + r * 0.16f, cy + textSizePx * 0.44f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawD4Shape(
    cx: Float,
    cy: Float,
    r: Float,
    brush: Brush,
    outline: Color
) {
    val pts = polygonVertices(cx, cy + r * 0.12f, r * 1.05f, 3, -90f)
    val path = polygonPath(pts)
    drawPath(path, brush)
    drawPath(path, outline, style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    val innerPts = polygonVertices(cx, cy + r * 0.12f, r * 0.78f, 3, -90f)
    drawPath(polygonPath(innerPts), outline.copy(alpha = 0.3f), style = Stroke(width = 1.5f))
}

private fun DrawScope.drawD6Shape(
    cx: Float,
    cy: Float,
    r: Float,
    brush: Brush,
    outline: Color
) {
    val half = r * 0.84f
    val corner = CornerRadius(r * 0.22f, r * 0.22f)
    drawRoundRect(
        brush = brush,
        topLeft = Offset(cx - half, cy - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = corner
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(cx - half, cy - half),
        size = Size(half * 2f, half * 2f),
        cornerRadius = corner,
        style = Stroke(width = 3.5f)
    )
    val innerHalf = half * 0.8f
    drawRoundRect(
        color = outline.copy(alpha = 0.28f),
        topLeft = Offset(cx - innerHalf, cy - innerHalf),
        size = Size(innerHalf * 2f, innerHalf * 2f),
        cornerRadius = CornerRadius(r * 0.14f, r * 0.14f),
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawD8Shape(
    cx: Float,
    cy: Float,
    r: Float,
    brush: Brush,
    outline: Color
) {
    val outer = listOf(
        Offset(cx, cy - r * 1.04f),
        Offset(cx + r * 0.92f, cy),
        Offset(cx, cy + r * 1.04f),
        Offset(cx - r * 0.92f, cy)
    )
    val path = polygonPath(outer)
    drawPath(path, brush)
    drawPath(path, outline, style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    val inner = polygonVertices(cx, cy, r * 0.66f, 3, -90f)
    drawPath(polygonPath(inner), outline.copy(alpha = 0.35f), style = Stroke(width = 1.8f))
}

private fun DrawScope.drawD10Shape(
    cx: Float,
    cy: Float,
    r: Float,
    brush: Brush,
    outline: Color
) {
    val outer = listOf(
        Offset(cx, cy - r * 1.04f),
        Offset(cx + r * 0.95f, cy - r * 0.08f),
        Offset(cx + r * 0.56f, cy + r * 0.72f),
        Offset(cx, cy + r * 1.02f),
        Offset(cx - r * 0.56f, cy + r * 0.72f),
        Offset(cx - r * 0.95f, cy - r * 0.08f)
    )
    val path = polygonPath(outer)
    drawPath(path, brush)
    drawPath(path, outline, style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    // Kite ridge lines
    drawLine(outline.copy(alpha = 0.3f), outer[0], Offset(cx, cy - r * 0.44f), strokeWidth = 1.5f)
    drawLine(outline.copy(alpha = 0.3f), outer[1], Offset(cx + r * 0.45f, cy + r * 0.2f), strokeWidth = 1.5f)
    drawLine(outline.copy(alpha = 0.3f), outer[5], Offset(cx - r * 0.45f, cy + r * 0.2f), strokeWidth = 1.5f)
}

private fun DrawScope.drawD12Shape(
    cx: Float,
    cy: Float,
    r: Float,
    brush: Brush,
    outline: Color
) {
    val outer = polygonVertices(cx, cy, r * 0.98f, 10, -90f)
    val path = polygonPath(outer)
    drawPath(path, brush)
    drawPath(path, outline, style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    val innerPentagon = polygonVertices(cx, cy, r * 0.64f, 5, -90f)
    drawPath(polygonPath(innerPentagon), outline.copy(alpha = 0.42f), style = Stroke(width = 2f))
    for (i in 0 until 5) {
        drawLine(
            color = outline.copy(alpha = 0.32f),
            start = innerPentagon[i],
            end = outer[i * 2],
            strokeWidth = 1.6f
        )
    }
}

private fun DrawScope.drawD20Shape(
    cx: Float,
    cy: Float,
    r: Float,
    brush: Brush,
    outline: Color
) {
    val outer = polygonVertices(cx, cy, r, 6, -90f)
    val path = polygonPath(outer)
    drawPath(path, brush)
    drawPath(path, outline, style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    val innerTri = polygonVertices(cx, cy, r * 0.62f, 3, -90f)
    drawPath(polygonPath(innerTri), outline.copy(alpha = 0.45f), style = Stroke(width = 2f))

    // Connect outer hexagon vertices to inner triangle for iconic d20 facet look
    for (i in 0 until 3) {
        val vOuterTop = outer[i * 2]
        val vOuterSidePrev = outer[(i * 2 + 5) % 6]
        val vOuterSideNext = outer[(i * 2 + 1) % 6]
        drawLine(outline.copy(alpha = 0.32f), innerTri[i], vOuterTop, strokeWidth = 1.6f)
        drawLine(outline.copy(alpha = 0.25f), innerTri[i], vOuterSidePrev, strokeWidth = 1.4f)
        drawLine(outline.copy(alpha = 0.25f), innerTri[i], vOuterSideNext, strokeWidth = 1.4f)
    }
}

private fun polygonVertices(
    cx: Float,
    cy: Float,
    radius: Float,
    sides: Int,
    startAngleDeg: Float
): List<Offset> {
    return List(sides) { i ->
        val rad = (startAngleDeg + i * (360f / sides)) * (PI / 180.0)
        Offset(
            x = cx + (cos(rad) * radius).toFloat(),
            y = cy + (sin(rad) * radius).toFloat()
        )
    }
}

private fun polygonPath(vertices: List<Offset>): Path {
    return Path().apply {
        if (vertices.isNotEmpty()) {
            moveTo(vertices[0].x, vertices[0].y)
            for (i in 1 until vertices.size) {
                lineTo(vertices[i].x, vertices[i].y)
            }
            close()
        }
    }
}
