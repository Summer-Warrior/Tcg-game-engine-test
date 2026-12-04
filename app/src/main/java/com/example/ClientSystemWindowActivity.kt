package com.example

import android.app.Activity
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BaseClientCodeRegistry
import com.example.data.BigInt21Engine
import com.example.data.BuiltInTcgCatalog
import com.example.data.ClientNode
import com.example.data.RegistryAssetLoader
import com.example.engine.ClientBoardMode
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.ClientSessionPlayReducer
import com.example.engine.ClientSessionPlayState
import com.example.engine.EphemeralClientSession
import com.example.engine.EphemeralClientSessionManager
import com.example.engine.OnDemandClientRuntimeReducer
import com.example.ui.components.AdaptiveGameTopHud
import com.example.ui.components.ClientSessionHandDock
import com.example.ui.components.MultiSpaceClientViewport
import com.example.ui.components.resolveGameClientSkin
import com.example.ui.theme.MyApplicationTheme

/**
 * Helper for launching a TCG Client's system in a separate Android window / multi-task document,
 * or dispatching to an external installed client / repository URI.
 */
object ClientWindowLauncher {
    private const val TAG = "ClientWindowLauncher"
    const val EXTRA_CLIENT_ID = "extra_client_id"
    const val EXTRA_CLIENT_NAME = "extra_client_name"
    const val EXTRA_CLIENT_TYPE = "extra_client_type"
    const val EXTRA_ENDPOINT_URI = "extra_endpoint_uri"
    const val EXTRA_BASE_VARIANT_ID = "extra_base_variant_id"
    const val EXTRA_PROTOCOL_VERSION = "extra_protocol_version"
    const val EXTRA_VAR_INPUT_21 = "extra_var_input_21"
    const val EXTRA_FUNC_INPUT_21 = "extra_func_input_21"
    const val EXTRA_FUNC_NAME = "extra_func_name"
    const val EXTRA_FUNC_RESULT_21 = "extra_func_result_21"
    const val EXTRA_CODE_STRING_21 = "extra_code_string_21"
    const val EXTRA_CODE_VAR_EXPR_21 = "extra_code_var_expr_21"
    const val EXTRA_ACTIVE_MATCH_ID = "extra_active_match_id"
    const val EXTRA_BOOT_WITH_SOURCE_CODE = "extra_boot_with_source_code"
    const val EXTRA_SOURCE_ENTRYPOINT = "extra_source_entrypoint"

    fun openClientSystemWindow(
        context: Context,
        client: ClientNode? = null,
        baseVariantId: String = client?.baseVariantId ?: "ULTIMATE_TCG_WIP",
        activeMatchId: String? = null,
        openInAdjacentWindow: Boolean = true,
        openAsSeparateDocumentTask: Boolean = true
    ) {
        val profile = BuiltInTcgCatalog.systemUiProfileFor(baseVariantId, client)
        val spec = BuiltInTcgCatalog.findBaseSpec(baseVariantId)
        val baseBootSpec = BaseClientCodeRegistry.findForBaseVariant(baseVariantId)
        val resolvedClientId = client?.id ?: "standalone_${baseVariantId.lowercase()}"
        val intent = Intent(context, ClientSystemWindowActivity::class.java).apply {
            data = Uri.parse("nexustcg://client/$resolvedClientId/$baseVariantId")
            putExtra(EXTRA_CLIENT_ID, resolvedClientId)
            putExtra(EXTRA_CLIENT_NAME, client?.clientName ?: profile.clientDisplayName)
            putExtra(EXTRA_CLIENT_TYPE, client?.clientType ?: profile.systemTitle)
            putExtra(EXTRA_ENDPOINT_URI, client?.endpointUri ?: profile.endpointOrRepoUri)
            putExtra(EXTRA_BASE_VARIANT_ID, baseVariantId)
            putExtra(EXTRA_PROTOCOL_VERSION, client?.protocolVersion ?: spec.protocolVersion)
            putExtra(EXTRA_VAR_INPUT_21, client?.customVarInput21 ?: "123456789012345678901")
            putExtra(EXTRA_FUNC_INPUT_21, client?.customFuncInput21 ?: "876543210987654321098")
            putExtra(EXTRA_FUNC_NAME, client?.customFuncName ?: "ADD_21")
            putExtra(EXTRA_FUNC_RESULT_21, client?.customFuncResult21 ?: "999999999999999999999")
            putExtra(EXTRA_CODE_STRING_21, client?.customCodeString21 ?: BigInt21Engine.DEFAULT_CODE_STRING_21)
            putExtra(EXTRA_CODE_VAR_EXPR_21, client?.customCodeVarExpr21 ?: BigInt21Engine.DEFAULT_CODE_VAR_EXPR_21)
            putExtra(EXTRA_BOOT_WITH_SOURCE_CODE, baseBootSpec != null)
            if (baseBootSpec != null) {
                putExtra(EXTRA_SOURCE_ENTRYPOINT, baseBootSpec.primaryEntrypointFile)
            }
            if (!activeMatchId.isNullOrBlank()) {
                putExtra(EXTRA_ACTIVE_MATCH_ID, activeMatchId)
            }
            if (openAsSeparateDocumentTask) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
                addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            }
            if (openInAdjacentWindow) {
                addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            }
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }

    fun openExternalOrSeparateWindow(
        context: Context,
        uriString: String,
        fallbackClient: ClientNode? = null,
        fallbackBaseVariantId: String = fallbackClient?.baseVariantId ?: "EDOPRO_BASE_MR5"
    ) {
        val trimmed = uriString.trim()
        val isWebOrDeepLink = trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("edopro://", ignoreCase = true) ||
            trimmed.startsWith("forge://", ignoreCase = true)
        if (isWebOrDeepLink) {
            try {
                val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                }
                context.startActivity(viewIntent)
                return
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "No external handler for URI '$trimmed'; falling back to separate window", e)
            } catch (e: Exception) {
                Log.w(TAG, "Error launching external URI '$trimmed'; falling back to separate window", e)
            }
        }
        openClientSystemWindow(
            context = context,
            client = fallbackClient,
            baseVariantId = fallbackBaseVariantId,
            openInAdjacentWindow = true
        )
    }

    fun tryDispatchSchemeOrSourceUri(
        context: Context,
        targetUri: String
    ): Boolean {
        return try {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUri.trim())).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            }
            context.startActivity(viewIntent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity found to handle URI: $targetUri", e)
            false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to dispatch URI: $targetUri", e)
            false
        }
    }
}

/**
 * Standalone multi-window Activity hosting an ephemeral on-demand TCG client session
 * across 3D Space, 2.5D Space, and 2D Playmat, automatically purging its temp cache on exit/destroy.
 */
class ClientSystemWindowActivity : ComponentActivity() {
    private lateinit var ephemeralSessionManager: EphemeralClientSessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ephemeralSessionManager = EphemeralClientSessionManager(cacheDir)

        val initialBaseVariantId = intent.getStringExtra(ClientWindowLauncher.EXTRA_BASE_VARIANT_ID)
            ?: "ULTIMATE_TCG_WIP"
        val initialClientName = intent.getStringExtra(ClientWindowLauncher.EXTRA_CLIENT_NAME)
            ?: BuiltInTcgCatalog.systemUiProfileFor(initialBaseVariantId).clientDisplayName
        val initialProtocolVer = intent.getStringExtra(ClientWindowLauncher.EXTRA_PROTOCOL_VERSION)
            ?: BuiltInTcgCatalog.findBaseSpec(initialBaseVariantId).protocolVersion

        setContent {
            var activeClientId by rememberSaveable { mutableStateOf(initialBaseVariantId) }
            LaunchedEffect(activeClientId, initialClientName) {
                val profile = BuiltInTcgCatalog.systemUiProfileFor(activeClientId)
                val taskTitle = "$initialClientName (${profile.hudBadgeLabel})"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setTaskDescription(
                        ActivityManager.TaskDescription.Builder()
                            .setLabel(taskTitle)
                            .build()
                    )
                } else {
                    @Suppress("DEPRECATION")
                    setTaskDescription(ActivityManager.TaskDescription(taskTitle))
                }
            }
            MyApplicationTheme(baseVariantId = activeClientId) {
                ClientSystemStandaloneScreen(
                    ephemeralSessionManager = ephemeralSessionManager,
                    activeClientId = activeClientId,
                    initialClientName = initialClientName,
                    initialProtocolVersion = initialProtocolVer,
                    onSwitchSystem = { activeClientId = it },
                    onCloseAndPurgeWindow = {
                        ephemeralSessionManager.closeAndPurgeActiveSession()
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        try {
            if (::ephemeralSessionManager.isInitialized) {
                ephemeralSessionManager.closeAndPurgeActiveSession()
            }
        } catch (e: Exception) {
            Log.w("ClientSystemWindow", "Error purging ephemeral session on destroy", e)
        }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientSystemStandaloneScreen(
    ephemeralSessionManager: EphemeralClientSessionManager,
    activeClientId: String,
    initialClientName: String,
    initialProtocolVersion: String,
    onSwitchSystem: (String) -> Unit,
    onCloseAndPurgeWindow: () -> Unit
) {
    val context = LocalContext.current
    val registryBundle = remember(context) { RegistryAssetLoader.loadAll(context) }

    val baseSpec = BuiltInTcgCatalog.findBaseSpec(activeClientId)
    val uiProfile = BuiltInTcgCatalog.systemUiProfileFor(activeClientId)
    val accentColor = Color(uiProfile.accentHex)

    var activeSession by remember { mutableStateOf<EphemeralClientSession?>(null) }
    var playState by remember { mutableStateOf<ClientSessionPlayState?>(null) }
    var ephemeralDiskBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeClientId) {
        val blueprint = registryBundle.tcgCatalog.firstOrNull {
            it.id.equals(activeClientId, ignoreCase = true)
        }
        val pack = registryBundle.federatedCardPacks.firstOrNull {
            it.targetClientId.equals(activeClientId, ignoreCase = true)
        }
        val mounted = ephemeralSessionManager.mountClientSession(
            clientId = blueprint?.id ?: activeClientId,
            clientName = blueprint?.name ?: initialClientName,
            clientCategory = blueprint?.category ?: "CUSTOM_CLONE",
            blueprint = blueprint,
            activePack = pack
        )
        activeSession = mounted
        val basePlayState = ClientSessionPlayReducer.createInitialPlayState(
            session = mounted,
            blueprint = blueprint,
            activePack = pack
        )
        playState = OnDemandClientRuntimeReducer.initializeForManifest(
            baseState = basePlayState,
            manifest = mounted.ruleManifest
        )
        ephemeralDiskBytes = ephemeralSessionManager.getCurrentEphemeralDiskBytes()
    }

    BackHandler {
        onCloseAndPurgeWindow()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onCloseAndPurgeWindow,
                        modifier = Modifier.testTag("close_client_window_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close Window and Purge Temp",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DesktopWindows,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeSession?.clientName ?: uiProfile.windowModeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "EPHEMERAL WINDOW • ${activeSession?.activeRenderSpace?.label ?: "2D Playmat"} • v$initialProtocolVersion",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = {
                            ClientWindowLauncher.openExternalOrSeparateWindow(
                                context = context,
                                uriString = baseSpec.sourceRepoUrl,
                                fallbackBaseVariantId = activeClientId
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("window_open_external_repo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Source / External App",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Repo", style = MaterialTheme.typography.labelSmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        val mountedSession = activeSession
        val currentPlayState = playState
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E17))
                .padding(innerPadding)
                .testTag("client_system_window_root")
        ) {
            // Compact Client Switcher Strip (switching purges previous temp session before mounting next)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val quickClients = listOf(
                    "ULTIMATE_TCG_WIP" to "Unique 3D",
                    "EDOPRO_BASE_MR5" to "EDOPro MR5",
                    "FORGE_MTG_BASE" to "Forge MTG",
                    "HYBRID_FORGE_EDOPRO_MIX" to "Hybrid Mix"
                )
                quickClients.forEach { (id, label) ->
                    FilterChip(
                        selected = id.equals(activeClientId, ignoreCase = true),
                        onClick = { onSwitchSystem(id) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier.testTag("window_switch_system_$id")
                    )
                }
            }

            if (mountedSession != null && currentPlayState != null) {
                val startingLife = remember(mountedSession.sessionId) {
                    currentPlayState.playerLife.coerceAtLeast(1L)
                }
                val supportsElevation = ClientRenderSpaceMode.ARENA_3D in mountedSession.supportedRenderSpaces ||
                    ClientRenderSpaceMode.SPACE_2_5D in mountedSession.supportedRenderSpaces
                val windowSkin = remember(mountedSession.clientId, mountedSession.clientName, currentPlayState.activeManifest) {
                    resolveGameClientSkin(
                        clientId = mountedSession.clientId,
                        displayName = mountedSession.clientName,
                        manifest = currentPlayState.activeManifest ?: mountedSession.ruleManifest
                    )
                }
                var showWindowPauseMenu by remember(mountedSession.sessionId) { mutableStateOf(false) }

                AdaptiveGameTopHud(
                    playState = currentPlayState,
                    startingLife = startingLife,
                    skin = windowSkin,
                    onOpenMenu = { showWindowPauseMenu = true },
                    hostName = mountedSession.clientName
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    MultiSpaceClientViewport(
                        session = mountedSession,
                        playState = currentPlayState,
                        ephemeralDiskBytes = ephemeralDiskBytes,
                        onSwitchRenderSpace = { mode ->
                            ephemeralSessionManager.switchActiveRenderSpace(mode)?.let {
                                activeSession = it
                            }
                        },
                        onExitAndPurge = onCloseAndPurgeWindow,
                        isPauseMenuOpen = showWindowPauseMenu,
                        onPauseMenuOpenChange = { showWindowPauseMenu = it },
                        skin = windowSkin,
                        onSelectAttacker = { slotId ->
                            playState = ClientSessionPlayReducer.selectAttacker(currentPlayState, slotId)
                        },
                        onResolveAttack = { attackerSlot, targetSlot ->
                            playState = OnDemandClientRuntimeReducer.resolveCombatWithRules(
                                state = currentPlayState,
                                attackerSlotId = attackerSlot,
                                targetOpponentSlotId = targetSlot
                            )
                        },
                        onTogglePosture = { slotId ->
                            playState = ClientSessionPlayReducer.toggleEntityPosture(currentPlayState, slotId)
                        },
                        onAdjustElevation3D = { slotId, deltaY ->
                            playState = ClientSessionPlayReducer.adjustEntityElevation3D(currentPlayState, slotId, deltaY)
                        },
                        onTriggerTwistAction = {
                            playState = OnDemandClientRuntimeReducer.executeSignatureTwistAction(currentPlayState)
                        },
                        onGridCellTap = { row, col ->
                            playState = when (currentPlayState.activeManifest?.boardMode) {
                                ClientBoardMode.TRIPLE_TRIAD_3X3 -> {
                                    if (currentPlayState.playerHand.isEmpty()) currentPlayState
                                    else {
                                        val handIdx = (currentPlayState.selectedHandIndexForTwist ?: 0)
                                            .coerceIn(0, currentPlayState.playerHand.lastIndex)
                                        OnDemandClientRuntimeReducer.placeOnTripleTriadGrid(
                                            state = currentPlayState,
                                            handIndex = handIdx,
                                            row = row,
                                            col = col
                                        )
                                    }
                                }
                                ClientBoardMode.TACTICAL_TERRAIN_5X5 -> {
                                    OnDemandClientRuntimeReducer.actOnTacticalTerrainGrid(
                                        state = currentPlayState,
                                        handIndexOrNull = currentPlayState.selectedHandIndexForTwist,
                                        row = row,
                                        col = col
                                    )
                                }
                                else -> currentPlayState
                            }
                        },
                        onSelectLane = { lane ->
                            if (currentPlayState.playerHand.isNotEmpty()) {
                                val handIdx = (currentPlayState.selectedHandIndexForTwist ?: 0)
                                    .coerceIn(0, currentPlayState.playerHand.lastIndex)
                                playState = OnDemandClientRuntimeReducer.playCardToLocationOrLane(
                                    state = currentPlayState,
                                    handIndex = handIdx,
                                    laneIndex = lane
                                )
                            }
                        },
                        onGwentAction = { rowKind, pass ->
                            val handIdx = if (pass || currentPlayState.playerHand.isEmpty()) {
                                null
                            } else {
                                (currentPlayState.selectedHandIndexForTwist ?: 0)
                                    .coerceIn(0, currentPlayState.playerHand.lastIndex)
                            }
                            playState = OnDemandClientRuntimeReducer.playGwentCardOrPass(
                                state = currentPlayState,
                                handIndex = handIdx,
                                rowKind = rowKind ?: 0,
                                passRound = pass
                            )
                        },
                        onRoguelikeEndTurn = {
                            playState = OnDemandClientRuntimeReducer.playRoguelikeCardOrEndTurn(
                                state = currentPlayState,
                                handIndex = null,
                                endTurn = true
                            )
                        }
                    )
                }

                ClientSessionHandDock(
                    playState = currentPlayState,
                    supportsElevation = supportsElevation,
                    onPlayCard = { idx, toBackRow, elevY ->
                        playState = OnDemandClientRuntimeReducer.playHandCardWithRules(
                            state = currentPlayState,
                            handIndex = idx,
                            toBackRow = toBackRow,
                            elevationY = elevY
                        )
                    },
                    onDrawCard = {
                        playState = ClientSessionPlayReducer.drawCard(currentPlayState)
                    },
                    onEndTurn = {
                        playState = OnDemandClientRuntimeReducer.endTurnWithRules(currentPlayState)
                    }
                )
            }
        }
    }
}
