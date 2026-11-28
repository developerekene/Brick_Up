package com.devekene.brickup.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.PaddleThemeId

@Entity(tableName = "stage_progress")
data class StageProgressEntity(
  @PrimaryKey val stageId: String,
  val stageNumber: Int,
  val unlocked: Boolean,
  val cleared: Boolean,
  val bestScore: Int,
  val bestStars: Int,
  val bestDifficulty: String,
  val updatedAt: Long,
)

@Entity(tableName = "high_scores")
data class HighScoreEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val levelId: String,
  val levelTitle: String,
  val isCustom: Boolean,
  val score: Int,
  val stars: Int,
  val maxCombo: Int,
  val difficulty: String,
  val achievedAt: Long,
)

@Entity(tableName = "custom_levels")
data class CustomLevelEntity(
  @PrimaryKey val id: String,
  val title: String,
  val gridData: String,
  val cols: Int,
  val rows: Int,
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(tableName = "theme_unlocks")
data class ThemeUnlockEntity(
  @PrimaryKey val themeId: String,
  val unlocked: Boolean,
  val unlockedAt: Long?,
)

@Entity(tableName = "player_prefs")
data class PlayerPrefsEntity(
  @PrimaryKey val id: Int = 1,
  val equippedThemeId: String = PaddleThemeId.CYBER_CYAN.name,
  val selectedDifficulty: String = DifficultyPreset.ARCADE.name,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val highestComboEver: Int = 0,
  val highestScoreEver: Int = 0,
  val customClearedCount: Int = 0,
)
