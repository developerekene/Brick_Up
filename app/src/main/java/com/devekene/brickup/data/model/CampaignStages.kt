package com.devekene.brickup.data.model

object CampaignStages {

  /**
   * Legend per character:
   * '.' = Empty
   * '1'..'5' = Standard brick with color index 0..4
   * 'A' = Armored II (2 HP)
   * 'H' = Armored III (3 HP)
   * 'X' = Explosive brick
   * 'B' = Bumper (indestructible pinball bumper)
   */
  private fun parseGrid(
    id: String,
    stageNumber: Int,
    title: String,
    subtitle: String,
    parScore: Int,
    pattern: List<String>,
  ): LevelDefinition {
    val cells = buildList {
      pattern.forEachIndexed { rowIdx, line ->
        line.forEachIndexed { colIdx, ch ->
          val cell = when (ch) {
            '0' -> BrickCell(rowIdx, colIdx, BrickType.STANDARD, 0)
            '1' -> BrickCell(rowIdx, colIdx, BrickType.STANDARD, 1)
            '2' -> BrickCell(rowIdx, colIdx, BrickType.STANDARD, 2)
            '3' -> BrickCell(rowIdx, colIdx, BrickType.STANDARD, 3)
            '4' -> BrickCell(rowIdx, colIdx, BrickType.STANDARD, 4)
            '5' -> BrickCell(rowIdx, colIdx, BrickType.STANDARD, 5)
            'A' -> BrickCell(rowIdx, colIdx, BrickType.ARMORED_2, 0)
            'H' -> BrickCell(rowIdx, colIdx, BrickType.ARMORED_3, 4)
            'X' -> BrickCell(rowIdx, colIdx, BrickType.EXPLOSIVE, 5)
            'B' -> BrickCell(rowIdx, colIdx, BrickType.BUMPER, 2)
            else -> null
          }
          if (cell != null) add(cell)
        }
      }
    }
    return LevelDefinition(
      id = id,
      stageNumber = stageNumber,
      title = title,
      subtitle = subtitle,
      cols = 10,
      rows = 11,
      cells = cells,
      parScore = parScore,
      isCustom = false,
    )
  }

  val stages: List<LevelDefinition> = listOf(
    parseGrid(
      id = "stage_01",
      stageNumber = 1,
      title = "Neon Gate",
      subtitle = "Warm up your aim & ride the combos",
      parScore = 2400,
      pattern = listOf(
        "..........",
        ".00000000.",
        ".11111111.",
        ".22.XX.22.",
        ".33.AA.33.",
        ".00....00.",
        ".11....11.",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_02",
      stageNumber = 2,
      title = "Twin Towers",
      subtitle = "Crack armored walls to detonate the cores",
      parScore = 3200,
      pattern = listOf(
        ".AA....AA.",
        ".00....00.",
        ".1X....X1.",
        ".22.44.22.",
        ".33.XX.33.",
        ".AA.22.AA.",
        ".00....00.",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_03",
      stageNumber = 3,
      title = "Pinball Matrix",
      subtitle = "Ricochet off bumpers into high-value pockets",
      parScore = 3600,
      pattern = listOf(
        "0123443210",
        "1.A.XX.A.1",
        "2........2",
        "3.B....B.3",
        "4..0110..4",
        ".B.2XX2.B.",
        "...AAAA...",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_04",
      stageNumber = 4,
      title = "Chain Reaction",
      subtitle = "Ignite diagonal fuses for massive blasts",
      parScore = 4100,
      pattern = listOf(
        "X01233210X",
        "0X12AA21X0",
        "11X2332X11",
        "222XAAX222",
        "3333XX3333",
        ".AA....AA.",
        "..012210..",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_05",
      stageNumber = 5,
      title = "Fortress Core",
      subtitle = "Breach the reinforced hull",
      parScore = 4800,
      pattern = listOf(
        ".HHHHHHHH.",
        ".A01XX10A.",
        ".A123321A.",
        ".A2XAAX2A.",
        ".A301103A.",
        ".AA.BB.AA.",
        "..00..00..",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_06",
      stageNumber = 6,
      title = "Time Hourglass",
      subtitle = "Thread the central bumper choke",
      parScore = 5200,
      pattern = listOf(
        "1111111111",
        ".A22XX22A.",
        "..33AA33..",
        "...B44B...",
        "..00XX00..",
        ".A112211A.",
        "3333333333",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_07",
      stageNumber = 7,
      title = "Cyber Honeycomb",
      subtitle = "Staggered armor cells demand sharp angles",
      parScore = 5800,
      pattern = listOf(
        "A.0.A.0.A.",
        ".1.X.X.1..",
        "H.2.H.2.H.",
        ".3.A.A.3..",
        "0.X.B.X.0.",
        ".4.2.2.4..",
        "A.1.A.1.A.",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_08",
      stageNumber = 8,
      title = "Reactor Meltdown",
      subtitle = "Dual containment chambers packed with charges",
      parScore = 6500,
      pattern = listOf(
        "HH.XXXX.HH",
        "H0.0110.0H",
        "H1.X22X.1H",
        "AA.B33B.AA",
        "00.AXXA.00",
        "11.2332.11",
        ".AA....AA.",
        "..........",
      ),
    ),
    parseGrid(
      id = "stage_09",
      stageNumber = 9,
      title = "Ricochet Labyrinth",
      subtitle = "Bank shots through bumper corridors",
      parScore = 7200,
      pattern = listOf(
        "0123HH3210",
        "A.B....B.A",
        "1.0X22X0.1",
        "A.1AA11A.A",
        "2..B..B..2",
        "X3.4444.3X",
        "AA......AA",
        ".01233210.",
      ),
    ),
    parseGrid(
      id = "stage_10",
      stageNumber = 10,
      title = "Apex Citadel",
      subtitle = "The ultimate test of precision and speed",
      parScore = 8500,
      pattern = listOf(
        "HHHHHHHHHH",
        "H1X2AA2X1H",
        "A2B3XX3B2A",
        "034H00H430",
        "1X.A22A.X1",
        "2A.BXXB.A2",
        "3012332103",
        "..AA..AA..",
      ),
    ),
  )

  fun findById(id: String): LevelDefinition? = stages.firstOrNull { it.id == id }
}
