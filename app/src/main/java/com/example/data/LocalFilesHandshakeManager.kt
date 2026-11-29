package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.data.telemetry.CustomCardUsageReportSnapshot
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

typealias CardUsageReport = CustomCardUsageReportSnapshot

data class LocalHandshakeStatus(
    val isVerified: Boolean,
    val studioAppInstalled: Boolean,
    val contractPresent: Boolean,
    val importedPackCount: Int,
    val trackedCardStatCount: Int,
    val summary: String,
    val verifiedAtEpochMs: Long
)

/**
 * Pure Local-Files-Only Bidirectional Handshake Manager.
 *
 * Strictly zero network / HTTP calls: stores and verifies handshake contracts,
 * imported card packs, and canonical Card Usage Reports exclusively in
 * `filesDir/local_handshake/` plus Android Storage Access Framework (SAF) import/export.
 */
object LocalFilesHandshakeManager {
    private const val TAG = "LocalFilesHandshake"
    const val LOCAL_HANDSHAKE_DIR = "local_handshake"
    const val CONTRACT_FILE_NAME = "handshake-contract.json"
    const val USAGE_REPORT_FILE_NAME = "card-usage-report.json"
    const val IMPORTED_PACKS_FILE_NAME = "imported-packs.json"
    const val STUDIO_ANDROID_PACKAGE = "com.aistudio.tcgstudio.kqrmvx"
    const val ENGINE_ANDROID_PACKAGE = "com.aistudio.nexustcg.vxqrmk"
    const val CONTRACT_SCHEMA_VERSION = "1.2.0"

    val NATIVE_CROSS_PLATFORM_TARGETS: List<String> = listOf("android", "windows", "linux", "macos")

    fun handshakeDir(context: Context): File = File(context.filesDir, LOCAL_HANDSHAKE_DIR).apply {
        if (!exists()) mkdirs()
    }

    /**
     * Inspects local `filesDir/local_handshake/`, validates JSON integrity cleanly,
     * checks locally via [PackageManager] whether `#10 TCG Studio` is installed,
     * and returns an honest offline status with 0 HTTP requests.
     */
    fun verifyLocalHandshakeFiles(
        context: Context,
        trackedCardStatsCount: Int
    ): LocalHandshakeStatus {
        val now = System.currentTimeMillis()
        val dir = handshakeDir(context)
        val contractFile = File(dir, CONTRACT_FILE_NAME)
        val packsFile = File(dir, IMPORTED_PACKS_FILE_NAME)
        val reportFile = File(dir, USAGE_REPORT_FILE_NAME)

        val contractText = readFileTextOrNull(contractFile)
        val contractValid = contractText != null && isValidJsonDocument(contractText) &&
            (contractText.contains("\"schemaVersion\"") || contractText.contains("\"platforms\""))

        val packsText = readFileTextOrNull(packsFile)
        val importedPackCount = if (packsText != null && isValidJsonDocument(packsText)) {
            countTopLevelPackEntries(packsText)
        } else {
            0
        }

        val reportPresent = readFileTextOrNull(reportFile)?.let { isValidJsonDocument(it) } == true
        val studioInstalled = isPackageInstalledLocally(context, STUDIO_ANDROID_PACKAGE)
        val isVerified = contractValid || importedPackCount > 0 || studioInstalled

        val summary = buildString {
            append(if (isVerified) "LOCAL HANDSHAKE READY (0 HTTP calls) • " else "LOCAL HANDSHAKE UNINITIALIZED • ")
            append(if (studioInstalled) "#10 TCG Studio installed" else "#10 TCG Studio not installed locally")
            append(" • Contract: ${if (contractValid) "Valid" else "Missing"}")
            append(" • Imported Packs: $importedPackCount")
            append(" • Tracked Stats: $trackedCardStatsCount")
            if (reportPresent) append(" • Local Report Saved")
        }

        return LocalHandshakeStatus(
            isVerified = isVerified,
            studioAppInstalled = studioInstalled,
            contractPresent = contractValid,
            importedPackCount = importedPackCount,
            trackedCardStatCount = trackedCardStatsCount,
            summary = summary,
            verifiedAtEpochMs = now
        )
    }

    /**
     * Pure-Kotlin canonical Card Usage Report JSON builder emitting exact `"cardStats"` and
     * `"interactions"` arrays aligned 100% with `#10 TCG Studio` (`MPV-TCG-Card-Making-Software-Updated`).
     * Works identically on Android and in pure-JVM tests without unmocked Android JSON stubs.
     */
    fun buildCanonicalTelemetryExportJson(report: CardUsageReport): String {
        val timestamp = report.generatedAtUtc.ifBlank { currentUtcIso() }
        val resolvedReportId = report.reportId.ifBlank { "usage_${System.currentTimeMillis()}" }
        val resolvedBaseVariantId = report.baseVariantId.ifBlank {
            report.cards.firstOrNull()?.targetClientId?.ifBlank { "ULTIMATE_TCG_WIP" } ?: "ULTIMATE_TCG_WIP"
        }

        return buildString {
            appendLine("{")
            appendLine("  \"reportId\": \"${escapeJson(resolvedReportId)}\",")
            appendLine("  \"schemaVersion\": \"${escapeJson(report.schemaVersion)}\",")
            appendLine("  \"reportType\": \"CustomCardUsageReport\",")
            appendLine("  \"transportMode\": \"LOCAL_FILES_SAF_ONLY\",")
            appendLine("  \"sourceAppRepo\": \"${escapeJson(report.sourceAppRepo)}\",")
            appendLine("  \"sourceEnginePackage\": \"${escapeJson(report.sourceEnginePackage)}\",")
            appendLine("  \"targetCardMakerRepo\": \"${escapeJson(report.targetCardMakerRepo)}\",")
            appendLine("  \"targetCardMakerPackage\": \"${escapeJson(report.targetCardMakerPackage)}\",")
            appendLine("  \"engineCommitSha\": \"${escapeJson(report.engineCommitSha)}\",")
            appendLine("  \"generatedAt\": \"${escapeJson(timestamp)}\",")
            appendLine("  \"baseVariantId\": \"${escapeJson(resolvedBaseVariantId)}\",")
            appendLine("  \"totalMatchesTracked\": ${report.totalMatchesTracked},")
            appendLine("  \"cardStats\": [")
            report.cards.forEachIndexed { idx, c ->
                val comma = if (idx < report.cards.lastIndex) "," else ""
                appendLine("    {")
                appendLine("      \"cardId\": \"${escapeJson(c.cardId)}\",")
                appendLine("      \"register21Digit\": \"${escapeJson(c.register21Digit)}\",")
                appendLine("      \"cardName\": \"${escapeJson(c.cardName)}\",")
                appendLine("      \"targetClientId\": \"${escapeJson(c.targetClientId)}\",")
                appendLine("      \"splitOffSetId\": \"${escapeJson(c.splitOffSetId)}\",")
                appendLine("      \"parentOfficialSetId\": \"${escapeJson(c.parentOfficialSetId)}\",")
                appendLine("      \"cardOrigin\": \"${escapeJson(c.cardOrigin.wireValue)}\",")
                appendLine("      \"linkedCanonCardId\": \"${escapeJson(c.linkedCanonCardId)}\",")
                appendLine("      \"matchesIncluded\": ${c.matchesIncluded},")
                appendLine("      \"timesDrawn\": ${c.timesDrawn},")
                appendLine("      \"timesPlayed\": ${c.timesPlayed},")
                appendLine("      \"timesActivated\": ${c.timesActivated},")
                appendLine("      \"timesAttacked\": ${c.timesAttacked},")
                appendLine("      \"timesDestroyed\": ${c.timesDestroyed},")
                appendLine("      \"totalDamageDealt\": ${c.totalDamageDealt},")
                appendLine("      \"winsWhenPlayed\": ${c.winsWhenPlayed},")
                appendLine("      \"lossesWhenPlayed\": ${c.lossesWhenPlayed},")
                appendLine("      \"averageTurnPlayed\": ${c.averageTurnPlayed},")
                appendLine("      \"ruleOrScriptErrorCount\": ${c.ruleOrScriptErrorCount}")
                appendLine("    }$comma")
            }
            appendLine("  ],")
            appendLine("  \"interactions\": [")
            report.interactions.forEachIndexed { idx, inter ->
                val comma = if (idx < report.interactions.lastIndex) "," else ""
                appendLine("    {")
                appendLine("      \"interactionType\": \"${escapeJson(inter.interactionType.wireValue)}\",")
                appendLine("      \"sourceCardId\": \"${escapeJson(inter.sourceCardId)}\",")
                appendLine("      \"sourceCardName\": \"${escapeJson(inter.sourceCardName)}\",")
                appendLine("      \"sourceCardOrigin\": \"${escapeJson(inter.sourceCardOrigin.wireValue)}\",")
                appendLine("      \"targetCardId\": \"${escapeJson(inter.targetCardId)}\",")
                appendLine("      \"targetCardName\": \"${escapeJson(inter.targetCardName)}\",")
                appendLine("      \"targetCardOrigin\": \"${escapeJson(inter.targetCardOrigin.wireValue)}\",")
                appendLine("      \"occurrenceCount\": ${inter.occurrenceCount},")
                appendLine("      \"phase\": \"${escapeJson(inter.phase)}\",")
                appendLine("      \"baseVariantId\": \"${escapeJson(inter.baseVariantId)}\",")
                appendLine("      \"lastOccurredAt\": \"${escapeJson(inter.lastOccurredAt)}\",")
                appendLine("      \"sampleLogLine\": \"${escapeJson(inter.sampleLogLine)}\"")
                appendLine("    }$comma")
            }
            appendLine("  ]")
            append("}")
        }
    }

    /**
     * Builds a pure local-files `handshake-contract.json` for `#10 TCG Studio` SAF import,
     * declaring native cross-platform targets (`android`, `windows`, `linux`, `macos`) and zero web fallback.
     */
    fun buildLocalHandshakeContractJson(
        clientVersion: String,
        supportedFormatsCount: Int
    ): String {
        val platformsJson = NATIVE_CROSS_PLATFORM_TARGETS.joinToString(", ") { "\"$it\"" }
        return buildString {
            appendLine("{")
            appendLine("  \"schemaVersion\": \"$CONTRACT_SCHEMA_VERSION\",")
            appendLine("  \"contractType\": \"NEXUS_TCG_LOCAL_FILES_HANDSHAKE\",")
            appendLine("  \"transportMode\": \"LOCAL_FILES_SAF_ONLY\",")
            appendLine("  \"networkRequired\": false,")
            appendLine("  \"browserOnlyFallback\": false,")
            appendLine("  \"engineDisplayName\": \"NexusTCG Universal Launcher\",")
            appendLine("  \"engineVersion\": \"${escapeJson(clientVersion)}\",")
            appendLine("  \"androidPackageName\": \"$ENGINE_ANDROID_PACKAGE\",")
            appendLine("  \"linkedCardMakerPackage\": \"$STUDIO_ANDROID_PACKAGE\",")
            appendLine("  \"supportedFormatsCount\": $supportedFormatsCount,")
            appendLine("  \"platforms\": [$platformsJson],")
            appendLine("  \"supportedPackageExtensions\": [\".mpvtcg\", \".zip\", \".json\", \".lua\", \".txt\", \".obj\"],")
            appendLine("  \"telemetrySchemaKeys\": [\"cardStats\", \"interactions\"],")
            appendLine("  \"generatedAtUtc\": \"${currentUtcIso()}\"")
            append("}")
        }
    }

    /**
     * Validates and stores an imported local `handshake-contract.json`, `card-usage-report.json`,
     * or exported card-pack JSON strictly inside `filesDir/local_handshake/`.
     */
    fun importLocalJsonFile(
        context: Context,
        fileName: String,
        rawJson: String
    ): Pair<Boolean, String> {
        val trimmed = rawJson.trim()
        if (!isValidJsonDocument(trimmed)) {
            return false to "Rejected '$fileName': invalid JSON syntax."
        }
        val dir = handshakeDir(context)
        val lower = fileName.lowercase()
        return try {
            when {
                lower.contains("handshake") || lower.contains("contract") || trimmed.contains("\"contractType\"") -> {
                    File(dir, CONTRACT_FILE_NAME).writeText(trimmed, Charsets.UTF_8)
                    true to "Imported local handshake contract '$fileName' into local_handshake/$CONTRACT_FILE_NAME."
                }
                lower.contains("usage") || lower.contains("telemetry") || trimmed.contains("\"cardStats\"") -> {
                    File(dir, USAGE_REPORT_FILE_NAME).writeText(trimmed, Charsets.UTF_8)
                    true to "Imported local usage report '$fileName' into local_handshake/$USAGE_REPORT_FILE_NAME."
                }
                else -> {
                    val packsFile = File(dir, IMPORTED_PACKS_FILE_NAME)
                    val existing = readFileTextOrNull(packsFile)?.trim().orEmpty()
                    val merged = mergeImportedPackJson(existing, trimmed)
                    packsFile.writeText(merged, Charsets.UTF_8)
                    val total = countTopLevelPackEntries(merged)
                    true to "Imported local card pack '$fileName' ($total local pack(s) stored)."
                }
            }
        } catch (e: Exception) {
            safeLogWarn("Failed importing local handshake JSON '$fileName'", e)
            false to "Could not save '$fileName': ${e.localizedMessage ?: "I/O error"}"
        }
    }

    /**
     * Writes UTF-8 JSON content to a user-selected Android Storage Access Framework (`CreateDocument`) URI.
     */
    fun exportTextToUri(
        context: Context,
        uri: Uri,
        content: String
    ): Boolean {
        return try {
            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: context.contentResolver.openOutputStream(uri)
            if (out == null) {
                safeLogWarn("ContentResolver returned null OutputStream for $uri")
                return false
            }
            out.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            true
        } catch (e: Exception) {
            safeLogWarn("Failed exporting UTF-8 text to SAF URI: $uri", e)
            false
        }
    }

    fun persistLocalSnapshot(context: Context, fileName: String, content: String) {
        try {
            File(handshakeDir(context), fileName).writeText(content, Charsets.UTF_8)
        } catch (e: Exception) {
            safeLogWarn("Failed persisting local snapshot '$fileName'", e)
        }
    }

    fun isValidJsonDocument(raw: String): Boolean {
        val text = raw.trim()
        if (text.length < 2) return false
        val first = text.first()
        val last = text.last()
        if (!((first == '{' && last == '}') || (first == '[' && last == ']'))) return false
        var depth = 0
        var inString = false
        var escaped = false
        for (ch in text) {
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                when (ch) {
                    '{', '[' -> depth++
                    '}', ']' -> {
                        depth--
                        if (depth < 0) return false
                    }
                }
            }
        }
        return !inString && depth == 0
    }

    private fun mergeImportedPackJson(existingJson: String, incomingJson: String): String {
        val cleanIncoming = incomingJson.trim()
        if (existingJson.isBlank() || !isValidJsonDocument(existingJson)) {
            return if (cleanIncoming.startsWith("[")) cleanIncoming else "[\n$cleanIncoming\n]"
        }
        val existingBody = if (existingJson.startsWith("[") && existingJson.endsWith("]")) {
            existingJson.substring(1, existingJson.length - 1).trim()
        } else {
            existingJson
        }
        val incomingBody = if (cleanIncoming.startsWith("[") && cleanIncoming.endsWith("]")) {
            cleanIncoming.substring(1, cleanIncoming.length - 1).trim()
        } else {
            cleanIncoming
        }
        return when {
            existingBody.isEmpty() -> "[\n$incomingBody\n]"
            incomingBody.isEmpty() -> "[\n$existingBody\n]"
            else -> "[\n$existingBody,\n$incomingBody\n]"
        }
    }

    private fun countTopLevelPackEntries(jsonText: String): Int {
        val text = jsonText.trim()
        if (text.startsWith("{")) return 1
        if (!text.startsWith("[")) return 0
        var depth = 0
        var inString = false
        var escaped = false
        var count = 0
        var sawContent = false
        for (i in 1 until text.length - 1) {
            val ch = text[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                sawContent = true
                continue
            }
            if (!inString) {
                when (ch) {
                    '{', '[' -> {
                        depth++
                        sawContent = true
                    }
                    '}', ']' -> depth--
                    ',' -> if (depth == 0) count++
                    else -> if (!ch.isWhitespace()) sawContent = true
                }
            }
        }
        return if (sawContent) count + 1 else 0
    }

    private fun isPackageInstalledLocally(context: Context, packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (e: Exception) {
            safeLogWarn("Error inspecting local package '$packageName'", e)
            false
        }
    }

    private fun readFileTextOrNull(file: File): String? {
        if (!file.exists() || !file.isFile) return null
        return try {
            file.readText(Charsets.UTF_8)
        } catch (e: Exception) {
            safeLogWarn("Error reading local handshake file: ${file.absolutePath}", e)
            null
        }
    }

    private fun currentUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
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
