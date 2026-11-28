package com.devekene.brickup.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.devekene.brickup.ui.BrickUpViewModel
import com.devekene.brickup.ui.screens.GameScreen
import com.devekene.brickup.ui.screens.HomeScreen
import com.devekene.brickup.ui.screens.LevelEditorScreen
import com.devekene.brickup.ui.screens.RecordsScreen
import com.devekene.brickup.ui.screens.ThemesScreen
import com.devekene.brickup.ui.theme.DeepSlate
import com.devekene.brickup.ui.theme.ElectricCyan
import com.devekene.brickup.ui.theme.ElevatedNavy
import com.devekene.brickup.ui.theme.ObsidianVoid
import com.devekene.brickup.ui.theme.TextPrimary
import com.devekene.brickup.ui.theme.TextSecondary

object BrickUpRoutes {
  const val ARCADE = "arcade"
  const val DESIGNER = "designer?levelId={levelId}"
  const val DESIGNER_BASE = "designer"
  const val THEMES = "themes"
  const val RECORDS = "records"
  const val PLAY = "play/{levelId}/{isCustom}"

  fun designer(levelId: String? = null): String =
    if (levelId == null) DESIGNER_BASE else "designer?levelId=$levelId"

  fun play(levelId: String, isCustom: Boolean): String = "play/$levelId/$isCustom"
}

private enum class TopTab(
  val route: String,
  val matchPrefix: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
) {
  ARCADE(BrickUpRoutes.ARCADE, "arcade", "Arcade", Icons.Filled.VideogameAsset, Icons.Outlined.VideogameAsset, "nav_arcade"),
  DESIGNER(BrickUpRoutes.DESIGNER_BASE, "designer", "Designer", Icons.Filled.Brush, Icons.Outlined.Brush, "nav_designer"),
  THEMES(BrickUpRoutes.THEMES, "themes", "Armory", Icons.Filled.Palette, Icons.Outlined.Palette, "nav_themes"),
  RECORDS(BrickUpRoutes.RECORDS, "records", "Records", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_records"),
}

@Composable
fun BrickUpAppShell(viewModel: BrickUpViewModel) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination
  val isPlayRoute = currentDest?.route?.startsWith("play/") == true

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianVoid)
  ) {
    val useRail = maxWidth >= 680.dp && !isPlayRoute

    val navigateTab: (TopTab) -> Unit = { tab ->
      navController.navigate(tab.route) {
        popUpTo(navController.graph.findStartDestination().id) {
          saveState = true
        }
        launchSingleTop = true
        restoreState = true
      }
    }

    Scaffold(
      containerColor = ObsidianVoid,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (!isPlayRoute && !useRail) {
          NavigationBar(
            containerColor = DeepSlate,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
          ) {
            TopTab.entries.forEach { tab ->
              val selected = currentDest?.hierarchy?.any {
                it.route?.startsWith(tab.matchPrefix) == true
              } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTab(tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = ElectricCyan,
                  selectedTextColor = ElectricCyan,
                  indicatorColor = ElevatedNavy,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
                modifier = Modifier.testTag(tab.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = DeepSlate,
            modifier = Modifier.statusBarsPadding(),
          ) {
            TopTab.entries.forEach { tab ->
              val selected = currentDest?.hierarchy?.any {
                it.route?.startsWith(tab.matchPrefix) == true
              } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTab(tab) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = ElectricCyan,
                  selectedTextColor = ElectricCyan,
                  indicatorColor = ElevatedNavy,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
                modifier = Modifier.testTag(tab.tag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = BrickUpRoutes.ARCADE,
          ) {
            composable(BrickUpRoutes.ARCADE) {
              HomeScreen(
                viewModel = viewModel,
                onPlayStage = { levelId, isCustom ->
                  navController.navigate(BrickUpRoutes.play(levelId, isCustom))
                },
                onOpenDesigner = { levelId ->
                  navController.navigate(BrickUpRoutes.designer(levelId))
                },
                modifier = Modifier.statusBarsPadding(),
              )
            }

            composable(
              route = BrickUpRoutes.DESIGNER,
              arguments = listOf(
                navArgument("levelId") {
                  type = NavType.StringType
                  nullable = true
                  defaultValue = null
                }
              ),
            ) { entry ->
              val levelId = entry.arguments?.getString("levelId")
              LevelEditorScreen(
                viewModel = viewModel,
                initialLevelId = levelId,
                onTestPlay = { savedId ->
                  navController.navigate(BrickUpRoutes.play(savedId, true))
                },
                modifier = Modifier.statusBarsPadding(),
              )
            }

            composable(BrickUpRoutes.THEMES) {
              ThemesScreen(
                viewModel = viewModel,
                modifier = Modifier.statusBarsPadding(),
              )
            }

            composable(BrickUpRoutes.RECORDS) {
              RecordsScreen(
                viewModel = viewModel,
                modifier = Modifier.statusBarsPadding(),
              )
            }

            composable(
              route = BrickUpRoutes.PLAY,
              arguments = listOf(
                navArgument("levelId") { type = NavType.StringType },
                navArgument("isCustom") { type = NavType.BoolType },
              ),
            ) { entry ->
              val levelId = entry.arguments?.getString("levelId") ?: "stage_01"
              val isCustom = entry.arguments?.getBoolean("isCustom") ?: false
              GameScreen(
                viewModel = viewModel,
                levelId = levelId,
                isCustom = isCustom,
                onNavigateNextStage = { nextStageId ->
                  navController.navigate(BrickUpRoutes.play(nextStageId, false)) {
                    popUpTo(BrickUpRoutes.PLAY) { inclusive = true }
                  }
                },
                onExit = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
