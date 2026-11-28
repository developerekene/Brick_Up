package com.devekene.brickup.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devekene.brickup.BrickUpApplication
import com.devekene.brickup.audio.ArcadeAudioEngine
import com.devekene.brickup.audio.HapticEngine
import com.devekene.brickup.data.db.CustomLevelEntity
import com.devekene.brickup.data.db.HighScoreEntity
import com.devekene.brickup.data.db.PlayerPrefsEntity
import com.devekene.brickup.data.db.StageProgressEntity
import com.devekene.brickup.data.db.ThemeUnlockEntity
import com.devekene.brickup.data.model.BrickCell
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.LevelDefinition
import com.devekene.brickup.data.model.PaddleThemeId
import com.devekene.brickup.data.repository.BrickUpRepository
import com.devekene.brickup.data.repository.RunOutcome
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BrickUpViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as BrickUpApplication
  val repository: BrickUpRepository = app.repository
  val audioEngine: ArcadeAudioEngine = app.audioEngine
  val hapticEngine: HapticEngine = app.hapticEngine

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
    }
  }

  val stageProgress: StateFlow<List<StageProgressEntity>> =
    repository.stageProgress.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val customLevels: StateFlow<List<CustomLevelEntity>> =
    repository.customLevels.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allHighScores: StateFlow<List<HighScoreEntity>> =
    repository.allHighScores.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val themeUnlocks: StateFlow<List<ThemeUnlockEntity>> =
    repository.themeUnlocks.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val playerPrefs: StateFlow<PlayerPrefsEntity> =
    repository.playerPrefs
      .onEach { prefs ->
        audioEngine.enabled = prefs.soundEnabled
        hapticEngine.enabled = prefs.hapticsEnabled
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerPrefsEntity(),
      )

  fun setDifficulty(preset: DifficultyPreset) {
    viewModelScope.launch { repository.setDifficulty(preset) }
  }

  fun toggleSound() {
    val current = playerPrefs.value.soundEnabled
    viewModelScope.launch { repository.setSoundEnabled(!current) }
  }

  fun toggleHaptics() {
    val current = playerPrefs.value.hapticsEnabled
    viewModelScope.launch { repository.setHapticsEnabled(!current) }
  }

  fun equipTheme(themeId: PaddleThemeId) {
    viewModelScope.launch { repository.equipTheme(themeId) }
  }

  suspend fun loadLevelForPlay(levelId: String, isCustom: Boolean): LevelDefinition? {
    return repository.getLevelDefinition(levelId, isCustom)
  }

  suspend fun loadCustomLevel(levelId: String): CustomLevelEntity? {
    return repository.getCustomLevelEntity(levelId)
  }

  suspend fun saveCustomLevel(
    existingId: String?,
    title: String,
    cells: List<BrickCell>,
  ): String {
    return repository.saveCustomLevel(existingId = existingId, title = title, cells = cells)
  }

  fun deleteCustomLevel(levelId: String) {
    viewModelScope.launch { repository.deleteCustomLevel(levelId) }
  }

  suspend fun recordRunResult(
    level: LevelDefinition,
    score: Int,
    stars: Int,
    maxCombo: Int,
    difficulty: DifficultyPreset,
    cleared: Boolean,
  ): RunOutcome {
    return repository.recordRunResult(
      level = level,
      score = score,
      stars = stars,
      maxCombo = maxCombo,
      difficulty = difficulty,
      cleared = cleared,
    )
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.stop()
  }
}
