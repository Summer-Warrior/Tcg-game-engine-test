package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.ClientBoardMode
import com.example.engine.ClientEconomyRule
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientSessionPlayState
import com.example.engine.EphemeralClientSession
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DuelArenaAtmosphere
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HolographicArenaFloorCanvas
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RadiantGold

/**
 * Full-bleed themed tabletop background matching the active [GameClientSkin].
 * Uses [HolographicArenaFloorCanvas] for Cyber Duel Disk & Stadium modes, and custom
 * textured wood/stone/tavern/tactical/spire playmat canvases for other TCG archetypes.
 */
@Composable
fun ThemedTabletopBackground(
    skin: GameClientSkin,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (skin.style) {
            GameClientStyle.CYBER_DUEL_DISK -> {
                HolographicArenaFloorCanvas(
                    atmosphere = DuelArenaAtmosphere.BATTLE_CITY_STADIUM,
                    modifier = Modifier.fillMaxSize()
                )
            }

            GameClientStyle.STADIUM_ENERGY_MAT -> {
                HolographicArenaFloorCanvas(
                    atmosphere = DuelArenaAtmosphere.BATTLE_CITY_STADIUM,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                skin.boardTopColor.copy(alpha = 0.45f),
                                skin.boardMidColor.copy(alpha = 0.25f),
                                skin.boardBottomColor.copy(alpha = 0.45f)
                            )
                        )
                    )
                    // Glossy tournament stadium center rings
                    val r = size.minDimension * 0.36f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                skin.secondaryAccent.copy(alpha = 0.24f),
                                skin.primaryAccent.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = r * 1.4f
                        ),
                        radius = r * 1.4f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = skin.primaryAccent.copy(alpha = 0.35f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5f)
                    )
                    drawLine(
                        color = skin.secondaryAccent.copy(alpha = 0.32f),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 2f
                    )
                }
            }

            GameClientStyle.PLANAR_TABLETOP,
            GameClientStyle.HERO_TAVERN_BOARD,
            GameClientStyle.TACTICAL_LANE_STAGE,
            GameClientStyle.SPIRE_ROGUELIKE_STAGE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f

                    // Warm textured tabletop / stone / tavern base gradient
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(skin.boardTopColor, skin.boardMidColor, skin.boardBottomColor)
                        )
                    )

                    // Subtle plank/stone grain strata
                    val bands = 14
                    for (i in 0..bands) {
                        val y = (h / bands) * i
                        val lineAlpha = if (i % 2 == 0) 0.08f else 0.04f
                        drawLine(
                            color = skin.primaryAccent.copy(alpha = lineAlpha),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = if (skin.style == GameClientStyle.HERO_TAVERN_BOARD) 2.2f else 1.1f
                        )
                    }

                    // Warm lantern / hearth / planar center glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                skin.primaryAccent.copy(alpha = 0.16f),
                                skin.secondaryAccent.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.65f
                        ),
                        radius = size.minDimension * 0.65f,
                        center = Offset(cx, cy)
                    )

                    // Geometric playmat border inlay
                    val pad = 12.dp.toPx()
                    drawRoundRect(
                        color = skin.slotBorderColor.copy(alpha = 0.28f),
                        topLeft = Offset(pad, pad),
                        size = Size(w - pad * 2f, h - pad * 2f),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    // Center meridian engraving & diamond medallion
                    drawLine(
                        color = skin.primaryAccent.copy(alpha = 0.25f),
                        start = Offset(pad, cy),
                        end = Offset(w - pad, cy),
                        strokeWidth = 1.5f
                    )
                    val mSize = size.minDimension * 0.13f
                    val diamond = Path().apply {
                        moveTo(cx, cy - mSize)
                        lineTo(cx + mSize, cy)
                        lineTo(cx, cy + mSize)
                        lineTo(cx - mSize, cy)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        color = skin.primaryAccent.copy(alpha = 0.12f)
                    )
                    drawPath(
                        path = diamond,
                        color = skin.primaryAccent.copy(alpha = 0.32f),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * Opponent Face-Down Hand Fan: 3 to 5 angled [TcgCardBack] cards peeking from the top edge.
 */
@Composable
fun OpponentHandFan(
    skin: GameClientSkin,
    cardCount: Int,
    modifier: Modifier = Modifier
) {
    val visibleCount = cardCount.coerceIn(3, 5)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .testTag("opponent_hand_fan"),
        contentAlignment = Alignment.TopCenter
    ) {
        for (i in 0 until visibleCount) {
            val mid = (visibleCount - 1) / 2f
            val offsetIndex = i - mid
            val xShift = (offsetIndex * 32f).dp
            val yDrop = (offsetIndex * offsetIndex * 2.0f).dp
            val rotDeg = -offsetIndex * 8.0f

            TcgCardBack(
                skin = skin,
                modifier = Modifier
                    .width(38.dp)
                    .offset(x = xShift, y = (-16).dp + yDrop)
                    .graphicsLayer {
                        rotationZ = rotDeg
                    }
            )
        }
    }
}

/**
 * Adaptive Top-of-Table HUD that morphs into an authentic scoreboard matching [skin.style],
 * with a clean integrated Pause / Menu (☰) button so nothing overlaps [OpponentHandFan].
 */
@Composable
fun AdaptiveGameTopHud(
    playState: ClientSessionPlayState,
    startingLife: Long,
    skin: GameClientSkin,
    onOpenMenu: () -> Unit,
    hostName: String = playState.clientName,
    opponentName: String = "Opponent AI",
    modifier: Modifier = Modifier
) {
    val safeStartingLife = startingLife.coerceAtLeast(1L)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("adaptive_game_top_hud_${skin.style.name.lowercase()}")
    ) {
        when (skin.style) {
            GameClientStyle.CYBER_DUEL_DISK -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DuelDiskLpCounterBar(
                        hostName = hostName,
                        opponentName = opponentName,
                        hostLife = playState.playerLife,
                        opponentLife = playState.opponentLife,
                        startingLife = safeStartingLife,
                        turnNumber = playState.turnNumber.toLong(),
                        activePhaseCode = playState.currentPhase.code,
                        accentColor = skin.primaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    HudMenuButton(
                        accentColor = skin.primaryAccent,
                        bgColor = skin.boardTopColor,
                        onClick = onOpenMenu
                    )
                }
            }

            GameClientStyle.PLANAR_TABLETOP -> {
                PlanarTabletopTopHud(
                    playState = playState,
                    skin = skin,
                    onOpenMenu = onOpenMenu
                )
            }

            GameClientStyle.STADIUM_ENERGY_MAT -> {
                StadiumEnergyTopHud(
                    playState = playState,
                    startingLife = safeStartingLife,
                    skin = skin,
                    onOpenMenu = onOpenMenu
                )
            }

            GameClientStyle.HERO_TAVERN_BOARD -> {
                HeroTavernTopHud(
                    playState = playState,
                    skin = skin,
                    onOpenMenu = onOpenMenu
                )
            }

            GameClientStyle.TACTICAL_LANE_STAGE -> {
                TacticalLaneTopHud(
                    playState = playState,
                    skin = skin,
                    onOpenMenu = onOpenMenu
                )
            }

            GameClientStyle.SPIRE_ROGUELIKE_STAGE -> {
                SpireRoguelikeTopHud(
                    playState = playState,
                    startingLife = safeStartingLife,
                    skin = skin,
                    onOpenMenu = onOpenMenu
                )
            }
        }
    }
}

@Composable
private fun HudMenuButton(
    accentColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor.copy(alpha = 0.90f))
            .border(1.3.dp, accentColor.copy(alpha = 0.80f), CircleShape)
            .testTag("game_pause_menu_button")
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Open Game Menu",
            tint = accentColor,
            modifier = Modifier.size(21.dp)
        )
    }
}

/**
 * PLANAR_TABLETOP: Warm dark wood/brass Planar Life Header with ornate diamond LIFE shields,
 * center Turn/Phase medallion, and glowing 5-color WUBRG Mana pip indicators.
 */
@Composable
private fun PlanarTabletopTopHud(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    onOpenMenu: () -> Unit
) {
    val brass = Color(0xFFD4A75A)
    val parchment = Color(0xFFF3E4C6)
    val wubrgColors = listOf(
        "W" to Color(0xFFFFF5CC),
        "U" to Color(0xFF38BDF8),
        "B" to Color(0xFFC084FC),
        "R" to Color(0xFFF87171),
        "G" to Color(0xFF4ADE80)
    )
    val litPipCount = playState.playerResource.coerceIn(0, 5)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF261A10), Color(0xFF1A120B), Color(0xFF261A10))
                )
            )
            .border(1.4.dp, brass.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("planar_life_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Player Ornate Diamond LIFE Shield
        PlanarDiamondLifeShield(
            label = "YOU",
            life = playState.playerLife,
            accent = brass,
            fillTop = Color(0xFF3E2D1C),
            fillBottom = Color(0xFF1E150D),
            testTagId = "planar_player_life"
        )

        // Center Turn/Phase Medallion + Glowing WUBRG Mana Pips
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF120C07))
                    .border(1.dp, brass.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "TURN ${playState.turnNumber}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = brass
                )
                Text(
                    text = "•",
                    fontSize = 10.sp,
                    color = parchment.copy(alpha = 0.6f)
                )
                Text(
                    text = playState.currentPhase.code.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = parchment
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                wubrgColors.forEachIndexed { idx, (code, pipColor) ->
                    val isLit = idx < litPipCount
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLit) pipColor.copy(alpha = 0.92f) else Color(0xFF17110C)
                            )
                            .border(
                                width = if (isLit) 1.3.dp else 1.dp,
                                color = if (isLit) Color.White else pipColor.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    ) {
                        Text(
                            text = code,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isLit) Color(0xFF120D08) else pipColor.copy(alpha = 0.6f)
                        )
                    }
                }
                Text(
                    text = "${playState.playerResource}/${playState.playerMaxResource}",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = parchment.copy(alpha = 0.9f),
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }

        // Opponent Ornate Diamond LIFE Shield
        PlanarDiamondLifeShield(
            label = "FOE",
            life = playState.opponentLife,
            accent = Color(0xFFE05A6D),
            fillTop = Color(0xFF3E1820),
            fillBottom = Color(0xFF1E0D11),
            testTagId = "planar_opponent_life"
        )

        HudMenuButton(
            accentColor = brass,
            bgColor = Color(0xFF1E150D),
            onClick = onOpenMenu
        )
    }
}

@Composable
private fun PlanarDiamondLifeShield(
    label: String,
    life: Long,
    accent: Color,
    fillTop: Color,
    fillBottom: Color,
    testTagId: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(50.dp)
            .testTag(testTagId)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.46f
            val ry = size.height * 0.46f
            val diamond = Path().apply {
                moveTo(cx, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
            drawPath(
                path = diamond,
                brush = Brush.verticalGradient(listOf(fillTop, fillBottom))
            )
            drawPath(
                path = diamond,
                color = accent,
                style = Stroke(width = 2.dp.toPx())
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = life.toString(),
                fontSize = 14.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = "$label LIFE",
                fontSize = 6.5.sp,
                lineHeight = 7.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

/**
 * STADIUM_ENERGY_MAT: Glossy tournament scoreboard showing visual Prize / Security / Life Shield
 * pip orbs (lit vs broken) for Player vs Opponent, plus active Energy / DON!! counter.
 */
@Composable
private fun StadiumEnergyTopHud(
    playState: ClientSessionPlayState,
    startingLife: Long,
    skin: GameClientSkin,
    onOpenMenu: () -> Unit
) {
    val manifest = playState.activeManifest
    val isSmallPipScale = startingLife in 1L..8L
    val totalPips = if (isSmallPipScale) startingLife.toInt().coerceIn(3, 6) else 5
    val playerLit = if (isSmallPipScale) {
        playState.playerLife.toInt().coerceIn(0, totalPips)
    } else {
        ((playState.playerLife.toFloat() / startingLife.toFloat()) * totalPips)
            .toInt()
            .coerceIn(0, totalPips)
    }
    val oppLit = if (isSmallPipScale) {
        playState.opponentLife.toInt().coerceIn(0, totalPips)
    } else {
        ((playState.opponentLife.toFloat() / startingLife.toFloat()) * totalPips)
            .toInt()
            .coerceIn(0, totalPips)
    }
    val energyShortLabel = when (manifest?.economy) {
        ClientEconomyRule.ONE_PIECE_DON -> "DON!!"
        ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> "MEM"
        else -> "ENERGY"
    }
    val energyValueText = when (manifest?.economy) {
        ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> if (playState.memoryGauge >= 0) "+${playState.memoryGauge}" else "${playState.memoryGauge}"
        else -> "${playState.playerResource}/${playState.playerMaxResource}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF10385E), Color(0xFF071B30))
                )
            )
            .border(1.4.dp, skin.secondaryAccent.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("stadium_scoreboard_hud"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Player Prize / Security / Shield Orbs
        StadiumShieldOrbCluster(
            label = "YOU • ${playState.playerLife} ${skin.lifeLabel.take(6)}",
            totalPips = totalPips,
            litPips = playerLit,
            litColor = skin.primaryAccent,
            alignEnd = false,
            modifier = Modifier.weight(1f)
        )

        // Center Glossy Energy / DON!! Counter
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(skin.primaryAccent.copy(alpha = 0.28f), Color(0xFF061526))
                    )
                )
                .border(1.2.dp, skin.primaryAccent, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = energyShortLabel,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = skin.primaryAccent,
                maxLines = 1
            )
            Text(
                text = energyValueText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = "T${playState.turnNumber}",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = skin.secondaryAccent,
                maxLines = 1
            )
        }

        // Opponent Prize / Security / Shield Orbs
        StadiumShieldOrbCluster(
            label = "FOE • ${playState.opponentLife} ${skin.lifeLabel.take(6)}",
            totalPips = totalPips,
            litPips = oppLit,
            litColor = Color(0xFFFF5A79),
            alignEnd = true,
            modifier = Modifier.weight(1f)
        )

        HudMenuButton(
            accentColor = skin.secondaryAccent,
            bgColor = Color(0xFF082038),
            onClick = onOpenMenu
        )
    }
}

@Composable
private fun StadiumShieldOrbCluster(
    label: String,
    totalPips: Int,
    litPips: Int,
    litColor: Color,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until totalPips) {
                val isLit = i < litPips
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLit) {
                                Brush.radialGradient(listOf(Color.White, litColor))
                            } else {
                                Brush.radialGradient(listOf(Color(0xFF16273B), Color(0xFF09131F)))
                            }
                        )
                        .border(
                            width = if (isLit) 1.2.dp else 1.dp,
                            color = if (isLit) Color.White else Color(0xFF475569).copy(alpha = 0.7f),
                            shape = CircleShape
                        )
                )
            }
        }
    }
}

/**
 * HERO_TAVERN_BOARD: Slim warm tavern turn/phase bar with glowing blue Mana Crystal pips,
 * keeping Hero HP exclusively on the centered clickable [HeroPortraitShield]s.
 */
@Composable
private fun HeroTavernTopHud(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    onOpenMenu: () -> Unit
) {
    val maxCrystals = playState.playerMaxResource.coerceIn(1, 10)
    val activeCrystals = playState.playerResource.coerceIn(0, maxCrystals)
    val sapphire = Color(0xFF38BDF8)
    val deepSapphire = Color(0xFF1D4ED8)
    val tavernGold = Color(0xFFFFCA45)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF2D1D11), Color(0xFF1D130B), Color(0xFF2D1D11))
                )
            )
            .border(1.4.dp, tavernGold.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("hero_tavern_top_hud"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Turn / Phase Tavern Emblem
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF140C07))
                .border(1.dp, tavernGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TURN ${playState.turnNumber}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = tavernGold
            )
            Text(
                text = playState.currentPhase.code.uppercase(),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        // Glowing Sapphire Mana Crystals
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "MANA ${playState.playerResource}/${playState.playerMaxResource}",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = sapphire
                )
                if (playState.bonusResourcePool > 0) {
                    Text(
                        text = "• SPELL ${playState.bonusResourcePool}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = tavernGold
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until maxCrystals) {
                    val lit = i < activeCrystals
                    Box(
                        modifier = Modifier
                            .size(width = 13.dp, height = 15.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (lit) {
                                    Brush.verticalGradient(listOf(Color(0xFFBAE6FD), sapphire, deepSapphire))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                                }
                            )
                            .border(
                                width = if (lit) 1.1.dp else 0.8.dp,
                                color = if (lit) Color.White else sapphire.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }

        HudMenuButton(
            accentColor = tavernGold,
            bgColor = Color(0xFF21150D),
            onClick = onOpenMenu
        )
    }
}

/**
 * TACTICAL_LANE_STAGE: Crisp tactical scoreboard showing P1 vs P2 points/lanes/cards
 * and a centered Turn / Round badge.
 */
@Composable
private fun TacticalLaneTopHud(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    onOpenMenu: () -> Unit
) {
    val gwent = playState.gwentState
    val lanes = playState.locationLanes
    val grid = playState.gridCells

    val (p1Score, p2Score, metricLabel, centerTop, centerBottom) = when {
        gwent != null -> {
            TacticalHudValues(
                p1 = gwent.playerTotal().toString(),
                p2 = gwent.opponentTotal().toString(),
                metric = "PWR",
                centerTop = "ROUND ${gwent.roundNumber}",
                centerBottom = "WINS ${gwent.playerRoundsWon} - ${gwent.opponentRoundsWon}"
            )
        }
        lanes.isNotEmpty() -> {
            val p1Wins = lanes.count { it.playerTotalPower() > it.opponentTotalPower() }
            val p2Wins = lanes.count { it.opponentTotalPower() > it.playerTotalPower() }
            TacticalHudValues(
                p1 = "$p1Wins",
                p2 = "$p2Wins",
                metric = "LANES",
                centerTop = "TURN ${playState.turnNumber}",
                centerBottom = if (playState.activeManifest?.boardMode == ClientBoardMode.FOUR_LANE_SCALES) {
                    "SCALES ${if (playState.scalesBalance >= 0) "+${playState.scalesBalance}" else "${playState.scalesBalance}"}"
                } else {
                    "3 LOCATIONS"
                }
            )
        }
        grid.isNotEmpty() && playState.activeManifest?.boardMode == ClientBoardMode.TRIPLE_TRIAD_3X3 -> {
            val p1Cards = grid.count { it.ownerPlayer == 1 } + playState.playerHand.size
            val p2Cards = grid.count { it.ownerPlayer == 2 } + playState.opponentDeck.size.coerceAtMost(5)
            TacticalHudValues(
                p1 = p1Cards.toString(),
                p2 = p2Cards.toString(),
                metric = "CARDS",
                centerTop = "TURN ${playState.turnNumber}",
                centerBottom = "3×3 GRID"
            )
        }
        else -> {
            TacticalHudValues(
                p1 = playState.playerLife.toString(),
                p2 = playState.opponentLife.toString(),
                metric = skin.lifeLabel.take(6).uppercase(),
                centerTop = "TURN ${playState.turnNumber}",
                centerBottom = playState.currentPhase.code.uppercase()
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF0E1B26), Color(0xFF142636), Color(0xFF1F141D))
                )
            )
            .border(1.3.dp, skin.primaryAccent.copy(alpha = 0.78f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("tactical_scoreboard_hud"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // P1 Score Tile
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(skin.primaryAccent.copy(alpha = 0.14f))
                .border(1.dp, skin.primaryAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "P1",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = skin.primaryAccent
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = p1Score,
                    fontSize = 15.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
                Text(
                    text = metricLabel,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = skin.primaryAccent.copy(alpha = 0.85f)
                )
            }
        }

        // Center Turn / Round Badge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF091119))
                .border(1.dp, skin.secondaryAccent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = centerTop,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = skin.secondaryAccent,
                maxLines = 1
            )
            Text(
                text = centerBottom,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
        }

        // P2 Score Tile
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(CrimsonAlert.copy(alpha = 0.14f))
                .border(1.dp, CrimsonAlert.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = p2Score,
                    fontSize = 15.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
                Text(
                    text = metricLabel,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF8A9B)
                )
            }
            Text(
                text = "P2",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFFF6B81)
            )
        }

        HudMenuButton(
            accentColor = skin.primaryAccent,
            bgColor = Color(0xFF0C141E),
            onClick = onOpenMenu
        )
    }
}

private data class TacticalHudValues(
    val p1: String,
    val p2: String,
    val metric: String,
    val centerTop: String,
    val centerBottom: String
)

/**
 * SPIRE_ROGUELIKE_STAGE: Dark dungeon encounter header with Player HP, active Block shield count,
 * enemy vitality/turn summary, and a glowing circular Energy orb.
 */
@Composable
private fun SpireRoguelikeTopHud(
    playState: ClientSessionPlayState,
    startingLife: Long,
    skin: GameClientSkin,
    onOpenMenu: () -> Unit
) {
    val rl = playState.roguelikeState
    val block = rl?.playerBlock ?: 0
    val hpRatio = (playState.playerLife.toFloat() / startingLife.toFloat()).coerceIn(0f, 1f)
    val tealShield = Color(0xFF5EEAD4)
    val emberGold = Color(0xFFFFB74D)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1F1129), Color(0xFF140B1A), Color(0xFF251226))
                )
            )
            .border(1.4.dp, skin.primaryAccent.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("spire_roguelike_top_hud"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Glowing Circular Energy Orb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFF1A8), emberGold, Color(0xFFB45309))
                    )
                )
                .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                .testTag("spire_energy_orb")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${playState.playerResource}/${playState.playerMaxResource}",
                    fontSize = 11.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF1A0D04),
                    maxLines = 1
                )
                Text(
                    text = "ENG",
                    fontSize = 6.5.sp,
                    lineHeight = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF3E1C06)
                )
            }
        }

        // Player HP + Vitality Bar + Active Block Shield Count
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Player HP",
                        tint = skin.primaryAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${playState.playerLife}/$startingLife HP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Active Block Shield Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tealShield.copy(alpha = if (block > 0) 0.24f else 0.10f))
                        .border(
                            width = 1.dp,
                            color = tealShield.copy(alpha = if (block > 0) 0.95f else 0.45f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("spire_block_shield_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Active Block",
                        tint = tealShield,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$block BLK",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = if (block > 0) Color.White else tealShield.copy(alpha = 0.75f)
                    )
                }
            }

            // Dungeon HP Bar + Enemy / Turn Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0A050E))
                        .border(0.8.dp, skin.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hpRatio.coerceAtLeast(0.03f))
                            .height(6.dp)
                            .background(Brush.horizontalGradient(listOf(CrimsonAlert, skin.primaryAccent)))
                    )
                }
                Text(
                    text = if (rl != null) "FOE ${rl.enemyHp}/${rl.enemyMaxHp}" else "T${playState.turnNumber}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = EmeraldReady,
                    maxLines = 1
                )
            }
        }

        HudMenuButton(
            accentColor = skin.primaryAccent,
            bgColor = Color(0xFF170D20),
            onClick = onOpenMenu
        )
    }
}

/**
 * Centered clickable Opponent / Player Hero Portrait Shield with live HP for Hero Battler modes.
 */
@Composable
fun HeroPortraitShield(
    label: String,
    life: Long,
    lifeLabel: String,
    isOpponent: Boolean,
    skin: GameClientSkin,
    isTargetable: Boolean = false,
    resourceText: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shieldAccent = when {
        isTargetable -> CrimsonAlert
        isOpponent -> Color(0xFFFF6B7D)
        else -> skin.primaryAccent
    }
    val shieldShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 28.dp,
        bottomEnd = 28.dp
    )

    Row(
        modifier = modifier
            .testTag(if (isOpponent) "opponent_hero_shield" else "player_hero_shield")
            .clip(shieldShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (isOpponent) Color(0xFF3E1820) else Color(0xFF172B47),
                        Color(0xFF101219)
                    )
                )
            )
            .border(
                width = if (isTargetable) 2.4.dp else 1.5.dp,
                color = shieldAccent,
                shape = shieldShape
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(shieldAccent.copy(alpha = 0.24f), CircleShape)
                .border(1.2.dp, shieldAccent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isTargetable) Icons.Default.Bolt else Icons.Default.Shield,
                contentDescription = label,
                tint = if (isTargetable) RadiantGold else shieldAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Column {
            Text(
                text = if (isTargetable) "TAP TO STRIKE HERO" else label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isTargetable) RadiantGold else Color.White.copy(alpha = 0.82f),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            if (!resourceText.isNullOrBlank()) {
                Text(
                    text = resourceText,
                    fontSize = 10.sp,
                    color = skin.primaryAccent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (isOpponent) Color(0xFFFF526B) else Color(0xFF2EA8FF),
                            if (isOpponent) Color(0xFF991122) else Color(0xFF0E458A)
                        )
                    ),
                    CircleShape
                )
                .border(1.4.dp, Color.White, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$life $lifeLabel",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

/**
 * Tactile Center Meridian Bar:
 * - Left: Graveyard / Discard / Trash pile with live count
 * - Center: Glowing combat / phase bar (tappable for Direct Attack when enemy frontline is open)
 * - Right: Interactive Deck Stack (tap to draw) next to an iconic glowing circular END TURN / PASS TURN orb
 */
@Composable
fun CenterMeridianBar(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    modeLabel: String,
    onDirectAttack: () -> Unit,
    onDrawCard: () -> Unit,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canDirectAttack = playState.selectedAttackerSlotId != null && !playState.hasOpponentFrontline && !playState.isFinished
    val infiniteTransition = rememberInfiniteTransition(label = "meridianOrbPulse")
    val orbPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "endTurnPulse"
    )
    val endTurnLabel = if (skin.style == GameClientStyle.TACTICAL_LANE_STAGE) "PASS\nTURN" else "END\nTURN"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left: Tactile Graveyard / Discard Pile
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(52.dp)
                .height(54.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(skin.slotFillColor.copy(alpha = 0.85f))
                .border(1.2.dp, skin.slotBorderColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(3.dp)
                .testTag("meridian_graveyard_pile")
        ) {
            Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = skin.graveyardLabel,
                tint = skin.secondaryAccent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${playState.playerGraveyardCount}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = skin.graveyardLabel.take(6),
                color = skin.secondaryAccent,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Center: Glowing Combat / Phase Bar (Tappable for Direct Attack)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (canDirectAttack) {
                        Brush.horizontalGradient(
                            listOf(
                                CrimsonAlert.copy(alpha = 0.35f),
                                CrimsonAlert.copy(alpha = 0.68f),
                                CrimsonAlert.copy(alpha = 0.35f)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                skin.boardTopColor.copy(alpha = 0.78f),
                                skin.primaryAccent.copy(alpha = 0.22f),
                                skin.boardTopColor.copy(alpha = 0.78f)
                            )
                        )
                    }
                )
                .border(
                    width = if (canDirectAttack) 2.dp else 1.2.dp,
                    color = if (canDirectAttack) CrimsonAlert else skin.primaryAccent.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp)
                )
                .then(
                    if (canDirectAttack) Modifier.clickable(onClick = onDirectAttack) else Modifier
                )
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .testTag(if (canDirectAttack) "meridian_direct_attack_button" else "meridian_phase_bar")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (canDirectAttack) "⚡ DIRECT ATTACK!" else "TURN ${playState.turnNumber} • ${playState.currentPhase.code}",
                    color = if (canDirectAttack) Color.White else skin.primaryAccent,
                    fontSize = if (canDirectAttack) 12.sp else 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
                Text(
                    text = if (canDirectAttack) "Tap to strike opponent ${skin.lifeLabel}" else "$modeLabel • OPP ${skin.graveyardLabel} ${playState.opponentGraveyardCount}",
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right: Interactive Deck Stack (tap to draw) + Glowing Circular END TURN Orb
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TcgCardBack(
                skin = skin,
                countBadge = playState.playerDeck.size,
                label = skin.deckLabel.take(5),
                onClick = if (!playState.isFinished) onDrawCard else null,
                modifier = Modifier
                    .width(42.dp)
                    .testTag("meridian_deck_stack_button")
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .drawBehind {
                        drawCircle(
                            color = skin.secondaryAccent.copy(alpha = 0.28f * orbPulse),
                            radius = size.minDimension * 0.56f
                        )
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                skin.secondaryAccent,
                                skin.primaryAccent.copy(alpha = 0.88f),
                                skin.boardTopColor
                            )
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    .clickable(enabled = !playState.isFinished, onClick = onEndTurn)
                    .testTag("meridian_end_turn_orb")
            ) {
                Text(
                    text = endTurnLabel,
                    color = Color(0xFF070B14),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Clean Pause / Menu Dialog housing 2D / 2.5D / 3D space switching, ephemeral temp telemetry,
 * and Exit Duel & Purge Temp controls so dev chrome stays off the live tabletop.
 */
@Composable
fun GamePauseMenuDialog(
    session: EphemeralClientSession,
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    ephemeralDiskBytes: Long,
    onSwitchRenderSpace: (ClientRenderSpaceMode) -> Unit,
    onExitAndPurge: () -> Unit,
    onDismiss: () -> Unit
) {
    val manifest = playState.activeManifest ?: session.ruleManifest
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
                .testTag("game_pause_menu_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, skin.primaryAccent.copy(alpha = 0.8f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.clientName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${skin.skinName} • ${manifest.familyLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = skin.primaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pause_menu_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Menu",
                            tint = Color.White
                        )
                    }
                }

                // 2D / 2.5D / 3D Viewport Mode Switcher
                if (manifest.boardMode == ClientBoardMode.STANDARD_ROWS) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = null,
                                tint = skin.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "VIEWPORT PERSPECTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ClientRenderSpaceMode.entries
                                .filter { it in session.supportedRenderSpaces }
                                .forEach { mode ->
                                    val isSelected = mode == session.activeRenderSpace
                                    val pillBg by animateColorAsState(
                                        targetValue = if (isSelected) skin.primaryAccent.copy(alpha = 0.24f) else ObsidianCard,
                                        label = "pauseSpaceBg"
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(pillBg)
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) skin.primaryAccent else Color(0xFF334155),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSwitchRenderSpace(mode) }
                                            .padding(horizontal = 6.dp, vertical = 8.dp)
                                            .testTag("render_space_mode_${mode.name}")
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (isSelected) skin.primaryAccent else Color(0xFF94A3B8),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                        }
                    }
                }

                // Ephemeral Temp Cache Info Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, RadiantGold.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "EPHEMERAL SESSION STORAGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadiantGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Temp: ${formatEphemeralBytes(ephemeralDiskBytes)} (${session.loadedScripts.size} scripts + rules) • Auto-Wipes on Exit",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.testTag("ephemeral_temp_badge")
                        )
                        Text(
                            text = "${skin.deckLabel}: ${playState.playerDeck.size}  •  ${skin.graveyardLabel}: ${playState.playerGraveyardCount}  •  Turn ${playState.turnNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }

                // Resume & Exit Purge Buttons (48dp touch targets)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pause_menu_resume_button"),
                        border = BorderStroke(1.dp, skin.primaryAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume Duel",
                            tint = skin.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Resume Duel", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onExitAndPurge()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAlert.copy(alpha = 0.22f),
                            contentColor = CrimsonAlert
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .border(1.2.dp, CrimsonAlert.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .testTag("exit_client_purge_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Exit Duel and Purge Temp",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Exit Duel & Purge Temp",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
