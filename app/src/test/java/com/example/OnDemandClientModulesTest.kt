package com.example

import com.example.data.CardTemplate
import com.example.engine.CatalogBlueprint
import com.example.engine.ClientBoardMode
import com.example.engine.ClientCombatRule
import com.example.engine.ClientEconomyRule
import com.example.engine.ClientRuleManifestResolver
import com.example.engine.ClientSessionPlayReducer
import com.example.engine.ClientSessionPlayState
import com.example.engine.ClientVideoGameTwist
import com.example.engine.DirectionalCardRanks
import com.example.engine.EphemeralClientSessionManager
import com.example.engine.OnDemandClientRuntimeReducer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class OnDemandClientModulesTest {

    private lateinit var tempCacheRoot: File
    private lateinit var sessionManager: EphemeralClientSessionManager

    @Before
    fun setUp() {
        tempCacheRoot = Files.createTempDirectory("nexustcg_ondemand_rules_test_").toFile()
        sessionManager = EphemeralClientSessionManager(tempCacheRoot)
    }

    @After
    fun tearDown() {
        tempCacheRoot.deleteRecursively()
    }

    private fun testBlueprint(
        id: String,
        name: String,
        category: String = "CUSTOM_CLIENT",
        boardArchetype: String = "zone-rows",
        summary: String = name
    ): CatalogBlueprint = CatalogBlueprint(
        id = id,
        name = name,
        category = category,
        originType = "CUSTOM_CLIENT",
        boardArchetype = boardArchetype,
        upstreamSourceLock = false,
        requiresStrictBase = false,
        isBaseStandard = false,
        upstreamRepoUrl = "",
        protocolHash = "hash_$id",
        clientTier = 1,
        platforms = listOf("android"),
        summary = summary
    )

    private fun mountAndInit(blueprint: CatalogBlueprint): ClientSessionPlayState {
        val session = sessionManager.mountClientSession(
            clientId = blueprint.id,
            clientName = blueprint.name,
            clientCategory = blueprint.category,
            blueprint = blueprint,
            activePack = null
        )
        val base = ClientSessionPlayReducer.createInitialPlayState(
            session = session,
            blueprint = blueprint,
            activePack = null
        )
        return OnDemandClientRuntimeReducer.initializeForManifest(base, session.ruleManifest)
    }

    private fun makeCard(
        id: String,
        name: String,
        cost: Int = 1,
        attack: Int = 1500,
        defense: Int = 1200,
        cardType: String = "Unit"
    ): CardTemplate = CardTemplate(
        id = id,
        passcode = id.filter { it.isDigit() }.ifBlank { "1001" },
        name = name,
        baseVariantId = "TEST",
        cardType = cardType,
        cost = cost,
        attack = attack,
        defense = defense,
        abilityText = "$name test card",
        artResId = null
    )

    @Test
    fun testMountWritesClientRulesJsonAndClosePurgesToZeroBytes() {
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())
        val bp = testBlueprint(
            id = "YGO_FORBIDDEN_MEMORIES",
            name = "Yu-Gi-Oh! Forbidden Memories",
            summary = "Hand Fusion PS1 video-game variant"
        )
        val session = sessionManager.mountClientSession(
            clientId = bp.id,
            clientName = bp.name,
            clientCategory = bp.category,
            blueprint = bp,
            activePack = null
        )

        val rulesFile = File(session.sessionDirPath, EphemeralClientSessionManager.CLIENT_RULES_FILE_NAME)
        assertTrue("Expected client_rules.json inside active ephemeral session dir", rulesFile.exists())
        val json = rulesFile.readText()
        assertTrue(json.contains("\"clientId\": \"YGO_FORBIDDEN_MEMORIES\""))
        assertTrue(json.contains("\"videoGameTwist\": \"FORBIDDEN_MEMORIES_HAND_FUSION\""))
        assertTrue(json.contains("\"economy\": \"YGO_SUMMON_LIMIT\""))
        assertTrue("Expected mounted ephemeral bytes > 0", sessionManager.getCurrentEphemeralDiskBytes() > 0L)

        assertTrue(sessionManager.closeAndPurgeActiveSession())
        assertFalse("Expected client_rules.json purged on close", rulesFile.exists())
        assertEquals("Expected 0 bytes after closing ephemeral session", 0L, sessionManager.getCurrentEphemeralDiskBytes())
    }

    @Test
    fun testYgoForbiddenMemoriesHandFusionAndRushDuelDrawToFive() {
        // 1. Forbidden Memories Hand Fusion
        val fmBp = testBlueprint(
            id = "YGO_FORBIDDEN_MEMORIES",
            name = "Yu-Gi-Oh! Forbidden Memories",
            summary = "PS1 Hand Fusion client"
        )
        var fmState = mountAndInit(fmBp)
        assertEquals(ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION, fmState.activeManifest?.videoGameTwist)

        val c1 = makeCard("fm_1", "Thunder Dragon", attack = 1600, defense = 1500)
        val c2 = makeCard("fm_2", "Stone Dragon", attack = 2000, defense = 2300)
        fmState = fmState.copy(playerHand = listOf(c1, c2) + fmState.playerHand.drop(2))
        val handBefore = fmState.playerHand.size

        // Prime first card via signature twist action, then tap 2nd hand card to fuse!
        fmState = OnDemandClientRuntimeReducer.executeSignatureTwistAction(fmState)
        assertEquals(0, fmState.selectedHandIndexForTwist)
        fmState = OnDemandClientRuntimeReducer.playHandCardWithRules(fmState, handIndex = 1)

        assertEquals("Expected 2 hand cards consumed for Hand Fusion", handBefore - 2, fmState.playerHand.size)
        val fusedOnBoard = fmState.entities.firstOrNull {
            !it.isOpponent && !it.isBackRow && it.card?.cardType == "Hand Fusion Monster"
        }
        assertNotNull("Expected Hand Fusion Monster deployed to frontline", fusedOnBoard)
        assertTrue(
            "Expected fused monster ATK (${fusedOnBoard!!.card!!.attack}) to exceed both materials (2000)",
            fusedOnBoard.card!!.attack > 2000
        )

        // 2. Rush Duel unlimited summons & refill hand to 5 on End Turn
        val rushBp = testBlueprint(
            id = "YGO_RUSH_DUEL",
            name = "Yu-Gi-Oh! Rush Duel",
            summary = "Unlimited summons and draw until 5"
        )
        var rushState = mountAndInit(rushBp)
        assertEquals(ClientEconomyRule.YGO_RUSH_DRAW_5, rushState.activeManifest?.economy)

        rushState = OnDemandClientRuntimeReducer.playHandCardWithRules(rushState, handIndex = 0, toBackRow = false)
        rushState = OnDemandClientRuntimeReducer.playHandCardWithRules(rushState, handIndex = 0, toBackRow = false)
        rushState = OnDemandClientRuntimeReducer.playHandCardWithRules(rushState, handIndex = 0, toBackRow = false)

        val deployedFrontlineCount = rushState.entities.count { !it.isOpponent && !it.isBackRow && it.card != null }
        assertTrue("Expected Rush Duel to allow >1 Normal Summon in a single turn", deployedFrontlineCount >= 3)
        assertTrue("Expected hand to be depleted below 5 before End Turn", rushState.playerHand.size < 5)

        val afterEndTurn = OnDemandClientRuntimeReducer.endTurnWithRules(rushState)
        assertEquals("Expected Rush Duel End Turn to refill player hand to 5 cards", 5, afterEndTurn.playerHand.size)
    }

    @Test
    fun testDigimonMemoryGaugeCrossZeroAutoPassesTurnAndVanguardDriveCheck() {
        // 1. Digimon Memory Gauge crossing 0 auto-passes turn
        val digiBp = testBlueprint(
            id = "DIGIMON_TCG",
            name = "Digimon Card Game",
            summary = "Memory Gauge and Security Check"
        )
        var digiState = mountAndInit(digiBp)
        assertEquals(ClientEconomyRule.DIGIMON_MEMORY_GAUGE, digiState.activeManifest?.economy)
        assertEquals(3, digiState.memoryGauge)

        val expensiveDigimon = makeCard("digi_mega", "WarGreymon", cost = 5, attack = 11000, defense = 11000)
        digiState = digiState.copy(playerHand = listOf(expensiveDigimon) + digiState.playerHand.drop(1))
        val turnBefore = digiState.turnNumber

        val afterPlay = OnDemandClientRuntimeReducer.playHandCardWithRules(digiState, handIndex = 0, toBackRow = false)
        assertEquals("Expected crossing 0 Memory to auto-pass turn and advance turnNumber", turnBefore + 1, afterPlay.turnNumber)
        assertTrue(
            "Expected status banner to explain Memory crossed 0",
            afterPlay.statusBanner.contains("Memory crossed 0", ignoreCase = true)
        )
        assertEquals("Expected Memory reset back to +3 after opponent turn", 3, afterPlay.memoryGauge)

        // 2. Vanguard Drive Check on attack
        val vgBp = testBlueprint(
            id = "CARDFIGHT_VANGUARD",
            name = "Cardfight!! Vanguard",
            summary = "Drive Trigger Check and 0-6 Damage Zone"
        )
        var vgState = mountAndInit(vgBp)
        assertEquals(ClientCombatRule.VANGUARD_DRIVE_TRIGGER, vgState.activeManifest?.combat)

        val vanguardUnit = makeCard("vg_ace", "Blaster Blade", cost = 1, attack = 10000, defense = 5000)
        vgState = vgState.copy(playerHand = listOf(vanguardUnit) + vgState.playerHand.drop(1))
        vgState = OnDemandClientRuntimeReducer.playHandCardWithRules(vgState, handIndex = 0, toBackRow = false)
        val attackerSlot = vgState.entities.first { !it.isOpponent && !it.isBackRow && it.card?.id == vanguardUnit.id }
        val oppGuardBefore = vgState.opponentLife

        val afterDriveCheck = OnDemandClientRuntimeReducer.resolveCombatWithRules(
            state = vgState,
            attackerSlotId = attackerSlot.slotId,
            targetOpponentSlotId = null
        )
        assertTrue("Expected Vanguard Drive Check banner", afterDriveCheck.statusBanner.contains("DRIVE CHECK"))
        assertTrue("Expected opponent Guard/Damage counter to decrement", afterDriveCheck.opponentLife < oppGuardBefore)
    }

    @Test
    fun testTripleTriadEdgeFlipCapturesWeakerAdjacentOpponentAndEndsAtNineCards() {
        val ttBp = testBlueprint(
            id = "MINI_TRIPLE_TRIAD",
            name = "Triple Triad (FFVIII)",
            boardArchetype = "directional-and-territory-grid",
            summary = "3x3 directional edge capture"
        )
        var state = mountAndInit(ttBp)
        assertEquals(ClientBoardMode.TRIPLE_TRIAD_3X3, state.activeManifest?.boardMode)
        assertEquals(9, state.gridCells.size)

        // Seed a weak opponent card at (0, 1) with West rank = 2
        val weakOppCard = makeCard("tt_opp_weak", "Bite Bug", attack = 500)
        state = state.copy(
            gridCells = state.gridCells.map { cell ->
                if (cell.row == 0 && cell.col == 1) {
                    cell.copy(
                        ownerPlayer = 2,
                        card = weakOppCard,
                        directionalRanks = DirectionalCardRanks(north = 2, east = 2, south = 2, west = 2)
                    )
                } else cell
            },
            opponentDeck = emptyList() // isolate deterministic player placement first
        )

        // Place strong player card at (0, 0) with East rank = 9 (> West rank 2)
        val strongPlayerCard = makeCard("tt_plr_strong", "Squall Ace", attack = 4000)
        state = state.copy(playerHand = listOf(strongPlayerCard) + state.playerHand)
        state = OnDemandClientRuntimeReducer.placeOnTripleTriadGrid(
            state = state,
            handIndex = 0,
            row = 0,
            col = 0,
            overrideRanks = DirectionalCardRanks(north = 9, east = 9, south = 9, west = 9)
        )

        val capturedCell = state.gridCells.first { it.row == 0 && it.col == 1 }
        assertEquals("Expected weaker adjacent opponent card at (0,1) to flip to Player (1)", 1, capturedCell.ownerPlayer)

        // Fill remaining 7 cells so 8/9 are filled, then place the 9th card to complete match
        val fillerCard = makeCard("tt_filler", "Grid Unit", attack = 1000)
        val fillerRanks = DirectionalCardRanks(north = 4, east = 4, south = 4, west = 4)
        state = state.copy(
            gridCells = state.gridCells.map { cell ->
                if (cell.card == null && !(cell.row == 2 && cell.col == 2)) {
                    cell.copy(ownerPlayer = 1, card = fillerCard, directionalRanks = fillerRanks)
                } else cell
            },
            playerHand = listOf(makeCard("tt_final", "Final Card", attack = 2500))
        )
        assertFalse(state.isFinished)

        val finishedState = OnDemandClientRuntimeReducer.placeOnTripleTriadGrid(
            state = state,
            handIndex = 0,
            row = 2,
            col = 2
        )
        assertTrue("Expected 9/9 Triple Triad board to finish the match", finishedState.isFinished)
        assertEquals(9, finishedState.gridCells.count { it.card != null })
        assertTrue(finishedState.winnerName.isNotBlank())
    }

    @Test
    fun testDuelistsOfTheRosesTerrainMovementAndMarvelSnapLocationTally() {
        // 1. Duelists of the Roses 5x5 Terrain Grid & Forest (+300) buff clash
        val dorBp = testBlueprint(
            id = "YGO_DUELISTS_OF_THE_ROSES",
            name = "Yu-Gi-Oh! Duelists of the Roses",
            boardArchetype = "tactical-grid",
            summary = "5x5 Terrain Grid with Deck Leaders"
        )
        var dorState = mountAndInit(dorBp)
        assertEquals(ClientBoardMode.TACTICAL_TERRAIN_5X5, dorState.activeManifest?.boardMode)
        assertEquals(25, dorState.gridCells.size)
        assertEquals(300, OnDemandClientRuntimeReducer.terrainModifier("FOREST"))

        // Place rival unit on center FOREST tile (2,2) with 1800 ATK, deploy stronger 2200 ATK unit at (3,2), then move/clash!
        val rivalUnit = makeCard("dor_rival", "Rival Knight", attack = 1800, defense = 1500)
        val heroUnit = makeCard("dor_hero", "Rose Paladin", attack = 2200, defense = 1800)
        dorState = dorState.copy(
            playerHand = listOf(heroUnit),
            gridCells = dorState.gridCells.map { cell ->
                if (cell.row == 2 && cell.col == 2) {
                    cell.copy(ownerPlayer = 2, card = rivalUnit, isDeckLeader = false)
                } else cell
            }
        )
        val oppLifeBefore = dorState.opponentLife
        // Deploy at (3,2)
        dorState = OnDemandClientRuntimeReducer.actOnTacticalTerrainGrid(dorState, handIndexOrNull = 0, row = 3, col = 2)
        assertEquals(3 to 2, dorState.selectedGridCell)

        // Move 1 step north into (2,2) FOREST tile to clash
        dorState = OnDemandClientRuntimeReducer.actOnTacticalTerrainGrid(dorState, handIndexOrNull = null, row = 2, col = 2)
        val centerTile = dorState.gridCells.first { it.row == 2 && it.col == 2 }
        assertEquals("Expected player hero to capture center FOREST tile", 1, centerTile.ownerPlayer)
        assertEquals(heroUnit.id, centerTile.card?.id)
        assertTrue("Expected clash banner mentioning FOREST", dorState.statusBanner.contains("FOREST"))
        assertEquals(oppLifeBefore - 400L, dorState.opponentLife)

        // 2. Marvel Snap 3-Location power tally resolving winner after Turn 6
        val snapBp = testBlueprint(
            id = "MARVEL_SNAP_ARENA",
            name = "Marvel Snap",
            summary = "3-Location 6-turn arena"
        )
        var snapState = mountAndInit(snapBp)
        assertEquals(ClientBoardMode.THREE_LOCATIONS_LANE, snapState.activeManifest?.boardMode)
        assertEquals(3, snapState.locationLanes.size)

        val heavy0 = makeCard("snap_0", "Hulk Smash", cost = 1, attack = 12)
        val heavy1 = makeCard("snap_1", "Iron Legion", cost = 1, attack = 10)
        snapState = snapState.copy(
            turnNumber = 6,
            playerResource = 6,
            playerMaxResource = 6,
            playerHand = listOf(heavy0, heavy1),
            opponentDeck = emptyList()
        )
        snapState = OnDemandClientRuntimeReducer.playCardToLocationOrLane(snapState, handIndex = 0, laneIndex = 0)
        snapState = OnDemandClientRuntimeReducer.playCardToLocationOrLane(snapState, handIndex = 0, laneIndex = 1)
        assertEquals(14, snapState.locationLanes[0].playerTotalPower()) // 12 + Stark Tower (+2)
        assertEquals(10, snapState.locationLanes[1].playerTotalPower())

        val resolvedSnap = OnDemandClientRuntimeReducer.endTurnWithRules(snapState)
        assertTrue("Expected Turn 6 End Turn to resolve Marvel Snap match", resolvedSnap.isFinished)
        assertEquals("Player", resolvedSnap.winnerName)
    }

    @Test
    fun testInscryptionBloodSacrificeScalesGwentBestOfThreeAndSlayTheSpireBlockIntent() {
        // 1. Inscryption Blood Sacrifice & Scales tip
        val inscBp = testBlueprint(
            id = "INSCRYPTION_CABIN",
            name = "Inscryption",
            summary = "4-Lane Blood Sacrifice and Scales"
        )
        var inscState = mountAndInit(inscBp)
        assertEquals(ClientBoardMode.FOUR_LANE_SCALES, inscState.activeManifest?.boardMode)
        assertEquals(1, inscState.locationLanes[0].playerCards.size) // starter Squirrel Vessel in Lane 0

        val wolf = makeCard("insc_wolf", "Dire Wolf", cost = 1, attack = 3, defense = 2)
        inscState = inscState.copy(playerHand = listOf(wolf))
        // Sacrifice Lane 0 Squirrel to summon Wolf in open Lane 1 -> direct Scales hit +3
        inscState = OnDemandClientRuntimeReducer.playCardToLocationOrLane(
            state = inscState,
            handIndex = 0,
            laneIndex = 1,
            sacrificeSlotLane = 0
        )
        assertTrue("Expected Lane 0 Squirrel to be sacrificed", inscState.locationLanes[0].playerCards.isEmpty())
        assertEquals(wolf.id, inscState.locationLanes[1].playerCards.firstOrNull()?.id)
        assertEquals("Expected Scales to tip to +3 after direct 3-ATK strike", 3, inscState.scalesBalance)

        // 2. Gwent 3-Row placement + Best-of-3 Round Pass resolution
        val gwentBp = testBlueprint(
            id = "MINI_WITCHER3_GWENT",
            name = "Gwent (The Witcher 3)",
            summary = "3-Row Melee/Ranged/Siege Best of 3"
        )
        var gwentState = mountAndInit(gwentBp)
        assertEquals(ClientBoardMode.GWENT_THREE_ROWS, gwentState.activeManifest?.boardMode)

        val geralt = makeCard("gwent_geralt", "Geralt of Rivia", cost = 0, attack = 15)
        val ciri = makeCard("gwent_ciri", "Cirilla Fiona", cost = 0, attack = 15)
        gwentState = gwentState.copy(
            playerHand = listOf(geralt, ciri),
            opponentDeck = emptyList(),
            gwentState = gwentState.gwentState!!.copy(opponentMelee = emptyList())
        )
        // Round 1: Play Geralt to Melee (rowKind=0) and Pass -> Player wins Round 1 (1-0)
        gwentState = OnDemandClientRuntimeReducer.playGwentCardOrPass(gwentState, handIndex = 0, rowKind = 0, passRound = false)
        assertEquals(15, gwentState.gwentState!!.playerMeleeSum())
        gwentState = OnDemandClientRuntimeReducer.playGwentCardOrPass(gwentState, handIndex = null, passRound = true)
        assertEquals(1, gwentState.gwentState!!.playerRoundsWon)
        assertEquals(2, gwentState.gwentState!!.roundNumber)
        assertFalse(gwentState.isFinished)

        // Round 2: Play Ciri to Siege (rowKind=2) and Pass -> Player wins 2-0!
        gwentState = OnDemandClientRuntimeReducer.playGwentCardOrPass(gwentState, handIndex = 0, rowKind = 2, passRound = false)
        gwentState = OnDemandClientRuntimeReducer.playGwentCardOrPass(gwentState, handIndex = null, passRound = true)
        assertTrue("Expected Best-of-3 Gwent match to finish at 2-0", gwentState.isFinished)
        assertEquals("Player", gwentState.winnerName)

        // 3. Slay the Spire / Roguelike Strike + Defend + Enemy Intent minus Block + 5-card draw
        val stsBp = testBlueprint(
            id = "SLAY_THE_SPIRE_CLIENT",
            name = "Slay the Spire",
            summary = "Roguelike Energy Cycle and Enemy Intent"
        )
        var stsState = mountAndInit(stsBp)
        assertEquals(ClientBoardMode.ROGUELIKE_INTENT_STAGE, stsState.activeManifest?.boardMode)
        val enemyHpStart = stsState.roguelikeState!!.enemyHp
        val playerHpStart = stsState.playerLife
        val intentDmg = stsState.roguelikeState!!.enemyIntentDamage // 10

        val strikeIdx = stsState.playerHand.indexOfFirst { it.attack > 0 && it.defense == 0 }
        assertTrue("Expected Strike card in starter hand", strikeIdx >= 0)
        stsState = OnDemandClientRuntimeReducer.playRoguelikeCardOrEndTurn(stsState, handIndex = strikeIdx, endTurn = false)
        assertTrue("Expected Strike to reduce enemy HP", stsState.roguelikeState!!.enemyHp < enemyHpStart)

        val defendIdx = stsState.playerHand.indexOfFirst { it.defense > 0 }
        assertTrue("Expected Defend card in starter hand", defendIdx >= 0)
        val expectedBlock = stsState.playerHand[defendIdx].defense
        stsState = OnDemandClientRuntimeReducer.playRoguelikeCardOrEndTurn(stsState, handIndex = defendIdx, endTurn = false)
        assertEquals(expectedBlock, stsState.roguelikeState!!.playerBlock)

        // End Turn: enemy deals (intentDmg - expectedBlock), Block resets to 0, Energy refills to 3, 5 fresh cards drawn
        val afterStsTurn = OnDemandClientRuntimeReducer.playRoguelikeCardOrEndTurn(stsState, handIndex = null, endTurn = true)
        val expectedDamageTaken = (intentDmg - expectedBlock).coerceAtLeast(0).toLong()
        assertEquals(playerHpStart - expectedDamageTaken, afterStsTurn.playerLife)
        assertEquals(0, afterStsTurn.roguelikeState!!.playerBlock)
        assertEquals(3, afterStsTurn.playerResource)
        assertEquals(5, afterStsTurn.playerHand.size)
    }

    @Test
    fun testManifestResolverCoversDistinctGameFamilies() {
        val unique = ClientRuleManifestResolver.resolveManifest("ULTIMATE_TCG_WIP", "Unique TCG Client", null)
        assertEquals(ClientBoardMode.STANDARD_ROWS, unique.boardMode)
        assertEquals(8000L, unique.startingScore)

        val pokemonPocket = ClientRuleManifestResolver.resolveManifest("POKEMON_POCKET", "Pokémon TCG Pocket", null)
        assertEquals(ClientVideoGameTwist.POKEMON_POCKET_3PT, pokemonPocket.videoGameTwist)
        assertEquals(3L, pokemonPocket.startingScore)

        val lor = ClientRuleManifestResolver.resolveManifest("LOR_CLIENT", "Legends of Runeterra", null)
        assertEquals(ClientEconomyRule.LOR_SPELL_MANA_BANK, lor.economy)

        val shadowverse = ClientRuleManifestResolver.resolveManifest("SHADOWVERSE", "Shadowverse", null)
        assertEquals(ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS, shadowverse.videoGameTwist)
    }
}
