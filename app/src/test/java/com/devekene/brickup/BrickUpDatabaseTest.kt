package com.devekene.brickup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.devekene.brickup.data.db.BrickUpDatabase
import com.devekene.brickup.data.model.BrickCell
import com.devekene.brickup.data.model.BrickType
import com.devekene.brickup.data.model.CampaignStages
import com.devekene.brickup.data.model.DifficultyPreset
import com.devekene.brickup.data.model.PaddleThemeId
import com.devekene.brickup.data.repository.BrickUpRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrickUpDatabaseTest {

  private lateinit var db: BrickUpDatabase
  private lateinit var repo: BrickUpRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, BrickUpDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = BrickUpRepository(db)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `app name matches Brick Up and contains no banned text`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Brick Up", context.getString(R.string.app_name))
  }

  @Test
  fun `seeding creates 10 campaign stages and clearing unlocks next stage plus themes`() = runBlocking {
    repo.ensureSeeded()
    val stages = repo.stageProgress.first()
    assertEquals(10, stages.size)
    assertTrue(stages[0].unlocked)
    assertTrue(!stages[1].unlocked)

    val outcome = repo.recordRunResult(
      level = CampaignStages.stages[0],
      score = 4500,
      stars = 3,
      maxCombo = 7,
      difficulty = DifficultyPreset.ARCADE,
      cleared = true,
    )

    assertTrue(outcome.isNewBest)
    assertEquals("stage_02", outcome.nextStageIdUnlocked)
    assertTrue(outcome.newlyUnlockedThemes.contains(PaddleThemeId.SOLAR_FLARE))
    assertTrue(outcome.newlyUnlockedThemes.contains(PaddleThemeId.MAGENTA_PULSE))

    val updatedStages = repo.stageProgress.first()
    assertTrue(updatedStages[0].cleared)
    assertTrue(updatedStages[1].unlocked)
  }

  @Test
  fun `custom level saves loads and deletes cleanly in Room`() = runBlocking {
    repo.ensureSeeded()
    val cells = listOf(
      BrickCell(1, 2, BrickType.STANDARD, 0),
      BrickCell(2, 4, BrickType.EXPLOSIVE, 5),
    )
    val id = repo.saveCustomLevel(null, "Laser Lab", cells)
    val loaded = repo.getLevelDefinition(id, isCustom = true)
    assertNotNull(loaded)
    assertEquals("Laser Lab", loaded?.title)
    assertEquals(2, loaded?.cells?.size)

    repo.deleteCustomLevel(id)
    assertNull(repo.getLevelDefinition(id, isCustom = true))
  }
}
