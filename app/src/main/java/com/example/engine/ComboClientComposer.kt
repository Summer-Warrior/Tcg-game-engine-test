package com.example.engine

/**
 * Pure Kotlin Multi-Client Combo / Hybrid Composer.
 * Merges economies, board modes, combat systems, video-game twists, and 2D/2.5D/3D render spaces
 * on demand inside ephemeral client sessions (zero extra Gradle dependencies).
 */
data class ComboClientSpec(
    val comboId: String,
    val comboName: String,
    val baseClientName: String,
    val secondaryClientName: String,
    val economy: ClientEconomyRule,
    val boardMode: ClientBoardMode,
    val combat: ClientCombatRule,
    val videoGameTwist: ClientVideoGameTwist,
    val supportedRenderSpaces: Set<ClientRenderSpaceMode>,
    val startingScore: Long,
    val scoreLabel: String,
    val resourceLabel: String,
    val maxResourceCap: Int,
    val twistActionLabel: String?
) {
    fun toJsonString(): String = buildString {
        val spacesJson = supportedRenderSpaces.joinToString(", ") { "\"${escapeJson(it.name)}\"" }
        appendLine("{")
        appendLine("  \"comboId\": \"${escapeJson(comboId)}\",")
        appendLine("  \"comboName\": \"${escapeJson(comboName)}\",")
        appendLine("  \"baseClientName\": \"${escapeJson(baseClientName)}\",")
        appendLine("  \"secondaryClientName\": \"${escapeJson(secondaryClientName)}\",")
        appendLine("  \"economy\": \"${economy.name}\",")
        appendLine("  \"boardMode\": \"${boardMode.name}\",")
        appendLine("  \"combat\": \"${combat.name}\",")
        appendLine("  \"videoGameTwist\": \"${videoGameTwist.name}\",")
        appendLine("  \"supportedRenderSpaces\": [$spacesJson],")
        appendLine("  \"startingScore\": $startingScore,")
        appendLine("  \"scoreLabel\": \"${escapeJson(scoreLabel)}\",")
        appendLine("  \"resourceLabel\": \"${escapeJson(resourceLabel)}\",")
        appendLine("  \"maxResourceCap\": $maxResourceCap,")
        if (twistActionLabel != null) {
            appendLine("  \"twistActionLabel\": \"${escapeJson(twistActionLabel)}\"")
        } else {
            appendLine("  \"twistActionLabel\": null")
        }
        append("}")
    }

    companion object {
        private fun escapeJson(raw: String): String = raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", " ")
    }
}

object ComboClientComposer {

    val FEATURED_COMBOS: List<ComboClientSpec> = listOf(
        ComboClientSpec(
            comboId = "COMBO_UNIQUE_3D_FORBIDDEN_MEMORIES",
            comboName = "Unique TCG (3D/2.5D/2D) × Forbidden Memories Hand-Fusion",
            baseClientName = "Unique TCG Client",
            secondaryClientName = "Yu-Gi-Oh! Forbidden Memories",
            economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
            boardMode = ClientBoardMode.STANDARD_ROWS,
            combat = ClientCombatRule.YGO_POSITION_CLASH,
            videoGameTwist = ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION,
            supportedRenderSpaces = setOf(
                ClientRenderSpaceMode.PLAYMAT_2D,
                ClientRenderSpaceMode.SPACE_2_5D,
                ClientRenderSpaceMode.ARENA_3D
            ),
            startingScore = 8000L,
            scoreLabel = "LP",
            resourceLabel = "Magic/Force Pulse",
            maxResourceCap = 10,
            twistActionLabel = "Hand-Fuse (2 Cards)"
        ),
        ComboClientSpec(
            comboId = "COMBO_YGO_DIGIMON_MEMORY",
            comboName = "Yu-Gi-Oh! Combat × Digimon Memory Tug-of-War",
            baseClientName = "Yu-Gi-Oh! Master Rule 5",
            secondaryClientName = "Digimon Card Game",
            economy = ClientEconomyRule.DIGIMON_MEMORY_GAUGE,
            boardMode = ClientBoardMode.STANDARD_ROWS,
            combat = ClientCombatRule.YGO_POSITION_CLASH,
            videoGameTwist = ClientVideoGameTwist.NONE,
            supportedRenderSpaces = setOf(
                ClientRenderSpaceMode.PLAYMAT_2D,
                ClientRenderSpaceMode.SPACE_2_5D
            ),
            startingScore = 8000L,
            scoreLabel = "LP",
            resourceLabel = "Memory",
            maxResourceCap = 10,
            twistActionLabel = "Digivolve (+Draw)"
        ),
        ComboClientSpec(
            comboId = "COMBO_MTG_VANGUARD_DRIVE",
            comboName = "MTG Battlefield × Vanguard Drive Trigger Checks",
            baseClientName = "MTG Card-Forge",
            secondaryClientName = "Cardfight!! Vanguard",
            economy = ClientEconomyRule.MTG_MANA_LANDS,
            boardMode = ClientBoardMode.STANDARD_ROWS,
            combat = ClientCombatRule.VANGUARD_DRIVE_TRIGGER,
            videoGameTwist = ClientVideoGameTwist.NONE,
            supportedRenderSpaces = setOf(
                ClientRenderSpaceMode.PLAYMAT_2D,
                ClientRenderSpaceMode.SPACE_2_5D
            ),
            startingScore = 6L,
            scoreLabel = "Guard (0..6 Damage)",
            resourceLabel = "Mana",
            maxResourceCap = 10,
            twistActionLabel = "Boost / Ride"
        ),
        ComboClientSpec(
            comboId = "COMBO_POKEMON_ONE_PIECE_DON",
            comboName = "Pokémon Evolution × One Piece DON!! Boost",
            baseClientName = "Pokémon TCG",
            secondaryClientName = "One Piece Card Game",
            economy = ClientEconomyRule.ONE_PIECE_DON,
            boardMode = ClientBoardMode.STANDARD_ROWS,
            combat = ClientCombatRule.POKEMON_PRIZE_KO,
            videoGameTwist = ClientVideoGameTwist.NONE,
            supportedRenderSpaces = setOf(
                ClientRenderSpaceMode.PLAYMAT_2D,
                ClientRenderSpaceMode.SPACE_2_5D
            ),
            startingScore = 6L,
            scoreLabel = "Prizes",
            resourceLabel = "DON!!",
            maxResourceCap = 10,
            twistActionLabel = "Attach DON!! (+1000)"
        ),
        ComboClientSpec(
            comboId = "COMBO_ROSES_TERRAIN_RUSH_DUEL",
            comboName = "Duelists of the Roses 5×5 Terrain × Rush Duel Draw-to-5",
            baseClientName = "Duelists of the Roses",
            secondaryClientName = "Yu-Gi-Oh! Rush Duel",
            economy = ClientEconomyRule.YGO_RUSH_DRAW_5,
            boardMode = ClientBoardMode.TACTICAL_TERRAIN_5X5,
            combat = ClientCombatRule.TACTICAL_GRID_MOVE_CLASH,
            videoGameTwist = ClientVideoGameTwist.RUSH_DUEL_DRAW_5,
            supportedRenderSpaces = setOf(
                ClientRenderSpaceMode.PLAYMAT_2D,
                ClientRenderSpaceMode.SPACE_2_5D,
                ClientRenderSpaceMode.ARENA_3D
            ),
            startingScore = 4000L,
            scoreLabel = "LP",
            resourceLabel = "Unlimited Rush",
            maxResourceCap = 99,
            twistActionLabel = "Rush Surge (+300)"
        )
    )

    /**
     * Composes a custom hybrid client spec by merging:
     * - [baseManifest]'s boardMode & starting score baseline,
     * - [secondaryManifest]'s economy & resource system,
     * - compatible combat rule (prioritizing spatial combat when boardMode is spatial, else secondary/base combat),
     * - optional [overrideTwist], and
     * - 2D / 2.5D (+ optional 3D Space) render modes.
     */
    fun composeCustomCombo(
        baseManifest: ClientRuleManifest,
        secondaryManifest: ClientRuleManifest,
        overrideTwist: ClientVideoGameTwist? = null,
        include3DSpace: Boolean = false
    ): ComboClientSpec {
        val resolvedBoard = baseManifest.boardMode
        val resolvedEconomy = secondaryManifest.economy
        val resolvedCombat = when (resolvedBoard) {
            ClientBoardMode.TRIPLE_TRIAD_3X3 -> ClientCombatRule.TRIPLE_TRIAD_EDGE_FLIP
            ClientBoardMode.TACTICAL_TERRAIN_5X5 -> ClientCombatRule.TACTICAL_GRID_MOVE_CLASH
            ClientBoardMode.THREE_LOCATIONS_LANE -> ClientCombatRule.LANE_POWER_TALLY
            ClientBoardMode.FOUR_LANE_SCALES -> ClientCombatRule.INSCRYPTION_LANE_SCALES
            ClientBoardMode.GWENT_THREE_ROWS -> ClientCombatRule.GWENT_ROUND_PASS
            ClientBoardMode.ROGUELIKE_INTENT_STAGE -> ClientCombatRule.ROGUELIKE_BLOCK_INTENT
            ClientBoardMode.STANDARD_ROWS -> secondaryManifest.combat
        }
        val resolvedTwist = overrideTwist
            ?: secondaryManifest.videoGameTwist.takeIf { it != ClientVideoGameTwist.NONE }
            ?: baseManifest.videoGameTwist

        val resolvedSpaces = buildSet {
            add(ClientRenderSpaceMode.PLAYMAT_2D)
            add(ClientRenderSpaceMode.SPACE_2_5D)
            if (include3DSpace || resolvedBoard == ClientBoardMode.TACTICAL_TERRAIN_5X5) {
                add(ClientRenderSpaceMode.ARENA_3D)
            }
        }

        val resolvedScore = when (resolvedCombat) {
            ClientCombatRule.VANGUARD_DRIVE_TRIGGER -> 6L
            ClientCombatRule.POKEMON_PRIZE_KO ->
                if (resolvedTwist == ClientVideoGameTwist.POKEMON_POCKET_3PT) 3L else 6L
            ClientCombatRule.DIGIMON_SECURITY_CHECK -> 5L
            ClientCombatRule.ONE_PIECE_POWER_LIFE -> 5L
            else -> baseManifest.startingScore
        }
        val resolvedScoreLabel = when (resolvedCombat) {
            ClientCombatRule.VANGUARD_DRIVE_TRIGGER -> "Guard (0..6)"
            ClientCombatRule.POKEMON_PRIZE_KO ->
                if (resolvedTwist == ClientVideoGameTwist.POKEMON_POCKET_3PT) "Points" else "Prizes"
            ClientCombatRule.DIGIMON_SECURITY_CHECK -> "Security"
            ClientCombatRule.ONE_PIECE_POWER_LIFE -> "Life"
            else -> baseManifest.scoreLabel
        }

        val slugA = EphemeralClientSessionManager.sanitizeSlug(baseManifest.clientId).take(16)
        val slugB = EphemeralClientSessionManager.sanitizeSlug(secondaryManifest.clientId).take(16)
        val twistLabel = defaultTwistActionLabel(resolvedTwist, resolvedEconomy, resolvedCombat)

        return ComboClientSpec(
            comboId = "custom_combo_${slugA}_${slugB}",
            comboName = "${baseManifest.clientName} × ${secondaryManifest.clientName}",
            baseClientName = baseManifest.clientName,
            secondaryClientName = secondaryManifest.clientName,
            economy = resolvedEconomy,
            boardMode = resolvedBoard,
            combat = resolvedCombat,
            videoGameTwist = resolvedTwist,
            supportedRenderSpaces = resolvedSpaces,
            startingScore = resolvedScore,
            scoreLabel = resolvedScoreLabel,
            resourceLabel = secondaryManifest.resourceLabel,
            maxResourceCap = secondaryManifest.maxResourceCap,
            twistActionLabel = twistLabel
        )
    }

    fun toRuleManifest(spec: ComboClientSpec): ClientRuleManifest = ClientRuleManifest(
        clientId = spec.comboId,
        clientName = spec.comboName,
        familyLabel = "Combo: ${spec.baseClientName.take(14)} × ${spec.secondaryClientName.take(14)}",
        economy = spec.economy,
        boardMode = spec.boardMode,
        combat = spec.combat,
        videoGameTwist = spec.videoGameTwist,
        startingScore = spec.startingScore,
        scoreLabel = spec.scoreLabel,
        resourceLabel = spec.resourceLabel,
        maxResourceCap = spec.maxResourceCap,
        twistActionLabel = spec.twistActionLabel
    )

    private fun defaultTwistActionLabel(
        twist: ClientVideoGameTwist,
        economy: ClientEconomyRule,
        combat: ClientCombatRule
    ): String? = when (twist) {
        ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION -> "Hand-Fuse (2 Cards)"
        ClientVideoGameTwist.SPEED_DUEL_SKILL -> "Activate Skill"
        ClientVideoGameTwist.RUSH_DUEL_DRAW_5 -> "Rush Surge (+300)"
        ClientVideoGameTwist.MTGA_ALCHEMY_CONJURE -> "Conjure Card"
        ClientVideoGameTwist.POKEMON_POCKET_3PT -> "Attach Pocket Energy"
        ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS -> "Evolve (+2/+2)"
        ClientVideoGameTwist.TRIPLE_TRIAD_SAME_PLUS -> "Same/Plus Active"
        ClientVideoGameTwist.DUELISTS_ROSES_TERRAIN_BUFF -> "Terrain Shift"
        ClientVideoGameTwist.MARVEL_SNAP_LOCATION_MODS -> "Snap Stakes"
        ClientVideoGameTwist.INSCRYPTION_SIGILS -> "Draw Squirrel (Free)"
        ClientVideoGameTwist.SLAY_SPIRE_INTENTS -> "Fortify (+5 Block)"
        ClientVideoGameTwist.NONE -> when {
            economy == ClientEconomyRule.ONE_PIECE_DON -> "Attach DON!! (+1000)"
            economy == ClientEconomyRule.DIGIMON_MEMORY_GAUGE -> "Digivolve (+Draw)"
            economy == ClientEconomyRule.POKEMON_ENERGY -> "Attach Energy"
            combat == ClientCombatRule.VANGUARD_DRIVE_TRIGGER -> "Boost / Ride"
            else -> null
        }
    }
}
