package dev.example.currencyconverter.learn

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import dev.example.currencyconverter.data.NetworkModule
import dev.example.currencyconverter.domain.GetLatestRateUseCase
import dev.example.currencyconverter.learn.aidl.AidlDemoScreen
import dev.example.currencyconverter.learn.alarmmanager.AlarmManagerDemoScreen
import dev.example.currencyconverter.learn.appfunctions.AppFunctionsInfoScreen
import dev.example.currencyconverter.learn.coroutines.CoroutinesDemoScreen
import dev.example.currencyconverter.learn.deeplink.DeepLinkScreen
import dev.example.currencyconverter.learn.fcm.FcmDemoScreen
import dev.example.currencyconverter.learn.flows.LiveDataFlowScreen
import dev.example.currencyconverter.learn.paging.PagingComposeScreen
import dev.example.currencyconverter.learn.workmanager.WorkManagerDemoScreen
import dev.example.currencyconverter.ui.screens.MainScreen
import dev.example.currencyconverter.ui.screens.MainViewModel

/**
 * Single source of truth for in-app navigation.
 *
 * Every screen is a `composable(route) { ... }`. The Deeplinking demo additionally registers
 * `deepLinks = [...]`, which is what lets an external URI jump directly to that destination.
 */
@Composable
fun LearnNavHost(
    navController: NavHostController = rememberNavController()
) {
    NavHost(navController = navController, startDestination = LearnDestinations.HOME) {

        // ---- Launcher menu -------------------------------------------------
        composable(LearnDestinations.HOME) {
            LearnHomeScreen(onOpenTopic = { route -> navController.navigate(route) })
        }

        // ---- Existing currency converter -----------------------------------
        composable(LearnDestinations.CURRENCY) {
            // Manual DI, mirroring how MainActivity originally wired the graph.
            val viewModel = MainViewModel(
                GetLatestRateUseCase(NetworkModule.provideCurrencyRepository())
            )
            MainScreen(viewModel)
        }

        // ---- Deeplinking demo ----------------------------------------------
        composable(
            route = LearnDestinations.DEEPLINK_ROUTE,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
            deepLinks = listOf(
                // 1) Custom scheme — works everywhere, no verification required.
                navDeepLink { uriPattern = "${LearnDestinations.SCHEME}://learn/deeplink/{itemId}" },
                // 2) https App Link — verified against the domain's assetlinks.json.
                navDeepLink { uriPattern = "https://${LearnDestinations.WEB_HOST}/learn/deeplink/{itemId}" }
            )
        ) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            DeepLinkScreen(itemId = itemId, onBack = { navController.popBackStack() })
        }

        // ---- FCM & notifications demo --------------------------------------
        composable(LearnDestinations.FCM) {
            FcmDemoScreen(onBack = { navController.popBackStack() })
        }

        // ---- LiveData & Flows demo -----------------------------------------
        composable(LearnDestinations.LIVEDATA_FLOWS) {
            LiveDataFlowScreen(onBack = { navController.popBackStack() })
        }

        // ---- Paging (Compose) demo -----------------------------------------
        composable(LearnDestinations.PAGING_COMPOSE) {
            PagingComposeScreen(onBack = { navController.popBackStack() })
        }

        // ---- AIDL / IPC (Binder) demo ---------------------------------------
        composable(LearnDestinations.AIDL_IPC) {
            AidlDemoScreen(onBack = { navController.popBackStack() })
        }

        // ---- Coroutines fundamentals demo -----------------------------------
        composable(LearnDestinations.COROUTINES) {
            CoroutinesDemoScreen(onBack = { navController.popBackStack() })
        }

        // ---- WorkManager demo ------------------------------------------------
        composable(LearnDestinations.WORKMANAGER) {
            WorkManagerDemoScreen(onBack = { navController.popBackStack() })
        }

        // ---- AlarmManager demo ------------------------------------------------
        composable(LearnDestinations.ALARMMANAGER) {
            AlarmManagerDemoScreen(onBack = { navController.popBackStack() })
        }

        // ---- App Functions (reference only, see docs/10-appfunctions.md) ----
        composable(LearnDestinations.APPFUNCTIONS_INFO) {
            AppFunctionsInfoScreen(onBack = { navController.popBackStack() })
        }
    }
}
