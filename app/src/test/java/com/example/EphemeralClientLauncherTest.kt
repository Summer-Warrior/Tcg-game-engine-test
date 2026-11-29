package com.example

import com.example.data.CardTemplate
import com.example.engine.CatalogBlueprint
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientSessionPlayReducer
import com.example.engine.EphemeralClientSessionManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class EphemeralClientLauncherTest {

    private lateinit var tempCacheRoot: File
    private lateinit var sessionManager: EphemeralClientSessionManager

    @Before
    fun setUp() {
        tempCacheRoot = Files.createTempDirectory("nexustcg_ephemeral_test_").toFile()
        sessionManager = EphemeralClientSessionManager(tempCacheRoot)
    }

    @After
    fun tearDown() {
        tempCacheRoot.deleteRecursively()
    }

    private fun testBlueprint(
        id: String,
        name: String,
        category: String,
        boardArchetype: String,
        summary: String,
        upstreamSourceLock: Boolean = false
    ): CatalogBlueprint = CatalogBlueprint(
        id = id,
        name = name,
        category = category,
        originType = if (upstreamSourceLock) "LOCKED_GITHUB_CLIENT" else "CUSTOM_CLIENT",
        boardArchetype = boardArchetype,
        upstreamSourceLock = upstreamSourceLock,
        requiresStrictBase = upstreamSourceLock,
        isBaseStandard = upstreamSourceLock,
        upstreamRepoUrl = if (upstreamSourceLock) "https://github.com/example/$id" else "",
        protocolHash = "hash_$id",
        clientTier = 1,
        platforms = listOf("android"),
        summary = summary
    )

    @Test
    fun testMountClientCreatesTempScriptsAndClosePurgesDiskToZeroBytes() {
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())

        val edoBlueprint = testBlueprint(
            id = "EDOPRO_BASE_MR5",
            name = "EDOPro Base MR5",
            category = "LOCKED_GITHUB_CLIENT",
            boardArchetype = "zone-rows",
            summary = "Official EDOPro Master Rule 5 client",
            upstreamSourceLock = true
        )

        val session = sessionManager.mountClientSession(
            clientId = edoBlueprint.id,
            clientName = edoBlueprint.name,
            clientCategory = edoBlueprint.category,
            blueprint = edoBlueprint,
            activePack = null
        )

        val sessionDir = File(session.sessionDirPath)
        assertTrue("Expected session directory to exist on disk", sessionDir.exists())
        assertTrue("Expected real temp bytes > 0", session.totalTempBytes > 0L)
        assertTrue("Expected disk walk bytes > 0", sessionManager.getCurrentEphemeralDiskBytes() > 0L)
        assertTrue("Expected mounted scripts to be non-empty", session.loadedScripts.isNotEmpty())
        assertTrue(
            "Expected every mounted script file to exist on disk",
            session.loadedScripts.all { File(it.tempFilePath).exists() && it.byteSize > 0L }
        )

        val purged = sessionManager.closeAndPurgeActiveSession()
        assertTrue("Expected closeAndPurgeActiveSession() to succeed", purged)
        assertNull(sessionManager.getActiveSession())
        assertFalse("Expected session directory to be completely deleted", sessionDir.exists())
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())
    }

    @Test
    fun testStartupOrphanSweepDeletesLeftoverCrashSessions() {
        val orphanDir1 = File(tempCacheRoot, "${EphemeralClientSessionManager.EPHEMERAL_ROOT_FOLDER}/crash_session_a")
        val orphanDir2 = File(tempCacheRoot, "${EphemeralClientSessionManager.EPHEMERAL_ROOT_FOLDER}/crash_session_b/scripts")
        orphanDir1.mkdirs()
        orphanDir2.mkdirs()
        File(orphanDir1, "client_manifest.json").writeText("{\"stale\":true}")
        File(orphanDir2, "c89631139.lua").writeText("-- stale crashed lua script")

        assertTrue("Expected orphaned bytes before sweep", sessionManager.getCurrentEphemeralDiskBytes() > 0L)

        val sweptCount = sessionManager.sweepOrphanedSessionsOnStartup()
        assertEquals("Expected 2 top-level orphaned session directories swept", 2, sweptCount)
        assertFalse(orphanDir1.exists())
        assertFalse(orphanDir2.exists())
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())
    }

    @Test
    fun testSwitchingClientsPurgesPreviousClientBeforeMountingNext() {
        val edoBlueprint = testBlueprint(
            id = "EDOPRO_BASE_MR5",
            name = "EDOPro Base MR5",
            category = "LOCKED_GITHUB_CLIENT",
            boardArchetype = "zone-rows",
            summary = "Yu-Gi-Oh! MR5 client",
            upstreamSourceLock = true
        )
        val forgeBlueprint = testBlueprint(
            id = "FORGE_MTG_BASE",
            name = "Card-Forge MTG",
            category = "LOCKED_GITHUB_CLIENT",
            boardArchetype = "battlefield-stack",
            summary = "MTG Forge client",
            upstreamSourceLock = true
        )

        val firstSession = sessionManager.mountClientSession(
            clientId = edoBlueprint.id,
            clientName = edoBlueprint.name,
            clientCategory = edoBlueprint.category,
            blueprint = edoBlueprint,
            activePack = null
        )
        val firstDir = File(firstSession.sessionDirPath)
        assertTrue(firstDir.exists())

        val secondSession = sessionManager.mountClientSession(
            clientId = forgeBlueprint.id,
            clientName = forgeBlueprint.name,
            clientCategory = forgeBlueprint.category,
            blueprint = forgeBlueprint,
            activePack = null
        )
        val secondDir = File(secondSession.sessionDirPath)

        assertFalse("Expected first client temp directory to be purged when switching", firstDir.exists())
        assertTrue("Expected second client temp directory to exist", secondDir.exists())

        val ephemeralRoot = File(tempCacheRoot, EphemeralClientSessionManager.EPHEMERAL_ROOT_FOLDER)
        val activeDirs = ephemeralRoot.listFiles()?.toList().orEmpty()
        assertEquals("Expected strictly 1 mounted session directory at any moment", 1, activeDirs.size)
        assertEquals(secondDir.name, activeDirs.first().name)
    }

    @Test
    fun testUniqueTcgClientSupportsAllThreeRenderSpacesAndPreservesStateAcrossSwitches() {
        val uniqueBlueprint = testBlueprint(
            id = "ULTIMATE_TCG_WIP",
            name = "Unique TCG Client",
            category = "FLAGSHIP_CUSTOM",
            boardArchetype = "multi-lane-arena",
            summary = "3D/2.5D/2D flagship client"
        )

        val session = sessionManager.mountClientSession(
            clientId = uniqueBlueprint.id,
            clientName = uniqueBlueprint.name,
            clientCategory = uniqueBlueprint.category,
            blueprint = uniqueBlueprint,
            activePack = null
        )

        assertEquals(
            setOf(
                ClientRenderSpaceMode.PLAYMAT_2D,
                ClientRenderSpaceMode.SPACE_2_5D,
                ClientRenderSpaceMode.ARENA_3D
            ),
            session.supportedRenderSpaces
        )

        var playState = ClientSessionPlayReducer.createInitialPlayState(
            session = session,
            blueprint = uniqueBlueprint,
            activePack = null
        )
        val initialHandSize = playState.playerHand.size
        playState = ClientSessionPlayReducer.playHandCard(
            state = playState,
            handIndex = 0,
            toBackRow = false,
            defensePosture = false,
            elevationY = 0f
        )
        assertEquals(initialHandSize - 1, playState.playerHand.size)

        val deployedSlot = playState.entities.firstOrNull { !it.isOpponent && !it.isBackRow && it.card != null }
        assertNotNull("Expected deployed frontline unit", deployedSlot)

        // Elevate unit in 3D space
        playState = ClientSessionPlayReducer.adjustEntityElevation3D(
            state = playState,
            slotId = deployedSlot!!.slotId,
            deltaY = 0.7f
        )
        val elevatedUnit = playState.entities.first { it.slotId == deployedSlot.slotId }
        assertEquals(0.7f, elevatedUnit.coord3D.y, 0.001f)

        // Switch 2.5D -> 3D -> 2D -> 3D without losing any board or elevation state
        val in3D = sessionManager.switchActiveRenderSpace(ClientRenderSpaceMode.ARENA_3D)
        assertEquals(ClientRenderSpaceMode.ARENA_3D, in3D?.activeRenderSpace)

        val in2D = sessionManager.switchActiveRenderSpace(ClientRenderSpaceMode.PLAYMAT_2D)
        assertEquals(ClientRenderSpaceMode.PLAYMAT_2D, in2D?.activeRenderSpace)

        val backTo3D = sessionManager.switchActiveRenderSpace(ClientRenderSpaceMode.ARENA_3D)
        assertEquals(ClientRenderSpaceMode.ARENA_3D, backTo3D?.activeRenderSpace)

        val preservedUnit = playState.entities.first { it.slotId == deployedSlot.slotId }
        assertEquals(deployedSlot.card?.id, preservedUnit.card?.id)
        assertEquals(0.7f, preservedUnit.coord3D.y, 0.001f)
    }

    @Test
    fun testClientSessionPlayReducerHandlesCombatDestructionAndAiTurn() {
        val uniqueBlueprint = testBlueprint(
            id = "ULTIMATE_TCG_WIP",
            name = "Unique TCG Client",
            category = "FLAGSHIP_CUSTOM",
            boardArchetype = "multi-lane-arena",
            summary = "Flagship 3D client"
        )
        val session = sessionManager.mountClientSession(
            clientId = uniqueBlueprint.id,
            clientName = uniqueBlueprint.name,
            clientCategory = uniqueBlueprint.category,
            blueprint = uniqueBlueprint,
            activePack = null
        )

        var state = ClientSessionPlayReducer.createInitialPlayState(
            session = session,
            blueprint = uniqueBlueprint,
            activePack = null
        )

        val strongAttacker = CardTemplate(
            id = "test_strong_dragon",
            passcode = "89631139",
            name = "Apex Omni Dragon",
            baseVariantId = "ULTIMATE_TCG_WIP",
            cardType = "Unit",
            cost = 1,
            attack = 3200,
            defense = 2500,
            abilityText = "Test attacker",
            artResId = null
        )
        val weakDefender = CardTemplate(
            id = "test_weak_sentry",
            passcode = "10000001",
            name = "Rust Sentry",
            baseVariantId = "ULTIMATE_TCG_WIP",
            cardType = "Unit",
            cost = 1,
            attack = 1200,
            defense = 1000,
            abilityText = "Test defender",
            artResId = null
        )

        state = state.copy(
            playerHand = listOf(strongAttacker) + state.playerHand.drop(1),
            entities = state.entities.map { entity ->
                if (entity.slotId == "OPP_FRONT_2") entity.copy(card = weakDefender, isDefenseOrTapped = false)
                else if (entity.isOpponent) entity.copy(card = null)
                else entity
            }
        )

        state = ClientSessionPlayReducer.playHandCard(state, handIndex = 0, toBackRow = false)
        val attackerSlot = state.entities.first { !it.isOpponent && !it.isBackRow && it.card?.id == strongAttacker.id }

        state = ClientSessionPlayReducer.selectAttacker(state, attackerSlot.slotId)
        assertEquals(attackerSlot.slotId, state.selectedAttackerSlotId)

        val oppLifeBefore = state.opponentLife
        state = ClientSessionPlayReducer.resolveAttack(state, attackerSlot.slotId, "OPP_FRONT_2")

        assertNull(state.entities.first { it.slotId == "OPP_FRONT_2" }.card)
        assertEquals(1, state.opponentGraveyardCount)
        assertEquals(oppLifeBefore - 2000L, state.opponentLife)

        val turnBefore = state.turnNumber
        val maxResBefore = state.playerMaxResource
        state = ClientSessionPlayReducer.endTurnAndRunOpponentAi(state)

        assertEquals(turnBefore + 1, state.turnNumber)
        assertEquals((maxResBefore + 1).coerceAtMost(10), state.playerMaxResource)
        assertEquals(state.playerMaxResource, state.playerResource)
        assertTrue(
            "Expected opponent AI to deploy or interact on its turn",
            state.entities.any { it.isOpponent && !it.isBackRow && it.card != null } || state.statusBanner.contains("AI")
        )
    }
}
