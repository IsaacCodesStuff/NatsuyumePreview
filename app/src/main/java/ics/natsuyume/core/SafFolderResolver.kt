package ics.natsuyume.core

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import java.io.File
import java.io.IOException

sealed interface SafFolderResolution {
    data class Success(
        val posixPath: String,
        val displayName: String
    ) : SafFolderResolution

    data class Failure(
        val reason: String
    ) : SafFolderResolution
}

object SafFolderResolver {
    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
    private const val PRIMARY_VOLUME_ID = "primary"

    fun resolveTreeUri(context: Context, treeUri: Uri): SafFolderResolution {
        if (treeUri.authority != EXTERNAL_STORAGE_AUTHORITY) {
            return SafFolderResolution.Failure(
                "Unsupported folder provider (${treeUri.authority ?: "unknown"}). " +
                    "Please choose a folder on internal storage or an SD card."
            )
        }

        if (!DocumentsContract.isTreeUri(treeUri)) {
            return SafFolderResolution.Failure("Selected URI is not a valid folder tree.")
        }

        val docId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: IllegalArgumentException) {
            return SafFolderResolution.Failure("Could not read the selected folder identifier.")
        }

        val colonIndex = docId.indexOf(':')
        if (colonIndex < 0) {
            return SafFolderResolution.Failure("Unsupported document identifier format.")
        }

        val volumeId = docId.substring(0, colonIndex)
        val relativePath = docId.substring(colonIndex + 1).trim('/')

        if (volumeId.isBlank()) {
            return SafFolderResolution.Failure("Missing storage volume identifier.")
        }

        if (hasUnsafePathSegments(relativePath)) {
            return SafFolderResolution.Failure("Selected folder path contains invalid segments.")
        }

        val storageManager = context.getSystemService(StorageManager::class.java)
        val matchedVolume = storageManager?.storageVolumes?.firstOrNull { volume ->
            if (volumeId.equals(PRIMARY_VOLUME_ID, ignoreCase = true)) {
                volume.isPrimary
            } else {
                volume.uuid?.equals(volumeId, ignoreCase = true) == true
            }
        }

        if (matchedVolume != null) {
            val state = matchedVolume.state
            if (state != Environment.MEDIA_MOUNTED && state != Environment.MEDIA_MOUNTED_READ_ONLY) {
                return SafFolderResolution.Failure("Selected storage volume is not mounted.")
            }
        }

        val volumeRoot = matchedVolume?.directory
            ?: if (volumeId.equals(PRIMARY_VOLUME_ID, ignoreCase = true)) {
                Environment.getExternalStorageDirectory()
            } else {
                null
            }

        if (volumeRoot == null) {
            return SafFolderResolution.Failure(
                "Could not locate the selected storage volume ($volumeId)."
            )
        }

        val canonicalRoot: File
        val canonicalTarget: File
        try {
            canonicalRoot = volumeRoot.canonicalFile
            val candidate = if (relativePath.isEmpty()) canonicalRoot else File(canonicalRoot, relativePath)
            canonicalTarget = candidate.canonicalFile
        } catch (_: IOException) {
            return SafFolderResolution.Failure("Could not normalize the selected folder path.")
        }

        val rootPath = canonicalRoot.path
        val targetPath = canonicalTarget.path
        if (targetPath != rootPath && !targetPath.startsWith(rootPath + File.separator)) {
            return SafFolderResolution.Failure("Selected folder escapes the storage volume root.")
        }

        if (!canonicalTarget.exists() || !canonicalTarget.isDirectory) {
            return SafFolderResolution.Failure("Selected folder does not exist or is not accessible.")
        }

        val volumeLabel = matchedVolume?.getDescription(context)?.takeIf { it.isNotBlank() }
            ?: if (volumeId.equals(PRIMARY_VOLUME_ID, ignoreCase = true)) {
                "Internal Storage"
            } else {
                volumeId
            }

        val displayName = if (relativePath.isEmpty()) {
            volumeLabel
        } else {
            "$volumeLabel/$relativePath"
        }

        return SafFolderResolution.Success(
            posixPath = targetPath,
            displayName = displayName
        )
    }

    private fun hasUnsafePathSegments(relativePath: String): Boolean {
        if (relativePath.isEmpty()) return false
        if (relativePath.contains('\u0000') || relativePath.contains('\\')) return true
        return relativePath.split('/').any { it == ".." || it == "." }
    }
}
