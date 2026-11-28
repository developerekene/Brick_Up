package com.devekene.brickup.game

import com.devekene.brickup.data.model.BrickCell
import com.devekene.brickup.data.model.BrickType
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.LevelDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PhysicsEngineTest {

  private fun singleBrickLevel(vararg cells: BrickCell) = LevelDefinition(
    id = "test_level",
    stageNumber = 1,
    title = "Test",
    subtitle = "Test",
    cells = cells.toList(),
    parScore = 1000,
  )

  @Test
  fun `anti-tunneling prevents fast ball from passing through brick`() {
    val level = singleBrickLevel(BrickCell(row = 2, col = 4, type = BrickType.STANDARD))
    val engine = PhysicsEngine(level, DifficultyPreset.TURBO, Random(1))
    val brick = engine.bricks.first()

    engine.status = GameStatus.PLAYING
    val ball = engine.balls.first()
    ball.docked = false
    ball.x = brick.centerX
    ball.y = brick.bottom + ball.radius + 5f
    ball.vx = 0f
    ball.vy = -2200f // Extreme speed that would tunnel in a naive single-step integrator

    engine.step(0.030f) {}

    assertEquals(0, brick.hp)
    assertTrue("Ball must bounce downward after hitting brick bottom", ball.vy > 0f)
  }

  @Test
  fun `paddle offset aiming steers left and right`() {
    val level = singleBrickLevel(BrickCell(row = 0, col = 0, type = BrickType.STANDARD))
    val engine = PhysicsEngine(level, DifficultyPreset.ARCADE, Random(2))
    engine.status = GameStatus.PLAYING

    // Hit near left edge of paddle
    val ballLeft = engine.balls.first()
    ballLeft.docked = false
    ballLeft.x = engine.paddleX - engine.currentPaddleWidth * 0.42f
    ballLeft.y = PhysicsEngine.PADDLE_Y - ballLeft.radius + 1f
    ballLeft.vx = 0f
    ballLeft.vy = 600f
    engine.step(0.016f) {}
    assertTrue("Left-side paddle hit should bounce ball left (vx < 0)", ballLeft.vx < -100f)

    // Hit near right edge of paddle
    ballLeft.x = engine.paddleX + engine.currentPaddleWidth * 0.42f
    ballLeft.y = PhysicsEngine.PADDLE_Y - ballLeft.radius + 1f
    ballLeft.vx = 0f
    ballLeft.vy = 600f
    engine.step(0.016f) {}
    assertTrue("Right-side paddle hit should bounce ball right (vx > 0)", ballLeft.vx > 100f)
  }

  @Test
  fun `explosive chain reaction clears neighbors and bumpers do not block victory`() {
    val level = singleBrickLevel(
      BrickCell(row = 2, col = 4, type = BrickType.EXPLOSIVE),
      BrickCell(row = 2, col = 5, type = BrickType.STANDARD),
      BrickCell(row = 5, col = 1, type = BrickType.BUMPER),
    )
    val engine = PhysicsEngine(level, DifficultyPreset.ARCADE, Random(3))
    val explosiveBrick = engine.bricks.first { it.type == BrickType.EXPLOSIVE }

    engine.status = GameStatus.PLAYING
    val ball = engine.balls.first()
    ball.docked = false
    ball.x = explosiveBrick.centerX
    ball.y = explosiveBrick.bottom + ball.radius + 2f
    ball.vx = 0f
    ball.vy = -700f

    var clearedEventFired = false
    engine.step(0.016f) { event ->
      if (event == GameEvent.StageCleared) clearedEventFired = true
    }

    assertEquals(0, engine.remainingBreakableBricks)
    assertEquals(GameStatus.VICTORY, engine.status)
    assertTrue(clearedEventFired)
  }

  @Test
  fun `armored brick requires multiple hits to destroy`() {
    val level = singleBrickLevel(BrickCell(row = 1, col = 4, type = BrickType.ARMORED_3))
    val engine = PhysicsEngine(level, DifficultyPreset.CASUAL, Random(4))
    val armored = engine.bricks.first()

    engine.status = GameStatus.PLAYING
    val ball = engine.balls.first()
    ball.docked = false
    ball.x = armored.centerX
    ball.y = armored.bottom + ball.radius + 2f
    ball.vx = 0f
    ball.vy = -650f

    engine.step(0.016f) {}
    assertEquals(2, armored.hp)
    assertEquals(GameStatus.PLAYING, engine.status)
  }
}
