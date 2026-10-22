package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap

/**
 * SD card support. Android only lets an app write to an SD card through a folder the user picks
 * (Storage Access Framework), so we ask for that folder once, keep the permission, and remember it.
 * Used by "Move to SD card" and by the URL downloader's "Save to SD card" option.
 */
object SdCardStorage {
    private const val PREFS = "eva_sd_storage"
    private const val KEY_TREE = "sd_tree_uri"
    private const val KEY_DOWNLOAD_TO_SD = "download_to_sd"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun removableVolume(context: Context): StorageVolume? = try {
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        sm.storageVolumes.firstOrNull { it.isRemovable && it.state == Environment.MEDIA_MOUNTED }
    } catch (_: Exception) {
        null
    }

    fun hasSdCard(context: Context): Boolean = removableVolume(context) != null

    /** Folder picker that opens on the SD card when one is inserted. */
    fun pickerIntent(context: Context): Intent {
        val vol = removableVolume(context)
        val intent = if (Build.VERSION.SDK_INT >= 29 && vol != null) {
            vol.createOpenDocumentTreeIntent()
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        }
        intent.addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
        return intent
    }

    /** Keeps access to the picked folder across app restarts and remembers it. */
    fun saveTree(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) { }
        prefs(context).edit().putString(KEY_TREE, uri.toString()).apply()
    }

    /** The remembered SD card folder, only if we still have write access to it. */
    fun savedTree(context: Context): Uri? {
        val s = prefs(context).getString(KEY_TREE, null) ?: return null
        val uri = Uri.parse(s)
        val ok = context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
        return if (ok) uri else null
    }

    fun downloadToSd(context: Context): Boolean = prefs(context).getBoolean(KEY_DOWNLOAD_TO_SD, false)

    fun setDownloadToSd(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_DOWNLOAD_TO_SD, on).apply()
    }

    /** Creates an empty file inside the picked folder. The system adds " (1)" if the name exists. */
    fun createFile(context: Context, tree: Uri, displayName: String, mime: String): Uri? = try {
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        DocumentsContract.createDocument(context.contentResolver, parent, mime, displayName)
    } catch (_: Exception) {
        null
    }

    fun deleteDocument(context: Context, doc: Uri) {
        try { DocumentsContract.deleteDocument(context.contentResolver, doc) } catch (_: Exception) { }
    }

    /** Mime type from the extension. Unknown extensions use a generic type so the name stays unchanged. */
    fun mimeFor(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isEmpty()) return "video/mp4"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    /** Best-guess real path of the picked folder, e.g. /storage/1234-ABCD/Movies (for rescans only). */
    fun treePath(tree: Uri): String? = try {
        val id = DocumentsContract.getTreeDocumentId(tree)
        val vol = id.substringBefore(':')
        val rel = id.substringAfter(':', "")
        val base = if (vol == "primary") "/storage/emulated/0" else "/storage/$vol"
        if (rel.isEmpty()) base else "$base/$rel"
    } catch (_: Exception) {
        null
    }

    /** Short label for the UI, e.g. "SD card/Movies". */
    fun treeLabel(tree: Uri): String {
        val rel = try {
            DocumentsContract.getTreeDocumentId(tree).substringAfter(':', "")
        } catch (_: Exception) { "" }
        return if (rel.isEmpty()) "SD card" else "SD card/$rel"
    }
}
