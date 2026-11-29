package com.example.engine

import android.util.Log
import com.example.data.BuiltInTcgCatalog
import com.example.data.FederatedCardPack
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

enum class ClientRenderSpaceMode(val label: String) {
    PLAYMAT_2D("2D Playmat"),
    SPACE_2_5D("2.5D Space"),
    ARENA_3D("3D Space")
}

enum class ClientScriptFormat(val extension: String) {
    LUA_EDOPRO(".lua"),
    TXT_MTG_FORGE(".txt"),
    JSON_TCG_STUDIO(".json")
}

data class LoadedCardScriptHandle(
    val cardId: String,
    val cardName: String,
    val scriptFormat: ClientScriptFormat,
    val tempFilePath: String,
    val byteSize: Long,
    val parsedDirectives: List<String> = emptyList()
)

data class EphemeralClientSession(
    val sessionId: String,
    val clientId: String,
    val clientName: String,
    val clientCategory: String,
    val sessionDirPath: String,
    val supportedRenderSpaces: Set<ClientRenderSpaceMode>,
    val activeRenderSpace: ClientRenderSpaceMode,
    val loadedScripts: List<LoadedCardScriptHandle>,
    val totalTempBytes: Long,
    val mountedAtEpochMs: Long,
    val ruleManifest: ClientRuleManifest = ClientRuleManifestResolver.resolveManifest(clientId, clientName, null),
    val mountedObjMeshes: Map<String, LoadedObjMesh3D> = emptyMap()
)

/**
 * Manages ephemeral on-demand TCG client sessions stored strictly under
 * `<cacheRootDir>/ephemeral_clients/<sessionId>/`.
 *
 * Guarantees:
 * - At most ONE client session is mounted at any moment.
 * - Closing a client or switching clients recursively purges the previous session directory to 0 bytes.
 * - `sweepOrphanedSessionsOnStartup()` wipes any leftover crash/kill temp folders on app boot.
 */
class EphemeralClientSessionManager(
    private val cacheRootDir: File
) {
    private val ephemeralRoot: File = File(cacheRootDir, EPHEMERAL_ROOT_FOLDER)
    private val sessionSequence = AtomicInteger(0)

    @Volatile
    private var activeSession: EphemeralClientSession? = null

    fun getActiveSession(): EphemeralClientSession? = activeSession

    /**
     * Recursively deletes any leftover session directories under `cacheDir/ephemeral_clients/`
     * from previous crashed or killed runs so idle disk usage is guaranteed 0 bytes.
     */
    fun sweepOrphanedSessionsOnStartup(): Int {
        activeSession = null
        if (!ephemeralRoot.exists()) return 0
        val children = ephemeralRoot.listFiles().orEmpty()
        var deletedCount = 0
        for (child in children) {
            try {
                if (child.deleteRecursively()) {
                    deletedCount++
                } else {
                    safeLogWarn("Failed to delete orphaned ephemeral session path: ${child.absolutePath}")
                }
            } catch (e: Exception) {
                safeLogWarn("Error deleting orphaned ephemeral session: ${child.absolutePath}", e)
            }
        }
        try {
            if (ephemeralRoot.exists() && ephemeralRoot.listFiles().isNullOrEmpty()) {
                ephemeralRoot.delete()
            }
        } catch (e: Exception) {
            safeLogWarn("Error removing empty ephemeral root directory", e)
        }
        return deletedCount
    }

    /**
     * Purges any previously active session, creates a fresh ephemeral session directory,
     * writes ONLY this client's lightweight manifest and needed card scripts, parses script
     * directives, and calculates exact disk usage in bytes.
     */
    fun mountClientSession(
        clientId: String,
        clientName: String,
        clientCategory: String,
        blueprint: CatalogBlueprint?,
        activePack: FederatedCardPack?,
        externalScriptFiles: Map<String, ByteArray> = emptyMap()
    ): EphemeralClientSession {
        closeAndPurgeActiveSession()

        val mountedAt = System.currentTimeMillis()
        val safeClientSlug = sanitizeSlug(clientId.ifBlank { "client" })
        val sessionId = "${safeClientSlug}_${mountedAt}_${sessionSequence.incrementAndGet()}"
        val sessionDir = File(ephemeralRoot, sessionId)
        val scriptsDir = File(sessionDir, "scripts")
        if (!scriptsDir.mkdirs() && !scriptsDir.exists()) {
            safeLogWarn("Could not pre-create ephemeral scripts directory: ${scriptsDir.absolutePath}")
        }

        val supportedSpaces = resolveSupportedRenderSpaces(
            clientId = clientId,
            clientName = clientName,
            clientCategory = clientCategory,
            blueprint = blueprint
        )
        val defaultSpace = resolveDefaultRenderSpace(
            clientId = clientId,
            clientName = clientName,
            clientCategory = clientCategory,
            supportedSpaces = supportedSpaces
        )
        val defaultFormat = resolveScriptFormat(
            clientId = clientId,
            clientName = clientName,
            blueprint = blueprint
        )

        val scriptHandles = mutableListOf<LoadedCardScriptHandle>()

        if (externalScriptFiles.isNotEmpty()) {
            externalScriptFiles.entries.forEachIndexed { idx, (rawFileName, bytes) ->
                val format = inferScriptFormatFromFilename(rawFileName, defaultFormat)
                val baseName = sanitizeSlug(rawFileName.substringAfterLast('/').substringBeforeLast('.'))
                    .ifBlank { "ext_card_${idx + 1}" }
                val fileName = "$baseName${format.extension}"
                val targetFile = File(scriptsDir, fileName)
                try {
                    targetFile.writeBytes(bytes)
                    val contentText = bytes.toString(Charsets.UTF_8)
                    scriptHandles.add(
                        LoadedCardScriptHandle(
                            cardId = baseName,
                            cardName = rawFileName.substringAfterLast('/').substringBeforeLast('.').ifBlank { baseName },
                            scriptFormat = format,
                            tempFilePath = targetFile.absolutePath,
                            byteSize = targetFile.length(),
                            parsedDirectives = parseScriptDirectives(format, contentText)
                        )
                    )
                } catch (e: Exception) {
                    safeLogWarn("Failed writing external script $rawFileName into ephemeral session", e)
                }
            }
        } else {
            val sourcePackCards = activePack?.cards?.take(12).orEmpty()
            if (sourcePackCards.isNotEmpty()) {
                sourcePackCards.forEachIndexed { idx, card ->
                    val safeCardSlug = sanitizeSlug(card.cardId.ifBlank { "pack_card_${idx + 1}" })
                    val scriptText = generateCompactCardScript(
                        format = defaultFormat,
                        cardId = card.cardId,
                        cardName = card.name,
                        atk = card.atk21,
                        def = card.def21,
                        pipCost = card.pipCost,
                        ability = card.ability,
                        supports3D = ClientRenderSpaceMode.ARENA_3D in supportedSpaces
                    )
                    writeCardScriptHandle(
                        scriptsDir = scriptsDir,
                        fileSlug = safeCardSlug,
                        cardId = card.cardId,
                        cardName = card.name,
                        format = defaultFormat,
                        scriptText = scriptText
                    )?.let { scriptHandles.add(it) }
                }
            } else {
                val mappedVariantId = mapClientToBuiltInVariant(clientId, clientName, defaultFormat)
                val starterCards = BuiltInTcgCatalog.cardsForVariant(mappedVariantId).take(8)
                starterCards.forEachIndexed { idx, card ->
                    val safeCardSlug = sanitizeSlug(card.passcode.ifBlank { card.id.ifBlank { "card_${idx + 1}" } })
                    val scriptText = generateCompactCardScript(
                        format = defaultFormat,
                        cardId = card.passcode.ifBlank { card.id },
                        cardName = card.name,
                        atk = card.attack21,
                        def = card.defense21,
                        pipCost = card.pipCost,
                        ability = card.abilityText,
                        supports3D = ClientRenderSpaceMode.ARENA_3D in supportedSpaces
                    )
                    writeCardScriptHandle(
                        scriptsDir = scriptsDir,
                        fileSlug = safeCardSlug,
                        cardId = card.id,
                        cardName = card.name,
                        format = defaultFormat,
                        scriptText = scriptText
                    )?.let { scriptHandles.add(it) }
                }
            }
        }

        val resolvedManifest = ClientRuleManifestResolver.resolveManifest(
            clientId = clientId,
            clientName = clientName,
            blueprint = blueprint
        )

        // Write lightweight client_manifest.json for this mounted session only
        val manifestFile = File(sessionDir, "client_manifest.json")
        try {
            val spacesJson = supportedSpaces.joinToString(", ") { "\"${escapeJson(it.name)}\"" }
            val manifestText = buildString {
                appendLine("{")
                appendLine("  \"sessionId\": \"${escapeJson(sessionId)}\",")
                appendLine("  \"clientId\": \"${escapeJson(clientId)}\",")
                appendLine("  \"clientName\": \"${escapeJson(clientName)}\",")
                appendLine("  \"clientCategory\": \"${escapeJson(clientCategory)}\",")
                appendLine("  \"scriptFormat\": \"${escapeJson(defaultFormat.name)}\",")
                appendLine("  \"activeRenderSpace\": \"${escapeJson(defaultSpace.name)}\",")
                appendLine("  \"supportedRenderSpaces\": [$spacesJson],")
                appendLine("  \"boardArchetype\": \"${escapeJson(blueprint?.boardArchetype ?: "multi-lane-arena")}\",")
                appendLine("  \"boardMode\": \"${resolvedManifest.boardMode.name}\",")
                appendLine("  \"economyRule\": \"${resolvedManifest.economy.name}\",")
                appendLine("  \"combatRule\": \"${resolvedManifest.combat.name}\",")
                appendLine("  \"mountedAtEpochMs\": $mountedAt,")
                appendLine("  \"scriptCount\": ${scriptHandles.size}")
                append("}")
            }
            manifestFile.writeText(manifestText, Charsets.UTF_8)
        } catch (e: Exception) {
            safeLogWarn("Failed writing ephemeral client_manifest.json", e)
        }

        // Write executable client_rules.json for this mounted session (auto-purged on close)
        val rulesFile = File(sessionDir, CLIENT_RULES_FILE_NAME)
        try {
            rulesFile.writeText(resolvedManifest.toJsonString(), Charsets.UTF_8)
        } catch (e: Exception) {
            safeLogWarn("Failed writing ephemeral $CLIENT_RULES_FILE_NAME", e)
        }

        val realBytes = computeDirectoryBytes(sessionDir)
        val mounted = EphemeralClientSession(
            sessionId = sessionId,
            clientId = clientId,
            clientName = clientName,
            clientCategory = clientCategory,
            sessionDirPath = sessionDir.absolutePath,
            supportedRenderSpaces = supportedSpaces,
            activeRenderSpace = defaultSpace,
            loadedScripts = scriptHandles,
            totalTempBytes = realBytes,
            mountedAtEpochMs = mountedAt,
            ruleManifest = resolvedManifest
        )
        activeSession = mounted
        return mounted
    }

    /**
     * Purges any previously active session, creates `cacheDir/ephemeral_clients/combo_<id>_<ts>/`,
     * writes `combo_manifest.json`, `client_rules.json`, and ONLY the needed ephemeral script files.
     * Guaranteed 100% recursive deletion on [closeAndPurgeActiveSession].
     */
    fun mountComboClientSession(
        spec: ComboClientSpec,
        activePack: FederatedCardPack? = null
    ): EphemeralClientSession {
        closeAndPurgeActiveSession()

        val mountedAt = System.currentTimeMillis()
        val safeComboSlug = sanitizeSlug(spec.comboId.ifBlank { "combo" })
        val sessionId = "combo_${safeComboSlug}_${mountedAt}_${sessionSequence.incrementAndGet()}"
        val sessionDir = File(ephemeralRoot, sessionId)
        val scriptsDir = File(sessionDir, "scripts")
        if (!scriptsDir.mkdirs() && !scriptsDir.exists()) {
            safeLogWarn("Could not pre-create combo ephemeral scripts dir: ${scriptsDir.absolutePath}")
        }

        val ruleManifest = ComboClientComposer.toRuleManifest(spec)
        val supportedSpaces = spec.supportedRenderSpaces.ifEmpty {
            setOf(ClientRenderSpaceMode.PLAYMAT_2D, ClientRenderSpaceMode.SPACE_2_5D)
        }
        val defaultSpace = when {
            ClientRenderSpaceMode.ARENA_3D in supportedSpaces && spec.boardMode == ClientBoardMode.STANDARD_ROWS ->
                ClientRenderSpaceMode.SPACE_2_5D
            ClientRenderSpaceMode.SPACE_2_5D in supportedSpaces -> ClientRenderSpaceMode.SPACE_2_5D
            else -> ClientRenderSpaceMode.PLAYMAT_2D
        }
        val scriptFormat = ClientScriptFormat.JSON_TCG_STUDIO
        val scriptHandles = mutableListOf<LoadedCardScriptHandle>()

        val sourceCards = activePack?.cards?.take(10).orEmpty()
        if (sourceCards.isNotEmpty()) {
            sourceCards.forEachIndexed { idx, card ->
                val slug = sanitizeSlug(card.cardId.ifBlank { "combo_card_${idx + 1}" })
                val scriptText = generateCompactCardScript(
                    format = scriptFormat,
                    cardId = card.cardId,
                    cardName = card.name,
                    atk = card.atk21,
                    def = card.def21,
                    pipCost = card.pipCost,
                    ability = card.ability,
                    supports3D = ClientRenderSpaceMode.ARENA_3D in supportedSpaces
                )
                writeCardScriptHandle(
                    scriptsDir = scriptsDir,
                    fileSlug = slug,
                    cardId = card.cardId,
                    cardName = card.name,
                    format = scriptFormat,
                    scriptText = scriptText
                )?.let { scriptHandles.add(it) }
            }
        } else {
            val starterCards = BuiltInTcgCatalog.cardsForVariant("HYBRID_FORGE_EDOPRO_MIX").take(8)
            starterCards.forEachIndexed { idx, card ->
                val slug = sanitizeSlug(card.passcode.ifBlank { card.id.ifBlank { "combo_card_${idx + 1}" } })
                val scriptText = generateCompactCardScript(
                    format = scriptFormat,
                    cardId = card.passcode.ifBlank { card.id },
                    cardName = card.name,
                    atk = card.attack21,
                    def = card.defense21,
                    pipCost = card.pipCost,
                    ability = card.abilityText,
                    supports3D = ClientRenderSpaceMode.ARENA_3D in supportedSpaces
                )
                writeCardScriptHandle(
                    scriptsDir = scriptsDir,
                    fileSlug = slug,
                    cardId = card.id,
                    cardName = card.name,
                    format = scriptFormat,
                    scriptText = scriptText
                )?.let { scriptHandles.add(it) }
            }
        }

        try {
            File(sessionDir, COMBO_MANIFEST_FILE_NAME).writeText(spec.toJsonString(), Charsets.UTF_8)
        } catch (e: Exception) {
            safeLogWarn("Failed writing ephemeral $COMBO_MANIFEST_FILE_NAME", e)
        }
        try {
            File(sessionDir, CLIENT_RULES_FILE_NAME).writeText(ruleManifest.toJsonString(), Charsets.UTF_8)
        } catch (e: Exception) {
            safeLogWarn("Failed writing ephemeral $CLIENT_RULES_FILE_NAME for combo", e)
        }

        val realBytes = computeDirectoryBytes(sessionDir)
        val mounted = EphemeralClientSession(
            sessionId = sessionId,
            clientId = spec.comboId,
            clientName = spec.comboName,
            clientCategory = "USER_HYBRID",
            sessionDirPath = sessionDir.absolutePath,
            supportedRenderSpaces = supportedSpaces,
            activeRenderSpace = defaultSpace,
            loadedScripts = scriptHandles,
            totalTempBytes = realBytes,
            mountedAtEpochMs = mountedAt,
            ruleManifest = ruleManifest
        )
        activeSession = mounted
        return mounted
    }

    /**
     * Purges any previously active session, extracts an external `.mpvtcg` / `.zip` package
     * into `cacheDir/ephemeral_clients/ext_<slug>_<ts>/` with strict ZIP Slip & zip-bomb guards,
     * mounts any `.obj` 3D meshes, custom `client_rules.json`, and scripts, and returns both
     * the live [EphemeralClientSession] and [MountedExternalClientPackage].
     */
    fun mountExternalClientPackage(
        packageName: String,
        zipBytes: ByteArray,
        fallbackClientId: String = "ULTIMATE_TCG_WIP",
        fallbackClientName: String = "External 3D TCG Client"
    ): Pair<EphemeralClientSession, MountedExternalClientPackage> {
        closeAndPurgeActiveSession()

        val mountedAt = System.currentTimeMillis()
        val safePkgSlug = sanitizeSlug(packageName.substringBeforeLast('.').ifBlank { "external_pack" })
        val sessionId = "ext_${safePkgSlug}_${mountedAt}_${sessionSequence.incrementAndGet()}"
        val sessionDir = File(ephemeralRoot, sessionId)
        val extracted = ExternalClientPackageLoader.extractPackageToEphemeralDir(
            packageName = packageName,
            zipBytes = zipBytes,
            targetDir = sessionDir
        )

        val resolvedManifest = extracted.customManifest ?: ClientRuleManifestResolver.resolveManifest(
            clientId = fallbackClientId,
            clientName = packageName.substringBeforeLast('.').ifBlank { fallbackClientName },
            blueprint = null
        )

        val rulesFile = File(sessionDir, CLIENT_RULES_FILE_NAME)
        if (!rulesFile.exists()) {
            try {
                rulesFile.writeText(resolvedManifest.toJsonString(), Charsets.UTF_8)
            } catch (e: Exception) {
                safeLogWarn("Failed writing fallback $CLIENT_RULES_FILE_NAME for external package", e)
            }
        }

        val scriptHandles = extracted.scriptFiles.entries.mapIndexed { idx, (relPath, bytes) ->
            val fmt = inferScriptFormatFromFilename(relPath, ClientScriptFormat.JSON_TCG_STUDIO)
            val baseName = relPath.substringAfterLast('/').substringBeforeLast('.').ifBlank { "ext_script_${idx + 1}" }
            LoadedCardScriptHandle(
                cardId = sanitizeSlug(baseName),
                cardName = baseName,
                scriptFormat = fmt,
                tempFilePath = File(sessionDir, relPath).absolutePath,
                byteSize = bytes.size.toLong(),
                parsedDirectives = parseScriptDirectives(fmt, bytes.toString(Charsets.UTF_8))
            )
        }

        val has3DMeshes = extracted.loadedObjMeshes.isNotEmpty()
        val supportedSpaces = setOf(
            ClientRenderSpaceMode.PLAYMAT_2D,
            ClientRenderSpaceMode.SPACE_2_5D,
            ClientRenderSpaceMode.ARENA_3D
        )
        val defaultSpace = if (has3DMeshes && resolvedManifest.boardMode == ClientBoardMode.STANDARD_ROWS) {
            ClientRenderSpaceMode.ARENA_3D
        } else {
            ClientRenderSpaceMode.SPACE_2_5D
        }

        val realBytes = computeDirectoryBytes(sessionDir)
        val mounted = EphemeralClientSession(
            sessionId = sessionId,
            clientId = resolvedManifest.clientId,
            clientName = resolvedManifest.clientName,
            clientCategory = "EXTERNAL_PACKAGE",
            sessionDirPath = sessionDir.absolutePath,
            supportedRenderSpaces = supportedSpaces,
            activeRenderSpace = defaultSpace,
            loadedScripts = scriptHandles,
            totalTempBytes = realBytes,
            mountedAtEpochMs = mountedAt,
            ruleManifest = resolvedManifest,
            mountedObjMeshes = extracted.loadedObjMeshes
        )
        activeSession = mounted
        return mounted to extracted
    }

    fun switchActiveRenderSpace(mode: ClientRenderSpaceMode): EphemeralClientSession? {
        val current = activeSession ?: return null
        if (mode !in current.supportedRenderSpaces) return current
        val updated = current.copy(activeRenderSpace = mode)
        activeSession = updated
        return updated
    }

    /**
     * Recursively deletes the active session's temp directory and verifies 0 bytes remain.
     */
    fun closeAndPurgeActiveSession(): Boolean {
        val current = activeSession
        activeSession = null
        if (current == null) return true
        val sessionDir = File(current.sessionDirPath)
        val purged = try {
            if (sessionDir.exists()) {
                sessionDir.deleteRecursively()
            } else {
                true
            }
        } catch (e: Exception) {
            safeLogWarn("Error purging ephemeral session dir: ${sessionDir.absolutePath}", e)
            false
        }
        try {
            if (ephemeralRoot.exists() && ephemeralRoot.listFiles().isNullOrEmpty()) {
                ephemeralRoot.delete()
            }
        } catch (e: Exception) {
            safeLogWarn("Error cleaning empty ephemeral root dir", e)
        }
        return purged && !sessionDir.exists()
    }

    /**
     * Walks `cacheDir/ephemeral_clients` and sums actual file lengths on disk.
     * Returns `0L` when idle in the Base Launcher.
     */
    fun getCurrentEphemeralDiskBytes(): Long = computeDirectoryBytes(ephemeralRoot)

    private fun writeCardScriptHandle(
        scriptsDir: File,
        fileSlug: String,
        cardId: String,
        cardName: String,
        format: ClientScriptFormat,
        scriptText: String
    ): LoadedCardScriptHandle? {
        val prefix = if (format == ClientScriptFormat.LUA_EDOPRO && !fileSlug.startsWith("c")) "c" else ""
        val targetFile = File(scriptsDir, "$prefix$fileSlug${format.extension}")
        return try {
            targetFile.writeText(scriptText, Charsets.UTF_8)
            LoadedCardScriptHandle(
                cardId = cardId,
                cardName = cardName,
                scriptFormat = format,
                tempFilePath = targetFile.absolutePath,
                byteSize = targetFile.length(),
                parsedDirectives = parseScriptDirectives(format, scriptText)
            )
        } catch (e: Exception) {
            safeLogWarn("Failed writing ephemeral card script: ${targetFile.absolutePath}", e)
            null
        }
    }

    private fun computeDirectoryBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return try {
            dir.walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }
        } catch (e: Exception) {
            safeLogWarn("Error computing ephemeral directory bytes for ${dir.absolutePath}", e)
            0L
        }
    }

    companion object {
        private const val TAG = "EphemeralSessionMgr"
        const val EPHEMERAL_ROOT_FOLDER = "ephemeral_clients"
        const val CLIENT_RULES_FILE_NAME = "client_rules.json"
        const val COMBO_MANIFEST_FILE_NAME = "combo_manifest.json"

        fun sanitizeSlug(raw: String): String =
            raw.lowercase()
                .replace(Regex("[^a-z0-9_]+"), "_")
                .trim('_')
                .take(40)
                .ifBlank { "session" }

        fun resolveSupportedRenderSpaces(
            clientId: String,
            clientName: String,
            clientCategory: String,
            blueprint: CatalogBlueprint?
        ): Set<ClientRenderSpaceMode> {
            val combined = "$clientId $clientName $clientCategory ${blueprint?.boardArchetype.orEmpty()}".uppercase()
            val isUniqueFlagship = clientId.equals("ULTIMATE_TCG_WIP", ignoreCase = true) ||
                clientCategory.equals("FLAGSHIP_CUSTOM", ignoreCase = true) ||
                combined.contains("UNIQUE_TCG") ||
                combined.contains("UNIQUE TCG")
            val is3DTacticalClient = clientCategory.equals("TCG_VIDEO_GAME", ignoreCase = true) ||
                blueprint?.boardArchetype.equals("tactical-grid", ignoreCase = true) ||
                combined.contains("ROSES") ||
                combined.contains("CAPSULE") ||
                combined.contains("BAKUGAN") ||
                combined.contains("SOLID_VISION") ||
                combined.contains("SOLID VISION") ||
                combined.contains("CROSS_DUEL") ||
                combined.contains("HYBRID_FORGE_EDOPRO")

            return if (isUniqueFlagship || is3DTacticalClient) {
                setOf(
                    ClientRenderSpaceMode.PLAYMAT_2D,
                    ClientRenderSpaceMode.SPACE_2_5D,
                    ClientRenderSpaceMode.ARENA_3D
                )
            } else {
                setOf(
                    ClientRenderSpaceMode.PLAYMAT_2D,
                    ClientRenderSpaceMode.SPACE_2_5D
                )
            }
        }

        fun resolveDefaultRenderSpace(
            clientId: String,
            clientName: String,
            clientCategory: String,
            supportedSpaces: Set<ClientRenderSpaceMode>
        ): ClientRenderSpaceMode {
            val isUniqueFlagship = clientId.equals("ULTIMATE_TCG_WIP", ignoreCase = true) ||
                clientCategory.equals("FLAGSHIP_CUSTOM", ignoreCase = true) ||
                clientName.contains("Unique", ignoreCase = true)
            return when {
                isUniqueFlagship && ClientRenderSpaceMode.SPACE_2_5D in supportedSpaces ->
                    ClientRenderSpaceMode.SPACE_2_5D
                ClientRenderSpaceMode.ARENA_3D in supportedSpaces ->
                    ClientRenderSpaceMode.SPACE_2_5D
                else -> ClientRenderSpaceMode.PLAYMAT_2D
            }
        }

        fun resolveScriptFormat(
            clientId: String,
            clientName: String,
            blueprint: CatalogBlueprint?
        ): ClientScriptFormat {
            val probe = "$clientId $clientName ${blueprint?.upstreamRepoUrl.orEmpty()}".uppercase()
            return when {
                probe.contains("ULTIMATE_TCG") || probe.contains("UNIQUE_TCG") || probe.contains("UNIQUE TCG") ->
                    ClientScriptFormat.JSON_TCG_STUDIO
                probe.contains("EDOPRO") || probe.contains("YGO") || probe.contains("YU-GI-OH") ||
                    probe.contains("YUGIOH") || probe.contains("OMEGA") || probe.contains("DUEL_LINKS") ||
                    probe.contains("MASTER_DUEL") || probe.contains("DUELINGBOOK") ->
                    ClientScriptFormat.LUA_EDOPRO
                probe.contains("FORGE") || probe.contains("MTG") || probe.contains("MAGIC") ||
                    probe.contains("XMAGE") || probe.contains("COCKATRICE") ->
                    ClientScriptFormat.TXT_MTG_FORGE
                else -> ClientScriptFormat.JSON_TCG_STUDIO
            }
        }

        fun inferScriptFormatFromFilename(
            fileName: String,
            fallback: ClientScriptFormat
        ): ClientScriptFormat {
            val lower = fileName.lowercase()
            return when {
                lower.endsWith(".lua") -> ClientScriptFormat.LUA_EDOPRO
                lower.endsWith(".txt") || lower.endsWith(".dck") -> ClientScriptFormat.TXT_MTG_FORGE
                lower.endsWith(".json") -> ClientScriptFormat.JSON_TCG_STUDIO
                else -> fallback
            }
        }

        fun parseScriptDirectives(format: ClientScriptFormat, text: String): List<String> {
            val directives = mutableListOf<String>()
            if (format == ClientScriptFormat.JSON_TCG_STUDIO) {
                val keys = listOf("effect", "atk", "def", "zone", "space3D", "pipCost")
                keys.forEach { key ->
                    val regex = Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"")
                    val matchVal = regex.find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    if (matchVal.isNotEmpty()) {
                        directives.add("${key.replaceFirstChar { it.uppercase() }}: $matchVal")
                    }
                }
                if (directives.isNotEmpty()) return directives.take(8)
            }
            text.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.startsWith("--") ||
                    line.startsWith("Effect:", ignoreCase = true) ||
                    line.startsWith("ATK:", ignoreCase = true) ||
                    line.startsWith("DEF:", ignoreCase = true) ||
                    line.startsWith("Zone:", ignoreCase = true) ||
                    line.startsWith("Space3D:", ignoreCase = true) ||
                    line.startsWith("PT:", ignoreCase = true) ||
                    line.startsWith("ManaCost:", ignoreCase = true)
                ) {
                    directives.add(line.take(96))
                }
            }
            return directives.take(8)
        }

        private fun mapClientToBuiltInVariant(
            clientId: String,
            clientName: String,
            format: ClientScriptFormat
        ): String {
            val direct = BuiltInTcgCatalog.baseVariants.firstOrNull {
                it.baseVariantId.equals(clientId, ignoreCase = true)
            }
            if (direct != null) return direct.baseVariantId
            return when (format) {
                ClientScriptFormat.LUA_EDOPRO ->
                    if (clientName.contains("Custom", ignoreCase = true)) "EDOPRO_CUSTOM_FORK" else "EDOPRO_BASE_MR5"
                ClientScriptFormat.TXT_MTG_FORGE ->
                    if (clientName.contains("Custom", ignoreCase = true)) "FORGE_CUSTOM_CLONE" else "FORGE_MTG_BASE"
                ClientScriptFormat.JSON_TCG_STUDIO -> "HYBRID_FORGE_EDOPRO_MIX"
            }
        }

        private fun generateCompactCardScript(
            format: ClientScriptFormat,
            cardId: String,
            cardName: String,
            atk: String,
            def: String,
            pipCost: String,
            ability: String,
            supports3D: Boolean
        ): String {
            val cleanAbility = ability.replace("\n", " ").replace("\"", "'").take(140)
            return when (format) {
                ClientScriptFormat.LUA_EDOPRO -> buildString {
                    appendLine("-- $cardName (ID: $cardId)")
                    appendLine("-- ATK: $atk | DEF: $def")
                    appendLine("-- Zone: MAIN_MONSTER")
                    if (supports3D) appendLine("-- Space3D: GROUND_AIR_APEX")
                    appendLine("-- Effect: $cleanAbility")
                    appendLine("local s,id=GetID()")
                    appendLine("function s.initial_effect(c)")
                    appendLine("  -- Ephemeral on-demand client hook")
                    appendLine("end")
                }
                ClientScriptFormat.TXT_MTG_FORGE -> buildString {
                    appendLine("Name:$cardName")
                    appendLine("ManaCost:${pipCost.ifBlank { "2" }}")
                    appendLine("PT:$atk/$def")
                    appendLine("Zone:Battlefield")
                    if (supports3D) appendLine("Space3D:ElevationEnabled")
                    appendLine("Effect:$cleanAbility")
                }
                ClientScriptFormat.JSON_TCG_STUDIO -> buildString {
                    appendLine("{")
                    appendLine("  \"cardId\": \"${escapeJson(cardId)}\",")
                    appendLine("  \"name\": \"${escapeJson(cardName)}\",")
                    appendLine("  \"atk\": \"${escapeJson(atk)}\",")
                    appendLine("  \"def\": \"${escapeJson(def)}\",")
                    appendLine("  \"pipCost\": \"${escapeJson(pipCost.ifBlank { "{C}" })}\",")
                    appendLine("  \"zone\": \"FRONT_OR_BACK\",")
                    appendLine("  \"space3D\": \"${if (supports3D) "GROUND_0.0|AIR_0.7|APEX_1.4" else "PLANAR_2D"}\",")
                    appendLine("  \"effect\": \"${escapeJson(cleanAbility)}\"")
                    append("}")
                }
            }
        }

        private fun escapeJson(raw: String): String = raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", " ")

        private fun safeLogWarn(message: String, throwable: Throwable? = null) {
            try {
                if (throwable != null) {
                    Log.w(TAG, message, throwable)
                } else {
                    Log.w(TAG, message)
                }
            } catch (_: RuntimeException) {
                System.err.println("[$TAG] WARN: $message ${throwable?.message.orEmpty()}")
            }
        }
    }
}
