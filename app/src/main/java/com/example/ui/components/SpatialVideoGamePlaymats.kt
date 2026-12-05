package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CardTemplate
import com.example.engine.ArenaLocationLane
import com.example.engine.ClientBoardMode
import com.example.engine.ClientSessionPlayState
import com.example.engine.GwentRoundState
import com.example.engine.OnDemandClientRuntimeReducer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.rememberChamferedDuelShape

private val SpatialBg = Color(0xFF0A0E17)
private val SpatialSurface = Color(0xFF121826)
private val SpatialMagenta = Color(0xFFE040FB)
private val PlayerBlueGlass = Color(0xFF0D47A1)
private val RivalCrimsonGlass = Color(0xFFB71C1C)
private val TerrainForestBorder = Color(0xFF10B981)
private val TerrainWastelandBorder = Color(0xFFF59E0B)
private val TerrainCrushBorder = Color(0xFFA855F7)

@Composable
private fun IllustratedCardArtImage(
    card: CardTemplate,
    modifier: Modifier = Modifier
) {
    val artRes = resolveCardArtResId(card)
    val artScale = if (artRes == R.drawable.img_card_arcane) 1.28f else 1.0f
    Image(
        painter = painterResource(id = artRes),
        contentDescription = card.name,
        contentScale = ContentScale.Crop,
        modifier = modifier.graphicsLayer {
            scaleX = artScale
            scaleY = artScale
        }
    )
}

/**
 * Triple Triad / Tetra Master 3x3 directional capture grid.
 * Renders full-bleed card artwork behind a Blue (Player) or Crimson (Rival) translucent glass tint
 * with bold shadowed N/E/S/W directional rank numbers on all 4 edges.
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
    val rankTextStyle = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
        fontFamily = FontFamily.Monospace,
        color = Color.White,
        shadow = Shadow(
            color = Color.Black,
            offset = Offset(1.5f, 1.5f),
            blurRadius = 5f
        )
    )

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
                    val borderColor = when (owner) {
                        1 -> ElectricCyan
                        2 -> CrimsonAlert
                        else -> Color(0xFF23314A)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SpatialBg)
                            .border(if (owner != 0) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable(enabled = !playState.isFinished) { onCellTap(r, c) }
                            .testTag("tt_cell_${r}_$c")
                    ) {
                        if (card != null && ranks != null) {
                            // Full-bleed illustrated card art
                            IllustratedCardArtImage(
                                card = card,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Blue (Player) or Crimson (Rival) translucent glass capture tint
                            val tintPrimary = if (owner == 1) PlayerBlueGlass else RivalCrimsonGlass
                            val tintEdge = if (owner == 1) ElectricCyan else CrimsonAlert
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                tintPrimary.copy(alpha = 0.44f),
                                                tintEdge.copy(alpha = 0.22f),
                                                tintPrimary.copy(alpha = 0.62f)
                                            )
                                        )
                                    )
                            )

                            // Bold shadowed N / E / S / W directional ranks
                            TripleTriadRankBadge(
                                text = formatRank(ranks.north),
                                style = rankTextStyle,
                                accent = borderColor,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 3.dp)
                            )
                            TripleTriadRankBadge(
                                text = formatRank(ranks.south),
                                style = rankTextStyle,
                                accent = borderColor,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 3.dp)
                            )
                            TripleTriadRankBadge(
                                text = formatRank(ranks.west),
                                style = rankTextStyle,
                                accent = borderColor,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 4.dp)
                            )
                            TripleTriadRankBadge(
                                text = formatRank(ranks.east),
                                style = rankTextStyle,
                                accent = borderColor,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
                            )

                            // Compact shadowed card name pill in center
                            Text(
                                text = card.name,
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    shadow = Shadow(Color.Black, Offset(1f, 1f), 3f)
                                ),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.46f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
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

@Composable
private fun TripleTriadRankBadge(
    text: String,
    style: TextStyle,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.52f))
            .border(0.8.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 0.5.dp)
    ) {
        Text(text = text, style = style)
    }
}

/**
 * 5x5 Tactical Terrain Grid (Duelists of the Roses / Capsule Monsters / Chaotic).
 * Displays illustrated circular unit art thumbnails, terrain-colored borders
 * (emerald Forest, amber Wasteland, violet Crush), and a golden crown badge on Deck Leaders.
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
                        "FOREST" -> Color(0xFF0E2B22)
                        "WASTELAND" -> Color(0xFF2E2212)
                        "CRUSH" -> Color(0xFF281330)
                        else -> SpatialBg
                    }
                    val terrainBorderColor = when (terrain) {
                        "FOREST" -> TerrainForestBorder
                        "WASTELAND" -> TerrainWastelandBorder
                        "CRUSH" -> TerrainCrushBorder
                        else -> Color(0xFF2D3C58)
                    }
                    val cellBorderColor = if (isSelected) RadiantGold else terrainBorderColor
                    val teamColor = if (owner == 1) ElectricCyan else CrimsonAlert

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(terrainTint)
                            .border(
                                width = if (isSelected) 2.dp else if (terrain != "NORMAL" || owner != 0) 1.5.dp else 1.dp,
                                color = cellBorderColor,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(enabled = !playState.isFinished) { onCellTap(r, c) }
                            .padding(3.dp)
                            .testTag("terrain_cell_${r}_$c")
                    ) {
                        // Top-left terrain micro-tag
                        Text(
                            text = terrain.take(3),
                            fontSize = 6.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = terrainBorderColor,
                            modifier = Modifier.align(Alignment.TopStart)
                        )

                        if (card != null) {
                            // Crisp circular illustrated unit art thumbnail with team ring
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .border(1.8.dp, teamColor, CircleShape)
                            ) {
                                IllustratedCardArtImage(
                                    card = card,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Golden Crown Badge on Deck Leaders
                            if (cell?.isDeckLeader == true) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF241A05))
                                        .border(1.dp, RadiantGold, CircleShape)
                                ) {
                                    Text(
                                        text = "♛",
                                        fontSize = 9.sp,
                                        color = RadiantGold,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            // High-contrast boosted ATK badge at bottom
                            val boostedAtk = card.attack + OnDemandClientRuntimeReducer.terrainModifier(terrain)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SpatialBg.copy(alpha = 0.90f))
                                    .border(0.8.dp, teamColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "$boostedAtk",
                                    fontSize = 7.5.sp,
                                    lineHeight = 8.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = teamColor,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Text(
                                text = "$r,$c",
                                fontSize = 7.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF64748B),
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
 * Dual-purpose Lane Arena supporting:
 * - Marvel Snap / Cross Duel 3-Location power battles with miniature illustrated card art chips, AND
 * - Inscryption 4-Lane Blood Sacrifice & Scales (-5..0..+5) balance bar with illustrated creature chips.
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
                        .padding(5.dp)
                        .testTag("arena_lane_${lane.laneIndex}"),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Opponent illustrated card art chips
                    if (isInscryption) {
                        val oppCard = lane.opponentCards.firstOrNull()
                        if (oppCard != null) {
                            LaneIllustratedMiniCard(
                                card = oppCard,
                                isOpponent = true,
                                statText = "${oppCard.attack}/${oppCard.defense}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            )
                        } else {
                            LaneEmptyAltarSlot(
                                label = "OPP OPEN",
                                accent = CrimsonAlert.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            )
                        }
                    } else {
                        LanePowerPill(
                            prefix = "OPP",
                            power = oSum,
                            isLeading = oSum > pSum,
                            accent = CrimsonAlert
                        )
                        LaneCardChipGrid(
                            cards = lane.opponentCards,
                            isOpponent = true,
                            emptyHint = "0/4"
                        )
                    }

                    // Center Location Plaque
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1D2740), SpatialSurface)
                                )
                            )
                            .border(0.8.dp, RadiantGold.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = lane.locationName,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RadiantGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lane.modifierRule,
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Player illustrated card art chips
                    if (isInscryption) {
                        val plrCard = lane.playerCards.firstOrNull()
                        if (plrCard != null) {
                            LaneIllustratedMiniCard(
                                card = plrCard,
                                isOpponent = false,
                                statText = "${plrCard.attack}/${plrCard.defense}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            )
                        } else {
                            LaneEmptyAltarSlot(
                                label = "DEPLOY",
                                accent = ElectricCyan.copy(alpha = 0.48f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            )
                        }
                    } else {
                        LaneCardChipGrid(
                            cards = lane.playerCards,
                            isOpponent = false,
                            emptyHint = "Tap"
                        )
                        LanePowerPill(
                            prefix = "YOU",
                            power = pSum,
                            isLeading = pSum > oSum,
                            accent = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanePowerPill(
    prefix: String,
    power: Int,
    isLeading: Boolean,
    accent: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isLeading) accent.copy(alpha = 0.24f) else SpatialSurface)
            .border(1.dp, if (isLeading) RadiantGold else accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "$prefix $power",
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            color = if (isLeading) RadiantGold else accent
        )
    }
}

@Composable
private fun LaneCardChipGrid(
    cards: List<CardTemplate>,
    isOpponent: Boolean,
    emptyHint: String
) {
    val accent = if (isOpponent) CrimsonAlert else ElectricCyan
    if (cards.isEmpty()) {
        LaneEmptyAltarSlot(
            label = emptyHint,
            accent = accent.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        )
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        cards.take(4).chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                pair.forEach { card ->
                    LaneIllustratedMiniCard(
                        card = card,
                        isOpponent = isOpponent,
                        statText = "${ArenaLocationLane.normalizedLanePower(card)}",
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LaneIllustratedMiniCard(
    card: CardTemplate,
    isOpponent: Boolean,
    statText: String,
    modifier: Modifier = Modifier
) {
    val accent = if (isOpponent) CrimsonAlert else ElectricCyan
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(SpatialSurface)
            .border(1.2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
    ) {
        IllustratedCardArtImage(
            card = card,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(SpatialBg.copy(alpha = 0.88f))
                .border(0.8.dp, RadiantGold, RoundedCornerShape(4.dp))
                .padding(horizontal = 3.dp, vertical = 0.5.dp)
        ) {
            Text(
                text = statText,
                fontSize = 7.5.sp,
                lineHeight = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = RadiantGold
            )
        }
        Text(
            text = card.name,
            fontSize = 6.5.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun LaneEmptyAltarSlot(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(SpatialSurface.copy(alpha = 0.55f))
            .border(1.dp, accent, RoundedCornerShape(6.dp))
    ) {
        Text(
            text = label,
            fontSize = 7.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
        )
    }
}

/**
 * Gwent 3-Row Board (Melee / Ranged / Siege) displaying compact horizontal strips
 * of illustrated unit mini-cards along with each row's glowing total power badge.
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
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

        // Rival Rows with Illustrated Unit Mini-Card Strips
        GwentRowStrip(
            label = "OPP SIEGE",
            cards = gwent.opponentSiege,
            sum = gwent.opponentSiegeSum(),
            accent = CrimsonAlert,
            clickable = false,
            tag = "gwent_opp_siege",
            onClick = {}
        )
        GwentRowStrip(
            label = "OPP RANGED",
            cards = gwent.opponentRanged,
            sum = gwent.opponentRangedSum(),
            accent = CrimsonAlert,
            clickable = false,
            tag = "gwent_opp_ranged",
            onClick = {}
        )
        GwentRowStrip(
            label = "OPP MELEE",
            cards = gwent.opponentMelee,
            sum = gwent.opponentMeleeSum(),
            accent = CrimsonAlert,
            clickable = false,
            tag = "gwent_opp_melee",
            onClick = {}
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, RadiantGold.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
        )

        // Player Interactive Rows with Illustrated Unit Mini-Card Strips
        GwentRowStrip(
            label = "MELEE",
            cards = gwent.playerMelee,
            sum = gwent.playerMeleeSum(),
            accent = ElectricCyan,
            clickable = !playState.isFinished,
            tag = "gwent_plr_melee",
            onClick = { onPlayIntoRow(0) }
        )
        GwentRowStrip(
            label = "RANGED",
            cards = gwent.playerRanged,
            sum = gwent.playerRangedSum(),
            accent = EmeraldReady,
            clickable = !playState.isFinished,
            tag = "gwent_plr_ranged",
            onClick = { onPlayIntoRow(1) }
        )
        GwentRowStrip(
            label = "SIEGE",
            cards = gwent.playerSiege,
            sum = gwent.playerSiegeSum(),
            accent = SpatialMagenta,
            clickable = !playState.isFinished,
            tag = "gwent_plr_siege",
            onClick = { onPlayIntoRow(2) }
        )
    }
}

@Composable
private fun GwentRowStrip(
    label: String,
    cards: List<CardTemplate>,
    sum: Int,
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
            .border(1.1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .clickable(enabled = clickable, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Row title + Glowing Total Power Medallion
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.width(66.dp)
        ) {
            Text(
                text = label,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .shadow(
                        elevation = if (sum > 0) 6.dp else 0.dp,
                        shape = RoundedCornerShape(10.dp),
                        ambientColor = accent,
                        spotColor = accent
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (sum > 0) 0.24f else 0.1f))
                    .border(1.2.dp, if (sum > 0) accent else accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$sum",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }

        // Right: Horizontal Strip of Illustrated Unit Mini-Cards
        if (cards.isEmpty()) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SpatialSurface.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = if (clickable) "Tap row to deploy unit" else "No units deployed",
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF64748B)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                cards.forEach { card ->
                    GwentMiniUnitCard(card = card, accent = accent)
                }
            }
        }
    }
}

@Composable
private fun GwentMiniUnitCard(
    card: CardTemplate,
    accent: Color
) {
    Box(
        modifier = Modifier
            .width(38.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(SpatialSurface)
            .border(1.2.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
    ) {
        IllustratedCardArtImage(
            card = card,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.2f), Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(2.dp)
                .clip(CircleShape)
                .background(SpatialBg.copy(alpha = 0.92f))
                .border(0.9.dp, RadiantGold, CircleShape)
                .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
        ) {
            Text(
                text = "${GwentRoundState.gwentPower(card)}",
                fontSize = 7.5.sp,
                lineHeight = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = RadiantGold
            )
        }
        Text(
            text = card.name,
            fontSize = 6.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 1.dp)
        )
    }
}

/**
 * Slay the Spire / Roguelike Deckbuilder Encounter Stage.
 * Displays an illustrated Boss Portrait inside a glowing crimson boss frame alongside
 * a pulsing telegraphed Intent badge, Enemy HP bar, and Player Block/Energy combat dock.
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

    val pulseTransition = rememberInfiniteTransition(label = "bossIntentPulse")
    val intentPulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "intentAlpha"
    )
    val intentPulseScale by pulseTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "intentScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1F0E26), SpatialSurface, SpatialBg))
            )
            .border(1.4.dp, CrimsonAlert.copy(alpha = 0.72f), shape)
            .padding(12.dp)
            .testTag("spatial_roguelike_stage"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Boss Portrait + Enemy Name + Pulsing Telegraphed Intent + Enemy HP Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dramatic Illustrated Boss Portrait inside Glowing Crimson Frame
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = CrimsonAlert,
                        spotColor = CrimsonAlert
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1B0914))
                    .border(
                        width = 2.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                CrimsonAlert.copy(alpha = intentPulseAlpha),
                                RadiantGold.copy(alpha = 0.85f),
                                CrimsonAlert.copy(alpha = intentPulseAlpha)
                            )
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("roguelike_boss_portrait")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_card_void),
                    contentDescription = enc.enemyName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(Color.Transparent, Color(0x881A0610))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BOSS",
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = CrimsonAlert
                    )
                }
            }

            // Right Column: Boss Title, Pulsing Intent Badge, and HP Bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = enc.enemyName.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Pulsing Telegraphed Intent Badge
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = intentPulseScale
                            scaleY = intentPulseScale
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(CrimsonAlert.copy(alpha = 0.24f * intentPulseAlpha))
                        .border(1.3.dp, CrimsonAlert.copy(alpha = intentPulseAlpha), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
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

                // Enemy HP Readout & Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HP ${enc.enemyHp} / ${enc.enemyMaxHp}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonAlert
                    )
                    Text(
                        text = "${(enemyHpFraction * 100).toInt()}%",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDA4AF)
                    )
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
            }
        }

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
