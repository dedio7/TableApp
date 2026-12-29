package com.dedio.dailypulse.photos

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import kotlinx.serialization.json.Json

data class SlideshowEffectiveConfig(
    val isActive: Boolean,
    val kenBurnsActive: Boolean,
    val intervalSeconds: Int,
)

data class PhotoResolutionResult(
    val validUris: List<String>,
    val revokedCount: Int,
    val selectedCount: Int = validUris.size + revokedCount,
    val revokedUris: List<String> = emptyList(),
)

object PhotoSlideshowLogic {

    const val MIN_INTERVAL_SECONDS = 5
    const val MAX_INTERVAL_SECONDS = 300
    const val DEFAULT_INTERVAL_SECONDS = 30
    private const val MAX_TREE_PHOTOS = 200

    private val json = Json { ignoreUnknownKeys = true }

    fun clampIntervalSeconds(seconds: Int): Int {
        return seconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)
    }

    /**
     * Computes effective slideshow & Ken Burns status, ensuring Red Night Mode
     * keeps the screen dark and Power Saver disables Ken Burns motion.
     */
    fun resolveEffectiveConfig(
        enabled: Boolean,
        availableUris: List<String>,
        redNightMode: Boolean,
        powerSaver: Boolean,
        kenBurnsEnabled: Boolean,
        intervalSeconds: Int,
    ): SlideshowEffectiveConfig {
        val active = enabled && availableUris.isNotEmpty() && !redNightMode
        val kenBurns = active && kenBurnsEnabled && !powerSaver
        return SlideshowEffectiveConfig(
            isActive = active,
            kenBurnsActive = kenBurns,
            intervalSeconds = clampIntervalSeconds(intervalSeconds),
        )
    }

    /**
     * Keeps only local URI schemes (content://, file://, android.resource://) and removes blanks/duplicates.
     * Rejects remote http/https URLs to guarantee local-only operation.
     */
    fun sanitizeLocalUris(rawUris: List<String>): List<String> {
        val result = LinkedHashSet<String>()
        rawUris.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty() && isAllowedLocalScheme(trimmed)) {
                result.add(trimmed)
            }
        }
        return result.toList()
    }

    internal fun isAllowedLocalScheme(uriString: String): Boolean {
        val lower = uriString.lowercase()
        return lower.startsWith("content://") ||
            lower.startsWith("file://") ||
            lower.startsWith("android.resource://")
    }

    /**
     * Returns only selected local URIs that are not known to be revoked/deleted,
     * preserving order and removing blanks, duplicates and non-local schemes.
     */
    fun removeUnavailableUris(
        selectedUris: List<String>,
        unavailableUris: Collection<String>,
    ): List<String> {
        val blocked = unavailableUris.map { it.trim() }.toSet()
        return sanitizeLocalUris(selectedUris).filter { it !in blocked }
    }

    fun encodeUris(uris: List<String>): String {
        return json.encodeToString(sanitizeLocalUris(uris))
    }

    fun decodeUris(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            sanitizeLocalUris(json.decodeFromString<List<String>>(raw))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun takePersistableReadPermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            // Some Photo Picker URIs on older Android versions do not expose persistable flags
        } catch (_: Exception) {
        }
    }

    fun isUriReadable(context: Context, uriString: String): Boolean {
        if (!isAllowedLocalScheme(uriString)) return false
        return try {
            val uri = uriString.toUri()
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Queries a SAF directory tree URI for child image documents without needing broad storage permissions.
     * Returns null when the tree URI can no longer be queried (revoked permission / deleted folder).
     */
    internal fun listImagesFromTreeUriOrNull(context: Context, treeUriString: String): List<String>? {
        return try {
            val treeUri = treeUriString.toUri()
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            )
            val found = mutableListOf<Pair<String, String>>()
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext() && found.size < MAX_TREE_PHOTOS) {
                    val childId = cursor.getString(0) ?: continue
                    val mime = cursor.getString(1) ?: ""
                    val name = cursor.getString(2) ?: childId
                    if (mime.startsWith("image/")) {
                        val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString()
                        found.add(name to itemUri)
                    }
                }
            }
            found.sortedBy { it.first.lowercase() }.map { it.second }
        } catch (_: Exception) {
            null
        }
    }

    fun listImagesFromTreeUri(context: Context, treeUriString: String): List<String> {
        return listImagesFromTreeUriOrNull(context, treeUriString) ?: emptyList()
    }

    fun resolveValidLocalPhotos(
        context: Context,
        selectedUris: List<String>,
        treeUri: String?,
    ): PhotoResolutionResult {
        val safeTreeUri = treeUri?.takeIf { it.isNotBlank() && isAllowedLocalScheme(it) }
        val treeImages = safeTreeUri?.let { listImagesFromTreeUriOrNull(context, it) }
        val treeUris = treeImages ?: emptyList()
        // A null result means the tree query failed (permission revoked or folder deleted).
        val revokedTreeUris = if (safeTreeUri != null && treeImages == null) listOf(safeTreeUri) else emptyList()
        val combined = sanitizeLocalUris(selectedUris + treeUris)
        if (combined.isEmpty()) {
            return PhotoResolutionResult(
                validUris = emptyList(),
                revokedCount = revokedTreeUris.size,
                selectedCount = 0,
                revokedUris = revokedTreeUris,
            )
        }
        val valid = mutableListOf<String>()
        val revokedUris = mutableListOf<String>()
        combined.forEach { uriStr ->
            if (isUriReadable(context, uriStr)) {
                valid.add(uriStr)
            } else {
                revokedUris.add(uriStr)
            }
        }
        return PhotoResolutionResult(
            validUris = valid,
            revokedCount = revokedUris.size + revokedTreeUris.size,
            selectedCount = combined.size,
            revokedUris = revokedUris + revokedTreeUris,
        )
    }
}
