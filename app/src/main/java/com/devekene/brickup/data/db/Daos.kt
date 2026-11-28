package com.devekene.brickup.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StageProgressDao {
  @Query("SELECT * FROM stage_progress ORDER BY stageNumber ASC")
  fun observeAll(): Flow<List<StageProgressEntity>>

  @Query("SELECT * FROM stage_progress ORDER BY stageNumber ASC")
  suspend fun getAllOnce(): List<StageProgressEntity>

  @Query("SELECT * FROM stage_progress WHERE stageId = :stageId LIMIT 1")
  suspend fun getById(stageId: String): StageProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: StageProgressEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entities: List<StageProgressEntity>)
}

@Dao
interface HighScoreDao {
  @Query("SELECT * FROM high_scores ORDER BY score DESC, achievedAt DESC")
  fun observeAllScores(): Flow<List<HighScoreEntity>>

  @Query("SELECT * FROM high_scores WHERE levelId = :levelId ORDER BY score DESC LIMIT 10")
  fun observeScoresForLevel(levelId: String): Flow<List<HighScoreEntity>>

  @Query("SELECT * FROM high_scores WHERE levelId = :levelId ORDER BY score DESC LIMIT 1")
  suspend fun getBestForLevel(levelId: String): HighScoreEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScore(entry: HighScoreEntity)

  @Query("DELETE FROM high_scores WHERE levelId = :levelId")
  suspend fun deleteForLevel(levelId: String)
}

@Dao
interface CustomLevelDao {
  @Query("SELECT * FROM custom_levels ORDER BY updatedAt DESC")
  fun observeAll(): Flow<List<CustomLevelEntity>>

  @Query("SELECT * FROM custom_levels WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): CustomLevelEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(level: CustomLevelEntity)

  @Query("DELETE FROM custom_levels WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Dao
interface ThemeUnlockDao {
  @Query("SELECT * FROM theme_unlocks")
  fun observeAll(): Flow<List<ThemeUnlockEntity>>

  @Query("SELECT * FROM theme_unlocks")
  suspend fun getAllOnce(): List<ThemeUnlockEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entities: List<ThemeUnlockEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: ThemeUnlockEntity)
}

@Dao
interface PlayerPrefsDao {
  @Query("SELECT * FROM player_prefs WHERE id = 1 LIMIT 1")
  fun observe(): Flow<PlayerPrefsEntity?>

  @Query("SELECT * FROM player_prefs WHERE id = 1 LIMIT 1")
  suspend fun getOnce(): PlayerPrefsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(prefs: PlayerPrefsEntity)
}
