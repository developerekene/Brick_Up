package com.devekene.brickup.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    StageProgressEntity::class,
    HighScoreEntity::class,
    CustomLevelEntity::class,
    ThemeUnlockEntity::class,
    PlayerPrefsEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class BrickUpDatabase : RoomDatabase() {
  abstract fun stageProgressDao(): StageProgressDao
  abstract fun highScoreDao(): HighScoreDao
  abstract fun customLevelDao(): CustomLevelDao
  abstract fun themeUnlockDao(): ThemeUnlockDao
  abstract fun playerPrefsDao(): PlayerPrefsDao

  companion object {
    @Volatile private var instance: BrickUpDatabase? = null

    fun getInstance(context: Context): BrickUpDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          BrickUpDatabase::class.java,
          "brickup_arcade.db",
        ).build().also { instance = it }
      }
    }
  }
}
