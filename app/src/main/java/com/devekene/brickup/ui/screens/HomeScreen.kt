package com.devekene.brickup.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.brickup.R
import com.devekene.brickup.data.db.CustomLevelEntity
import com.devekene.brickup.data.db.StageProgressEntity
import com.devekene.brickup.data.model.CampaignStages
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.LevelCodec
import com.devekene.brickup.data.model.LevelDefinition
import com.devekene.brickup.ui.BrickUpViewModel
import com.devekene.brickup.ui.components.MiniLevelPreview
import com.devekene.brickup.ui.theme.CardStroke
import com.devekene.brickup.ui.theme.DeepSlate
import com.devekene.brickup.ui.theme.ElectricCyan
import com.devekene.brickup.ui.theme.ElevatedNavy
import com.devekene.brickup.ui.theme.EmeraldLime
import com.devekene.brickup.ui.theme.NeonMagenta
import com.devekene.brickup.ui.theme.ObsidianVoid
import com.devekene.brickup.ui.theme.SolarAmber
import com.devekene.brickup.ui.theme.TextMuted
import com.devekene.brickup.ui.theme.TextPrimary
import com.devekene.brickup.ui.theme.TextSecondary

@Composable
fun HomeScreen(
  viewModel: BrickUpViewModel,
  onPlayStage: (levelId: String, isCustom: Boolean) -> Unit,
  onOpenDesigner: (levelId: String?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val stageProgress by viewModel.stageProgress.collectAsStateWithLifecycle()
  val customLevels by viewModel.customLevels.collectAsStateWithLifecycle()
  val prefs by viewModel.playerPrefs.collectAsStateWithLifecycle()

  val progressMap = stageProgress.associateBy { it.stageId }
  val selectedDifficulty = DifficultyPreset.entries.firstOrNull {
    it.name == prefs.selectedDifficulty
  } ?: DifficultyPreset.ARCADE

  val totalStars = stageProgress.sumOf { it.bestStars }
  val clearedStages = stageProgress.count { it.cleared }
  val nextStage = CampaignStages.stages.firstOrNull { stage ->
    val prog = progressMap[stage.id]
    (prog?.unlocked == true || stage.stageNumber == 1) && prog?.cleared != true
  } ?: CampaignStages.stages.last()

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianVoid)
  ) {
    val gridColumns = when {
      maxWidth >= 900.dp -> 4
      maxWidth >= 600.dp -> 3
      else -> 2
    }

    LazyVerticalGrid(
      columns = GridCells.Fixed(gridColumns),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(gridColumns) }) {
        HeroArcadeBanner(
          totalStars = totalStars,
          maxStars = CampaignStages.stages.size * 3,
          clearedCount = clearedStages,
          totalStages = CampaignStages.stages.size,
          bestScore = prefs.highestScoreEver,
          nextStage = nextStage,
          soundEnabled = prefs.soundEnabled,
          hapticsEnabled = prefs.hapticsEnabled,
          onToggleSound = { viewModel.toggleSound() },
          onToggleHaptics = { viewModel.toggleHaptics() },
          onQuickPlay = { onPlayStage(nextStage.id, false) },
        )
      }

      item(span = { GridItemSpan(gridColumns) }) {
        DifficultySelectorCard(
          selected = selectedDifficulty,
          onSelect = { viewModel.setDifficulty(it) },
        )
      }

      if (customLevels.isNotEmpty()) {
        item(span = { GridItemSpan(gridColumns) }) {
          CustomArenasStrip(
            customLevels = customLevels,
            onPlayCustom = { onPlayStage(it.id, true) },
            onCreateNew = { onOpenDesigner(null) },
          )
        }
      }

      item(span = { GridItemSpan(gridColumns) }) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "CAMPAIGN SECTORS",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = "Clear each sector to unlock the next challenge",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          Surface(
            color = ElevatedNavy,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.border(1.dp, CardStroke, RoundedCornerShape(20.dp)),
          ) {
            Text(
              text = "$clearedStages / ${CampaignStages.stages.size}",
              style = MaterialTheme.typography.labelMedium,
              color = ElectricCyan,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      items(CampaignStages.stages, key = { it.id }) { stage ->
        val progress = progressMap[stage.id]
        val unlocked = progress?.unlocked ?: (stage.stageNumber == 1)
        CampaignStageCard(
          stage = stage,
          progress = progress,
          unlocked = unlocked,
          onClick = {
            if (unlocked) onPlayStage(stage.id, false)
          },
        )
      }

      item(span = { GridItemSpan(gridColumns) }) {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun HeroArcadeBanner(
  totalStars: Int,
  maxStars: Int,
  clearedCount: Int,
  totalStages: Int,
  bestScore: Int,
  nextStage: LevelDefinition,
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onQuickPlay: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
      .background(DeepSlate)
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_hero_arcade),
      contentDescription = "Brick Up neon arcade arena artwork",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .matchParentSize()
        .height(216.dp),
    )

    Box(
      modifier = Modifier
        .matchParentSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color(0xFF0B1226).copy(alpha = 0.68f),
              Color(0xFF0B1226).copy(alpha = 0.52f),
              Color(0xFF0B1226).copy(alpha = 0.90f),
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "BRICK UP",
            style = MaterialTheme.typography.displayLarge,
            color = Color.White,
          )
          Text(
            text = "SYNTH PHYSICS ARCADE",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF93C5FD),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          IconButton(
            onClick = onToggleSound,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.92f))
              .border(1.dp, CardStroke, CircleShape)
              .testTag("toggle_sound"),
          ) {
            Icon(
              imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
              contentDescription = if (soundEnabled) "Mute sound effects" else "Enable sound effects",
              tint = if (soundEnabled) ElectricCyan else TextMuted,
            )
          }

          IconButton(
            onClick = onToggleHaptics,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.92f))
              .border(1.dp, CardStroke, CircleShape)
              .testTag("toggle_haptics"),
          ) {
            Icon(
              imageVector = Icons.Filled.Vibration,
              contentDescription = if (hapticsEnabled) "Disable haptic feedback" else "Enable haptic feedback",
              tint = if (hapticsEnabled) NeonMagenta else TextMuted,
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        HeroStatPill(label = "STARS", value = "$totalStars/$maxStars", accent = SolarAmber, modifier = Modifier.weight(1f))
        HeroStatPill(label = "CLEARED", value = "$clearedCount/$totalStages", accent = EmeraldLime, modifier = Modifier.weight(1f))
        HeroStatPill(label = "PEAK", value = bestScore.toString(), accent = ElectricCyan, modifier = Modifier.weight(1f))
      }

      Button(
        onClick = onQuickPlay,
        colors = ButtonDefaults.buttonColors(
          containerColor = ElectricCyan,
          contentColor = Color.White,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("quick_play_button"),
      ) {
        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "PLAY SECTOR ${nextStage.stageNumber}: ${nextStage.title.uppercase()}",
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun HeroStatPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color.White.copy(alpha = 0.93f))
      .border(1.dp, CardStroke, RoundedCornerShape(12.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp),
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent)
  }
}

@Composable
private fun DifficultySelectorCard(
  selected: DifficultyPreset,
  onSelect: (DifficultyPreset) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(DeepSlate)
      .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
          imageVector = Icons.Filled.Bolt,
          contentDescription = null,
          tint = SolarAmber,
          modifier = Modifier.size(18.dp),
        )
        Text(text = "DIFFICULTY PRESET", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
      }
      Text(
        text = "${selected.scoreMultiplier}x PTS",
        style = MaterialTheme.typography.labelMedium,
        color = ElectricCyan,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      DifficultyPreset.entries.forEach { preset ->
        val isSelected = preset == selected
        val accent = when (preset) {
          DifficultyPreset.CASUAL -> EmeraldLime
          DifficultyPreset.ARCADE -> ElectricCyan
          DifficultyPreset.TURBO -> NeonMagenta
        }
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) accent.copy(alpha = 0.18f) else ElevatedNavy)
            .border(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) accent else CardStroke,
              shape = RoundedCornerShape(12.dp),
            )
            .clickable { onSelect(preset) }
            .testTag("difficulty_${preset.name.lowercase()}"),
        ) {
          Text(
            text = preset.label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) accent else TextSecondary,
          )
        }
      }
    }

    Text(
      text = selected.description,
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
    )
  }
}

@Composable
private fun CustomArenasStrip(
  customLevels: List<CustomLevelEntity>,
  onPlayCustom: (CustomLevelEntity) -> Unit,
  onCreateNew: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "CUSTOM ARENAS",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
      Surface(
        onClick = onCreateNew,
        color = ElevatedNavy,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
          .testTag("home_new_custom_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("NEW", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        }
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(customLevels, key = { it.id }) { custom ->
        val cells = LevelCodec.decode(custom.gridData)
        Column(
          modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DeepSlate)
            .border(1.dp, CardStroke, RoundedCornerShape(16.dp))
            .clickable { onPlayCustom(custom) }
            .padding(10.dp)
            .testTag("custom_quick_${custom.id}"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MiniLevelPreview(
            cells = cells,
            cols = custom.cols,
            rows = custom.rows,
            modifier = Modifier
              .fillMaxWidth()
              .height(74.dp),
          )
          Text(
            text = custom.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${cells.count { it.type.breakable }} bricks",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
          )
        }
      }
    }
  }
}

@Composable
private fun CampaignStageCard(
  stage: LevelDefinition,
  progress: StageProgressEntity?,
  unlocked: Boolean,
  onClick: () -> Unit,
) {
  val stars = progress?.bestStars ?: 0
  val bestScore = progress?.bestScore ?: 0
  val cleared = progress?.cleared == true

  val borderColor = when {
    !unlocked -> CardStroke.copy(alpha = 0.45f)
    cleared -> EmeraldLime.copy(alpha = 0.55f)
    else -> ElectricCyan.copy(alpha = 0.7f)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(if (unlocked) DeepSlate else DeepSlate.copy(alpha = 0.55f))
      .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
      .clickable(enabled = unlocked, onClick = onClick)
      .padding(12.dp)
      .testTag("stage_card_${stage.stageNumber}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = if (unlocked) ElectricCyan.copy(alpha = 0.16f) else ElevatedNavy,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = "S${stage.stageNumber.toString().padStart(2, '0')}",
          style = MaterialTheme.typography.labelMedium,
          color = if (unlocked) ElectricCyan else TextMuted,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }

      if (!unlocked) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "Locked stage",
          tint = TextMuted,
          modifier = Modifier.size(18.dp),
        )
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          for (i in 1..3) {
            Icon(
              imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
              contentDescription = null,
              tint = if (i <= stars) SolarAmber else TextMuted,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
      MiniLevelPreview(
        cells = stage.cells,
        cols = stage.cols,
        rows = stage.rows,
        modifier = Modifier
          .fillMaxWidth()
          .height(82.dp),
      )
      if (!unlocked) {
        Box(
          modifier = Modifier
            .matchParentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianVoid.copy(alpha = 0.62f))
        )
      }
    }

    Text(
      text = stage.title,
      style = MaterialTheme.typography.titleMedium,
      color = if (unlocked) TextPrimary else TextMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (bestScore > 0) "BEST $bestScore" else "PAR ${stage.parScore}",
        style = MaterialTheme.typography.labelSmall,
        color = if (bestScore > 0) SolarAmber else TextSecondary,
      )
      if (unlocked) {
        Text(
          text = if (cleared) "CLEAR" else "READY",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = if (cleared) EmeraldLime else ElectricCyan,
        )
      }
    }
  }
}
