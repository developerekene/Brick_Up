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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.brickup.data.model.PaddleThemeId
import com.devekene.brickup.ui.BrickUpViewModel
import com.devekene.brickup.ui.components.AnimatedThemeShowcase
import com.devekene.brickup.ui.theme.CardStroke
import com.devekene.brickup.ui.theme.DeepSlate
import com.devekene.brickup.ui.theme.ElectricCyan
import com.devekene.brickup.ui.theme.ElevatedNavy
import com.devekene.brickup.ui.theme.EmeraldLime
import com.devekene.brickup.ui.theme.ObsidianVoid
import com.devekene.brickup.ui.theme.SolarAmber
import com.devekene.brickup.ui.theme.TextMuted
import com.devekene.brickup.ui.theme.TextPrimary
import com.devekene.brickup.ui.theme.TextSecondary

@Composable
fun ThemesScreen(
  viewModel: BrickUpViewModel,
  modifier: Modifier = Modifier,
) {
  val unlocks by viewModel.themeUnlocks.collectAsStateWithLifecycle()
  val prefs by viewModel.playerPrefs.collectAsStateWithLifecycle()

  val unlockMap = unlocks.associateBy { it.themeId }
  val equippedTheme = PaddleThemeId.fromName(prefs.equippedThemeId)
  var previewTheme by remember(equippedTheme) { mutableStateOf(equippedTheme) }

  val unlockedCount = PaddleThemeId.entries.count {
    it == PaddleThemeId.CYBER_CYAN || unlockMap[it.name]?.unlocked == true
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianVoid)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(text = "PADDLE ARMORY", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text(
          text = "Unlock skins through campaign & combo milestones",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
      Surface(
        color = ElevatedNavy,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.border(1.dp, CardStroke, RoundedCornerShape(18.dp)),
      ) {
        Text(
          text = "$unlockedCount / ${PaddleThemeId.entries.size}",
          style = MaterialTheme.typography.labelMedium,
          color = ElectricCyan,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    AnimatedThemeShowcase(
      theme = previewTheme,
      modifier = Modifier
        .fillMaxWidth()
        .height(142.dp),
    )

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "PREVIEW: ${previewTheme.title.uppercase()}",
        style = MaterialTheme.typography.labelLarge,
        color = previewTheme.paddleStartColor,
      )
      Text(
        text = previewTheme.tagline,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 18.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      items(PaddleThemeId.entries, key = { it.name }) { theme ->
        val isUnlocked = theme == PaddleThemeId.CYBER_CYAN || unlockMap[theme.name]?.unlocked == true
        val isEquipped = theme == equippedTheme
        ThemeOptionCard(
          theme = theme,
          isUnlocked = isUnlocked,
          isEquipped = isEquipped,
          isPreviewing = theme == previewTheme,
          onSelect = {
            previewTheme = theme
            if (isUnlocked) {
              viewModel.equipTheme(theme)
            }
          },
        )
      }
    }
  }
}

@Composable
private fun ThemeOptionCard(
  theme: PaddleThemeId,
  isUnlocked: Boolean,
  isEquipped: Boolean,
  isPreviewing: Boolean,
  onSelect: () -> Unit,
) {
  val border = when {
    isEquipped -> EmeraldLime
    isPreviewing -> theme.paddleStartColor
    else -> CardStroke
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(DeepSlate)
      .border(1.5.dp, border, RoundedCornerShape(16.dp))
      .clickable(onClick = onSelect)
      .padding(14.dp)
      .testTag("theme_card_${theme.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Swatch Pill
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(54.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(
          Brush.linearGradient(listOf(theme.paddleStartColor, theme.paddleEndColor))
        )
        .border(1.dp, theme.paddleCoreGlow.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
    ) {
      Box(
        modifier = Modifier
          .size(16.dp)
          .clip(CircleShape)
          .background(theme.ballCoreColor)
      )
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = theme.title,
          style = MaterialTheme.typography.titleMedium,
          color = if (isUnlocked) TextPrimary else TextSecondary,
        )
        if (isEquipped) {
          Surface(color = EmeraldLime.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
            Text(
              text = "EQUIPPED",
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldLime,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      Text(
        text = if (isUnlocked) theme.tagline else "Unlock: ${theme.unlockRequirement}",
        style = MaterialTheme.typography.bodyMedium,
        color = if (isUnlocked) TextSecondary else SolarAmber,
      )
    }

    if (isEquipped) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = "Equipped theme",
        tint = EmeraldLime,
      )
    } else if (isUnlocked) {
      Icon(
        imageVector = Icons.Filled.Palette,
        contentDescription = "Tap to equip theme",
        tint = theme.paddleStartColor,
      )
    } else {
      Icon(
        imageVector = Icons.Filled.Lock,
        contentDescription = "Locked theme",
        tint = TextMuted,
      )
    }
  }
}
