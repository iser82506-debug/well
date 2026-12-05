package com.taher.wallpaper.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

enum class MediaKind {
    VIDEO, GIF, IMAGE;

    companion object {
        /** Maps a MIME type or file name to a supported kind. Returns null for unsupported files. */
        fun fromMime(mime: String?, name: String?): MediaKind? {
            val m = mime.orEmpty().lowercase()
            val n = name.orEmpty().lowercase()
            return when {
                m == "image/gif" || n.endsWith(".gif") -> GIF
                m.startsWith("video/") || listOf(".mp4", ".mkv", ".webm", ".3gp", ".mov", ".m4v")
                    .any { n.endsWith(it) } -> VIDEO
                m.startsWith("image/") || listOf(".jpg", ".jpeg", ".png", ".webp", ".bmp")
                    .any { n.endsWith(it) } -> IMAGE
                else -> null
            }
        }
    }
}

@Entity(tableName = "wallpapers")
data class WallpaperEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val displayName: String,
    val kind: String,
    val mimeType: String?,
    val addedAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = 0L,
    val favorite: Boolean = false
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "collection_items",
    primaryKeys = ["collectionId", "wallpaperId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class, parentColumns = ["id"],
            childColumns = ["collectionId"], onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WallpaperEntity::class, parentColumns = ["id"],
            childColumns = ["wallpaperId"], onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("wallpaperId")]
)
data class CollectionItemEntity(val collectionId: Long, val wallpaperId: Long)

@Dao
interface WallpaperDao {
    @Query("SELECT * FROM wallpapers ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WallpaperEntity>>

    @Query("SELECT * FROM wallpapers ORDER BY addedAt DESC")
    suspend fun allOnce(): List<WallpaperEntity>

    @Query("SELECT * FROM wallpapers WHERE lastUsedAt > 0 ORDER BY lastUsedAt DESC LIMIT 10")
    fun observeRecent(): Flow<List<WallpaperEntity>>

    @Query("SELECT * FROM wallpapers WHERE id = :id")
    suspend fun byId(id: Long): WallpaperEntity?

    @Query("SELECT COUNT(*) FROM wallpapers WHERE uri = :uri")
    suspend fun countUri(uri: String): Int

    @Insert
    suspend fun insert(item: WallpaperEntity): Long

    @Update
    suspend fun update(item: WallpaperEntity)

    @Query("DELETE FROM wallpapers WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM collections ORDER BY name COLLATE NOCASE")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Insert
    suspend fun insertCollection(c: CollectionEntity): Long

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollection(id: Long)

    @Query(
        "SELECT w.* FROM wallpapers w INNER JOIN collection_items ci " +
            "ON ci.wallpaperId = w.id WHERE ci.collectionId = :cid ORDER BY w.addedAt DESC"
    )
    suspend fun collectionItems(cid: Long): List<WallpaperEntity>

    @Query("SELECT wallpaperId FROM collection_items WHERE collectionId = :cid")
    fun observeMemberIds(cid: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMember(item: CollectionItemEntity)

    @Query("DELETE FROM collection_items WHERE collectionId = :cid AND wallpaperId = :wid")
    suspend fun removeMember(cid: Long, wid: Long)
}

@Database(
    entities = [WallpaperEntity::class, CollectionEntity::class, CollectionItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): WallpaperDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "taher.db")
                .build()
    }
}
