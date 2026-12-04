package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.engine.ClientBoardMode
import com.example.engine.ClientCombatRule
import com.example.engine.ClientEconomyRule
import com.example.engine.ClientRuleManifest
import com.example.engine.ClientVideoGameTwist
import com.example.ui.theme.FoilFinishStyle
import kotlin.math.abs

/**
 * Six distinct visual and tactile TCG skin archetypes so the lobby, playmat, cards,
 * HUD terminology, and action controls adapt to whichever TCG client is active.
 */
enum class GameClientStyle(
    val label: String,
    val filterLabel: String,
    val styleBadgeLabel: String
) {
    CYBER_DUEL_DISK("Cyber Duel Disk", "Duel Disk", "DUEL ARENA"),
    PLANAR_TABLETOP("Planar Tabletop", "Planar Mana", "PLANAR TABLE"),
    HERO_TAVERN_BOARD("Hero Tavern Board", "Hero Battler", "HERO ARENA"),
    STADIUM_ENERGY_MAT("Stadium Energy Mat", "Anime Stadium", "STADIUM MAT"),
    TACTICAL_LANE_STAGE("Tactical Lane Stage", "Tactical & Grid", "TACTICAL GRID"),
    SPIRE_ROGUELIKE_STAGE("Spire Roguelike Stage", "Roguelike", "SPIRE DECK")
}

typealias TcgVisualArchetype = GameClientStyle

/**
 * Complete adaptive visual skin and game-terminology contract for a mounted TCG client.
 */
data class GameClientSkin(
    val style: GameClientStyle,
    val skinName: String,
    val styleBadgeLabel: String,
    @DrawableRes val coverArtRes: Int,
    val boardTopColor: Color,
    val boardMidColor: Color,
    val boardBottomColor: Color,
    val slotFillColor: Color,
    val slotBorderColor: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val cardFrameBaseColor: Color,
    val cardFrameAccentColor: Color,
    val cardBackBaseColor: Color,
    val cardBackEmblemColor: Color,
    val primaryActionLabel: String,
    val secondaryActionLabel: String,
    val lifeLabel: String,
    val graveyardLabel: String,
    val deckLabel: String,
    val resourceLabel: String,
    val foilStyle: FoilFinishStyle,
    val useMinionTokensOnField: Boolean = false
)

/**
 * Resolves the appropriate [GameClientSkin] by inspecting the active game's
 * [clientId], [variantId], [displayName], and optional [ClientRuleManifest].
 */
fun resolveGameClientSkin(
    clientId: String,
    variantId: String = "",
    displayName: String = "",
    manifest: ClientRuleManifest? = null
): GameClientSkin = GameClientSkinResolver.resolve(
    clientId = clientId,
    variantId = variantId,
    displayName = displayName,
    manifest = manifest
)

object GameClientSkinResolver {

    fun resolve(
        clientId: String,
        variantId: String = "",
        displayName: String = "",
        manifest: ClientRuleManifest? = null
    ): GameClientSkin {
        val style = detectStyle(
            clientId = clientId,
            variantId = variantId,
            displayName = displayName,
            manifest = manifest
        )
        val baseSkin = skinForStyle(style, manifest)
        val variedCover = resolveCoverArtRes(style, clientId, displayName)
        return baseSkin.copy(coverArtRes = variedCover)
    }

    @DrawableRes
    private fun resolveCoverArtRes(
        style: GameClientStyle,
        clientId: String,
        displayName: String
    ): Int {
        val probe = "$clientId $displayName".uppercase()
        if (probe.contains("ULTIMATE_TCG") || probe.contains("UNIQUE TCG")) {
            return R.drawable.img_hero_nexus
        }
        return when (style) {
            GameClientStyle.CYBER_DUEL_DISK -> if (abs(probe.hashCode()) % 2 == 0) R.drawable.img_hero_nexus else R.drawable.img_card_mecha
            GameClientStyle.PLANAR_TABLETOP -> if (abs(probe.hashCode()) % 2 == 0) R.drawable.img_card_arcane else R.drawable.img_card_void
            GameClientStyle.HERO_TAVERN_BOARD -> if (abs(probe.hashCode()) % 2 == 0) R.drawable.img_card_arcane else R.drawable.img_hero_nexus
            GameClientStyle.STADIUM_ENERGY_MAT -> if (abs(probe.hashCode()) % 2 == 0) R.drawable.img_card_mecha else R.drawable.img_hero_nexus
            GameClientStyle.TACTICAL_LANE_STAGE -> if (abs(probe.hashCode()) % 2 == 0) R.drawable.img_card_mecha else R.drawable.img_card_void
            GameClientStyle.SPIRE_ROGUELIKE_STAGE -> R.drawable.img_card_void
        }
    }

    fun detectStyle(
        clientId: String,
        variantId: String = "",
        displayName: String = "",
        manifest: ClientRuleManifest? = null
    ): GameClientStyle {
        val probe = listOf(
            clientId,
            variantId,
            displayName,
            manifest?.clientId.orEmpty(),
            manifest?.clientName.orEmpty(),
            manifest?.familyLabel.orEmpty()
        ).joinToString(" ").uppercase()

        // 1. Spire / Roguelike Deckbuilder Stage
        if (manifest?.boardMode == ClientBoardMode.ROGUELIKE_INTENT_STAGE ||
            manifest?.economy == ClientEconomyRule.ROGUELIKE_ENERGY_CYCLE ||
            manifest?.combat == ClientCombatRule.ROGUELIKE_BLOCK_INTENT ||
            manifest?.videoGameTwist == ClientVideoGameTwist.SLAY_SPIRE_INTENTS ||
            probe.contains("SLAY THE SPIRE") ||
            probe.contains("SLAY_THE_SPIRE") ||
            probe.contains("MONSTER TRAIN") ||
            probe.contains("MONSTER_TRAIN") ||
            probe.contains("BALATRO") ||
            probe.contains("ROGUELIKE")
        ) {
            return GameClientStyle.SPIRE_ROGUELIKE_STAGE
        }

        // 2. Tactical / Lane / Grid / Scales Stage
        if (manifest?.boardMode == ClientBoardMode.TRIPLE_TRIAD_3X3 ||
            manifest?.boardMode == ClientBoardMode.TACTICAL_TERRAIN_5X5 ||
            manifest?.boardMode == ClientBoardMode.THREE_LOCATIONS_LANE ||
            manifest?.boardMode == ClientBoardMode.FOUR_LANE_SCALES ||
            manifest?.boardMode == ClientBoardMode.GWENT_THREE_ROWS ||
            manifest?.combat == ClientCombatRule.TRIPLE_TRIAD_EDGE_FLIP ||
            manifest?.combat == ClientCombatRule.TACTICAL_GRID_MOVE_CLASH ||
            manifest?.combat == ClientCombatRule.LANE_POWER_TALLY ||
            manifest?.combat == ClientCombatRule.INSCRYPTION_LANE_SCALES ||
            manifest?.combat == ClientCombatRule.GWENT_ROUND_PASS ||
            probe.contains("TRIPLE TRIAD") ||
            probe.contains("TRIPLE_TRIAD") ||
            probe.contains("TETRA MASTER") ||
            probe.contains("QUEEN'S BLOOD") ||
            probe.contains("DUELYST") ||
            probe.contains("DUELISTS OF THE ROSES") ||
            probe.contains("MARVEL SNAP") ||
            probe.contains("MARVEL_SNAP") ||
            probe.contains("GWENT") ||
            probe.contains("INSCRYPTION")
        ) {
            return GameClientStyle.TACTICAL_LANE_STAGE
        }

        // 3. Hero Tavern Board (Hearthstone, Shadowverse, Runeterra, KARDS)
        if (manifest?.economy == ClientEconomyRule.LOR_SPELL_MANA_BANK ||
            manifest?.videoGameTwist == ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS ||
            probe.contains("HEARTHSTONE") ||
            probe.contains("SHADOWVERSE") ||
            probe.contains("LEGENDS OF RUNETERRA") ||
            probe.contains("RUNETERRA") ||
            probe.contains("LOR_") ||
            probe.contains("KARDS") ||
            (manifest?.combat == ClientCombatRule.DIGITAL_DIRECT_TARGET &&
                !probe.contains("YGO") &&
                !probe.contains("YU-GI-OH") &&
                !probe.contains("NEXUS") &&
                !probe.contains("ULTIMATE"))
        ) {
            return GameClientStyle.HERO_TAVERN_BOARD
        }

        // 4. Stadium Energy Mat (Pokemon, One Piece, Digimon, Vanguard, Lorcana, Dragon Ball, Star Wars Unlimited)
        if (manifest?.economy == ClientEconomyRule.POKEMON_ENERGY ||
            manifest?.economy == ClientEconomyRule.POCKET_AUTO_ENERGY ||
            manifest?.economy == ClientEconomyRule.DIGIMON_MEMORY_GAUGE ||
            manifest?.economy == ClientEconomyRule.ONE_PIECE_DON ||
            manifest?.combat == ClientCombatRule.POKEMON_PRIZE_KO ||
            manifest?.combat == ClientCombatRule.VANGUARD_DRIVE_TRIGGER ||
            manifest?.combat == ClientCombatRule.DIGIMON_SECURITY_CHECK ||
            manifest?.combat == ClientCombatRule.ONE_PIECE_POWER_LIFE ||
            probe.contains("POKEMON") ||
            probe.contains("POKÉMON") ||
            probe.contains("ONE PIECE") ||
            probe.contains("ONE_PIECE") ||
            probe.contains("DIGIMON") ||
            probe.contains("VANGUARD") ||
            probe.contains("LORCANA") ||
            probe.contains("DRAGON BALL") ||
            probe.contains("DRAGON_BALL") ||
            probe.contains("STAR WARS") ||
            probe.contains("STAR_WARS") ||
            probe.contains("UNLIMITED") ||
            probe.contains("WEISS") ||
            probe.contains("UNION ARENA")
        ) {
            return GameClientStyle.STADIUM_ENERGY_MAT
        }

        // 5. Planar Tabletop (MTG, Commander, Flesh & Blood, Sorcery, Force of Will)
        if (manifest?.economy == ClientEconomyRule.MTG_MANA_LANDS ||
            manifest?.combat == ClientCombatRule.MTG_ATTACK_BLOCK ||
            manifest?.videoGameTwist == ClientVideoGameTwist.MTGA_ALCHEMY_CONJURE ||
            probe.contains("MTG") ||
            probe.contains("MAGIC") ||
            probe.contains("COMMANDER") ||
            probe.contains("EDH") ||
            probe.contains("FORGE") ||
            probe.contains("FLESH & BLOOD") ||
            probe.contains("FLESH AND BLOOD") ||
            probe.contains("FLESH_AND_BLOOD") ||
            probe.contains("SORCERY") ||
            probe.contains("FORCE OF WILL") ||
            probe.contains("FORCE_OF_WILL")
        ) {
            return GameClientStyle.PLANAR_TABLETOP
        }

        // 6. Cyber Duel Disk (Yu-Gi-Oh!, Master Duel, Duel Links, Rush Duel, Nexus Unique, Default)
        return GameClientStyle.CYBER_DUEL_DISK
    }

    fun skinForStyle(
        style: GameClientStyle,
        manifest: ClientRuleManifest? = null
    ): GameClientSkin = when (style) {
        GameClientStyle.CYBER_DUEL_DISK -> GameClientSkin(
            style = GameClientStyle.CYBER_DUEL_DISK,
            skinName = "Solid Vision Cyber Duel Disk",
            styleBadgeLabel = GameClientStyle.CYBER_DUEL_DISK.styleBadgeLabel,
            coverArtRes = R.drawable.img_hero_nexus,
            boardTopColor = Color(0xFF040915),
            boardMidColor = Color(0xFF0A162C),
            boardBottomColor = Color(0xFF060E1F),
            slotFillColor = Color(0xFF0E1D38),
            slotBorderColor = Color(0xFF00E5FF),
            primaryAccent = Color(0xFF00E5FF),
            secondaryAccent = Color(0xFFFFD54F),
            cardFrameBaseColor = Color(0xFF141E30),
            cardFrameAccentColor = Color(0xFFFFD54F),
            cardBackBaseColor = Color(0xFF1A1128),
            cardBackEmblemColor = Color(0xFFFFD54F),
            primaryActionLabel = "Summon ATK",
            secondaryActionLabel = "Set S/T",
            lifeLabel = manifest?.scoreLabel?.takeIf { it.isNotBlank() } ?: "LP",
            graveyardLabel = "GY",
            deckLabel = "DECK",
            resourceLabel = manifest?.resourceLabel?.takeIf { it.isNotBlank() } ?: "Summon / Pulse",
            foilStyle = FoilFinishStyle.ROYAL_FINISH,
            useMinionTokensOnField = false
        )

        GameClientStyle.PLANAR_TABLETOP -> GameClientSkin(
            style = GameClientStyle.PLANAR_TABLETOP,
            skinName = "Planar Wood & Stone Tabletop",
            styleBadgeLabel = GameClientStyle.PLANAR_TABLETOP.styleBadgeLabel,
            coverArtRes = R.drawable.img_card_arcane,
            boardTopColor = Color(0xFF1B140E),
            boardMidColor = Color(0xFF2B2017),
            boardBottomColor = Color(0xFF16100B),
            slotFillColor = Color(0xFF2F241B),
            slotBorderColor = Color(0xFFD4A75A),
            primaryAccent = Color(0xFFD4A75A),
            secondaryAccent = Color(0xFFEBD9B7),
            cardFrameBaseColor = Color(0xFFE7D8B9),
            cardFrameAccentColor = Color(0xFF8A6534),
            cardBackBaseColor = Color(0xFF2D1E13),
            cardBackEmblemColor = Color(0xFFD4A75A),
            primaryActionLabel = "Cast",
            secondaryActionLabel = "Play Land",
            lifeLabel = "LIFE",
            graveyardLabel = "GRAVEYARD",
            deckLabel = "LIBRARY",
            resourceLabel = manifest?.resourceLabel?.takeIf { it.isNotBlank() } ?: "Mana",
            foilStyle = FoilFinishStyle.PRISMATIC,
            useMinionTokensOnField = false
        )

        GameClientStyle.HERO_TAVERN_BOARD -> GameClientSkin(
            style = GameClientStyle.HERO_TAVERN_BOARD,
            skinName = "Hero Tavern Battler Board",
            styleBadgeLabel = GameClientStyle.HERO_TAVERN_BOARD.styleBadgeLabel,
            coverArtRes = R.drawable.img_card_arcane,
            boardTopColor = Color(0xFF24170E),
            boardMidColor = Color(0xFF3E2918),
            boardBottomColor = Color(0xFF21150D),
            slotFillColor = Color(0xFF362518),
            slotBorderColor = Color(0xFF3A9BFF),
            primaryAccent = Color(0xFF3A9BFF),
            secondaryAccent = Color(0xFFFFCA45),
            cardFrameBaseColor = Color(0xFF2B2118),
            cardFrameAccentColor = Color(0xFF3A9BFF),
            cardBackBaseColor = Color(0xFF1A2942),
            cardBackEmblemColor = Color(0xFF3A9BFF),
            primaryActionLabel = "Play Minion",
            secondaryActionLabel = "Secret",
            lifeLabel = "HP",
            graveyardLabel = "DISCARD",
            deckLabel = "DECK",
            resourceLabel = manifest?.resourceLabel?.takeIf { it.isNotBlank() } ?: "Mana Crystals",
            foilStyle = FoilFinishStyle.STARLIGHT,
            useMinionTokensOnField = true
        )

        GameClientStyle.STADIUM_ENERGY_MAT -> GameClientSkin(
            style = GameClientStyle.STADIUM_ENERGY_MAT,
            skinName = "Tournament Stadium Energy Mat",
            styleBadgeLabel = GameClientStyle.STADIUM_ENERGY_MAT.styleBadgeLabel,
            coverArtRes = R.drawable.img_card_mecha,
            boardTopColor = Color(0xFF071B2E),
            boardMidColor = Color(0xFF0F3152),
            boardBottomColor = Color(0xFF082038),
            slotFillColor = Color(0xFF123B61),
            slotBorderColor = Color(0xFF2EE6FF),
            primaryAccent = Color(0xFFFFD53D),
            secondaryAccent = Color(0xFF2EE6FF),
            cardFrameBaseColor = Color(0xFF122845),
            cardFrameAccentColor = Color(0xFFFFD53D),
            cardBackBaseColor = Color(0xFF0D234A),
            cardBackEmblemColor = Color(0xFFFFD53D),
            primaryActionLabel = "Active / Play",
            secondaryActionLabel = "Bench",
            lifeLabel = manifest?.scoreLabel?.takeIf { it.isNotBlank() } ?: "PRIZE",
            graveyardLabel = "TRASH",
            deckLabel = "DECK",
            resourceLabel = manifest?.resourceLabel?.takeIf { it.isNotBlank() } ?: "Energy / DON",
            foilStyle = FoilFinishStyle.PRISMATIC,
            useMinionTokensOnField = false
        )

        GameClientStyle.TACTICAL_LANE_STAGE -> GameClientSkin(
            style = GameClientStyle.TACTICAL_LANE_STAGE,
            skinName = "Tactical Lane & Grid Stage",
            styleBadgeLabel = GameClientStyle.TACTICAL_LANE_STAGE.styleBadgeLabel,
            coverArtRes = R.drawable.img_card_mecha,
            boardTopColor = Color(0xFF0C141E),
            boardMidColor = Color(0xFF162432),
            boardBottomColor = Color(0xFF0A111A),
            slotFillColor = Color(0xFF1B2E3E),
            slotBorderColor = Color(0xFF2EF2A5),
            primaryAccent = Color(0xFF2EF2A5),
            secondaryAccent = Color(0xFFFFB74D),
            cardFrameBaseColor = Color(0xFF14212E),
            cardFrameAccentColor = Color(0xFF2EF2A5),
            cardBackBaseColor = Color(0xFF111D29),
            cardBackEmblemColor = Color(0xFF2EF2A5),
            primaryActionLabel = "Deploy",
            secondaryActionLabel = "Shift Lane",
            lifeLabel = manifest?.scoreLabel?.takeIf { it.isNotBlank() } ?: "SCORE",
            graveyardLabel = "OUT",
            deckLabel = "RESERVE",
            resourceLabel = manifest?.resourceLabel?.takeIf { it.isNotBlank() } ?: "Command",
            foilStyle = FoilFinishStyle.MANGA_RARE,
            useMinionTokensOnField = false
        )

        GameClientStyle.SPIRE_ROGUELIKE_STAGE -> GameClientSkin(
            style = GameClientStyle.SPIRE_ROGUELIKE_STAGE,
            skinName = "Spire Deckbuilder Stage",
            styleBadgeLabel = GameClientStyle.SPIRE_ROGUELIKE_STAGE.styleBadgeLabel,
            coverArtRes = R.drawable.img_card_void,
            boardTopColor = Color(0xFF120C16),
            boardMidColor = Color(0xFF22152A),
            boardBottomColor = Color(0xFF100A14),
            slotFillColor = Color(0xFF2B1A34),
            slotBorderColor = Color(0xFFFF5C77),
            primaryAccent = Color(0xFFFF5C77),
            secondaryAccent = Color(0xFF5EEAD4),
            cardFrameBaseColor = Color(0xFF1D1324),
            cardFrameAccentColor = Color(0xFFFF5C77),
            cardBackBaseColor = Color(0xFF1B0F22),
            cardBackEmblemColor = Color(0xFF5EEAD4),
            primaryActionLabel = "Play Card",
            secondaryActionLabel = "Gain Block",
            lifeLabel = "HP",
            graveyardLabel = "DISCARD",
            deckLabel = "DRAW",
            resourceLabel = manifest?.resourceLabel?.takeIf { it.isNotBlank() } ?: "Energy",
            foilStyle = FoilFinishStyle.STARLIGHT,
            useMinionTokensOnField = false
        )
    }
}
