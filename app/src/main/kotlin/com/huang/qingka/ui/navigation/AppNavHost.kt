package com.huang.qingka.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.huang.qingka.domain.MealType
import com.huang.qingka.ui.screens.home.HomeScreen
import com.huang.qingka.ui.screens.profile.AiSettingsScreen
import com.huang.qingka.ui.screens.profile.ProfileScreen
import com.huang.qingka.ui.screens.profile.ProfileSetupScreen
import com.huang.qingka.ui.screens.profile.ProfileViewModel
import com.huang.qingka.ui.screens.scan.ScanScreen
import com.huang.qingka.ui.screens.stats.StatsScreen
import com.huang.qingka.ui.theme.QingKaColors
import java.time.LocalDate

object Routes {
  const val ONBOARDING = "onboarding"
  const val HOME = "home"
  const val STATS = "stats"
  const val PROFILE = "profile"
  const val AI_SETTINGS = "ai_settings"
  const val PROFILE_EDIT = "profile_edit"
  const val SCAN_PATTERN = "scan?meal={meal}&epochDay={epochDay}&autoLaunch={autoLaunch}"

  fun scan(meal: MealType, epochDay: Long, autoLaunch: String? = null): String {
    val autoPart = autoLaunch.orEmpty()
    return "scan?meal=${meal.name}&epochDay=$epochDay&autoLaunch=$autoPart"
  }
}

private data class BottomTab(
  val route: String,
  val label: String,
  val icon: ImageVector,
)

private val bottomTabs = listOf(
  BottomTab(Routes.HOME, "记录", Icons.Rounded.Eco),
  BottomTab(Routes.STATS, "统计", Icons.Rounded.BarChart),
  BottomTab(Routes.PROFILE, "我的", Icons.Rounded.Person),
)

@Composable
fun AppNavHost(
  profileViewModel: ProfileViewModel = hiltViewModel(),
) {
  val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()

  if (!profileState.loaded) {
    Box(
      modifier = Modifier.fillMaxSize().background(QingKaColors.Background),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(color = QingKaColors.Mint)
    }
    return
  }

  val startDestination = remember {
    if (profileState.profile.onboardingDone) Routes.HOME else Routes.ONBOARDING
  }
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.STATS, Routes.PROFILE)

  Scaffold(
    containerColor = QingKaColors.Background,
    bottomBar = {
      if (showBottomBar) {
        NavigationBar(
          containerColor = Color.White,
          tonalElevation = 0.dp,
        ) {
          bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
              selected = selected,
              onClick = {
                navController.navigate(tab.route) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = tab.label,
                  modifier = Modifier.size(24.dp),
                )
              },
              label = {
                Text(tab.label, style = MaterialTheme.typography.labelMedium)
              },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = QingKaColors.Mint,
                selectedTextColor = QingKaColors.Mint,
                unselectedIconColor = QingKaColors.TextSecondary,
                unselectedTextColor = QingKaColors.TextSecondary,
                indicatorColor = QingKaColors.MintContainer,
              ),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = startDestination,
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp),
    ) {
      composable(Routes.ONBOARDING) {
        ProfileSetupScreen(
          isOnboarding = true,
          onCompleted = {
            navController.navigate(Routes.HOME) {
              popUpTo(Routes.ONBOARDING) { inclusive = true }
            }
          },
          onCompletedAndConfigureAi = {
            navController.navigate(Routes.HOME) {
              popUpTo(Routes.ONBOARDING) { inclusive = true }
            }
            navController.navigate(Routes.AI_SETTINGS)
          },
        )
      }

      composable(Routes.HOME) {
        HomeScreen(
          onOpenScan = { meal, epochDay, autoLaunch ->
            navController.navigate(Routes.scan(meal, epochDay, autoLaunch))
          },
          onOpenAiSettings = { navController.navigate(Routes.AI_SETTINGS) },
          onOpenGoalSettings = { navController.navigate(Routes.PROFILE_EDIT) },
        )
      }

      composable(Routes.STATS) {
        StatsScreen()
      }

      composable(Routes.PROFILE) {
        ProfileScreen(
          onOpenAiSettings = { navController.navigate(Routes.AI_SETTINGS) },
          onOpenProfileEdit = { navController.navigate(Routes.PROFILE_EDIT) },
        )
      }

      composable(
        route = Routes.SCAN_PATTERN,
        arguments = listOf(
          navArgument("meal") { type = NavType.StringType; defaultValue = MealType.LUNCH.name },
          navArgument("epochDay") { type = NavType.LongType; defaultValue = LocalDate.now().toEpochDay() },
          navArgument("autoLaunch") { type = NavType.StringType; defaultValue = "" },
        ),
      ) { entry ->
        val autoLaunch = entry.arguments?.getString("autoLaunch")?.takeIf { it.isNotBlank() }
        ScanScreen(
          autoLaunch = autoLaunch,
          onBack = { navController.popBackStack() },
          onOpenAiSettings = { navController.navigate(Routes.AI_SETTINGS) },
        )
      }

      composable(Routes.AI_SETTINGS) {
        AiSettingsScreen(onBack = { navController.popBackStack() })
      }

      composable(Routes.PROFILE_EDIT) {
        ProfileSetupScreen(
          isOnboarding = false,
          onCompleted = { navController.popBackStack() },
          onBack = { navController.popBackStack() },
        )
      }
    }
  }
}
