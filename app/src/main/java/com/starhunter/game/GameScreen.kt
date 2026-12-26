package com.starhunter.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun StarHunterGameScreen(
    storage: GameStorage,
    soundEffects: SoundEffects
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var phase by remember { mutableStateOf(GamePhase.START) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(storage.getHighScore()) }
    var isNewRecord by remember { mutableStateOf(false) }
    var soundEnabled by remember {
        mutableStateOf(storage.isSoundEnabled().also { soundEffects.enabled = it })
    }
    var level by remember { mutableIntStateOf(1) }
    var speedMultiplier by remember { mutableFloatStateOf(1f) }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var elapsedPlayTime by remember { mutableFloatStateOf(0f) }
    var spawnTimer by remember { mutableFloatStateOf(0f) }
    var nextItemId by remember { mutableLongStateOf(1L) }

    // Basket normalized X position (0f..1f)
    var basketX by remember { mutableFloatStateOf(0.5f) }
    var basketTargetX by remember { mutableFloatStateOf(0.5f) }
    var catchFlash by remember { mutableFloatStateOf(0f) }

    // Bomb hit sequence (brief shake + red flash before Game Over card)
    var isExploding by remember { mutableStateOf(false) }
    var explosionTimer by remember { mutableFloatStateOf(0f) }
    var screenFlash by remember { mutableFloatStateOf(0f) }
    var screenShake by remember { mutableFloatStateOf(0f) }

    val items = remember { mutableStateListOf<FallingItem>() }
    val particles = remember { mutableStateListOf<Particle>() }
    val popups = remember { mutableStateListOf<FloatingPopup>() }

    // Ambient twinkling background starfield
    val bgStars = remember {
        List(58) {
            BgStar(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 2.2f + 0.8f,
                baseAlpha = Random.nextFloat() * 0.55f + 0.25f,
                twinkleSpeed = Random.nextFloat() * 2.8f + 1.2f,
                phase = Random.nextFloat() * (2f * PI.toFloat()),
                driftSpeed = Random.nextFloat() * 0.018f + 0.004f
            )
        }
    }

    val basketWidthPx = with(density) { 98.dp.toPx() }
    val basketHeightPx = with(density) { 40.dp.toPx() }
    val starRadiusPx = with(density) { 18.dp.toPx() }
    val brightStarRadiusPx = with(density) { 16.dp.toPx() }
    val bombRadiusPx = with(density) { 18.dp.toPx() }
    val bottomMarginPx = with(density) { 96.dp.toPx() }

    fun spawnParticles(
        originX: Float,
        originY: Float,
        color: Color,
        secondaryColor: Color,
        count: Int,
        speed: Float
    ) {
        repeat(count) { i ->
            val angle = (2f * PI.toFloat() * i / count) + (Random.nextFloat() - 0.5f) * 0.45f
            val v = speed * (0.45f + Random.nextFloat() * 0.85f)
            particles.add(
                Particle(
                    x = originX,
                    y = originY,
                    vx = cos(angle) * v,
                    vy = sin(angle) * v - speed * 0.15f,
                    color = if (i % 2 == 0) color else secondaryColor,
                    radius = Random.nextFloat() * 5f + 3f,
                    life = 0f,
                    maxLife = 0.42f + Random.nextFloat() * 0.28f
                )
            )
        }
    }

    fun startNewGame() {
        items.clear()
        particles.clear()
        popups.clear()
        score = 0
        level = 1
        speedMultiplier = 1f
        isNewRecord = false
        elapsedPlayTime = 0f
        spawnTimer = 0.25f
        basketX = 0.5f
        basketTargetX = 0.5f
        catchFlash = 0f
        isExploding = false
        explosionTimer = 0f
        screenFlash = 0f
        screenShake = 0f
        phase = GamePhase.PLAYING
    }

    fun toggleSound() {
        soundEnabled = !soundEnabled
        soundEffects.enabled = soundEnabled
        storage.setSoundEnabled(soundEnabled)
    }

    // Main 60+ fps game loop synced to display refresh rate
    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastFrameNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastFrameNanos = frameNanos
                animTime += dt

                // Smoothly decay visual feedback values
                catchFlash = (catchFlash - dt * 3.4f).coerceAtLeast(0f)
                screenFlash = (screenFlash - dt * 2.8f).coerceAtLeast(0f)
                screenShake = (screenShake - dt * 38f).coerceAtLeast(0f)

                val w = canvasSize.width.toFloat()
                val h = canvasSize.height.toFloat()

                // Update particles regardless of phase so bursts finish cleanly
                var pi = particles.size - 1
                while (pi >= 0) {
                    val p = particles[pi]
                    val nextLife = p.life + dt
                    if (nextLife >= p.maxLife) {
                        particles.removeAt(pi)
                    } else {
                        particles[pi] = p.copy(
                            x = p.x + p.vx * dt,
                            y = p.y + p.vy * dt,
                            vy = p.vy + 460f * dt,
                            life = nextLife
                        )
                    }
                    pi--
                }

                // Update floating score popups
                var ui = popups.size - 1
                while (ui >= 0) {
                    val pop = popups[ui]
                    val nextLife = pop.life + dt
                    if (nextLife >= pop.maxLife) {
                        popups.removeAt(ui)
                    } else {
                        popups[ui] = pop.copy(
                            y = pop.y - 115f * dt,
                            life = nextLife
                        )
                    }
                    ui--
                }

                if (phase == GamePhase.PLAYING && w > 0f && h > 0f) {
                    if (isExploding) {
                        explosionTimer += dt
                        if (explosionTimer >= 0.42f) {
                            isExploding = false
                            if (score > highScore) {
                                highScore = score
                                storage.saveHighScore(score)
                                isNewRecord = true
                            }
                            phase = GamePhase.GAME_OVER
                        }
                    } else {
                        elapsedPlayTime += dt

                        // Progressive speed & level scaling
                        val targetMult = (1f + score * 0.017f + elapsedPlayTime * 0.014f)
                            .coerceAtMost(2.55f)
                        speedMultiplier = targetMult
                        level = 1 + ((speedMultiplier - 1f) / 0.22f).toInt()

                        // Smooth basket tracking clamped cleanly inside screen bounds
                        val halfBasketNorm = (basketWidthPx * 0.52f) / w
                        val clampedTarget = basketTargetX.coerceIn(halfBasketNorm, 1f - halfBasketNorm)
                        val followRate = (dt * 26f).coerceAtMost(1f)
                        basketX += (clampedTarget - basketX) * followRate

                        // Spawn falling items with gradually decreasing interval
                        spawnTimer -= dt
                        if (spawnTimer <= 0f) {
                            val baseInterval = 0.88f / (1f + (speedMultiplier - 1f) * 0.68f)
                            spawnTimer = baseInterval.coerceIn(0.35f, 0.90f) *
                                (0.85f + Random.nextFloat() * 0.30f)

                            val bombChance = (0.17f + (speedMultiplier - 1f) * 0.13f)
                                .coerceIn(0.17f, 0.38f)
                            val roll = Random.nextFloat()
                            val type = when {
                                roll < bombChance -> ItemType.BOMB
                                roll < bombChance + 0.13f -> ItemType.BRIGHT_STAR
                                else -> ItemType.STAR
                            }

                            // Avoid overlapping spawns near the top of the screen
                            var candidateX = 0.10f + Random.nextFloat() * 0.80f
                            repeat(6) {
                                val tooClose = items.any { it.y < 0.16f && abs(it.x - candidateX) < 0.14f }
                                if (!tooClose) return@repeat
                                candidateX = 0.10f + Random.nextFloat() * 0.80f
                            }

                            val itemSpeedFactor = when (type) {
                                ItemType.STAR -> 0.92f + Random.nextFloat() * 0.24f
                                ItemType.BRIGHT_STAR -> 1.15f + Random.nextFloat() * 0.20f
                                ItemType.BOMB -> 0.96f + Random.nextFloat() * 0.26f
                            }

                            items.add(
                                FallingItem(
                                    id = nextItemId++,
                                    type = type,
                                    x = candidateX,
                                    y = -0.06f,
                                    speedFactor = itemSpeedFactor,
                                    rotation = Random.nextFloat() * 360f,
                                    rotationSpeed = (if (Random.nextBoolean()) 1f else -1f) *
                                        (35f + Random.nextFloat() * 55f),
                                    phase = Random.nextFloat() * 6.28f
                                )
                            )
                        }

                        // Move items & check basket collisions
                        val basketCenterX = basketX * w
                        val basketTopY = h - bottomMarginPx - basketHeightPx
                        val baseFallSpeedPxPerSec = h * 0.34f * speedMultiplier

                        var idx = items.size - 1
                        while (idx >= 0) {
                            val item = items[idx]
                            val itemYNorm = item.y + (baseFallSpeedPxPerSec * item.speedFactor * dt) / h
                            val itemPxX = item.x * w
                            val itemPxY = itemYNorm * h
                            val itemRadius = when (item.type) {
                                ItemType.STAR -> starRadiusPx
                                ItemType.BRIGHT_STAR -> brightStarRadiusPx
                                ItemType.BOMB -> bombRadiusPx
                            }

                            val dx = abs(itemPxX - basketCenterX)
                            val insideVerticalCatch =
                                itemPxY + itemRadius * 0.55f >= basketTopY &&
                                    itemPxY - itemRadius * 0.45f <= basketTopY + basketHeightPx * 0.72f

                            val horizontalThreshold = if (item.type == ItemType.BOMB) {
                                // Forgiving hitbox on bombs so edge grazes feel fair
                                basketWidthPx * 0.38f + itemRadius * 0.42f
                            } else {
                                // Slightly generous hitbox on stars
                                basketWidthPx * 0.50f + itemRadius * 0.55f
                            }

                            if (insideVerticalCatch && dx <= horizontalThreshold) {
                                items.removeAt(idx)
                                when (item.type) {
                                    ItemType.STAR -> {
                                        score += 1
                                        catchFlash = 1f
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        soundEffects.playStar()
                                        spawnParticles(
                                            originX = itemPxX,
                                            originY = basketTopY + 4f,
                                            color = GameColors.StarGold,
                                            secondaryColor = GameColors.StarCore,
                                            count = 12,
                                            speed = 230f
                                        )
                                        popups.add(
                                            FloatingPopup(
                                                text = "+1",
                                                x = itemPxX,
                                                y = basketTopY - 12f,
                                                color = GameColors.StarGold,
                                                life = 0f,
                                                maxLife = 0.65f
                                            )
                                        )
                                    }

                                    ItemType.BRIGHT_STAR -> {
                                        score += 3
                                        catchFlash = 1f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        soundEffects.playBrightStar()
                                        spawnParticles(
                                            originX = itemPxX,
                                            originY = basketTopY + 4f,
                                            color = GameColors.BrightCyan,
                                            secondaryColor = GameColors.BrightCore,
                                            count = 18,
                                            speed = 300f
                                        )
                                        popups.add(
                                            FloatingPopup(
                                                text = "+3",
                                                x = itemPxX,
                                                y = basketTopY - 16f,
                                                color = GameColors.BrightCyan,
                                                life = 0f,
                                                maxLife = 0.78f
                                            )
                                        )
                                    }

                                    ItemType.BOMB -> {
                                        isExploding = true
                                        explosionTimer = 0f
                                        screenFlash = 1f
                                        screenShake = 22f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        soundEffects.playBomb()
                                        spawnParticles(
                                            originX = itemPxX,
                                            originY = itemPxY,
                                            color = GameColors.BombGlow,
                                            secondaryColor = GameColors.FuseSpark,
                                            count = 30,
                                            speed = 460f
                                        )
                                        break
                                    }
                                }
                            } else if (itemYNorm > 1.09f) {
                                items.removeAt(idx)
                            } else {
                                items[idx] = item.copy(
                                    y = itemYNorm,
                                    rotation = (item.rotation + item.rotationSpeed * dt) % 360f
                                )
                            }
                            idx--
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        GameColors.SpaceTop,
                        GameColors.SpaceMid,
                        GameColors.SpaceBottom
                    )
                )
            )
            .onSizeChanged { canvasSize = it }
            .pointerInput(phase, isExploding) {
                if (phase != GamePhase.PLAYING || isExploding) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (size.width > 0) {
                        basketTargetX = down.position.x / size.width.toFloat()
                    }
                    while (true) {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.pressed } ?: break
                        if (size.width > 0) {
                            basketTargetX = active.position.x / size.width.toFloat()
                        }
                        active.consume()
                    }
                }
            }
    ) {
        // Main game canvas (background nebula, stars, falling items, basket, particles)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shakeOffsetX = if (screenShake > 0.1f) {
                sin(animTime * 95f) * screenShake
            } else 0f
            val shakeOffsetY = if (screenShake > 0.1f) {
                cos(animTime * 80f) * screenShake * 0.5f
            } else 0f

            // Subtle cosmic nebula clouds
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GameColors.NebulaPurple.copy(alpha = 0.17f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.24f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.18f, h * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GameColors.NebulaBlue.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.62f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.85f, h * 0.62f)
            )

            // Ambient twinkling drifting stars
            for (s in bgStars) {
                val yNorm = (s.y + animTime * s.driftSpeed) % 1f
                val twinkle = 0.5f + 0.5f * sin(animTime * s.twinkleSpeed + s.phase)
                val alpha = (s.baseAlpha * (0.4f + 0.6f * twinkle)).coerceIn(0.08f, 0.9f)
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = s.radius,
                    center = Offset(s.x * w, yNorm * h)
                )
            }

            // Falling stars & bombs
            for (item in items) {
                val cx = item.x * w + shakeOffsetX
                val cy = item.y * h + shakeOffsetY
                val pulse = 0.5f + 0.5f * sin(animTime * 5.2f + item.phase)
                when (item.type) {
                    ItemType.STAR -> drawGlowingStar(
                        center = Offset(cx, cy),
                        radius = starRadiusPx,
                        rotationDeg = item.rotation,
                        isBright = false,
                        pulse = pulse
                    )
                    ItemType.BRIGHT_STAR -> drawGlowingStar(
                        center = Offset(cx, cy),
                        radius = brightStarRadiusPx,
                        rotationDeg = item.rotation,
                        isBright = true,
                        pulse = pulse
                    )
                    ItemType.BOMB -> drawGlowingBomb(
                        center = Offset(cx, cy),
                        radius = bombRadiusPx,
                        timeSec = animTime,
                        phase = item.phase
                    )
                }
            }

            // Basket (drawn during gameplay & frozen under game over card)
            if (phase != GamePhase.START) {
                val basketCenterX = basketX * w + shakeOffsetX
                val basketTopY = h - bottomMarginPx - basketHeightPx + shakeOffsetY
                drawStarBasket(
                    centerX = basketCenterX,
                    topY = basketTopY,
                    basketWidth = basketWidthPx,
                    basketHeight = basketHeightPx,
                    catchFlash = catchFlash
                )
            }

            // Explosion / sparkle particles
            for (p in particles) {
                val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
                val alpha = 1f - progress
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - progress * 0.45f),
                    center = Offset(p.x + shakeOffsetX, p.y + shakeOffsetY)
                )
            }

            // Floating +1 / +3 score popups
            for (pop in popups) {
                val progress = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val alpha = (1f - progress).coerceIn(0f, 1f)
                val layout = textMeasurer.measure(
                    text = pop.text,
                    style = TextStyle(
                        color = pop.color.copy(alpha = alpha),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        pop.x - layout.size.width / 2f,
                        pop.y - layout.size.height / 2f
                    )
                )
            }

            // Red impact flash when hitting a bomb
            if (screenFlash > 0.01f) {
                drawRect(
                    color = GameColors.BombGlow.copy(alpha = screenFlash * 0.38f)
                )
            }
        }

        // Top HUD during gameplay
        if (phase == GamePhase.PLAYING) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudChip(
                        label = "النقاط",
                        value = score.toString(),
                        accent = GameColors.AccentGold
                    )
                    HudChip(
                        label = "الأعلى",
                        value = maxOf(highScore, score).toString(),
                        accent = GameColors.AccentCyan
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HudChip(
                            label = "المستوى",
                            value = level.toString(),
                            accent = Color(0xFFB39DDB)
                        )
                        SoundToggleButton(
                            enabled = soundEnabled,
                            onClick = { toggleSound() }
                        )
                    }
                }
            }

            // Gentle touch hint fading out after first 2.8 seconds
            AnimatedVisibility(
                visible = elapsedPlayTime < 2.8f && !isExploding,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(500)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GameColors.ChipSurface)
                        .border(1.dp, GameColors.ChipBorder, RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "اسحب يمينًا ويسارًا لتحريك السلة",
                        color = GameColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Start Screen
        AnimatedVisibility(
            visible = phase == GamePhase.START,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                // Sound button in top corner
                SoundToggleButton(
                    enabled = soundEnabled,
                    onClick = { toggleSound() },
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated Hero Emblem (Glowing Star + Basket)
                    Canvas(modifier = Modifier.size(150.dp)) {
                        val pulse = 0.5f + 0.5f * sin(animTime * 3.6f)
                        drawGlowingStar(
                            center = Offset(size.width * 0.5f, size.height * 0.36f),
                            radius = size.minDimension * 0.21f,
                            rotationDeg = sin(animTime * 1.4f) * 10f,
                            isBright = false,
                            pulse = pulse
                        )
                        drawStarBasket(
                            centerX = size.width * 0.5f,
                            topY = size.height * 0.68f,
                            basketWidth = size.width * 0.62f,
                            basketHeight = size.height * 0.24f,
                            catchFlash = 0.2f + 0.25f * pulse
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "صياد النجوم",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GameColors.AccentGold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "اجمع النجوم المضيئة وتجنّب القنابل!",
                        fontSize = 16.sp,
                        color = GameColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // High Score pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GameColors.CardSurface)
                            .border(1.dp, GameColors.CardBorder, RoundedCornerShape(50))
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStarIcon(color = GameColors.AccentGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "أعلى نتيجة: $highScore",
                            color = GameColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Compact Legend Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(GameColors.CardSurface)
                            .border(1.dp, GameColors.ChipBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendItem(label = "نجمة  +1") {
                            Canvas(modifier = Modifier.size(28.dp)) {
                                drawGlowingStar(
                                    center = center,
                                    radius = size.minDimension * 0.34f,
                                    rotationDeg = 0f,
                                    isBright = false,
                                    pulse = 0.4f
                                )
                            }
                        }
                        LegendItem(label = "ساطعة  +3") {
                            Canvas(modifier = Modifier.size(28.dp)) {
                                drawGlowingStar(
                                    center = center,
                                    radius = size.minDimension * 0.32f,
                                    rotationDeg = 0f,
                                    isBright = true,
                                    pulse = 0.6f
                                )
                            }
                        }
                        LegendItem(label = "قنبلة = خسارة") {
                            Canvas(modifier = Modifier.size(28.dp)) {
                                drawGlowingBomb(
                                    center = Offset(center.x, center.y + 2f),
                                    radius = size.minDimension * 0.30f,
                                    timeSec = animTime,
                                    phase = 0f
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Start Game Button
                    Button(
                        onClick = { startNewGame() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(30.dp),
                                ambientColor = GameColors.AccentGold,
                                spotColor = GameColors.AccentGold
                            ),
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GameColors.AccentGold,
                            contentColor = Color(0xFF1A1400)
                        )
                    ) {
                        Text(
                            text = "ابدأ اللعب",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = phase == GamePhase.GAME_OVER,
            enter = fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.9f),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99030612))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(GameColors.CardSurface)
                        .border(1.5.dp, GameColors.CardBorder, RoundedCornerShape(28.dp))
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "انتهت اللعبة",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GameColors.AccentDanger
                    )

                    if (isNewRecord) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GameColors.AccentGold.copy(alpha = 0.2f))
                                .border(1.dp, GameColors.AccentGold, RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "رقم قياسي جديد!",
                                color = GameColors.AccentGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    StatRow(
                        label = "نتيجتك",
                        value = score.toString(),
                        valueColor = GameColors.AccentGold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StatRow(
                        label = "أعلى نتيجة",
                        value = highScore.toString(),
                        valueColor = GameColors.AccentCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    StatRow(
                        label = "المستوى الذي وصلته",
                        value = level.toString(),
                        valueColor = Color(0xFFB39DDB)
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    Button(
                        onClick = { startNewGame() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GameColors.AccentGold,
                            contentColor = Color(0xFF1A1400)
                        )
                    ) {
                        Text(
                            text = "إعادة اللعب",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, GameColors.ChipBorder, RoundedCornerShape(24.dp))
                            .clickable {
                                items.clear()
                                particles.clear()
                                popups.clear()
                                phase = GamePhase.START
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "الرئيسية",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GameColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudChip(
    label: String,
    value: String,
    accent: Color
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GameColors.ChipSurface)
            .border(1.dp, GameColors.ChipBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = GameColors.TextSecondary
        )
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
    }
}

@Composable
private fun SoundToggleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(GameColors.ChipSurface)
            .border(1.dp, GameColors.ChipBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val color = if (enabled) GameColors.AccentGold else GameColors.TextSecondary.copy(alpha = 0.6f)
            val speaker = Path().apply {
                moveTo(w * 0.14f, h * 0.36f)
                lineTo(w * 0.36f, h * 0.36f)
                lineTo(w * 0.60f, h * 0.18f)
                lineTo(w * 0.60f, h * 0.82f)
                lineTo(w * 0.36f, h * 0.64f)
                lineTo(w * 0.14f, h * 0.64f)
                close()
            }
            drawPath(speaker, color = color)

            if (enabled) {
                drawArc(
                    color = color,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.45f, h * 0.25f),
                    size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.50f),
                    style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                )
            } else {
                drawLine(
                    color = GameColors.AccentDanger,
                    start = Offset(w * 0.68f, h * 0.30f),
                    end = Offset(w * 0.92f, h * 0.70f),
                    strokeWidth = w * 0.10f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = GameColors.AccentDanger,
                    start = Offset(w * 0.92f, h * 0.30f),
                    end = Offset(w * 0.68f, h * 0.70f),
                    strokeWidth = w * 0.10f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    label: String,
    icon: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(
            text = label,
            fontSize = 12.sp,
            color = GameColors.TextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun MiniStarIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = buildStarPath(
            center = center,
            outerRadius = min(size.width, size.height) * 0.48f,
            innerRadius = min(size.width, size.height) * 0.22f
        )
        drawPath(path, color = color)
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x55121B42))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = GameColors.TextSecondary
        )
        Text(
            text = value,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
    }
}
