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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalHandshakeStatus
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientRuleManifestResolver
import com.example.engine.ClientVideoGameTwist
import com.example.engine.ComboClientComposer
import com.example.engine.ComboClientSpec
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.rememberChamferedDuelShape

private val TabBg = Color(0xFF0A0E17)
private val TabSurface = Color(0xFF121826)
private val TabMagenta = Color(0xFFE040FB)

private val BaseClientPresets = listOf(
    "ULTIMATE_TCG_WIP" to "Unique TCG (3D)",
    "EDOPRO_BASE_MR5" to "Yu-Gi-Oh! MR5",
    "FORGE_MTG_BASE" to "MTG Forge",
    "YGO_DUELISTS_OF_THE_ROSES" to "Roses 5x5 Grid",
    "MINI_TRIPLE_TRIAD" to "Triple Triad 3x3",
    "MARVEL_SNAP_ARENA" to "Marvel Snap 3-Lane",
    "INSCRYPTION_CABIN" to "Inscryption Scales",
    "MINI_WITCHER3_GWENT" to "Gwent 3-Row",
    "SLAY_THE_SPIRE_CLIENT" to "Slay the Spire"
)

private val SecondaryClientPresets = listOf(
    "DIGIMON_TCG" to "Digimon Memory",
    "ONE_PIECE_TCG" to "One Piece DON!!",
    "CARDFIGHT_VANGUARD" to "Vanguard Drive",
    "YGO_RUSH_DUEL" to "Rush Draw-to-5",
    "POKEMON_TCG" to "Pokémon Prizes",
    "LOR_CLIENT" to "LoR Spell Mana",
    "SHADOWVERSE" to "Shadowverse EP",
    "FORGE_MTG_BASE" to "MTG Mana/Block"
)

private val TwistChoices = listOf(
    ClientVideoGameTwist.NONE to "Auto",
    ClientVideoGameTwist.FORBIDDEN_MEMORIES_HAND_FUSION to "Hand-Fusion",
    ClientVideoGameTwist.SPEED_DUEL_SKILL to "Speed Skill",
    ClientVideoGameTwist.RUSH_DUEL_DRAW_5 to "Rush Draw-5",
    ClientVideoGameTwist.MTGA_ALCHEMY_CONJURE to "Alchemy Conjure",
    ClientVideoGameTwist.SHADOWVERSE_EVOLVE_POINTS to "Evolve Points",
    ClientVideoGameTwist.POKEMON_POCKET_3PT to "Pocket 3-Pt",
    ClientVideoGameTwist.DUELISTS_ROSES_TERRAIN_BUFF to "Terrain Shift"
)

/**
 * Tab 1 of ClientLauncherScreen: 5 Featured 1-Tap Hybrid Combos + Custom Combo Builder.
 */
@Composable
internal fun ComboLauncherTabContent(
    onLaunchCombo: (ComboClientSpec) -> Unit
) {
    var selectedBaseIdx by rememberSaveable { mutableIntStateOf(0) }
    var selectedSecondaryIdx by rememberSaveable { mutableIntStateOf(0) }
    var selectedTwistIdx by rememberSaveable { mutableIntStateOf(1) }
    var enable3DSpace by rememberSaveable { mutableStateOf(true) }

    val customComboPreview = remember(selectedBaseIdx, selectedSecondaryIdx, selectedTwistIdx, enable3DSpace) {
        val (baseId, baseName) = BaseClientPresets[selectedBaseIdx.coerceIn(BaseClientPresets.indices)]
        val (secId, secName) = SecondaryClientPresets[selectedSecondaryIdx.coerceIn(SecondaryClientPresets.indices)]
        val baseManifest = ClientRuleManifestResolver.resolveManifest(baseId, baseName, null)
        val secManifest = ClientRuleManifestResolver.resolveManifest(secId, secName, null)
        val chosenTwist = TwistChoices[selectedTwistIdx.coerceIn(TwistChoices.indices)].first
            .takeIf { it != ClientVideoGameTwist.NONE }
        ComboClientComposer.composeCustomCombo(
            baseManifest = baseManifest,
            secondaryManifest = secManifest,
            overrideTwist = chosenTwist,
            include3DSpace = enable3DSpace
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TabBg)
            .testTag("combo_launcher_tab_content"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "featured_combos_header") {
            Text(
                text = "FEATURED HYBRID COMBOS (1-TAP EPHEMERAL LAUNCH)",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = ElectricCyan
            )
        }

        items(ComboClientComposer.FEATURED_COMBOS, key = { it.comboId }) { combo ->
            val has3D = ClientRenderSpaceMode.ARENA_3D in combo.supportedRenderSpaces
            val borderTint = if (has3D) TabMagenta.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.45f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TabSurface)
                    .border(1.dp, borderTint, RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag("featured_combo_card_${combo.comboId}"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = combo.comboName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (has3D) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "3D Space Enabled",
                            tint = TabMagenta,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${combo.economy.name} • ${combo.boardMode.name} • ${combo.combat.name}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${combo.startingScore} ${combo.scoreLabel} • ${combo.supportedRenderSpaces.joinToString("/") { it.label.substringBefore(" ") }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = RadiantGold
                    )
                    Button(
                        onClick = { onLaunchCombo(combo) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (has3D) TabMagenta else ElectricCyan,
                            contentColor = TabBg
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("launch_combo_${combo.comboId}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Launch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Custom Combo Builder
        item(key = "custom_combo_builder") {
            val shape = rememberChamferedDuelShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF151E35), TabSurface))
                    )
                    .border(1.4.dp, RadiantGold.copy(alpha = 0.65f), shape)
                    .padding(14.dp)
                    .testTag("custom_combo_builder_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, tint = RadiantGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = "CUSTOM COMBO BUILDER",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = RadiantGold
                    )
                }

                Text(
                    text = "1. Base Board & Score Profile",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BaseClientPresets.forEachIndexed { idx, (_, label) ->
                        FilterChip(
                            selected = selectedBaseIdx == idx,
                            onClick = { selectedBaseIdx = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                selectedLabelColor = ElectricCyan
                            ),
                            modifier = Modifier.testTag("combo_base_chip_$idx")
                        )
                    }
                }

                Text(
                    text = "2. Secondary Economy & Combat Engine",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldReady,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SecondaryClientPresets.forEachIndexed { idx, (_, label) ->
                        FilterChip(
                            selected = selectedSecondaryIdx == idx,
                            onClick = { selectedSecondaryIdx = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldReady.copy(alpha = 0.22f),
                                selectedLabelColor = EmeraldReady
                            ),
                            modifier = Modifier.testTag("combo_secondary_chip_$idx")
                        )
                    }
                }

                Text(
                    text = "3. Video-Game Signature Twist",
                    style = MaterialTheme.typography.labelSmall,
                    color = TabMagenta,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TwistChoices.forEachIndexed { idx, (_, label) ->
                        FilterChip(
                            selected = selectedTwistIdx == idx,
                            onClick = { selectedTwistIdx = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TabMagenta.copy(alpha = 0.22f),
                                selectedLabelColor = TabMagenta
                            ),
                            modifier = Modifier.testTag("combo_twist_chip_$idx")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable 3D Space Viewport",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${customComboPreview.boardMode.name} + ${customComboPreview.economy.name}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Switch(
                        checked = enable3DSpace,
                        onCheckedChange = { enable3DSpace = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = TabMagenta, checkedTrackColor = TabMagenta.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("combo_enable_3d_switch")
                    )
                }

                Button(
                    onClick = { onLaunchCombo(customComboPreview) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadiantGold,
                        contentColor = TabBg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("launch_ephemeral_custom_combo_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Launch Ephemeral Combo Client",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Tab 2 of ClientLauncherScreen: Pure Local-Files-Only Handshake & SAF Pack Bridge
 * (0 HTTP requests by default; optional manual Cloud Sync cleanly tucked below).
 */
@Composable
internal fun LocalBridgeAndPacksTabContent(
    localHandshakeStatus: LocalHandshakeStatus,
    trackedCardStatCount: Int,
    onVerifyLocalHandshake: () -> Unit,
    onImportLocalJsonSaf: () -> Unit,
    onExportTelemetrySaf: () -> Unit,
    onExportContractSaf: () -> Unit,
    onMountExternalZipPackSaf: () -> Unit,
    onOpenOptionalCloudSync: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TabBg)
            .testTag("local_bridge_packs_tab_content"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Local-Files-Only Handshake Status Card
        item(key = "local_handshake_status_card") {
            val statusColor = if (localHandshakeStatus.isVerified) EmeraldReady else RadiantGold
            val shape = rememberChamferedDuelShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(TabSurface)
                    .border(1.4.dp, statusColor.copy(alpha = 0.7f), shape)
                    .padding(14.dp)
                    .testTag("local_handshake_status_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (localHandshakeStatus.isVerified) Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                            contentDescription = "Local Handshake Status",
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "LOCAL-FILES HANDSHAKE (0 HTTP)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusColor.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (localHandshakeStatus.isVerified) "VERIFIED" else "LOCAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }

                Text(
                    text = localHandshakeStatus.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LocalStatPill("Studio APK", if (localHandshakeStatus.studioAppInstalled) "Installed" else "Not Found", ElectricCyan, Modifier.weight(1f))
                    LocalStatPill("Packs", "${localHandshakeStatus.importedPackCount}", TabMagenta, Modifier.weight(1f))
                    LocalStatPill("Stats", "$trackedCardStatCount", EmeraldReady, Modifier.weight(1f))
                }

                Button(
                    onClick = onVerifyLocalHandshake,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = TabBg),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("verify_local_handshake_button")
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verify Local Handshake Files", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onImportLocalJsonSaf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_local_json_saf_button")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Import Local Pack / Contract JSON (SAF)",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onExportTelemetrySaf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_telemetry_saf_button")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, tint = RadiantGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Export Card Usage Report JSON (SAF)",
                        style = MaterialTheme.typography.labelMedium,
                        color = RadiantGold,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onExportContractSaf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_contract_saf_button")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, tint = TabMagenta, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Export Handshake Contract JSON (SAF)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TabMagenta,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. External Heavy Client Package (.mpvtcg / .zip + 3D .obj) Ephemeral Mount
        item(key = "external_zip_pack_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TabSurface)
                    .border(1.dp, TabMagenta.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, tint = TabMagenta, modifier = Modifier.size(20.dp))
                    Text(
                        text = "EXTERNAL 3D / SCRIPT CLIENT PACK (.mpvtcg / .zip)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                Text(
                    text = "Mount heavy external packs containing custom client_rules.json, .lua/.txt/.json scripts, and Wavefront .obj 3D models strictly into ephemeral cache (auto-wiped to 0 KB on exit).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )
                Button(
                    onClick = onMountExternalZipPackSaf,
                    colors = ButtonDefaults.buttonColors(containerColor = TabMagenta, contentColor = TabBg),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mount_external_pack_tab_button")
                ) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mount .mpvtcg / .zip Pack (SAF)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // 3. Optional Manual Cloud Sync (Cleanly tucked below)
        item(key = "optional_manual_cloud_sync") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1422))
                    .border(1.dp, Color(0xFF23314A), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenOptionalCloudSync)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("optional_manual_cloud_sync_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "Optional Manual Cloud / GitHub Sync",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCBD5E1),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Offline local files are primary — tap to open manual Bridge tools",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LocalStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0D1424))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
