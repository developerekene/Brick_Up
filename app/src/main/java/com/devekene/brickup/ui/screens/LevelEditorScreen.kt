package com.devekene.brickup.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.brickup.data.db.CustomLevelEntity
import com.devekene.brickup.data.model.BrickCell
import com.devekene.brickup.data.model.BrickPaletteColors
import com.devekene.brickup.data.model.BrickType
import com.devekene.brickup.data.model.LevelCodec
import com.devekene.brickup.ui.BrickUpViewModel
import com.devekene.brickup.ui.components.MiniLevelPreview
import com.devekene.brickup.ui.theme.CardStroke
import com.devekene.brickup.ui.theme.CoralDanger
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
import com.devekene.brickup.ui.theme.VioletPulse
import kotlinx.coroutines.launch

private const val EDITOR_COLS = 10
private const val EDITOR_ROWS = 11

@Composable
fun LevelEditorScreen(
  viewModel: BrickUpViewModel,
  initialLevelId: String?,
  onTestPlay: (levelId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val customLevels by viewModel.customLevels.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()

  var editingId by remember { mutableStateOf(initialLevelId) }
  var levelTitle by remember { mutableStateOf("My Neon Arena") }
  var selectedType by remember { mutableStateOf(BrickType.STANDARD) }
  var selectedColorIdx by remember { mutableIntStateOf(0) }
  var mirrorX by remember { mutableStateOf(true) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  // Map of Pair(row, col) -> BrickCell
  val gridCells = remember { mutableStateMapOf<Int, BrickCell>() }

  fun keyFor(row: Int, col: Int): Int = row * 100 + col

  fun loadPattern(cells: List<BrickCell>, id: String?, title: String) {
    gridCells.clear()
    cells.forEach { gridCells[keyFor(it.row, it.col)] = it }
    editingId = id
    levelTitle = title
  }

  fun fillStarterPattern() {
    gridCells.clear()
    for (r in 1..5) {
      for (c in 1..8) {
        val type = when {
          r == 1 -> BrickType.ARMORED_2
          (r == 3 && (c == 3 || c == 6)) -> BrickType.EXPLOSIVE
          (r == 5 && (c == 2 || c == 7)) -> BrickType.BUMPER
          else -> BrickType.STANDARD
        }
        gridCells[keyFor(r, c)] = BrickCell(r, c, type, (r + c) % BrickPaletteColors.size)
      }
    }
    statusMessage = "Starter pattern applied"
  }

  LaunchedEffect(initialLevelId) {
    if (initialLevelId != null) {
      val loaded = viewModel.loadCustomLevel(initialLevelId)
      if (loaded != null) {
        loadPattern(LevelCodec.decode(loaded.gridData), loaded.id, loaded.title)
      }
    } else if (gridCells.isEmpty()) {
      fillStarterPattern()
    }
  }

  fun paintAt(row: Int, col: Int) {
    if (row !in 0 until EDITOR_ROWS || col !in 0 until EDITOR_COLS) return
    statusMessage = null
    val colsToPaint = if (mirrorX && col != (EDITOR_COLS - 1 - col)) {
      listOf(col, EDITOR_COLS - 1 - col)
    } else {
      listOf(col)
    }
    for (c in colsToPaint) {
      val k = keyFor(row, c)
      if (selectedType == BrickType.EMPTY) {
        gridCells.remove(k)
      } else {
        gridCells[k] = BrickCell(row, c, selectedType, selectedColorIdx)
      }
    }
  }

  val breakableCount = gridCells.values.count { it.type.breakable }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianVoid)
  ) {
    val isWide = maxWidth >= 820.dp

    if (isWide) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(
          modifier = Modifier
            .weight(1.1f)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EditorHeader(breakableCount = breakableCount, statusMessage = statusMessage)
          EditorCanvasGrid(
            gridCells = gridCells,
            onPaintCell = ::paintAt,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 520.dp),
          )
        }

        Column(
          modifier = Modifier
            .weight(0.9f)
            .fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          EditorControlsPanel(
            levelTitle = levelTitle,
            onTitleChange = { levelTitle = it },
            selectedType = selectedType,
            onSelectType = { selectedType = it },
            selectedColorIdx = selectedColorIdx,
            onSelectColor = { selectedColorIdx = it },
            mirrorX = mirrorX,
            onToggleMirror = { mirrorX = !mirrorX },
            breakableCount = breakableCount,
            onClear = {
              gridCells.clear()
              statusMessage = "Grid cleared"
            },
            onStarter = ::fillStarterPattern,
            onSave = {
              if (breakableCount == 0) {
                statusMessage = "Add at least 1 breakable brick first"
                return@EditorControlsPanel
              }
              scope.launch {
                val savedId = viewModel.saveCustomLevel(
                  existingId = editingId,
                  title = levelTitle,
                  cells = gridCells.values.toList(),
                )
                editingId = savedId
                statusMessage = "Saved \"$levelTitle\""
              }
            },
            onTestPlay = {
              if (breakableCount == 0) {
                statusMessage = "Add at least 1 breakable brick to test"
                return@EditorControlsPanel
              }
              scope.launch {
                val savedId = viewModel.saveCustomLevel(
                  existingId = editingId,
                  title = levelTitle,
                  cells = gridCells.values.toList(),
                )
                editingId = savedId
                onTestPlay(savedId)
              }
            },
          )

          SavedCustomLevelsList(
            customLevels = customLevels,
            activeEditingId = editingId,
            onPlay = onTestPlay,
            onEdit = { custom ->
              loadPattern(LevelCodec.decode(custom.gridData), custom.id, custom.title)
              statusMessage = "Editing \"${custom.title}\""
            },
            onDelete = { custom ->
              if (editingId == custom.id) editingId = null
              viewModel.deleteCustomLevel(custom.id)
            },
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        item {
          EditorHeader(breakableCount = breakableCount, statusMessage = statusMessage)
        }

        item {
          EditorCanvasGrid(
            gridCells = gridCells,
            onPaintCell = ::paintAt,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        item {
          EditorControlsPanel(
            levelTitle = levelTitle,
            onTitleChange = { levelTitle = it },
            selectedType = selectedType,
            onSelectType = { selectedType = it },
            selectedColorIdx = selectedColorIdx,
            onSelectColor = { selectedColorIdx = it },
            mirrorX = mirrorX,
            onToggleMirror = { mirrorX = !mirrorX },
            breakableCount = breakableCount,
            onClear = {
              gridCells.clear()
              statusMessage = "Grid cleared"
            },
            onStarter = ::fillStarterPattern,
            onSave = {
              if (breakableCount == 0) {
                statusMessage = "Add at least 1 breakable brick first"
                return@EditorControlsPanel
              }
              scope.launch {
                val savedId = viewModel.saveCustomLevel(
                  existingId = editingId,
                  title = levelTitle,
                  cells = gridCells.values.toList(),
                )
                editingId = savedId
                statusMessage = "Saved \"$levelTitle\""
              }
            },
            onTestPlay = {
              if (breakableCount == 0) {
                statusMessage = "Add at least 1 breakable brick to test"
                return@EditorControlsPanel
              }
              scope.launch {
                val savedId = viewModel.saveCustomLevel(
                  existingId = editingId,
                  title = levelTitle,
                  cells = gridCells.values.toList(),
                )
                editingId = savedId
                onTestPlay(savedId)
              }
            },
          )
        }

        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "SAVED CUSTOM ARENAS (${customLevels.size})",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            if (editingId != null) {
              Surface(
                onClick = {
                  editingId = null
                  levelTitle = "New Arena"
                  fillStarterPattern()
                },
                color = ElevatedNavy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
              ) {
                Text(
                  text = "NEW BLANK",
                  style = MaterialTheme.typography.labelSmall,
                  color = ElectricCyan,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }

        if (customLevels.isEmpty()) {
          item {
            Surface(
              color = DeepSlate,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardStroke, RoundedCornerShape(16.dp)),
            ) {
              Text(
                text = "Paint bricks above and tap Save to store custom arenas here.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(customLevels, key = { it.id }) { custom ->
            SavedCustomLevelCard(
              custom = custom,
              isEditing = custom.id == editingId,
              onPlay = { onTestPlay(custom.id) },
              onEdit = {
                loadPattern(LevelCodec.decode(custom.gridData), custom.id, custom.title)
                statusMessage = "Loaded \"${custom.title}\""
              },
              onDelete = {
                if (editingId == custom.id) editingId = null
                viewModel.deleteCustomLevel(custom.id)
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EditorHeader(breakableCount: Int, statusMessage: String?) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = "LEVEL DESIGNER", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
      Text(
        text = statusMessage ?: "Tap or drag across the grid to paint bricks",
        style = MaterialTheme.typography.bodyMedium,
        color = if (statusMessage != null) EmeraldLime else TextSecondary,
      )
    }
    Surface(
      color = ElevatedNavy,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.border(1.dp, CardStroke, RoundedCornerShape(14.dp)),
    ) {
      Text(
        text = "$breakableCount BRICKS",
        style = MaterialTheme.typography.labelMedium,
        color = ElectricCyan,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )
    }
  }
}

@Composable
private fun EditorCanvasGrid(
  gridCells: Map<Int, BrickCell>,
  onPaintCell: (row: Int, col: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .aspectRatio(1.42f)
      .clip(RoundedCornerShape(18.dp))
      .background(DeepSlate)
      .border(1.5.dp, CardStroke, RoundedCornerShape(18.dp))
      .padding(8.dp)
      .testTag("editor_canvas_grid")
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            val col = ((offset.x / size.width) * EDITOR_COLS).toInt().coerceIn(0, EDITOR_COLS - 1)
            val row = ((offset.y / size.height) * EDITOR_ROWS).toInt().coerceIn(0, EDITOR_ROWS - 1)
            onPaintCell(row, col)
          }
        }
        .pointerInput(Unit) {
          detectDragGestures { change, _ ->
            change.consume()
            val pos = change.position
            if (pos.x in 0f..size.width.toFloat() && pos.y in 0f..size.height.toFloat()) {
              val col = ((pos.x / size.width) * EDITOR_COLS).toInt().coerceIn(0, EDITOR_COLS - 1)
              val row = ((pos.y / size.height) * EDITOR_ROWS).toInt().coerceIn(0, EDITOR_ROWS - 1)
              onPaintCell(row, col)
            }
          }
        }
    ) {
      val gap = 3.dp.toPx()
      val cellW = (size.width - gap * (EDITOR_COLS - 1)) / EDITOR_COLS
      val cellH = (size.height - gap * (EDITOR_ROWS - 1)) / EDITOR_ROWS

      // Center symmetry guide
      val midX = size.width * 0.5f
      drawLine(
        color = ElectricCyan.copy(alpha = 0.22f),
        start = Offset(midX, 0f),
        end = Offset(midX, size.height),
        strokeWidth = 1.5f,
      )

      for (r in 0 until EDITOR_ROWS) {
        for (c in 0 until EDITOR_COLS) {
          val x = c * (cellW + gap)
          val y = r * (cellH + gap)
          val cell = gridCells[r * 100 + c]

          if (cell == null || cell.type == BrickType.EMPTY) {
            drawRoundRect(
              color = ObsidianVoid.copy(alpha = 0.65f),
              topLeft = Offset(x, y),
              size = Size(cellW, cellH),
              cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
              color = CardStroke.copy(alpha = 0.35f),
              topLeft = Offset(x, y),
              size = Size(cellW, cellH),
              cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
              style = Stroke(width = 1f),
            )
          } else {
            val baseColor = when (cell.type) {
              BrickType.EXPLOSIVE -> CoralDanger
              BrickType.BUMPER -> SolarAmber
              BrickType.ARMORED_2 -> ElectricCyan
              BrickType.ARMORED_3 -> VioletPulse
              else -> BrickPaletteColors[cell.colorIndex.mod(BrickPaletteColors.size)]
            }
            if (cell.type == BrickType.BUMPER) {
              drawCircle(
                color = baseColor.copy(alpha = 0.28f),
                radius = minOf(cellW, cellH) * 0.45f,
                center = Offset(x + cellW * 0.5f, y + cellH * 0.5f),
              )
              drawCircle(
                color = baseColor,
                radius = minOf(cellW, cellH) * 0.42f,
                center = Offset(x + cellW * 0.5f, y + cellH * 0.5f),
                style = Stroke(width = 2.5f),
              )
            } else {
              drawRoundRect(
                color = baseColor,
                topLeft = Offset(x, y),
                size = Size(cellW, cellH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
              )
              if (cell.type == BrickType.ARMORED_2 || cell.type == BrickType.ARMORED_3) {
                drawRoundRect(
                  color = Color.White.copy(alpha = 0.7f),
                  topLeft = Offset(x + 2f, y + 2f),
                  size = Size(cellW - 4f, cellH - 4f),
                  cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                  style = Stroke(width = if (cell.type == BrickType.ARMORED_3) 2.5f else 1.5f),
                )
              } else if (cell.type == BrickType.EXPLOSIVE) {
                drawLine(
                  color = SolarAmber,
                  start = Offset(x + 4f, y + 4f),
                  end = Offset(x + cellW - 4f, y + cellH - 4f),
                  strokeWidth = 2f,
                )
                drawLine(
                  color = SolarAmber,
                  start = Offset(x + cellW - 4f, y + 4f),
                  end = Offset(x + 4f, y + cellH - 4f),
                  strokeWidth = 2f,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EditorControlsPanel(
  levelTitle: String,
  onTitleChange: (String) -> Unit,
  selectedType: BrickType,
  onSelectType: (BrickType) -> Unit,
  selectedColorIdx: Int,
  onSelectColor: (Int) -> Unit,
  mirrorX: Boolean,
  onToggleMirror: () -> Unit,
  breakableCount: Int,
  onClear: () -> Unit,
  onStarter: () -> Unit,
  onSave: () -> Unit,
  onTestPlay: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(DeepSlate)
      .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    OutlinedTextField(
      value = levelTitle,
      onValueChange = { if (it.length <= 28) onTitleChange(it) },
      label = { Text("Arena Name") },
      singleLine = true,
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricCyan,
        unfocusedBorderColor = CardStroke,
        focusedLabelColor = ElectricCyan,
        unfocusedLabelColor = TextSecondary,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("editor_name_input"),
    )

    // Brick type selector
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BrickType.entries.forEach { type ->
        val isSelected = type == selectedType
        val chipColor = when (type) {
          BrickType.EMPTY -> TextMuted
          BrickType.STANDARD -> BrickPaletteColors[selectedColorIdx]
          BrickType.ARMORED_2 -> ElectricCyan
          BrickType.ARMORED_3 -> VioletPulse
          BrickType.EXPLOSIVE -> CoralDanger
          BrickType.BUMPER -> SolarAmber
        }
        Surface(
          onClick = { onSelectType(type) },
          color = if (isSelected) chipColor.copy(alpha = 0.22f) else ElevatedNavy,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .height(44.dp)
            .border(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) chipColor else CardStroke,
              shape = RoundedCornerShape(12.dp),
            )
            .testTag("palette_${type.name.lowercase()}"),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
              text = type.displayName,
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) chipColor else TextSecondary,
            )
          }
        }
      }
    }

    if (selectedType == BrickType.STANDARD) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("TINT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        BrickPaletteColors.forEachIndexed { idx, color ->
          val active = idx == selectedColorIdx
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(color)
              .border(if (active) 2.5.dp else 1.dp, if (active) Color.White else Color.Transparent, CircleShape)
              .clickable { onSelectColor(idx) }
              .testTag("color_swatch_$idx"),
          )
        }
      }
    }

    // Tools row: Mirror, Preset, Clear
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        onClick = onToggleMirror,
        color = if (mirrorX) ElectricCyan.copy(alpha = 0.18f) else ElevatedNavy,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .weight(1f)
          .height(46.dp)
          .border(1.dp, if (mirrorX) ElectricCyan else CardStroke, RoundedCornerShape(12.dp))
          .testTag("editor_symmetry_toggle"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier.padding(horizontal = 8.dp),
        ) {
          Icon(Icons.Filled.Flip, contentDescription = null, tint = if (mirrorX) ElectricCyan else TextSecondary, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (mirrorX) "MIRROR ON" else "MIRROR OFF",
            style = MaterialTheme.typography.labelSmall,
            color = if (mirrorX) ElectricCyan else TextSecondary,
          )
        }
      }

      Surface(
        onClick = onStarter,
        color = ElevatedNavy,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .height(46.dp)
          .border(1.dp, CardStroke, RoundedCornerShape(12.dp))
          .testTag("editor_preset_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("PRESET", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
      }

      Surface(
        onClick = onClear,
        color = ElevatedNavy,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .height(46.dp)
          .border(1.dp, CardStroke, RoundedCornerShape(12.dp))
          .testTag("editor_clear_button"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 12.dp),
        ) {
          Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("CLEAR", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
      }
    }

    // Save + Test Play
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onSave,
        enabled = breakableCount > 0,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("editor_save_button"),
      ) {
        Icon(Icons.Filled.Save, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("SAVE", color = ElectricCyan)
      }

      Button(
        onClick = onTestPlay,
        enabled = breakableCount > 0,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .weight(1.2f)
          .height(48.dp)
          .testTag("editor_test_play"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("TEST PLAY", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun SavedCustomLevelsList(
  customLevels: List<CustomLevelEntity>,
  activeEditingId: String?,
  onPlay: (String) -> Unit,
  onEdit: (CustomLevelEntity) -> Unit,
  onDelete: (CustomLevelEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    items(customLevels, key = { it.id }) { custom ->
      SavedCustomLevelCard(
        custom = custom,
        isEditing = custom.id == activeEditingId,
        onPlay = { onPlay(custom.id) },
        onEdit = { onEdit(custom) },
        onDelete = { onDelete(custom) },
      )
    }
  }
}

@Composable
private fun SavedCustomLevelCard(
  custom: CustomLevelEntity,
  isEditing: Boolean,
  onPlay: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val cells = remember(custom.gridData) { LevelCodec.decode(custom.gridData) }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(DeepSlate)
      .border(1.2.dp, if (isEditing) ElectricCyan else CardStroke, RoundedCornerShape(16.dp))
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    MiniLevelPreview(
      cells = cells,
      cols = custom.cols,
      rows = custom.rows,
      modifier = Modifier
        .width(86.dp)
        .height(58.dp),
    )

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = custom.title,
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${cells.count { it.type.breakable }} breakable bricks",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }

    IconButton(
      onClick = onEdit,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("custom_edit_${custom.id}"),
    ) {
      Icon(Icons.Filled.Edit, contentDescription = "Edit custom arena", tint = ElectricCyan)
    }
    IconButton(
      onClick = onPlay,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("custom_play_${custom.id}"),
    ) {
      Icon(Icons.Filled.PlayArrow, contentDescription = "Play custom arena", tint = EmeraldLime)
    }
    IconButton(
      onClick = onDelete,
      modifier = Modifier
        .minimumInteractiveComponentSize()
        .testTag("custom_delete_${custom.id}"),
    ) {
      Icon(Icons.Filled.Delete, contentDescription = "Delete custom arena", tint = CoralDanger)
    }
  }
}
