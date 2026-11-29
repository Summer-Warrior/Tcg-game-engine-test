package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FederatedCardPack
import com.example.data.LocalHandshakeStatus
import com.example.engine.CatalogBlueprint
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ComboClientSpec
import com.example.engine.EphemeralClientSessionManager
import com.example.ui.components.formatEphemeralBytes
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.rememberChamferedDuelShape

private val LauncherBg = Color(0xFF0A0E17)
private val LauncherSurface = Color(0xFF121826)
private val LauncherMagenta = Color(0xFFE040FB)

enum class LauncherFilterCategory(val label: String) {
    ALL("All"),
    PHYSICAL("Physical TCGs"),
    DIGITAL("Digital TCGs"),
    VIDEO_GAME("Video Game Variants"),
    COMBOS("Combos")
}

/**
 * Lean 3-Tab Universal TCG Client Launcher:
 * - Tab 0: `Clients` (Flagship Unique TCG 3D/2.5D/2D hero + Mount .mpvtcg/.zip + 160+ client directory)
 * - Tab 1: `Combo Launcher` (5 Featured 1-Tap Hybrid Combos + Custom Combo Builder)
 * - Tab 2: `Local Bridge & Packs` (Pure Local-Files-Only Handshake + SAF import/export)
 */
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
    modifier: Modifier = Modifier
) {
    var activeLauncherTab by rememberSaveable { mutableIntStateOf(0) }
    val tabLabels = listOf("Clients", "Combo Launcher", "Local Bridge & Packs")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LauncherBg)
            .testTag("client_launcher_screen")
    ) {
        // Clean 3-Tab Segmented Shell Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LauncherSurface)
                .border(1.dp, ElectricCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabLabels.forEachIndexed { idx, label ->
                val selected = activeLauncherTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) ElectricCyan.copy(alpha = 0.22f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) ElectricCyan else Color.Transparent,
                            shape = RoundedCornerShape(9.dp)
                        )
                        .clickable { activeLauncherTab = idx }
                        .testTag("launcher_subtab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) ElectricCyan else Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        when (activeLauncherTab) {
            0 -> ClientsDirectoryTabContent(
                catalogBlueprints = catalogBlueprints,
                federatedCardPacks = federatedCardPacks,
                ephemeralDiskBytes = ephemeralDiskBytes,
                attachedScriptCount = attachedScriptCount,
                onAttachLocalPackOrScripts = onAttachLocalPackOrScripts,
                onClearAttachedScripts = onClearAttachedScripts,
                onMountExternalZipPackSaf = onMountExternalZipPackSaf,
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
}

@Composable
private fun ClientsDirectoryTabContent(
    catalogBlueprints: List<CatalogBlueprint>,
    federatedCardPacks: List<FederatedCardPack>,
    ephemeralDiskBytes: Long,
    attachedScriptCount: Int,
    onAttachLocalPackOrScripts: () -> Unit,
    onClearAttachedScripts: () -> Unit,
    onMountExternalZipPackSaf: () -> Unit,
    onLaunchUniqueTcg: (CatalogBlueprint?, FederatedCardPack?) -> Unit,
    onLaunchClientBlueprint: (CatalogBlueprint, FederatedCardPack?) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf(LauncherFilterCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val uniqueBlueprint = remember(catalogBlueprints) {
        catalogBlueprints.firstOrNull {
            it.id.equals("ULTIMATE_TCG_WIP", ignoreCase = true) ||
                it.category.equals("FLAGSHIP_CUSTOM", ignoreCase = true)
        }
    }

    val filteredBlueprints = remember(catalogBlueprints, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        catalogBlueprints.filter { bp ->
            val matchesCategory = when (selectedFilter) {
                LauncherFilterCategory.ALL -> true
                LauncherFilterCategory.PHYSICAL -> bp.category in setOf(
                    "ACTIVE_PHYSICAL", "DEFUNCT_PHYSICAL", "NICHE_LCG", "LOCKED_GITHUB_CLIENT"
                )
                LauncherFilterCategory.DIGITAL -> bp.category in setOf(
                    "ACTIVE_DIGITAL", "DEFUNCT_DIGITAL", "CUSTOM_CLONE"
                )
                LauncherFilterCategory.VIDEO_GAME -> bp.category in setOf(
                    "TCG_VIDEO_GAME", "MINI_GAME"
                )
                LauncherFilterCategory.COMBOS -> bp.category in setOf(
                    "AI_COMBO", "USER_HYBRID", "NOTEBOOK_FORMAT", "FLAGSHIP_CUSTOM"
                )
            }
            val matchesQuery = q.isEmpty() ||
                bp.name.lowercase().contains(q) ||
                bp.id.lowercase().contains(q) ||
                bp.summary.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LauncherBg),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Ephemeral Storage Pill
        item(key = "ephemeral_cache_pill") {
            val isClean = ephemeralDiskBytes == 0L
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LauncherSurface)
                    .border(
                        width = 1.dp,
                        color = if (isClean) EmeraldReady.copy(alpha = 0.55f) else RadiantGold.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("launcher_ephemeral_cache_pill"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = "Ephemeral Cache Status",
                        tint = if (isClean) EmeraldReady else RadiantGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isClean) {
                            "Temp Cache: 0 KB (Clean)"
                        } else {
                            "Temp Cache: ${formatEphemeralBytes(ephemeralDiskBytes)} (Mounted)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (isClean) EmeraldReady else RadiantGold
                    )
                }
                Text(
                    text = "${catalogBlueprints.size} Clients Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 2. Top Pinned Hero Card: UNIQUE TCG CLIENT (3D • 2.5D • 2D) + External .mpvtcg/.zip Mount
        item(key = "unique_tcg_hero_card") {
            val heroShape = rememberChamferedDuelShape(14.dp)
            val matchingPack = federatedCardPacks.firstOrNull {
                it.targetClientId.equals("ULTIMATE_TCG_WIP", ignoreCase = true)
            } ?: federatedCardPacks.firstOrNull()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF131D36), Color(0xFF1A1230), LauncherSurface)
                        )
                    )
                    .border(1.6.dp, ElectricCyan.copy(alpha = 0.8f), heroShape)
                    .padding(16.dp)
                    .testTag("unique_tcg_hero_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = "Unique TCG 3D Spatial Client",
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "UNIQUE TCG (3D • 2.5D • 2D)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Text(
                    text = uniqueBlueprint?.summary
                        ?: "Flagship multi-dimensional TCG client supporting live switching across 3D Spatial Arena, 2.5D Elevated Space, and 2D Playmat — with external .mpvtcg / .obj 3D mesh loading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpaceFeatureBadge("3D Arena + OBJ", LauncherMagenta)
                    SpaceFeatureBadge("2.5D Space", ElectricCyan)
                    SpaceFeatureBadge("2D Playmat", EmeraldReady)
                    SpaceFeatureBadge("0 KB Idle", RadiantGold)
                }

                if (attachedScriptCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(RadiantGold.copy(alpha = 0.14f))
                            .border(1.dp, RadiantGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$attachedScriptCount local script(s) staged for next launch",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadiantGold,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onClearAttachedScripts,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear staged scripts",
                                tint = RadiantGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onLaunchUniqueTcg(uniqueBlueprint, matchingPack) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = LauncherBg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("launch_unique_tcg_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Launch Client",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onAttachLocalPackOrScripts,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("attach_local_scripts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Attach Local Scripts",
                            tint = RadiantGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "+ Scripts",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadiantGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onMountExternalZipPackSaf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mount_external_mpvtcg_zip_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderZip,
                        contentDescription = "Mount External .mpvtcg or .zip Pack",
                        tint = LauncherMagenta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Mount .mpvtcg / .zip Pack (SAF)",
                        style = MaterialTheme.typography.labelMedium,
                        color = LauncherMagenta,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 3. Search & Filter Controls
        item(key = "directory_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search 160+ TCG clients (EDOPro, Forge, Duelists of the Roses...)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search Clients", tint = ElectricCyan)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear Search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = Color(0xFF23314A),
                        focusedContainerColor = LauncherSurface,
                        unfocusedContainerColor = LauncherSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launcher_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherFilterCategory.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                selectedLabelColor = ElectricCyan,
                                containerColor = LauncherSurface,
                                labelColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.testTag("launcher_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 4. Lean Client Directory Tiles
        items(filteredBlueprints, key = { it.id }) { blueprint ->
            val supportedSpaces = EphemeralClientSessionManager.resolveSupportedRenderSpaces(
                clientId = blueprint.id,
                clientName = blueprint.name,
                clientCategory = blueprint.category,
                blueprint = blueprint
            )
            val scriptFormat = EphemeralClientSessionManager.resolveScriptFormat(
                clientId = blueprint.id,
                clientName = blueprint.name,
                blueprint = blueprint
            )
            val matchingPack = federatedCardPacks.firstOrNull {
                it.targetClientId.equals(blueprint.id, ignoreCase = true)
            }

            LauncherClientTile(
                blueprint = blueprint,
                supportedSpaces = supportedSpaces,
                scriptExtension = scriptFormat.extension,
                onLaunch = { onLaunchClientBlueprint(blueprint, matchingPack) }
            )
        }
    }
}

@Composable
private fun SpaceFeatureBadge(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun LauncherClientTile(
    blueprint: CatalogBlueprint,
    supportedSpaces: Set<ClientRenderSpaceMode>,
    scriptExtension: String,
    onLaunch: () -> Unit
) {
    val has3D = ClientRenderSpaceMode.ARENA_3D in supportedSpaces
    val borderColor = when {
        blueprint.id.equals("ULTIMATE_TCG_WIP", ignoreCase = true) -> ElectricCyan.copy(alpha = 0.7f)
        has3D -> LauncherMagenta.copy(alpha = 0.45f)
        blueprint.upstreamSourceLock -> EmeraldReady.copy(alpha = 0.4f)
        else -> Color(0xFF1F2B42)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LauncherSurface)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("launcher_client_tile_${blueprint.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = blueprint.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (blueprint.upstreamSourceLock) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Upstream Source Locked",
                        tint = EmeraldReady,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (has3D) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Supports 3D Arena Space",
                        tint = LauncherMagenta,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = blueprint.summary,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = supportedSpaces.joinToString(" • ") { it.label.substringBefore(" ") },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (has3D) LauncherMagenta else ElectricCyan
                )
                Text(
                    text = "[$scriptExtension]",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = RadiantGold
                )
            }
        }

        Button(
            onClick = onLaunch,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (has3D) LauncherMagenta.copy(alpha = 0.22f) else ElectricCyan.copy(alpha = 0.18f),
                contentColor = if (has3D) LauncherMagenta else ElectricCyan
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .height(48.dp)
                .border(
                    width = 1.dp,
                    color = if (has3D) LauncherMagenta else ElectricCyan,
                    shape = RoundedCornerShape(10.dp)
                )
                .testTag("launch_client_button_${blueprint.id}")
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(2.dp))
            Text(
                text = "Launch",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
