package dev.neoworks.pathways.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface InstalledRegionDao {
    @Query("SELECT * FROM installed_region ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<InstalledRegionEntity>>

    @Query("SELECT * FROM installed_region WHERE id = :id")
    suspend fun get(id: String): InstalledRegionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: InstalledRegionEntity)

    @Query("DELETE FROM installed_region WHERE id = :id")
    suspend fun delete(id: String)
}
