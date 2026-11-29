package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
 * Unified Multi-Dimensional Client Viewport rendering the exact same [ClientSessionPlayState]
 * across 2D Playmat, 2.5D Elevated Isometric Space, and Interactive 3D Spatial Arena.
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

    val handleSlotTap: (ClientBoardEntity) -> Unit = { entity ->
        if (entity.isOpponent) {
            if (selectedSlotId != null && entity.card != null) {
                onResolveAttack(selectedSlotId, entity.slotId)
            }
        } else if (entity.card != null) {
            onSelectAttacker(entity.slotId)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ArenaObsidian)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Control Header: Render Space Switcher Pill (for STANDARD_ROWS) or Board Mode Badge + Exit/Purge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (boardMode == ClientBoardMode.STANDARD_ROWS) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaSurface)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ClientRenderSpaceMode.entries
                        .filter { it in session.supportedRenderSpaces }
                        .forEach { mode ->
                            val isSelected = mode == activeMode
                            val pillBg by animateColorAsState(
                                targetValue = if (isSelected) ElectricCyan.copy(alpha = 0.24f) else Color.Transparent,
                                label = "spacePillBg"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(pillBg)
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) ElectricCyan else Color.Transparent,
                                        shape = RoundedCornerShape(7.dp)
                                    )
                                    .clickable { onSwitchRenderSpace(mode) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("render_space_mode_${mode.name}")
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) ElectricCyan else Color(0xFF94A3B8)
                                )
                            }
                        }
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaSurface)
                        .border(1.dp, ArenaMagenta.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = manifest.familyLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = ArenaMagenta
                    )
                }
            }

            Button(
                onClick = onExitAndPurge,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAlert.copy(alpha = 0.2f),
                    contentColor = CrimsonAlert
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .border(1.dp, CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .testTag("exit_client_purge_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Exit Client and Purge Temp",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Exit Client (Purge Temp)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Ephemeral Disk Telemetry Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ArenaSurface)
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Temp: ${formatEphemeralBytes(ephemeralDiskBytes)} (${session.loadedScripts.size} scripts + rules) • Auto-Wipes on Exit",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = RadiantGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ephemeral_temp_badge")
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Deck ${playState.playerDeck.size} • GY ${playState.playerGraveyardCount}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = ElectricCyan,
                fontWeight = FontWeight.Bold
            )
        }

        // Thin 1-Line Mounted Rule & Twist Ribbon
        val economyReadout = when (manifest.economy) {
            ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> "Memory: ${if (playState.memoryGauge >= 0) "+${playState.memoryGauge}" else "${playState.memoryGauge}"}"
            ClientEconomyRule.ONE_PIECE_DON -> "DON!!: ${playState.playerResource}/${playState.playerMaxResource}"
            ClientEconomyRule.LOR_SPELL_MANA_BANK -> "Mana: ${playState.playerResource} • Spell Mana: ${playState.bonusResourcePool}/3"
            ClientEconomyRule.YGO_SUMMON_LIMIT -> "Normal Summon: ${playState.normalSummonsUsed}/1"
            ClientEconomyRule.YGO_RUSH_DRAW_5 -> "Rush Summons: ∞ • Draw-to-5"
            ClientEconomyRule.INSCRYPTION_SACRIFICE_BLOOD -> "Blood: ${playState.bloodAvailable} • Scales: ${playState.scalesBalance}"
            ClientEconomyRule.GWENT_NO_COST_PASS -> "Round ${playState.gwentState?.roundNumber ?: 1} • No Cost"
            ClientEconomyRule.GRID_PLACEMENT_FREE -> "${manifest.resourceLabel} • Free Placement"
            else -> {
                val epSuffix = if (playState.bonusResourcePool > 0) " • EP: ${playState.bonusResourcePool}" else ""
                "${playState.resourceLabel}: ${playState.playerResource}/${playState.playerMaxResource}$epSuffix"
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF10192D))
                .border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("mounted_rule_twist_ribbon"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${manifest.familyLabel} • $economyReadout",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            manifest.twistActionLabel?.let { twistLabel ->
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ArenaMagenta.copy(alpha = 0.22f))
                        .border(1.dp, ArenaMagenta, RoundedCornerShape(7.dp))
                        .clickable(enabled = !playState.isFinished, onClick = onTriggerTwistAction)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("signature_twist_action_button")
                ) {
                    Text(
                        text = twistLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        // Active Board Routing: STANDARD_ROWS uses 2D/2.5D/3D switcher; Spatial/Video-Game modes use dedicated playmats
        when (boardMode) {
            ClientBoardMode.TRIPLE_TRIAD_3X3 -> {
                TripleTriad3x3Board(
                    playState = playState,
                    onCellTap = onGridCellTap
                )
            }
            ClientBoardMode.TACTICAL_TERRAIN_5X5 -> {
                TacticalTerrain5x5Board(
                    playState = playState,
                    onCellTap = onGridCellTap
                )
            }
            ClientBoardMode.THREE_LOCATIONS_LANE,
            ClientBoardMode.FOUR_LANE_SCALES -> {
                LocationAndFourLaneBoard(
                    playState = playState,
                    onSelectLane = onSelectLane
                )
            }
            ClientBoardMode.GWENT_THREE_ROWS -> {
                GwentThreeRowBoard(
                    playState = playState,
                    onPlayIntoRow = { rowKind -> onGwentAction(rowKind, false) },
                    onPassRound = { onGwentAction(null, true) }
                )
            }
            ClientBoardMode.ROGUELIKE_INTENT_STAGE -> {
                RoguelikeIntentStage(
                    playState = playState,
                    onEndTurn = onRoguelikeEndTurn
                )
            }
            ClientBoardMode.STANDARD_ROWS -> {
                when (activeMode) {
                    ClientRenderSpaceMode.PLAYMAT_2D -> {
                        Playmat2DViewport(
                            playState = playState,
                            onSlotTap = handleSlotTap,
                            onDirectAttack = {
                                selectedSlotId?.let { onResolveAttack(it, null) }
                            }
                        )
                    }
                    ClientRenderSpaceMode.SPACE_2_5D -> {
                        Space25DViewport(
                            playState = playState,
                            onSlotTap = handleSlotTap,
                            onDirectAttack = {
                                selectedSlotId?.let { onResolveAttack(it, null) }
                            }
                        )
                    }
                    ClientRenderSpaceMode.ARENA_3D -> {
                        Arena3DSpatialViewport(
                            playState = playState,
                            mountedObjMeshes = session.mountedObjMeshes,
                            onSlotTap = handleSlotTap,
                            onDirectAttack = {
                                selectedSlotId?.let { onResolveAttack(it, null) }
                            }
                        )
                    }
                }
            }
        }

        // Selected Unit Contextual Controls (Standard Rows only)
        if (boardMode == ClientBoardMode.STANDARD_ROWS && selectedUnit != null && !playState.isFinished) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF141E30))
                    .border(1.dp, RadiantGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedUnit.card?.name?.take(16)} (${ClientSessionPlayReducer.elevationTierLabel(selectedUnit.coord3D.y)})",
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
                val canDirect = !playState.hasOpponentFrontline || selectedUnit.coord3D.y >= 1.2f
                if (canDirect) {
                    CompactSpatialActionChip(
                        label = "Direct",
                        icon = Icons.Default.Bolt,
                        tint = CrimsonAlert,
                        tag = "unit_direct_attack_button",
                        onClick = { onResolveAttack(selectedUnit.slotId, null) }
                    )
                }
            }
        }

        // Clean Live Status Line
        if (playState.statusBanner.isNotBlank()) {
            Text(
                text = playState.statusBanner,
                style = MaterialTheme.typography.labelSmall,
                color = if (playState.isFinished) RadiantGold else Color(0xFFCBD5E1),
                fontWeight = if (playState.isFinished) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .testTag("client_viewport_status_text")
            )
        }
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
            .background(tint.copy(alpha = 0.16f))
            .border(1.dp, tint.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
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
    onSlotTap: (ClientBoardEntity) -> Unit,
    onDirectAttack: () -> Unit
) {
    val oppBack = playState.entities.filter { it.isOpponent && it.isBackRow }
    val oppFront = playState.entities.filter { it.isOpponent && !it.isBackRow }
    val plrFront = playState.entities.filter { !it.isOpponent && !it.isBackRow }
    val plrBack = playState.entities.filter { !it.isOpponent && it.isBackRow }
    val shape = rememberChamferedDuelShape(10.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1526), Color(0xFF090D18), Color(0xFF0D1729))
                )
            )
            .border(1.2.dp, ElectricCyan.copy(alpha = 0.55f), shape)
            .padding(8.dp)
            .testTag("viewport_playmat_2d"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PlaymatRow(oppBack, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = false)
        PlaymatRow(oppFront, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = false)

        // Glowing Arena Meridian
        ArenaMeridianDivider(
            playState = playState,
            modeLabel = "2D PLAYMAT",
            onDirectAttack = onDirectAttack
        )

        PlaymatRow(plrFront, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = false)
        PlaymatRow(plrBack, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = false)
    }
}

@Composable
private fun Space25DViewport(
    playState: ClientSessionPlayState,
    onSlotTap: (ClientBoardEntity) -> Unit,
    onDirectAttack: () -> Unit
) {
    val oppBack = playState.entities.filter { it.isOpponent && it.isBackRow }
    val oppFront = playState.entities.filter { it.isOpponent && !it.isBackRow }
    val plrFront = playState.entities.filter { !it.isOpponent && !it.isBackRow }
    val plrBack = playState.entities.filter { !it.isOpponent && it.isBackRow }
    val shape = rememberChamferedDuelShape(12.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1122), Color(0xFF14112B), Color(0xFF0A1426))
                )
            )
            .border(1.3.dp, ArenaMagenta.copy(alpha = 0.65f), shape)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag("viewport_space_2_5d")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationX = 24f
                    cameraDistance = 14f * density
                },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlaymatRow(oppBack, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = true)
            PlaymatRow(oppFront, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = true)

            ArenaMeridianDivider(
                playState = playState,
                modeLabel = "2.5D ELEVATED SPACE",
                onDirectAttack = onDirectAttack
            )

            PlaymatRow(plrFront, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = true)
            PlaymatRow(plrBack, playState.selectedAttackerSlotId, onSlotTap, isElevated25D = true)
        }
    }
}

@Composable
private fun PlaymatRow(
    slots: List<ClientBoardEntity>,
    selectedAttackerSlotId: String?,
    onSlotTap: (ClientBoardEntity) -> Unit,
    isElevated25D: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        slots.forEach { entity ->
            val card = entity.card
            val isSelectedAttacker = entity.slotId == selectedAttackerSlotId
            val isValidTarget = selectedAttackerSlotId != null && entity.isOpponent && card != null
            val borderColor = when {
                isSelectedAttacker -> RadiantGold
                isValidTarget -> CrimsonAlert
                card != null && entity.isOpponent -> CrimsonAlert.copy(alpha = 0.6f)
                card != null && entity.coord3D.y > 0.1f -> ArenaMagenta
                card != null -> ElectricCyan.copy(alpha = 0.75f)
                else -> Color(0xFF23314A)
            }
            val liftDp = if (isElevated25D && card != null) (-(entity.coord3D.y * 14f) - 3f).dp else 0.dp

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (isElevated25D) 68.dp else 62.dp)
                    .clickable { onSlotTap(entity) }
                    .testTag("board_slot_${entity.slotId}")
            ) {
                // Soft ground drop-shadow in 2.5D mode
                if (isElevated25D && card != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.84f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(y = liftDp)
                        .then(
                            if (isElevated25D && card != null) {
                                Modifier.shadow(
                                    elevation = (4 + (entity.coord3D.y * 6)).dp,
                                    shape = RoundedCornerShape(8.dp),
                                    ambientColor = borderColor,
                                    spotColor = borderColor
                                )
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (card != null) {
                                Brush.verticalGradient(
                                    listOf(
                                        if (entity.isOpponent) Color(0xFF261221) else Color(0xFF102038),
                                        Color(0xFF0A0F1D)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF0C1322), Color(0xFF090E1A)))
                            }
                        )
                        .border(
                            width = if (isSelectedAttacker || isValidTarget) 1.8.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (card == null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entity.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF475569)
                        )
                        Spacer(Modifier.height(2.dp))
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (entity.isDefenseOrTapped) "DEF" else if (entity.hasAttackedThisTurn) "DONE" else "ATK",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = if (entity.isDefenseOrTapped) RadiantGold else if (entity.isOpponent) CrimsonAlert else ElectricCyan
                            )
                            if (isElevated25D) {
                                Text(
                                    text = ClientSessionPlayReducer.elevationTierLabel(entity.coord3D.y),
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (entity.coord3D.y > 0.1f) ArenaMagenta else Color(0xFF94A3B8)
                                )
                            }
                        }
                        Text(
                            text = card.name,
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${card.attack}/${card.defense}",
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldReady,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaMeridianDivider(
    playState: ClientSessionPlayState,
    modeLabel: String,
    onDirectAttack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        ElectricCyan.copy(alpha = 0.12f),
                        ArenaMagenta.copy(alpha = 0.2f),
                        ElectricCyan.copy(alpha = 0.12f)
                    )
                )
            )
            .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$modeLabel • TURN ${playState.turnNumber} • ${playState.currentPhase.code}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = ElectricCyan
        )
        if (playState.selectedAttackerSlotId != null && !playState.hasOpponentFrontline) {
            Text(
                text = "DIRECT ATTACK!",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = CrimsonAlert,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(CrimsonAlert.copy(alpha = 0.2f))
                    .clickable(onClick = onDirectAttack)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("meridian_direct_attack_button")
            )
        } else {
            Text(
                text = "OPP GY ${playState.opponentGraveyardCount}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

private data class Projected3DPoint(val x: Float, val y: Float, val depth: Float)

@Composable
private fun Arena3DSpatialViewport(
    playState: ClientSessionPlayState,
    mountedObjMeshes: Map<String, LoadedObjMesh3D> = emptyMap(),
    onSlotTap: (ClientBoardEntity) -> Unit,
    onDirectAttack: () -> Unit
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

        // Rotate around Y (yaw)
        val x1 = p.x * cosY - p.z * sinY
        val z1 = p.x * sinY + p.z * cosY
        // Rotate around X (pitch)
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
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF060A15), Color(0xFF0E162B), Color(0xFF080D1A))
                )
            )
            .border(1.4.dp, ElectricCyan.copy(alpha = 0.7f), shape)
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

            // 1. 3D Floor Grid (x in [-2.5, 2.5], z in [-2.0, 2.0])
            for (gx in -2..3) {
                val xCoord = gx - 0.5f
                val a = project3D(SpatialCoord3D(xCoord, 0f, -2.0f), w, h)
                val b = project3D(SpatialCoord3D(xCoord, 0f, 2.0f), w, h)
                drawLine(
                    color = ElectricCyan.copy(alpha = 0.2f),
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
                    color = if (isMeridian) ArenaMagenta.copy(alpha = 0.7f) else ElectricCyan.copy(alpha = 0.22f),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = if (isMeridian) 2.5f else 1.2f
                )
            }

            // 2. Vertical 3D Altitude Pillars at the 4 arena corners (y in [0, 1.5])
            val corners = listOf(
                -2.5f to -2.0f,
                2.5f to -2.0f,
                -2.5f to 2.0f,
                2.5f to 2.0f
            )
            corners.forEach { (cx, cz) ->
                val basePt = project3D(SpatialCoord3D(cx, 0f, cz), w, h)
                val topPt = project3D(SpatialCoord3D(cx, 1.5f, cz), w, h)
                drawLine(
                    color = RadiantGold.copy(alpha = 0.32f),
                    start = Offset(basePt.x, basePt.y),
                    end = Offset(topPt.x, topPt.y),
                    strokeWidth = 1.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
                drawCircle(color = RadiantGold.copy(alpha = 0.6f), radius = 3.5f, center = Offset(topPt.x, topPt.y))
            }

            // 3. Painter's-algorithm Z-sorted slots & 3D faceted monolith prisms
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

                // Draw floor pad for every slot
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
                    entity.isOpponent -> CrimsonAlert.copy(alpha = 0.4f)
                    else -> ElectricCyan.copy(alpha = 0.4f)
                }
                drawPath(path = padPath, color = padColor.copy(alpha = if (card != null) 0.22f else 0.08f))
                drawPath(path = padPath, color = padColor.copy(alpha = 0.55f), style = Stroke(width = 1.2f))

                if (card != null) {
                    val baseY = entity.coord3D.y
                    val prismHeight = if (entity.isDefenseOrTapped) 0.28f else 0.58f

                    // Glowing height tether if elevated above ground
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
                        else -> ElectricCyan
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
                        // Default 3D Faceted Prism (bottom & top quads)
                        val b0 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY, entity.coord3D.z - 0.22f), w, h)
                        val b1 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY, entity.coord3D.z - 0.22f), w, h)
                        val b2 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY, entity.coord3D.z + 0.22f), w, h)
                        val b3 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY, entity.coord3D.z + 0.22f), w, h)

                        val t0 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY + prismHeight, entity.coord3D.z - 0.22f), w, h)
                        val t1 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY + prismHeight, entity.coord3D.z - 0.22f), w, h)
                        val t2 = project3D(SpatialCoord3D(entity.coord3D.x + 0.30f, baseY + prismHeight, entity.coord3D.z + 0.22f), w, h)
                        val t3 = project3D(SpatialCoord3D(entity.coord3D.x - 0.30f, baseY + prismHeight, entity.coord3D.z + 0.22f), w, h)

                        // Front face
                        val frontPath = Path().apply {
                            moveTo(b3.x, b3.y); lineTo(b2.x, b2.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
                        }
                        drawPath(frontPath, color = primaryFace.copy(alpha = 0.42f))
                        drawPath(frontPath, color = primaryFace, style = Stroke(width = 1.6f))

                        // Side face
                        val sidePath = Path().apply {
                            moveTo(b2.x, b2.y); lineTo(b1.x, b1.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); close()
                        }
                        drawPath(sidePath, color = primaryFace.copy(alpha = 0.28f))
                        drawPath(sidePath, color = primaryFace.copy(alpha = 0.85f), style = Stroke(width = 1.2f))

                        // Top face
                        val topPath = Path().apply {
                            moveTo(t0.x, t0.y); lineTo(t1.x, t1.y); lineTo(t2.x, t2.y); lineTo(t3.x, t3.y); close()
                        }
                        drawPath(topPath, color = primaryFace.copy(alpha = 0.68f))
                        drawPath(topPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.4f))

                        // Update tap center to midpoint of prism for intuitive touch hit-testing
                        val prismCenter = Offset((b2.x + t0.x) * 0.5f, (b2.y + t0.y) * 0.5f)
                        projectedCenters[entity.slotId] = prismCenter
                    }
                }
            }

            // 4. Attack Trajectory Beam from selected attacker to enemy frontline / nexus
            val attackerEntity = playState.entities.firstOrNull { it.slotId == playState.selectedAttackerSlotId && it.card != null }
            if (attackerEntity != null) {
                val startPt = project3D(
                    attackerEntity.coord3D.copy(y = attackerEntity.coord3D.y + 0.55f),
                    w,
                    h
                )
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

        // Top-left 3D Orbit Hint Pill
        val objSuffix = if (mountedObjMeshes.isNotEmpty()) " • OBJ: ${mountedObjMeshes.size}" else ""
        Text(
            text = "3D SPACE • Orbit (${yawDeg.toInt()}°/${pitchDeg.toInt()}°)$objSuffix",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = ElectricCyan,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ArenaObsidian.copy(alpha = 0.78f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )

        // Top-right Reset Camera Button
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
 * Uncluttered Color-Coded Hand Dock shared by MainActivity Client Host & Separate Window Mode.
 */
@Composable
fun ClientSessionHandDock(
    playState: ClientSessionPlayState,
    supportsElevation: Boolean,
    onPlayCard: (handIndex: Int, toBackRow: Boolean, elevationY: Float) -> Unit,
    onDrawCard: () -> Unit,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    var deployToBackRow by remember { mutableStateOf(false) }
    var deployInAir by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ArenaSurface)
            .border(1.dp, ElectricCyan.copy(alpha = 0.25f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HAND (${playState.playerHand.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = ElectricCyan
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (deployToBackRow) ArenaMagenta.copy(alpha = 0.25f) else ElectricCyan.copy(alpha = 0.16f))
                        .border(1.dp, if (deployToBackRow) ArenaMagenta else ElectricCyan, RoundedCornerShape(6.dp))
                        .clickable { deployToBackRow = !deployToBackRow }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("toggle_deploy_row_button")
                ) {
                    Text(
                        text = if (deployToBackRow) "Row: Back" else "Row: Front",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (supportsElevation && !deployToBackRow) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (deployInAir) ArenaMagenta.copy(alpha = 0.28f) else Color(0xFF1E293B))
                            .border(1.dp, if (deployInAir) ArenaMagenta else Color(0xFF334155), RoundedCornerShape(6.dp))
                            .clickable { deployInAir = !deployInAir }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("toggle_deploy_air_button")
                    ) {
                        Text(
                            text = if (deployInAir) "Tier: AIR +1" else "Tier: GND",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (deployInAir) ArenaMagenta else Color(0xFFCBD5E1),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onDrawCard,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("client_draw_card_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Draw Card", modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Draw", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = onEndTurn,
                    colors = ButtonDefaults.buttonColors(containerColor = RadiantGold, contentColor = ArenaObsidian),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("client_end_turn_button")
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "End Turn", modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("End Turn", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(playState.playerHand, key = { idx, card -> "${card.id}_$idx" }) { idx, card ->
                val economy = playState.activeManifest?.economy
                val isFreeOrGrid = economy in setOf(
                    ClientEconomyRule.GRID_PLACEMENT_FREE,
                    ClientEconomyRule.GWENT_NO_COST_PASS,
                    ClientEconomyRule.YGO_RUSH_DRAW_5,
                    ClientEconomyRule.DIGIMON_MEMORY_GAUGE,
                    ClientEconomyRule.INSCRYPTION_SACRIFICE_BLOOD
                ) || playState.selectedHandIndexForTwist != null
                val effectiveCost = ClientSessionPlayReducer.effectiveCardCost(card, playState)
                val canTap = !playState.isFinished && (isFreeOrGrid || playState.playerResource >= effectiveCost || economy == ClientEconomyRule.YGO_SUMMON_LIMIT)
                val isSelectedForTwist = playState.selectedHandIndexForTwist == idx
                val accent = when {
                    isSelectedForTwist -> RadiantGold
                    canTap -> ElectricCyan
                    else -> Color(0xFF475569)
                }

                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF151F34), ArenaObsidian))
                        )
                        .border(if (isSelectedForTwist) 2.dp else 1.2.dp, accent, RoundedCornerShape(10.dp))
                        .clickable(enabled = canTap) {
                            onPlayCard(idx, deployToBackRow, if (deployInAir && !deployToBackRow) 0.7f else 0f)
                        }
                        .padding(8.dp)
                        .testTag("client_hand_card_$idx"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COST $effectiveCost",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = RadiantGold
                        )
                        Text(
                            text = card.pipCost.take(6),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = ArenaMagenta
                        )
                    }
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = card.cardType,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ATK ${card.attack} / DEF ${card.defense}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldReady
                    )
                }
            }
        }
    }
}
