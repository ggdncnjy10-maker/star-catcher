package com.starhunter.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun buildStarPath(center: Offset, outerRadius: Float, innerRadius: Float, points: Int = 5): Path {
    val path = Path()
    val angleStep = PI / points
    var angle = -PI / 2.0
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        angle += angleStep
    }
    path.close()
    return path
}

fun DrawScope.drawGlowingStar(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    isBright: Boolean,
    pulse: Float
) {
    val outerGlowColor = if (isBright) GameColors.BrightBlue else GameColors.StarAmber
    val mainColor = if (isBright) GameColors.BrightCyan else GameColors.StarGold
    val coreColor = if (isBright) GameColors.BrightCore else GameColors.StarCore

    val glowRadius = radius * (2.35f + 0.25f * pulse)

    // Wide ambient bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                mainColor.copy(alpha = 0.55f + 0.15f * pulse),
                outerGlowColor.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )

    rotate(degrees = rotationDeg, pivot = center) {
        // Soft sparkle cross behind bright star
        if (isBright) {
            val rayLen = radius * (1.7f + 0.2f * pulse)
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(center.x - rayLen, center.y),
                end = Offset(center.x + rayLen, center.y),
                strokeWidth = radius * 0.12f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(center.x, center.y - rayLen),
                end = Offset(center.x, center.y + rayLen),
                strokeWidth = radius * 0.12f,
                cap = StrokeCap.Round
            )
        }

        // Main star silhouette
        val outerPath = buildStarPath(center, radius * 1.05f, radius * 0.46f)
        drawPath(
            path = outerPath,
            brush = Brush.radialGradient(
                colors = listOf(coreColor, mainColor, outerGlowColor),
                center = Offset(center.x - radius * 0.15f, center.y - radius * 0.15f),
                radius = radius * 1.3f
            )
        )

        // Bright inner star highlight
        val innerPath = buildStarPath(center, radius * 0.58f, radius * 0.26f)
        drawPath(path = innerPath, color = coreColor.copy(alpha = 0.92f))
    }
}

fun DrawScope.drawGlowingBomb(
    center: Offset,
    radius: Float,
    timeSec: Float,
    phase: Float
) {
    val pulse = 0.5f + 0.5f * sin(timeSec * 7.5f + phase)

    // Crimson warning halo
    val glowRadius = radius * (1.95f + 0.28f * pulse)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                GameColors.BombGlow.copy(alpha = 0.45f + 0.2f * pulse),
                GameColors.BombGlow.copy(alpha = 0.12f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )

    // Fuse stem
    val fuseStart = Offset(center.x, center.y - radius * 0.85f)
    val fuseControl = Offset(center.x + radius * 0.35f, center.y - radius * 1.48f)
    val fuseEnd = Offset(center.x + radius * 0.68f, center.y - radius * 1.25f)
    val fusePath = Path().apply {
        moveTo(fuseStart.x, fuseStart.y)
        quadraticTo(fuseControl.x, fuseControl.y, fuseEnd.x, fuseEnd.y)
    }
    drawPath(
        path = fusePath,
        color = Color(0xFFD7CCC8),
        style = Stroke(width = radius * 0.17f, cap = StrokeCap.Round)
    )

    // Metallic cap
    drawRoundRect(
        color = Color(0xFF454E68),
        topLeft = Offset(center.x - radius * 0.32f, center.y - radius * 1.05f),
        size = Size(radius * 0.64f, radius * 0.32f),
        cornerRadius = CornerRadius(radius * 0.12f, radius * 0.12f)
    )

    // Bomb sphere body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                GameColors.BombHighlight,
                GameColors.BombBody,
                Color(0xFF0E111D)
            ),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
            radius = radius * 1.45f
        ),
        radius = radius * 0.96f,
        center = center
    )

    // Danger ring accent
    drawCircle(
        color = GameColors.BombGlow.copy(alpha = 0.5f + 0.35f * pulse),
        radius = radius * 0.96f,
        center = center,
        style = Stroke(width = radius * 0.11f)
    )

    // Glossy specular highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.35f),
        radius = radius * 0.2f,
        center = Offset(center.x - radius * 0.33f, center.y - radius * 0.33f)
    )

    // Tiny danger emblem (X) on front of bomb
    val cross = radius * 0.28f
    drawLine(
        color = GameColors.BombGlow.copy(alpha = 0.85f),
        start = Offset(center.x - cross, center.y - cross * 0.3f),
        end = Offset(center.x + cross, center.y + cross * 1.1f),
        strokeWidth = radius * 0.14f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = GameColors.BombGlow.copy(alpha = 0.85f),
        start = Offset(center.x + cross, center.y - cross * 0.3f),
        end = Offset(center.x - cross, center.y + cross * 1.1f),
        strokeWidth = radius * 0.14f,
        cap = StrokeCap.Round
    )

    // Flickering fuse spark
    val sparkRadius = radius * (0.34f + 0.16f * sin(timeSec * 28f + phase))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, GameColors.StarGold, GameColors.FuseSpark, Color.Transparent),
            center = fuseEnd,
            radius = sparkRadius * 1.9f
        ),
        radius = sparkRadius * 1.9f,
        center = fuseEnd
    )
}

fun DrawScope.drawStarBasket(
    centerX: Float,
    topY: Float,
    basketWidth: Float,
    basketHeight: Float,
    catchFlash: Float
) {
    val halfW = basketWidth / 2f
    val bottomHalfW = halfW * 0.72f
    val bottomY = topY + basketHeight

    // Grounded ambient glow beneath basket
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                GameColors.BasketGlow.copy(alpha = 0.28f + 0.32f * catchFlash),
                Color.Transparent
            ),
            center = Offset(centerX, bottomY + basketHeight * 0.12f),
            radius = halfW * 1.35f
        ),
        topLeft = Offset(centerX - halfW * 1.25f, bottomY - basketHeight * 0.15f),
        size = Size(basketWidth * 1.25f, basketHeight * 0.65f)
    )

    // Inner catch aura flashing when a star lands
    if (catchFlash > 0.01f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameColors.StarCore.copy(alpha = 0.75f * catchFlash),
                    GameColors.StarGold.copy(alpha = 0.45f * catchFlash),
                    Color.Transparent
                ),
                center = Offset(centerX, topY),
                radius = halfW * 1.15f
            ),
            topLeft = Offset(centerX - halfW * 1.15f, topY - basketHeight * 0.75f),
            size = Size(basketWidth * 1.15f, basketHeight * 1.15f)
        )
    }

    // Trapezoid basket body
    val bodyPath = Path().apply {
        moveTo(centerX - halfW * 0.94f, topY + basketHeight * 0.08f)
        lineTo(centerX + halfW * 0.94f, topY + basketHeight * 0.08f)
        lineTo(centerX + bottomHalfW, bottomY)
        quadraticTo(centerX, bottomY + basketHeight * 0.16f, centerX - bottomHalfW, bottomY)
        close()
    }

    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                GameColors.BasketBodyTop,
                Color(0xFF4E342E),
                GameColors.BasketBodyBottom
            ),
            startY = topY,
            endY = bottomY + basketHeight * 0.15f
        )
    )

    // Woven horizontal strips
    val rows = 3
    for (i in 1..rows) {
        val t = i / (rows + 1f)
        val y = topY + basketHeight * (0.12f + t * 0.85f)
        val rowHalf = (halfW * 0.94f) + (bottomHalfW - halfW * 0.94f) * t
        drawLine(
            color = GameColors.BasketWeave.copy(alpha = 0.55f),
            start = Offset(centerX - rowHalf + 2f, y),
            end = Offset(centerX + rowHalf - 2f, y),
            strokeWidth = basketHeight * 0.055f,
            cap = StrokeCap.Round
        )
    }

    // Woven vertical ribs
    val cols = 5
    for (i in 1..cols) {
        val frac = (i.toFloat() / (cols + 1)) * 2f - 1f
        val xTop = centerX + frac * halfW * 0.82f
        val xBot = centerX + frac * bottomHalfW * 0.82f
        drawLine(
            color = GameColors.BasketWeave.copy(alpha = 0.42f),
            start = Offset(xTop, topY + basketHeight * 0.14f),
            end = Offset(xBot, bottomY - basketHeight * 0.04f),
            strokeWidth = basketHeight * 0.05f,
            cap = StrokeCap.Round
        )
    }

    // Outer subtle gold border on basket body
    drawPath(
        path = bodyPath,
        color = GameColors.BasketRim.copy(alpha = 0.45f + 0.4f * catchFlash),
        style = Stroke(width = basketHeight * 0.05f)
    )

    // Glowing top rim
    val rimHeight = basketHeight * 0.22f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFE69A00),
                GameColors.BasketRim,
                GameColors.BasketRimHighlight,
                GameColors.BasketRim,
                Color(0xFFE69A00)
            ),
            startX = centerX - halfW,
            endX = centerX + halfW
        ),
        topLeft = Offset(centerX - halfW * 1.03f, topY - rimHeight * 0.25f),
        size = Size(basketWidth * 1.03f, rimHeight),
        cornerRadius = CornerRadius(rimHeight * 0.5f, rimHeight * 0.5f)
    )

    // Crisp rim specular line
    drawLine(
        color = Color.White.copy(alpha = 0.65f),
        start = Offset(centerX - halfW * 0.72f, topY + rimHeight * 0.04f),
        end = Offset(centerX + halfW * 0.72f, topY + rimHeight * 0.04f),
        strokeWidth = rimHeight * 0.16f,
        cap = StrokeCap.Round
    )
}
