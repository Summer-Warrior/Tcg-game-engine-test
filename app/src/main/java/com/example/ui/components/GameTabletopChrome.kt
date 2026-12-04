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
import androidx.compose.material.icons.filled.Layers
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
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientSessionPlayState
import com.example.engine.EphemeralClientSession
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DuelArenaAtmosphere
import com.example.ui.theme.ElectricCyan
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
            .height(42.dp)
            .testTag("opponent_hand_fan"),
        contentAlignment = Alignment.TopCenter
    ) {
        for (i in 0 until visibleCount) {
            val mid = (visibleCount - 1) / 2f
            val offsetIndex = i - mid
            val xShift = (offsetIndex * 34f).dp
            val yDrop = (offsetIndex * offsetIndex * 2.4f).dp
            val rotDeg = -offsetIndex * 8.5f

            TcgCardBack(
                skin = skin,
                modifier = Modifier
                    .width(42.dp)
                    .offset(x = xShift, y = (-16).dp + yDrop)
                    .graphicsLayer {
                        rotationZ = rotDeg
                    }
            )
        }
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
