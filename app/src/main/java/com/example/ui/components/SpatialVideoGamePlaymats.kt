package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ClientBoardMode
import com.example.engine.ClientSessionPlayState
import com.example.engine.OnDemandClientRuntimeReducer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.rememberChamferedDuelShape

private val SpatialBg = Color(0xFF0A0E17)
private val SpatialSurface = Color(0xFF121826)
private val SpatialMagenta = Color(0xFFE040FB)
private val PlayerBlueTint = Color(0xFF102A4C)
private val RivalCrimsonTint = Color(0xFF3A1224)

/**
 * Triple Triad / Tetra Master 3x3 directional capture grid.
 * Displays N/E/S/W ranks on all 4 edges with Blue (Player) vs Crimson (Rival) capture tint.
 */
@Composable
fun TripleTriad3x3Board(
    playState: ClientSessionPlayState,
    onCellTap: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val playerControl = playState.gridCells.count { it.ownerPlayer == 1 }
    val rivalControl = playState.gridCells.count { it.ownerPlayer == 2 }
    val shape = rememberChamferedDuelShape(12.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SpatialSurface)
            .border(1.3.dp, ElectricCyan.copy(alpha = 0.6f), shape)
            .padding(10.dp)
            .testTag("spatial_triple_triad_board"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TRIPLE TRIAD 3x3 • SAME / PLUS",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = ElectricCyan
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "P1: $playerControl",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = ElectricCyan
                )
                Text(
                    text = "P2: $rivalControl",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = CrimsonAlert
                )
            }
        }

        for (r in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (c in 0 until 3) {
                    val cell = playState.gridCells.firstOrNull { it.row == r && it.col == c }
                    val owner = cell?.ownerPlayer ?: 0
                    val card = cell?.card
                    val ranks = cell?.directionalRanks
                    val tileBg = when (owner) {
                        1 -> PlayerBlueTint
                        2 -> RivalCrimsonTint
                        else -> SpatialBg
                    }
                    val borderColor = when (owner) {
                        1 -> ElectricCyan
                        2 -> CrimsonAlert
                        else -> Color(0xFF23314A)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tileBg)
                            .border(if (owner != 0) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable(enabled = !playState.isFinished) { onCellTap(r, c) }
                            .padding(5.dp)
                            .testTag("tt_cell_${r}_$c")
                    ) {
                        if (card != null && ranks != null) {
                            Text(
                                text = formatRank(ranks.north),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = RadiantGold,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                            Text(
                                text = formatRank(ranks.south),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = RadiantGold,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                            Text(
                                text = formatRank(ranks.west),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = RadiantGold,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                            Text(
                                text = formatRank(ranks.east),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = RadiantGold,
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                            Text(
                                text = card.name,
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 14.dp)
                            )
                        } else {
                            Text(
                                text = "${r + 1},${c + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF475569),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5x5 Tactical Terrain Grid (Duelists of the Roses / Capsule Monsters / Chaotic).
 * Shows terrain tints, Deck Leader crown, and tap-to-deploy / tap-to-move clash highlights.
 */
@Composable
fun TacticalTerrain5x5Board(
    playState: ClientSessionPlayState,
    onCellTap: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = playState.selectedGridCell
    val shape = rememberChamferedDuelShape(12.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SpatialSurface)
            .border(1.3.dp, SpatialMagenta.copy(alpha = 0.65f), shape)
            .padding(8.dp)
            .testTag("spatial_tactical_5x5_board"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "5x5 TERRAIN GRID",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = SpatialMagenta
            )
            Text(
                text = "FOREST +300 • WASTE +200 • CRUSH -200",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = RadiantGold
            )
        }

        for (r in 0 until 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (c in 0 until 5) {
                    val cell = playState.gridCells.firstOrNull { it.row == r && it.col == c }
                    val isSelected = selected == (r to c)
                    val terrain = cell?.terrainType ?: "NORMAL"
                    val owner = cell?.ownerPlayer ?: 0
                    val card = cell?.card

                    val terrainTint = when (terrain) {
                        "FOREST" -> Color(0xFF102A22)
                        "WASTELAND" -> Color(0xFF2B2114)
                        "CRUSH" -> Color(0xFF2A1426)
                        else -> SpatialBg
                    }
                    val borderColor = when {
                        isSelected -> RadiantGold
                        owner == 1 -> ElectricCyan
                        owner == 2 -> CrimsonAlert
                        else -> Color(0xFF25324B)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(terrainTint)
                            .border(if (isSelected || owner != 0) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(7.dp))
                            .clickable(enabled = !playState.isFinished) { onCellTap(r, c) }
                            .padding(3.dp)
                            .testTag("terrain_cell_${r}_$c"),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = terrain.take(3),
                                fontSize = 7.sp,
                                fontFamily = FontFamily.Monospace,
                                color = when (terrain) {
                                    "FOREST" -> EmeraldReady
                                    "WASTELAND" -> RadiantGold
                                    "CRUSH" -> SpatialMagenta
                                    else -> Color(0xFF64748B)
                                }
                            )
                            if (cell?.isDeckLeader == true) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Deck Leader",
                                    tint = RadiantGold,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }

                        if (card != null) {
                            Text(
                                text = card.name,
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val boostedAtk = card.attack + OnDemandClientRuntimeReducer.terrainModifier(terrain)
                            Text(
                                text = "$boostedAtk",
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (owner == 1) ElectricCyan else CrimsonAlert
                            )
                        } else {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "${r},${c}",
                                fontSize = 7.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dual-purpose Lane Arena supporting:
 * - Marvel Snap / Cross Duel 3-Location power battles (with location modifiers & live sums), AND
 * - Inscryption 4-Lane Blood Sacrifice & Scales (-5..0..+5) balance bar!
 */
@Composable
fun LocationAndFourLaneBoard(
    playState: ClientSessionPlayState,
    onSelectLane: (laneIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isInscryption = playState.activeManifest?.boardMode == ClientBoardMode.FOUR_LANE_SCALES
    val shape = rememberChamferedDuelShape(12.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SpatialSurface)
            .border(1.3.dp, if (isInscryption) CrimsonAlert.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.65f), shape)
            .padding(10.dp)
            .testTag(if (isInscryption) "spatial_inscryption_lanes" else "spatial_three_locations_board"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isInscryption) {
            // Scales Bar (-5 .. 0 .. +5) + Blood Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.WaterDrop, contentDescription = "Blood Pool", tint = CrimsonAlert, modifier = Modifier.size(15.dp))
                    Text(
                        text = "BLOOD: ${playState.bloodAvailable}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = CrimsonAlert
                    )
                }
                Text(
                    text = "SCALES: ${if (playState.scalesBalance >= 0) "+${playState.scalesBalance}" else "${playState.scalesBalance}"} (Win +5 / Lose -5)",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = if (playState.scalesBalance >= 0) RadiantGold else CrimsonAlert
                )
            }
            val normalizedScales = ((playState.scalesBalance + 5) / 10f).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { normalizedScales },
                color = RadiantGold,
                trackColor = CrimsonAlert.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        } else {
            val pWins = playState.locationLanes.count { it.playerTotalPower() > it.opponentTotalPower() }
            val oWins = playState.locationLanes.count { it.opponentTotalPower() > it.playerTotalPower() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3 LOCATIONS • TURN ${playState.turnNumber}/6",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = ElectricCyan
                )
                Text(
                    text = "WINNING $pWins - $oWins",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = RadiantGold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            playState.locationLanes.forEach { lane ->
                val pSum = lane.playerTotalPower()
                val oSum = lane.opponentTotalPower()
                val leadingBorder = when {
                    pSum > oSum -> EmeraldReady
                    oSum > pSum -> CrimsonAlert
                    else -> Color(0xFF334155)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SpatialBg)
                        .border(1.3.dp, leadingBorder, RoundedCornerShape(10.dp))
                        .clickable(enabled = !playState.isFinished) { onSelectLane(lane.laneIndex) }
                        .padding(6.dp)
                        .testTag("arena_lane_${lane.laneIndex}"),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Opponent side
                    Text(
                        text = if (isInscryption) {
                            lane.opponentCards.firstOrNull()?.let { "${it.name.take(10)} (${it.attack}/${it.defense})" } ?: "Empty"
                        } else {
                            "OPP: $oSum (${lane.opponentCards.size}/4)"
                        },
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonAlert,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Center Location Plaque
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(SpatialSurface)
                            .padding(horizontal = 4.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = lane.locationName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RadiantGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lane.modifierRule,
                            fontSize = 8.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Player side
                    Text(
                        text = if (isInscryption) {
                            lane.playerCards.firstOrNull()?.let { "${it.name.take(10)} (${it.attack}/${it.defense})" } ?: "Tap to Deploy"
                        } else {
                            "YOU: $pSum (${lane.playerCards.size}/4)"
                        },
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Gwent 3-Row Board (Melee / Ranged / Siege) with row totals, Best-of-3 round gems, and Pass Round button.
 */
@Composable
fun GwentThreeRowBoard(
    playState: ClientSessionPlayState,
    onPlayIntoRow: (rowKind: Int) -> Unit,
    onPassRound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gwent = playState.gwentState ?: return
    val shape = rememberChamferedDuelShape(12.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SpatialSurface)
            .border(1.3.dp, RadiantGold.copy(alpha = 0.65f), shape)
            .padding(10.dp)
            .testTag("spatial_gwent_board"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GWENT ROUND ${gwent.roundNumber} / 3",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = RadiantGold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "YOU ${gwent.playerTotal()} (${gwent.playerRoundsWon}★)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = ElectricCyan
                    )
                    Text(
                        text = "vs",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                    Text(
                        text = "RIVAL ${gwent.opponentTotal()} (${gwent.opponentRoundsWon}★)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonAlert
                    )
                }
            }

            Button(
                onClick = onPassRound,
                enabled = !playState.isFinished,
                colors = ButtonDefaults.buttonColors(containerColor = RadiantGold, contentColor = SpatialBg),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("gwent_pass_round_button")
            ) {
                Icon(Icons.Default.Flag, contentDescription = "Pass Round", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Pass Round", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Rival Rows Summary
        GwentRowStrip(label = "OPP SIEGE", sum = gwent.opponentSiegeSum(), count = gwent.opponentSiege.size, accent = CrimsonAlert, clickable = false, tag = "gwent_opp_siege", onClick = {})
        GwentRowStrip(label = "OPP RANGED", sum = gwent.opponentRangedSum(), count = gwent.opponentRanged.size, accent = CrimsonAlert, clickable = false, tag = "gwent_opp_ranged", onClick = {})
        GwentRowStrip(label = "OPP MELEE", sum = gwent.opponentMeleeSum(), count = gwent.opponentMelee.size, accent = CrimsonAlert, clickable = false, tag = "gwent_opp_melee", onClick = {})

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(RadiantGold.copy(alpha = 0.5f))
        )

        // Player Interactive Rows (Tap row to play selected/first hand card there)
        GwentRowStrip(label = "MELEE (Tap to Play)", sum = gwent.playerMeleeSum(), count = gwent.playerMelee.size, accent = ElectricCyan, clickable = !playState.isFinished, tag = "gwent_plr_melee", onClick = { onPlayIntoRow(0) })
        GwentRowStrip(label = "RANGED (Tap to Play)", sum = gwent.playerRangedSum(), count = gwent.playerRanged.size, accent = EmeraldReady, clickable = !playState.isFinished, tag = "gwent_plr_ranged", onClick = { onPlayIntoRow(1) })
        GwentRowStrip(label = "SIEGE (Tap to Play)", sum = gwent.playerSiegeSum(), count = gwent.playerSiege.size, accent = SpatialMagenta, clickable = !playState.isFinished, tag = "gwent_plr_siege", onClick = { onPlayIntoRow(2) })
    }
}

@Composable
private fun GwentRowStrip(
    label: String,
    sum: Int,
    count: Int,
    accent: Color,
    clickable: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(SpatialBg)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .clickable(enabled = clickable, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label ($count units)",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = "PWR $sum",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
    }
}

/**
 * Slay the Spire / Roguelike Deckbuilder Encounter Stage.
 * Displays Enemy HP + telegraphed next Intent vs Player HP + Block + Energy.
 */
@Composable
fun RoguelikeIntentStage(
    playState: ClientSessionPlayState,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enc = playState.roguelikeState ?: return
    val shape = rememberChamferedDuelShape(12.dp)
    val enemyHpFraction = if (enc.enemyMaxHp > 0) (enc.enemyHp.toFloat() / enc.enemyMaxHp.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1A1024), SpatialSurface, SpatialBg))
            )
            .border(1.3.dp, CrimsonAlert.copy(alpha = 0.65f), shape)
            .padding(14.dp)
            .testTag("spatial_roguelike_stage"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Enemy Boss & Telegraphed Next Intent
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = enc.enemyName.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "HP ${enc.enemyHp} / ${enc.enemyMaxHp}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonAlert
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CrimsonAlert.copy(alpha = 0.2f))
                    .border(1.dp, CrimsonAlert, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("roguelike_enemy_intent_badge")
            ) {
                Text(
                    text = "NEXT: ${enc.enemyIntentLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = RadiantGold
                )
            }
        }

        LinearProgressIndicator(
            progress = { enemyHpFraction },
            color = CrimsonAlert,
            trackColor = Color(0xFF281726),
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
        )

        // Player Combat Stance: Block + Energy + Quick End Turn
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SpatialBg)
                .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = "Player Block", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = "BLOCK ${enc.playerBlock}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = ElectricCyan
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Bolt, contentDescription = "Energy", tint = RadiantGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = "ENERGY ${playState.playerResource}/${playState.playerMaxResource}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = RadiantGold
                    )
                }
            }

            OutlinedButton(
                onClick = onEndTurn,
                enabled = !playState.isFinished,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("roguelike_end_turn_button")
            ) {
                Text("Resolve Intent", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatRank(rank: Int): String = if (rank >= 10) "A" else rank.toString()
