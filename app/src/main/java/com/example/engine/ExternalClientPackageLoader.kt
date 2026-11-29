package com.example.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlin.math.abs

data class Vec3f(
    val x: Float,
    val y: Float,
    val z: Float
)

data class LoadedObjMesh3D(
    val meshName: String,
    val vertices: List<Vec3f>,
    val faces: List<IntArray>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LoadedObjMesh3D) return false
        if (meshName != other.meshName || vertices != other.vertices || faces.size != other.faces.size) return false
        return faces.indices.all { i -> faces[i].contentEquals(other.faces[i]) }
    }

    override fun hashCode(): Int {
        var result = meshName.hashCode()
        result = 31 * result + vertices.hashCode()
        result = 31 * result + faces.size
        return result
    }
}

data class MountedExternalClientPackage(
    val packageName: String,
    val extractedDirPath: String,
    val customManifest: ClientRuleManifest?,
    val scriptFiles: Map<String, ByteArray>,
    val loadedObjMeshes: Map<String, LoadedObjMesh3D>,
    val totalExtractedBytes: Long,
    val rejectedUnsafeEntryCount: Int = 0
)

/**
 * Ephemeral loader for external heavy client packs (`.mpvtcg` / `.zip`) containing
 * custom `client_rules.json`, `.lua` / `.txt` / `.json` card scripts, and Wavefront `.obj` 3D meshes.
 *
 * Security & Storage Guarantees:
 * - Strict ZIP Slip canonical path boundary validation.
 * - Hard zip-bomb total byte cap (`maxTotalBytes`).
 * - Pure ephemeral extraction into `cacheDir/ephemeral_clients/<sessionId>/` so zero heavy data is baked into the APK.
 */
object ExternalClientPackageLoader {
    private const val TAG = "ExternalClientPack"
    private const val STREAM_BUFFER_SIZE = 8192

    /**
     * Pure Wavefront `.obj` parser supporting `v x y z` vertices and `f a b c [d...]` polygon faces
     * (safely stripping `v/vt/vn` slashes and supporting negative relative OBJ indices).
     * Normalizes all vertex coordinates cleanly into `[-0.5f, +0.5f]` centered at the origin.
     */
    fun parseObjMesh(
        meshName: String,
        objText: String,
        maxVertices: Int = 2_000
    ): LoadedObjMesh3D {
        val rawVertices = ArrayList<Vec3f>()
        val faces = ArrayList<IntArray>()

        objText.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach

            if (line.startsWith("v ") || line.startsWith("v\t")) {
                if (rawVertices.size >= maxVertices) return@forEach
                val parts = line.split(Regex("\\s+"))
                if (parts.size >= 4) {
                    val x = parts[1].toFloatOrNull()
                    val y = parts[2].toFloatOrNull()
                    val z = parts[3].toFloatOrNull()
                    if (x != null && y != null && z != null && x.isFinite() && y.isFinite() && z.isFinite()) {
                        rawVertices.add(Vec3f(x, y, z))
                    }
                }
            } else if (line.startsWith("f ") || line.startsWith("f\t")) {
                val parts = line.split(Regex("\\s+"))
                if (parts.size >= 4 && rawVertices.isNotEmpty()) {
                    val vertexIndices = ArrayList<Int>(parts.size - 1)
                    val vCount = rawVertices.size
                    for (i in 1 until parts.size) {
                        val token = parts[i].substringBefore('/')
                        val rawIdx = token.toIntOrNull() ?: continue
                        val resolved = when {
                            rawIdx > 0 -> rawIdx - 1
                            rawIdx < 0 -> vCount + rawIdx
                            else -> -1
                        }
                        if (resolved in 0 until vCount) {
                            vertexIndices.add(resolved)
                        }
                    }
                    // Fan-triangulate triangles, quads, and n-gons safely
                    if (vertexIndices.size >= 3) {
                        val root = vertexIndices[0]
                        for (t in 1 until vertexIndices.size - 1) {
                            faces.add(intArrayOf(root, vertexIndices[t], vertexIndices[t + 1]))
                        }
                    }
                }
            }
        }

        if (rawVertices.isEmpty()) {
            return LoadedObjMesh3D(meshName = meshName, vertices = emptyList(), faces = emptyList())
        }

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        for (v in rawVertices) {
            if (v.x < minX) minX = v.x
            if (v.x > maxX) maxX = v.x
            if (v.y < minY) minY = v.y
            if (v.y > maxY) maxY = v.y
            if (v.z < minZ) minZ = v.z
            if (v.z > maxZ) maxZ = v.z
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val maxSpan = maxOf(abs(maxX - minX), abs(maxY - minY), abs(maxZ - minZ))
        val scale = if (maxSpan > 1e-6f) 1.0f / maxSpan else 1.0f

        val normalized = rawVertices.map { v ->
            Vec3f(
                x = ((v.x - cx) * scale).coerceIn(-0.5f, 0.5f),
                y = ((v.y - cy) * scale).coerceIn(-0.5f, 0.5f),
                z = ((v.z - cz) * scale).coerceIn(-0.5f, 0.5f)
            )
        }
        return LoadedObjMesh3D(meshName = meshName, vertices = normalized, faces = faces)
    }

    /**
     * Securely extracts an `.mpvtcg` or `.zip` client package into [targetDir] with strict
     * ZIP Slip path-traversal protection and zip-bomb byte-cap enforcement.
     */
    fun extractPackageToEphemeralDir(
        packageName: String,
        zipBytes: ByteArray,
        targetDir: File,
        maxTotalBytes: Long = 32L * 1024L * 1024L
    ): MountedExternalClientPackage {
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }
        val canonicalRoot = targetDir.canonicalPath
        val canonicalPrefix = if (canonicalRoot.endsWith(File.separator)) canonicalRoot else "$canonicalRoot${File.separator}"

        var customManifest: ClientRuleManifest? = null
        val scriptFiles = LinkedHashMap<String, ByteArray>()
        val loadedMeshes = LinkedHashMap<String, LoadedObjMesh3D>()
        var totalExtracted = 0L
        var rejectedUnsafe = 0

        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                val buffer = ByteArray(STREAM_BUFFER_SIZE)
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val rawEntryName = entry.name.orEmpty().replace('\\', '/')

                    // Strict ZIP Slip guard: reject absolute paths, dot-dot segments, or canonical escapes
                    val normalizedRelative = rawEntryName.trimStart('/')
                    val hasTraversalSegment = rawEntryName.startsWith("/") ||
                        rawEntryName.contains(":") ||
                        rawEntryName.split('/').any { it == ".." }

                    val candidateFile = File(targetDir, normalizedRelative)
                    val canonicalCandidate = try {
                        candidateFile.canonicalPath
                    } catch (e: Exception) {
                        safeLogWarn("Rejecting unresolvable ZIP entry '$rawEntryName'", e)
                        rejectedUnsafe++
                        zis.closeEntry()
                        continue
                    }

                    if (hasTraversalSegment ||
                        (canonicalCandidate != canonicalRoot && !canonicalCandidate.startsWith(canonicalPrefix))
                    ) {
                        safeLogWarn("Blocked ZIP Slip path traversal entry: '$rawEntryName' -> '$canonicalCandidate'")
                        rejectedUnsafe++
                        zis.closeEntry()
                        continue
                    }

                    if (entry.isDirectory) {
                        candidateFile.mkdirs()
                        zis.closeEntry()
                        continue
                    }

                    // Stream with strict zip-bomb totalExtractedBytes guard
                    val baos = ByteArrayOutputStream()
                    var exceededCap = false
                    while (true) {
                        val read = zis.read(buffer)
                        if (read <= 0) break
                        if (totalExtracted + read > maxTotalBytes) {
                            exceededCap = true
                            break
                        }
                        baos.write(buffer, 0, read)
                        totalExtracted += read
                    }
                    zis.closeEntry()

                    if (exceededCap) {
                        safeLogWarn("Aborted ZIP entry '$rawEntryName': exceeded maxTotalBytes=$maxTotalBytes zip-bomb guard")
                        rejectedUnsafe++
                        break
                    }

                    val entryBytes = baos.toByteArray()
                    candidateFile.parentFile?.mkdirs()
                    candidateFile.writeBytes(entryBytes)

                    val lowerName = normalizedRelative.lowercase()
                    val fileBaseName = normalizedRelative.substringAfterLast('/')

                    when {
                        fileBaseName.equals(EphemeralClientSessionManager.CLIENT_RULES_FILE_NAME, ignoreCase = true) -> {
                            val parsed = parseClientRuleManifestJson(entryBytes.toString(Charsets.UTF_8))
                            if (parsed != null) {
                                customManifest = parsed
                            } else {
                                safeLogWarn("Could not deserialize client_rules.json from package '$packageName'")
                            }
                        }
                        lowerName.endsWith(".obj") -> {
                            val meshKey = fileBaseName.substringBeforeLast('.').trim().lowercase()
                                .ifBlank { "mesh_${loadedMeshes.size + 1}" }
                            val mesh = parseObjMesh(meshKey, entryBytes.toString(Charsets.UTF_8))
                            if (mesh.vertices.isNotEmpty()) {
                                loadedMeshes[meshKey] = mesh
                            }
                        }
                        lowerName.endsWith(".lua") || lowerName.endsWith(".txt") || lowerName.endsWith(".json") -> {
                            scriptFiles[normalizedRelative] = entryBytes
                        }
                    }
                }
            }
        } catch (e: Exception) {
            safeLogWarn("Error extracting external client package '$packageName'", e)
        }

        return MountedExternalClientPackage(
            packageName = packageName,
            extractedDirPath = targetDir.absolutePath,
            customManifest = customManifest,
            scriptFiles = scriptFiles,
            loadedObjMeshes = loadedMeshes,
            totalExtractedBytes = totalExtracted,
            rejectedUnsafeEntryCount = rejectedUnsafe
        )
    }

    /**
     * Pure-Kotlin parser for `client_rules.json` so external `.mpvtcg` manifests load
     * deterministically on Android AND in pure-JVM tests with zero extra dependencies.
     */
    fun parseClientRuleManifestJson(rawJson: String): ClientRuleManifest? {
        if (rawJson.isBlank()) return null
        fun readStr(key: String): String? {
            val regex = Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
            return regex.find(rawJson)?.groupValues?.getOrNull(1)
                ?.replace("\\\"", "\"")
                ?.replace("\\\\", "\\")
        }
        fun readLong(key: String): Long? {
            val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+)")
            return regex.find(rawJson)?.groupValues?.getOrNull(1)?.toLongOrNull()
        }

        val clientId = readStr("clientId")?.takeIf { it.isNotBlank() } ?: return null
        val clientName = readStr("clientName")?.takeIf { it.isNotBlank() } ?: clientId
        val familyLabel = readStr("familyLabel")?.takeIf { it.isNotBlank() } ?: "External Client Pack"
        val economy = readStr("economy")?.let { raw ->
            ClientEconomyRule.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: ClientEconomyRule.DIGITAL_AUTO_MANA
        val boardMode = readStr("boardMode")?.let { raw ->
            ClientBoardMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: ClientBoardMode.STANDARD_ROWS
        val combat = readStr("combat")?.let { raw ->
            ClientCombatRule.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: ClientCombatRule.YGO_POSITION_CLASH
        val twist = readStr("videoGameTwist")?.let { raw ->
            ClientVideoGameTwist.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: ClientVideoGameTwist.NONE

        return ClientRuleManifest(
            clientId = clientId,
            clientName = clientName,
            familyLabel = familyLabel,
            economy = economy,
            boardMode = boardMode,
            combat = combat,
            videoGameTwist = twist,
            startingScore = readLong("startingScore") ?: 8000L,
            scoreLabel = readStr("scoreLabel") ?: "LP",
            resourceLabel = readStr("resourceLabel") ?: "Energy",
            maxResourceCap = (readLong("maxResourceCap") ?: 10L).toInt().coerceIn(1, 99),
            twistActionLabel = readStr("twistActionLabel")
        )
    }

    /**
     * Standalone native escape hatch: checks safely via [PackageManager] if a native companion APK
     * is installed and opens its deep link via [Intent.ACTION_VIEW], returning `false` cleanly if
     * unavailable so the launcher falls back to the built-in ephemeral session.
     */
    fun tryLaunchStandaloneNativeCompanion(
        context: Context,
        packageName: String,
        deepLinkUri: String
    ): Boolean {
        val cleanPkg = packageName.trim()
        val cleanUri = deepLinkUri.trim()
        if (cleanPkg.isEmpty() || cleanUri.isEmpty()) return false

        val isInstalled = try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(cleanPkg, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(cleanPkg, 0)
            }
            true
        } catch (e: PackageManager.NameNotFoundException) {
            Log.i(TAG, "Standalone companion '$cleanPkg' not installed; using built-in ephemeral client.")
            false
        } catch (e: Exception) {
            safeLogWarn("Error querying PackageManager for '$cleanPkg'", e)
            false
        }

        if (!isInstalled) return false

        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUri)).apply {
                setPackage(cleanPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            safeLogWarn("No activity in '$cleanPkg' matched deep link '$cleanUri'", e)
            false
        } catch (e: Exception) {
            safeLogWarn("Failed launching standalone companion '$cleanPkg'", e)
            false
        }
    }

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
