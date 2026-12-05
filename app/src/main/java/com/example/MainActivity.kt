package com.example

import android.app.Application
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.AlignmentCheckReport
import com.example.data.BuiltInTcgCatalog
import com.example.data.CardTemplate
import com.example.data.DiscordApiService
import com.example.data.FederatedCardPack
import com.example.data.FirestoreGameEventLogService
import com.example.data.FirestoreGameStateManager
import com.example.data.GameBoardSyncService
import com.example.data.NexusHubBridgeService
import com.example.data.NexusTcgRepository
import com.example.data.RegistryAssetLoader
import com.example.data.StartupAlignmentChecker
import com.example.engine.CatalogBlueprint
import com.example.engine.ClientRenderSpaceMode
import com.example.engine.EphemeralClientSessionManager
import com.example.ui.components.AdaptiveGameTopHud
import com.example.ui.components.ClientSessionHandDock
import com.example.ui.components.ConfirmOpenClientWindowDialog
import com.example.ui.components.MultiSpaceClientViewport
import com.example.ui.components.PendingClientLaunchSelection
import com.example.ui.components.ThemedTabletopBackground
import com.example.ui.components.resolveGameClientSkin
import com.example.ui.screens.CardVaultAtlasScreen
import com.example.ui.screens.ClientLauncherScreen
import com.example.ui.screens.DiscordSettingsHubScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RadiantGold
import com.example.ui.theme.chameleonAccentFor
import com.example.viewmodel.NexusTcgViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

data class DeepLinkNavigationTarget(
    val section: NexusSection = NexusSection.LAUNCHER,
    val vaultSubTab: Int = 0,
    val discordSubTab: Int = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiscordApiService.init(this)
        val initialTarget = parseDeepLinkTarget(intent?.data)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                AppNavigation(initialTarget = initialTarget)
            }
        }
    }

    override fun onDestroy() {
        try {
            val swept = EphemeralClientSessionManager(cacheDir).sweepOrphanedSessionsOnStartup()
            if (swept > 0) {
                Log.i("MainActivity", "Auto-purged $swept ephemeral client session(s) on MainActivity.onDestroy.")
            }
        } catch (e: Exception) {
            Log.w("MainActivity", "Error auto-purging ephemeral cache on destroy", e)
        }
        super.onDestroy()
    }

    private fun parseDeepLinkTarget(uri: android.net.Uri?): DeepLinkNavigationTarget {
        if (uri == null || uri.scheme != "nexus-tcg-engine" || uri.host != "open") {
            return DeepLinkNavigationTarget()
        }
        val hubSync = uri.getQueryParameter("hubSync") == "1"
        val exportClient = uri.getQueryParameter("exportClientInfo") == "1"
        val fromCardMaker = uri.getQueryParameter("from").equals("tcgstudio", ignoreCase = true)
        if (hubSync || exportClient || fromCardMaker) {
            return DeepLinkNavigationTarget(section = NexusSection.VAULT, vaultSubTab = 4)
        }
        return when (uri.getQueryParameter("section")?.trim()?.lowercase().orEmpty()) {
            "vault", "decks", "atlas", "handshake" -> DeepLinkNavigationTarget(
                section = NexusSection.VAULT,
                vaultSubTab = if (uri.getQueryParameter("section") == "handshake") 4 else 0
            )
            "bridge", "discord", "discord_rp" -> DeepLinkNavigationTarget(NexusSection.BRIDGE, discordSubTab = 0)
            "settings" -> DeepLinkNavigationTarget(NexusSection.BRIDGE, discordSubTab = 1)
            else -> DeepLinkNavigationTarget(NexusSection.LAUNCHER)
        }
    }
}

/**
 * Lean 3-tab Base Launcher Navigation:
 * 1. Launcher (Universal Ephemeral Client Directory + Pinned 3D/2.5D/2D Unique TCG Client)
 * 2. Deck / Packs (Card Vault, 20-Color Atlas, Federated Packs & MPV Handshake)
 * 3. Bridge / Sync (Discord RP, Webhooks & Settings)
 */
enum class NexusSection(
    val routeId: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LAUNCHER(
        routeId = "launcher",
        labelResId = R.string.nav_launcher,
        selectedIcon = Icons.Filled.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports
    ),
    VAULT(
        routeId = "vault",
        labelResId = R.string.nav_deck_packs,
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style
    ),
    BRIDGE(
        routeId = "bridge",
        labelResId = R.string.nav_bridge_sync,
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups
    )
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
    initialTarget: DeepLinkNavigationTarget = DeepLinkNavigationTarget()
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isOfflineGuestMode by rememberSaveable { mutableStateOf(false) }
    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Commander"
            key(uid) {
                NexusTcgMainScreen(
                    currentUserId = uid,
                    currentUserName = displayName,
                    isOfflineMode = false,
                    onExitOfflineMode = {},
                    initialTarget = initialTarget
                )
            }
        }
        isOfflineGuestMode -> {
            key("local_offline_duelist") {
                NexusTcgMainScreen(
                    currentUserId = "local_offline_duelist",
                    currentUserName = "Offline Duelist",
                    isOfflineMode = true,
                    onExitOfflineMode = { isOfflineGuestMode = false },
                    initialTarget = initialTarget
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { isOfflineGuestMode = false },
                onContinueOffline = { isOfflineGuestMode = true }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexusTcgMainScreen(
    currentUserId: String,
    currentUserName: String,
    isOfflineMode: Boolean = false,
    onExitOfflineMode: () -> Unit = {},
    initialTarget: DeepLinkNavigationTarget = DeepLinkNavigationTarget()
) {
    val context = LocalContext.current
    remember(context) {
        DiscordApiService.init(context)
        true
    }

    val registryBundle = remember(context) { RegistryAssetLoader.loadAll(context) }

    val viewModel: NexusTcgViewModel = viewModel(
        key = "${currentUserId}_${if (isOfflineMode) "offline" else "cloud"}",
        factory = viewModelFactory {
            initializer {
                if (isOfflineMode) {
                    NexusTcgViewModel(
                        repository = null,
                        currentUserId = currentUserId,
                        currentUserName = currentUserName,
                        boardSyncService = null,
                        gameStateManager = null,
                        eventLogService = null,
                        isOfflineMode = true
                    )
                } else {
                    val app = checkNotNull(this[APPLICATION_KEY]) as Application
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    NexusTcgViewModel(
                        repository = NexusTcgRepository(db),
                        currentUserId = currentUserId,
                        currentUserName = currentUserName,
                        boardSyncService = GameBoardSyncService(db),
                        gameStateManager = FirestoreGameStateManager(db),
                        eventLogService = FirestoreGameEventLogService(db),
                        isOfflineMode = false
                    )
                }
            }
        }
    )

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentSection by rememberSaveable { mutableStateOf(initialTarget.section) }
    var vaultSubTab by rememberSaveable { mutableIntStateOf(initialTarget.vaultSubTab) }
    var discordSubTab by rememberSaveable { mutableIntStateOf(initialTarget.discordSubTab) }
    var localBannerMessage by remember { mutableStateOf<String?>(null) }

    val synthesizedCombos = remember { mutableStateListOf<CatalogBlueprint>() }
    val allBlueprints = remember(registryBundle.tcgCatalog, synthesizedCombos.size) {
        synthesizedCombos + registryBundle.tcgCatalog
    }
    var activeFormatBlueprint by remember {
        mutableStateOf(registryBundle.tcgCatalog.firstOrNull())
    }

    val pulledPacks = remember { mutableStateListOf<FederatedCardPack>() }
    val allCardPacks = remember(registryBundle.federatedCardPacks, pulledPacks.size) {
        pulledPacks + registryBundle.federatedCardPacks
    }

    var alignmentReport by remember { mutableStateOf<AlignmentCheckReport?>(null) }
    var pendingClientLaunch by remember { mutableStateOf<PendingClientLaunchSelection?>(null) }

    // Initialize local telemetry, local-files handshake status & sweep orphaned ephemeral sessions on startup
    LaunchedEffect(context) {
        viewModel.attachTelemetryContext(context)
        viewModel.attachEphemeralCacheRoot(context.cacheDir)
        viewModel.verifyLocalHandshake(context)
    }

    // Zero-permission Android SAF picker for attaching .lua / .txt / .json client scripts
    val scriptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            viewModel.attachLocalClientScriptsFromUri(context, uri)
        }
    }

    // Zero-permission SAF picker for mounting external .mpvtcg / .zip client packages (rules + scripts + 3D .obj)
    val externalPackagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            localBannerMessage = null
            viewModel.mountAndLaunchExternalClientPackageUri(context, uri)
        }
    }

    // Zero-permission SAF picker for importing local handshake-contract.json / card-pack JSON
    val localJsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            localBannerMessage = null
            viewModel.importLocalHandshakeUri(context, uri)
        }
    }

    // Zero-permission SAF CreateDocument launcher for exporting canonical Card Usage Report JSON
    val exportTelemetrySafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            localBannerMessage = null
            viewModel.exportTelemetryReportToUri(context, uri)
        }
    }

    // Zero-permission SAF CreateDocument launcher for exporting Local Handshake Contract JSON
    val exportContractSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            localBannerMessage = null
            viewModel.exportHandshakeContractToUri(context, uri, supportedFormatsCount = allBlueprints.size)
        }
    }

    val activeEphemeralSession by viewModel.activeEphemeralSession.collectAsStateWithLifecycle()
    val clientPlayState by viewModel.clientPlayState.collectAsStateWithLifecycle()
    val ephemeralDiskBytes by viewModel.ephemeralDiskBytes.collectAsStateWithLifecycle()
    val attachedExternalScripts by viewModel.attachedExternalScripts.collectAsStateWithLifecycle()
    val localHandshakeStatus by viewModel.localHandshakeStatus.collectAsStateWithLifecycle()

    val selectedBaseVariantId by viewModel.selectedBaseVariantId.collectAsStateWithLifecycle()
    val activeClientNode by viewModel.activeClientNode.collectAsStateWithLifecycle()
    val clientsState by viewModel.clientsState.collectAsStateWithLifecycle()
    val decksState by viewModel.decksState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val discordServersState by viewModel.discordServersState.collectAsStateWithLifecycle()
    val rpCharactersState by viewModel.rpCharactersState.collectAsStateWithLifecycle()
    val discordMessagesState by viewModel.discordMessagesState.collectAsStateWithLifecycle()
    val selectedDiscordServerId by viewModel.selectedDiscordServerId.collectAsStateWithLifecycle()
    val discordEnvSettings by viewModel.discordEnvSettings.collectAsStateWithLifecycle()
    val discordBridgeConfig by viewModel.discordBridgeConfig.collectAsStateWithLifecycle()
    val discordBroadcastHistory by viewModel.discordBroadcastHistory.collectAsStateWithLifecycle()
    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()
    val vmStatusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val telemetrySnapshot by viewModel.telemetrySnapshot.collectAsStateWithLifecycle()

    val chameleonAccent by animateColorAsState(
        targetValue = chameleonAccentFor(activeFormatBlueprint, selectedBaseVariantId),
        label = "chameleonAccent"
    )

    val sendUsageReportToCardMaker: () -> Unit = {
        val reportJson = telemetrySnapshot.toJsonString()
        val result = NexusHubBridgeService.sendUsageReportToCardMaker(context, reportJson)
        localBannerMessage = result.statusMessage
    }

    val activeBanner = localBannerMessage ?: vmStatusBanner
    val registeredClients = (clientsState as? UiState.Success)?.data.orEmpty()
    val availableDecksList = (decksState as? UiState.Success)?.data.orEmpty()
    val availableMatchesList = (matchesState as? UiState.Success)?.data.orEmpty()
    val currentActiveMatch = availableMatchesList.firstOrNull { it.id == activeMatchId }
        ?: availableMatchesList.firstOrNull()

    val mountedSession = activeEphemeralSession
    val mountedPlayState = clientPlayState
    val isGameSessionActive = mountedSession != null && mountedPlayState != null

    if (isGameSessionActive) {
        BackHandler {
            viewModel.closeActiveClientAndPurge()
        }
    } else if (currentSection != NexusSection.LAUNCHER) {
        BackHandler {
            currentSection = NexusSection.LAUNCHER
        }
    }

    MyApplicationTheme(baseVariantId = selectedBaseVariantId) {
        AnimatedContent(
            targetState = isGameSessionActive,
            transitionSpec = {
                (fadeIn(animationSpec = tween(320)) + scaleIn(initialScale = 0.96f, animationSpec = tween(320)))
                    .togetherWith(fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 1.03f, animationSpec = tween(220)))
            },
            label = "full_screen_game_morph"
        ) { inGameMode ->
            if (inGameMode && mountedSession != null && mountedPlayState != null) {
                val startingLife = remember(mountedSession.sessionId) {
                    mountedPlayState.playerLife.coerceAtLeast(1L)
                }
                val supportsElevation = ClientRenderSpaceMode.ARENA_3D in mountedSession.supportedRenderSpaces ||
                    ClientRenderSpaceMode.SPACE_2_5D in mountedSession.supportedRenderSpaces
                val activeSkin = remember(
                    mountedSession.clientId,
                    selectedBaseVariantId,
                    mountedSession.clientName,
                    mountedPlayState.activeManifest
                ) {
                    resolveGameClientSkin(
                        clientId = mountedSession.clientId,
                        variantId = selectedBaseVariantId,
                        displayName = mountedSession.clientName,
                        manifest = mountedPlayState.activeManifest ?: mountedSession.ruleManifest
                    )
                }

                var showGamePauseMenu by remember(mountedSession.sessionId) { mutableStateOf(false) }

                // Full-bleed edge-to-edge TCG tabletop — Material TopAppBar, NavBar & outer chrome hidden
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(activeSkin.boardBottomColor)
                        .testTag("ephemeral_client_session_host")
                ) {
                    ThemedTabletopBackground(
                        skin = activeSkin,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Authentic style-specific Top HUD with integrated Pause / Menu (☰) button
                            AdaptiveGameTopHud(
                                playState = mountedPlayState,
                                startingLife = startingLife,
                                skin = activeSkin,
                                onOpenMenu = { showGamePauseMenu = true },
                                hostName = mountedSession.clientName
                            )

                            // Live Themed Battlefield Viewport filling exact remaining height (ZERO vertical scrolling)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                MultiSpaceClientViewport(
                                    session = mountedSession,
                                    playState = mountedPlayState,
                                    ephemeralDiskBytes = ephemeralDiskBytes,
                                    onSwitchRenderSpace = { viewModel.switchClientRenderSpace(it) },
                                    onExitAndPurge = { viewModel.closeActiveClientAndPurge() },
                                    onSelectAttacker = { viewModel.clientSelectAttacker(it) },
                                    onResolveAttack = { attackerSlot, targetSlot ->
                                        viewModel.clientResolveAttack(attackerSlot, targetSlot)
                                    },
                                    onTogglePosture = { viewModel.clientTogglePosture(it) },
                                    onAdjustElevation3D = { slotId, deltaY ->
                                        viewModel.clientAdjustElevation3D(slotId, deltaY)
                                    },
                                    onTriggerTwistAction = { viewModel.clientTriggerTwistAction() },
                                    onGridCellTap = { row, col -> viewModel.clientPlaceOnGrid(row, col) },
                                    onSelectLane = { lane -> viewModel.clientPlayToLane(lane) },
                                    onGwentAction = { rowKind, pass -> viewModel.clientGwentAction(rowKind, pass) },
                                    onRoguelikeEndTurn = { viewModel.clientRoguelikeAction(endTurn = true) },
                                    onDrawCard = { viewModel.clientDrawCard() },
                                    onEndTurn = { viewModel.clientEndTurn() },
                                    isPauseMenuOpen = showGamePauseMenu,
                                    onPauseMenuOpenChange = { showGamePauseMenu = it },
                                    showBackground = false,
                                    skin = activeSkin,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Exact reserved height for idle hand dock so floating quick-action bar overlays without board shift
                            Spacer(modifier = Modifier.height(132.dp))
                        }

                        // Fanned Curved Hand Dock with Floating Quick-Action Bar overlaying cleanly above the bottom edge
                        ClientSessionHandDock(
                            playState = mountedPlayState,
                            supportsElevation = supportsElevation,
                            onPlayCard = { idx, toBackRow, elevY ->
                                viewModel.clientPlayHandCard(
                                    handIndex = idx,
                                    toBackRow = toBackRow,
                                    elevationY = elevY
                                )
                            },
                            onDrawCard = { viewModel.clientDrawCard() },
                            onEndTurn = { viewModel.clientEndTurn() },
                            skin = activeSkin,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color(0xFF070B14),
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (currentSection != NexusSection.LAUNCHER) {
                        Column {
                            TopAppBar(
                                title = {
                                    Column {
                                        Text(
                                            text = stringResource(id = R.string.app_name),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(
                                                        color = if (ephemeralDiskBytes == 0L) EmeraldReady else RadiantGold,
                                                        shape = CircleShape
                                                    )
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (currentSection == NexusSection.VAULT) {
                                                    "DECK VAULT & CARD ATLAS"
                                                } else {
                                                    "SOCIAL & COMMUNITY BRIDGE"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isOfflineMode) RadiantGold else chameleonAccent,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = {
                                            pendingClientLaunch = PendingClientLaunchSelection(
                                                client = activeClientNode,
                                                baseVariantId = selectedBaseVariantId,
                                                activeMatchId = activeMatchId,
                                                sourceLabel = "Separate Window"
                                            )
                                        },
                                        modifier = Modifier.testTag("open_active_client_window_top_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DesktopWindows,
                                            contentDescription = "Open Separate Client Window",
                                            tint = chameleonAccent
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isOfflineMode) {
                                                onExitOfflineMode()
                                            } else {
                                                signOut(credentialManager = credentialManager, scope = scope)
                                            }
                                        },
                                        modifier = Modifier.testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = if (isOfflineMode) {
                                                "Exit Offline Mode & Sign In"
                                            } else {
                                                stringResource(id = R.string.sign_out)
                                            },
                                            tint = if (isOfflineMode) RadiantGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color(0xFF0A0F1C)
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                chameleonAccent.copy(alpha = 0.72f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!isExpanded) {
                        Column(
                            modifier = Modifier.background(
                                Brush.verticalGradient(
                                    listOf(Color(0xF00B1120), Color(0xFF060A12))
                                )
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Transparent,
                                                ElectricCyan.copy(alpha = 0.65f),
                                                chameleonAccent.copy(alpha = 0.75f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp
                            ) {
                                NexusSection.entries.forEach { section ->
                                    val selected = currentSection == section
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentSection = section },
                                        icon = {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = if (selected) {
                                                    Modifier.drawBehind {
                                                        drawCircle(
                                                            brush = Brush.radialGradient(
                                                                listOf(
                                                                    chameleonAccent.copy(alpha = 0.42f),
                                                                    Color.Transparent
                                                                )
                                                            ),
                                                            radius = size.maxDimension * 0.95f
                                                        )
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                                                    contentDescription = stringResource(id = section.labelResId)
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(id = section.labelResId),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = chameleonAccent,
                                            selectedTextColor = Color.White,
                                            unselectedIconColor = Color(0xFF8393AD),
                                            unselectedTextColor = Color(0xFF8393AD),
                                            indicatorColor = chameleonAccent.copy(alpha = 0.20f)
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${section.routeId}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = Color(0xFF0A0F1C),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NexusSection.entries.forEach { section ->
                                val selected = currentSection == section
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentSection = section },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                                            contentDescription = stringResource(id = section.labelResId)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(id = section.labelResId),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = chameleonAccent,
                                        selectedTextColor = Color.White,
                                        unselectedIconColor = Color(0xFF8393AD),
                                        unselectedTextColor = Color(0xFF8393AD),
                                        indicatorColor = chameleonAccent.copy(alpha = 0.20f)
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${section.routeId}")
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(visible = activeBanner != null) {
                            activeBanner?.let { bannerText ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("status_banner"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            localBannerMessage = null
                                            viewModel.dismissBanner()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss Banner",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            when (currentSection) {
                                NexusSection.LAUNCHER -> {
                                    ClientLauncherScreen(
                                        catalogBlueprints = allBlueprints,
                                        federatedCardPacks = allCardPacks,
                                        ephemeralDiskBytes = ephemeralDiskBytes,
                                        attachedScriptCount = attachedExternalScripts.size,
                                        localHandshakeStatus = localHandshakeStatus,
                                        trackedCardStatCount = telemetrySnapshot.cards.size,
                                        onAttachLocalPackOrScripts = {
                                            scriptPickerLauncher.launch(arrayOf("*/*"))
                                        },
                                        onClearAttachedScripts = {
                                            viewModel.clearAttachedLocalScripts()
                                        },
                                        onMountExternalZipPackSaf = {
                                            externalPackagePickerLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                        },
                                        onLaunchUniqueTcg = { uniqueBp, pack ->
                                            activeFormatBlueprint = uniqueBp
                                            localBannerMessage = null
                                            viewModel.launchEphemeralClient(
                                                blueprint = uniqueBp,
                                                activePack = pack,
                                                fallbackClientId = "ULTIMATE_TCG_WIP",
                                                fallbackClientName = "Unique TCG Client",
                                                fallbackCategory = "FLAGSHIP_CUSTOM"
                                            )
                                        },
                                        onLaunchClientBlueprint = { bp, pack ->
                                            activeFormatBlueprint = bp
                                            localBannerMessage = null
                                            viewModel.launchEphemeralClient(
                                                blueprint = bp,
                                                activePack = pack
                                            )
                                        },
                                        onLaunchComboClient = { comboSpec ->
                                            localBannerMessage = null
                                            viewModel.launchComboClient(comboSpec)
                                        },
                                        onVerifyLocalHandshake = {
                                            viewModel.verifyLocalHandshake(context)
                                            localBannerMessage = viewModel.localHandshakeStatus.value.summary
                                        },
                                        onImportLocalJsonSaf = {
                                            localJsonImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        },
                                        onExportTelemetrySaf = {
                                            exportTelemetrySafLauncher.launch("card-usage-report.json")
                                        },
                                        onExportContractSaf = {
                                            exportContractSafLauncher.launch("handshake-contract.json")
                                        },
                                        onOpenOptionalCloudSync = {
                                            vaultSubTab = 4
                                            currentSection = NexusSection.VAULT
                                        },
                                        isOfflineMode = isOfflineMode,
                                        onAccountAction = {
                                            if (isOfflineMode) {
                                                onExitOfflineMode()
                                            } else {
                                                signOut(credentialManager = credentialManager, scope = scope)
                                            }
                                        }
                                    )
                                }

                                NexusSection.VAULT -> {
                                    CardVaultAtlasScreen(
                                        initialSubTab = vaultSubTab,
                                        selectedBaseVariantId = selectedBaseVariantId,
                                        decksState = decksState,
                                        federatedCardPacks = allCardPacks,
                                        customSynthesizedCombos = synthesizedCombos.toList(),
                                        alignmentReport = alignmentReport,
                                        onSelectBaseVariant = { viewModel.selectBaseVariant(it) },
                                        onCreateDeck = { deckName, baseId, tag, cardName, cost, atk, def, ability, atk21, def21, var21, codeStr21, codeVarExpr21 ->
                                            viewModel.createCustomDeckAndCard(
                                                deckName, baseId, tag, cardName, cost, atk, def, ability, atk21, def21, var21, codeStr21, codeVarExpr21
                                            )
                                        },
                                        onDeleteDeck = { viewModel.deleteDeck(it) },
                                        onBroadcastDeckToDiscord = { viewModel.broadcastDeckSummaryToDiscord(it) },
                                        onTestImportedCardOnTabletop = { card ->
                                            val parentPack = allCardPacks.firstOrNull { pack ->
                                                pack.cards.any { it.cardId == card.cardId && it.targetClientId == card.targetClientId }
                                            }
                                            val matchingBlueprint = allBlueprints.firstOrNull {
                                                it.id.equals(card.targetClientId, ignoreCase = true)
                                            } ?: allBlueprints.firstOrNull {
                                                it.id.equals("ULTIMATE_TCG_WIP", ignoreCase = true)
                                            }
                                            val template = CardTemplate(
                                                id = card.cardId,
                                                passcode = card.cardId.filter { it.isDigit() }.ifBlank { "89631139" },
                                                name = card.name,
                                                baseVariantId = card.targetClientId.ifBlank { selectedBaseVariantId },
                                                cardType = card.cardType,
                                                cost = 1,
                                                attack = card.atk21.toIntOrNull() ?: 3000,
                                                defense = card.def21.toIntOrNull() ?: 2500,
                                                attack21 = card.atk21,
                                                defense21 = card.def21,
                                                abilityText = "${card.pipCost} • ${card.ability}",
                                                artResId = null,
                                                cardOrigin = card.cardOrigin,
                                                linkedCanonCardId = card.linkedCanonCardId,
                                                splitOffSetId = parentPack?.splitOff?.splitOffId.orEmpty(),
                                                parentOfficialSetId = parentPack?.splitOff?.parentOfficialSetId.orEmpty(),
                                                pipCost = card.pipCost
                                            )
                                            viewModel.addImportedCardToHandAndTrack(template, currentActiveMatch)
                                            activeFormatBlueprint = matchingBlueprint
                                            viewModel.launchEphemeralClient(
                                                blueprint = matchingBlueprint,
                                                activePack = parentPack,
                                                fallbackClientId = card.targetClientId.ifBlank { "ULTIMATE_TCG_WIP" },
                                                fallbackClientName = matchingBlueprint?.name ?: "Unique TCG Client"
                                            )
                                        },
                                        onAddPulledCardPacks = { packs ->
                                            packs.forEach { pack ->
                                                if (pulledPacks.none { it.packId == pack.packId }) {
                                                    pulledPacks.add(0, pack)
                                                }
                                            }
                                        },
                                        onRerunStartupAlignment = {
                                            scope.launch {
                                                val fresh = StartupAlignmentChecker.runStartupCheck(
                                                    context = context,
                                                    forceShowEvenIfDismissed = true
                                                )
                                                alignmentReport = fresh
                                                localBannerMessage = fresh.summaryMessage
                                            }
                                        },
                                        onStatusMessage = { localBannerMessage = it },
                                        telemetrySnapshot = telemetrySnapshot,
                                        onSendUsageReportToCardMaker = sendUsageReportToCardMaker,
                                        onArchiveResetTelemetry = {
                                            viewModel.archiveAndResetTelemetry()
                                            localBannerMessage = "Archived & reset local Card Usage Telemetry counters."
                                        }
                                    )
                                }

                                NexusSection.BRIDGE -> {
                                    DiscordSettingsHubScreen(
                                        initialSubTab = discordSubTab,
                                        selectedBaseVariantId = selectedBaseVariantId,
                                        signedInAccountLabel = currentUserName,
                                        catalogBlueprints = allBlueprints,
                                        loadedMatchCards = allCardPacks.flatMap { it.cards },
                                        botsDirectory = registryBundle.bots,
                                        discordServersState = discordServersState,
                                        rpCharactersState = rpCharactersState,
                                        discordMessagesState = discordMessagesState,
                                        selectedDiscordServerId = selectedDiscordServerId,
                                        discordEnvSettings = discordEnvSettings,
                                        discordBridgeConfig = discordBridgeConfig,
                                        discordBroadcastHistory = discordBroadcastHistory,
                                        activeMatch = currentActiveMatch,
                                        availableDecks = availableDecksList,
                                        onSelectServer = { viewModel.selectDiscordServer(it) },
                                        onJoinOrAddServer = { guildId, sName, chanId, chanName, baseId, lore ->
                                            viewModel.joinOrAddDiscordServer(guildId, sName, chanId, chanName, baseId, lore)
                                        },
                                        onDiscoverBotGuilds = { viewModel.discoverLiveDiscordBotGuilds() },
                                        onReviewAndSyncMessages = { viewModel.reviewAndSyncChannelMessages(it) },
                                        onToggleServerConnection = { viewModel.toggleDiscordServerConnection(it) },
                                        onDeleteServer = { viewModel.deleteDiscordServer(it) },
                                        onCreateCharacter = { cName, cTitle, faction, baseId, sigCard, sigCode21, lp21, prompt, catchphrase, chant ->
                                            viewModel.createRpCharacter(
                                                cName, cTitle, faction, baseId, sigCard, sigCode21, lp21, prompt, catchphrase, chant
                                            )
                                        },
                                        onActivateCharacter = { viewModel.activateRpCharacter(it) },
                                        onUpdateCharacterLp21 = { char, newLp -> viewModel.updateCharacterLp21(char, newLp) },
                                        onDeleteCharacter = { viewModel.deleteRpCharacter(it) },
                                        onSendRoleplayMessage = { srv, char, asChar, content, summary, mType ->
                                            viewModel.sendDiscordRoleplayMessage(srv, char, asChar, content, summary, mType)
                                        },
                                        onTriggerCharacterQuickAct = { srv, char, actType ->
                                            viewModel.triggerCharacterQuickAct(srv, char, actType)
                                        },
                                        onToggleMessageReviewed = { viewModel.toggleDiscordMessageReviewed(it) },
                                        onDeleteMessage = { viewModel.deleteDiscordMessage(it) },
                                        onUpdateBridgeConfig = { channel, autoStart, autoWinner, autoDeck ->
                                            viewModel.updateDiscordBridgeConfig(channel, autoStart, autoWinner, autoDeck)
                                        },
                                        onBroadcastGameStart = { match, deck -> viewModel.broadcastGameStartToDiscord(match = match, deck = deck) },
                                        onBroadcastDeckSummary = { deck -> viewModel.broadcastDeckSummaryToDiscord(deck = deck) },
                                        onBroadcastMatchWinner = { match, winnerOverride, deck ->
                                            viewModel.broadcastMatchWinnerToDiscord(match = match, winnerNameOverride = winnerOverride, deck = deck)
                                        },
                                        onToggleDiscordIntegration = { viewModel.setDiscordIntegrationEnabled(it) },
                                        onSaveDiscordEnvCredentials = { token, webhook, clientId, enabled ->
                                            viewModel.saveDiscordEnvCredentials(token, webhook, clientId, enabled)
                                        },
                                        onResetToBuildConfigDefaults = { viewModel.resetDiscordEnvToBuildConfig() },
                                        onTestDiscordConnection = { viewModel.testDiscordEnvConnection() },
                                        onOpenHandshakeArea = {
                                            vaultSubTab = 4
                                            currentSection = NexusSection.VAULT
                                        },
                                        onStatusMessage = { localBannerMessage = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            pendingClientLaunch?.let { selection ->
                ConfirmOpenClientWindowDialog(
                    selection = selection,
                    onDismissKeepInHub = { pendingClientLaunch = null },
                    onConfirmOpenNewWindow = { openAdjacent, openSeparateTask ->
                        pendingClientLaunch = null
                        if (selection.client != null) {
                            viewModel.selectClientAndSwitchSystem(selection.client)
                        } else {
                            viewModel.selectBaseVariant(selection.baseVariantId)
                        }
                        ClientWindowLauncher.openClientSystemWindow(
                            context = context,
                            client = selection.client,
                            baseVariantId = selection.baseVariantId,
                            activeMatchId = selection.activeMatchId,
                            openInAdjacentWindow = openAdjacent,
                            openAsSeparateDocumentTask = openSeparateTask
                        )
                    },
                    onConfirmOpenExternalApp = { targetUri ->
                        pendingClientLaunch = null
                        ClientWindowLauncher.openExternalOrSeparateWindow(
                            context = context,
                            uriString = targetUri,
                            fallbackClient = selection.client,
                            fallbackBaseVariantId = selection.baseVariantId
                        )
                    }
                )
            }
        }
            }
        }
    }
}
