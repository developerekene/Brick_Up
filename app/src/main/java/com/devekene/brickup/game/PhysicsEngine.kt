package com.devekene.brickup.game

import com.devekene.brickup.data.model.BrickPaletteColors
import com.devekene.brickup.data.model.BrickType
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.LevelDefinition
import com.devekene.brickup.data.model.PowerUpType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class GameStatus {
  READY,
  PLAYING,
  PAUSED,
  VICTORY,
  GAME_OVER,
}

sealed interface GameEvent {
  data object WallBounce : GameEvent
  data object PaddleHit : GameEvent
  data class BrickHit(val combo: Int) : GameEvent
  data object ArmoredClang : GameEvent
  data object Explosion : GameEvent
  data object BumperDing : GameEvent
  data class PowerUpCollected(val type: PowerUpType) : GameEvent
  data object LifeLost : GameEvent
  data object StageCleared : GameEvent
}

class ActiveBrick(
  val id: Int,
  val row: Int,
  val col: Int,
  val left: Float,
  val top: Float,
  val right: Float,
  val bottom: Float,
  val type: BrickType,
  val colorIndex: Int,
  var hp: Int,
  val maxHp: Int,
  var pulseTimer: Float = 0f,
) {
  val centerX: Float get() = (left + right) * 0.5f
  val centerY: Float get() = (top + bottom) * 0.5f
}

class ActiveBall(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val radius: Float = PhysicsEngine.BALL_RADIUS,
  var docked: Boolean = false,
  var dockedOffset: Float = 0f,
) {
  val trailX = FloatArray(TRAIL_LEN)
  val trailY = FloatArray(TRAIL_LEN)
  var trailHead = 0
  var trailCount = 0

  fun resetTrail() {
    trailHead = 0
    trailCount = 0
  }

  fun recordTrail() {
    trailX[trailHead] = x
    trailY[trailHead] = y
    trailHead = (trailHead + 1) % TRAIL_LEN
    if (trailCount < TRAIL_LEN) trailCount++
  }

  companion object {
    const val TRAIL_LEN = 9
  }
}

class PowerUpDrop(
  var x: Float,
  var y: Float,
  val type: PowerUpType,
  val width: Float = 66f,
  val height: Float = 30f,
  val vy: Float = 265f,
)

class Particle(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var life: Float = 0f,
  var maxLife: Float = 0.4f,
  var size: Float = 7f,
  var colorArgb: Long = 0xFF00E5FF,
)

class Shockwave(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var radius: Float = 0f,
  var maxRadius: Float = 165f,
  var life: Float = 0f,
  var maxLife: Float = 0.32f,
)

class ScorePopup(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var text: String = "",
  var life: Float = 0f,
  var maxLife: Float = 0.65f,
  var colorIndex: Int = 0,
)

class PhysicsEngine(
  val level: LevelDefinition,
  val difficulty: DifficultyPreset,
  private val random: Random = Random.Default,
) {

  companion object {
    const val ARENA_WIDTH = 1000f
    const val ARENA_HEIGHT = 1440f
    const val GRID_SIDE_MARGIN = 32f
    const val GRID_TOP = 112f
    const val BRICK_GAP = 8f
    const val BRICK_HEIGHT = 42f

    const val PADDLE_Y = 1300f
    const val PADDLE_HEIGHT = 24f
    const val BALL_RADIUS = 13.5f
    const val BASE_BALL_SPEED = 780f
    const val MAX_BALL_SPEED_MULT = 1.42f
    const val MAX_BOUNCE_ANGLE_DEG = 64f
    const val EXPLOSION_RADIUS = 152f
    const val MAX_BALLS = 6
    private const val MAX_PARTICLES = 160
    private const val MAX_SHOCKWAVES = 16
    private const val MAX_POPUPS = 24
  }

  var status: GameStatus = GameStatus.READY
  var score: Int = 0
  var lives: Int = difficulty.initialLives
  var comboCount: Int = 0
  var maxCombo: Int = 0
  var elapsedTimeSec: Float = 0f

  var paddleX: Float = ARENA_WIDTH * 0.5f
  var wideTimer: Float = 0f
  var stickyTimer: Float = 0f
  var slowMoTimer: Float = 0f
  var screenShakeTimer: Float = 0f
  var screenShakeIntensity: Float = 0f

  val bricks: MutableList<ActiveBrick> = mutableListOf()
  val balls: MutableList<ActiveBall> = mutableListOf()
  val powerUps: MutableList<PowerUpDrop> = mutableListOf()

  // Pre-allocated pools to guarantee smooth 60fps with zero per-frame GC spikes
  val particles = Array(MAX_PARTICLES) { Particle() }
  val shockwaves = Array(MAX_SHOCKWAVES) { Shockwave() }
  val popups = Array(MAX_POPUPS) { ScorePopup() }
  private var particleCursor = 0
  private var shockwaveCursor = 0
  private var popupCursor = 0

  val currentPaddleWidth: Float
    get() {
      val base = ARENA_WIDTH * difficulty.paddleWidthFraction
      return if (wideTimer > 0f) (base * 1.45f).coerceAtMost(ARENA_WIDTH * 0.42f) else base
    }

  val remainingBreakableBricks: Int
    get() = bricks.count { it.type.breakable && it.hp > 0 }

  val totalBreakableBricks: Int = level.cells.count { it.type.breakable }.coerceAtLeast(1)

  init {
    buildBricks()
    spawnDockedBall()
  }

  private fun buildBricks() {
    bricks.clear()
    val cols = level.cols.coerceAtLeast(1)
    val usableW = ARENA_WIDTH - (GRID_SIDE_MARGIN * 2f) - BRICK_GAP * (cols - 1)
    val brickW = usableW / cols

    level.cells.forEachIndexed { idx, cell ->
      if (cell.type == BrickType.EMPTY) return@forEachIndexed
      val left = GRID_SIDE_MARGIN + cell.col * (brickW + BRICK_GAP)
      val top = GRID_TOP + cell.row * (BRICK_HEIGHT + BRICK_GAP)
      bricks.add(
        ActiveBrick(
          id = idx,
          row = cell.row,
          col = cell.col,
          left = left,
          top = top,
          right = left + brickW,
          bottom = top + BRICK_HEIGHT,
          type = cell.type,
          colorIndex = cell.colorIndex,
          hp = cell.type.maxHp,
          maxHp = cell.type.maxHp,
        )
      )
    }
  }

  fun spawnDockedBall() {
    balls.clear()
    val ball = ActiveBall(
      x = paddleX,
      y = PADDLE_Y - BALL_RADIUS - 1f,
      vx = 0f,
      vy = 0f,
      docked = true,
      dockedOffset = 0f,
    )
    balls.add(ball)
  }

  fun launchDockedBalls() {
    if (status == GameStatus.READY) {
      status = GameStatus.PLAYING
    }
    if (status != GameStatus.PLAYING) return

    val baseSpeed = BASE_BALL_SPEED * difficulty.speedMultiplier
    val halfW = currentPaddleWidth * 0.5f
    var launchedAny = false

    for (ball in balls) {
      if (ball.docked) {
        val offsetRatio = (ball.dockedOffset / halfW).coerceIn(-0.85f, 0.85f)
        val angleDeg = if (abs(offsetRatio) < 0.06f) {
          if (random.nextBoolean()) 16f else -16f
        } else {
          offsetRatio * MAX_BOUNCE_ANGLE_DEG
        }
        val rad = angleDeg * (PI / 180.0).toFloat()
        ball.vx = baseSpeed * sin(rad)
        ball.vy = -baseSpeed * cos(rad)
        ball.docked = false
        ball.resetTrail()
        launchedAny = true
      }
    }
    if (launchedAny) {
      // Gentle serve feedback
    }
  }

  fun movePaddleTo(targetX: Float) {
    val halfW = currentPaddleWidth * 0.5f
    paddleX = targetX.coerceIn(halfW + 6f, ARENA_WIDTH - halfW - 6f)
    for (ball in balls) {
      if (ball.docked) {
        ball.x = (paddleX + ball.dockedOffset).coerceIn(ball.radius + 6f, ARENA_WIDTH - ball.radius - 6f)
        ball.y = PADDLE_Y - ball.radius - 1f
      }
    }
  }

  fun step(rawDt: Float, onEvent: (GameEvent) -> Unit) {
    if (status != GameStatus.PLAYING) {
      updateVisualEffects(rawDt.coerceIn(0f, 0.033f))
      return
    }

    val dt = rawDt.coerceIn(0.001f, 0.033f)
    elapsedTimeSec += dt

    if (wideTimer > 0f) wideTimer = max(0f, wideTimer - dt)
    if (stickyTimer > 0f) stickyTimer = max(0f, stickyTimer - dt)
    if (slowMoTimer > 0f) slowMoTimer = max(0f, slowMoTimer - dt)
    if (screenShakeTimer > 0f) screenShakeTimer = max(0f, screenShakeTimer - dt)

    // Keep paddle within bounds if wide timer just expired
    movePaddleTo(paddleX)

    val speedScale = if (slowMoTimer > 0f) 0.65f else 1.0f
    val maxSpeed = BASE_BALL_SPEED * difficulty.speedMultiplier * MAX_BALL_SPEED_MULT
    val minSpeed = BASE_BALL_SPEED * difficulty.speedMultiplier * 0.88f

    var ballLostThisFrame = false
    val ballIterator = balls.iterator()

    while (ballIterator.hasNext()) {
      val ball = ballIterator.next()
      if (ball.docked) {
        ball.x = (paddleX + ball.dockedOffset).coerceIn(ball.radius + 6f, ARENA_WIDTH - ball.radius - 6f)
        ball.y = PADDLE_Y - ball.radius - 1f
        continue
      }

      ball.recordTrail()

      val ballSpeed = hypot(ball.vx, ball.vy).coerceIn(minSpeed, maxSpeed)
      // Normalize velocity to clamped speed
      val curMag = hypot(ball.vx, ball.vy)
      if (curMag > 0.001f) {
        ball.vx = (ball.vx / curMag) * ballSpeed
        ball.vy = (ball.vy / curMag) * ballSpeed
      }

      val travelDist = ballSpeed * speedScale * dt
      val maxSubStepDist = ball.radius * 0.35f
      val subSteps = ceil(travelDist / maxSubStepDist).toInt().coerceIn(1, 12)
      val subDt = dt / subSteps

      var hitBrickIdInStep = -1
      var lost = false

      for (s in 0 until subSteps) {
        ball.x += ball.vx * speedScale * subDt
        ball.y += ball.vy * speedScale * subDt

        // Left / Right / Top walls
        if (ball.x - ball.radius <= 0f) {
          ball.x = ball.radius
          ball.vx = abs(ball.vx)
          onEvent(GameEvent.WallBounce)
        } else if (ball.x + ball.radius >= ARENA_WIDTH) {
          ball.x = ARENA_WIDTH - ball.radius
          ball.vx = -abs(ball.vx)
          onEvent(GameEvent.WallBounce)
        }

        if (ball.y - ball.radius <= 0f) {
          ball.y = ball.radius
          ball.vy = abs(ball.vy)
          onEvent(GameEvent.WallBounce)
        }

        // Bottom drain
        if (ball.y - ball.radius > ARENA_HEIGHT + 28f) {
          lost = true
          break
        }

        // Paddle collision (only when moving downward)
        val halfPaddleW = currentPaddleWidth * 0.5f
        val paddleLeft = paddleX - halfPaddleW
        val paddleRight = paddleX + halfPaddleW
        if (ball.vy > 0f &&
          ball.y + ball.radius >= PADDLE_Y &&
          ball.y - ball.radius <= PADDLE_Y + PADDLE_HEIGHT &&
          ball.x + ball.radius >= paddleLeft &&
          ball.x - ball.radius <= paddleRight
        ) {
          ball.y = PADDLE_Y - ball.radius - 0.5f
          val hitOffset = ((ball.x - paddleX) / halfPaddleW).coerceIn(-1f, 1f)
          val angleRad = (hitOffset * MAX_BOUNCE_ANGLE_DEG) * (PI / 180.0).toFloat()
          val nextSpeed = (ballSpeed * 1.012f).coerceAtMost(maxSpeed)
          ball.vx = nextSpeed * sin(angleRad)
          ball.vy = -nextSpeed * cos(angleRad)
          comboCount = 0
          hitBrickIdInStep = -1
          onEvent(GameEvent.PaddleHit)

          if (stickyTimer > 0f) {
            ball.docked = true
            ball.dockedOffset = (ball.x - paddleX).coerceIn(-halfPaddleW + 14f, halfPaddleW - 14f)
            ball.resetTrail()
            break
          }
          continue
        }

        // Brick collision (circle-vs-AABB closest point)
        var hitBrick: ActiveBrick? = null
        var bestDistSq = Float.MAX_VALUE
        var hitClosestX = 0f
        var hitClosestY = 0f

        for (i in 0 until bricks.size) {
          val brick = bricks[i]
          if (brick.hp <= 0 || brick.id == hitBrickIdInStep) continue
          val cx = ball.x.coerceIn(brick.left, brick.right)
          val cy = ball.y.coerceIn(brick.top, brick.bottom)
          val dx = ball.x - cx
          val dy = ball.y - cy
          val distSq = dx * dx + dy * dy
          if (distSq <= ball.radius * ball.radius && distSq < bestDistSq) {
            bestDistSq = distSq
            hitBrick = brick
            hitClosestX = cx
            hitClosestY = cy
          }
        }

        if (hitBrick != null) {
          hitBrickIdInStep = hitBrick.id
          resolveBrickReflection(ball, hitBrick, hitClosestX, hitClosestY)
          handleBrickImpact(hitBrick, ball, maxSpeed, onEvent)
        }
      }

      if (lost) {
        ballIterator.remove()
        ballLostThisFrame = true
      }
    }

    if (ballLostThisFrame && balls.isEmpty()) {
      lives -= 1
      comboCount = 0
      wideTimer = 0f
      stickyTimer = 0f
      slowMoTimer = 0f
      powerUps.clear()
      onEvent(GameEvent.LifeLost)
      if (lives <= 0) {
        status = GameStatus.GAME_OVER
      } else {
        spawnDockedBall()
      }
    }

    // Update falling power-ups
    val halfPW = currentPaddleWidth * 0.5f
    val pIter = powerUps.iterator()
    while (pIter.hasNext()) {
      val drop = pIter.next()
      drop.y += drop.vy * dt
      val hitPaddle = drop.y + drop.height * 0.5f >= PADDLE_Y &&
        drop.y - drop.height * 0.5f <= PADDLE_Y + PADDLE_HEIGHT &&
        drop.x + drop.width * 0.5f >= paddleX - halfPW &&
        drop.x - drop.width * 0.5f <= paddleX + halfPW

      if (hitPaddle) {
        applyPowerUp(drop.type)
        onEvent(GameEvent.PowerUpCollected(drop.type))
        pIter.remove()
      } else if (drop.y - drop.height > ARENA_HEIGHT) {
        pIter.remove()
      }
    }

    updateVisualEffects(dt)

    // Check victory
    if (status == GameStatus.PLAYING && remainingBreakableBricks == 0) {
      status = GameStatus.VICTORY
      score += lives * 350
      onEvent(GameEvent.StageCleared)
    }
  }

  private fun resolveBrickReflection(
    ball: ActiveBall,
    brick: ActiveBrick,
    closestX: Float,
    closestY: Float,
  ) {
    val dx = ball.x - closestX
    val dy = ball.y - closestY

    if (abs(dx) < 0.001f && abs(dy) < 0.001f) {
      // Ball center penetrated inside brick: push out along minimum overlap axis
      val overlapLeft = abs(ball.x - brick.left)
      val overlapRight = abs(brick.right - ball.x)
      val overlapTop = abs(ball.y - brick.top)
      val overlapBottom = abs(brick.bottom - ball.y)
      val minX = min(overlapLeft, overlapRight)
      val minY = min(overlapTop, overlapBottom)
      if (minX < minY) {
        ball.vx = if (overlapLeft < overlapRight) -abs(ball.vx) else abs(ball.vx)
      } else {
        ball.vy = if (overlapTop < overlapBottom) -abs(ball.vy) else abs(ball.vy)
      }
      return
    }

    if (abs(dx) > abs(dy)) {
      ball.vx = if (dx > 0f) abs(ball.vx) else -abs(ball.vx)
      val push = ball.radius - abs(dx) + 0.5f
      ball.x += if (dx > 0f) push else -push
    } else {
      ball.vy = if (dy > 0f) abs(ball.vy) else -abs(ball.vy)
      val push = ball.radius - abs(dy) + 0.5f
      ball.y += if (dy > 0f) push else -push
    }

    // Prevent shallow horizontal stalling
    val speed = hypot(ball.vx, ball.vy)
    if (speed > 0.001f && abs(ball.vy) < speed * 0.18f) {
      val signY = if (ball.vy >= 0f) 1f else -1f
      val signX = if (ball.vx >= 0f) 1f else -1f
      ball.vy = signY * speed * 0.22f
      ball.vx = signX * hypot(speed, ball.vy).let {
        kotlin.math.sqrt((speed * speed - ball.vy * ball.vy).coerceAtLeast(1f))
      }
    }
  }

  private fun handleBrickImpact(
    brick: ActiveBrick,
    ball: ActiveBall,
    maxSpeed: Float,
    onEvent: (GameEvent) -> Unit,
  ) {
    comboCount += 1
    if (comboCount > maxCombo) maxCombo = comboCount
    val comboMult = 1f + ((comboCount - 1).coerceAtMost(7)) * 0.25f

    if (brick.type == BrickType.BUMPER) {
      brick.pulseTimer = 0.28f
      val curSpeed = hypot(ball.vx, ball.vy)
      val boosted = (curSpeed * 1.07f).coerceAtMost(maxSpeed)
      if (curSpeed > 0.001f) {
        ball.vx = (ball.vx / curSpeed) * boosted
        ball.vy = (ball.vy / curSpeed) * boosted
      }
      val pts = (brick.type.basePoints * difficulty.scoreMultiplier).toInt()
      score += pts
      spawnParticles(brick.centerX, brick.centerY, 0xFFFFB800, 6)
      spawnPopup(brick.centerX, brick.centerY, "+$pts", 2)
      onEvent(GameEvent.BumperDing)
      return
    }

    brick.hp -= 1
    brick.pulseTimer = 0.16f

    if (brick.hp <= 0) {
      val pts = (brick.type.basePoints * comboMult * difficulty.scoreMultiplier).toInt()
      score += pts
      val colorArgb = brickColorArgb(brick)
      spawnParticles(brick.centerX, brick.centerY, colorArgb, 12)
      val label = if (comboCount >= 2) "+$pts x$comboCount" else "+$pts"
      spawnPopup(brick.centerX, brick.centerY, label, brick.colorIndex)

      if (brick.type == BrickType.EXPLOSIVE) {
        triggerExplosionChain(brick, comboMult)
        onEvent(GameEvent.Explosion)
      } else {
        maybeDropPowerUp(brick)
        onEvent(GameEvent.BrickHit(comboCount))
      }
    } else {
      val pts = (45 * difficulty.scoreMultiplier).toInt()
      score += pts
      spawnParticles(brick.centerX, brick.centerY, 0xFF80F3FF, 5)
      onEvent(GameEvent.ArmoredClang)
    }
  }

  private fun triggerExplosionChain(origin: ActiveBrick, comboMult: Float) {
    val queue = ArrayDeque<ActiveBrick>()
    queue.add(origin)

    while (queue.isNotEmpty()) {
      val current = queue.removeFirst()
      spawnShockwave(current.centerX, current.centerY)
      spawnParticles(current.centerX, current.centerY, 0xFFFF5252, 18)
      screenShakeTimer = 0.24f
      screenShakeIntensity = 12f

      for (i in 0 until bricks.size) {
        val target = bricks[i]
        if (target.hp <= 0 || !target.type.breakable) continue
        val dist = hypot(target.centerX - current.centerX, target.centerY - current.centerY)
        if (dist <= EXPLOSION_RADIUS) {
          target.hp -= 1
          target.pulseTimer = 0.2f
          if (target.hp <= 0) {
            val pts = (target.type.basePoints * comboMult * difficulty.scoreMultiplier).toInt()
            score += pts
            spawnParticles(target.centerX, target.centerY, brickColorArgb(target), 10)
            spawnPopup(target.centerX, target.centerY, "+$pts", target.colorIndex)
            if (target.type == BrickType.EXPLOSIVE) {
              queue.add(target)
            } else {
              maybeDropPowerUp(target)
            }
          }
        }
      }
    }
  }

  private fun maybeDropPowerUp(brick: ActiveBrick) {
    if (powerUps.size >= 5) return
    if (random.nextFloat() <= difficulty.powerUpChance) {
      val types = PowerUpType.entries
      val chosen = types[random.nextInt(types.size)]
      powerUps.add(PowerUpDrop(x = brick.centerX, y = brick.centerY, type = chosen))
    }
  }

  private fun applyPowerUp(type: PowerUpType) {
    score += 120
    when (type) {
      PowerUpType.WIDE_PADDLE -> {
        wideTimer = type.durationSec
        movePaddleTo(paddleX)
      }
      PowerUpType.STICKY_CATCH -> {
        stickyTimer = type.durationSec
      }
      PowerUpType.SLOW_MO -> {
        slowMoTimer = type.durationSec
      }
      PowerUpType.MULTI_BALL -> {
        val existingLaunched = balls.filter { !it.docked }
        val source = existingLaunched.firstOrNull() ?: balls.firstOrNull() ?: return
        if (source.docked) {
          launchDockedBalls()
        }
        val speed = hypot(source.vx, source.vy).coerceAtLeast(BASE_BALL_SPEED * difficulty.speedMultiplier)
        val angles = listOf(-0.42f, 0.42f)
        for (delta in angles) {
          if (balls.size >= MAX_BALLS) break
          val baseAngle = kotlin.math.atan2(source.vx.toDouble(), (-source.vy).toDouble()).toFloat()
          val newAngle = baseAngle + delta
          balls.add(
            ActiveBall(
              x = source.x,
              y = source.y,
              vx = speed * sin(newAngle),
              vy = -speed * cos(newAngle),
              docked = false,
            )
          )
        }
      }
    }
  }

  private fun updateVisualEffects(dt: Float) {
    for (i in 0 until bricks.size) {
      val b = bricks[i]
      if (b.pulseTimer > 0f) b.pulseTimer = max(0f, b.pulseTimer - dt)
    }
    for (p in particles) {
      if (!p.active) continue
      p.life -= dt
      if (p.life <= 0f) {
        p.active = false
      } else {
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vy += 420f * dt
      }
    }
    for (sw in shockwaves) {
      if (!sw.active) continue
      sw.life -= dt
      if (sw.life <= 0f) {
        sw.active = false
      } else {
        val progress = 1f - (sw.life / sw.maxLife)
        sw.radius = sw.maxRadius * progress
      }
    }
    for (pop in popups) {
      if (!pop.active) continue
      pop.life -= dt
      if (pop.life <= 0f) {
        pop.active = false
      } else {
        pop.y -= 55f * dt
      }
    }
  }

  private fun spawnParticles(x: Float, y: Float, colorArgb: Long, count: Int) {
    for (n in 0 until count) {
      val p = particles[particleCursor]
      particleCursor = (particleCursor + 1) % MAX_PARTICLES
      val angle = random.nextFloat() * (2f * PI.toFloat())
      val speed = 120f + random.nextFloat() * 260f
      p.active = true
      p.x = x
      p.y = y
      p.vx = cos(angle) * speed
      p.vy = sin(angle) * speed - 60f
      p.maxLife = 0.28f + random.nextFloat() * 0.22f
      p.life = p.maxLife
      p.size = 4.5f + random.nextFloat() * 5f
      p.colorArgb = colorArgb
    }
  }

  private fun spawnShockwave(x: Float, y: Float) {
    val sw = shockwaves[shockwaveCursor]
    shockwaveCursor = (shockwaveCursor + 1) % MAX_SHOCKWAVES
    sw.active = true
    sw.x = x
    sw.y = y
    sw.radius = 12f
    sw.maxRadius = EXPLOSION_RADIUS * 1.1f
    sw.maxLife = 0.30f
    sw.life = sw.maxLife
  }

  private fun spawnPopup(x: Float, y: Float, text: String, colorIndex: Int) {
    val pop = popups[popupCursor]
    popupCursor = (popupCursor + 1) % MAX_POPUPS
    pop.active = true
    pop.x = x
    pop.y = y
    pop.text = text
    pop.maxLife = 0.65f
    pop.life = pop.maxLife
    pop.colorIndex = colorIndex
  }

  fun calculateStars(): Int {
    if (status != GameStatus.VICTORY) return 0
    return when {
      score >= (level.parScore * 1.15f).toInt() || (score >= level.parScore && lives >= 3) -> 3
      score >= (level.parScore * 0.72f).toInt() -> 2
      else -> 1
    }
  }

  private fun brickColorArgb(brick: ActiveBrick): Long {
    return when (brick.type) {
      BrickType.EXPLOSIVE -> 0xFFFF5252
      BrickType.BUMPER -> 0xFFFFB800
      BrickType.ARMORED_2 -> 0xFF00E5FF
      BrickType.ARMORED_3 -> 0xFF7C4DFF
      else -> {
        val color = BrickPaletteColors[brick.colorIndex.mod(BrickPaletteColors.size)]
        ((color.alpha * 255).toLong() shl 24) or
          ((color.red * 255).toLong() shl 16) or
          ((color.green * 255).toLong() shl 8) or
          (color.blue * 255).toLong()
      }
    }
  }
}
