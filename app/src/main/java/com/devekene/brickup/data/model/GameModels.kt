package com.devekene.brickup.data.model

import androidx.compose.ui.graphics.Color

enum class BrickType(val displayName: String, val maxHp: Int, val basePoints: Int, val breakable: Boolean) {
  EMPTY("Erase", 0, 0, false),
  STANDARD("Standard", 1, 100, true),
  ARMORED_2("Armored II", 2, 220, true),
  ARMORED_3("Armored III", 3, 360, true),
  EXPLOSIVE("Explosive", 1, 180, true),
  BUMPER("Bumper", Int.MAX_VALUE, 35, false),
}

enum class DifficultyPreset(
  val label: String,
  val speedMultiplier: Float,
  val paddleWidthFraction: Float,
  val initialLives: Int,
  val powerUpChance: Float,
  val scoreMultiplier: Float,
  val description: String,
) {
  CASUAL(
    label = "Casual",
    speedMultiplier = 0.82f,
    paddleWidthFraction = 0.26f,
    initialLives = 4,
    powerUpChance = 0.30f,
    scoreMultiplier = 1.0f,
    description = "Relaxed velocity, wider paddle, 4 shields",
  ),
  ARCADE(
    label = "Arcade",
    speedMultiplier = 1.00f,
    paddleWidthFraction = 0.21f,
    initialLives = 3,
    powerUpChance = 0.23f,
    scoreMultiplier = 1.25f,
    description = "Balanced classic pace, 1.25x score bonus",
  ),
  TURBO(
    label = "Turbo",
    speedMultiplier = 1.26f,
    paddleWidthFraction = 0.175f,
    initialLives = 3,
    powerUpChance = 0.19f,
    scoreMultiplier = 1.60f,
    description = "High-velocity reflex test, 1.6x score bonus",
  ),
}

enum class PowerUpType(
  val code: String,
  val title: String,
  val durationSec: Float,
  val colorHex: Long,
) {
  WIDE_PADDLE("W", "Wide Paddle", 12f, 0xFF1D4ED8),
  MULTI_BALL("M", "Multi-Ball", 0f, 0xFFDB2777),
  STICKY_CATCH("C", "Sticky Catch", 14f, 0xFF059669),
  SLOW_MO("S", "Slow-Mo", 10f, 0xFFD97706),
}

data class BrickCell(
  val row: Int,
  val col: Int,
  val type: BrickType,
  val colorIndex: Int = 0,
)

data class LevelDefinition(
  val id: String,
  val stageNumber: Int,
  val title: String,
  val subtitle: String,
  val cols: Int = 10,
  val rows: Int = 11,
  val cells: List<BrickCell>,
  val parScore: Int,
  val isCustom: Boolean = false,
) {
  val breakableCount: Int
    get() = cells.count { it.type.breakable }
}

object LevelCodec {
  fun encode(cells: List<BrickCell>): String {
    return cells
      .filter { it.type != BrickType.EMPTY }
      .joinToString(";") { "${it.row},${it.col},${it.type.ordinal},${it.colorIndex}" }
  }

  fun decode(raw: String): List<BrickCell> {
    if (raw.isBlank()) return emptyList()
    return raw.split(";").mapNotNull { token ->
      val parts = token.split(",")
      if (parts.size < 3) return@mapNotNull null
      val row = parts[0].toIntOrNull() ?: return@mapNotNull null
      val col = parts[1].toIntOrNull() ?: return@mapNotNull null
      val typeOrdinal = parts[2].toIntOrNull() ?: return@mapNotNull null
      val type = BrickType.entries.getOrNull(typeOrdinal) ?: return@mapNotNull null
      val colorIndex = parts.getOrNull(3)?.toIntOrNull() ?: 0
      if (type == BrickType.EMPTY) null else BrickCell(row, col, type, colorIndex)
    }
  }
}

enum class PaddleThemeId(
  val title: String,
  val tagline: String,
  val unlockRequirement: String,
  val paddleStartColor: Color,
  val paddleEndColor: Color,
  val paddleCoreGlow: Color,
  val ballCoreColor: Color,
  val ballTrailColor: Color,
) {
  CYBER_CYAN(
    title = "Cobalt Pulse",
    tagline = "Standard-issue kinetic emitter",
    unlockRequirement = "Available from start",
    paddleStartColor = Color(0xFF1D4ED8),
    paddleEndColor = Color(0xFF0284C7),
    paddleCoreGlow = Color(0xFF93C5FD),
    ballCoreColor = Color(0xFF1E3A8A),
    ballTrailColor = Color(0xFF3B82F6),
  ),
  SOLAR_FLARE(
    title = "Solar Flare",
    tagline = "Superheated plasma arc",
    unlockRequirement = "Score 4,000+ points in a single stage",
    paddleStartColor = Color(0xFFD97706),
    paddleEndColor = Color(0xFFEA580C),
    paddleCoreGlow = Color(0xFFFDE68A),
    ballCoreColor = Color(0xFFB45309),
    ballTrailColor = Color(0xFFF59E0B),
  ),
  MAGENTA_PULSE(
    title = "Magenta Pulse",
    tagline = "Overdrive vector rail",
    unlockRequirement = "Reach a 6x hit combo",
    paddleStartColor = Color(0xFFDB2777),
    paddleEndColor = Color(0xFF7C3AED),
    paddleCoreGlow = Color(0xFFF9A8D4),
    ballCoreColor = Color(0xFF9D174D),
    ballTrailColor = Color(0xFFEC4899),
  ),
  EMERALD_MATRIX(
    title = "Emerald Matrix",
    tagline = "Precision emerald deflector",
    unlockRequirement = "Clear 3 Campaign Stages",
    paddleStartColor = Color(0xFF059669),
    paddleEndColor = Color(0xFF0D9488),
    paddleCoreGlow = Color(0xFF6EE7B7),
    ballCoreColor = Color(0xFF065F46),
    ballTrailColor = Color(0xFF10B981),
  ),
  GOLD_SOVEREIGN(
    title = "Gold Sovereign",
    tagline = "Championship alloy rail",
    unlockRequirement = "Earn 12 total Campaign Stars",
    paddleStartColor = Color(0xFFB45309),
    paddleEndColor = Color(0xFFD97706),
    paddleCoreGlow = Color(0xFFFEF08A),
    ballCoreColor = Color(0xFF78350F),
    ballTrailColor = Color(0xFFF59E0B),
  ),
  PRISMATIC_NOVA(
    title = "Prismatic Nova",
    tagline = "Chromatic singularity core",
    unlockRequirement = "Clear Stage 8 or win a Custom Stage",
    paddleStartColor = Color(0xFF1D4ED8),
    paddleEndColor = Color(0xFFDB2777),
    paddleCoreGlow = Color(0xFFFDE68A),
    ballCoreColor = Color(0xFF4C1D95),
    ballTrailColor = Color(0xFF8B5CF6),
  );

  companion object {
    fun fromName(name: String?): PaddleThemeId =
      entries.firstOrNull { it.name == name } ?: CYBER_CYAN
  }
}

val BrickPaletteColors = listOf(
  Color(0xFF2563EB), // 0: Cobalt Blue
  Color(0xFFDB2777), // 1: Rose Magenta
  Color(0xFFD97706), // 2: Solar Amber
  Color(0xFF059669), // 3: Emerald Green
  Color(0xFF7C3AED), // 4: Royal Violet
  Color(0xFFDC2626), // 5: Crimson Coral
)
