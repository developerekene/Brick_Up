package com.devekene.brickup

import android.app.Application
import com.devekene.brickup.audio.ArcadeAudioEngine
import com.devekene.brickup.audio.HapticEngine
import com.devekene.brickup.data.db.BrickUpDatabase
import com.devekene.brickup.data.repository.BrickUpRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BrickUpApplication : Application() {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: BrickUpDatabase by lazy { BrickUpDatabase.getInstance(this) }
  val repository: BrickUpRepository by lazy { BrickUpRepository(database) }
  val audioEngine: ArcadeAudioEngine by lazy { ArcadeAudioEngine() }
  val hapticEngine: HapticEngine by lazy { HapticEngine(this) }

  override fun onCreate() {
    super.onCreate()
    appScope.launch {
      repository.ensureSeeded()
    }
  }
}
