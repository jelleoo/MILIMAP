package com.example.milipercent.data.social

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.withTransaction
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.data.local.BenefitDatabase
import kotlinx.coroutines.flow.Flow

/** Scope is a verified remote UUID or an explicit local/device preference scope. */
@Entity(tableName = "social_cache", primaryKeys = ["scope", "name"])
data class SocialCacheEntity(
    val scope: String,
    val name: String,
    val payload: String,
    val updatedAt: Long,
)

@Dao
interface SocialCacheDao {
    @Query("SELECT * FROM social_cache WHERE scope = :scope")
    fun observe(scope: String): Flow<List<SocialCacheEntity>>

    @Query("SELECT payload FROM social_cache WHERE scope = :scope AND name = :name LIMIT 1")
    suspend fun read(scope: String, name: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: SocialCacheEntity)

    @Query("DELETE FROM social_cache WHERE scope = :scope")
    suspend fun clearScope(scope: String)
}

interface SocialCacheStore {
    fun observe(scope: String): Flow<List<SocialCacheEntity>>
    suspend fun read(scope: String, name: String): String?
    suspend fun write(scope: String, name: String, payload: String)
    suspend fun syncManaged(rows: List<ManagedBusiness>)
}

class SocialLocalDataSource(private val database: BenefitDatabase) : SocialCacheStore {
    private val dao = database.socialCacheDao()
    override fun observe(scope: String): Flow<List<SocialCacheEntity>> = dao.observe(scope)
    override suspend fun read(scope: String, name: String): String? = dao.read(scope, name)
    override suspend fun write(scope: String, name: String, payload: String) {
        dao.put(SocialCacheEntity(scope, name, payload, System.currentTimeMillis()))
    }
    override suspend fun syncManaged(rows: List<ManagedBusiness>) = database.withTransaction {
        rows.forEach { it.validate() }
        val dao = database.benefitDao()
        val now = System.currentTimeMillis()
        val ids = rows.map { it.id }.toSet()
        val removed = dao.getBySource(BenefitSourceType.CLOUD_MANAGED.name).filter { it.id !in ids }.map { it.copy(status = "ENDED", syncedAt = now) }
        // Upsert, never REPLACE/DELETE: preserve local favorites and unrelated seed/API data.
        dao.upsertAll(rows.map { it.toEntity(now) } + removed)
    }
}
