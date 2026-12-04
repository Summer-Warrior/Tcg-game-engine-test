package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FederatedCardPack
import com.example.data.LocalHandshakeStatus
import com.example.engine.CatalogBlueprint
import com.example.engine.ClientBoardMode
import com.example.engine.ClientRuleManifest
import com.example.engine.ClientRuleManifestResolver
import com.example.engine.ComboClientSpec
import com.example.ui.components.GameClientSkin
import com.example.ui.components.GameClientSkinResolver
import com.example.ui.components.GameClientStyle
import com.example.ui.components.TcgVisualArchetype
import com.example.ui.components.formatEphemeralBytes
import com.example.ui.components.resolveGameClientSkin
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.rememberChamferedDuelShape

private val LobbyBg = Color(0xFF070B14)
private val LobbySurface = Color(0xFF111827)
private val LobbyMagenta = Color(0xFFE040FB)

/**
 * True TCG Game Selection Lobby:
 * - Sleek Top Bar with App Title + "Packs & Tools" icon button opening a clean ModalBottomSheet
 * - Cinematic Featured Duel Arena hero banner (img_hero_nexus) with glowing QUICK PLAY button
 * - Compact search bar + horizontal Game Style Filter Pills matching [TcgVisualArchetype]
 * - 2-column Box-Art Game Card Grid where every game looks like a real game cover
 * - Tapping any game card launches straight into that game's morphed full-screen TCG client
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientLauncherScreen(
    catalogBlueprints: List<CatalogBlueprint>,
    federatedCardPacks: List<FederatedCardPack>,
    ephemeralDiskBytes: Long,
    attachedScriptCount: Int,
    localHandshakeStatus: LocalHandshakeStatus = LocalHandshakeStatus(
        isVerified = false,
        studioAppInstalled = false,
        contractPresent = false,
        importedPackCount = 0,
        trackedCardStatCount = 0,
        summary = "Local handshake ready for verification (0 HTTP calls).",
        verifiedAtEpochMs = 0L
    ),
    trackedCardStatCount: Int = 0,
    onAttachLocalPackOrScripts: () -> Unit,
    onClearAttachedScripts: () -> Unit,
    onMountExternalZipPackSaf: () -> Unit = {},
    onLaunchUniqueTcg: (CatalogBlueprint?, FederatedCardPack?) -> Unit,
    onLaunchClientBlueprint: (CatalogBlueprint, FederatedCardPack?) -> Unit,
    onLaunchComboClient: (ComboClientSpec) -> Unit = {},
    onVerifyLocalHandshake: () -> Unit = {},
    onImportLocalJsonSaf: () -> Unit = {},
    onExportTelemetrySaf: () -> Unit = {},
    onExportContractSaf: () -> Unit = {},
    onOpenOptionalCloudSync: () -> Unit = {},
    isOfflineMode: Boolean = false,
    onAccountAction: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 0 = Main TCG Game Lobby, 1 = Combo Launcher, 2 = Local Bridge & Packs
    var activeLobbyMode by rememberSaveable { mutableIntStateOf(0) }
    var showPacksToolsSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LobbyBg)
            .testTag("client_launcher_screen")
    ) {
        // 1. Sleek Top Lobby Bar (App Title + Compact "Packs & Tools" Icon Button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0C1322), Color(0xFF10192E), Color(0xFF0C1322))
                    )
                )
                .border(0.8.dp, ElectricCyan.copy(alpha = 0.22f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (activeLobbyMode != 0) {
                    IconButton(
                        onClick = { activeLobbyMode = 0 },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lobby_back_to_games_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Game Lobby",
                            tint = ElectricCyan
                        )
                    }
                }
                Column {
                    Text(
                        text = when (activeLobbyMode) {
                            1 -> "Hybrid Combo Arena"
                            2 -> "Local Bridge & Packs"
                            else -> stringResource(id = R.string.app_name)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (activeLobbyMode) {
                            1 -> "Mix mechanics from two TCG worlds"
                            2 -> "Offline packs & handshake files"
                            else -> "TCG Game Selection Lobby • ${catalogBlueprints.size} Games"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right Controls: Compact "Packs & Tools" + Account / Sign-Out Icon Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LobbySurface)
                        .border(
                            width = 1.1.dp,
                            color = if (attachedScriptCount > 0 || ephemeralDiskBytes > 0L) RadiantGold else ElectricCyan.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { showPacksToolsSheet = true }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("packs_and_tools_button")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Packs and Tools",
                            tint = if (attachedScriptCount > 0) RadiantGold else ElectricCyan,
                            modifier = Modifier.size(17.dp)
                        )
                        if (attachedScriptCount > 0 || ephemeralDiskBytes > 0L) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .background(RadiantGold, CircleShape)
                            )
                        }
                    }
                    Text(
                        text = "Packs & Tools",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onAccountAction,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LobbySurface)
                        .border(
                            width = 1.1.dp,
                            color = if (isOfflineMode) RadiantGold.copy(alpha = 0.65f) else Color(0xFF2B3B58),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = if (isOfflineMode) {
                            "Exit Offline Mode & Sign In"
                        } else {
                            stringResource(id = R.string.sign_out)
                        },
                        tint = if (isOfflineMode) RadiantGold else Color(0xFFCBD5E1),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Main Content Area
        when (activeLobbyMode) {
            0 -> GameSelectionLobbyContent(
                catalogBlueprints = catalogBlueprints,
                federatedCardPacks = federatedCardPacks,
                onLaunchUniqueTcg = onLaunchUniqueTcg,
                onLaunchClientBlueprint = onLaunchClientBlueprint
            )

            1 -> ComboLauncherTabContent(
                onLaunchCombo = onLaunchComboClient
            )

            else -> LocalBridgeAndPacksTabContent(
                localHandshakeStatus = localHandshakeStatus,
                trackedCardStatCount = trackedCardStatCount,
                onVerifyLocalHandshake = onVerifyLocalHandshake,
                onImportLocalJsonSaf = onImportLocalJsonSaf,
                onExportTelemetrySaf = onExportTelemetrySaf,
                onExportContractSaf = onExportContractSaf,
                onMountExternalZipPackSaf = onMountExternalZipPackSaf,
                onOpenOptionalCloudSync = onOpenOptionalCloudSync
            )
        }
    }

    // Packs & Tools Modal Bottom Sheet (mounts .mpvtcg/.zip packs, attaches scripts, views temp cache)
    if (showPacksToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPacksToolsSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = Color.White,
            modifier = Modifier.testTag("packs_and_tools_sheet")
        ) {
            PacksAndToolsSheetContent(
                ephemeralDiskBytes = ephemeralDiskBytes,
                attachedScriptCount = attachedScriptCount,
                onMountExternalZipPackSaf = {
                    showPacksToolsSheet = false
                    onMountExternalZipPackSaf()
                },
                onAttachLocalPackOrScripts = {
                    showPacksToolsSheet = false
                    onAttachLocalPackOrScripts()
                },
                onClearAttachedScripts = onClearAttachedScripts,
                onOpenComboArena = {
                    showPacksToolsSheet = false
                    activeLobbyMode = 1
                },
                onOpenLocalBridge = {
                    showPacksToolsSheet = false
                    activeLobbyMode = 2
                }
            )
        }
    }
}

@Composable
private fun GameSelectionLobbyContent(
    catalogBlueprints: List<CatalogBlueprint>,
    federatedCardPacks: List<FederatedCardPack>,
    onLaunchUniqueTcg: (CatalogBlueprint?, FederatedCardPack?) -> Unit,
    onLaunchClientBlueprint: (CatalogBlueprint, FederatedCardPack?) -> Unit
) {
    // null represents "All"
    var selectedArchetype by rememberSaveable { mutableStateOf<TcgVisualArchetype?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val uniqueBlueprint = remember(catalogBlueprints) {
        catalogBlueprints.firstOrNull {
            it.id.equals("ULTIMATE_TCG_WIP", ignoreCase = true) ||
                it.category.equals("FLAGSHIP_CUSTOM", ignoreCase = true)
        }
    }

    val featuredPack = remember(federatedCardPacks) {
        federatedCardPacks.firstOrNull {
            it.targetClientId.equals("ULTIMATE_TCG_WIP", ignoreCase = true)
        } ?: federatedCardPacks.firstOrNull()
    }

    // Pre-resolve ClientRuleManifest & GameClientSkin once per blueprint for silky-smooth scrolling and filtering
    val blueprintSkins = remember(catalogBlueprints) {
        catalogBlueprints.map { bp ->
            val manifest = ClientRuleManifestResolver.resolveManifest(
                clientId = bp.id,
                clientName = bp.name,
                blueprint = bp
            )
            val skin = resolveGameClientSkin(
                clientId = bp.id,
                displayName = bp.name,
                manifest = manifest
            )
            Triple(bp, manifest, skin)
        }
    }

    val filteredGames = remember(blueprintSkins, selectedArchetype, searchQuery) {
        val q = searchQuery.trim().lowercase()
        blueprintSkins.filter { (bp, _, skin) ->
            val matchesArchetype = selectedArchetype == null || skin.style == selectedArchetype
            val matchesQuery = q.isEmpty() ||
                bp.name.lowercase().contains(q) ||
                skin.styleBadgeLabel.lowercase().contains(q) ||
                skin.style.filterLabel.lowercase().contains(q)
            matchesArchetype && matchesQuery
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columnCount = if (maxWidth >= 600.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            modifier = Modifier
                .fillMaxSize()
                .background(LobbyBg),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2. Cinematic Featured Duel Arena Hero Banner
            item(
                key = "featured_duel_arena_banner",
                span = { GridItemSpan(columnCount) }
            ) {
                FeaturedDuelArenaHeroBanner(
                    onQuickPlay = { onLaunchUniqueTcg(uniqueBlueprint, featuredPack) }
                )
            }

            // 3. Compact Search Bar + Horizontal Game Style Filter Pills
            item(
                key = "lobby_search_and_style_filters",
                span = { GridItemSpan(columnCount) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search games (Yu-Gi-Oh!, Magic, Hearthstone, Pokémon...)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Games",
                                tint = ElectricCyan
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear Search",
                                        tint = Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = Color(0xFF23314A),
                            focusedContainerColor = LobbySurface,
                            unfocusedContainerColor = LobbySurface,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("launcher_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allSelected = selectedArchetype == null
                        FilterChip(
                            selected = allSelected,
                            onClick = { selectedArchetype = null },
                            label = {
                                Text(
                                    text = "All",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (allSelected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.24f),
                                selectedLabelColor = ElectricCyan,
                                containerColor = LobbySurface,
                                labelColor = Color(0xFFCBD5E1)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = allSelected,
                                borderColor = Color(0xFF23314A),
                                selectedBorderColor = ElectricCyan
                            ),
                            modifier = Modifier.testTag("launcher_filter_all")
                        )

                        TcgVisualArchetype.entries.forEach { archetype ->
                            val isSelected = selectedArchetype == archetype
                            val pillAccent = GameClientSkinResolver.skinForStyle(archetype).primaryAccent
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedArchetype = archetype },
                                label = {
                                    Text(
                                        text = archetype.filterLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = pillAccent.copy(alpha = 0.24f),
                                    selectedLabelColor = pillAccent,
                                    containerColor = LobbySurface,
                                    labelColor = Color(0xFFCBD5E1)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = Color(0xFF23314A),
                                    selectedBorderColor = pillAccent
                                ),
                                modifier = Modifier.testTag("launcher_filter_${archetype.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // 4. 2-Column Box-Art Game Card Grid
            items(
                items = filteredGames,
                key = { (bp, _, _) -> bp.id }
            ) { (blueprint, manifest, skin) ->
                val matchingPack = federatedCardPacks.firstOrNull {
                    it.targetClientId.equals(blueprint.id, ignoreCase = true)
                }
                BoxArtGameCard(
                    blueprint = blueprint,
                    manifest = manifest,
                    skin = skin,
                    onPlay = { onLaunchClientBlueprint(blueprint, matchingPack) }
                )
            }
        }
    }
}

@Composable
private fun FeaturedDuelArenaHeroBanner(
    onQuickPlay: () -> Unit
) {
    val heroShape = rememberChamferedDuelShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(194.dp)
            .clip(heroShape)
            .border(1.8.dp, ElectricCyan.copy(alpha = 0.85f), heroShape)
            .clickable(onClick = onQuickPlay)
            .testTag("unique_tcg_hero_card")
    ) {
        // Hero Nexus artwork backdrop
        Image(
            painter = painterResource(id = R.drawable.img_hero_nexus),
            contentDescription = "Featured Duel Arena",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic dark gradient vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF050914).copy(alpha = 0.35f),
                            0.45f to Color(0xFF060C1B).copy(alpha = 0.62f),
                            1.0f to Color(0xFF050812).copy(alpha = 0.94f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF050914).copy(alpha = 0.82f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Banner Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Featured Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(RadiantGold.copy(alpha = 0.22f))
                    .border(1.dp, RadiantGold.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = RadiantGold,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "FEATURED DUEL ARENA",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadiantGold,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            // Bottom Title + Glowing QUICK PLAY CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Nexus Duel Arena",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Instant 3D, 2.5D & Playmat Duels",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onQuickPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF040914)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .drawBehind {
                            val spread = 4.dp.toPx()
                            drawRoundRect(
                                color = ElectricCyan.copy(alpha = 0.35f),
                                topLeft = Offset(-spread, -spread),
                                size = Size(size.width + spread * 2f, size.height + spread * 2f),
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                            )
                        }
                        .testTag("launch_unique_tcg_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "QUICK PLAY",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxArtGameCard(
    blueprint: CatalogBlueprint,
    manifest: ClientRuleManifest,
    skin: GameClientSkin,
    onPlay: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val needsArcaneCrop = skin.coverArtRes == R.drawable.img_card_arcane
    val (modeTagIcon, modeTagLabel) = resolveBoxArtModeTag(blueprint, manifest, skin)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp)
            .drawBehind {
                val spread = 2.5.dp.toPx()
                drawRoundRect(
                    color = skin.primaryAccent.copy(alpha = 0.22f),
                    topLeft = Offset(-spread, -spread),
                    size = Size(size.width + spread * 2f, size.height + spread * 2f),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                )
            }
            .clip(cardShape)
            .border(1.5.dp, skin.primaryAccent.copy(alpha = 0.80f), cardShape)
            .clickable(onClick = onPlay)
            .testTag("launcher_client_tile_${blueprint.id}")
    ) {
        // Box-art cover illustration (scale img_card_arcane by 1.28f so no baked-in text shows)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            Image(
                painter = painterResource(id = skin.coverArtRes),
                contentDescription = "${blueprint.name} cover art",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (needsArcaneCrop) {
                            Modifier.graphicsLayer {
                                scaleX = 1.28f
                                scaleY = 1.28f
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // Rich darkened cover vignette tinted by archetype palette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to skin.boardTopColor.copy(alpha = 0.36f),
                            0.44f to skin.boardBottomColor.copy(alpha = 0.60f),
                            1.0f to Color(0xFF050811).copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Subtle collectible diagonal foil highlight sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.28f to Color.White.copy(alpha = 0.03f),
                            0.42f to Color.White.copy(alpha = 0.14f),
                            0.50f to skin.primaryAccent.copy(alpha = 0.12f),
                            0.60f to Color.Transparent,
                            1.0f to Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(460f, 520f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Crisp Style Badge (DUEL ARENA, PLANAR TABLE, HERO ARENA, STADIUM MAT, etc.)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(skin.boardTopColor.copy(alpha = 0.84f))
                    .border(1.dp, skin.primaryAccent.copy(alpha = 0.85f), RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = skin.styleBadgeLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = skin.primaryAccent,
                    letterSpacing = 0.6.sp,
                    maxLines = 1
                )
            }

            // Bottom Game Title + Bottom-Left Collectible Game-Type Tag + Clean PLAY Pill
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = blueprint.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )

                // Small bottom-left game-type icon/tag
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF060B14).copy(alpha = 0.78f))
                        .border(0.8.dp, skin.secondaryAccent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = modeTagIcon,
                        contentDescription = null,
                        tint = skin.secondaryAccent,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = modeTagLabel,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    skin.primaryAccent,
                                    skin.secondaryAccent
                                )
                            )
                        )
                        .clickable(onClick = onPlay)
                        .padding(horizontal = 10.dp)
                        .testTag("launch_client_button_${blueprint.id}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF060A12),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "PLAY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF060A12),
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

private fun resolveBoxArtModeTag(
    blueprint: CatalogBlueprint,
    manifest: ClientRuleManifest,
    skin: GameClientSkin
): Pair<ImageVector, String> {
    if (blueprint.id.equals("ULTIMATE_TCG_WIP", ignoreCase = true) ||
        blueprint.category.equals("FLAGSHIP_CUSTOM", ignoreCase = true)
    ) {
        return Icons.Default.ViewInAr to "2D • 2.5D • 3D"
    }
    return when (manifest.boardMode) {
        ClientBoardMode.TRIPLE_TRIAD_3X3,
        ClientBoardMode.TACTICAL_TERRAIN_5X5 -> Icons.Default.GridOn to "Tactical Grid"
        ClientBoardMode.THREE_LOCATIONS_LANE -> Icons.Default.Layers to "3-Lane Arena"
        ClientBoardMode.FOUR_LANE_SCALES -> Icons.Default.Layers to "4-Lane Scales"
        ClientBoardMode.GWENT_THREE_ROWS -> Icons.Default.Layers to "3-Row Rounds"
        ClientBoardMode.ROGUELIKE_INTENT_STAGE -> Icons.Default.Shield to "Spire Deckbuilder"
        ClientBoardMode.STANDARD_ROWS -> when (skin.style) {
            GameClientStyle.PLANAR_TABLETOP -> Icons.Default.AutoAwesome to "Mana & Stack"
            GameClientStyle.HERO_TAVERN_BOARD -> Icons.Default.Bolt to "Hero Battler"
            GameClientStyle.STADIUM_ENERGY_MAT -> Icons.Default.Bolt to "Energy & Prizes"
            GameClientStyle.TACTICAL_LANE_STAGE -> Icons.Default.GridOn to "Tactical Grid"
            GameClientStyle.SPIRE_ROGUELIKE_STAGE -> Icons.Default.Shield to "Spire Deckbuilder"
            GameClientStyle.CYBER_DUEL_DISK -> Icons.Default.ViewInAr to "2D • 2.5D • 3D"
        }
    }
}

@Composable
private fun PacksAndToolsSheetContent(
    ephemeralDiskBytes: Long,
    attachedScriptCount: Int,
    onMountExternalZipPackSaf: () -> Unit,
    onAttachLocalPackOrScripts: () -> Unit,
    onClearAttachedScripts: () -> Unit,
    onOpenComboArena: () -> Unit,
    onOpenLocalBridge: () -> Unit
) {
    val isClean = ephemeralDiskBytes == 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Packs & Session Tools",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )

        // Ephemeral Temp Cache Status Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("launcher_ephemeral_cache_pill"),
            shape = RoundedCornerShape(12.dp),
            color = ObsidianCard,
            border = BorderStroke(
                width = 1.dp,
                color = if (isClean) EmeraldReady.copy(alpha = 0.6f) else RadiantGold.copy(alpha = 0.7f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = "Ephemeral Cache Status",
                        tint = if (isClean) EmeraldReady else RadiantGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (isClean) {
                                "Temp Cache: 0 KB (Clean)"
                            } else {
                                "Temp Cache: ${formatEphemeralBytes(ephemeralDiskBytes)} (Mounted)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isClean) EmeraldReady else RadiantGold
                        )
                        Text(
                            text = "Sessions auto-purge temporary files when closed",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }

        // Staged Local Scripts indicator if any
        if (attachedScriptCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(RadiantGold.copy(alpha = 0.14f))
                    .border(1.dp, RadiantGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$attachedScriptCount local script(s) staged for next launch",
                    style = MaterialTheme.typography.labelMedium,
                    color = RadiantGold,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onClearAttachedScripts,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear staged scripts",
                        tint = RadiantGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Mount .mpvtcg / .zip Pack Button
        Button(
            onClick = onMountExternalZipPackSaf,
            colors = ButtonDefaults.buttonColors(
                containerColor = LobbyMagenta.copy(alpha = 0.22f),
                contentColor = LobbyMagenta
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .border(1.2.dp, LobbyMagenta.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                .testTag("mount_external_mpvtcg_zip_button")
        ) {
            Icon(
                imageVector = Icons.Default.FolderZip,
                contentDescription = "Mount External .mpvtcg or .zip Pack",
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Mount .mpvtcg / .zip Pack",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Attach Local Scripts Button
        OutlinedButton(
            onClick = onAttachLocalPackOrScripts,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, RadiantGold.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("attach_local_scripts_button")
        ) {
            Icon(
                imageVector = Icons.Default.AttachFile,
                contentDescription = "Add Local Scripts",
                tint = RadiantGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Add Local Card Scripts",
                style = MaterialTheme.typography.labelLarge,
                color = RadiantGold,
                fontWeight = FontWeight.Bold
            )
        }

        // Secondary Tools Row: Combo Arena & Local Bridge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenComboArena,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("launcher_subtab_1")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Combos",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onOpenLocalBridge,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("launcher_subtab_2")
            ) {
                Icon(
                    imageVector = Icons.Default.Hub,
                    contentDescription = null,
                    tint = EmeraldReady,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Local Bridge",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldReady,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
