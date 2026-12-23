package com.turbogamebooster.achievements

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest

/** Succès débloqués localement (pas de serveur, pas de classement en ligne). */
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val unlockedAtEpochMs: Long,
    val integrityChecksum: String
)

@Dao
interface AchievementsDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(achievement: AchievementEntity)
}

object AchievementCatalog {
    val DEFAULTS: List<Triple<String, String, String>> = listOf(
        Triple("first_boost", "Premier Boost", "Lancer le Boost pour la première fois"),
        Triple("ten_sessions", "Habitué", "Lancer 10 sessions de jeu depuis l'app"),
        Triple("key_mapping_configured", "Maître du clavier", "Sauvegarder un profil de Key Mapping"),
        Triple("bandwidth_priority_used", "Voie prioritaire", "Activer la priorité réseau"),
        Triple("five_games_profiled", "Collectionneur", "Régler le profil de 5 jeux différents")
    )
}

/**
 * Sauvegarde vérifiée : chaque succès porte un checksum SHA-256 recalculé à la
 * lecture. Une ligne modifiée à la main dans la base est signalée comme telle.
 * C'est un contrôle d'intégrité local, pas une protection anti-triche réseau.
 */
object SaveIntegrity {
    private const val SALT = "turbo-game-booster-local-v1"

    fun computeChecksum(id: String, unlockedAtEpochMs: Long): String {
        val raw = "$id:$unlockedAtEpochMs:$SALT"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isValid(entity: AchievementEntity): Boolean =
        entity.integrityChecksum == computeChecksum(entity.id, entity.unlockedAtEpochMs)
}

class AchievementsManager(private val dao: AchievementsDao) {
    suspend fun unlock(achievementId: String) {
        val entry = AchievementCatalog.DEFAULTS.firstOrNull { it.first == achievementId } ?: return
        val now = System.currentTimeMillis()
        dao.insertIfAbsent(
            AchievementEntity(
                id = achievementId,
                title = entry.second,
                description = entry.third,
                unlockedAtEpochMs = now,
                integrityChecksum = SaveIntegrity.computeChecksum(achievementId, now)
            )
        )
    }
}
