package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction

@Entity(tableName = "cached_messages", primaryKeys = ["serverId", "profileId", "projectName", "chatId", "messageId"])
data class CachedMessageEntity(
    val serverId: String,
    val profileId: String,
    val projectName: String,
    val chatId: String,
    val messageId: String,
    val position: Int,
    val role: String,
    val text: String,
    val sentAt: Long?,
    val durationMs: Long?,
)

@Entity(tableName = "cached_snapshots", primaryKeys = ["serverId"])
data class CachedSnapshotEntity(
    val serverId: String,
    val json: String,
    val updatedAt: Long,
)

@Entity(tableName = "drafts", primaryKeys = ["serverId", "scopeKey"])
data class DraftEntity(
    val serverId: String,
    val scopeKey: String,
    val text: String,
    val updatedAt: Long,
)

@Dao
interface UtaruDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSnapshot(entity: CachedSnapshotEntity)

    @Query("SELECT * FROM cached_snapshots WHERE serverId = :serverId LIMIT 1")
    suspend fun loadSnapshot(serverId: String): CachedSnapshotEntity?

    @Query("DELETE FROM cached_snapshots WHERE serverId = :serverId")
    suspend fun clearSnapshots(serverId: String)

    @Query("SELECT * FROM cached_messages WHERE serverId = :serverId AND profileId = :profileId AND projectName = :projectName AND chatId = :chatId ORDER BY position ASC")
    suspend fun loadMessages(serverId: String, profileId: String, projectName: String, chatId: String): List<CachedMessageEntity>

    @Query("DELETE FROM cached_messages WHERE serverId = :serverId AND profileId = :profileId AND projectName = :projectName AND chatId = :chatId")
    suspend fun clearChatMessages(serverId: String, profileId: String, projectName: String, chatId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMessages(items: List<CachedMessageEntity>)

    @Query("DELETE FROM cached_messages WHERE serverId = :serverId")
    suspend fun clearServerMessages(serverId: String)

    @Query("SELECT text FROM drafts WHERE serverId = :serverId AND scopeKey = :scopeKey LIMIT 1")
    suspend fun loadDraft(serverId: String, scopeKey: String): String?

    @Query("SELECT * FROM drafts WHERE serverId = :serverId AND scopeKey = :scopeKey LIMIT 1")
    suspend fun loadDraftEntity(serverId: String, scopeKey: String): DraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(entity: DraftEntity)

    @Transaction
    suspend fun saveDraftPair(text: DraftEntity, skills: DraftEntity) {
        saveDraft(text)
        saveDraft(skills)
    }

    @Query("DELETE FROM drafts WHERE serverId = :serverId AND scopeKey = :scopeKey")
    suspend fun deleteDraft(serverId: String, scopeKey: String)

    @Query("DELETE FROM drafts WHERE serverId = :serverId")
    suspend fun clearServerDrafts(serverId: String)
}

@Database(
    entities = [CachedMessageEntity::class, CachedSnapshotEntity::class, DraftEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class UtaruDatabase : RoomDatabase() {
    abstract fun dao(): UtaruDao

    suspend fun clearServer(serverId: String) {
        dao().clearSnapshots(serverId)
        dao().clearServerMessages(serverId)
        dao().clearServerDrafts(serverId)
    }

    companion object {
        @Volatile
        private var instance: UtaruDatabase? = null

        fun get(context: Context): UtaruDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    UtaruDatabase::class.java,
                    "utaru_cache.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
