package com.starhunter.game

import androidx.compose.ui.graphics.Color

enum class GamePhase {
    START,
    PLAYING,
    GAME_OVER
}

enum class ItemType {
    STAR,
    BRIGHT_STAR,
    BOMB
}

data class FallingItem(
    val id: Long,
    val type: ItemType,
    /** Normalized horizontal center in 0f..1f of playfield width */
    val x: Float,
    /** Normalized vertical center relative to playfield height (0 = top, 1 = bottom) */
    val y: Float,
    /** Speed multiplier relative to current game speed */
    val speedFactor: Float,
    /** Current rotation angle in degrees */
    val rotation: Float,
    /** Rotation velocity in degrees per second */
    val rotationSpeed: Float,
    /** Visual radius in logical density-independent units (scaled in draw) */
    val sizeScale: Float = 1f,
    /** Phase offset for pulsing glow */
    val phase: Float = 0f
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val radius: Float,
    val life: Float,
    val maxLife: Float
)

data class FloatingPopup(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class BgStar(
    val x: Float,
    val y: Float,
    val radius: Float,
    val baseAlpha: Float,
    val twinkleSpeed: Float,
    val phase: Float,
    val driftSpeed: Float
)

object GameColors {
    val SpaceTop = Color(0xFF040714)
    val SpaceMid = Color(0xFF0B1230)
    val SpaceBottom = Color(0xFF151C42)

    val NebulaPurple = Color(0xFF5C3BFF)
    val NebulaBlue = Color(0xFF1E88E5)
    val NebulaGold = Color(0xFFFFC107)

    val StarCore = Color(0xFFFFFBE6)
    val StarGold = Color(0xFFFFD54F)
    val StarAmber = Color(0xFFFFA000)

    val BrightCore = Color(0xFFFFFFFF)
    val BrightCyan = Color(0xFF64FFDA)
    val BrightBlue = Color(0xFF40C4FF)

    val BombBody = Color(0xFF23283B)
    val BombHighlight = Color(0xFF4E5879)
    val BombGlow = Color(0xFFFF3D57)
    val FuseSpark = Color(0xFFFFAB40)

    val BasketRim = Color(0xFFFFD54F)
    val BasketRimHighlight = Color(0xFFFFF3C4)
    val BasketBodyTop = Color(0xFF6D4C41)
    val BasketBodyBottom = Color(0xFF3E2723)
    val BasketWeave = Color(0xFF8D6E63)
    val BasketGlow = Color(0xFFFFB300)

    val CardSurface = Color(0xCC0D1433)
    val CardBorder = Color(0x44FFD54F)
    val ChipSurface = Color(0xAA0C1330)
    val ChipBorder = Color(0x33FFFFFF)
    val TextPrimary = Color(0xFFF8FAFF)
    val TextSecondary = Color(0xFFB5C0E0)
    val AccentGold = Color(0xFFFFD54F)
    val AccentDanger = Color(0xFFFF5252)
    val AccentCyan = Color(0xFF64FFDA)
}
