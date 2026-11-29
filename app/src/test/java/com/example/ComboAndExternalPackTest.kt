package com.example

import com.example.data.CardOrigin
import com.example.data.CardUsageReport
import com.example.data.LocalFilesHandshakeManager
import com.example.data.telemetry.CardInteractionMetric
import com.example.data.telemetry.CardInteractionType
import com.example.data.telemetry.CardUsageMetric
import com.example.engine.ClientBoardMode
import com.example.engine.ClientCombatRule
import com.example.engine.ClientEconomyRule
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientRuleManifest
import com.example.engine.ClientRuleManifestResolver
import com.example.engine.ClientSessionPlayReducer
import com.example.engine.ClientVideoGameTwist
import com.example.engine.ComboClientComposer
import com.example.engine.EphemeralClientSessionManager
import com.example.engine.ExternalClientPackageLoader
import com.example.engine.OnDemandClientRuntimeReducer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ComboAndExternalPackTest {

    private lateinit var tempCacheRoot: File
    private lateinit var sessionManager: EphemeralClientSessionManager

    @Before
    fun setUp() {
        tempCacheRoot = Files.createTempDirectory("nexustcg_combo_ext_test_").toFile()
        sessionManager = EphemeralClientSessionManager(tempCacheRoot)
    }

    @After
    fun tearDown() {
        tempCacheRoot.deleteRecursively()
    }

    private fun buildZipBytes(entries: Map<String, ByteArray>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    @Test
    fun testComboClientComposerMergesTwoClientsAndPurgesTempOnClose() {
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())

        val ygoManifest = ClientRuleManifestResolver.resolveManifest("EDOPRO_BASE_MR5", "Yu-Gi-Oh! MR5", null)
        val digimonManifest = ClientRuleManifestResolver.resolveManifest("DIGIMON_TCG", "Digimon Card Game", null)

        val comboSpec = ComboClientComposer.composeCustomCombo(
            baseManifest = ygoManifest,
            secondaryManifest = digimonManifest,
            overrideTwist = ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION,
            include3DSpace = true
        )

        assertEquals(ClientBoardMode.STANDARD_ROWS, comboSpec.boardMode)
        assertEquals(ClientEconomyRule.DIGIMON_MEMORY_GAUGE, comboSpec.economy)
        assertEquals(ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION, comboSpec.videoGameTwist)
        assertTrue(ClientRenderSpaceMode.ARENA_3D in comboSpec.supportedRenderSpaces)

        val session = sessionManager.mountComboClientSession(comboSpec, activePack = null)
        val sessionDir = File(session.sessionDirPath)
        assertTrue("Expected combo_manifest.json on disk", File(sessionDir, EphemeralClientSessionManager.COMBO_MANIFEST_FILE_NAME).exists())
        assertTrue("Expected client_rules.json on disk", File(sessionDir, EphemeralClientSessionManager.CLIENT_RULES_FILE_NAME).exists())
        assertTrue("Expected totalTempBytes > 0 while mounted", session.totalTempBytes > 0L)
        assertTrue("Expected disk usage > 0 while mounted", sessionManager.getCurrentEphemeralDiskBytes() > 0L)

        assertTrue(sessionManager.closeAndPurgeActiveSession())
        assertFalse("Expected combo session directory purged", sessionDir.exists())
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())
    }

    @Test
    fun testExternalPackageLoaderParsesObj3DMeshAndLuaScriptsAndWipesOnClose() {
        val customManifest = ClientRuleManifest(
            clientId = "EXT_DRAGON_3D",
            clientName = "Dragon 3D Pack",
            familyLabel = "External 3D Pack",
            economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
            boardMode = ClientBoardMode.STANDARD_ROWS,
            combat = ClientCombatRule.YGO_POSITION_CLASH,
            videoGameTwist = ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION,
            startingScore = 8000L,
            scoreLabel = "LP",
            resourceLabel = "Pulse",
            maxResourceCap = 10,
            twistActionLabel = "Hand-Fuse (2 Cards)"
        )
        val dragonObj = """
            # Sample dragon pyramid mesh
            v -2.0 0.0 -2.0
            v  2.0 0.0 -2.0
            v  2.0 0.0  2.0
            v -2.0 0.0  2.0
            v  0.0 4.0  0.0
            f 1/1/1 2/2/1 5/3/1
            f 2/2/2 3/3/2 5/4/2
            f 3 4 5
            f 4 1 5
            f 1 2 3 4
        """.trimIndent()
        val luaScript = """
            -- Apex Dragon Script
            -- Effect: Deal 500 burn damage
            local s,id=GetID()
            function s.initial_effect(c) end
        """.trimIndent()

        val zipBytes = buildZipBytes(
            mapOf(
                "client_rules.json" to customManifest.toJsonString().toByteArray(Charsets.UTF_8),
                "scripts/c1001.lua" to luaScript.toByteArray(Charsets.UTF_8),
                "visuals/dragon.obj" to dragonObj.toByteArray(Charsets.UTF_8)
            )
        )

        val (session, mountedPkg) = sessionManager.mountExternalClientPackage(
            packageName = "dragon_3d_pack.mpvtcg",
            zipBytes = zipBytes
        )

        assertNotNull("Expected custom client_rules.json deserialized", mountedPkg.customManifest)
        assertEquals("EXT_DRAGON_3D", mountedPkg.customManifest?.clientId)
        assertTrue("Expected scripts/c1001.lua extracted", mountedPkg.scriptFiles.containsKey("scripts/c1001.lua"))

        val dragonMesh = mountedPkg.loadedObjMeshes["dragon"]
        assertNotNull("Expected visuals/dragon.obj parsed under key 'dragon'", dragonMesh)
        assertEquals(5, dragonMesh!!.vertices.size)
        assertTrue("Expected fan-triangulated faces >= 5", dragonMesh.faces.size >= 5)
        assertTrue(
            "Expected all normalized OBJ vertices inside [-0.5f, +0.5f]",
            dragonMesh.vertices.all { v ->
                v.x in -0.501f..0.501f && v.y in -0.501f..0.501f && v.z in -0.501f..0.501f
            }
        )
        assertTrue("Expected session to hold mountedObjMeshes", session.mountedObjMeshes.containsKey("dragon"))
        assertEquals(ClientRenderSpaceMode.ARENA_3D, session.activeRenderSpace)

        val sessionDir = File(session.sessionDirPath)
        assertTrue(sessionDir.exists())
        assertTrue(sessionManager.closeAndPurgeActiveSession())
        assertFalse("Expected extracted session directory wiped on close", sessionDir.exists())
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())
    }

    @Test
    fun testExternalPackageLoaderBlocksZipSlipPathTraversal() {
        val sandboxParent = Files.createTempDirectory("nexustcg_zipslip_parent_").toFile()
        try {
            val targetDir = File(sandboxParent, "inner/session_target").apply { mkdirs() }
            val escapedOutsideFile = File(sandboxParent, "escape.lua")
            assertFalse(escapedOutsideFile.exists())

            val maliciousZip = buildZipBytes(
                mapOf(
                    "../../escape.lua" to "-- malicious traversal".toByteArray(Charsets.UTF_8),
                    "scripts/ok.lua" to "-- safe script".toByteArray(Charsets.UTF_8)
                )
            )

            val result = ExternalClientPackageLoader.extractPackageToEphemeralDir(
                packageName = "malicious_test.zip",
                zipBytes = maliciousZip,
                targetDir = targetDir
            )

            assertEquals("Expected strictly 1 unsafe ZIP Slip entry blocked", 1, result.rejectedUnsafeEntryCount)
            assertFalse("Expected zero files written outside targetDir", escapedOutsideFile.exists())
            assertTrue("Expected safe scripts/ok.lua extracted", result.scriptFiles.containsKey("scripts/ok.lua"))
            assertTrue("Expected safe file to exist inside targetDir", File(targetDir, "scripts/ok.lua").exists())
        } finally {
            sandboxParent.deleteRecursively()
        }
    }

    @Test
    fun testLocalFilesHandshakeExportsCanonicalCardStatsAndInteractionsOffline() {
        val sampleMetric = CardUsageMetric(
            cardId = "oc_001",
            register21Digit = "900000000000000000001",
            cardName = "Chronos Omni Dragon",
            targetClientId = "ULTIMATE_TCG_WIP",
            splitOffSetId = "AU_TIMELINE_01",
            parentOfficialSetId = "LOB_CANON",
            cardOrigin = CardOrigin.ORIGINAL_OC_CARD,
            linkedCanonCardId = "89631139",
            matchesIncluded = 2,
            timesDrawn = 4,
            timesPlayed = 3,
            totalDamageDealt = 6500L,
            winsWhenPlayed = 2
        )
        val sampleInteraction = CardInteractionMetric(
            interactionType = CardInteractionType.COMBO_SYNERGY,
            sourceCardId = "oc_001",
            sourceCardName = "Chronos Omni Dragon",
            sourceCardOrigin = CardOrigin.ORIGINAL_OC_CARD,
            targetCardId = "89631139",
            targetCardName = "Blue-Eyes White Dragon",
            targetCardOrigin = CardOrigin.CANON_ORIGINAL,
            occurrenceCount = 2,
            phase = "COMBAT",
            baseVariantId = "ULTIMATE_TCG_WIP",
            lastOccurredAt = "2026-11-29T00:00:00Z",
            sampleLogLine = "Chronos Omni Dragon resonated with Blue-Eyes."
        )
        val report = CardUsageReport(
            reportId = "local_report_01",
            totalMatchesTracked = 2,
            cards = listOf(sampleMetric),
            interactions = listOf(sampleInteraction)
        )

        val telemetryJson = LocalFilesHandshakeManager.buildCanonicalTelemetryExportJson(report)
        assertTrue("Expected valid JSON document", LocalFilesHandshakeManager.isValidJsonDocument(telemetryJson))
        assertTrue("Expected canonical 'cardStats' key", telemetryJson.contains("\"cardStats\": ["))
        assertTrue("Expected canonical 'interactions' key", telemetryJson.contains("\"interactions\": ["))
        assertTrue(telemetryJson.contains("\"cardName\": \"Chronos Omni Dragon\""))
        assertTrue(telemetryJson.contains("\"occurrenceCount\": 2"))

        val contractJson = LocalFilesHandshakeManager.buildLocalHandshakeContractJson(
            clientVersion = "4.0.0",
            supportedFormatsCount = 165
        )
        assertTrue("Expected valid JSON contract", LocalFilesHandshakeManager.isValidJsonDocument(contractJson))
        assertTrue(contractJson.contains("\"android\""))
        assertTrue(contractJson.contains("\"windows\""))
        assertTrue(contractJson.contains("\"linux\""))
        assertTrue(contractJson.contains("\"macos\""))
        assertTrue(contractJson.contains("\"browserOnlyFallback\": false"))
        assertFalse("Expected zero web fallback URL in local handshake contract", contractJson.contains("github.io"))
    }

    @Test
    fun testFeaturedCombosAllResolvePlayableInitialStates() {
        assertEquals(5, ComboClientComposer.FEATURED_COMBOS.size)
        ComboClientComposer.FEATURED_COMBOS.forEach { spec ->
            val session = sessionManager.mountComboClientSession(spec, activePack = null)
            val baseState = ClientSessionPlayReducer.createInitialPlayState(
                session = session,
                blueprint = null,
                activePack = null
            )
            val initialized = OnDemandClientRuntimeReducer.initializeForManifest(
                baseState = baseState,
                manifest = session.ruleManifest
            )
            assertNotNull("Expected activeManifest for ${spec.comboId}", initialized.activeManifest)
            assertEquals(spec.economy, initialized.activeManifest?.economy)
            assertEquals(spec.boardMode, initialized.activeManifest?.boardMode)
            assertEquals(spec.combat, initialized.activeManifest?.combat)
            assertTrue("Expected non-empty starting hand for ${spec.comboId}", initialized.playerHand.isNotEmpty())
            assertTrue("Expected non-empty deck for ${spec.comboId}", initialized.playerDeck.isNotEmpty())
        }
        assertTrue(sessionManager.closeAndPurgeActiveSession())
        assertEquals(0L, sessionManager.getCurrentEphemeralDiskBytes())
    }
}
