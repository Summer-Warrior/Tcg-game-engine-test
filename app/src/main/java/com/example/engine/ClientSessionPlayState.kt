package com.example.engine

import com.example.data.BuiltInTcgCatalog
import com.example.data.CardTemplate
import com.example.data.FederatedCardPack
import com.example.data.TurnPhase

/**
 * Exact 3D spatial coordinate shared seamlessly across 2D Playmat, 2.5D Isometric Space,
 * and 3D Interactive Arena Space:
 * - [x]: lane index `-2f..+2f` (5 lanes)
 * - [y]: elevation height `0f..1.5f` (`0f` Ground, `0.7f` Mid-Air, `1.4f` High Altitude)
 * - [z]: depth `-1.5f..+1.5f` (negative = opponent half, positive = player half)
 */
data class SpatialCoord3D(
    val x: Float,
    val y: Float,
    val z: Float
)

data class ClientBoardEntity(
    val slotId: String,
    val label: String,
    val isOpponent: Boolean,
    val isBackRow: Boolean,
    val coord3D: SpatialCoord3D,
    val card: CardTemplate? = null,
    val isDefenseOrTapped: Boolean = false,
    val hasAttackedThisTurn: Boolean = false
)

data class ClientSessionPlayState(
    val clientId: String,
    val clientName: String,
    val turnNumber: Int = 1,
    val currentPhase: TurnPhase = TurnPhase.MAIN,
    val playerLife: Long = 8000L,
    val opponentLife: Long = 8000L,
    val lifeLabel: String = "LP",
    val playerResource: Int = 3,
    val playerMaxResource: Int = 3,
    val resourceLabel: String = "Energy",
    val playerDeck: List<CardTemplate>,
    val opponentDeck: List<CardTemplate>,
    val playerHand: List<CardTemplate>,
    val entities: List<ClientBoardEntity>,
    val selectedAttackerSlotId: String? = null,
    val playerGraveyardCount: Int = 0,
    val opponentGraveyardCount: Int = 0,
    val statusBanner: String = "",
    val isFinished: Boolean = false,
    val winnerName: String = "",
    val activeManifest: ClientRuleManifest? = null,
    val memoryGauge: Int = 0,
    val bonusResourcePool: Int = 0,
    val normalSummonsUsed: Int = 0,
    val skillUsedThisMatch: Boolean = false,
    val selectedHandIndexForTwist: Int? = null,
    val selectedGridCell: Pair<Int, Int>? = null,
    val scalesBalance: Int = 0,
    val bloodAvailable: Int = 0,
    val gridCells: List<SpatialGridCell> = emptyList(),
    val locationLanes: List<ArenaLocationLane> = emptyList(),
    val gwentState: GwentRoundState? = null,
    val roguelikeState: RoguelikeEncounterState? = null
) {
    val hasOpponentFrontline: Boolean
        get() = entities.any { it.isOpponent && !it.isBackRow && it.card != null }
}

/**
 * Pure deterministic reducer for ephemeral TCG client sessions.
 * Drives identical game rules and spatial coordinates across 2D Playmat, 2.5D Space, and 3D Space.
 */
object ClientSessionPlayReducer {

    const val MIN_ELEVATION_Y = 0f
    const val MID_AIR_ELEVATION_Y = 0.7f
    const val HIGH_ALTITUDE_ELEVATION_Y = 1.4f
    const val MAX_ELEVATION_Y = 1.5f

    fun createInitialPlayState(
        session: EphemeralClientSession,
        blueprint: CatalogBlueprint?,
        activePack: FederatedCardPack?
    ): ClientSessionPlayState {
        val rulesProfile = resolveRulesProfile(session.clientId, session.clientName, blueprint)
        val rawPool = buildCardPool(session, activePack, rulesProfile.variantId)
        val playerDeckFull = expandDeck(rawPool, prefix = "p1", targetSize = 16)
        val opponentDeckFull = expandDeck(rawPool.reversed(), prefix = "p2", targetSize = 16)

        val openingHand = playerDeckFull.take(5)
        val remainingPlayerDeck = playerDeckFull.drop(5)

        val oppStarterUnit = opponentDeckFull.firstOrNull()
        val remainingOpponentDeck = if (oppStarterUnit != null) opponentDeckFull.drop(1) else opponentDeckFull

        val initialEntities = buildSpatialSlots().map { slot ->
            if (slot.slotId == "OPP_FRONT_2" && oppStarterUnit != null) {
                slot.copy(card = oppStarterUnit)
            } else {
                slot
            }
        }

        return ClientSessionPlayState(
            clientId = session.clientId,
            clientName = session.clientName,
            turnNumber = 1,
            currentPhase = TurnPhase.MAIN,
            playerLife = rulesProfile.startingLife,
            opponentLife = rulesProfile.startingLife,
            lifeLabel = rulesProfile.lifeLabel,
            playerResource = rulesProfile.startingResource,
            playerMaxResource = rulesProfile.startingResource,
            resourceLabel = rulesProfile.resourceLabel,
            playerDeck = remainingPlayerDeck,
            opponentDeck = remainingOpponentDeck,
            playerHand = openingHand,
            entities = initialEntities,
            selectedAttackerSlotId = null,
            playerGraveyardCount = 0,
            opponentGraveyardCount = 0,
            statusBanner = "Mounted ${session.clientName} (${session.activeRenderSpace.label}) • Ready for Turn 1."
        )
    }

    fun playHandCard(
        state: ClientSessionPlayState,
        handIndex: Int,
        toBackRow: Boolean = false,
        defensePosture: Boolean = false,
        elevationY: Float = 0f
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        if (handIndex !in state.playerHand.indices) return state

        val card = state.playerHand[handIndex]
        val effectiveCost = effectiveCardCost(card, state)
        if (state.playerResource < effectiveCost) {
            return state.copy(
                statusBanner = "Need $effectiveCost ${state.resourceLabel} to play '${card.name}' (have ${state.playerResource})."
            )
        }

        val targetSlot = state.entities.firstOrNull {
            !it.isOpponent && it.isBackRow == toBackRow && it.card == null
        } ?: return state.copy(
            statusBanner = if (toBackRow) "Player Back Row is full." else "Player Frontline is full."
        )

        val clampedY = elevationY.coerceIn(MIN_ELEVATION_Y, MAX_ELEVATION_Y)
        val updatedEntities = state.entities.map { entity ->
            if (entity.slotId == targetSlot.slotId) {
                entity.copy(
                    card = card,
                    isDefenseOrTapped = defensePosture,
                    hasAttackedThisTurn = false,
                    coord3D = entity.coord3D.copy(y = clampedY)
                )
            } else {
                entity
            }
        }
        val nextHand = state.playerHand.toMutableList().apply { removeAt(handIndex) }
        val postureLabel = if (defensePosture) "DEF" else "ATK"
        val altTag = if (clampedY > 0.05f) " @ Y=${"%.1f".format(clampedY)}" else ""

        return state.copy(
            currentPhase = TurnPhase.MAIN,
            playerResource = (state.playerResource - effectiveCost).coerceAtLeast(0),
            playerHand = nextHand,
            entities = updatedEntities,
            statusBanner = "Summoned '${card.name}' to ${targetSlot.label} ($postureLabel$altTag)."
        )
    }

    fun toggleEntityPosture(
        state: ClientSessionPlayState,
        slotId: String
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val target = state.entities.firstOrNull { it.slotId == slotId && !it.isOpponent && it.card != null }
            ?: return state
        val nextDefense = !target.isDefenseOrTapped
        val updatedEntities = state.entities.map { entity ->
            if (entity.slotId == slotId) entity.copy(isDefenseOrTapped = nextDefense) else entity
        }
        val clearedSelection = if (nextDefense && state.selectedAttackerSlotId == slotId) null else state.selectedAttackerSlotId
        return state.copy(
            entities = updatedEntities,
            selectedAttackerSlotId = clearedSelection,
            statusBanner = "'${target.card?.name}' shifted to ${if (nextDefense) "Defense / Tapped" else "Attack / Ready"} posture."
        )
    }

    fun adjustEntityElevation3D(
        state: ClientSessionPlayState,
        slotId: String,
        deltaY: Float
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val target = state.entities.firstOrNull { it.slotId == slotId && it.card != null } ?: return state
        val nextY = (target.coord3D.y + deltaY).coerceIn(MIN_ELEVATION_Y, MAX_ELEVATION_Y)
        val updatedEntities = state.entities.map { entity ->
            if (entity.slotId == slotId) {
                entity.copy(coord3D = entity.coord3D.copy(y = nextY))
            } else {
                entity
            }
        }
        val tierLabel = elevationTierLabel(nextY)
        return state.copy(
            entities = updatedEntities,
            statusBanner = "'${target.card?.name}' moved to $tierLabel (Y=${"%.1f".format(nextY)})."
        )
    }

    fun selectAttacker(
        state: ClientSessionPlayState,
        slotId: String
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        if (state.selectedAttackerSlotId == slotId) {
            return state.copy(
                selectedAttackerSlotId = null,
                statusBanner = "Cleared attacker selection."
            )
        }
        val unit = state.entities.firstOrNull { it.slotId == slotId && !it.isOpponent && it.card != null }
            ?: return state
        if (unit.isBackRow) {
            return state.copy(statusBanner = "Back-row cards cannot declare direct frontline attacks.")
        }
        if (unit.isDefenseOrTapped) {
            return state.copy(statusBanner = "'${unit.card?.name}' is in Defense/Tapped posture and cannot attack.")
        }
        if (unit.hasAttackedThisTurn) {
            return state.copy(statusBanner = "'${unit.card?.name}' has already attacked this turn.")
        }
        return state.copy(
            currentPhase = TurnPhase.COMBAT,
            selectedAttackerSlotId = slotId,
            statusBanner = "Attacker locked: '${unit.card?.name}' (ATK ${unit.card?.attack}). Tap an enemy unit or Direct Attack!"
        )
    }

    fun resolveAttack(
        state: ClientSessionPlayState,
        attackerSlotId: String,
        targetOpponentSlotId: String?
    ): ClientSessionPlayState {
        if (state.isFinished) return state
        val attacker = state.entities.firstOrNull {
            it.slotId == attackerSlotId && !it.isOpponent && !it.isBackRow && it.card != null
        } ?: return state
        val attackerCard = attacker.card ?: return state
        if (attacker.isDefenseOrTapped || attacker.hasAttackedThisTurn) return state

        val attackerPower = attackerCard.attack.coerceAtLeast(1)

        // Direct attack when target is null
        if (targetOpponentSlotId == null) {
            val canBypassGround = attacker.coord3D.y >= 1.2f &&
                state.entities.none { it.isOpponent && !it.isBackRow && it.card != null && it.coord3D.y >= 0.6f }
            if (state.hasOpponentFrontline && !canBypassGround) {
                return state.copy(
                    statusBanner = "Enemy frontline blocks Direct Attack! Target an opponent unit or ascend to High Altitude."
                )
            }
            val nextOppLife = (state.opponentLife - attackerPower.toLong()).coerceAtLeast(0L)
            val updatedEntities = state.entities.map { entity ->
                if (entity.slotId == attackerSlotId) entity.copy(hasAttackedThisTurn = true) else entity
            }
            val won = nextOppLife <= 0L
            return state.copy(
                currentPhase = TurnPhase.COMBAT,
                opponentLife = nextOppLife,
                entities = updatedEntities,
                selectedAttackerSlotId = null,
                isFinished = won,
                winnerName = if (won) "Player" else "",
                statusBanner = if (won) {
                    "DIRECT HIT! '${attackerCard.name}' dealt $attackerPower ${state.lifeLabel} — VICTORY!"
                } else {
                    "DIRECT ATTACK! '${attackerCard.name}' inflicted $attackerPower ${state.lifeLabel}!"
                }
            )
        }

        // Targeted combat clash
        val defender = state.entities.firstOrNull {
            it.slotId == targetOpponentSlotId && it.isOpponent && it.card != null
        } ?: return state
        val defenderCard = defender.card ?: return state
        val defenderStat = if (defender.isDefenseOrTapped) {
            defenderCard.defense.coerceAtLeast(0)
        } else {
            defenderCard.attack.coerceAtLeast(0)
        }

        var nextPlayerLife = state.playerLife
        var nextOppLife = state.opponentLife
        var nextPlrGy = state.playerGraveyardCount
        var nextOppGy = state.opponentGraveyardCount
        var destroyAttacker = false
        var destroyDefender = false
        val summary: String

        when {
            attackerPower > defenderStat -> {
                destroyDefender = true
                nextOppGy += 1
                val excess = (attackerPower - defenderStat).toLong()
                if (!defender.isDefenseOrTapped) {
                    nextOppLife = (nextOppLife - excess).coerceAtLeast(0L)
                    summary = "'${attackerCard.name}' ($attackerPower) destroyed '${defenderCard.name}' ($defenderStat) and dealt $excess ${state.lifeLabel}!"
                } else {
                    summary = "'${attackerCard.name}' ($attackerPower) shattered defending '${defenderCard.name}' (DEF $defenderStat)!"
                }
            }
            attackerPower == defenderStat -> {
                if (!defender.isDefenseOrTapped) {
                    destroyAttacker = true
                    destroyDefender = true
                    nextPlrGy += 1
                    nextOppGy += 1
                    summary = "Double Knockout! '${attackerCard.name}' and '${defenderCard.name}' mutually destroyed each other!"
                } else {
                    summary = "Standoff! '${attackerCard.name}' matched defending '${defenderCard.name}' (DEF $defenderStat)."
                }
            }
            else -> {
                val recoil = (defenderStat - attackerPower).toLong()
                nextPlayerLife = (nextPlayerLife - recoil).coerceAtLeast(0L)
                if (!defender.isDefenseOrTapped) {
                    destroyAttacker = true
                    nextPlrGy += 1
                    summary = "'${defenderCard.name}' ($defenderStat) countered and destroyed '${attackerCard.name}' (-$recoil ${state.lifeLabel})!"
                } else {
                    summary = "'${attackerCard.name}' bounced off '${defenderCard.name}' (DEF $defenderStat, -$recoil ${state.lifeLabel})!"
                }
            }
        }

        val updatedEntities = state.entities.map { entity ->
            when (entity.slotId) {
                attackerSlotId -> if (destroyAttacker) {
                    entity.copy(card = null, isDefenseOrTapped = false, hasAttackedThisTurn = false, coord3D = entity.coord3D.copy(y = 0f))
                } else {
                    entity.copy(hasAttackedThisTurn = true)
                }
                targetOpponentSlotId -> if (destroyDefender) {
                    entity.copy(card = null, isDefenseOrTapped = false, hasAttackedThisTurn = false, coord3D = entity.coord3D.copy(y = 0f))
                } else {
                    entity
                }
                else -> entity
            }
        }

        val finished = nextOppLife <= 0L || nextPlayerLife <= 0L
        val winner = when {
            nextOppLife <= 0L -> "Player"
            nextPlayerLife <= 0L -> "Opponent AI"
            else -> ""
        }

        return state.copy(
            currentPhase = TurnPhase.COMBAT,
            playerLife = nextPlayerLife,
            opponentLife = nextOppLife,
            entities = updatedEntities,
            selectedAttackerSlotId = null,
            playerGraveyardCount = nextPlrGy,
            opponentGraveyardCount = nextOppGy,
            isFinished = finished,
            winnerName = winner,
            statusBanner = if (finished) "$summary Winner: $winner!" else summary
        )
    }

    fun drawCard(state: ClientSessionPlayState): ClientSessionPlayState {
        if (state.isFinished || state.playerDeck.isEmpty() || state.playerHand.size >= 8) {
            return state.copy(
                statusBanner = when {
                    state.isFinished -> "Match is already finished."
                    state.playerDeck.isEmpty() -> "Player Deck is empty."
                    else -> "Hand is at max capacity (8 cards)."
                }
            )
        }
        val drawn = state.playerDeck.first()
        return state.copy(
            playerDeck = state.playerDeck.drop(1),
            playerHand = state.playerHand + drawn,
            statusBanner = "Drew '${drawn.name}' (ATK ${drawn.attack} / DEF ${drawn.defense})."
        )
    }

    fun endTurnAndRunOpponentAi(state: ClientSessionPlayState): ClientSessionPlayState {
        if (state.isFinished) return state

        var workingEntities = state.entities.toMutableList()
        var oppDeck = state.opponentDeck
        var playerLife = state.playerLife
        var oppLife = state.opponentLife
        var plrGy = state.playerGraveyardCount
        var oppGy = state.opponentGraveyardCount
        val events = mutableListOf<String>()

        // 1. Opponent AI deploys 1 frontline card if an empty slot and deck card exist
        val emptyOppFrontIdx = workingEntities.indexOfFirst { it.isOpponent && !it.isBackRow && it.card == null }
        if (emptyOppFrontIdx >= 0 && oppDeck.isNotEmpty()) {
            val aiCard = oppDeck.first()
            oppDeck = oppDeck.drop(1)
            workingEntities[emptyOppFrontIdx] = workingEntities[emptyOppFrontIdx].copy(
                card = aiCard,
                isDefenseOrTapped = false,
                hasAttackedThisTurn = false
            )
            events.add("AI summoned '${aiCard.name}'")
        }

        // 2. Opponent AI strongest frontline unit attacks player's weakest frontline unit or direct
        val aiAttackerIdx = workingEntities.indices
            .filter { workingEntities[it].isOpponent && !workingEntities[it].isBackRow && workingEntities[it].card != null }
            .maxByOrNull { workingEntities[it].card?.attack ?: 0 }

        if (aiAttackerIdx != null && playerLife > 0L) {
            val aiUnit = workingEntities[aiAttackerIdx]
            val aiCard = aiUnit.card!!
            val aiAtk = aiCard.attack.coerceAtLeast(1)

            val playerFrontIdx = workingEntities.indices
                .filter { !workingEntities[it].isOpponent && !workingEntities[it].isBackRow && workingEntities[it].card != null }
                .minByOrNull {
                    val c = workingEntities[it].card!!
                    if (workingEntities[it].isDefenseOrTapped) c.defense else c.attack
                }

            if (playerFrontIdx == null) {
                playerLife = (playerLife - aiAtk.toLong()).coerceAtLeast(0L)
                events.add("AI '${aiCard.name}' direct-hit for -$aiAtk ${state.lifeLabel}")
            } else {
                val pEntity = workingEntities[playerFrontIdx]
                val pCard = pEntity.card!!
                val pStat = if (pEntity.isDefenseOrTapped) pCard.defense else pCard.attack
                if (aiAtk > pStat) {
                    workingEntities[playerFrontIdx] = pEntity.copy(
                        card = null,
                        isDefenseOrTapped = false,
                        hasAttackedThisTurn = false,
                        coord3D = pEntity.coord3D.copy(y = 0f)
                    )
                    plrGy += 1
                    val dmg = if (pEntity.isDefenseOrTapped) 0L else (aiAtk - pStat).toLong()
                    playerLife = (playerLife - dmg).coerceAtLeast(0L)
                    events.add("AI '${aiCard.name}' destroyed '${pCard.name}'" + if (dmg > 0) " (-$dmg ${state.lifeLabel})" else "")
                } else if (aiAtk < pStat) {
                    val recoil = (pStat - aiAtk).toLong()
                    oppLife = (oppLife - recoil).coerceAtLeast(0L)
                    if (!pEntity.isDefenseOrTapped) {
                        workingEntities[aiAttackerIdx] = aiUnit.copy(card = null, coord3D = aiUnit.coord3D.copy(y = 0f))
                        oppGy += 1
                    }
                    events.add("AI '${aiCard.name}' repelled by '${pCard.name}' (-$recoil AI ${state.lifeLabel})")
                } else {
                    events.add("AI '${aiCard.name}' clashed evenly with '${pCard.name}'")
                }
            }
        }

        // 3. Refresh player turn: reset attack flags, grow & refill resources, draw 1 card
        val refreshedEntities = workingEntities.map { entity ->
            if (!entity.isOpponent) entity.copy(hasAttackedThisTurn = false) else entity
        }
        val finished = playerLife <= 0L || oppLife <= 0L
        val winner = when {
            oppLife <= 0L -> "Player"
            playerLife <= 0L -> "Opponent AI"
            else -> ""
        }

        val nextTurn = state.turnNumber + 1
        val nextMaxRes = (state.playerMaxResource + 1).coerceAtMost(10)
        var nextPlayerDeck = state.playerDeck
        var nextPlayerHand = state.playerHand
        if (!finished && nextPlayerDeck.isNotEmpty() && nextPlayerHand.size < 8) {
            nextPlayerHand = nextPlayerHand + nextPlayerDeck.first()
            nextPlayerDeck = nextPlayerDeck.drop(1)
        }

        val summaryText = buildString {
            if (events.isNotEmpty()) {
                append(events.joinToString(" • "))
                append(" | ")
            }
            if (finished) {
                append("Match Finished — Winner: $winner!")
            } else {
                append("Turn $nextTurn ready (Drew 1, $nextMaxRes ${state.resourceLabel}).")
            }
        }

        return state.copy(
            turnNumber = nextTurn,
            currentPhase = if (finished) TurnPhase.END else TurnPhase.MAIN,
            playerLife = playerLife,
            opponentLife = oppLife,
            playerResource = nextMaxRes,
            playerMaxResource = nextMaxRes,
            playerDeck = nextPlayerDeck,
            opponentDeck = oppDeck,
            playerHand = nextPlayerHand,
            entities = refreshedEntities,
            selectedAttackerSlotId = null,
            playerGraveyardCount = plrGy,
            opponentGraveyardCount = oppGy,
            isFinished = finished,
            winnerName = winner,
            statusBanner = summaryText
        )
    }

    fun effectiveCardCost(card: CardTemplate, state: ClientSessionPlayState): Int {
        val raw = card.cost.coerceAtLeast(0)
        return if (state.lifeLabel == "LP" && raw > 3) 1 else raw.coerceAtMost(state.playerMaxResource)
    }

    fun elevationTierLabel(y: Float): String = when {
        y >= 1.15f -> "APEX +2"
        y >= 0.45f -> "AIR +1"
        else -> "GND"
    }

    private data class RulesProfile(
        val variantId: String,
        val startingLife: Long,
        val lifeLabel: String,
        val startingResource: Int,
        val resourceLabel: String
    )

    private fun resolveRulesProfile(
        clientId: String,
        clientName: String,
        blueprint: CatalogBlueprint?
    ): RulesProfile {
        val probe = "$clientId $clientName ${blueprint?.boardArchetype.orEmpty()}".uppercase()
        return when {
            clientId.equals("ULTIMATE_TCG_WIP", ignoreCase = true) || probe.contains("UNIQUE") ->
                RulesProfile("HYBRID_FORGE_EDOPRO_MIX", 8000L, "LP", 5, "Omni Energy")
            probe.contains("FORGE") || probe.contains("MTG") || probe.contains("MAGIC") || probe.contains("XMAGE") ->
                RulesProfile("FORGE_MTG_BASE", 20L, "Life", 4, "Mana")
            probe.contains("EDOPRO") || probe.contains("YGO") || probe.contains("YU-GI-OH") || probe.contains("DUEL") ->
                RulesProfile("EDOPRO_BASE_MR5", 8000L, "LP", 5, "Summon")
            else -> {
                val baseSpec = BuiltInTcgCatalog.findBaseSpec(clientId)
                RulesProfile(
                    variantId = baseSpec.baseVariantId,
                    startingLife = baseSpec.startingLife,
                    lifeLabel = if (baseSpec.startingLife >= 1000L) "LP" else "HP",
                    startingResource = baseSpec.maxResourcePool.toInt().coerceIn(3, 6),
                    resourceLabel = baseSpec.resourceName
                )
            }
        }
    }

    private fun buildCardPool(
        session: EphemeralClientSession,
        activePack: FederatedCardPack?,
        variantId: String
    ): List<CardTemplate> {
        val packCards = activePack?.cards?.map { card ->
            CardTemplate(
                id = card.cardId,
                passcode = card.cardId.filter { it.isDigit() }.ifBlank { "900001" },
                name = card.name,
                baseVariantId = session.clientId,
                cardType = card.cardType.ifBlank { "Unit" },
                cost = 2,
                attack = card.atk21.toIntOrNull()?.coerceIn(1, 99999) ?: 2400,
                defense = card.def21.toIntOrNull()?.coerceIn(0, 99999) ?: 2000,
                attack21 = card.atk21,
                defense21 = card.def21,
                abilityText = card.ability,
                artResId = null,
                cardOrigin = card.cardOrigin,
                linkedCanonCardId = card.linkedCanonCardId,
                splitOffSetId = activePack.splitOff?.splitOffId.orEmpty(),
                parentOfficialSetId = activePack.splitOff?.parentOfficialSetId.orEmpty(),
                pipCost = card.pipCost
            )
        }.orEmpty()

        val builtIn = BuiltInTcgCatalog.cardsForVariant(variantId).map { it.copy(artResId = null) }
        return (packCards + builtIn).ifEmpty {
            listOf(
                CardTemplate(
                    id = "fallback_vanguard",
                    passcode = "89631139",
                    name = "Meridian Vanguard",
                    baseVariantId = session.clientId,
                    cardType = "Unit",
                    cost = 2,
                    attack = 2500,
                    defense = 2000,
                    abilityText = "Standard frontline unit.",
                    artResId = null
                )
            )
        }
    }

    private fun expandDeck(
        pool: List<CardTemplate>,
        prefix: String,
        targetSize: Int
    ): List<CardTemplate> {
        val result = mutableListOf<CardTemplate>()
        for (i in 0 until targetSize) {
            val base = pool[i % pool.size]
            result.add(base.copy(id = "${prefix}_${base.id}_$i"))
        }
        return result
    }

    private fun buildSpatialSlots(): List<ClientBoardEntity> {
        val lanes = listOf(-2f, -1f, 0f, 1f, 2f)
        val slots = mutableListOf<ClientBoardEntity>()
        lanes.forEachIndexed { idx, x ->
            slots.add(
                ClientBoardEntity(
                    slotId = "OPP_BACK_$idx",
                    label = "E-ST${idx + 1}",
                    isOpponent = true,
                    isBackRow = true,
                    coord3D = SpatialCoord3D(x = x, y = 0f, z = -1.5f)
                )
            )
        }
        lanes.forEachIndexed { idx, x ->
            slots.add(
                ClientBoardEntity(
                    slotId = "OPP_FRONT_$idx",
                    label = "E-M${idx + 1}",
                    isOpponent = true,
                    isBackRow = false,
                    coord3D = SpatialCoord3D(x = x, y = 0f, z = -0.65f)
                )
            )
        }
        lanes.forEachIndexed { idx, x ->
            slots.add(
                ClientBoardEntity(
                    slotId = "PLR_FRONT_$idx",
                    label = "M${idx + 1}",
                    isOpponent = false,
                    isBackRow = false,
                    coord3D = SpatialCoord3D(x = x, y = 0f, z = 0.65f)
                )
            )
        }
        lanes.forEachIndexed { idx, x ->
            slots.add(
                ClientBoardEntity(
                    slotId = "PLR_BACK_$idx",
                    label = "ST${idx + 1}",
                    isOpponent = false,
                    isBackRow = true,
                    coord3D = SpatialCoord3D(x = x, y = 0f, z = 1.5f)
                )
            )
        }
        return slots
    }
}
