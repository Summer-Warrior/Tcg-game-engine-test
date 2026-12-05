package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BigInt21Engine
import com.example.data.CardOrigin
import com.example.data.CardTemplate
import com.example.ui.theme.CardOriginBadge
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.foilShimmerOverlay
import kotlin.math.abs

/**
 * Resolves a real bundled drawable resource for any [CardTemplate] so no card is ever blank.
 * Preserves [CardTemplate.artResId] when present; otherwise maps deterministically by card name/type.
 */
@DrawableRes
fun resolveCardArtResId(card: CardTemplate): Int {
    val explicit = card.artResId
    if (explicit != null && explicit != 0) {
        return explicit
    }
    val probe = "${card.name} ${card.cardType} ${card.baseVariantId}".lowercase()
    return when {
        probe.contains("dragon") ||
            probe.contains("arcane") ||
            probe.contains("wizard") ||
            probe.contains("mage") ||
            probe.contains("spell") ||
            probe.contains("magic") ||
            probe.contains("angel") ||
            probe.contains("phoenix") ||
            probe.contains("flame") ||
            probe.contains("fire") ||
            probe.contains("myth") ||
            probe.contains("elemental") ||
            probe.contains("sorcer") ||
            probe.contains("mana") -> R.drawable.img_card_arcane

        probe.contains("mecha") ||
            probe.contains("cyber") ||
            probe.contains("machine") ||
            probe.contains("tech") ||
            probe.contains("gear") ||
            probe.contains("bot") ||
            probe.contains("droid") ||
            probe.contains("knight") ||
            probe.contains("warrior") ||
            probe.contains("golem") ||
            probe.contains("armor") ||
            probe.contains("blade") ||
            probe.contains("pilot") ||
            probe.contains("soldier") ||
            probe.contains("tank") ||
            probe.contains("vanguard") -> R.drawable.img_card_mecha

        probe.contains("void") ||
            probe.contains("shadow") ||
            probe.contains("dark") ||
            probe.contains("demon") ||
            probe.contains("fiend") ||
            probe.contains("trap") ||
            probe.contains("abyss") ||
            probe.contains("chaos") ||
            probe.contains("omni") ||
            probe.contains("rift") ||
            probe.contains("curse") ||
            probe.contains("phantom") ||
            probe.contains("necro") ||
            probe.contains("eldritch") -> R.drawable.img_card_void

        else -> {
            val pool = intArrayOf(
                R.drawable.img_card_arcane,
                R.drawable.img_card_mecha,
                R.drawable.img_card_void
            )
            pool[abs(card.name.hashCode() + card.cardType.hashCode()) % pool.size]
        }
    }
}

/**
 * Reusable, style-adaptive TCG card composable with real artwork, foil shimmer,
 * glowing interaction states, animated 90-degree Defense/Tapped posture rotation,
 * and distinct card frames matching the active [GameClientSkin].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TcgGameCard(
    card: CardTemplate,
    skin: GameClientSkin,
    modifier: Modifier = Modifier,
    isOnField: Boolean = false,
    isSelected: Boolean = false,
    isPlayable: Boolean = false,
    isTargetable: Boolean = false,
    isDefenseOrTapped: Boolean = false,
    hasAttacked: Boolean = false,
    isFoil: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val artRes = resolveCardArtResId(card)
    val rotationDeg by animateFloatAsState(
        targetValue = if (isDefenseOrTapped) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tcg_card_posture_rotation"
    )
    val postureScale by animateFloatAsState(
        targetValue = if (isDefenseOrTapped) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tcg_card_posture_scale"
    )

    val glowColor: Color? = when {
        isSelected -> RadiantGold
        isTargetable -> CrimsonAlert
        isPlayable -> ElectricCyan
        else -> null
    }

    val isHeroMinionToken = isOnField && skin.useMinionTokensOnField
    val cardAspectRatio = if (isHeroMinionToken) 0.82f else 0.71f
    val outerShape = if (isHeroMinionToken) {
        RoundedCornerShape(percent = 44)
    } else {
        RoundedCornerShape(10.dp)
    }

    val borderColor = glowColor ?: skin.cardFrameAccentColor.copy(alpha = 0.78f)
    val borderWidth = if (glowColor != null) 2.5.dp else 1.4.dp

    val interactiveModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = { onLongClick?.invoke() }
        )
    } else {
        Modifier
    }

    val cardContent: @Composable (Modifier) -> Unit = { fittedModifier ->
        Box(
            modifier = fittedModifier
                .testTag("tcg_game_card_${card.id}")
                .graphicsLayer {
                    rotationZ = rotationDeg
                    scaleX = postureScale
                    scaleY = postureScale
                    alpha = if (hasAttacked) 0.76f else 1f
                }
                .drawBehind {
                    if (glowColor != null) {
                        val spread = 4.dp.toPx()
                        val radius = if (isHeroMinionToken) size.width * 0.44f else 12.dp.toPx()
                        drawRoundRect(
                            color = glowColor.copy(alpha = 0.34f),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                    }
                }
                .clip(outerShape)
                .border(width = borderWidth, color = borderColor, shape = outerShape)
                .then(interactiveModifier)
        ) {
            if (isOnField) {
                if (isHeroMinionToken) {
                    HeroMinionTokenFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )
                } else {
                    BattlefieldArtFirstCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )
                }
            } else {
                when (skin.style) {
                    GameClientStyle.CYBER_DUEL_DISK -> DuelDiskCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )

                    GameClientStyle.PLANAR_TABLETOP -> PlanarTabletopCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )

                    GameClientStyle.HERO_TAVERN_BOARD -> HeroHandCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )

                    GameClientStyle.STADIUM_ENERGY_MAT -> StadiumFullArtCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )

                    GameClientStyle.TACTICAL_LANE_STAGE -> TacticalLaneCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )

                    GameClientStyle.SPIRE_ROGUELIKE_STAGE -> SpireRoguelikeCardFrame(
                        card = card,
                        artRes = artRes,
                        isFoil = isFoil,
                        skin = skin
                    )
                }
            }

            if (isDefenseOrTapped) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                        .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (skin.style == GameClientStyle.CYBER_DUEL_DISK) "DEF" else "TAP",
                        color = RadiantGold,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (isOnField) {
        BoxWithConstraints(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            val fitModifier = if (constraints.hasBoundedWidth && constraints.hasBoundedHeight && maxHeight > 0.dp) {
                val containerRatio = maxWidth / maxHeight
                if (containerRatio <= cardAspectRatio) {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(cardAspectRatio, matchHeightConstraintsFirst = false)
                } else {
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(cardAspectRatio, matchHeightConstraintsFirst = true)
                }
            } else {
                Modifier.aspectRatio(cardAspectRatio)
            }
            cardContent(fitModifier)
        }
    } else {
        cardContent(modifier.aspectRatio(cardAspectRatio))
    }
}

/**
 * Clipped card artwork renderer that zooms [R.drawable.img_card_arcane] by 1.28x
 * so its baked-in outer border text is cropped out cleanly.
 */
@Composable
private fun CardArtworkImage(
    @DrawableRes artRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val zoomMod = if (artRes == R.drawable.img_card_arcane) {
        Modifier.graphicsLayer {
            scaleX = 1.28f
            scaleY = 1.28f
        }
    } else {
        Modifier
    }
    Box(modifier = modifier.clipToBounds()) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(zoomMod)
        )
    }
}

/**
 * Art-First Battlefield Mode (Master Duel / MTG Arena style):
 * Full-bleed artwork filling ~80%+ of the card, subtle top name ribbon,
 * and ONE oversized high-contrast bottom stat pill (11.sp bold monospace).
 */
@Composable
private fun BattlefieldArtFirstCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    val statText = when (skin.style) {
        GameClientStyle.STADIUM_ENERGY_MAT -> "PWR ${formatBattlefieldStat(card.attack)}"
        else -> "${formatBattlefieldStat(card.attack)}/${formatBattlefieldStat(card.defense)}"
    }
    val (pillBg, pillTextColor, pillBorder) = when (skin.style) {
        GameClientStyle.PLANAR_TABLETOP -> Triple(
            Brush.horizontalGradient(listOf(Color(0xFFF3E4C5), Color(0xFFD2AF75))),
            Color(0xFF1F140A),
            Color(0xFF6B4B1E)
        )
        GameClientStyle.STADIUM_ENERGY_MAT -> Triple(
            Brush.horizontalGradient(listOf(Color(0xFFFFD53D), Color(0xFFFFA726))),
            Color(0xFF0A101C),
            Color.White
        )
        GameClientStyle.TACTICAL_LANE_STAGE -> Triple(
            Brush.horizontalGradient(listOf(Color(0xFF0C1F2B), Color(0xFF123244))),
            skin.primaryAccent,
            skin.primaryAccent
        )
        GameClientStyle.SPIRE_ROGUELIKE_STAGE -> Triple(
            Brush.horizontalGradient(listOf(Color(0xFF2B1022), Color(0xFF160B1D))),
            Color(0xFFFFD6DF),
            skin.primaryAccent
        )
        else -> Triple(
            Brush.horizontalGradient(listOf(Color(0xFF0B1526), Color(0xFF182A46))),
            Color(0xFFFFE57F),
            skin.primaryAccent
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed artwork (~80%+ visual focus)
        CardArtworkImage(
            artRes = artRes,
            contentDescription = "${card.name} battlefield artwork",
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.24f)
                    else Modifier
                )
        )

        // Subtle dark top/bottom scrims for contrast without hiding artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.68f),
                            0.22f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.84f)
                        )
                    )
                )
        )

        // Subtle Top Name Ribbon
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.60f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = card.name,
                color = Color.White,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // Single Oversized High-Contrast Bottom Stat Pill (11.sp bold monospace)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 3.dp)
                .background(pillBg, RoundedCornerShape(6.dp))
                .border(1.1.dp, pillBorder.copy(alpha = 0.9f), RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = statText,
                color = pillTextColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

private fun formatBattlefieldStat(value: Int): String = when {
    value >= 10000 -> "${value / 1000}K"
    else -> value.toString()
}

@Composable
private fun DuelDiskCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    val typeUpper = card.cardType.uppercase()
    val (frameTop, frameBottom, badgeAccent) = when {
        typeUpper.contains("TRAP") -> Triple(Color(0xFF7A1D56), Color(0xFF3A0D2B), Color(0xFFFF6EC7))
        typeUpper.contains("SPELL") || typeUpper.contains("MAGIC") -> Triple(Color(0xFF106A63), Color(0xFF073432), Color(0xFF2EF2D1))
        typeUpper.contains("FUSION") || typeUpper.contains("XYZ") || typeUpper.contains("SYNCHRO") || typeUpper.contains("OMNI") ->
            Triple(Color(0xFF4D297A), Color(0xFF1C1036), RadiantGold)
        else -> Triple(Color(0xFF9E642A), Color(0xFF4A2B11), RadiantGold)
    }
    val starCount = card.cost.coerceIn(1, 8)
    val starsLabel = "★".repeat(starCount.coerceAtMost(5)) + if (starCount > 5) "+" else ""

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(frameTop, frameBottom)))
            .then(
                if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.24f)
                else Modifier
            )
            .padding(4.dp)
    ) {
        val compact = maxWidth < 92.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Name Plate
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                    .border(0.75.dp, badgeAccent.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = card.name,
                    color = Color.White,
                    fontSize = if (compact) 7.5.sp else 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Star Level Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF281308).copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = if (compact) "★$starCount" else "$starsLabel $starCount",
                        color = RadiantGold,
                        fontSize = if (compact) 6.5.sp else 7.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }

            // Artwork Window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .border(1.2.dp, Color(0xFFB6C6D8), RoundedCornerShape(3.dp))
            ) {
                CardArtworkImage(
                    artRes = artRes,
                    contentDescription = "${card.name} artwork",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(topEnd = 4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = card.cardType.uppercase(),
                        color = badgeAccent,
                        fontSize = if (compact) 6.sp else 7.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Metallic ATK / DEF Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF1A2230), Color(0xFF2E3B4E), Color(0xFF1A2230))
                        ),
                        RoundedCornerShape(3.dp)
                    )
                    .border(0.8.dp, RadiantGold.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ATK ${formatCardStat(card.attack)}",
                    color = Color(0xFFFFE082),
                    fontSize = if (compact) 6.5.sp else 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "DEF ${formatCardStat(card.defense)}",
                    color = Color(0xFF90CAF9),
                    fontSize = if (compact) 6.5.sp else 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PlanarTabletopCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    val parchmentLight = Color(0xFFEDE0C8)
    val parchmentDark = Color(0xFFCBB48C)
    val inkDark = Color(0xFF24190F)
    val brassTrim = Color(0xFF7D5A2A)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14100C))
            .padding(3.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Brush.verticalGradient(listOf(parchmentLight, parchmentDark)))
            .then(
                if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.2f)
                else Modifier
            )
            .padding(4.dp)
    ) {
        val compact = maxWidth < 92.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Parchment Title + Mana Pip Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF6ECDA), RoundedCornerShape(4.dp))
                    .border(0.8.dp, brassTrim, RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = card.name,
                    color = inkDark,
                    fontSize = if (compact) 7.5.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .size(if (compact) 13.dp else 16.dp)
                        .background(Color(0xFF3E352B), CircleShape)
                        .border(0.8.dp, Color(0xFFD4A75A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${card.cost}",
                        color = Color(0xFFF9EED8),
                        fontSize = if (compact) 7.sp else 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Beveled Fantasy Art Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .border(1.4.dp, brassTrim, RoundedCornerShape(3.dp))
            ) {
                CardArtworkImage(
                    artRes = artRes,
                    contentDescription = "${card.name} artwork",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Type Line Ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF2E5CC), RoundedCornerShape(3.dp))
                    .border(0.7.dp, brassTrim.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = card.cardType,
                    color = inkDark,
                    fontSize = if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Bottom Ability Snippet + Bottom-Right P/T Plaque
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compact) 16.dp else 22.dp)
            ) {
                if (!compact && card.abilityText.isNotBlank()) {
                    Text(
                        text = card.abilityText,
                        color = inkDark.copy(alpha = 0.85f),
                        fontSize = 6.5.sp,
                        lineHeight = 8.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(end = 36.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFF5E6C8), Color(0xFFCDA76D))),
                            RoundedCornerShape(4.dp)
                        )
                        .border(1.dp, Color(0xFF5A3C19), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        text = "${formatCardStat(card.attack)}/${formatCardStat(card.defense)}",
                        color = inkDark,
                        fontSize = if (compact) 7.sp else 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroHandCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF473628), Color(0xFF231912)))
            )
            .then(
                if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.24f)
                else Modifier
            )
            .padding(4.dp)
    ) {
        val compact = maxWidth < 92.dp
        val orbSize = if (compact) 18.dp else 23.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Arched Artwork Window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 4.dp, start = 2.dp, end = 2.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                    .border(
                        1.4.dp,
                        Color(0xFFD7A84A),
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                    )
            ) {
                CardArtworkImage(
                    artRes = artRes,
                    contentDescription = "${card.name} artwork",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Name Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1B120C), RoundedCornerShape(4.dp))
                    .border(0.8.dp, Color(0xFFD7A84A), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = card.name,
                    color = Color(0xFFFFF4DC),
                    fontSize = if (compact) 7.sp else 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
        }

        // Top-Left Sapphire Mana Gem
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(orbSize)
                .background(
                    Brush.radialGradient(listOf(Color(0xFF6CC4FF), Color(0xFF0E53B5))),
                    CircleShape
                )
                .border(1.4.dp, Color(0xFFD8F0FF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${card.cost}",
                color = Color.White,
                fontSize = if (compact) 8.5.sp else 10.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Bottom-Left Golden ATK Orb
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(orbSize)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFFE57F), Color(0xFFB5720C))),
                    CircleShape
                )
                .border(1.3.dp, Color(0xFFFFF3C4), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatCompactOrbStat(card.attack),
                color = Color(0xFF1F1203),
                fontSize = if (compact) 7.sp else 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }

        // Bottom-Right Crimson HP Orb
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(orbSize)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFF6B7D), Color(0xFFA61224))),
                    CircleShape
                )
                .border(1.3.dp, Color(0xFFFFD6DC), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatCompactOrbStat(card.defense),
                color = Color.White,
                fontSize = if (compact) 7.sp else 8.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroMinionTokenFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF281C12))
            .then(
                if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.2f)
                else Modifier
            )
    ) {
        val compact = maxWidth < 80.dp
        val orbSize = if (compact) 23.dp else 28.dp

        CardArtworkImage(
            artRes = artRes,
            contentDescription = "${card.name} minion token",
            modifier = Modifier.fillMaxSize()
        )

        // Subtle metallic vignette and top name ribbon
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.55f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        Text(
            text = card.name,
            color = Color(0xFFFFF4D6),
            fontSize = 7.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp, start = 8.dp, end = 8.dp)
                .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        )

        // Bottom-Left Golden ATK Orb (11.sp bold monospace)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(2.dp)
                .size(orbSize)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFFE57F), Color(0xFFB5720C))),
                    CircleShape
                )
                .border(1.4.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatCompactOrbStat(card.attack),
                color = Color(0xFF1F1203),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }

        // Bottom-Right Crimson HP Orb (11.sp bold monospace)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp)
                .size(orbSize)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFF6B7D), Color(0xFFA61224))),
                    CircleShape
                )
                .border(1.4.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatCompactOrbStat(card.defense),
                color = Color.White,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StadiumFullArtCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < 92.dp

        // Full-art glossy card image
        CardArtworkImage(
            artRes = artRes,
            contentDescription = "${card.name} full artwork",
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.30f)
                    else Modifier
                )
        )

        // Crisp top & bottom gradient scrims for tournament readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.65f),
                            0.28f to Color.Transparent,
                            0.64f to Color.Transparent,
                            1.0f to Color(0xFF06162B).copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // Top-Right Bold PWR Pill
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFFFFD53D), Color(0xFFFF9800))),
                    RoundedCornerShape(10.dp)
                )
                .border(1.dp, Color.White, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 1.5.dp)
        ) {
            Text(
                text = "PWR ${formatCardStat(card.attack)}",
                color = Color(0xFF111827),
                fontSize = if (compact) 6.5.sp else 8.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }

        // Bottom Name + Energy Cost / Shield Strip
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = card.name,
                color = Color.White,
                fontSize = if (compact) 7.5.sp else 9.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B2545).copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                    .border(0.8.dp, skin.secondaryAccent.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COST ${card.cost}",
                    color = skin.primaryAccent,
                    fontSize = if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "SHD ${formatCardStat(card.defense)}",
                    color = skin.secondaryAccent,
                    fontSize = if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TacticalLaneCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF162736), Color(0xFF0B141E)))
            )
            .then(
                if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.22f)
                else Modifier
            )
            .padding(4.dp)
    ) {
        val compact = maxWidth < 92.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(skin.primaryAccent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "${card.cost}",
                        color = Color(0xFF08141C),
                        fontSize = if (compact) 7.sp else 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Box(
                    modifier = Modifier
                        .background(skin.secondaryAccent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = formatCardStat(card.attack),
                        color = Color(0xFF1A1104),
                        fontSize = if (compact) 7.sp else 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, skin.primaryAccent.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            ) {
                CardArtworkImage(
                    artRes = artRes,
                    contentDescription = "${card.name} tactical artwork",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.52f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = card.name,
                    color = Color.White,
                    fontSize = if (compact) 7.sp else 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "GRD ${formatCardStat(card.defense)}",
                    color = skin.primaryAccent,
                    fontSize = if (compact) 6.sp else 7.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SpireRoguelikeCardFrame(
    card: CardTemplate,
    @DrawableRes artRes: Int,
    isFoil: Boolean,
    skin: GameClientSkin
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF2D173A), Color(0xFF140B1A)))
            )
            .then(
                if (isFoil) Modifier.foilShimmerOverlay(style = skin.foilStyle, intensity = 0.25f)
                else Modifier
            )
            .padding(4.dp)
    ) {
        val compact = maxWidth < 92.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 16.dp else 20.dp)
                        .background(
                            Brush.radialGradient(listOf(Color(0xFFFF8A9B), skin.primaryAccent)),
                            CircleShape
                        )
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${card.cost}",
                        color = Color.White,
                        fontSize = if (compact) 7.5.sp else 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = card.name,
                    color = Color(0xFFFDF2F8),
                    fontSize = if (compact) 7.sp else 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.2.dp, skin.secondaryAccent.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
            ) {
                CardArtworkImage(
                    artRes = artRes,
                    contentDescription = "${card.name} spire artwork",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .border(0.75.dp, skin.primaryAccent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "DMG ${formatCardStat(card.attack)}",
                    color = skin.primaryAccent,
                    fontSize = if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                Text(
                    text = "BLK ${formatCardStat(card.defense)}",
                    color = skin.secondaryAccent,
                    fontSize = if (compact) 6.5.sp else 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Ornate geometric card back for Deck piles, Extra Decks, and opponent hand cards,
 * with an optional glowing count badge.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TcgCardBack(
    skin: GameClientSkin,
    modifier: Modifier = Modifier,
    countBadge: Int? = null,
    label: String? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    val showPhysicalStack = countBadge != null && countBadge > 1
    val clickMod = if (onClick != null) {
        Modifier.combinedClickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .testTag("tcg_card_back_${label ?: "pile"}")
            .aspectRatio(0.71f)
            .then(clickMod)
    ) {
        // 3 subtle offset stacked card-edge layers underneath when representing a physical Deck pile
        if (showPhysicalStack) {
            val stackLayers = listOf(
                Triple(4.5.dp, Color(0xFF0A0F1A), skin.cardBackEmblemColor.copy(alpha = 0.38f)),
                Triple(3.0.dp, Color(0xFFC8D2DF), skin.cardBackBaseColor.copy(alpha = 0.85f)),
                Triple(1.5.dp, Color(0xFFE5ECF4), skin.cardBackEmblemColor.copy(alpha = 0.60f))
            )
            stackLayers.forEach { (shiftDp, edgeFill, edgeBorder) ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 4.5.dp, bottom = 4.5.dp)
                        .offset(x = shiftDp, y = shiftDp)
                        .clip(shape)
                        .background(edgeFill)
                        .border(0.9.dp, edgeBorder, shape)
                )
            }
        }

        // Top Card Back Face
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showPhysicalStack) Modifier.padding(end = 4.5.dp, bottom = 4.5.dp) else Modifier)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            skin.cardBackBaseColor,
                            skin.boardBottomColor,
                            skin.cardBackBaseColor
                        )
                    )
                )
                .border(1.6.dp, skin.cardBackEmblemColor.copy(alpha = 0.85f), shape)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = size.minDimension * 0.10f
                val innerW = size.width - inset * 2f
                val innerH = size.height - inset * 2f
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Inner metallic rectangle frame
                drawRoundRect(
                    color = skin.cardBackEmblemColor.copy(alpha = 0.55f),
                    topLeft = Offset(inset, inset),
                    size = Size(innerW, innerH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Outer arcane diamond
                val diamond = Path().apply {
                    moveTo(cx, inset + innerH * 0.08f)
                    lineTo(size.width - inset - innerW * 0.08f, cy)
                    lineTo(cx, size.height - inset - innerH * 0.08f)
                    lineTo(inset + innerW * 0.08f, cy)
                    close()
                }
                drawPath(
                    path = diamond,
                    color = skin.primaryAccent.copy(alpha = 0.18f)
                )
                drawPath(
                    path = diamond,
                    color = skin.cardBackEmblemColor.copy(alpha = 0.8f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Central concentric medallion
                val coreR = size.minDimension * 0.19f
                drawCircle(
                    color = skin.primaryAccent.copy(alpha = 0.25f),
                    radius = coreR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = skin.cardBackEmblemColor,
                    radius = coreR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = skin.secondaryAccent.copy(alpha = 0.9f),
                    radius = coreR * 0.42f,
                    center = Offset(cx, cy)
                )
            }

            if (!label.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = label,
                        color = skin.cardBackEmblemColor,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }

            if (countBadge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .background(skin.primaryAccent, RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White, RoundedCornerShape(10.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$countBadge",
                        color = Color(0xFF050A14),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Full-size card inspection dialog displaying an enlarged [TcgGameCard], complete ability text,
 * origin/pip metadata, and optional primary gameplay action.
 */
@Composable
fun TcgCardZoomDialog(
    card: CardTemplate,
    skin: GameClientSkin,
    onDismiss: () -> Unit,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .testTag("tcg_card_zoom_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, skin.primaryAccent.copy(alpha = 0.85f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Enlarged Card Preview
                TcgGameCard(
                    card = card,
                    skin = skin,
                    isOnField = false,
                    isSelected = true,
                    isFoil = true,
                    modifier = Modifier
                        .width(210.dp)
                        .align(Alignment.CenterHorizontally)
                )

                // Card Title & Origin Badge
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${card.cardType}  •  Cost ${card.cost}  •  ${skin.skinName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = skin.primaryAccent,
                        textAlign = TextAlign.Center
                    )
                    if (card.cardOrigin != CardOrigin.CANON_ORIGINAL || card.linkedCanonCardId.isNotBlank()) {
                        CardOriginBadge(
                            origin = card.cardOrigin,
                            linkedCanonCardId = card.linkedCanonCardId
                        )
                    }
                }

                // Stats & Ability Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, skin.slotBorderColor.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ATK: ${BigInt21Engine.formatWithCommas(card.attack21)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = RadiantGold,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "DEF: ${BigInt21Engine.formatWithCommas(card.defense21)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (card.pipCost.isNotBlank()) {
                            Text(
                                text = "Pips: ${card.pipCost}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Text(
                            text = card.abilityText.ifBlank { "No additional card effect text." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                // Accessible 48dp Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tcg_card_zoom_close_button"),
                        border = BorderStroke(1.dp, skin.primaryAccent)
                    ) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    if (!primaryActionLabel.isNullOrBlank() && onPrimaryAction != null) {
                        Button(
                            onClick = {
                                onPrimaryAction()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tcg_card_zoom_action_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = skin.primaryAccent,
                                contentColor = Color(0xFF050A14)
                            )
                        ) {
                            Text(primaryActionLabel, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun formatCardStat(value: Int): String = when {
    value >= 10000 -> "${value / 1000}K"
    else -> value.toString()
}

private fun formatCompactOrbStat(value: Int): String = when {
    value >= 1000 -> "${(value / 100) / 10.0}".removeSuffix(".0") + "K"
    else -> value.toString()
}
