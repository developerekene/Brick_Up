package com.devekene.brickup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.brickup.data.db.HighScoreEntity
import com.devekene.brickup.ui.BrickUpViewModel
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

private enum class ScoreFilter(val label: String) {
  ALL("All Scores"),
  CAMPAIGN("Campaign"),
  CUSTOM("Custom"),
}

@Composable
fun RecordsScreen(
  viewModel: BrickUpViewModel,
  modifier: Modifier = Modifier,
) {
  val scores by viewModel.allHighScores.collectAsStateWithLifecycle()
  val stageProgress by viewModel.stageProgress.collectAsStateWithLifecycle()
  val prefs by viewModel.playerPrefs.collectAsStateWithLifecycle()
  var filter by remember { mutableStateOf(ScoreFilter.ALL) }

  val filteredScores = remember(scores, filter) {
    when (filter) {
      ScoreFilter.ALL -> scores
      ScoreFilter.CAMPAIGN -> scores.filter { !it.isCustom }
      ScoreFilter.CUSTOM -> scores.filter { it.isCustom }
    }
  }

  val totalStars = stageProgress.sumOf { it.bestStars }
  val clearedCount = stageProgress.count { it.cleared }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianVoid)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(modifier = Modifier.height(14.dp))

    Text(text = "HALL OF RECORDS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
    Text(
      text = "Per-stage top scores, combo streaks, and career milestones",
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
    )

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      RecordSummaryTile("HIGH SCORE", prefs.highestScoreEver.toString(), ElectricCyan, Modifier.weight(1f))
      RecordSummaryTile("MAX COMBO", "${prefs.highestComboEver}x", NeonMagenta, Modifier.weight(1f))
      RecordSummaryTile("STARS", "$totalStars", SolarAmber, Modifier.weight(1f))
      RecordSummaryTile("CLEARED", "$clearedCount", EmeraldLime, Modifier.weight(1f))
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ScoreFilter.entries.forEach { tab ->
        val selected = tab == filter
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ElectricCyan.copy(alpha = 0.16f) else DeepSlate)
            .border(1.dp, if (selected) ElectricCyan else CardStroke, RoundedCornerShape(12.dp))
            .clickable { filter = tab }
            .testTag("records_filter_${tab.name.lowercase()}"),
        ) {
          Text(
            text = tab.label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ElectricCyan else TextSecondary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (filteredScores.isEmpty()) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(54.dp),
          )
          Text(
            text = "NO SCORES RECORDED YET",
            style = MaterialTheme.typography.titleLarge,
            color = TextSecondary,
          )
          Text(
            text = "Play any campaign sector or custom arena to post your first leaderboard score.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
          )
        }
      }
    } else {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 18.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        itemsIndexed(filteredScores, key = { _, item -> item.id }) { index, entry ->
          HighScoreRow(rank = index + 1, entry = entry)
        }
      }
    }
  }
}

@Composable
private fun RecordSummaryTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(DeepSlate)
      .border(1.dp, CardStroke, RoundedCornerShape(14.dp))
      .padding(horizontal = 10.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent, maxLines = 1)
  }
}

@Composable
private fun HighScoreRow(
  rank: Int,
  entry: HighScoreEntity,
) {
  val rankColor = when (rank) {
    1 -> SolarAmber
    2 -> ElectricCyan
    3 -> NeonMagenta
    else -> TextMuted
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(DeepSlate)
      .border(1.dp, CardStroke, RoundedCornerShape(16.dp))
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      color = rankColor.copy(alpha = 0.16f),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.size(38.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = "#$rank",
          style = MaterialTheme.typography.labelMedium,
          color = rankColor,
        )
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = entry.levelTitle,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (entry.isCustom) {
          Surface(color = ElevatedNavy, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = "CUSTOM",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricCyan,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = entry.difficulty,
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        Text(
          text = "${entry.maxCombo}x COMBO",
          style = MaterialTheme.typography.labelSmall,
          color = NeonMagenta,
        )
      }
    }

    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(
        text = entry.score.toString(),
        style = MaterialTheme.typography.titleMedium,
        color = ElectricCyan,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        for (i in 1..3) {
          Icon(
            imageVector = if (i <= entry.stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = null,
            tint = if (i <= entry.stars) SolarAmber else TextMuted,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}
