package com.example.engine

/**
 * Data-driven rule manifest enums for On-Demand Executable TCG Client Modules.
 * Pure Kotlin with deterministic JSON serialization (zero extra Gradle dependencies).
 */
enum class ClientEconomyRule {
    YGO_SUMMON_LIMIT,
    YGO_RUSH_DRAW_5,
    MTG_MANA_LANDS,
    DIGITAL_AUTO_MANA,
    LOR_SPELL_MANA_BANK,
    POKEMON_ENERGY,
    POCKET_AUTO_ENERGY,
    DIGIMON_MEMORY_GAUGE,
    ONE_PIECE_DON,
    INSCRYPTION_SACRIFICE_BLOOD,
    ROGUELIKE_ENERGY_CYCLE,
    GWENT_NO_COST_PASS,
    GRID_PLACEMENT_FREE
}

enum class ClientBoardMode {
    STANDARD_ROWS,
    TRIPLE_TRIAD_3X3,
    TACTICAL_TERRAIN_5X5,
    THREE_LOCATIONS_LANE,
    FOUR_LANE_SCALES,
    GWENT_THREE_ROWS,
    ROGUELIKE_INTENT_STAGE
}

enum class ClientCombatRule {
    YGO_POSITION_CLASH,
    MTG_ATTACK_BLOCK,
    POKEMON_PRIZE_KO,
    VANGUARD_DRIVE_TRIGGER,
    DIGIMON_SECURITY_CHECK,
    ONE_PIECE_POWER_LIFE,
    DIGITAL_DIRECT_TARGET,
    TRIPLE_TRIAD_EDGE_FLIP,
    TACTICAL_GRID_MOVE_CLASH,
    LANE_POWER_TALLY,
    INSCRYPTION_LANE_SCALES,
    GWENT_ROUND_PASS,
    ROGUELIKE_BLOCK_INTENT
}

enum class ClientVideoGameTwist {
    NONE,
    FORBIDDEN_MEMORIES_HAND_FUSION,
    SPEED_DUEL_SKILL,
    RUSH_DUEL_DRAW_5,
    MTGA_ALCHEMY_CONJURE,
    POKEMON_POCKET_3PT,
    SHADOWVERSE_EVOLVE_POINTS,
    TRIPLE_TRIAD_SAME_PLUS,
    DUELISTS_ROSES_TERRAIN_BUFF,
    MARVEL_SNAP_LOCATION_MODS,
    INSCRYPTION_SIGILS,
    SLAY_SPIRE_INTENTS
}

data class ClientRuleManifest(
    val clientId: String,
    val clientName: String,
    val familyLabel: String,
    val economy: ClientEconomyRule,
    val boardMode: ClientBoardMode,
    val combat: ClientCombatRule,
    val videoGameTwist: ClientVideoGameTwist = ClientVideoGameTwist.NONE,
    val startingScore: Long,
    val scoreLabel: String,
    val resourceLabel: String,
    val maxResourceCap: Int,
    val twistActionLabel: String? = null
) {
    fun toJsonString(): String = buildString {
        appendLine("{")
        appendLine("  \"clientId\": \"${escapeJson(clientId)}\",")
        appendLine("  \"clientName\": \"${escapeJson(clientName)}\",")
        appendLine("  \"familyLabel\": \"${escapeJson(familyLabel)}\",")
        appendLine("  \"economy\": \"${economy.name}\",")
        appendLine("  \"boardMode\": \"${boardMode.name}\",")
        appendLine("  \"combat\": \"${combat.name}\",")
        appendLine("  \"videoGameTwist\": \"${videoGameTwist.name}\",")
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

/**
 * Deterministic resolver mapping all 160+ catalog games, physical/digital TCGs,
 * and video-game variations into executable [ClientRuleManifest] definitions.
 */
object ClientRuleManifestResolver {

    fun resolveManifest(
        clientId: String,
        clientName: String,
        blueprint: CatalogBlueprint?
    ): ClientRuleManifest {
        val idUp = clientId.trim().uppercase()
        val nameUp = clientName.trim().uppercase()
        val archUp = blueprint?.boardArchetype.orEmpty().trim().uppercase()
        val summaryUp = blueprint?.summary.orEmpty().trim().uppercase()
        val probe = "$idUp $nameUp $summaryUp"

        // 1. Flagship Unique TCG (3D • 2.5D • 2D)
        if (idUp == "ULTIMATE_TCG_WIP" || blueprint?.category.equals("FLAGSHIP_CUSTOM", ignoreCase = true) ||
            probe.contains("UNIQUE TCG") || probe.contains("ULTIMATE TCG")
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Unique Multi-Space TCG",
                economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.YGO_POSITION_CLASH,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 8000L,
                scoreLabel = "LP",
                resourceLabel = "Magic/Force Pulse",
                maxResourceCap = 10,
                twistActionLabel = "Elevation / Pulse Shift"
            )
        }

        // 2. Triple Triad / Tetra Master / Directional 3x3 Capture Games
        if (probe.contains("TRIPLE TRIAD") || probe.contains("TRIPLE_TRIAD") ||
            probe.contains("TETRA MASTER") || probe.contains("TETRA_MASTER") ||
            probe.contains("JOUSTUS") || probe.contains("QUEEN'S BLOOD") ||
            probe.contains("QUEENS_BLOOD") || archUp == "DIRECTIONAL-AND-TERRITORY-GRID"
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Directional 3x3 Grid",
                economy = ClientEconomyRule.GRID_PLACEMENT_FREE,
                boardMode = ClientBoardMode.TRIPLE_TRIAD_3X3,
                combat = ClientCombatRule.TRIPLE_TRIAD_EDGE_FLIP,
                videoGameTwist = ClientVideoGameTwist.TRIPLE_TRIAD_SAME_PLUS,
                startingScore = 5L,
                scoreLabel = "Cards",
                resourceLabel = "Placement",
                maxResourceCap = 9,
                twistActionLabel = "Same/Plus Active"
            )
        }

        // 3. Duelists of the Roses / Capsule Monsters / Chaotic / Tactical 5x5 Terrain Grids
        if (probe.contains("DUELISTS OF THE ROSES") || probe.contains("DUELISTS_OF_THE_ROSES") ||
            probe.contains("CAPSULE MONSTER") || probe.contains("CAPSULE_MONSTER") ||
            probe.contains("CHAOTIC") || probe.contains("DUELYST") ||
            probe.contains("SCROLLS") || probe.contains("CALLER'S BANE") ||
            probe.contains("Z/X") || archUp == "TACTICAL-GRID"
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Tactical 5x5 Terrain",
                economy = ClientEconomyRule.GRID_PLACEMENT_FREE,
                boardMode = ClientBoardMode.TACTICAL_TERRAIN_5X5,
                combat = ClientCombatRule.TACTICAL_GRID_MOVE_CLASH,
                videoGameTwist = ClientVideoGameTwist.DUELISTS_ROSES_TERRAIN_BUFF,
                startingScore = 4000L,
                scoreLabel = "LP",
                resourceLabel = "Move / Deploy",
                maxResourceCap = 5,
                twistActionLabel = "Terrain Shift"
            )
        }

        // 4. Marvel Snap / Cross Duel / 3-Location Lane Battles
        if (probe.contains("MARVEL SNAP") || probe.contains("MARVEL_SNAP") ||
            probe.contains("CROSS DUEL") || probe.contains("CROSS_DUEL") ||
            probe.contains("CARAVAN")
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "3-Location Lane Arena",
                economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
                boardMode = ClientBoardMode.THREE_LOCATIONS_LANE,
                combat = ClientCombatRule.LANE_POWER_TALLY,
                videoGameTwist = ClientVideoGameTwist.MARVEL_SNAP_LOCATION_MODS,
                startingScore = 0L,
                scoreLabel = "Lanes",
                resourceLabel = "Energy",
                maxResourceCap = 6,
                twistActionLabel = "Snap Stakes"
            )
        }

        // 5. Inscryption (4-Lane Blood Sacrifice + Scales -5..+5)
        if (probe.contains("INSCRYPTION")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Inscryption 4-Lane Scales",
                economy = ClientEconomyRule.INSCRYPTION_SACRIFICE_BLOOD,
                boardMode = ClientBoardMode.FOUR_LANE_SCALES,
                combat = ClientCombatRule.INSCRYPTION_LANE_SCALES,
                videoGameTwist = ClientVideoGameTwist.INSCRYPTION_SIGILS,
                startingScore = 5L,
                scoreLabel = "Scales",
                resourceLabel = "Blood",
                maxResourceCap = 4,
                twistActionLabel = "Draw Squirrel (Free)"
            )
        }

        // 6. Gwent (3 Rows, No Cost, Best of 3 Rounds)
        if (probe.contains("GWENT")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Gwent 3-Row Rounds",
                economy = ClientEconomyRule.GWENT_NO_COST_PASS,
                boardMode = ClientBoardMode.GWENT_THREE_ROWS,
                combat = ClientCombatRule.GWENT_ROUND_PASS,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 0L,
                scoreLabel = "Power",
                resourceLabel = "Cards",
                maxResourceCap = 10,
                twistActionLabel = "Pass Round"
            )
        }

        // 7. Slay the Spire / Monster Train / Balatro / Roguelike Deckbuilders
        if (probe.contains("SLAY THE SPIRE") || probe.contains("SLAY_THE_SPIRE") ||
            probe.contains("MONSTER TRAIN") || probe.contains("GRIFTLANDS") ||
            probe.contains("ROGUEBOOK") || probe.contains("COBALT CORE") ||
            probe.contains("WILD FROST") || probe.contains("WILDFROST") ||
            probe.contains("ROGUELIKE") || probe.contains("DECKBUILDER")
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Roguelike Intent Stage",
                economy = ClientEconomyRule.ROGUELIKE_ENERGY_CYCLE,
                boardMode = ClientBoardMode.ROGUELIKE_INTENT_STAGE,
                combat = ClientCombatRule.ROGUELIKE_BLOCK_INTENT,
                videoGameTwist = ClientVideoGameTwist.SLAY_SPIRE_INTENTS,
                startingScore = 70L,
                scoreLabel = "HP",
                resourceLabel = "Energy",
                maxResourceCap = 3,
                twistActionLabel = "Fortify (+5 Block)"
            )
        }

        // 8. Yu-Gi-Oh! Video Game Variations (Forbidden Memories, Speed Duel, Rush Duel, MR5)
        if (probe.contains("FORBIDDEN MEMORIES") || probe.contains("FORBIDDEN_MEMORIES")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Yu-Gi-Oh! Forbidden Memories",
                economy = ClientEconomyRule.YGO_SUMMON_LIMIT,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.YGO_POSITION_CLASH,
                videoGameTwist = ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION,
                startingScore = 8000L,
                scoreLabel = "LP",
                resourceLabel = "Summon",
                maxResourceCap = 1,
                twistActionLabel = "Hand-Fuse (2 Cards)"
            )
        }
        if (probe.contains("RUSH DUEL") || probe.contains("RUSH_DUEL")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Yu-Gi-Oh! Rush Duel",
                economy = ClientEconomyRule.YGO_RUSH_DRAW_5,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.YGO_POSITION_CLASH,
                videoGameTwist = ClientVideoGameTwist.RUSH_DUEL_DRAW_5,
                startingScore = 8000L,
                scoreLabel = "LP",
                resourceLabel = "Unlimited Summon",
                maxResourceCap = 99,
                twistActionLabel = "Rush Surge (+300)"
            )
        }
        if (probe.contains("SPEED DUEL") || probe.contains("SPEED_DUEL") || probe.contains("DUEL LINKS") || probe.contains("DUEL_LINKS")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Yu-Gi-Oh! Speed Duel",
                economy = ClientEconomyRule.YGO_SUMMON_LIMIT,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.YGO_POSITION_CLASH,
                videoGameTwist = ClientVideoGameTwist.SPEED_DUEL_SKILL,
                startingScore = 4000L,
                scoreLabel = "LP",
                resourceLabel = "Summon",
                maxResourceCap = 1,
                twistActionLabel = "Activate Skill"
            )
        }
        if (probe.contains("EDOPRO") || probe.contains("YU-GI-OH") || probe.contains("YUGIOH") ||
            probe.contains("YGO") || probe.contains("MASTER DUEL") || probe.contains("DUELINGBOOK") ||
            probe.contains("TAG FORCE") || probe.contains("WORLD CHAMPIONSHIP")
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Yu-Gi-Oh! Master Rule 5",
                economy = ClientEconomyRule.YGO_SUMMON_LIMIT,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.YGO_POSITION_CLASH,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 8000L,
                scoreLabel = "LP",
                resourceLabel = "Normal Summon",
                maxResourceCap = 1,
                twistActionLabel = null
            )
        }

        // 9. Digimon TCG (Memory Gauge + Security Check)
        if (probe.contains("DIGIMON")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Digimon Memory Gauge",
                economy = ClientEconomyRule.DIGIMON_MEMORY_GAUGE,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.DIGIMON_SECURITY_CHECK,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 5L,
                scoreLabel = "Security",
                resourceLabel = "Memory",
                maxResourceCap = 10,
                twistActionLabel = "Digivolve (+Draw)"
            )
        }

        // 10. One Piece TCG (DON!! Deck + Leader Life)
        if (probe.contains("ONE PIECE") || probe.contains("ONE_PIECE")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "One Piece DON!!",
                economy = ClientEconomyRule.ONE_PIECE_DON,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.ONE_PIECE_POWER_LIFE,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 5L,
                scoreLabel = "Life",
                resourceLabel = "DON!!",
                maxResourceCap = 10,
                twistActionLabel = "Attach DON!! (+1000)"
            )
        }

        // 11. Cardfight!! Vanguard (Drive Trigger Check + 0..6 Damage)
        if (probe.contains("VANGUARD") || probe.contains("BUDDYFIGHT")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Vanguard Drive Check",
                economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.VANGUARD_DRIVE_TRIGGER,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 6L,
                scoreLabel = "Guard",
                resourceLabel = "Counterblast",
                maxResourceCap = 6,
                twistActionLabel = "Boost / Ride"
            )
        }

        // 12. Pokémon TCG Pocket vs Physical Pokémon TCG
        if (probe.contains("POCKET") && (probe.contains("POKEMON") || probe.contains("POKÉMON"))) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Pokémon TCG Pocket",
                economy = ClientEconomyRule.POCKET_AUTO_ENERGY,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.POKEMON_PRIZE_KO,
                videoGameTwist = ClientVideoGameTwist.POKEMON_POCKET_3PT,
                startingScore = 3L,
                scoreLabel = "Points Left",
                resourceLabel = "Energy Zone",
                maxResourceCap = 6,
                twistActionLabel = "Attach Energy / Evolve"
            )
        }
        if (probe.contains("POKEMON") || probe.contains("POKÉMON") || archUp == "ACTIVE-BENCH-PRIZES") {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Pokémon Prize KO",
                economy = ClientEconomyRule.POKEMON_ENERGY,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.POKEMON_PRIZE_KO,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 6L,
                scoreLabel = "Prizes Left",
                resourceLabel = "Energy",
                maxResourceCap = 6,
                twistActionLabel = "Attach Energy / Evolve"
            )
        }

        // 13. MTG / Card-Forge / Commander / MTGA Alchemy
        if (probe.contains("ALCHEMY") || probe.contains("MTG ARENA") || probe.contains("MTGA")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "MTGA Alchemy",
                economy = ClientEconomyRule.MTG_MANA_LANDS,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.MTG_ATTACK_BLOCK,
                videoGameTwist = ClientVideoGameTwist.MTGA_ALCHEMY_CONJURE,
                startingScore = 20L,
                scoreLabel = "Life",
                resourceLabel = "Mana",
                maxResourceCap = 10,
                twistActionLabel = "Conjure Card"
            )
        }
        if (probe.contains("FORGE") || probe.contains("MTG") || probe.contains("MAGIC:") ||
            probe.contains("COMMANDER") || probe.contains("EDH") || probe.contains("XMAGE") ||
            probe.contains("COCKATRICE") || probe.contains("LORCANA") || probe.contains("FLESH AND BLOOD") ||
            archUp == "BATTLEFIELD-STACK"
        ) {
            val isCommander = probe.contains("COMMANDER") || probe.contains("EDH")
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = if (isCommander) "MTG Commander" else "MTG Mana & Stack",
                economy = ClientEconomyRule.MTG_MANA_LANDS,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.MTG_ATTACK_BLOCK,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = if (isCommander) 40L else 20L,
                scoreLabel = "Life",
                resourceLabel = "Mana",
                maxResourceCap = 10,
                twistActionLabel = null
            )
        }

        // 14. Shadowverse (Evolve Points)
        if (probe.contains("SHADOWVERSE")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Shadowverse Evolve",
                economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.DIGITAL_DIRECT_TARGET,
                videoGameTwist = ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS,
                startingScore = 20L,
                scoreLabel = "Defense",
                resourceLabel = "Play Points",
                maxResourceCap = 10,
                twistActionLabel = "Evolve (+2/+2)"
            )
        }

        // 15. Legends of Runeterra (Spell Mana Bank up to 3)
        if (probe.contains("RUNETERRA") || idUp.contains("LOR_")) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "LoR Spell Mana Bank",
                economy = ClientEconomyRule.LOR_SPELL_MANA_BANK,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.MTG_ATTACK_BLOCK,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 20L,
                scoreLabel = "Nexus",
                resourceLabel = "Mana",
                maxResourceCap = 10,
                twistActionLabel = null
            )
        }

        // 16. Hearthstone & General Digital / Hybrid / Physical Fallback
        if (probe.contains("HEARTHSTONE") || probe.contains("ETERNAL") || probe.contains("FAERIA") ||
            probe.contains("KARDS") || probe.contains("ELDER SCROLLS") || probe.contains("WARPFORGE") ||
            blueprint?.category in setOf("ACTIVE_DIGITAL", "DEFUNCT_DIGITAL")
        ) {
            return ClientRuleManifest(
                clientId = clientId,
                clientName = clientName,
                familyLabel = "Digital Auto-Mana",
                economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
                boardMode = ClientBoardMode.STANDARD_ROWS,
                combat = ClientCombatRule.DIGITAL_DIRECT_TARGET,
                videoGameTwist = ClientVideoGameTwist.NONE,
                startingScore = 30L,
                scoreLabel = "Health",
                resourceLabel = "Mana",
                maxResourceCap = 10,
                twistActionLabel = null
            )
        }

        // Default clean multi-TCG standard profile
        return ClientRuleManifest(
            clientId = clientId,
            clientName = clientName,
            familyLabel = "Universal TCG Client",
            economy = ClientEconomyRule.DIGITAL_AUTO_MANA,
            boardMode = ClientBoardMode.STANDARD_ROWS,
            combat = ClientCombatRule.YGO_POSITION_CLASH,
            videoGameTwist = ClientVideoGameTwist.NONE,
            startingScore = 8000L,
            scoreLabel = "LP",
            resourceLabel = "Energy",
            maxResourceCap = 10,
            twistActionLabel = null
        )
    }
}
