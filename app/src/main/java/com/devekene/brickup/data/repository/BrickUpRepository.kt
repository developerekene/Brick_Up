package com.devekene.brickup.data.repository

import com.devekene.brickup.data.db.BrickUpDatabase
import com.devekene.brickup.data.db.CustomLevelEntity
import com.devekene.brickup.data.db.HighScoreEntity
import com.devekene.brickup.data.db.PlayerPrefsEntity
import com.devekene.brickup.data.db.StageProgressEntity
import com.devekene.brickup.data.db.ThemeUnlockEntity
import com.devekene.brickup.data.model.BrickCell
import com.devekene.brickup.data.model.CampaignStages
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.LevelCodec
import com.devekene.brickup.data.model.LevelDefinition
import com.devekene.brickup.data.model.PaddleThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.max

data class RunOutcome(
  val isNewBest: Boolean,
  val newlyUnlockedThemes: List<PaddleThemeId>,
  val nextStageIdUnlocked: String?,
)

class BrickUpRepository(private val db: BrickUpDatabase) {

  private val stageDao = db.stageProgressDao()
  private val scoreDao = db.highScoreDao()
  private val customDao = db.customLevelDao()
  private val themeDao = db.themeUnlockDao()
  private val prefsDao = db.playerPrefsDao()

  val stageProgress: Flow<List<StageProgressEntity>> = stageDao.observeAll()
  val allHighScores: Flow<List<HighScoreEntity>> = scoreDao.observeAllScores()
  val customLevels: Flow<List<CustomLevelEntity>> = customDao.observeAll()
  val themeUnlocks: Flow<List<ThemeUnlockEntity>> = themeDao.observeAll()
  val playerPrefs: Flow<PlayerPrefsEntity> =
    prefsDao.observe().map { it ?: PlayerPrefsEntity() }

  suspend fun ensureSeeded() {
    val now = System.currentTimeMillis()
    val initialStages = CampaignStages.stages.map { stage ->
      StageProgressEntity(
        stageId = stage.id,
        stageNumber = stage.stageNumber,
        unlocked = stage.stageNumber == 1,
        cleared = false,
        bestScore = 0,
        bestStars = 0,
        bestDifficulty = DifficultyPreset.ARCADE.name,
        updatedAt = now,
      )
    }
    stageDao.insertIgnore(initialStages)

    val initialThemes = PaddleThemeId.entries.map { theme ->
      ThemeUnlockEntity(
        themeId = theme.name,
        unlocked = theme == PaddleThemeId.CYBER_CYAN,
        unlockedAt = if (theme == PaddleThemeId.CYBER_CYAN) now else null,
      )
    }
    themeDao.insertIgnore(initialThemes)

    if (prefsDao.getOnce() == null) {
      prefsDao.upsert(PlayerPrefsEntity())
    }
  }

  suspend fun getLevelDefinition(levelId: String, isCustom: Boolean): LevelDefinition? {
    if (!isCustom) return CampaignStages.findById(levelId)
    val custom = customDao.getById(levelId) ?: return null
    val cells = LevelCodec.decode(custom.gridData)
    val breakable = cells.count { it.type.breakable }.coerceAtLeast(1)
    return LevelDefinition(
      id = custom.id,
      stageNumber = 0,
      title = custom.title,
      subtitle = "Custom Arena Formation",
      cols = custom.cols,
      rows = custom.rows,
      cells = cells,
      parScore = breakable * 160,
      isCustom = true,
    )
  }

  suspend fun getCustomLevelEntity(levelId: String): CustomLevelEntity? = customDao.getById(levelId)

  suspend fun saveCustomLevel(
    existingId: String?,
    title: String,
    cells: List<BrickCell>,
    cols: Int = 10,
    rows: Int = 11,
  ): String {
    val now = System.currentTimeMillis()
    val id = existingId ?: "custom_${UUID.randomUUID().toString().take(8)}"
    val existing = existingId?.let { customDao.getById(it) }
    val cleanTitle = title.trim().ifBlank { "Custom Arena" }.take(28)
    customDao.upsert(
      CustomLevelEntity(
        id = id,
        title = cleanTitle,
        gridData = LevelCodec.encode(cells),
        cols = cols,
        rows = rows,
        createdAt = existing?.createdAt ?: now,
        updatedAt = now,
      )
    )
    return id
  }

  suspend fun deleteCustomLevel(levelId: String) {
    customDao.deleteById(levelId)
    scoreDao.deleteForLevel(levelId)
  }

  suspend fun setDifficulty(preset: DifficultyPreset) {
    val current = prefsDao.getOnce() ?: PlayerPrefsEntity()
    prefsDao.upsert(current.copy(selectedDifficulty = preset.name))
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    val current = prefsDao.getOnce() ?: PlayerPrefsEntity()
    prefsDao.upsert(current.copy(soundEnabled = enabled))
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    val current = prefsDao.getOnce() ?: PlayerPrefsEntity()
    prefsDao.upsert(current.copy(hapticsEnabled = enabled))
  }

  suspend fun equipTheme(themeId: PaddleThemeId) {
    val unlocked = themeDao.getAllOnce().firstOrNull { it.themeId == themeId.name }?.unlocked == true
    if (!unlocked) return
    val current = prefsDao.getOnce() ?: PlayerPrefsEntity()
    prefsDao.upsert(current.copy(equippedThemeId = themeId.name))
  }

  suspend fun recordRunResult(
    level: LevelDefinition,
    score: Int,
    stars: Int,
    maxCombo: Int,
    difficulty: DifficultyPreset,
    cleared: Boolean,
  ): RunOutcome {
    ensureSeeded()
    val now = System.currentTimeMillis()
    val previousBest = scoreDao.getBestForLevel(level.id)?.score ?: 0
    val isNewBest = score > previousBest && score > 0

    if (score > 0) {
      scoreDao.insertScore(
        HighScoreEntity(
          levelId = level.id,
          levelTitle = level.title,
          isCustom = level.isCustom,
          score = score,
          stars = stars,
          maxCombo = maxCombo,
          difficulty = difficulty.name,
          achievedAt = now,
        )
      )
    }

    var nextStageUnlocked: String? = null
    if (!level.isCustom) {
      val existing = stageDao.getById(level.id)
      val bestScore = max(existing?.bestScore ?: 0, score)
      val bestStars = max(existing?.bestStars ?: 0, if (cleared) stars else 0)
      val wasCleared = existing?.cleared == true
      val nowCleared = wasCleared || cleared
      val bestDiff = if (score >= (existing?.bestScore ?: 0)) difficulty.name else (existing?.bestDifficulty ?: difficulty.name)
      stageDao.upsert(
        StageProgressEntity(
          stageId = level.id,
          stageNumber = level.stageNumber,
          unlocked = true,
          cleared = nowCleared,
          bestScore = bestScore,
          bestStars = bestStars,
          bestDifficulty = bestDiff,
          updatedAt = now,
        )
      )

      if (cleared) {
        val nextStage = CampaignStages.stages.firstOrNull { it.stageNumber == level.stageNumber + 1 }
        if (nextStage != null) {
          val nextExisting = stageDao.getById(nextStage.id)
          if (nextExisting != null && !nextExisting.unlocked) {
            stageDao.upsert(nextExisting.copy(unlocked = true, updatedAt = now))
            nextStageUnlocked = nextStage.id
          }
        }
      }
    }

    val currentPrefs = prefsDao.getOnce() ?: PlayerPrefsEntity()
    val updatedPrefs = currentPrefs.copy(
      highestComboEver = max(currentPrefs.highestComboEver, maxCombo),
      highestScoreEver = max(currentPrefs.highestScoreEver, score),
      customClearedCount = currentPrefs.customClearedCount + if (level.isCustom && cleared) 1 else 0,
    )
    prefsDao.upsert(updatedPrefs)

    val newlyUnlocked = evaluateThemeUnlocks(updatedPrefs, now)
    return RunOutcome(
      isNewBest = isNewBest,
      newlyUnlockedThemes = newlyUnlocked,
      nextStageIdUnlocked = nextStageUnlocked,
    )
  }

  private suspend fun evaluateThemeUnlocks(
    prefs: PlayerPrefsEntity,
    now: Long,
  ): List<PaddleThemeId> {
    val stages = stageDao.getAllOnce()
    val clearedCount = stages.count { it.cleared }
    val totalStars = stages.sumOf { it.bestStars }
    val stage8Cleared = stages.firstOrNull { it.stageNumber == 8 }?.cleared == true
    val existingUnlocks = themeDao.getAllOnce().associateBy { it.themeId }

    val newlyUnlocked = mutableListOf<PaddleThemeId>()
    for (theme in PaddleThemeId.entries) {
      val alreadyUnlocked = existingUnlocks[theme.name]?.unlocked == true
      if (alreadyUnlocked) continue

      val conditionMet = when (theme) {
        PaddleThemeId.CYBER_CYAN -> true
        PaddleThemeId.SOLAR_FLARE -> prefs.highestScoreEver >= 4000
        PaddleThemeId.MAGENTA_PULSE -> prefs.highestComboEver >= 6
        PaddleThemeId.EMERALD_MATRIX -> clearedCount >= 3
        PaddleThemeId.GOLD_SOVEREIGN -> totalStars >= 12
        PaddleThemeId.PRISMATIC_NOVA -> stage8Cleared || prefs.customClearedCount >= 1
      }

      if (conditionMet) {
        themeDao.upsert(ThemeUnlockEntity(themeId = theme.name, unlocked = true, unlockedAt = now))
        newlyUnlocked.add(theme)
      }
    }
    return newlyUnlocked
  }
}
