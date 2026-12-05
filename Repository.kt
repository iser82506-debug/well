package com.taher.wallpaper.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.flow.Flow

/** All storage is local: Room for metadata, SAF URIs for the media files themselves. */
class WallpaperRepository(private val context: Context, private val dao: WallpaperDao) {

    private val resolver get() = context.contentResolver

    val wallpapers: Flow<List<WallpaperEntity>> = dao.observeAll()
    val recent: Flow<List<WallpaperEntity>> = dao.observeRecent()
    val collections: Flow<List<CollectionEntity>> = dao.observeCollections()

    suspend fun byId(id: Long): WallpaperEntity? = dao.byId(id)
    suspend fun collectionItems(cid: Long): List<WallpaperEntity> = dao.collectionItems(cid)
    fun memberIds(cid: Long): Flow<List<Long>> = dao.observeMemberIds(cid)
    suspend fun randomId(): Long? = dao.allOnce().randomOrNull()?.id

    suspend fun importUris(uris: List<Uri>): Int =
        uris.count { addIfMedia(it, null, null) }

    /** Imports every supported file directly inside a folder the user picked with the system picker. */
    suspend fun importFolder(tree: Uri): Int {
        takePermission(tree)
        val root = DocumentFile.fromTreeUri(context, tree) ?: return 0
        return root.listFiles().count { f -> f.isFile && addIfMedia(f.uri, f.name, f.type) }
    }

    private suspend fun addIfMedia(uri: Uri, nameHint: String?, mimeHint: String?): Boolean {
        val mime = mimeHint ?: resolver.getType(uri)
        val name = nameHint ?: displayName(uri)
        val kind = MediaKind.fromMime(mime, name) ?: return false
        takePermission(uri)
        if (dao.countUri(uri.toString()) > 0) return false
        dao.insert(
            WallpaperEntity(
                uri = uri.toString(),
                displayName = name ?: "Untitled",
                kind = kind.name,
                mimeType = mime
            )
        )
        return true
    }

    private fun displayName(uri: Uri): String? {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }

    private fun takePermission(uri: Uri) {
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Provider did not grant persistable access; the URI still works until restart.
        } catch (_: IllegalArgumentException) {
        }
    }

    suspend fun update(item: WallpaperEntity) = dao.update(item)

    suspend fun markUsed(id: Long) {
        dao.byId(id)?.let { dao.update(it.copy(lastUsedAt = System.currentTimeMillis())) }
    }

    suspend fun delete(item: WallpaperEntity) {
        try {
            resolver.releasePersistableUriPermission(
                Uri.parse(item.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        dao.delete(item.id)
    }

    suspend fun createCollection(name: String): Long = dao.insertCollection(CollectionEntity(name = name))
    suspend fun deleteCollection(id: Long) = dao.deleteCollection(id)

    suspend fun setMember(collectionId: Long, wallpaperId: Long, add: Boolean) {
        if (add) dao.addMember(CollectionItemEntity(collectionId, wallpaperId))
        else dao.removeMember(collectionId, wallpaperId)
    }
}
