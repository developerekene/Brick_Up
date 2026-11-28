package com.devekene.brickup.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devekene.brickup.audio.HapticImpact
import com.devekene.brickup.audio.SoundEffect
import com.devekene.brickup.data.model.BrickPaletteColors
import com.devekene.brickup.data.model.BrickType
import com.devekene.brickup.data.model.CampaignStages
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.LevelDefinition
import com.devekene.brickup.data.model.PaddleThemeId
import com.devekene.brickup.data.model.PowerUpType
import com.devekene.brickup.data.repository.RunOutcome
import com.devekene.brickup.game.ActiveBall
import com.devekene.brickup.game.ActiveBrick
import com.devekene.brickup.game.GameEvent
import com.devekene.brickup.game.GameStatus
import com.devekene.brickup.game.PhysicsEngine
import com.devekene.brickup.ui.BrickUpViewModel
import com.devekene.brickup.ui.theme.CardStroke
import com.devekene.brickup.ui.theme.CoralDanger
import com.devekene.brickup.ui.theme.DeepSlate
import com.devekene.brickup.ui.theme.ElectricCyan
import com.devekene.brickup.ui.theme.ElevatedNavy
import com.devekene.brickup.ui.theme.EmeraldLime
import com.devekene.brickup.ui.theme.JetBrainsMonoFamily
import com.devekene.brickup.ui.theme.NeonMagenta
import com.devekene.brickup.ui.theme.ObsidianVoid
import com.devekene.brickup.ui.theme.SolarAmber
import com.devekene.brickup.ui.theme.TextPrimary
import com.devekene.brickup.ui.theme.TextSecondary
import com.devekene.brickup.ui.theme.VioletPulse
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(
  viewModel: BrickUpViewModel,
  levelId: String,
  isCustom: Boolean,
  onNavigateNextStage: (nextStageId: String) -> Unit,
  onExit: () -> Unit,
) {
  val prefs by viewModel.playerPrefs.collectAsStateWithLifecycle()
  val difficulty = DifficultyPreset.entries.firstOrNull {
    it.name == prefs.selectedDifficulty
  } ?: DifficultyPreset.ARCADE
  val theme = PaddleThemeId.fromName(prefs.equippedThemeId)

  var level by remember { mutableStateOf<LevelDefinition?>(null) }
  var loadError by remember { mutableStateOf(false) }
  var runGeneration by remember { mutableIntStateOf(0) }

  LaunchedEffect(levelId, isCustom) {
    val loaded = viewModel.loadLevelForPlay(levelId, isCustom)
    if (loaded == null) {
      loadError = true
    } else {
      level = loaded
      runGeneration++
    }
  }

  if (loadError) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianVoid),
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Stage could not be loaded", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        Button(onClick = onExit) { Text("Back to Arcade") }
      }
    }
    return
  }

  val activeLevel = level
  if (activeLevel == null) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianVoid),
    ) {
      CircularProgressIndicator(color = ElectricCyan)
    }
    return
  }

  val engine = remember(activeLevel.id, runGeneration, difficulty) {
    PhysicsEngine(activeLevel, difficulty)
  }

  var frameTick by remember { mutableIntStateOf(0) }
  var uiStatus by remember(engine) { mutableStateOf(engine.status) }
  var uiScore by remember(engine) { mutableIntStateOf(engine.score) }
  var uiLives by remember(engine) { mutableIntStateOf(engine.lives) }
  var uiCombo by remember(engine) { mutableIntStateOf(engine.comboCount) }
  var uiWideSec by remember(engine) { mutableIntStateOf(0) }
  var uiStickySec by remember(engine) { mutableIntStateOf(0) }
  var uiSlowSec by remember(engine) { mutableIntStateOf(0) }
  var runOutcome by remember(engine) { mutableStateOf<RunOutcome?>(null) }
  var resultRecorded by remember(engine) { mutableStateOf(false) }

  // Headset / keyboard smooth hold movement flags
  var holdLeft by remember { mutableStateOf(false) }
  var holdRight by remember { mutableStateOf(false) }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  // Pause automatically if app goes to background
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, engine) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE && engine.status == GameStatus.PLAYING) {
        engine.status = GameStatus.PAUSED
        uiStatus = GameStatus.PAUSED
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  BackHandler {
    when (uiStatus) {
      GameStatus.PLAYING -> {
        engine.status = GameStatus.PAUSED
        uiStatus = GameStatus.PAUSED
      }
      GameStatus.PAUSED -> {
        engine.status = GameStatus.PLAYING
        uiStatus = GameStatus.PLAYING
      }
      else -> onExit()
    }
  }

  // Record final outcome to Room once on Victory or Game Over
  LaunchedEffect(uiStatus, engine) {
    if (!resultRecorded && (uiStatus == GameStatus.VICTORY || uiStatus == GameStatus.GAME_OVER)) {
      resultRecorded = true
      val cleared = uiStatus == GameStatus.VICTORY
      val stars = if (cleared) engine.calculateStars() else 0
      runOutcome = viewModel.recordRunResult(
        level = activeLevel,
        score = engine.score,
        stars = stars,
        maxCombo = engine.maxCombo,
        difficulty = difficulty,
        cleared = cleared,
      )
    }
  }

  // Dedicated 60fps Canvas loop using display vsync via withFrameNanos
  LaunchedEffect(engine) {
    viewModel.audioEngine.start()
    var lastNanos = 0L
    while (true) {
      withFrameNanos { nanos ->
        if (lastNanos != 0L) {
          val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)

          if (engine.status == GameStatus.PLAYING || engine.status == GameStatus.READY) {
            if (holdLeft && !holdRight) {
              engine.movePaddleTo(engine.paddleX - 960f * dt)
            } else if (holdRight && !holdLeft) {
              engine.movePaddleTo(engine.paddleX + 960f * dt)
            }
          }

          engine.step(dt) { event ->
            when (event) {
              GameEvent.WallBounce -> {
                viewModel.audioEngine.play(SoundEffect.WALL_BOUNCE, 0.48f)
                viewModel.hapticEngine.trigger(HapticImpact.LIGHT)
              }
              GameEvent.PaddleHit -> {
                viewModel.audioEngine.play(SoundEffect.PADDLE_HIT, 0.72f)
                viewModel.hapticEngine.trigger(HapticImpact.MEDIUM)
              }
              is GameEvent.BrickHit -> {
                viewModel.audioEngine.playComboBrick(event.combo)
                viewModel.hapticEngine.trigger(HapticImpact.LIGHT)
              }
              GameEvent.ArmoredClang -> {
                viewModel.audioEngine.play(SoundEffect.ARMORED_CLANG, 0.72f)
                viewModel.hapticEngine.trigger(HapticImpact.MEDIUM)
              }
              GameEvent.Explosion -> {
                viewModel.audioEngine.play(SoundEffect.EXPLOSION, 0.92f)
                viewModel.hapticEngine.trigger(HapticImpact.HEAVY)
              }
              GameEvent.BumperDing -> {
                viewModel.audioEngine.play(SoundEffect.BUMPER_DING, 0.75f)
                viewModel.hapticEngine.trigger(HapticImpact.MEDIUM)
              }
              is GameEvent.PowerUpCollected -> {
                viewModel.audioEngine.play(SoundEffect.POWER_UP, 0.85f)
                viewModel.hapticEngine.trigger(HapticImpact.MEDIUM)
              }
              GameEvent.LifeLost -> {
                viewModel.audioEngine.play(SoundEffect.LIFE_LOST, 0.82f)
                viewModel.hapticEngine.trigger(HapticImpact.HEAVY)
              }
              GameEvent.StageCleared -> {
                viewModel.audioEngine.play(SoundEffect.STAGE_CLEAR, 0.90f)
                viewModel.hapticEngine.trigger(HapticImpact.HEAVY)
              }
            }
          }

          if (uiStatus != engine.status) uiStatus = engine.status
          if (uiScore != engine.score) uiScore = engine.score
          if (uiLives != engine.lives) uiLives = engine.lives
          if (uiCombo != engine.comboCount) uiCombo = engine.comboCount
          val wideCeil = kotlin.math.ceil(engine.wideTimer).toInt()
          val stickyCeil = kotlin.math.ceil(engine.stickyTimer).toInt()
          val slowCeil = kotlin.math.ceil(engine.slowMoTimer).toInt()
          if (uiWideSec != wideCeil) uiWideSec = wideCeil
          if (uiStickySec != stickyCeil) uiStickySec = stickyCeil
          if (uiSlowSec != slowCeil) uiSlowSec = slowCeil

          frameTick++
        }
        lastNanos = nanos
      }
    }
  }

  val textMeasurer = rememberTextMeasurer()
  val popupStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = TextPrimary,
    )
  }
  val capsuleStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      color = Color.White,
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid)
      .statusBarsPadding()
      .navigationBarsPadding()
      .focusRequester(focusRequester)
      .focusable()
      .onPreviewKeyEvent { keyEvent ->
        val isDown = keyEvent.type == KeyEventType.KeyDown
        val isUp = keyEvent.type == KeyEventType.KeyUp
        when (keyEvent.key) {
          Key.DirectionLeft, Key.A -> {
            if (isDown) holdLeft = true
            if (isUp) holdLeft = false
            true
          }
          Key.DirectionRight, Key.D -> {
            if (isDown) holdRight = true
            if (isUp) holdRight = false
            true
          }
          Key.Spacebar, Key.Enter, Key.DirectionCenter -> {
            if (isDown) engine.launchDockedBalls()
            true
          }
          else -> false
        }
      },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top HUD Bar
    GameHudBar(
      title = activeLevel.title,
      difficulty = difficulty,
      score = uiScore,
      lives = uiLives,
      combo = uiCombo,
      wideSec = uiWideSec,
      stickySec = uiStickySec,
      slowSec = uiSlowSec,
      onPause = {
        if (engine.status == GameStatus.PLAYING || engine.status == GameStatus.READY) {
          engine.status = GameStatus.PAUSED
          uiStatus = GameStatus.PAUSED
        } else if (engine.status == GameStatus.PAUSED) {
          engine.status = GameStatus.PLAYING
          uiStatus = GameStatus.PLAYING
        }
      },
      onBack = onExit,
    )

    // Centered 1 : 1.44 Arena Box (scales cleanly on phones, foldables, tablets & standalone headsets)
    BoxWithConstraints(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      val arenaRatio = PhysicsEngine.ARENA_WIDTH / PhysicsEngine.ARENA_HEIGHT
      val boxModifier = if (maxWidth / maxHeight > arenaRatio) {
        Modifier
          .fillMaxHeight()
          .aspectRatio(arenaRatio)
      } else {
        Modifier
          .fillMaxWidth()
          .aspectRatio(arenaRatio)
      }

      Box(
        modifier = boxModifier
          .clip(RoundedCornerShape(18.dp))
          .background(DeepSlate)
          .border(
            width = 1.8.dp,
            color = if (uiSlowSec > 0) SolarAmber.copy(alpha = 0.75f) else CardStroke,
            shape = RoundedCornerShape(18.dp),
          )
          .testTag("game_arena_canvas")
      ) {
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(engine) {
              awaitPointerEventScope {
                var downX = 0f
                var movedDistance = 0f
                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull() ?: continue
                  val arenaX = (change.position.x / size.width.toFloat()) * PhysicsEngine.ARENA_WIDTH

                  when (event.type) {
                    PointerEventType.Press -> {
                      downX = change.position.x
                      movedDistance = 0f
                      if (engine.status == GameStatus.READY || engine.status == GameStatus.PLAYING) {
                        engine.movePaddleTo(arenaX)
                      }
                      change.consume()
                    }
                    PointerEventType.Move -> {
                      if (change.pressed && (engine.status == GameStatus.READY || engine.status == GameStatus.PLAYING)) {
                        movedDistance += abs(change.position.x - downX)
                        downX = change.position.x
                        engine.movePaddleTo(arenaX)
                        change.consume()
                      }
                    }
                    PointerEventType.Release -> {
                      if (engine.status == GameStatus.READY || engine.status == GameStatus.PLAYING) {
                        if (engine.balls.any { it.docked }) {
                          engine.launchDockedBalls()
                          uiStatus = engine.status
                        }
                      }
                      change.consume()
                    }
                  }
                }
              }
            }
        ) {
          // Read frameTick so Compose redraws smoothly on each vsync tick
          @Suppress("UNUSED_VARIABLE")
          val tick = frameTick

          drawArenaFrame(
            engine = engine,
            theme = theme,
            textMeasurer = textMeasurer,
            popupStyle = popupStyle,
            capsuleStyle = capsuleStyle,
          )
        }

        // Launch prompt on READY state
        if (uiStatus == GameStatus.READY) {
          Surface(
            color = ObsidianVoid.copy(alpha = 0.84f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .align(Alignment.Center)
              .padding(top = 120.dp)
              .border(1.dp, ElectricCyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
          ) {
            Text(
              text = "DRAG TO AIM  •  TAP TO LAUNCH",
              style = MaterialTheme.typography.labelLarge,
              color = ElectricCyan,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
          }
        }

        // Pause Overlay
        if (uiStatus == GameStatus.PAUSED) {
          PauseOverlay(
            soundEnabled = prefs.soundEnabled,
            hapticsEnabled = prefs.hapticsEnabled,
            onToggleSound = { viewModel.toggleSound() },
            onToggleHaptics = { viewModel.toggleHaptics() },
            onResume = {
              engine.status = GameStatus.PLAYING
              uiStatus = GameStatus.PLAYING
            },
            onRestart = { runGeneration++ },
            onExit = onExit,
          )
        }

        // Victory / Game Over Overlays
        if (uiStatus == GameStatus.VICTORY) {
          val nextStage = if (!activeLevel.isCustom) {
            CampaignStages.stages.firstOrNull { it.stageNumber == activeLevel.stageNumber + 1 }
          } else null

          VictoryOverlay(
            levelTitle = activeLevel.title,
            score = uiScore,
            stars = engine.calculateStars(),
            maxCombo = engine.maxCombo,
            outcome = runOutcome,
            nextStageTitle = nextStage?.title,
            onNextStage = nextStage?.let { { onNavigateNextStage(it.id) } },
            onReplay = { runGeneration++ },
            onExit = onExit,
          )
        } else if (uiStatus == GameStatus.GAME_OVER) {
          GameOverOverlay(
            score = uiScore,
            remainingBricks = engine.remainingBreakableBricks,
            onRetry = { runGeneration++ },
            onExit = onExit,
          )
        }
      }
    }
  }
}

private fun DrawScope.drawArenaFrame(
  engine: PhysicsEngine,
  theme: PaddleThemeId,
  textMeasurer: TextMeasurer,
  popupStyle: TextStyle,
  capsuleStyle: TextStyle,
) {
  val sx = size.width / PhysicsEngine.ARENA_WIDTH
  val sy = size.height / PhysicsEngine.ARENA_HEIGHT

  val shakeX = if (engine.screenShakeTimer > 0f) {
    (Random.nextFloat() * 2f - 1f) * engine.screenShakeIntensity * sx
  } else 0f
  val shakeY = if (engine.screenShakeTimer > 0f) {
    (Random.nextFloat() * 2f - 1f) * engine.screenShakeIntensity * sy
  } else 0f

  // Subtle synth grid
  val stepX = 100f * sx
  val stepY = 120f * sy
  var gx = stepX
  while (gx < size.width) {
    drawLine(CardStroke.copy(alpha = 0.22f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
    gx += stepX
  }
  var gy = stepY
  while (gy < size.height) {
    drawLine(CardStroke.copy(alpha = 0.22f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
    gy += stepY
  }

  // Slow-mo subtle tint
  if (engine.slowMoTimer > 0f) {
    drawRect(color = SolarAmber.copy(alpha = 0.05f), size = size)
  }

  // Draw bricks
  for (i in 0 until engine.bricks.size) {
    val brick = engine.bricks[i]
    if (brick.hp <= 0) continue
    drawBrick(brick, sx, sy, shakeX, shakeY)
  }

  // Draw shockwaves
  for (sw in engine.shockwaves) {
    if (!sw.active) continue
    val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
    drawCircle(
      color = SolarAmber.copy(alpha = alpha * 0.7f),
      radius = sw.radius * sx,
      center = Offset(sw.x * sx + shakeX, sw.y * sy + shakeY),
      style = Stroke(width = 4f * sx),
    )
  }

  // Draw particles
  for (p in engine.particles) {
    if (!p.active) continue
    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
    drawCircle(
      color = Color(p.colorArgb).copy(alpha = alpha),
      radius = p.size * sx * alpha,
      center = Offset(p.x * sx + shakeX, p.y * sy + shakeY),
    )
  }

  // Draw falling power-ups
  for (drop in engine.powerUps) {
    val capW = drop.width * sx
    val capH = drop.height * sy
    val left = drop.x * sx - capW * 0.5f + shakeX
    val top = drop.y * sy - capH * 0.5f + shakeY
    val capColor = Color(drop.type.colorHex)

    drawRoundRect(
      color = capColor.copy(alpha = 0.25f),
      topLeft = Offset(left - 3f, top - 3f),
      size = Size(capW + 6f, capH + 6f),
      cornerRadius = CornerRadius(capH * 0.6f, capH * 0.6f),
    )
    drawRoundRect(
      color = capColor,
      topLeft = Offset(left, top),
      size = Size(capW, capH),
      cornerRadius = CornerRadius(capH * 0.5f, capH * 0.5f),
    )
    val measured = textMeasurer.measure(drop.type.code, capsuleStyle)
    drawText(
      textLayoutResult = measured,
      topLeft = Offset(
        left + (capW - measured.size.width) * 0.5f,
        top + (capH - measured.size.height) * 0.5f,
      ),
    )
  }

  // Draw paddle
  val halfPW = engine.currentPaddleWidth * 0.5f * sx
  val paddleCenterX = engine.paddleX * sx + shakeX
  val paddleTop = PhysicsEngine.PADDLE_Y * sy + shakeY
  val paddleH = PhysicsEngine.PADDLE_HEIGHT * sy

  if (engine.stickyTimer > 0f) {
    drawRoundRect(
      color = EmeraldLime.copy(alpha = 0.30f),
      topLeft = Offset(paddleCenterX - halfPW - 6f, paddleTop - 6f),
      size = Size(halfPW * 2f + 12f, paddleH + 12f),
      cornerRadius = CornerRadius(paddleH * 0.6f, paddleH * 0.6f),
    )
  } else {
    drawRoundRect(
      color = theme.paddleStartColor.copy(alpha = 0.25f),
      topLeft = Offset(paddleCenterX - halfPW - 4f, paddleTop - 4f),
      size = Size(halfPW * 2f + 8f, paddleH + 8f),
      cornerRadius = CornerRadius(paddleH * 0.6f, paddleH * 0.6f),
    )
  }

  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(theme.paddleStartColor, theme.paddleEndColor),
      startX = paddleCenterX - halfPW,
      endX = paddleCenterX + halfPW,
    ),
    topLeft = Offset(paddleCenterX - halfPW, paddleTop),
    size = Size(halfPW * 2f, paddleH),
    cornerRadius = CornerRadius(paddleH * 0.45f, paddleH * 0.45f),
  )

  drawRoundRect(
    color = theme.paddleCoreGlow.copy(alpha = 0.85f),
    topLeft = Offset(paddleCenterX - halfPW * 0.55f, paddleTop + paddleH * 0.22f),
    size = Size(halfPW * 1.1f, paddleH * 0.28f),
    cornerRadius = CornerRadius(paddleH * 0.2f, paddleH * 0.2f),
  )

  // Draw aim guide for docked balls
  for (ball in engine.balls) {
    if (ball.docked) {
      val offsetRatio = (ball.dockedOffset / (engine.currentPaddleWidth * 0.5f)).coerceIn(-0.85f, 0.85f)
      val angleDeg = if (abs(offsetRatio) < 0.06f) 16f else offsetRatio * PhysicsEngine.MAX_BOUNCE_ANGLE_DEG
      val rad = angleDeg * (Math.PI / 180.0).toFloat()
      val bx = ball.x * sx + shakeX
      val by = ball.y * sy + shakeY
      val guideLen = 110f * sx
      drawLine(
        color = ElectricCyan.copy(alpha = 0.48f),
        start = Offset(bx, by),
        end = Offset(bx + sin(rad) * guideLen, by - cos(rad) * guideLen),
        strokeWidth = 2.5f * sx,
      )
    }
  }

  // Draw balls + trails
  for (ball in engine.balls) {
    if (!ball.docked && ball.trailCount > 1) {
      for (t in 0 until ball.trailCount) {
        val idx = (ball.trailHead - 1 - t + ActiveBall.TRAIL_LEN) % ActiveBall.TRAIL_LEN
        val frac = 1f - (t.toFloat() / ball.trailCount)
        drawCircle(
          color = theme.ballTrailColor.copy(alpha = frac * 0.28f),
          radius = ball.radius * sx * (0.35f + 0.55f * frac),
          center = Offset(ball.trailX[idx] * sx + shakeX, ball.trailY[idx] * sy + shakeY),
        )
      }
    }

    val bx = ball.x * sx + shakeX
    val by = ball.y * sy + shakeY
    val br = ball.radius * sx
    drawCircle(
      color = theme.ballTrailColor.copy(alpha = 0.28f),
      radius = br * 1.55f,
      center = Offset(bx, by),
    )
    drawCircle(
      color = theme.ballCoreColor,
      radius = br,
      center = Offset(bx, by),
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.7f),
      radius = br * 0.36f,
      center = Offset(bx - br * 0.26f, by - br * 0.26f),
    )
  }

  // Floating score popups
  for (pop in engine.popups) {
    if (!pop.active) continue
    val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
    val measured = textMeasurer.measure(
      pop.text,
      popupStyle.copy(color = TextPrimary.copy(alpha = alpha)),
    )
    drawText(
      textLayoutResult = measured,
      topLeft = Offset(
        pop.x * sx - measured.size.width * 0.5f + shakeX,
        pop.y * sy - measured.size.height * 0.5f + shakeY,
      ),
    )
  }
}

private fun DrawScope.drawBrick(
  brick: ActiveBrick,
  sx: Float,
  sy: Float,
  shakeX: Float,
  shakeY: Float,
) {
  val left = brick.left * sx + shakeX
  val top = brick.top * sy + shakeY
  val width = (brick.right - brick.left) * sx
  val height = (brick.bottom - brick.top) * sy
  val corner = 6f * sx

  if (brick.type == BrickType.BUMPER) {
    val cx = left + width * 0.5f
    val cy = top + height * 0.5f
    val pulseBoost = if (brick.pulseTimer > 0f) (brick.pulseTimer / 0.28f) * 6f * sx else 0f
    val r = minOf(width, height) * 0.44f + pulseBoost
    drawCircle(color = SolarAmber.copy(alpha = 0.22f), radius = r + 4f * sx, center = Offset(cx, cy))
    drawCircle(color = ElevatedNavy, radius = r, center = Offset(cx, cy))
    drawCircle(color = SolarAmber, radius = r, center = Offset(cx, cy), style = Stroke(width = 3f * sx))
    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = r * 0.32f, center = Offset(cx, cy))
    return
  }

  val baseColor = when (brick.type) {
    BrickType.EXPLOSIVE -> CoralDanger
    BrickType.ARMORED_2 -> ElectricCyan
    BrickType.ARMORED_3 -> VioletPulse
    else -> BrickPaletteColors[brick.colorIndex.mod(BrickPaletteColors.size)]
  }

  val flashMix = if (brick.pulseTimer > 0f) (brick.pulseTimer / 0.2f).coerceIn(0f, 0.7f) else 0f

  drawRoundRect(
    color = if (flashMix > 0f) Color.White.copy(alpha = 0.8f) else baseColor,
    topLeft = Offset(left, top),
    size = Size(width, height),
    cornerRadius = CornerRadius(corner, corner),
  )

  // Top highlight bevel
  drawRoundRect(
    color = Color.White.copy(alpha = 0.28f),
    topLeft = Offset(left + 2f * sx, top + 2f * sy),
    size = Size(width - 4f * sx, height * 0.28f),
    cornerRadius = CornerRadius(corner * 0.6f, corner * 0.6f),
  )

  // Special visual indicators for Armored & Explosive bricks
  if (brick.type == BrickType.ARMORED_2 || brick.type == BrickType.ARMORED_3) {
    drawRoundRect(
      color = Color.White.copy(alpha = 0.78f),
      topLeft = Offset(left + 1.5f * sx, top + 1.5f * sy),
      size = Size(width - 3f * sx, height - 3f * sy),
      cornerRadius = CornerRadius(corner, corner),
      style = Stroke(width = 2.2f * sx),
    )
    // HP pips
    val pipR = 3.2f * sx
    val spacing = 10f * sx
    val startX = left + width * 0.5f - ((brick.hp - 1) * spacing) * 0.5f
    val pipY = top + height * 0.62f
    for (p in 0 until brick.hp) {
      drawCircle(color = Color.White, radius = pipR, center = Offset(startX + p * spacing, pipY))
    }
    // Crack mark when damaged
    if (brick.hp < brick.maxHp) {
      drawLine(
        color = ObsidianVoid.copy(alpha = 0.75f),
        start = Offset(left + width * 0.25f, top + 3f * sy),
        end = Offset(left + width * 0.48f, top + height * 0.55f),
        strokeWidth = 2f * sx,
      )
      drawLine(
        color = ObsidianVoid.copy(alpha = 0.75f),
        start = Offset(left + width * 0.48f, top + height * 0.55f),
        end = Offset(left + width * 0.38f, top + height - 3f * sy),
        strokeWidth = 2f * sx,
      )
    }
  } else if (brick.type == BrickType.EXPLOSIVE) {
    val cx = left + width * 0.5f
    val cy = top + height * 0.5f
    drawCircle(color = SolarAmber, radius = minOf(width, height) * 0.26f, center = Offset(cx, cy))
    drawLine(
      color = ObsidianVoid,
      start = Offset(cx - 6f * sx, cy - 6f * sy),
      end = Offset(cx + 6f * sx, cy + 6f * sy),
      strokeWidth = 2.2f * sx,
    )
    drawLine(
      color = ObsidianVoid,
      start = Offset(cx + 6f * sx, cy - 6f * sy),
      end = Offset(cx - 6f * sx, cy + 6f * sy),
      strokeWidth = 2.2f * sx,
    )
  }
}

@Composable
private fun GameHudBar(
  title: String,
  difficulty: DifficultyPreset,
  score: Int,
  lives: Int,
  combo: Int,
  wideSec: Int,
  stickySec: Int,
  slowSec: Int,
  onPause: () -> Unit,
  onBack: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 720.dp)
      .padding(horizontal = 12.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("game_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit stage", tint = TextPrimary)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = difficulty.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
          )
        }
      }

      Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 6.dp)) {
        Text(
          text = score.toString().padStart(5, '0'),
          style = MaterialTheme.typography.titleLarge,
          color = ElectricCyan,
          modifier = Modifier.testTag("hud_score"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
          for (i in 1..lives.coerceAtMost(5)) {
            Icon(
              imageVector = Icons.Filled.Favorite,
              contentDescription = null,
              tint = NeonMagenta,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }

      IconButton(
        onClick = onPause,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .background(ElevatedNavy)
          .border(1.dp, CardStroke, CircleShape)
          .testTag("pause_button"),
      ) {
        Icon(Icons.Filled.Pause, contentDescription = "Pause game", tint = TextPrimary)
      }
    }

    // Active combo & power-up timers row
    if (combo >= 2 || wideSec > 0 || stickySec > 0 || slowSec > 0) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp),
      ) {
        if (combo >= 2) {
          HudChip(label = "${combo}x COMBO", color = NeonMagenta)
        }
        if (wideSec > 0) {
          HudChip(label = "${PowerUpType.WIDE_PADDLE.title} ${wideSec}s", color = ElectricCyan)
        }
        if (stickySec > 0) {
          HudChip(label = "${PowerUpType.STICKY_CATCH.title} ${stickySec}s", color = EmeraldLime)
        }
        if (slowSec > 0) {
          HudChip(label = "${PowerUpType.SLOW_MO.title} ${slowSec}s", color = SolarAmber)
        }
      }
    }
  }
}

@Composable
private fun HudChip(label: String, color: Color) {
  Surface(
    color = color.copy(alpha = 0.16f),
    shape = RoundedCornerShape(8.dp),
    modifier = Modifier.border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun PauseOverlay(
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onExit: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid.copy(alpha = 0.84f))
      .padding(24.dp),
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 320.dp)
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(DeepSlate)
        .border(1.5.dp, CardStroke, RoundedCornerShape(22.dp))
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = onToggleSound,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(46.dp),
        ) {
          Icon(
            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = null,
            tint = ElectricCyan,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (soundEnabled) "SFX ON" else "MUTED", style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
          onClick = onToggleHaptics,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(46.dp),
        ) {
          Icon(Icons.Filled.Vibration, contentDescription = null, tint = NeonMagenta)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (hapticsEnabled) "HAPTIC" else "OFF", style = MaterialTheme.typography.labelSmall)
        }
      }

      Button(
        onClick = onResume,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("resume_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("RESUME", style = MaterialTheme.typography.labelLarge)
      }

      OutlinedButton(
        onClick = onRestart,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("restart_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("RESTART SECTOR")
      }

      OutlinedButton(
        onClick = onExit,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("exit_stage_button"),
      ) {
        Text("EXIT TO ARCADE", color = CoralDanger)
      }
    }
  }
}

@Composable
private fun VictoryOverlay(
  levelTitle: String,
  score: Int,
  stars: Int,
  maxCombo: Int,
  outcome: RunOutcome?,
  nextStageTitle: String?,
  onNextStage: (() -> Unit)?,
  onReplay: () -> Unit,
  onExit: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid.copy(alpha = 0.86f))
      .padding(24.dp),
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 340.dp)
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(DeepSlate)
        .border(1.5.dp, EmeraldLime.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("SECTOR CLEARED!", style = MaterialTheme.typography.headlineMedium, color = EmeraldLime)
      Text(levelTitle, style = MaterialTheme.typography.titleMedium, color = TextSecondary)

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 1..3) {
          Icon(
            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = null,
            tint = if (i <= stars) SolarAmber else TextSecondary,
            modifier = Modifier.size(34.dp),
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("SCORE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text(score.toString(), style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("MAX COMBO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text("${maxCombo}x", style = MaterialTheme.typography.titleLarge, color = NeonMagenta)
        }
      }

      if (outcome?.isNewBest == true) {
        Surface(color = SolarAmber.copy(alpha = 0.2f), shape = RoundedCornerShape(10.dp)) {
          Text(
            text = "NEW HIGH SCORE!",
            style = MaterialTheme.typography.labelMedium,
            color = SolarAmber,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }

      if (outcome != null && outcome.newlyUnlockedThemes.isNotEmpty()) {
        Surface(color = ElectricCyan.copy(alpha = 0.18f), shape = RoundedCornerShape(10.dp)) {
          Text(
            text = "UNLOCKED SKIN: ${outcome.newlyUnlockedThemes.joinToString { it.title }}",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      if (onNextStage != null && nextStageTitle != null) {
        Button(
          onClick = onNextStage,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.White),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("next_stage_button"),
        ) {
          Text("NEXT: ${nextStageTitle.uppercase()}", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = onReplay,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("REPLAY")
        }
        OutlinedButton(
          onClick = onExit,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("ARCADE")
        }
      }
    }
  }
}

@Composable
private fun GameOverOverlay(
  score: Int,
  remainingBricks: Int,
  onRetry: () -> Unit,
  onExit: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid.copy(alpha = 0.88f))
      .padding(24.dp),
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 320.dp)
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .background(DeepSlate)
        .border(1.5.dp, CoralDanger.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("SHIELDS DEPLETED", style = MaterialTheme.typography.headlineMedium, color = CoralDanger)
      Text("$remainingBricks bricks left", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
      Text("FINAL SCORE: $score", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)

      Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("retry_stage_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("RETRY SECTOR", style = MaterialTheme.typography.labelLarge)
      }

      OutlinedButton(
        onClick = onExit,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("gameover_exit_button"),
      ) {
        Text("BACK TO ARCADE")
      }
    }
  }
}
