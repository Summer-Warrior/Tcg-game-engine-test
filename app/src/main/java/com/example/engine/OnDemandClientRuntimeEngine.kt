package com.example.engine

import com.example.data.CardTemplate
import com.example.data.TurnPhase
import kotlin.math.abs

/**
 * Spatial & Video-Game Variation State Models mounted strictly inside the active ephemeral session.
 */
data class DirectionalCardRanks(
    val north: Int,
    val east: Int,
    val south: Int,
    val west: Int
)

data class SpatialGridCell(
    val row: Int,
    val col: Int,
    val terrainType: String = "NORMAL",
    val ownerPlayer: Int = 0, // 0 = Empty, 1 = Player, 2 = Opponent
    val card: CardTemplate? = null,
    val directionalRanks: DirectionalCardRanks? = null,
    val isDeckLeader: Boolean = false
)

data class ArenaLocationLane(
    val laneIndex: Int,
    val locationName: String,
    val modifierRule: String,
    val powerBonusPerCard: Int = 0,
    val playerCards: List<CardTemplate> = emptyList(),
    val opponentCards: List<CardTemplate> = emptyList()
) {
    fun playerTotalPower(): Int = playerCards.sumOf { normalizedLanePower(it) + powerBonusPerCard }
    fun opponentTotalPower(): Int = opponentCards.sumOf { normalizedLanePower(it) + powerBonusPerCard }

    companion object {
        fun normalizedLanePower(card: CardTemplate): Int {
            val raw = card.attack.coerceAtLeast(1)
            return if (raw > 50) (raw / 250).coerceIn(2, 16) else raw
        }
    }
}

data class GwentRoundState(
    val roundNumber: Int = 1,
    val playerRoundsWon: Int = 0,
    val opponentRoundsWon: Int = 0,
    val playerPassed: Boolean = false,
    val opponentPassed: Boolean = false,
    val playerMelee: List<CardTemplate> = emptyList(),
    val playerRanged: List<CardTemplate> = emptyList(),
    val playerSiege: List<CardTemplate> = emptyList(),
    val opponentMelee: List<CardTemplate> = emptyList(),
    val opponentRanged: List<CardTemplate> = emptyList(),
    val opponentSiege: List<CardTemplate> = emptyList()
) {
    fun playerMeleeSum(): Int = playerMelee.sumOf { gwentPower(it) }
    fun playerRangedSum(): Int = playerRanged.sumOf { gwentPower(it) }
    fun playerSiegeSum(): Int = playerSiege.sumOf { gwentPower(it) }
    fun playerTotal(): Int = playerMeleeSum() + playerRangedSum() + playerSiegeSum()

    fun opponentMeleeSum(): Int = opponentMelee.sumOf { gwentPower(it) }
    fun opponentRangedSum(): Int = opponentRanged.sumOf { gwentPower(it) }
    fun opponentSiegeSum(): Int = opponentSiege.sumOf { gwentPower(it) }
    fun opponentTotal(): Int = opponentMeleeSum() + opponentRangedSum() + opponentSiegeSum()

    companion object {
        fun gwentPower(card: CardTemplate): Int {
            val raw = card.attack.coerceAtLeast(1)
            return if (raw > 30) (raw / 250).coerceIn(3, 15) else raw
        }
    }
}

data class RoguelikeEncounterState(
    val playerBlock: Int = 0,
    val enemyName: String = "Void Sentinel",
    val enemyHp: Int = 45,
    val enemyMaxHp: Int = 45,
    val enemyIntentDamage: Int = 10,
    val enemyIntentLabel: String = "⚔ Strike 10"
)

/**
 * Pure Kotlin executable runtime engine for physical TCGs, digital TCGs,
 * and spatial / video-game variations mounted on demand per ephemeral session.
 */
object OnDemandClientRuntimeReducer {

    fun initializeForManifest(
        baseState: ClientSessionPlayState,
        manifest: ClientRuleManifest
    ): ClientSessionPlayState {
        val initialResource = when (manifest.economy) {
            ClientEconomyRule.YGO_SUMMON_LIMIT -> 1
            ClientEconomyRule.YGO_RUSH_DRAW_5 -> 99
            ClientEconomyRule.MTG_MANA_LANDS -> 3
            ClientEconomyRule.DIGITAL_AUTO_MANA -> 3
            ClientEconomyRule.LOR_SPELL_MANA_BANK -> 3
            ClientEconomyRule.POKEMON_ENERGY -> 1
            ClientEconomyRule.POCKET_AUTO_ENERGY -> 1
            ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> 3
            ClientEconomyRule.ONE_PIECE_DON -> 2
            ClientEconomyRule.INSCRYPTION_SACRIFICE_BLOOD -> 1
            ClientEconomyRule.ROGUELIKE_ENERGY_CYCLE -> 3
            ClientEconomyRule.GWENT_NO_COST_PASS -> 10
            ClientEconomyRule.GRID_PLACEMENT_FREE -> 9
        }
        val initialMemory = if (manifest.economy == ClientEconomyRule.DIGIMON_MEMORY_GAUGE) 3 else 0
        val initialBonusPool = when (manifest.videoGameTwist) {
            ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS -> 2
            else -> 0
        }

        var state = baseState.copy(
            playerLife = manifest.startingScore,
            opponentLife = manifest.startingScore,
            lifeLabel = manifest.scoreLabel,
            playerResource = initialResource,
            playerMaxResource = initialResource,
            resourceLabel = manifest.resourceLabel,
            activeManifest = manifest,
            memoryGauge = initialMemory,
            bonusResourcePool = initialBonusPool,
            normalSummonsUsed = 0,
            skillUsedThisMatch = false,
            selectedHandIndexForTwist = null,
            selectedGridCell = null,
            scalesBalance = 0,
            bloodAvailable = 0,
            gridCells = emptyList(),
            locationLanes = emptyList(),
            gwentState = null,
            roguelikeState = null,
            statusBanner = "Mounted ${manifest.clientName} (${manifest.familyLabel}) • Ready."
        )

        when (manifest.boardMode) {
            ClientBoardMode.TRIPLE_TRIAD_3X3 -> {
                val cells = buildList {
                    for (r in 0 until 3) {
                        for (c in 0 until 3) {
                            add(SpatialGridCell(row = r, col = c, terrainType = "GRID"))
                        }
                    }
                }
                state = state.copy(
                    playerLife = 5L,
                    opponentLife = 5L,
                    gridCells = cells,
                    statusBanner = "Triple Triad 3x3 Ready • Tap a hand card then tap any empty cell to capture neighbors!"
                )
            }

            ClientBoardMode.TACTICAL_TERRAIN_5X5 -> {
                val playerLeader = CardTemplate(
                    id = "deck_leader_p1",
                    passcode = "990001",
                    name = "Player Deck Leader",
                    baseVariantId = manifest.clientId,
                    cardType = "Deck Leader",
                    cost = 0,
                    attack = 2000,
                    defense = 2000,
                    abilityText = "Command unit on 5x5 terrain.",
                    artResId = null
                )
                val oppLeader = CardTemplate(
                    id = "deck_leader_p2",
                    passcode = "990002",
                    name = "Rival Deck Leader",
                    baseVariantId = manifest.clientId,
                    cardType = "Deck Leader",
                    cost = 0,
                    attack = 2000,
                    defense = 2000,
                    abilityText = "Defeat Rival Deck Leader to win.",
                    artResId = null
                )
                val cells = buildList {
                    for (r in 0 until 5) {
                        for (c in 0 until 5) {
                            val terrain = when {
                                (r == 2 && c == 2) || (r == 1 && c == 1) || (r == 3 && c == 3) -> "FOREST"
                                (r == 1 && c == 3) || (r == 3 && c == 1) -> "WASTELAND"
                                (r == 2 && (c == 0 || c == 4)) -> "CRUSH"
                                else -> "NORMAL"
                            }
                            when {
                                r == 4 && c == 2 -> add(
                                    SpatialGridCell(
                                        row = r, col = c, terrainType = terrain,
                                        ownerPlayer = 1, card = playerLeader, isDeckLeader = true
                                    )
                                )
                                r == 0 && c == 2 -> add(
                                    SpatialGridCell(
                                        row = r, col = c, terrainType = terrain,
                                        ownerPlayer = 2, card = oppLeader, isDeckLeader = true
                                    )
                                )
                                else -> add(SpatialGridCell(row = r, col = c, terrainType = terrain))
                            }
                        }
                    }
                }
                state = state.copy(
                    gridCells = cells,
                    statusBanner = "5x5 Terrain Arena • Forest +300, Wasteland +200, Crush -200. Tap cell to deploy or move!"
                )
            }

            ClientBoardMode.THREE_LOCATIONS_LANE -> {
                val lanes = listOf(
                    ArenaLocationLane(0, "Stark Tower", "+2 Power per card here", powerBonusPerCard = 2),
                    ArenaLocationLane(1, "Nexus Citadel", "Balanced battlefield", powerBonusPerCard = 0),
                    ArenaLocationLane(2, "Negative Zone", "-1 Power per card here", powerBonusPerCard = -1)
                )
                state = state.copy(
                    playerResource = 1,
                    playerMaxResource = 1,
                    playerLife = 0L,
                    opponentLife = 0L,
                    locationLanes = lanes,
                    statusBanner = "Turn 1/6 • Play cards to the 3 Locations. Win 2 of 3 Locations after Turn 6!"
                )
            }

            ClientBoardMode.FOUR_LANE_SCALES -> {
                val squirrel = CardTemplate(
                    id = "inscryption_squirrel_starter",
                    passcode = "0001",
                    name = "Squirrel Vessel",
                    baseVariantId = manifest.clientId,
                    cardType = "Sacrifice Vessel",
                    cost = 0,
                    attack = 0,
                    defense = 1,
                    abilityText = "0 Blood. Sacrifice for +1 Blood.",
                    artResId = null
                )
                val oppBeast = baseState.opponentDeck.firstOrNull()?.copy(attack = 2, defense = 2, cost = 1)
                    ?: CardTemplate(
                        id = "leshy_coyote",
                        passcode = "0002",
                        name = "Timber Coyote",
                        baseVariantId = manifest.clientId,
                        cardType = "Beast",
                        cost = 1,
                        attack = 2,
                        defense = 1,
                        abilityText = "Leshy frontline beast.",
                        artResId = null
                    )
                val lanes = (0 until 4).map { idx ->
                    ArenaLocationLane(
                        laneIndex = idx,
                        locationName = "Lane ${idx + 1}",
                        modifierRule = if (idx == 0) "Blood Altar" else "Opposing Combat",
                        powerBonusPerCard = 0,
                        playerCards = if (idx == 0) listOf(squirrel) else emptyList(),
                        opponentCards = if (idx == 2) listOf(oppBeast) else emptyList()
                    )
                }
                val normalizedHand = baseState.playerHand.mapIndexed { i, c ->
                    c.copy(
                        cost = if (i == 0) 0 else (i % 2) + 1,
                        attack = if (c.attack > 10) ((c.attack / 700).coerceIn(1, 5)) else c.attack.coerceIn(1, 5),
                        defense = if (c.defense > 10) ((c.defense / 700).coerceIn(1, 6)) else c.defense.coerceIn(1, 6)
                    )
                }
                state = state.copy(
                    playerHand = normalizedHand,
                    playerLife = 5L,
                    opponentLife = 5L,
                    scalesBalance = 0,
                    bloodAvailable = 0,
                    locationLanes = lanes,
                    statusBanner = "Inscryption 4-Lane Scales • Tip Scales to +5! Sacrifice a lane vessel for Blood."
                )
            }

            ClientBoardMode.GWENT_THREE_ROWS -> {
                val oppLead = baseState.opponentDeck.firstOrNull()
                val gwent = GwentRoundState(
                    roundNumber = 1,
                    opponentMelee = if (oppLead != null) listOf(oppLead) else emptyList()
                )
                state = state.copy(
                    playerLife = gwent.playerTotal().toLong(),
                    opponentLife = gwent.opponentTotal().toLong(),
                    gwentState = gwent,
                    statusBanner = "Gwent Round 1 (Best of 3) • Play into Melee, Ranged, or Siege — or Pass Round."
                )
            }

            ClientBoardMode.ROGUELIKE_INTENT_STAGE -> {
                val roguelikeCards = listOf(
                    CardTemplate(
                        id = "rl_strike_1", passcode = "101", name = "Iron Strike",
                        baseVariantId = manifest.clientId, cardType = "Attack",
                        cost = 1, attack = 8, defense = 0,
                        abilityText = "Deal 8 damage to enemy.", artResId = null
                    ),
                    CardTemplate(
                        id = "rl_defend_1", passcode = "102", name = "Aegis Defend",
                        baseVariantId = manifest.clientId, cardType = "Skill",
                        cost = 1, attack = 0, defense = 7,
                        abilityText = "Gain 7 Block.", artResId = null
                    ),
                    CardTemplate(
                        id = "rl_bash_1", passcode = "103", name = "Meteor Bash",
                        baseVariantId = manifest.clientId, cardType = "Attack",
                        cost = 2, attack = 14, defense = 0,
                        abilityText = "Deal 14 heavy damage.", artResId = null
                    ),
                    CardTemplate(
                        id = "rl_guard_2", passcode = "104", name = "Iron Wave",
                        baseVariantId = manifest.clientId, cardType = "Hybrid",
                        cost = 1, attack = 5, defense = 5,
                        abilityText = "Deal 5 damage & gain 5 Block.", artResId = null
                    ),
                    CardTemplate(
                        id = "rl_strike_2", passcode = "105", name = "Twin Slash",
                        baseVariantId = manifest.clientId, cardType = "Attack",
                        cost = 1, attack = 10, defense = 0,
                        abilityText = "Deal 10 swift damage.", artResId = null
                    )
                )
                val deck = (0 until 15).map { idx ->
                    val base = roguelikeCards[idx % roguelikeCards.size]
                    base.copy(id = "${base.id}_d$idx")
                }
                val encounter = RoguelikeEncounterState(
                    playerBlock = 0,
                    enemyName = "Void Sentinel",
                    enemyHp = 45,
                    enemyMaxHp = 45,
                    enemyIntentDamage = 10,
                    enemyIntentLabel = "⚔ Strike 10"
                )
                state = state.copy(
                    playerLife = 70L,
                    opponentLife = encounter.enemyHp.toLong(),
                    playerResource = 3,
                    playerMaxResource = 3,
                    playerHand = deck.take(5),
                    playerDeck = deck.drop(5),
                    roguelikeState = encounter,
                    statusBanner = "Encounter: ${encounter.enemyName} (${encounter.enemyIntentLabel}) • 3 Energy ready."
                )
            }

            ClientBoardMode.STANDARD_ROWS -> {
                // Keep standard 5x4 board rows initialized with manifest life/resource profile
                val starterOpp = state.entities.firstOrNull { it.isOpponent && !it.isBackRow && it.card != null }
                if (manifest.combat == ClientCombatRule.VANGUARD_DRIVE_TRIGGER ||
                    manifest.combat == ClientCombatRule.ONE_PIECE_POWER_LIFE ||
                    manifest.combat == ClientCombatRule.DIGIMON_SECURITY_CHECK
                ) {
                    // Scale card ATK nicely for readable high-power battles
                    val normalizedHand = state.playerHand.map { card ->
                        if (card.attack < 1000) card.copy(attack = (card.attack.coerceAtLeast(3) * 1000), defense = (card.defense.coerceAtLeast(2) * 1000))
                        else card
                    }
                    state = state.copy(playerHand = normalizedHand)
                }
                if (starterOpp == null) {
                    state = state.copy(statusBanner = "Mounted ${manifest.clientName} (${manifest.familyLabel}) • Ready.")
                }
            }
        }
        return state
    }

    fun playHandCardWithRules(
        state: ClientSessionPlayState,
        handIndex: Int,
        toBackRow: Boolean = false,
        defensePosture: Boolean = false,
        elevationY: Float = 0f
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val manifest = state.activeManifest
            ?: return ClientSessionPlayReducer.playHandCard(state, handIndex, toBackRow, defensePosture, elevationY)
        if (handIndex !in state.playerHand.indices) return state

        // Forbidden Memories Hand Fusion intercept when first card is primed
        if (manifest.videoGameTwist == ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION &&
            state.selectedHandIndexForTwist != null
        ) {
            val firstIdx = state.selectedHandIndexForTwist
            if (firstIdx == handIndex) {
                return state.copy(
                    selectedHandIndexForTwist = null,
                    statusBanner = "Cancelled Hand Fusion selection."
                )
            }
            return performForbiddenMemoriesFusion(state, firstIdx, handIndex)
        }

        // Route non-standard board modes to sensible quick-play defaults
        when (manifest.boardMode) {
            ClientBoardMode.ROGUELIKE_INTENT_STAGE ->
                return playRoguelikeCardOrEndTurn(state, handIndex = handIndex, endTurn = false)
            ClientBoardMode.GWENT_THREE_ROWS ->
                return playGwentCardOrPass(state, handIndex = handIndex, rowKind = if (toBackRow) 1 else 0, passRound = false)
            ClientBoardMode.THREE_LOCATIONS_LANE ->
                return playCardToLocationOrLane(state, handIndex = handIndex, laneIndex = handIndex % 3)
            ClientBoardMode.FOUR_LANE_SCALES -> {
                val emptyLane = state.locationLanes.firstOrNull { it.playerCards.isEmpty() }?.laneIndex ?: 0
                return playCardToLocationOrLane(state, handIndex = handIndex, laneIndex = emptyLane)
            }
            ClientBoardMode.TRIPLE_TRIAD_3X3,
            ClientBoardMode.TACTICAL_TERRAIN_5X5 -> {
                return state.copy(
                    selectedHandIndexForTwist = handIndex,
                    statusBanner = "Selected '${state.playerHand[handIndex].name}' — tap any open grid tile to deploy!"
                )
            }
            ClientBoardMode.STANDARD_ROWS -> Unit
        }

        val card = state.playerHand[handIndex]
        val cardCost = effectiveRuleCost(card, manifest, state)

        // Economy-specific validation & deductions
        when (manifest.economy) {
            ClientEconomyRule.YGO_SUMMON_LIMIT -> {
                if (!toBackRow && state.normalSummonsUsed >= 1) {
                    return state.copy(
                        statusBanner = "Normal Summon limit reached (1/turn in ${manifest.familyLabel}). Deploy Back Row or End Turn."
                    )
                }
                val played = ClientSessionPlayReducer.playHandCard(
                    state = state.copy(playerResource = state.playerResource.coerceAtLeast(cardCost)),
                    handIndex = handIndex,
                    toBackRow = toBackRow,
                    defensePosture = defensePosture,
                    elevationY = elevationY
                )
                return if (played.playerHand.size < state.playerHand.size) {
                    played.copy(
                        normalSummonsUsed = if (!toBackRow) state.normalSummonsUsed + 1 else state.normalSummonsUsed,
                        playerResource = if (!toBackRow) 0 else played.playerResource
                    )
                } else played
            }

            ClientEconomyRule.YGO_RUSH_DRAW_5 -> {
                val played = ClientSessionPlayReducer.playHandCard(
                    state = state.copy(playerResource = 99, playerMaxResource = 99),
                    handIndex = handIndex,
                    toBackRow = toBackRow,
                    defensePosture = defensePosture,
                    elevationY = elevationY
                )
                return played.copy(
                    playerResource = 99,
                    playerMaxResource = 99,
                    normalSummonsUsed = state.normalSummonsUsed + 1,
                    statusBanner = "Rush Summoned '${card.name}' (Unlimited Summons active!)."
                )
            }

            ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> {
                val playCost = card.cost.coerceIn(1, 5)
                val targetSlot = state.entities.firstOrNull { !it.isOpponent && it.isBackRow == toBackRow && it.card == null }
                    ?: return state.copy(statusBanner = "Battle Area is full.")
                val nextMemory = state.memoryGauge - playCost
                val updatedEntities = state.entities.map { entity ->
                    if (entity.slotId == targetSlot.slotId) {
                        entity.copy(
                            card = card,
                            isDefenseOrTapped = defensePosture,
                            hasAttackedThisTurn = false,
                            coord3D = entity.coord3D.copy(y = elevationY.coerceIn(0f, 1.5f))
                        )
                    } else entity
                }
                val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }
                val postPlay = state.copy(
                    playerHand = nextHand,
                    entities = updatedEntities,
                    memoryGauge = nextMemory,
                    playerResource = nextMemory,
                    statusBanner = "Played '${card.name}' (-$playCost Memory -> Gauge $nextMemory)."
                )
                return if (nextMemory < 0) {
                    val afterAi = endTurnWithRules(postPlay)
                    afterAi.copy(
                        statusBanner = "Memory crossed 0 ($nextMemory)! Opponent took turn -> ${afterAi.statusBanner}"
                    )
                } else {
                    postPlay
                }
            }

            ClientEconomyRule.LOR_SPELL_MANA_BANK -> {
                val totalAvailable = state.playerResource + if (toBackRow) state.bonusResourcePool else 0
                if (totalAvailable < cardCost) {
                    return state.copy(
                        statusBanner = "Need $cardCost Mana (have ${state.playerResource} Mana + ${state.bonusResourcePool} Spell Mana)."
                    )
                }
                val spellUsed = if (toBackRow) minOf(state.bonusResourcePool, cardCost) else 0
                val mainUsed = (cardCost - spellUsed).coerceAtLeast(0)
                val played = ClientSessionPlayReducer.playHandCard(
                    state = state.copy(playerResource = state.playerResource.coerceAtLeast(cardCost)),
                    handIndex = handIndex,
                    toBackRow = toBackRow,
                    defensePosture = defensePosture,
                    elevationY = elevationY
                )
                return if (played.playerHand.size < state.playerHand.size) {
                    played.copy(
                        playerResource = (state.playerResource - mainUsed).coerceAtLeast(0),
                        bonusResourcePool = (state.bonusResourcePool - spellUsed).coerceAtLeast(0),
                        statusBanner = "Played '${card.name}' (spent $mainUsed Mana, $spellUsed Spell Mana)."
                    )
                } else played
            }

            else -> {
                if (state.playerResource < cardCost) {
                    return state.copy(
                        statusBanner = "Need $cardCost ${manifest.resourceLabel} to play '${card.name}' (have ${state.playerResource})."
                    )
                }
                val played = ClientSessionPlayReducer.playHandCard(
                    state = state.copy(playerResource = state.playerResource.coerceAtLeast(cardCost)),
                    handIndex = handIndex,
                    toBackRow = toBackRow,
                    defensePosture = defensePosture,
                    elevationY = elevationY
                )
                return if (played.playerHand.size < state.playerHand.size) {
                    played.copy(playerResource = (state.playerResource - cardCost).coerceAtLeast(0))
                } else played
            }
        }
    }

    fun executeSignatureTwistAction(
        state: ClientSessionPlayState,
        targetSlotId: String? = null
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val manifest = state.activeManifest ?: return state
        val activeSlotId = targetSlotId
            ?: state.selectedAttackerSlotId
            ?: state.entities.firstOrNull { !it.isOpponent && !it.isBackRow && it.card != null }?.slotId

        return when (manifest.videoGameTwist) {
            ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION -> {
                if (state.playerHand.size < 2) {
                    state.copy(statusBanner = "Need at least 2 cards in hand to Hand-Fuse!")
                } else if (state.selectedHandIndexForTwist == null) {
                    state.copy(
                        selectedHandIndexForTwist = 0,
                        statusBanner = "Hand-Fusion primed with '${state.playerHand[0].name}' — tap a 2nd hand card to fuse!"
                    )
                } else {
                    val secondIdx = if (state.selectedHandIndexForTwist == 0) 1 else 0
                    performForbiddenMemoriesFusion(state, state.selectedHandIndexForTwist, secondIdx)
                }
            }

            ClientVideoGameTwist.SPEED_DUEL_SKILL -> {
                if (state.skillUsedThisMatch) {
                    return state.copy(statusBanner = "Speed Duel Skill was already activated this match.")
                }
                val buffedEntities = state.entities.map { entity ->
                    if (!entity.isOpponent && entity.card != null) {
                        entity.copy(card = entity.card.copy(attack = entity.card.attack + 500))
                    } else entity
                }
                val withDraw = ClientSessionPlayReducer.drawCard(state.copy(entities = buffedEntities))
                withDraw.copy(
                    skillUsedThisMatch = true,
                    statusBanner = "SKILL ACTIVATED! All friendly units gained +500 ATK & Drew 1 card!"
                )
            }

            ClientVideoGameTwist.RUSH_DUEL_DRAW_5 -> {
                val boosted = state.entities.map { entity ->
                    if (!entity.isOpponent && entity.card != null) {
                        entity.copy(card = entity.card.copy(attack = entity.card.attack + 300))
                    } else entity
                }
                state.copy(
                    entities = boosted,
                    statusBanner = "RUSH SURGE! Friendly units gained +300 ATK this turn!"
                )
            }

            ClientVideoGameTwist.MTGA_ALCHEMY_CONJURE -> {
                if (state.playerHand.size >= 8) {
                    return state.copy(statusBanner = "Hand is full (8 cards) — cannot Conjure.")
                }
                val conjured = CardTemplate(
                    id = "alchemy_conjured_${state.turnNumber}_${state.playerHand.size}",
                    passcode = "7700${state.turnNumber}",
                    name = "Spellbook Aetherbolt",
                    baseVariantId = manifest.clientId,
                    cardType = "Conjured Spell",
                    cost = 1,
                    attack = 4,
                    defense = 4,
                    abilityText = "Alchemy Conjured card from Spellbook.",
                    artResId = null
                )
                state.copy(
                    playerHand = state.playerHand + conjured,
                    statusBanner = "ALCHEMY CONJURE! Added '${conjured.name}' directly to your hand."
                )
            }

            ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS -> {
                if (state.bonusResourcePool <= 0) {
                    return state.copy(statusBanner = "No Evolve Points (EP) remaining.")
                }
                val slot = state.entities.firstOrNull { it.slotId == activeSlotId && !it.isOpponent && it.card != null }
                    ?: return state.copy(statusBanner = "Deploy or select a friendly follower to Evolve.")
                val evolved = slot.card!!.copy(
                    name = "${slot.card.name} [Evolved]",
                    attack = slot.card.attack + 2,
                    defense = slot.card.defense + 2
                )
                val updated = state.entities.map { entity ->
                    if (entity.slotId == slot.slotId) {
                        entity.copy(card = evolved, isDefenseOrTapped = false, hasAttackedThisTurn = false)
                    } else entity
                }
                state.copy(
                    bonusResourcePool = state.bonusResourcePool - 1,
                    entities = updated,
                    statusBanner = "EVOLVED '${slot.card.name}' (+2/+2 & Rush)! EP left: ${state.bonusResourcePool - 1}."
                )
            }

            ClientVideoGameTwist.POKEMON_POCKET_3PT -> {
                attachEnergyOrBuff(state, activeSlotId, bonusAtk = 30, label = "Pocket Energy")
            }

            ClientVideoGameTwist.INSCRYPTION_SIGILS -> {
                if (state.playerHand.size >= 8) {
                    state.copy(statusBanner = "Hand full (8 cards).")
                } else {
                    val squirrel = CardTemplate(
                        id = "squirrel_draw_${state.turnNumber}_${state.playerHand.size}",
                        passcode = "0001",
                        name = "Squirrel Vessel",
                        baseVariantId = manifest.clientId,
                        cardType = "Vessel",
                        cost = 0,
                        attack = 0,
                        defense = 1,
                        abilityText = "Free vessel for Blood sacrifice.",
                        artResId = null
                    )
                    state.copy(
                        playerHand = state.playerHand + squirrel,
                        statusBanner = "Drew a free Squirrel Vessel from the Squirrel Deck!"
                    )
                }
            }

            ClientVideoGameTwist.SLAY_SPIRE_INTENTS -> {
                val enc = state.roguelikeState ?: return state
                if (state.playerResource <= 0) {
                    return state.copy(statusBanner = "Need 1 Energy to Fortify.")
                }
                state.copy(
                    playerResource = state.playerResource - 1,
                    roguelikeState = enc.copy(playerBlock = enc.playerBlock + 5),
                    statusBanner = "Fortified! Gained +5 Block (Total Block: ${enc.playerBlock + 5})."
                )
            }

            ClientVideoGameTwist.MARVEL_SNAP_LOCATION_MODS -> {
                state.copy(
                    skillUsedThisMatch = true,
                    statusBanner = "OH SNAP! Stakes doubled to 4 Cubes — win 2 of 3 Locations!"
                )
            }

            ClientVideoGameTwist.DUELISTS_ROSES_TERRAIN_BUFF -> {
                val updated = state.gridCells.map { cell ->
                    if (cell.ownerPlayer == 1 && cell.terrainType == "NORMAL") {
                        cell.copy(terrainType = "FOREST")
                    } else cell
                }
                state.copy(
                    gridCells = updated,
                    statusBanner = "Terrain Shift! Player tiles transformed into FOREST (+300 ATK/DEF)!"
                )
            }

            ClientVideoGameTwist.TRIPLE_TRIAD_SAME_PLUS -> {
                state.copy(statusBanner = "Same / Plus capture combo rule is active on all 3x3 placements!")
            }

            ClientVideoGameTwist.NONE -> {
                // Economy/Combat-driven signature actions when twist == NONE
                when {
                    manifest.boardMode == ClientBoardMode.GWENT_THREE_ROWS ->
                        playGwentCardOrPass(state, handIndex = null, passRound = true)
                    manifest.economy == ClientEconomyRule.ONE_PIECE_DON -> {
                        if (state.playerResource <= 0) {
                            state.copy(statusBanner = "No active DON!! left to attach this turn.")
                        } else {
                            attachEnergyOrBuff(state, activeSlotId, bonusAtk = 1000, label = "DON!!", spendResource = 1)
                        }
                    }
                    manifest.economy == ClientEconomyRule.POKEMON_ENERGY ->
                        attachEnergyOrBuff(state, activeSlotId, bonusAtk = 30, label = "Energy", spendResource = 1)
                    manifest.economy == ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> {
                        val slot = state.entities.firstOrNull { it.slotId == activeSlotId && !it.isOpponent && it.card != null }
                            ?: return state.copy(statusBanner = "Deploy or select a Digimon to Digivolve.")
                        val digivolved = slot.card!!.copy(
                            name = "${slot.card.name} Lv.+1",
                            attack = slot.card.attack + 1000
                        )
                        val updatedEntities = state.entities.map { e ->
                            if (e.slotId == slot.slotId) e.copy(card = digivolved) else e
                        }
                        val nextMem = state.memoryGauge - 2
                        val drawnState = ClientSessionPlayReducer.drawCard(
                            state.copy(entities = updatedEntities, memoryGauge = nextMem, playerResource = nextMem)
                        )
                        val baseRes = drawnState.copy(
                            statusBanner = "DIGIVOLVED '${slot.card.name}' (+1000 DP, Drew 1, Memory $nextMem)!"
                        )
                        if (nextMem < 0) endTurnWithRules(baseRes) else baseRes
                    }
                    manifest.combat == ClientCombatRule.VANGUARD_DRIVE_TRIGGER -> {
                        attachEnergyOrBuff(state, activeSlotId, bonusAtk = 5000, label = "Vanguard Boost")
                    }
                    manifest.clientId.equals("ULTIMATE_TCG_WIP", ignoreCase = true) -> {
                        if (activeSlotId == null) {
                            state.copy(statusBanner = "Select a unit to shift 3D Elevation / Pulse!")
                        } else {
                            val currentUnit = state.entities.firstOrNull { it.slotId == activeSlotId }
                            val delta = if ((currentUnit?.coord3D?.y ?: 0f) >= 1.2f) -1.4f else 0.7f
                            ClientSessionPlayReducer.adjustEntityElevation3D(state, activeSlotId, delta)
                        }
                    }
                    else -> state
                }
            }
        }
    }

    fun resolveCombatWithRules(
        state: ClientSessionPlayState,
        attackerSlotId: String,
        targetOpponentSlotId: String?
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val manifest = state.activeManifest
            ?: return ClientSessionPlayReducer.resolveAttack(state, attackerSlotId, targetOpponentSlotId)

        val attacker = state.entities.firstOrNull {
            it.slotId == attackerSlotId && !it.isOpponent && !it.isBackRow && it.card != null
        } ?: return state
        val attackerCard = attacker.card ?: return state
        if (attacker.isDefenseOrTapped || attacker.hasAttackedThisTurn) return state

        return when (manifest.combat) {
            ClientCombatRule.VANGUARD_DRIVE_TRIGGER -> {
                val topCard = state.playerDeck.firstOrNull()
                val nextDeck = if (topCard != null) state.playerDeck.drop(1) else state.playerDeck
                val triggerRoll = ((topCard?.attack ?: state.turnNumber) + state.turnNumber) % 4
                var bonusPower = 0
                var damageDealt = 1L
                var healPlayer = 0L
                var triggerText = "No Trigger"
                var nextHand = state.playerHand
                when (triggerRoll) {
                    0 -> {
                        bonusPower = 10000
                        damageDealt = 2L
                        triggerText = "CRITICAL TRIGGER (+10000 PWR, +1 DMG)"
                    }
                    1 -> {
                        healPlayer = 1L
                        triggerText = "HEAL TRIGGER (+1 Guard)"
                    }
                    2 -> {
                        if (nextHand.size < 8 && topCard != null) nextHand = nextHand + topCard
                        triggerText = "DRAW TRIGGER (+1 Card)"
                    }
                    else -> {
                        bonusPower = 10000
                        triggerText = "FRONT TRIGGER (+10000 PWR)"
                    }
                }
                val nextOppGuard = (state.opponentLife - damageDealt).coerceAtLeast(0L)
                val nextPlrGuard = (state.playerLife + healPlayer).coerceAtMost(manifest.startingScore)
                val updatedEntities = state.entities.map { entity ->
                    if (entity.slotId == attackerSlotId) {
                        entity.copy(
                            hasAttackedThisTurn = true,
                            card = attackerCard.copy(attack = attackerCard.attack + bonusPower)
                        )
                    } else entity
                }
                val won = nextOppGuard <= 0L
                state.copy(
                    currentPhase = TurnPhase.COMBAT,
                    playerLife = nextPlrGuard,
                    opponentLife = nextOppGuard,
                    playerDeck = nextDeck,
                    playerHand = nextHand,
                    entities = updatedEntities,
                    selectedAttackerSlotId = null,
                    isFinished = won,
                    winnerName = if (won) "Player" else "",
                    statusBanner = "DRIVE CHECK: $triggerText! '${attackerCard.name}' dealt $damageDealt Damage (${6 - nextOppGuard}/6)!"
                )
            }

            ClientCombatRule.DIGIMON_SECURITY_CHECK -> {
                if (targetOpponentSlotId != null) {
                    ClientSessionPlayReducer.resolveAttack(state, attackerSlotId, targetOpponentSlotId)
                } else {
                    val securityCard = state.opponentDeck.firstOrNull()
                    val nextOppDeck = if (securityCard != null) state.opponentDeck.drop(1) else state.opponentDeck
                    val secDp = securityCard?.attack ?: 1000
                    val nextSec = (state.opponentLife - 1L).coerceAtLeast(0L)
                    val attackerDestroyed = secDp > attackerCard.attack
                    val updatedEntities = state.entities.map { entity ->
                        if (entity.slotId == attackerSlotId) {
                            if (attackerDestroyed) entity.copy(card = null, hasAttackedThisTurn = false)
                            else entity.copy(hasAttackedThisTurn = true)
                        } else entity
                    }
                    val won = nextSec <= 0L
                    state.copy(
                        currentPhase = TurnPhase.COMBAT,
                        opponentLife = nextSec,
                        opponentDeck = nextOppDeck,
                        entities = updatedEntities,
                        selectedAttackerSlotId = null,
                        playerGraveyardCount = state.playerGraveyardCount + if (attackerDestroyed) 1 else 0,
                        isFinished = won,
                        winnerName = if (won) "Player" else "",
                        statusBanner = "SECURITY CHECK vs '${securityCard?.name ?: "Security"}' ($secDp DP)! " +
                            if (attackerDestroyed) "'${attackerCard.name}' deleted! Security left: $nextSec."
                            else "Check cleared! Security left: $nextSec."
                    )
                }
            }

            ClientCombatRule.POKEMON_PRIZE_KO -> {
                val baseAfter = ClientSessionPlayReducer.resolveAttack(state, attackerSlotId, targetOpponentSlotId)
                val knockedOut = baseAfter.opponentGraveyardCount > state.opponentGraveyardCount
                val prizeDelta = if (knockedOut || targetOpponentSlotId == null) 1L else 0L
                val nextPrizes = (state.opponentLife - prizeDelta).coerceAtLeast(0L)
                val won = nextPrizes <= 0L
                val modeTag = if (manifest.videoGameTwist == ClientVideoGameTwist.POKEMON_POCKET_3PT) "Point" else "Prize"
                baseAfter.copy(
                    opponentLife = nextPrizes,
                    isFinished = won,
                    winnerName = if (won) "Player" else "",
                    statusBanner = if (prizeDelta > 0L) {
                        "KO! Claimed 1 $modeTag! Remaining to win: $nextPrizes."
                    } else baseAfter.statusBanner
                )
            }

            ClientCombatRule.ONE_PIECE_POWER_LIFE -> {
                val leaderThreshold = 5000
                if (targetOpponentSlotId != null) {
                    ClientSessionPlayReducer.resolveAttack(state, attackerSlotId, targetOpponentSlotId)
                } else {
                    val effectivePwr = attackerCard.attack.coerceAtLeast(1000)
                    val hitLeader = effectivePwr >= leaderThreshold || !state.hasOpponentFrontline
                    val nextLife = if (hitLeader) (state.opponentLife - 1L).coerceAtLeast(0L) else state.opponentLife
                    val updatedEntities = state.entities.map { e ->
                        if (e.slotId == attackerSlotId) e.copy(hasAttackedThisTurn = true) else e
                    }
                    val won = nextLife <= 0L
                    state.copy(
                        currentPhase = TurnPhase.COMBAT,
                        opponentLife = nextLife,
                        entities = updatedEntities,
                        selectedAttackerSlotId = null,
                        isFinished = won,
                        winnerName = if (won) "Player" else "",
                        statusBanner = if (hitLeader) {
                            "'${attackerCard.name}' ($effectivePwr PWR) broke Leader Life! Remaining Life: $nextLife."
                        } else {
                            "'${attackerCard.name}' ($effectivePwr PWR) blocked by Leader ($leaderThreshold PWR). Attach DON!!"
                        }
                    )
                }
            }

            ClientCombatRule.DIGITAL_DIRECT_TARGET -> {
                if (targetOpponentSlotId == null) {
                    val dmg = (if (attackerCard.attack > 50) attackerCard.attack / 500 else attackerCard.attack).coerceAtLeast(1).toLong()
                    val nextOpp = (state.opponentLife - dmg).coerceAtLeast(0L)
                    val updated = state.entities.map { e ->
                        if (e.slotId == attackerSlotId) e.copy(hasAttackedThisTurn = true) else e
                    }
                    val won = nextOpp <= 0L
                    state.copy(
                        currentPhase = TurnPhase.COMBAT,
                        opponentLife = nextOpp,
                        entities = updated,
                        selectedAttackerSlotId = null,
                        isFinished = won,
                        winnerName = if (won) "Player" else "",
                        statusBanner = "Direct Face Strike! '${attackerCard.name}' dealt $dmg ${manifest.scoreLabel}!"
                    )
                } else {
                    ClientSessionPlayReducer.resolveAttack(state, attackerSlotId, targetOpponentSlotId)
                }
            }

            else -> ClientSessionPlayReducer.resolveAttack(state, attackerSlotId, targetOpponentSlotId)
        }
    }

    /**
     * Triple Triad 3x3 placement with directional N/E/S/W edge comparison,
     * Same/Plus combo flips, AI response, and 9/9 match completion.
     */
    fun placeOnTripleTriadGrid(
        state: ClientSessionPlayState,
        handIndex: Int,
        row: Int,
        col: Int,
        overrideRanks: DirectionalCardRanks? = null
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        if (handIndex !in state.playerHand.indices) return state
        val targetCell = state.gridCells.firstOrNull { it.row == row && it.col == col } ?: return state
        if (targetCell.card != null) {
            return state.copy(statusBanner = "Tile ($row, $col) is already occupied.")
        }

        val card = state.playerHand[handIndex]
        val ranks = overrideRanks ?: deriveDirectionalRanks(card)
        var workingCells = state.gridCells.map { cell ->
            if (cell.row == row && cell.col == col) {
                cell.copy(ownerPlayer = 1, card = card, directionalRanks = ranks)
            } else cell
        }
        val (afterPlayerFlips, playerFlipCount, samePlusTriggered) = applyTripleTriadCaptures(
            cells = workingCells,
            placedRow = row,
            placedCol = col,
            placedOwner = 1,
            placedRanks = ranks
        )
        workingCells = afterPlayerFlips
        var nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }
        var nextOppDeck = state.opponentDeck
        var aiNote = ""

        // Opponent AI places 1 card if open cells remain
        val emptyCellsAfterPlayer = workingCells.filter { it.card == null }
        if (emptyCellsAfterPlayer.isNotEmpty() && nextOppDeck.isNotEmpty()) {
            val aiCell = emptyCellsAfterPlayer.first()
            val aiCard = nextOppDeck.first()
            nextOppDeck = nextOppDeck.drop(1)
            val aiRanks = deriveDirectionalRanks(aiCard)
            workingCells = workingCells.map { c ->
                if (c.row == aiCell.row && c.col == aiCell.col) {
                    c.copy(ownerPlayer = 2, card = aiCard, directionalRanks = aiRanks)
                } else c
            }
            val (afterAiFlips, aiFlipCount, _) = applyTripleTriadCaptures(
                cells = workingCells,
                placedRow = aiCell.row,
                placedCol = aiCell.col,
                placedOwner = 2,
                placedRanks = aiRanks
            )
            workingCells = afterAiFlips
            aiNote = " | AI placed '${aiCard.name}' (${aiFlipCount} flip)."
        }

        val playerBoardCount = workingCells.count { it.ownerPlayer == 1 }
        val oppBoardCount = workingCells.count { it.ownerPlayer == 2 }
        val playerScore = (playerBoardCount + nextHand.size).toLong()
        val oppScore = (oppBoardCount + (9 - workingCells.count { it.card != null }).coerceAtLeast(0) / 2).toLong()
        val filledCount = workingCells.count { it.card != null }
        val finished = filledCount >= 9
        val winner = when {
            !finished -> ""
            playerBoardCount > oppBoardCount -> "Player"
            oppBoardCount > playerBoardCount -> "Opponent AI"
            else -> "Draw"
        }

        val comboTag = if (samePlusTriggered) " [SAME/PLUS COMBO!]" else ""
        return state.copy(
            turnNumber = state.turnNumber + 1,
            playerHand = nextHand,
            opponentDeck = nextOppDeck,
            gridCells = workingCells,
            selectedHandIndexForTwist = null,
            playerLife = if (finished) playerBoardCount.toLong() else playerScore,
            opponentLife = if (finished) oppBoardCount.toLong() else oppScore,
            isFinished = finished,
            winnerName = winner,
            statusBanner = if (finished) {
                "3x3 Complete! Score: Player $playerBoardCount - $oppBoardCount Opponent. Winner: $winner!"
            } else {
                "Placed '${card.name}' at ($row,$col): flipped $playerFlipCount$comboTag$aiNote"
            }
        )
    }

    /**
     * Tactical 5x5 Terrain Grid (Duelists of the Roses / Capsule Monsters / Chaotic):
     * deploy hand card to an open player tile OR select & move an existing player unit to an adjacent tile,
     * applying terrain bonuses (`FOREST +300`, `WASTELAND +200`, `CRUSH -200`) and resolving clashes.
     */
    fun actOnTacticalTerrainGrid(
        state: ClientSessionPlayState,
        handIndexOrNull: Int?,
        row: Int,
        col: Int
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val targetCell = state.gridCells.firstOrNull { it.row == row && it.col == col } ?: return state

        // 1. Deploy from hand onto an empty cell
        if (handIndexOrNull != null && handIndexOrNull in state.playerHand.indices) {
            if (targetCell.card != null) {
                return state.copy(statusBanner = "Cell ($row,$col) is occupied. Tap an empty tile to deploy.")
            }
            val card = state.playerHand[handIndexOrNull]
            val mod = terrainModifier(targetCell.terrainType)
            val updatedCells = state.gridCells.map { c ->
                if (c.row == row && c.col == col) c.copy(ownerPlayer = 1, card = card) else c
            }
            val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndexOrNull) }
            return state.copy(
                playerHand = nextHand,
                gridCells = updatedCells,
                selectedHandIndexForTwist = null,
                selectedGridCell = row to col,
                statusBanner = "Deployed '${card.name}' on ${targetCell.terrainType} (${formatSigned(mod)} ATK/DEF)."
            )
        }

        // 2. Select or move existing player unit
        val selectedPos = state.selectedGridCell
        if (selectedPos == null) {
            return if (targetCell.ownerPlayer == 1 && targetCell.card != null) {
                state.copy(
                    selectedGridCell = row to col,
                    statusBanner = "Selected '${targetCell.card.name}' on ${targetCell.terrainType} — tap an adjacent tile to move/clash!"
                )
            } else {
                state.copy(statusBanner = "Tap a hand card to deploy, or tap one of your units to move.")
            }
        }

        if (selectedPos == (row to col)) {
            return state.copy(selectedGridCell = null, statusBanner = "Cleared tile selection.")
        }

        val sourceCell = state.gridCells.firstOrNull { it.row == selectedPos.first && it.col == selectedPos.second }
            ?: return state.copy(selectedGridCell = null)
        val movingCard = sourceCell.card ?: return state.copy(selectedGridCell = null)
        val dist = abs(sourceCell.row - row) + abs(sourceCell.col - col)
        if (dist != 1) {
            return state.copy(statusBanner = "Units move 1 orthogonal step per action (distance was $dist).")
        }

        // Move into empty tile
        if (targetCell.card == null) {
            val movedCells = state.gridCells.map { c ->
                when {
                    c.row == sourceCell.row && c.col == sourceCell.col ->
                        c.copy(ownerPlayer = 0, card = null, isDeckLeader = false)
                    c.row == row && c.col == col ->
                        c.copy(ownerPlayer = 1, card = movingCard, isDeckLeader = sourceCell.isDeckLeader)
                    else -> c
                }
            }
            val mod = terrainModifier(targetCell.terrainType)
            return state.copy(
                gridCells = movedCells,
                selectedGridCell = null,
                statusBanner = "Moved '${movingCard.name}' to ($row,$col) [${targetCell.terrainType} ${formatSigned(mod)}]."
            )
        }

        // Friendly cell — switch selection
        if (targetCell.ownerPlayer == 1) {
            return state.copy(
                selectedGridCell = row to col,
                statusBanner = "Selected '${targetCell.card.name}' at ($row,$col)."
            )
        }

        // Enemy tile clash with terrain buffs!
        val enemyCard = targetCell.card
        val atkPower = movingCard.attack + terrainModifier(targetCell.terrainType)
        val defPower = enemyCard.attack + terrainModifier(targetCell.terrainType)
        return if (atkPower >= defPower) {
            val excess = (atkPower - defPower).coerceAtLeast(0).toLong()
            val nextOppLife = if (targetCell.isDeckLeader) 0L else (state.opponentLife - excess).coerceAtLeast(0L)
            val updated = state.gridCells.map { c ->
                when {
                    c.row == sourceCell.row && c.col == sourceCell.col ->
                        c.copy(ownerPlayer = 0, card = null, isDeckLeader = false)
                    c.row == row && c.col == col ->
                        c.copy(ownerPlayer = 1, card = movingCard, isDeckLeader = sourceCell.isDeckLeader)
                    else -> c
                }
            }
            val won = targetCell.isDeckLeader || nextOppLife <= 0L
            state.copy(
                opponentLife = nextOppLife,
                gridCells = updated,
                selectedGridCell = null,
                isFinished = won,
                winnerName = if (won) "Player" else "",
                statusBanner = if (won) {
                    "VICTORY! '${movingCard.name}' defeated Rival Deck Leader on ${targetCell.terrainType}!"
                } else {
                    "'${movingCard.name}' ($atkPower) defeated '${enemyCard.name}' ($defPower) on ${targetCell.terrainType}!"
                }
            )
        } else {
            val recoil = (defPower - atkPower).toLong()
            val nextPlrLife = (state.playerLife - recoil).coerceAtLeast(0L)
            val updated = state.gridCells.map { c ->
                if (c.row == sourceCell.row && c.col == sourceCell.col && !sourceCell.isDeckLeader) {
                    c.copy(ownerPlayer = 0, card = null)
                } else c
            }
            val lost = nextPlrLife <= 0L
            state.copy(
                playerLife = nextPlrLife,
                gridCells = updated,
                selectedGridCell = null,
                isFinished = lost,
                winnerName = if (lost) "Opponent AI" else "",
                statusBanner = "'${enemyCard.name}' ($defPower) repelled '${movingCard.name}' ($atkPower) (-$recoil LP)!"
            )
        }
    }

    /**
     * Handles both:
     * - Marvel Snap / Cross Duel 3-Location power battle (6-turn match, win 2 of 3 Locations), AND
     * - Inscryption 4-Lane Blood Sacrifice + Opposing Lane Scales combat (-5..+5).
     */
    fun playCardToLocationOrLane(
        state: ClientSessionPlayState,
        handIndex: Int,
        laneIndex: Int,
        sacrificeSlotLane: Int? = null
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val manifest = state.activeManifest ?: return state
        if (handIndex !in state.playerHand.indices) return state
        val lane = state.locationLanes.firstOrNull { it.laneIndex == laneIndex } ?: return state
        val card = state.playerHand[handIndex]

        if (manifest.boardMode == ClientBoardMode.FOUR_LANE_SCALES) {
            var workingLanes = state.locationLanes.toMutableList()
            var blood = state.bloodAvailable
            val bloodCost = card.cost.coerceIn(0, 3)

            // Sacrifice specified lane card if requested or automatically when blood is needed
            val sacLaneIdx = sacrificeSlotLane ?: if (blood < bloodCost) {
                workingLanes.firstOrNull { it.playerCards.isNotEmpty() }?.laneIndex
            } else null

            if (sacLaneIdx != null && blood < bloodCost) {
                val idx = workingLanes.indexOfFirst { it.laneIndex == sacLaneIdx }
                if (idx >= 0 && workingLanes[idx].playerCards.isNotEmpty()) {
                    workingLanes[idx] = workingLanes[idx].copy(playerCards = workingLanes[idx].playerCards.drop(1))
                    blood += 1
                }
            }
            if (blood < bloodCost) {
                return state.copy(
                    statusBanner = "Need $bloodCost Blood to play '${card.name}' (have $blood). Draw a Squirrel or sacrifice a lane unit!"
                )
            }
            val targetIdx = workingLanes.indexOfFirst { it.laneIndex == laneIndex }
            if (targetIdx < 0) return state
            if (workingLanes[targetIdx].playerCards.isNotEmpty()) {
                return state.copy(statusBanner = "Lane ${laneIndex + 1} is already occupied.")
            }
            workingLanes[targetIdx] = workingLanes[targetIdx].copy(playerCards = listOf(card))
            val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }

            // Resolve immediate Inscryption opposing-lane combat strike for this lane
            val oppUnit = workingLanes[targetIdx].opponentCards.firstOrNull()
            var nextScales = state.scalesBalance
            val atk = card.attack.coerceIn(0, 6)
            val combatMsg = if (oppUnit == null) {
                nextScales = (nextScales + atk).coerceIn(-5, 5)
                "Direct lane hit (+$atk Scales -> $nextScales)!"
            } else {
                val remainingDef = oppUnit.defense - atk
                if (remainingDef <= 0) {
                    workingLanes[targetIdx] = workingLanes[targetIdx].copy(opponentCards = emptyList())
                    "Slew opposing '${oppUnit.name}'!"
                } else {
                    workingLanes[targetIdx] = workingLanes[targetIdx].copy(
                        opponentCards = listOf(oppUnit.copy(defense = remainingDef))
                    )
                    "Damaged '${oppUnit.name}' ($remainingDef HP left)."
                }
            }
            val won = nextScales >= 5
            val lost = nextScales <= -5
            return state.copy(
                playerHand = nextHand,
                bloodAvailable = (blood - bloodCost).coerceAtLeast(0),
                scalesBalance = nextScales,
                playerLife = (5 + nextScales).coerceIn(0, 10).toLong(),
                opponentLife = (5 - nextScales).coerceIn(0, 10).toLong(),
                locationLanes = workingLanes,
                isFinished = won || lost,
                winnerName = when {
                    won -> "Player"
                    lost -> "Opponent AI"
                    else -> ""
                },
                statusBanner = "Played '${card.name}' in Lane ${laneIndex + 1} ($bloodCost Blood). $combatMsg"
            )
        }

        // Marvel Snap / Cross Duel 3-Location Lane play
        val energyCost = card.cost.coerceIn(1, 6)
        if (state.playerResource < energyCost) {
            return state.copy(statusBanner = "Need $energyCost Energy for '${card.name}' (have ${state.playerResource}).")
        }
        if (lane.playerCards.size >= 4) {
            return state.copy(statusBanner = "${lane.locationName} is full (max 4 cards).")
        }
        val updatedLanes = state.locationLanes.map { l ->
            if (l.laneIndex == laneIndex) l.copy(playerCards = l.playerCards + card) else l
        }
        val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }
        val playerWinningLanes = updatedLanes.count { it.playerTotalPower() > it.opponentTotalPower() }
        val oppWinningLanes = updatedLanes.count { it.opponentTotalPower() > it.playerTotalPower() }
        return state.copy(
            playerResource = state.playerResource - energyCost,
            playerHand = nextHand,
            locationLanes = updatedLanes,
            playerLife = playerWinningLanes.toLong(),
            opponentLife = oppWinningLanes.toLong(),
            statusBanner = "Played '${card.name}' at ${lane.locationName} (Leading $playerWinningLanes/3 Locations)."
        )
    }

    /**
     * Gwent 3-Row (Melee/Ranged/Siege) card play & Best-of-3 Round Pass reducer.
     */
    fun playGwentCardOrPass(
        state: ClientSessionPlayState,
        handIndex: Int?,
        rowKind: Int = 0, // 0 = Melee, 1 = Ranged, 2 = Siege
        passRound: Boolean = false
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val gwent = state.gwentState ?: return state

        if (passRound) {
            var working = gwent.copy(playerPassed = true)
            var oppDeck = state.opponentDeck
            // Opponent plays 1 card if trailing & hasn't passed, otherwise passes
            if (!working.opponentPassed && working.opponentTotal() <= working.playerTotal() && oppDeck.isNotEmpty()) {
                val aiCard = oppDeck.first()
                oppDeck = oppDeck.drop(1)
                working = working.copy(opponentRanged = working.opponentRanged + aiCard)
            }
            working = working.copy(opponentPassed = true)
            return resolveGwentRound(state.copy(opponentDeck = oppDeck), working)
        }

        if (handIndex == null || handIndex !in state.playerHand.indices) return state
        val card = state.playerHand[handIndex]
        val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }
        var working = when (rowKind.coerceIn(0, 2)) {
            0 -> gwent.copy(playerMelee = gwent.playerMelee + card)
            1 -> gwent.copy(playerRanged = gwent.playerRanged + card)
            else -> gwent.copy(playerSiege = gwent.playerSiege + card)
        }
        var oppDeck = state.opponentDeck
        var aiMsg = ""
        if (!working.opponentPassed && oppDeck.isNotEmpty()) {
            val aiCard = oppDeck.first()
            oppDeck = oppDeck.drop(1)
            working = when (state.turnNumber % 3) {
                0 -> working.copy(opponentMelee = working.opponentMelee + aiCard)
                1 -> working.copy(opponentRanged = working.opponentRanged + aiCard)
                else -> working.copy(opponentSiege = working.opponentSiege + aiCard)
            }
            aiMsg = " | Rival played '${aiCard.name}'."
        }
        val rowLabel = when (rowKind.coerceIn(0, 2)) {
            0 -> "Melee"
            1 -> "Ranged"
            else -> "Siege"
        }
        return state.copy(
            turnNumber = state.turnNumber + 1,
            playerHand = nextHand,
            opponentDeck = oppDeck,
            gwentState = working,
            playerLife = working.playerTotal().toLong(),
            opponentLife = working.opponentTotal().toLong(),
            statusBanner = "Played '${card.name}' to $rowLabel (${working.playerTotal()} vs ${working.opponentTotal()})$aiMsg"
        )
    }

    /**
     * Slay the Spire / Roguelike Deckbuilder reducer:
     * plays Strike/Defend/Hybrid cards for Energy, and on End Turn resolves enemy Intent minus Block,
     * cycles next Intent, refills Energy, and draws 5 fresh cards!
     */
    fun playRoguelikeCardOrEndTurn(
        state: ClientSessionPlayState,
        handIndex: Int?,
        endTurn: Boolean = false
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val enc = state.roguelikeState ?: return state

        if (endTurn) {
            val unblockedDamage = (enc.enemyIntentDamage - enc.playerBlock).coerceAtLeast(0)
            val nextPlayerHp = (state.playerLife - unblockedDamage.toLong()).coerceAtLeast(0L)
            val nextTurn = state.turnNumber + 1
            val nextIntentDmg = when (nextTurn % 3) {
                0 -> 14
                1 -> 10
                else -> 8
            }
            val nextIntentLabel = when (nextTurn % 3) {
                0 -> "☠ Heavy Cleave $nextIntentDmg"
                1 -> "⚔ Strike $nextIntentDmg"
                else -> "⚡ Quick Jab $nextIntentDmg"
            }

            // Cycle deck + refill 5 fresh cards
            var deckPool = state.playerDeck
            if (deckPool.size < 5) {
                deckPool = deckPool + state.playerHand
            }
            val freshHand = deckPool.take(5)
            val remainingDeck = deckPool.drop(5)
            val lost = nextPlayerHp <= 0L

            return state.copy(
                turnNumber = nextTurn,
                playerLife = nextPlayerHp,
                playerResource = state.playerMaxResource,
                playerHand = freshHand,
                playerDeck = remainingDeck,
                roguelikeState = enc.copy(
                    playerBlock = 0,
                    enemyIntentDamage = nextIntentDmg,
                    enemyIntentLabel = nextIntentLabel
                ),
                isFinished = lost,
                winnerName = if (lost) enc.enemyName else "",
                statusBanner = if (lost) {
                    "${enc.enemyName} dealt $unblockedDamage unblocked damage — Defeat!"
                } else {
                    "${enc.enemyName} attacked for ${enc.enemyIntentDamage} (Blocked ${enc.playerBlock}, took $unblockedDamage HP). Drew ${freshHand.size}!"
                }
            )
        }

        if (handIndex == null || handIndex !in state.playerHand.indices) return state
        val card = state.playerHand[handIndex]
        val energyCost = card.cost.coerceIn(0, 3)
        if (state.playerResource < energyCost) {
            return state.copy(statusBanner = "Need $energyCost Energy to play '${card.name}' (have ${state.playerResource}).")
        }
        val dmg = card.attack.coerceAtLeast(0)
        val blk = card.defense.coerceAtLeast(0)
        val nextEnemyHp = (enc.enemyHp - dmg).coerceAtLeast(0)
        val nextBlock = enc.playerBlock + blk
        val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }
        val won = nextEnemyHp <= 0

        return state.copy(
            playerResource = state.playerResource - energyCost,
            opponentLife = nextEnemyHp.toLong(),
            playerHand = nextHand,
            playerDeck = state.playerDeck + card, // cycle played card back to draw/discard cycle
            roguelikeState = enc.copy(playerBlock = nextBlock, enemyHp = nextEnemyHp),
            isFinished = won,
            winnerName = if (won) "Player" else "",
            statusBanner = if (won) {
                "'${card.name}' dealt $dmg damage — ${enc.enemyName} defeated! VICTORY!"
            } else {
                "Played '${card.name}': dealt $dmg DMG, +$blk Block (Block $nextBlock, Energy ${state.playerResource - energyCost})."
            }
        )
    }

    /**
     * Rule-aware End Turn supporting Rush Duel draw-to-5, LoR Spell Mana banking (max 3),
     * One Piece +2 DON!!, Pokémon Pocket auto-energy, Digimon Memory reset,
     * Marvel Snap 6-turn Location resolution, Inscryption opposing-lane AI combat, Gwent & Roguelike.
     */
    fun endTurnWithRules(state: ClientSessionPlayState): ClientSessionPlayState {
        if (state.isFinished) return state
        val manifest = state.activeManifest ?: return ClientSessionPlayReducer.endTurnAndRunOpponentAi(state)

        when (manifest.boardMode) {
            ClientBoardMode.ROGUELIKE_INTENT_STAGE ->
                return playRoguelikeCardOrEndTurn(state, handIndex = null, endTurn = true)

            ClientBoardMode.GWENT_THREE_ROWS ->
                return playGwentCardOrPass(state, handIndex = null, passRound = true)

            ClientBoardMode.THREE_LOCATIONS_LANE -> {
                var oppDeck = state.opponentDeck
                val updatedLanes = state.locationLanes.map { lane ->
                    if (lane.laneIndex == (state.turnNumber - 1) % 3 && lane.opponentCards.size < 4 && oppDeck.isNotEmpty()) {
                        val aiCard = oppDeck.first()
                        oppDeck = oppDeck.drop(1)
                        lane.copy(opponentCards = lane.opponentCards + aiCard)
                    } else lane
                }
                val pWins = updatedLanes.count { it.playerTotalPower() > it.opponentTotalPower() }
                val oWins = updatedLanes.count { it.opponentTotalPower() > it.playerTotalPower() }
                val finished = state.turnNumber >= 6
                val nextTurn = state.turnNumber + 1
                val nextEnergy = nextTurn.coerceAtMost(6)
                val withDraw = if (!finished && state.playerDeck.isNotEmpty() && state.playerHand.size < 7) {
                    state.copy(
                        playerHand = state.playerHand + state.playerDeck.first(),
                        playerDeck = state.playerDeck.drop(1)
                    )
                } else state
                val winner = when {
                    !finished -> ""
                    pWins > oWins -> "Player"
                    oWins > pWins -> "Opponent AI"
                    updatedLanes.sumOf { it.playerTotalPower() } >= updatedLanes.sumOf { it.opponentTotalPower() } -> "Player"
                    else -> "Opponent AI"
                }
                return withDraw.copy(
                    turnNumber = if (finished) 6 else nextTurn,
                    playerResource = nextEnergy,
                    playerMaxResource = nextEnergy,
                    opponentDeck = oppDeck,
                    locationLanes = updatedLanes,
                    playerLife = pWins.toLong(),
                    opponentLife = oWins.toLong(),
                    isFinished = finished,
                    winnerName = winner,
                    statusBanner = if (finished) {
                        "Final Turn 6 Resolved! Locations Won: Player $pWins - $oWins Rival. Winner: $winner!"
                    } else {
                        "Turn $nextTurn/6 • $nextEnergy Energy ready (Leading $pWins/3 Locations)."
                    }
                )
            }

            ClientBoardMode.FOUR_LANE_SCALES -> {
                // Enemy units strike opposing lanes and AI deploys 1 beast
                var scales = state.scalesBalance
                var workingLanes = state.locationLanes.toMutableList()
                workingLanes.forEachIndexed { idx, lane ->
                    val oppCard = lane.opponentCards.firstOrNull()
                    if (oppCard != null) {
                        val dmg = oppCard.attack.coerceIn(1, 5)
                        val plrCard = lane.playerCards.firstOrNull()
                        if (plrCard == null) {
                            scales = (scales - dmg).coerceIn(-5, 5)
                        } else {
                            val leftDef = plrCard.defense - dmg
                            workingLanes[idx] = lane.copy(
                                playerCards = if (leftDef <= 0) emptyList() else listOf(plrCard.copy(defense = leftDef))
                            )
                        }
                    }
                }
                var oppDeck = state.opponentDeck
                val openOppIdx = workingLanes.indexOfFirst { it.opponentCards.isEmpty() }
                if (openOppIdx >= 0 && oppDeck.isNotEmpty()) {
                    val aiBeast = oppDeck.first().copy(attack = 2, defense = 2, cost = 1)
                    oppDeck = oppDeck.drop(1)
                    workingLanes[openOppIdx] = workingLanes[openOppIdx].copy(opponentCards = listOf(aiBeast))
                }
                val lost = scales <= -5
                val drawnState = ClientSessionPlayReducer.drawCard(state)
                return drawnState.copy(
                    turnNumber = state.turnNumber + 1,
                    scalesBalance = scales,
                    playerLife = (5 + scales).coerceIn(0, 10).toLong(),
                    opponentLife = (5 - scales).coerceIn(0, 10).toLong(),
                    opponentDeck = oppDeck,
                    locationLanes = workingLanes,
                    isFinished = lost,
                    winnerName = if (lost) "Opponent AI" else "",
                    statusBanner = if (lost) {
                        "Scales tipped to -5 — Leshy claims victory!"
                    } else {
                        "Enemy beasts struck! Scales at $scales. Turn ${state.turnNumber + 1} ready."
                    }
                )
            }

            ClientBoardMode.TRIPLE_TRIAD_3X3,
            ClientBoardMode.TACTICAL_TERRAIN_5X5 -> {
                return state.copy(
                    turnNumber = state.turnNumber + 1,
                    selectedGridCell = null,
                    statusBanner = "Turn ${state.turnNumber + 1} ready on ${manifest.familyLabel}."
                )
            }

            ClientBoardMode.STANDARD_ROWS -> Unit
        }

        val unspentMana = state.playerResource.coerceAtLeast(0)
        val afterBaseAi = ClientSessionPlayReducer.endTurnAndRunOpponentAi(state)

        var nextHand = afterBaseAi.playerHand
        var nextDeck = afterBaseAi.playerDeck
        var nextRes = afterBaseAi.playerResource
        var nextMaxRes = afterBaseAi.playerMaxResource
        var nextBonus = afterBaseAi.bonusResourcePool
        var nextMemory = afterBaseAi.memoryGauge
        var extraNote = ""

        when (manifest.economy) {
            ClientEconomyRule.YGO_SUMMON_LIMIT -> {
                nextRes = 1
                nextMaxRes = 1
            }

            ClientEconomyRule.YGO_RUSH_DRAW_5 -> {
                // Rush Duel: draw until player has at least 5 cards in hand!
                val needed = (5 - nextHand.size).coerceAtLeast(0)
                if (needed > 0 && nextDeck.isNotEmpty()) {
                    val toDraw = minOf(needed, nextDeck.size)
                    nextHand = nextHand + nextDeck.take(toDraw)
                    nextDeck = nextDeck.drop(toDraw)
                }
                nextRes = 99
                nextMaxRes = 99
                extraNote = " • Rush Draw back to ${nextHand.size} cards!"
            }

            ClientEconomyRule.LOR_SPELL_MANA_BANK -> {
                nextBonus = (state.bonusResourcePool + unspentMana).coerceAtMost(3)
                nextMaxRes = (state.playerMaxResource + 1).coerceAtMost(manifest.maxResourceCap)
                nextRes = nextMaxRes
                extraNote = " • Spell Mana Banked: $nextBonus/3."
            }

            ClientEconomyRule.ONE_PIECE_DON -> {
                nextMaxRes = (state.playerMaxResource + 2).coerceAtMost(10)
                nextRes = nextMaxRes
                extraNote = " • +2 DON!! ($nextRes/10)."
            }

            ClientEconomyRule.POKEMON_ENERGY,
            ClientEconomyRule.POCKET_AUTO_ENERGY -> {
                nextMaxRes = (state.playerMaxResource + 1).coerceAtMost(manifest.maxResourceCap)
                nextRes = nextMaxRes
                extraNote = " • +1 ${manifest.resourceLabel} generated."
            }

            ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> {
                nextMemory = 3
                nextRes = 3
                nextMaxRes = 10
                extraNote = " • Memory reset to +3."
            }

            else -> {
                nextMaxRes = (state.playerMaxResource + 1).coerceAtMost(manifest.maxResourceCap)
                nextRes = nextMaxRes
            }
        }

        return afterBaseAi.copy(
            playerHand = nextHand,
            playerDeck = nextDeck,
            playerResource = nextRes,
            playerMaxResource = nextMaxRes,
            bonusResourcePool = nextBonus,
            memoryGauge = nextMemory,
            normalSummonsUsed = 0,
            selectedHandIndexForTwist = null,
            statusBanner = "${afterBaseAi.statusBanner}$extraNote"
        )
    }

    fun deriveDirectionalRanks(card: CardTemplate): DirectionalCardRanks {
        val seed = abs(card.name.hashCode() + card.attack * 7 + card.defense * 3)
        val baseBoost = (card.attack / 600).coerceIn(1, 4)
        val n = ((seed % 7) + baseBoost).coerceIn(1, 10)
        val e = (((seed / 7) % 7) + baseBoost).coerceIn(1, 10)
        val s = (((seed / 49) % 7) + baseBoost).coerceIn(1, 10)
        val w = (((seed / 343) % 7) + baseBoost).coerceIn(1, 10)
        return DirectionalCardRanks(north = n, east = e, south = s, west = w)
    }

    fun terrainModifier(terrainType: String): Int = when (terrainType.uppercase()) {
        "FOREST" -> 300
        "WASTELAND" -> 200
        "CRUSH" -> -200
        else -> 0
    }

    private fun performForbiddenMemoriesFusion(
        state: ClientSessionPlayState,
        idxA: Int,
        idxB: Int
    ): ClientSessionPlayState {
        if (idxA !in state.playerHand.indices || idxB !in state.playerHand.indices || idxA == idxB) {
            return state.copy(selectedHandIndexForTwist = null)
        }
        val targetSlot = state.entities.firstOrNull { !it.isOpponent && !it.isBackRow && it.card == null }
            ?: return state.copy(
                selectedHandIndexForTwist = null,
                statusBanner = "Frontline full — cannot summon Hand Fusion."
            )
        val cardA = state.playerHand[idxA]
        val cardB = state.playerHand[idxB]
        val fusedAtk = maxOf(cardA.attack, cardB.attack) + (minOf(cardA.attack, cardB.attack) / 2).coerceAtLeast(500)
        val fusedDef = maxOf(cardA.defense, cardB.defense) + 400
        val fusionMonster = CardTemplate(
            id = "fm_fusion_${cardA.id}_${cardB.id}",
            passcode = "888888",
            name = "${cardA.name.substringBefore(" ")}-${cardB.name.substringBefore(" ")} Fusion",
            baseVariantId = state.clientId,
            cardType = "Hand Fusion Monster",
            cost = 0,
            attack = fusedAtk,
            defense = fusedDef,
            attack21 = fusedAtk.toString(),
            defense21 = fusedDef.toString(),
            abilityText = "Fused from '${cardA.name}' + '${cardB.name}' directly from hand!",
            artResId = null
        )
        val removeSet = setOf(idxA, idxB)
        val nextHand = state.playerHand.filterIndexed { i, _ -> i !in removeSet }
        val nextEntities = state.entities.map { entity ->
            if (entity.slotId == targetSlot.slotId) {
                entity.copy(card = fusionMonster, isDefenseOrTapped = false, hasAttackedThisTurn = false)
            } else entity
        }
        return state.copy(
            playerHand = nextHand,
            entities = nextEntities,
            selectedHandIndexForTwist = null,
            normalSummonsUsed = state.normalSummonsUsed + 1,
            statusBanner = "HAND FUSION! '${cardA.name}' + '${cardB.name}' -> '${fusionMonster.name}' ($fusedAtk ATK)!"
        )
    }

    private fun attachEnergyOrBuff(
        state: ClientSessionPlayState,
        slotId: String?,
        bonusAtk: Int,
        label: String,
        spendResource: Int = 0
    ): ClientSessionPlayState {
        val target = state.entities.firstOrNull { it.slotId == slotId && !it.isOpponent && it.card != null }
            ?: return state.copy(statusBanner = "Deploy or select a friendly unit to attach $label.")
        val buffed = target.card!!.copy(attack = target.card.attack + bonusAtk)
        val updated = state.entities.map { e ->
            if (e.slotId == target.slotId) e.copy(card = buffed) else e
        }
        return state.copy(
            playerResource = (state.playerResource - spendResource).coerceAtLeast(0),
            entities = updated,
            statusBanner = "Attached $label to '${target.card.name}' (+$bonusAtk -> ${buffed.attack} ATK)!"
        )
    }

    private fun applyTripleTriadCaptures(
        cells: List<SpatialGridCell>,
        placedRow: Int,
        placedCol: Int,
        placedOwner: Int,
        placedRanks: DirectionalCardRanks
    ): Triple<List<SpatialGridCell>, Int, Boolean> {
        val enemyOwner = if (placedOwner == 1) 2 else 1
        data class NeighborCheck(val r: Int, val c: Int, val myEdge: Int, val oppEdge: Int)

        val checks = listOfNotNull(
            cells.firstOrNull { it.row == placedRow - 1 && it.col == placedCol && it.card != null }?.directionalRanks?.let {
                NeighborCheck(placedRow - 1, placedCol, placedRanks.north, it.south)
            },
            cells.firstOrNull { it.row == placedRow && it.col == placedCol + 1 && it.card != null }?.directionalRanks?.let {
                NeighborCheck(placedRow, placedCol + 1, placedRanks.east, it.west)
            },
            cells.firstOrNull { it.row == placedRow + 1 && it.col == placedCol && it.card != null }?.directionalRanks?.let {
                NeighborCheck(placedRow + 1, placedCol, placedRanks.south, it.north)
            },
            cells.firstOrNull { it.row == placedRow && it.col == placedCol - 1 && it.card != null }?.directionalRanks?.let {
                NeighborCheck(placedRow, placedCol - 1, placedRanks.west, it.east)
            }
        )

        val flipCoords = mutableSetOf<Pair<Int, Int>>()

        // Standard strict edge comparison
        checks.forEach { n ->
            val neighborCell = cells.first { it.row == n.r && it.col == n.c }
            if (neighborCell.ownerPlayer == enemyOwner && n.myEdge > n.oppEdge) {
                flipCoords.add(n.r to n.c)
            }
        }

        // Same / Plus rule: >=2 touching edges have equal values or identical sums
        var samePlusTriggered = false
        val sameMatches = checks.filter { it.myEdge == it.oppEdge }
        if (sameMatches.size >= 2) {
            samePlusTriggered = true
            sameMatches.forEach { n ->
                val neighborCell = cells.first { it.row == n.r && it.col == n.c }
                if (neighborCell.ownerPlayer == enemyOwner) flipCoords.add(n.r to n.c)
            }
        }
        val plusGroups = checks.groupBy { it.myEdge + it.oppEdge }.values.filter { it.size >= 2 }
        if (plusGroups.isNotEmpty()) {
            samePlusTriggered = true
            plusGroups.flatten().forEach { n ->
                val neighborCell = cells.first { it.row == n.r && it.col == n.c }
                if (neighborCell.ownerPlayer == enemyOwner) flipCoords.add(n.r to n.c)
            }
        }

        val updated = cells.map { cell ->
            if ((cell.row to cell.col) in flipCoords) cell.copy(ownerPlayer = placedOwner) else cell
        }
        return Triple(updated, flipCoords.size, samePlusTriggered)
    }

    private fun resolveGwentRound(
        state: ClientSessionPlayState,
        gwent: GwentRoundState
    ): ClientSessionPlayState {
        val pTotal = gwent.playerTotal()
        val oTotal = gwent.opponentTotal()
        val pWonRound = pTotal >= oTotal
        val oWonRound = oTotal >= pTotal
        val nextPRounds = gwent.playerRoundsWon + if (pWonRound) 1 else 0
        val nextORounds = gwent.opponentRoundsWon + if (oWonRound) 1 else 0
        val finished = nextPRounds >= 2 || nextORounds >= 2 || gwent.roundNumber >= 3
        val winner = when {
            !finished -> ""
            nextPRounds > nextORounds -> "Player"
            nextORounds > nextPRounds -> "Opponent AI"
            else -> "Draw"
        }
        val nextRoundState = if (finished) {
            gwent.copy(playerRoundsWon = nextPRounds, opponentRoundsWon = nextORounds)
        } else {
            GwentRoundState(
                roundNumber = gwent.roundNumber + 1,
                playerRoundsWon = nextPRounds,
                opponentRoundsWon = nextORounds
            )
        }
        // Draw 2 cards for next round
        var nextHand = state.playerHand
        var nextDeck = state.playerDeck
        if (!finished && nextDeck.isNotEmpty()) {
            val drawCount = minOf(2, nextDeck.size, (8 - nextHand.size).coerceAtLeast(0))
            nextHand = nextHand + nextDeck.take(drawCount)
            nextDeck = nextDeck.drop(drawCount)
        }
        return state.copy(
            playerHand = nextHand,
            playerDeck = nextDeck,
            gwentState = nextRoundState,
            playerLife = nextRoundState.playerTotal().toLong(),
            opponentLife = nextRoundState.opponentTotal().toLong(),
            isFinished = finished,
            winnerName = winner,
            statusBanner = if (finished) {
                "Gwent Match Complete ($nextPRounds-$nextORounds Rounds)! Winner: $winner!"
            } else {
                "Round ${gwent.roundNumber} (${pTotal} vs ${oTotal}) -> Rounds $nextPRounds-$nextORounds. Round ${nextRoundState.roundNumber} begins!"
            }
        )
    }

    private fun effectiveRuleCost(
        card: CardTemplate,
        manifest: ClientRuleManifest,
        state: ClientSessionPlayState
    ): Int {
        return when (manifest.economy) {
            ClientEconomyRule.YGO_SUMMON_LIMIT -> 1
            ClientEconomyRule.YGO_RUSH_DRAW_5,
            ClientEconomyRule.GWENT_NO_COST_PASS,
            ClientEconomyRule.GRID_PLACEMENT_FREE -> 0
            else -> card.cost.coerceIn(1, state.playerMaxResource.coerceAtLeast(1))
        }
    }

    private fun formatSigned(value: Int): String = if (value >= 0) "+$value" else "$value"
}
