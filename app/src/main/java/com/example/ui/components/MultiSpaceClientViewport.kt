package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.CardTemplate
import com.example.engine.ClientBoardEntity
import com.example.engine.ClientBoardMode
import com.example.engine.ClientEconomyRule
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientSessionPlayReducer
import com.example.engine.ClientSessionPlayState
import com.example.engine.EphemeralClientSession
import com.example.engine.LoadedObjMesh3D
import com.example.engine.SpatialCoord3D
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.rememberChamferedDuelShape
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val ArenaObsidian = Color(0xFF0A0E17)
private val ArenaSurface = Color(0xFF121826)
private val ArenaMagenta = Color(0xFFE040FB)

fun formatEphemeralBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1.0) "${bytes} B" else String.format("%.1f KB", kb)
}

/**
 * Unified Multi-Dimensional Client Viewport rendering [ClientSessionPlayState] as a genuine,
 * uncluttered TCG tabletop matching [GameClientSkin], complete with themed arena backdrop,
 * opponent face-down hand fan, illustrated [TcgGameCard] board slots, center meridian
 * graveyard/deck/END TURN orb, live [DuelVfxOverlay], and a corner Pause/Menu dialog.
 */
@Composable
fun MultiSpaceClientViewport(
    session: EphemeralClientSession,
    playState: ClientSessionPlayState,
    ephemeralDiskBytes: Long,
    onSwitchRenderSpace: (ClientRenderSpaceMode) -> Unit,
    onExitAndPurge: () -> Unit,
    onSelectAttacker: (String) -> Unit,
    onResolveAttack: (attackerSlotId: String, targetOpponentSlotId: String?) -> Unit,
    onTogglePosture: (String) -> Unit,
    onAdjustElevation3D: (String, Float) -> Unit,
    onTriggerTwistAction: () -> Unit = {},
    onGridCellTap: (row: Int, col: Int) -> Unit = { _, _ -> },
    onSelectLane: (laneIndex: Int) -> Unit = {},
    onGwentAction: (rowKind: Int?, passRound: Boolean) -> Unit = { _, _ -> },
    onRoguelikeEndTurn: () -> Unit = {},
    onDrawCard: () -> Unit = {},
    onEndTurn: () -> Unit = {},
    isPauseMenuOpen: Boolean = false,
    onPauseMenuOpenChange: ((Boolean) -> Unit)? = null,
    skin: GameClientSkin = resolveGameClientSkin(
        clientId = session.clientId,
        displayName = session.clientName,
        manifest = playState.activeManifest ?: session.ruleManifest
    ),
    modifier: Modifier = Modifier
) {
    val activeMode = session.activeRenderSpace
    val manifest = playState.activeManifest ?: session.ruleManifest
    val boardMode = manifest.boardMode
    val selectedSlotId = playState.selectedAttackerSlotId
    val selectedUnit = playState.entities.firstOrNull { it.slotId == selectedSlotId && it.card != null }
    val supportsVerticalElevation = boardMode == ClientBoardMode.STANDARD_ROWS &&
        (ClientRenderSpaceMode.ARENA_3D in session.supportedRenderSpaces ||
            ClientRenderSpaceMode.SPACE_2_5D in session.supportedRenderSpaces)

    var internalShowPauseMenu by remember { mutableStateOf(false) }
    val showPauseMenu = if (onPauseMenuOpenChange != null) isPauseMenuOpen else internalShowPauseMenu
    val setPauseMenuOpen: (Boolean) -> Unit = { open ->
        if (onPauseMenuOpenChange != null) onPauseMenuOpenChange(open) else internalShowPauseMenu = open
    }
    var inspectedBoardCard by remember { mutableStateOf<CardTemplate?>(null) }

    // Reactive DuelVfxOverlay state wired directly to live gameplay events
    var activeBossCutIn by remember(session.sessionId) { mutableStateOf<BossSummonCutInEvent?>(null) }
    var activePhaseBanner by remember(session.sessionId) { mutableStateOf<PhaseSweepBannerEvent?>(null) }
    var activeAttackImpact by remember(session.sessionId) { mutableStateOf<AttackImpactVfxEvent?>(null) }

    var prevOccupiedSlots by remember(session.sessionId) {
        mutableStateOf(
            playState.entities.mapNotNull { e -> e.card?.let { "${e.slotId}:${it.id}" } }.toSet()
        )
    }
    var prevOppLife by remember(session.sessionId) { mutableLongStateOf(playState.opponentLife) }
    var prevPlayerLife by remember(session.sessionId) { mutableLongStateOf(playState.playerLife) }
    var prevTurnNumber by remember(session.sessionId) { mutableIntStateOf(playState.turnNumber) }
    var prevPhase by remember(session.sessionId) { mutableStateOf(playState.currentPhase) }
    var lastAttackerName by remember(session.sessionId) { mutableStateOf("Vanguard") }

    LaunchedEffect(playState.entities) {
        val currentPairs = playState.entities.mapNotNull { e -> e.card?.let { "${e.slotId}:${it.id}" to e } }.toMap()
        val newlyPlaced = currentPairs.filterKeys { it !in prevOccupiedSlots }.values
        val bossEntity = newlyPlaced.firstOrNull { entity ->
            val c = entity.card
            c != null && (c.attack >= 2200 || c.cost >= 5)
        }
        if (bossEntity?.card != null) {
            val c = bossEntity.card
            activeBossCutIn = BossSummonCutInEvent(
                cardName = c.name,
                cardType = c.cardType,
                atkText = c.attack21,
                defText = c.defense21,
                origin = c.cardOrigin,
                linkedCanonCardId = c.linkedCanonCardId,
                accentColor = skin.primaryAccent
            )
        }
        prevOccupiedSlots = currentPairs.keys
    }

    LaunchedEffect(playState.opponentLife, playState.playerLife) {
        val oppDrop = prevOppLife - playState.opponentLife
        val plrDrop = prevPlayerLife - playState.playerLife
        if (oppDrop > 0L) {
            activeAttackImpact = AttackImpactVfxEvent(
                attackerName = lastAttackerName,
                targetLabel = "Opponent ${skin.lifeLabel}",
                damageCallout = "-$oppDrop ${skin.lifeLabel}"
            )
        } else if (plrDrop > 0L) {
            activeAttackImpact = AttackImpactVfxEvent(
                attackerName = "Opponent",
                targetLabel = "Your ${skin.lifeLabel}",
                damageCallout = "-$plrDrop ${skin.lifeLabel}"
            )
        }
        prevOppLife = playState.opponentLife
        prevPlayerLife = playState.playerLife
    }

    LaunchedEffect(playState.turnNumber, playState.currentPhase) {
        if (playState.turnNumber != prevTurnNumber || playState.currentPhase != prevPhase) {
            activePhaseBanner = PhaseSweepBannerEvent(
                phaseTitle = "TURN ${playState.turnNumber} • ${playState.currentPhase.name}",
                phaseCode = playState.currentPhase.code,
                turnNumber = playState.turnNumber.toLong()
            )
            prevTurnNumber = playState.turnNumber
            prevPhase = playState.currentPhase
        }
    }

    val triggerResolvedAttack: (String, String?) -> Unit = { attackerSlot, targetSlot ->
        val attackerCard = playState.entities.firstOrNull { it.slotId == attackerSlot }?.card
        val targetCard = targetSlot?.let { tId -> playState.entities.firstOrNull { it.slotId == tId }?.card }
        if (attackerCard != null) {
            lastAttackerName = attackerCard.name
            if (targetCard != null) {
                activeAttackImpact = AttackImpactVfxEvent(
                    attackerName = attackerCard.name,
                    targetLabel = targetCard.name,
                    damageCallout = "CLASH ${attackerCard.attack}!"
                )
            }
        }
        onResolveAttack(attackerSlot, targetSlot)
    }

    val handleSlotTap: (ClientBoardEntity) -> Unit = { entity ->
        if (entity.isOpponent) {
            if (selectedSlotId != null && entity.card != null) {
                triggerResolvedAttack(selectedSlotId, entity.slotId)
            } else if (entity.card != null) {
                inspectedBoardCard = entity.card
            }
        } else if (entity.card != null) {
            onSelectAttacker(entity.slotId)
        }
    }

    val economyReadout = when (manifest.economy) {
        ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> "Memory: ${if (playState.memoryGauge >= 0) "+${playState.memoryGauge}" else "${playState.memoryGauge}"}"
        ClientEconomyRule.ONE_PIECE_DON -> "DON!!: ${playState.playerResource}/${playState.playerMaxResource}"
        ClientEconomyRule.LOR_SPELL_MANA_BANK -> "Mana: ${playState.playerResource} • Spell: ${playState.bonusResourcePool}/3"
        ClientEconomyRule.YGO_SUMMON_LIMIT -> "Normal Summon: ${playState.normalSummonsUsed}/1"
        ClientEconomyRule.YGO_RUSH_DRAW_5 -> "Rush Summons: ∞ • Draw-5"
        ClientEconomyRule.INSCRYPTION_SACRIFICE_BLOOD -> "Blood: ${playState.bloodAvailable} • Scales: ${playState.scalesBalance}"
        ClientEconomyRule.GWENT_NO_COST_PASS -> "Round ${playState.gwentState?.roundNumber ?: 1}"
        ClientEconomyRule.GRID_PLACEMENT_FREE -> "${manifest.resourceLabel} • Free"
        else -> {
            val epSuffix = if (playState.bonusResourcePool > 0) " • EP: ${playState.bonusResourcePool}" else ""
            "${playState.resourceLabel}: ${playState.playerResource}/${playState.playerMaxResource}$epSuffix"
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("multi_space_client_viewport")
    ) {
        val hasBoundedHeight = constraints.hasBoundedHeight

        // 1. Full-Bleed Themed Tabletop Background
        ThemedTabletopBackground(
            skin = skin,
            modifier = Modifier.matchParentSize()
        )

        // 2. Live Game Surface (Clean, Zero Dev Clutter, Fits on 1 Screen with Zero Scrolling)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (hasBoundedHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top Edge: Opponent Face-Down Hand Fan sits cleanly centered with ZERO overlap
            OpponentHandFan(
                skin = skin,
                cardCount = playState.opponentDeck.size.coerceIn(3, 5),
                modifier = Modifier.fillMaxWidth()
            )

            // Slim Dedicated Utility Strip: Resource readout + optional Signature Twist action button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = if (manifest.twistActionLabel != null) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.Center
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(skin.boardTopColor.copy(alpha = 0.84f))
                        .border(1.dp, skin.primaryAccent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("mounted_rule_twist_ribbon")
                ) {
                    Text(
                        text = economyReadout,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                manifest.twistActionLabel?.let { twistLabel ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(skin.secondaryAccent.copy(alpha = 0.22f))
                            .border(1.1.dp, skin.secondaryAccent, RoundedCornerShape(8.dp))
                            .clickable(enabled = !playState.isFinished, onClick = onTriggerTwistAction)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                            .testTag("signature_twist_action_button")
                    ) {
                        Text(
                            text = twistLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = skin.secondaryAccent,
                            maxLines = 1
                        )
                    }
                }
            }

            // Hero Battler: Centered Clickable Opponent Hero Portrait Shield
            if (boardMode == ClientBoardMode.STANDARD_ROWS && skin.style == GameClientStyle.HERO_TAVERN_BOARD) {
                val heroTargetable = selectedSlotId != null && !playState.hasOpponentFrontline && !playState.isFinished
                HeroPortraitShield(
                    label = "Opponent Hero",
                    life = playState.opponentLife,
                    lifeLabel = skin.lifeLabel,
                    isOpponent = true,
                    skin = skin,
                    isTargetable = heroTargetable,
                    onClick = if (heroTargetable) {
                        { selectedSlotId?.let { triggerResolvedAttack(it, null) } }
                    } else null,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // Active Board Routing wrapped in the matching GameClientSkin
            val boardContainerModifier = if (hasBoundedHeight) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(410.dp)
            }

            when (boardMode) {
                ClientBoardMode.TRIPLE_TRIAD_3X3 -> {
                    Column(
                        modifier = if (hasBoundedHeight) {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        } else Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemedNativeBoardContainer(skin = skin, title = manifest.familyLabel) {
                            TripleTriad3x3Board(
                                playState = playState,
                                onCellTap = onGridCellTap
                            )
                        }
                        CenterMeridianBar(
                            playState = playState,
                            skin = skin,
                            modeLabel = "3x3 GRID",
                            onDirectAttack = {},
                            onDrawCard = onDrawCard,
                            onEndTurn = onEndTurn
                        )
                    }
                }

                ClientBoardMode.TACTICAL_TERRAIN_5X5 -> {
                    Column(
                        modifier = if (hasBoundedHeight) {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        } else Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemedNativeBoardContainer(skin = skin, title = manifest.familyLabel) {
                            TacticalTerrain5x5Board(
                                playState = playState,
                                onCellTap = onGridCellTap
                            )
                        }
                        CenterMeridianBar(
                            playState = playState,
                            skin = skin,
                            modeLabel = "5x5 TERRAIN",
                            onDirectAttack = {},
                            onDrawCard = onDrawCard,
                            onEndTurn = onEndTurn
                        )
                    }
                }

                ClientBoardMode.THREE_LOCATIONS_LANE,
                ClientBoardMode.FOUR_LANE_SCALES -> {
                    Column(
                        modifier = if (hasBoundedHeight) {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        } else Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemedNativeBoardContainer(skin = skin, title = manifest.familyLabel) {
                            LocationAndFourLaneBoard(
                                playState = playState,
                                onSelectLane = onSelectLane
                            )
                        }
                        CenterMeridianBar(
                            playState = playState,
                            skin = skin,
                            modeLabel = "LANE STAGE",
                            onDirectAttack = {},
                            onDrawCard = onDrawCard,
                            onEndTurn = onEndTurn
                        )
                    }
                }

                ClientBoardMode.GWENT_THREE_ROWS -> {
                    Column(
                        modifier = if (hasBoundedHeight) {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        } else Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemedNativeBoardContainer(skin = skin, title = manifest.familyLabel) {
                            GwentThreeRowBoard(
                                playState = playState,
                                onPlayIntoRow = { rowKind -> onGwentAction(rowKind, false) },
                                onPassRound = { onGwentAction(null, true) }
                            )
                        }
                        CenterMeridianBar(
                            playState = playState,
                            skin = skin,
                            modeLabel = "3-ROW SIEGE",
                            onDirectAttack = {},
                            onDrawCard = onDrawCard,
                            onEndTurn = { onGwentAction(null, true) }
                        )
                    }
                }

                ClientBoardMode.ROGUELIKE_INTENT_STAGE -> {
                    Column(
                        modifier = if (hasBoundedHeight) {
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        } else Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemedNativeBoardContainer(skin = skin, title = manifest.familyLabel) {
                            RoguelikeIntentStage(
                                playState = playState,
                                onEndTurn = onRoguelikeEndTurn
                            )
                        }
                        CenterMeridianBar(
                            playState = playState,
                            skin = skin,
                            modeLabel = "SPIRE STAGE",
                            onDirectAttack = {},
                            onDrawCard = onDrawCard,
                            onEndTurn = onRoguelikeEndTurn
                        )
                    }
                }

                ClientBoardMode.STANDARD_ROWS -> {
                    when (activeMode) {
                        ClientRenderSpaceMode.PLAYMAT_2D -> {
                            Playmat2DViewport(
                                playState = playState,
                                skin = skin,
                                onSlotTap = handleSlotTap,
                                onSlotLongPress = { entity -> entity.card?.let { inspectedBoardCard = it } },
                                onDirectAttack = {
                                    selectedSlotId?.let { triggerResolvedAttack(it, null) }
                                },
                                onDrawCard = onDrawCard,
                                onEndTurn = onEndTurn,
                                modifier = boardContainerModifier
                            )
                        }

                        ClientRenderSpaceMode.SPACE_2_5D -> {
                            Space25DViewport(
                                playState = playState,
                                skin = skin,
                                onSlotTap = handleSlotTap,
                                onSlotLongPress = { entity -> entity.card?.let { inspectedBoardCard = it } },
                                onDirectAttack = {
                                    selectedSlotId?.let { triggerResolvedAttack(it, null) }
                                },
                                onDrawCard = onDrawCard,
                                onEndTurn = onEndTurn,
                                modifier = boardContainerModifier
                            )
                        }

                        ClientRenderSpaceMode.ARENA_3D -> {
                            Column(
                                modifier = boardContainerModifier,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Arena3DSpatialViewport(
                                    playState = playState,
                                    skin = skin,
                                    mountedObjMeshes = session.mountedObjMeshes,
                                    onSlotTap = handleSlotTap,
                                    onDirectAttack = {
                                        selectedSlotId?.let { triggerResolvedAttack(it, null) }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                )
                                CenterMeridianBar(
                                    playState = playState,
                                    skin = skin,
                                    modeLabel = "3D SPACE",
                                    onDirectAttack = {
                                        selectedSlotId?.let { triggerResolvedAttack(it, null) }
                                    },
                                    onDrawCard = onDrawCard,
                                    onEndTurn = onEndTurn
                                )
                            }
                        }
                    }
                }
            }

            // Hero Battler: Centered Player Hero Portrait Shield
            if (boardMode == ClientBoardMode.STANDARD_ROWS && skin.style == GameClientStyle.HERO_TAVERN_BOARD) {
                HeroPortraitShield(
                    label = session.clientName.take(18),
                    life = playState.playerLife,
                    lifeLabel = skin.lifeLabel,
                    isOpponent = false,
                    skin = skin,
                    resourceText = "${skin.resourceLabel}: ${playState.playerResource}/${playState.playerMaxResource}",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // Selected Unit Contextual Controls (Standard Rows only)
            if (boardMode == ClientBoardMode.STANDARD_ROWS && selectedUnit != null && !playState.isFinished) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(skin.boardTopColor.copy(alpha = 0.90f))
                        .border(1.2.dp, RadiantGold.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedUnit.card?.name?.take(16).orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = RadiantGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (supportsVerticalElevation) {
                        CompactSpatialActionChip(
                            label = "Elevate",
                            icon = Icons.Default.ArrowUpward,
                            tint = ArenaMagenta,
                            tag = "unit_elevate_button",
                            onClick = { onAdjustElevation3D(selectedUnit.slotId, 0.7f) }
                        )
                        CompactSpatialActionChip(
                            label = "Ground",
                            icon = Icons.Default.ArrowDownward,
                            tint = ElectricCyan,
                            tag = "unit_ground_button",
                            onClick = { onAdjustElevation3D(selectedUnit.slotId, -0.7f) }
                        )
                    }
                    CompactSpatialActionChip(
                        label = if (selectedUnit.isDefenseOrTapped) "ATK" else "DEF",
                        icon = Icons.Default.Shield,
                        tint = EmeraldReady,
                        tag = "unit_posture_button",
                        onClick = { onTogglePosture(selectedUnit.slotId) }
                    )
                    CompactSpatialActionChip(
                        label = "Zoom",
                        icon = Icons.Default.Visibility,
                        tint = skin.primaryAccent,
                        tag = "unit_inspect_button",
                        onClick = { selectedUnit.card?.let { inspectedBoardCard = it } }
                    )
                    val canDirect = !playState.hasOpponentFrontline || selectedUnit.coord3D.y >= 1.2f
                    if (canDirect) {
                        CompactSpatialActionChip(
                            label = "Direct",
                            icon = Icons.Default.Bolt,
                            tint = CrimsonAlert,
                            tag = "unit_direct_attack_button",
                            onClick = { triggerResolvedAttack(selectedUnit.slotId, null) }
                        )
                    }
                }
            }

            // Clean Compact Live Status Line
            if (playState.statusBanner.isNotBlank()) {
                Text(
                    text = playState.statusBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (playState.isFinished) RadiantGold else Color(0xFFE2E8F0),
                    fontWeight = if (playState.isFinished) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("client_viewport_status_text")
                )
            }
        }

        // 3. Live DuelVfxOverlay layered directly over the battlefield
        DuelVfxOverlay(
            effectStack = emptyList(),
            bossCutIn = activeBossCutIn,
            phaseBanner = activePhaseBanner,
            attackImpact = activeAttackImpact,
            onDismissBossCutIn = { activeBossCutIn = null },
            onDismissPhaseBanner = { activePhaseBanner = null },
            onDismissAttackImpact = { activeAttackImpact = null },
            modifier = Modifier.matchParentSize()
        )
    }

    // Pause / Settings Menu Dialog
    if (showPauseMenu) {
        GamePauseMenuDialog(
            session = session,
            playState = playState,
            skin = skin,
            ephemeralDiskBytes = ephemeralDiskBytes,
            onSwitchRenderSpace = onSwitchRenderSpace,
            onExitAndPurge = onExitAndPurge,
            onDismiss = { setPauseMenuOpen(false) }
        )
    }

    // Board Card Zoom Inspection Dialog
    inspectedBoardCard?.let { card ->
        TcgCardZoomDialog(
            card = card,
            skin = skin,
            onDismiss = { inspectedBoardCard = null }
        )
    }
}

@Composable
private fun ThemedNativeBoardContainer(
    skin: GameClientSkin,
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(skin.boardTopColor.copy(alpha = 0.72f))
            .border(1.4.dp, skin.slotBorderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${skin.skinName.uppercase()} • ${title.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = skin.primaryAccent,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        content()
    }
}

@Composable
private fun CompactSpatialActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.18f))
            .border(1.dp, tint.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Playmat2DViewport(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    onSlotTap: (ClientBoardEntity) -> Unit,
    onSlotLongPress: (ClientBoardEntity) -> Unit,
    onDirectAttack: () -> Unit,
    onDrawCard: () -> Unit,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val oppBack = playState.entities.filter { it.isOpponent && it.isBackRow }
    val oppFront = playState.entities.filter { it.isOpponent && !it.isBackRow }
    val plrFront = playState.entities.filter { !it.isOpponent && !it.isBackRow }
    val plrBack = playState.entities.filter { !it.isOpponent && it.isBackRow }

    Column(
        modifier = modifier
            .padding(vertical = 2.dp)
            .testTag("viewport_playmat_2d"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PlaymatCardRow(
            slots = oppBack,
            skin = skin,
            selectedAttackerSlotId = playState.selectedAttackerSlotId,
            onSlotTap = onSlotTap,
            onSlotLongPress = onSlotLongPress,
            isElevated25D = false,
            modifier = Modifier
                .weight(1.0f)
                .fillMaxWidth()
        )
        PlaymatCardRow(
            slots = oppFront,
            skin = skin,
            selectedAttackerSlotId = playState.selectedAttackerSlotId,
            onSlotTap = onSlotTap,
            onSlotLongPress = onSlotLongPress,
            isElevated25D = false,
            modifier = Modifier
                .weight(1.45f)
                .fillMaxWidth()
        )

        CenterMeridianBar(
            playState = playState,
            skin = skin,
            modeLabel = "2D PLAYMAT",
            onDirectAttack = onDirectAttack,
            onDrawCard = onDrawCard,
            onEndTurn = onEndTurn
        )

        PlaymatCardRow(
            slots = plrFront,
            skin = skin,
            selectedAttackerSlotId = playState.selectedAttackerSlotId,
            onSlotTap = onSlotTap,
            onSlotLongPress = onSlotLongPress,
            isElevated25D = false,
            modifier = Modifier
                .weight(1.45f)
                .fillMaxWidth()
        )
        PlaymatCardRow(
            slots = plrBack,
            skin = skin,
            selectedAttackerSlotId = playState.selectedAttackerSlotId,
            onSlotTap = onSlotTap,
            onSlotLongPress = onSlotLongPress,
            isElevated25D = false,
            modifier = Modifier
                .weight(1.0f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun Space25DViewport(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    onSlotTap: (ClientBoardEntity) -> Unit,
    onSlotLongPress: (ClientBoardEntity) -> Unit,
    onDirectAttack: () -> Unit,
    onDrawCard: () -> Unit,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val oppBack = playState.entities.filter { it.isOpponent && it.isBackRow }
    val oppFront = playState.entities.filter { it.isOpponent && !it.isBackRow }
    val plrFront = playState.entities.filter { !it.isOpponent && !it.isBackRow }
    val plrBack = playState.entities.filter { !it.isOpponent && it.isBackRow }

    Column(
        modifier = modifier
            .padding(vertical = 2.dp)
            .testTag("viewport_space_2_5d"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Opponent playmat half tilted in 2.5D perspective
        Column(
            modifier = Modifier
                .weight(2.45f)
                .fillMaxWidth()
                .graphicsLayer {
                    rotationX = 18f
                    cameraDistance = 16f * density
                },
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PlaymatCardRow(
                slots = oppBack,
                skin = skin,
                selectedAttackerSlotId = playState.selectedAttackerSlotId,
                onSlotTap = onSlotTap,
                onSlotLongPress = onSlotLongPress,
                isElevated25D = true,
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxWidth()
            )
            PlaymatCardRow(
                slots = oppFront,
                skin = skin,
                selectedAttackerSlotId = playState.selectedAttackerSlotId,
                onSlotTap = onSlotTap,
                onSlotLongPress = onSlotLongPress,
                isElevated25D = true,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxWidth()
            )
        }

        // Center Meridian stays completely flat and upright for crisp taps
        CenterMeridianBar(
            playState = playState,
            skin = skin,
            modeLabel = "2.5D SPACE",
            onDirectAttack = onDirectAttack,
            onDrawCard = onDrawCard,
            onEndTurn = onEndTurn
        )

        // Player playmat half tilted in 2.5D perspective
        Column(
            modifier = Modifier
                .weight(2.45f)
                .fillMaxWidth()
                .graphicsLayer {
                    rotationX = 18f
                    cameraDistance = 16f * density
                },
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PlaymatCardRow(
                slots = plrFront,
                skin = skin,
                selectedAttackerSlotId = playState.selectedAttackerSlotId,
                onSlotTap = onSlotTap,
                onSlotLongPress = onSlotLongPress,
                isElevated25D = true,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxWidth()
            )
            PlaymatCardRow(
                slots = plrBack,
                skin = skin,
                selectedAttackerSlotId = playState.selectedAttackerSlotId,
                onSlotTap = onSlotTap,
                onSlotLongPress = onSlotLongPress,
                isElevated25D = true,
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PlaymatCardRow(
    slots: List<ClientBoardEntity>,
    skin: GameClientSkin,
    selectedAttackerSlotId: String?,
    onSlotTap: (ClientBoardEntity) -> Unit,
    onSlotLongPress: (ClientBoardEntity) -> Unit,
    isElevated25D: Boolean,
    modifier: Modifier = Modifier
) {
    val hasValidTargetInRow = selectedAttackerSlotId != null && slots.any { it.isOpponent && it.card != null }
    val targetPulseAlpha: Float
    val targetPulseScale: Float
    if (hasValidTargetInRow) {
        val pulseTransition = rememberInfiniteTransition(label = "combatTargetPulse")
        val animAlpha by pulseTransition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "targetAlpha"
        )
        val animScale by pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "targetScale"
        )
        targetPulseAlpha = animAlpha
        targetPulseScale = animScale
    } else {
        targetPulseAlpha = 1f
        targetPulseScale = 1f
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        slots.forEach { entity ->
            val card = entity.card
            val isSelectedAttacker = entity.slotId == selectedAttackerSlotId
            val isValidTarget = selectedAttackerSlotId != null && entity.isOpponent && card != null
            val zoneGlowColor = when {
                isSelectedAttacker -> RadiantGold
                isValidTarget -> CrimsonAlert.copy(alpha = targetPulseAlpha)
                entity.isOpponent -> CrimsonAlert.copy(alpha = 0.42f)
                else -> skin.slotBorderColor.copy(alpha = 0.45f)
            }
            val liftDp = if (isElevated25D && card != null) (-(entity.coord3D.y * 12f) - 2f).dp else 0.dp

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(9.dp))
                    .background(skin.slotFillColor.copy(alpha = if (card != null) 0.25f else 0.48f))
                    .border(
                        width = if (isValidTarget) 2.dp else if (isSelectedAttacker) 1.6.dp else 1.dp,
                        color = zoneGlowColor,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable { onSlotTap(entity) }
                    .testTag("board_slot_${entity.slotId}")
            ) {
                if (card == null) {
                    // Glowing recessed playmat zone reticle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .border(
                                    width = 1.dp,
                                    color = zoneGlowColor.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(3.dp)
                                )
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entity.label,
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace,
                            color = skin.slotBorderColor.copy(alpha = 0.55f),
                            maxLines = 1
                        )
                    }
                } else {
                    if (isElevated25D) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.78f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                        )
                    }
                    TcgGameCard(
                        card = card,
                        skin = skin,
                        isOnField = true,
                        isSelected = isSelectedAttacker,
                        isPlayable = !entity.isOpponent && !entity.hasAttackedThisTurn && !entity.isDefenseOrTapped,
                        isTargetable = isValidTarget,
                        isDefenseOrTapped = entity.isDefenseOrTapped,
                        hasAttacked = entity.hasAttackedThisTurn,
                        isFoil = true,
                        onClick = { onSlotTap(entity) },
                        onLongClick = { onSlotLongPress(entity) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(2.dp)
                            .offset(y = liftDp)
                            .then(
                                if (isElevated25D) {
                                    Modifier.shadow(
                                        elevation = (4 + (entity.coord3D.y * 6)).dp,
                                        shape = RoundedCornerShape(10.dp),
                                        ambientColor = zoneGlowColor,
                                        spotColor = zoneGlowColor
                                    )
                                } else Modifier
                            )
                    )

                    // Pulsing Crimson ⚔ TARGET overlay on valid enemy targets during combat targeting
                    if (isValidTarget) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .zIndex(4f)
                                .graphicsLayer {
                                    scaleX = targetPulseScale
                                    scaleY = targetPulseScale
                                    alpha = targetPulseAlpha
                                }
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFC80028), CrimsonAlert, Color(0xFF9B001C))
                                    )
                                )
                                .border(1.2.dp, RadiantGold, RoundedCornerShape(6.dp))
                                .clickable { onSlotTap(entity) }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                .testTag("combat_target_badge_${entity.slotId}")
                        ) {
                            Text(
                                text = "⚔ TARGET",
                                color = Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class Projected3DPoint(val x: Float, val y: Float, val depth: Float)

@Composable
private fun Arena3DSpatialViewport(
    playState: ClientSessionPlayState,
    skin: GameClientSkin,
    mountedObjMeshes: Map<String, LoadedObjMesh3D> = emptyMap(),
    onSlotTap: (ClientBoardEntity) -> Unit,
    onDirectAttack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var yawDeg by remember { mutableFloatStateOf(16f) }
    var pitchDeg by remember { mutableFloatStateOf(30f) }
    val projectedCenters = remember { mutableStateMapOf<String, Offset>() }
    val shape = rememberChamferedDuelShape(12.dp)

    fun resolveMeshForEntity(card: CardTemplate): LoadedObjMesh3D? {
        if (mountedObjMeshes.isEmpty()) return null
        val cardIdKey = card.id.trim().lowercase()
        val cardNameKey = card.name.trim().lowercase()
        val slugName = cardNameKey.replace(Regex("[^a-z0-9]+"), "_")
        return mountedObjMeshes[cardIdKey]
            ?: mountedObjMeshes[cardNameKey]
            ?: mountedObjMeshes[slugName]
            ?: mountedObjMeshes.entries.firstOrNull { (key, _) ->
                cardNameKey.contains(key) || key.contains(slugName) || cardIdKey.contains(key)
            }?.value
            ?: mountedObjMeshes.values.firstOrNull()
    }

    fun project3D(p: SpatialCoord3D, width: Float, height: Float): Projected3DPoint {
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()
        val cosP = cos(pitchRad).toFloat()
        val sinP = sin(pitchRad).toFloat()

        val x1 = p.x * cosY - p.z * sinY
        val z1 = p.x * sinY + p.z * cosY
        val y2 = p.y * cosP - z1 * sinP
        val z2 = p.y * sinP + z1 * cosP

        val cameraDist = 6.8f
        val safeDepth = (cameraDist + z2).coerceAtLeast(1.2f)
        val fov = minOf(width, height) * 1.15f
        val sx = width * 0.5f + (x1 / safeDepth) * fov
        val sy = height * 0.56f - (y2 / safeDepth) * fov
        return Projected3DPoint(sx, sy, safeDepth)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        skin.boardTopColor.copy(alpha = 0.85f),
                        skin.boardMidColor.copy(alpha = 0.72f),
                        skin.boardBottomColor.copy(alpha = 0.85f)
                    )
                )
            )
            .border(1.4.dp, skin.primaryAccent.copy(alpha = 0.72f), shape)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    yawDeg = (yawDeg + dragAmount.x * 0.35f).coerceIn(-65f, 65f)
                    pitchDeg = (pitchDeg + dragAmount.y * 0.25f).coerceIn(12f, 64f)
                }
            }
            .pointerInput(playState.entities, playState.selectedAttackerSlotId) {
                detectTapGestures { tapOffset ->
                    val hitSlotId = projectedCenters.entries
                        .minByOrNull { (_, pos) -> hypot(pos.x - tapOffset.x, pos.y - tapOffset.y) }
                        ?.takeIf { (_, pos) -> hypot(pos.x - tapOffset.x, pos.y - tapOffset.y) <= 58f }
                        ?.key
                    if (hitSlotId != null) {
                        playState.entities.firstOrNull { it.slotId == hitSlotId }?.let { onSlotTap(it) }
                    } else if (playState.selectedAttackerSlotId != null && !playState.hasOpponentFrontline) {
                        onDirectAttack()
                    }
                }
            }
            .testTag("viewport_arena_3d")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            for (gx in -2..3) {
                val xCoord = gx - 0.5f
                val a = project3D(SpatialCoord3D(xCoord, 0f, -2.0f), w, h)
                val b = project3D(SpatialCoord3D(xCoord, 0f, 2.0f), w, h)
                drawLine(
                    color = skin.primaryAccent.copy(alpha = 0.24f),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = 1.2f
                )
            }
            val zLines = listOf(-2.0f, -1.08f, 0f, 1.08f, 2.0f)
            zLines.forEach { zCoord ->
                val a = project3D(SpatialCoord3D(-2.5f, 0f, zCoord), w, h)
                val b = project3D(SpatialCoord3D(2.5f, 0f, zCoord), w, h)
                val isMeridian = zCoord == 0f
                drawLine(
                    color = if (isMeridian) skin.secondaryAccent.copy(alpha = 0.72f) else skin.primaryAccent.copy(alpha = 0.24f),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = if (isMeridian) 2.5f else 1.2f
                )
            }

            val corners = listOf(-2.5f to -2.0f, 2.5f to -2.0f, -2.5f to 2.0f, 2.5f to 2.0f)
            corners.forEach { (cx, cz) ->
                val basePt = project3D(SpatialCoord3D(cx, 0f, cz), w, h)
                val topPt = project3D(SpatialCoord3D(cx, 1.5f, cz), w, h)
                drawLine(
                    color = RadiantGold.copy(alpha = 0.34f),
                    start = Offset(basePt.x, basePt.y),
                    end = Offset(topPt.x, topPt.y),
                    strokeWidth = 1.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
                drawCircle(color = RadiantGold.copy(alpha = 0.6f), radius = 3.5f, center = Offset(topPt.x, topPt.y))
            }

            val sortedEntities = playState.entities.map { entity ->
                val centerProj = project3D(entity.coord3D, w, h)
                entity to centerProj
            }.sortedByDescending { it.second.depth }

            projectedCenters.clear()

            sortedEntities.forEach { (entity, centerProj) ->
                projectedCenters[entity.slotId] = Offset(centerProj.x, centerProj.y)
                val card = entity.card
                val isSelected = entity.slotId == playState.selectedAttackerSlotId
                val isTargetable = playState.selectedAttackerSlotId != null && entity.isOpponent && card != null

                val halfX = 0.36f
                val halfZ = 0.30f
                val p0 = project3D(SpatialCoord3D(entity.coord3D.x - halfX, 0f, entity.coord3D.z - halfZ), w, h)
                val p1 = project3D(SpatialCoord3D(entity.coord3D.x + halfX, 0f, entity.coord3D.z - halfZ), w, h)
                val p2 = project3D(SpatialCoord3D(entity.coord3D.x + halfX, 0f, entity.coord3D.z + halfZ), w, h)
                val p3 = project3D(SpatialCoord3D(entity.coord3D.x - halfX, 0f, entity.coord3D.z + halfZ), w, h)
                val padPath = Path().apply {
                    moveTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    close()
                }
                val padColor = when {
                    isSelected -> RadiantGold
                    isTargetable -> CrimsonAlert
                    entity.isOpponent -> CrimsonAlert.copy(alpha = 0.42f)
                    else -> skin.primaryAccent.copy(alpha = 0.45f)
                }
                drawPath(path = padPath, color = padColor.copy(alpha = if (card != null) 0.24f else 0.08f))
                drawPath(path = padPath, color = padColor.copy(alpha = 0.58f), style = Stroke(width = 1.2f))

                if (card != null) {
                    val baseY = entity.coord3D.y
                    val prismHeight = if (entity.isDefenseOrTapped) 0.28f else 0.58f

                    if (baseY > 0.05f) {
                        val floorCenter = project3D(SpatialCoord3D(entity.coord3D.x, 0f, entity.coord3D.z), w, h)
                        drawLine(
                            color = ArenaMagenta.copy(alpha = 0.85f),
                            start = Offset(floorCenter.x, floorCenter.y),
                            end = Offset(centerProj.x, centerProj.y),
                            strokeWidth = 2.4f
                        )
                        drawCircle(color = ArenaMagenta, radius = 4f, center = Offset(floorCenter.x, floorCenter.y))
                    }

                    val primaryFace = when {
                        isSelected -> RadiantGold
                        isTargetable -> CrimsonAlert
                        entity.isOpponent -> Color(0xFFFF4D6D)
                        baseY > 0.1f -> ArenaMagenta
                        else -> skin.primaryAccent
                    }

                    val customObjMesh = resolveMeshForEntity(card)
                    if (customObjMesh != null && customObjMesh.vertices.isNotEmpty() && customObjMesh.faces.isNotEmpty()) {
                        val meshScale = if (entity.isDefenseOrTapped) 0.50f else 0.72f
                        val projectedVerts = customObjMesh.vertices.map { v ->
                            project3D(
                                SpatialCoord3D(
                                    x = entity.coord3D.x + v.x * meshScale,
                                    y = baseY + (v.y + 0.5f) * meshScale,
                                    z = entity.coord3D.z + v.z * meshScale
                                ),
                                w,
                                h
                            )
                        }
                        val sortedFaces = customObjMesh.faces
                            .filter { tri -> tri.size >= 3 && tri.all { it in projectedVerts.indices } }
                            .sortedByDescending { tri ->
                                (projectedVerts[tri[0]].depth + projectedVerts[tri[1]].depth + projectedVerts[tri[2]].depth) / 3f
                            }
                        sortedFaces.forEach { tri ->
                            val a = projectedVerts[tri[0]]
                            val b = projectedVerts[tri[1]]
                            val c = projectedVerts[tri[2]]
                            val triPath = Path().apply {
                                moveTo(a.x, a.y)
                                lineTo(b.x, b.y)
                                lineTo(c.x, c.y)
                                close()
                            }
                            drawPath(triPath, color = primaryFace.copy(alpha = 0.36f))
                            drawPath(triPath, color = Color.White.copy(alpha = 0.78f), style = Stroke(width = 1.15f))
                        }
                        val meshCenter = project3D(
                            SpatialCoord3D(entity.coord3D.x, baseY + meshScale * 0.5f, entity.coord3D.z),
                            w,
                            h
                        )
                        projectedCenters[entity.slotId] = Offset(meshCenter.x, meshCenter.y)
                    } else {
                        val b0 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY, entity.coord3D.z - 0.22f), w, h)
                        val b1 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY, entity.coord3D.z - 0.22f), w, h)
                        val b2 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY, entity.coord3D.z + 0.22f), w, h)
                        val b3 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY, entity.coord3D.z + 0.22f), w, h)

                        val t0 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY + prismHeight, entity.coord3D.z - 0.22f), w, h)
                        val t1 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY + prismHeight, entity.coord3D.z - 0.22f), w, h)
                        val t2 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY + prismHeight, entity.coord3D.z + 0.22f), w, h)
                        val t3 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY + prismHeight, entity.coord3D.z + 0.22f), w, h)

                        val frontPath = Path().apply {
                            moveTo(b3.x, b3.y); lineTo(b2.x, b2.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
                        }
                        drawPath(frontPath, color = primaryFace.copy(alpha = 0.42f))
                        drawPath(frontPath, color = primaryFace, style = Stroke(width = 1.6f))

                        val sidePath = Path().apply {
                            moveTo(b2.x, b2.y); lineTo(b1.x, b1.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); close()
                        }
                        drawPath(sidePath, color = primaryFace.copy(alpha = 0.28f))
                        drawPath(sidePath, color = primaryFace.copy(alpha = 0.85f), style = Stroke(width = 1.2f))

                        val topPath = Path().apply {
                            moveTo(t0.x, t0.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
                        }
                        drawPath(topPath, color = primaryFace.copy(alpha = 0.68f))
                        drawPath(topPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.4f))

                        val prismCenter = Offset((b2.x + t0.x) * 0.5f, (b2.y + t0.y) * 0.5f)
                        projectedCenters[entity.slotId] = prismCenter
                    }
                }
            }

            val attackerEntity = playState.entities.firstOrNull { it.slotId == playState.selectedAttackerSlotId && it.card != null }
            if (attackerEntity != null) {
                val startPt = project3D(attackerEntity.coord3D.copy(y = attackerEntity.coord3D.y + 0.55f), w, h)
                val targetEntity = playState.entities.firstOrNull { it.isOpponent && !it.isBackRow && it.card != null }
                val targetCoord = targetEntity?.coord3D?.copy(y = targetEntity.coord3D.y + 0.45f)
                    ?: SpatialCoord3D(0f, 0.4f, -1.85f)
                val endPt = project3D(targetCoord, w, h)
                drawLine(
                    color = RadiantGold,
                    start = Offset(startPt.x, startPt.y),
                    end = Offset(endPt.x, endPt.y),
                    strokeWidth = 3.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
                drawCircle(color = CrimsonAlert, radius = 7f, center = Offset(endPt.x, endPt.y), style = Stroke(width = 2.5f))
            }
        }

        val objSuffix = if (mountedObjMeshes.isNotEmpty()) " • OBJ: ${mountedObjMeshes.size}" else ""
        Text(
            text = "3D SPACE • Orbit (${yawDeg.toInt()}°/${pitchDeg.toInt()}°)$objSuffix",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = skin.primaryAccent,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ArenaObsidian.copy(alpha = 0.78f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ArenaSurface.copy(alpha = 0.9f))
                .border(1.dp, RadiantGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .clickable {
                    yawDeg = 16f
                    pitchDeg = 30f
                }
                .padding(horizontal = 8.dp, vertical = 5.dp)
                .testTag("reset_3d_camera_button")
        ) {
            Icon(Icons.Default.Refresh, contentDescription = "Reset 3D Camera", tint = RadiantGold, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset Camera", style = MaterialTheme.typography.labelSmall, color = RadiantGold, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Tactile Fanned Curved Hand Dock:
 * Renders an overlapping fanned arc of illustrated [TcgGameCard]s.
 * Tapping a card lifts it upward with a golden glow and reveals a floating quick-action bar
 * using the active game's native labels from [GameClientSkin] plus an Inspect eye button
 * opening [TcgCardZoomDialog]. Tapping a lifted card a second time plays it immediately.
 */
@Composable
fun ClientSessionHandDock(
    playState: ClientSessionPlayState,
    supportsElevation: Boolean,
    onPlayCard: (handIndex: Int, toBackRow: Boolean, elevationY: Float) -> Unit,
    onDrawCard: () -> Unit,
    onEndTurn: () -> Unit,
    skin: GameClientSkin = resolveGameClientSkin(
        clientId = playState.clientId,
        displayName = playState.clientName,
        manifest = playState.activeManifest
    ),
    modifier: Modifier = Modifier
) {
    var selectedHandIdx by remember { mutableStateOf<Int?>(null) }
    var deployInAir by remember { mutableStateOf(false) }
    var inspectedHandCard by remember { mutableStateOf<CardTemplate?>(null) }

    val hand = playState.playerHand
    LaunchedEffect(hand.size, playState.turnNumber) {
        if (selectedHandIdx != null && selectedHandIdx !in hand.indices) {
            selectedHandIdx = null
        }
    }

    val economy = playState.activeManifest?.economy
    val selectedCard = selectedHandIdx?.takeIf { it in hand.indices }?.let { hand[it] }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        skin.boardBottomColor.copy(alpha = 0.94f),
                        skin.boardTopColor
                    )
                )
            )
            .padding(top = 2.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating Quick-Action Bar right above the fanned hand when a card is lifted
        AnimatedVisibility(
            visible = selectedCard != null && !playState.isFinished,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            val activeCard = selectedCard
            val activeIdx = selectedHandIdx
            if (activeCard != null && activeIdx != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("hand_floating_action_bar"),
                    shape = RoundedCornerShape(14.dp),
                    color = skin.boardTopColor.copy(alpha = 0.96f),
                    border = BorderStroke(1.3.dp, RadiantGold.copy(alpha = 0.85f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                onPlayCard(activeIdx, false, if (deployInAir && supportsElevation) 0.7f else 0f)
                                selectedHandIdx = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = skin.primaryAccent,
                                contentColor = Color(0xFF060B14)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hand_primary_action_button")
                        ) {
                            Text(
                                text = skin.primaryActionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onPlayCard(activeIdx, true, 0f)
                                selectedHandIdx = null
                            },
                            border = BorderStroke(1.2.dp, skin.secondaryAccent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hand_secondary_action_button")
                        ) {
                            Text(
                                text = skin.secondaryActionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = skin.secondaryAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (supportsElevation) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (deployInAir) ArenaMagenta.copy(alpha = 0.28f) else Color(0xFF1E293B))
                                    .border(1.dp, if (deployInAir) ArenaMagenta else Color(0xFF475569), RoundedCornerShape(10.dp))
                                    .clickable { deployInAir = !deployInAir }
                                    .padding(horizontal = 8.dp)
                                    .testTag("toggle_deploy_air_button")
                            ) {
                                Text(
                                    text = if (deployInAir) "AIR" else "GND",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (deployInAir) ArenaMagenta else Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        IconButton(
                            onClick = { inspectedHandCard = activeCard },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(skin.slotFillColor)
                                .border(1.dp, skin.primaryAccent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                .testTag("hand_inspect_card_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "Inspect ${activeCard.name}",
                                tint = skin.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Overlapping Fanned Arc of Illustrated TcgGameCards (compact 132.dp idle dock height)
        if (hand.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedButton(
                    onClick = onDrawCard,
                    border = BorderStroke(1.2.dp, skin.primaryAccent),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("client_draw_card_button")
                ) {
                    Text(
                        text = "Hand Empty • Tap to Draw from ${skin.deckLabel}",
                        color = skin.primaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                val cardWidth = if (maxWidth < 380.dp) 74.dp else 84.dp
                val count = hand.size
                val mid = (count - 1) / 2f
                val maxAvailableSpread = (maxWidth - cardWidth - 16.dp).coerceAtLeast(0.dp)
                val idealStep = cardWidth * 0.72f
                val step = if (count <= 1) {
                    0.dp
                } else {
                    val fitted = maxAvailableSpread / (count - 1)
                    minOf(idealStep, fitted).coerceAtLeast(40.dp)
                }
                val totalFanWidth = cardWidth + step * (count - 1)
                val needsScroll = totalFanWidth > maxWidth - 8.dp

                val fanContent: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .width(if (needsScroll) totalFanWidth + 24.dp else maxWidth)
                            .height(124.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        hand.forEachIndexed { idx, card ->
                            val isLifted = selectedHandIdx == idx
                            val isFreeOrGrid = economy in setOf(
                                ClientEconomyRule.GRID_PLACEMENT_FREE,
                                ClientEconomyRule.GWENT_NO_COST_PASS,
                                ClientEconomyRule.YGO_RUSH_DRAW_5,
                                ClientEconomyRule.DIGIMON_MEMORY_GAUGE,
                                ClientEconomyRule.INSCRYPTION_SACRIFICE_BLOOD
                            ) || playState.selectedHandIndexForTwist != null
                            val effectiveCost = ClientSessionPlayReducer.effectiveCardCost(card, playState)
                            val canPlay = !playState.isFinished && (
                                isFreeOrGrid ||
                                    playState.playerResource >= effectiveCost ||
                                    economy == ClientEconomyRule.YGO_SUMMON_LIMIT
                                )

                            val t = idx - mid
                            val xOffset = step * t
                            val arcDropDp = (t * t * 3.0f).coerceAtMost(15f).dp
                            val targetYOffset = if (isLifted) (-22).dp else arcDropDp
                            val targetRot = if (isLifted) 0f else (t * 5.0f).coerceIn(-15f, 15f)

                            val animatedY by animateDpAsState(
                                targetValue = targetYOffset,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "handCardLift_$idx"
                            )
                            val animatedRot by animateFloatAsState(
                                targetValue = targetRot,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "handCardAngle_$idx"
                            )

                            TcgGameCard(
                                card = card,
                                skin = skin,
                                isOnField = false,
                                isSelected = isLifted || playState.selectedHandIndexForTwist == idx,
                                isPlayable = canPlay && !isLifted,
                                isFoil = true,
                                onClick = {
                                    if (!playState.isFinished) {
                                        if (selectedHandIdx == idx) {
                                            // Second tap on lifted card plays it immediately
                                            onPlayCard(idx, false, if (deployInAir && supportsElevation) 0.7f else 0f)
                                            selectedHandIdx = null
                                        } else {
                                            selectedHandIdx = idx
                                        }
                                    }
                                },
                                onLongClick = {
                                    inspectedHandCard = card
                                },
                                modifier = Modifier
                                    .width(cardWidth)
                                    .offset(x = xOffset, y = animatedY)
                                    .zIndex(if (isLifted) 100f else idx.toFloat())
                                    .graphicsLayer {
                                        rotationZ = animatedRot
                                        scaleX = if (isLifted) 1.09f else 1f
                                        scaleY = if (isLifted) 1.09f else 1f
                                    }
                                    .testTag("client_hand_card_$idx")
                            )
                        }
                    }
                }

                if (needsScroll) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        fanContent()
                    }
                } else {
                    fanContent()
                }
            }
        }
    }

    // Full-Size Card Zoom Inspection Dialog from Hand
    inspectedHandCard?.let { card ->
        val cardIdx = hand.indexOfFirst { it.id == card.id }
        TcgCardZoomDialog(
            card = card,
            skin = skin,
            primaryActionLabel = if (cardIdx >= 0 && !playState.isFinished) skin.primaryActionLabel else null,
            onPrimaryAction = if (cardIdx >= 0 && !playState.isFinished) {
                {
                    onPlayCard(cardIdx, false, if (deployInAir && supportsElevation) 0.7f else 0f)
                    selectedHandIdx = null
                }
            } else null,
            onDismiss = { inspectedHandCard = null }
        )
    }
}
