package com.turbogamebooster.storage

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY displayName ASC")
    fun observeAll(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE packageName = :pkg LIMIT 1")
    suspend fun findByPackage(pkg: String): GameEntity?

    @Query("SELECT packageName FROM games")
    suspend fun allPackages(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(games: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(game: GameEntity)

    @Query("DELETE FROM games WHERE isManuallyAdded = 0 AND packageName NOT IN (:keep)")
    suspend fun pruneAutoDetected(keep: List<String>)

    @Delete
    suspend fun delete(game: GameEntity)
}

@Dao
interface GameProfileDao {
    @Query("SELECT * FROM game_profiles WHERE gamePackageName = :pkg ORDER BY id ASC LIMIT 1")
    suspend fun firstForGame(pkg: String): GameProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: GameProfileEntity): Long

    @Query("SELECT COUNT(DISTINCT gamePackageName) FROM game_profiles")
    suspend fun distinctGameCount(): Int
}

@Dao
abstract class KeyMappingDao {
    @Query("SELECT * FROM key_mapping_profiles WHERE gamePackageName = :pkg ORDER BY id ASC")
    abstract suspend fun profilesForGame(pkg: String): List<KeyMappingProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertProfile(profile: KeyMappingProfileEntity): Long

    @Query("UPDATE key_mapping_profiles SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END WHERE gamePackageName = :pkg")
    abstract suspend fun setActive(pkg: String, id: Long)

    @Query("UPDATE key_mapping_profiles SET profileName = :name WHERE id = :id")
    abstract suspend fun renameProfile(id: Long, name: String)

    @Query("DELETE FROM key_mapping_profiles WHERE id = :id")
    abstract suspend fun deleteProfile(id: Long)

    @Query("SELECT * FROM key_mapping_controls WHERE keyMappingProfileId = :profileId")
    abstract suspend fun controlsOf(profileId: Long): List<KeyMappingControlEntity>

    @Query("DELETE FROM key_mapping_controls WHERE keyMappingProfileId = :profileId")
    abstract suspend fun deleteControlsOf(profileId: Long)

    @Insert
    abstract suspend fun insertControls(controls: List<KeyMappingControlEntity>)

    @Transaction
    open suspend fun replaceControls(profileId: Long, controls: List<KeyMappingControlEntity>) {
        deleteControlsOf(profileId)
        insertControls(controls.map { it.copy(id = 0, keyMappingProfileId = profileId) })
    }
}
