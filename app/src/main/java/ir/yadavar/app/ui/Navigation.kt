package ir.yadavar.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ir.yadavar.app.data.PersianCalendar as Cal

@Composable
fun AppNav(darkMode: Boolean, onToggleTheme: () -> Unit) {
    val navController = rememberNavController()

    NavHost(navController, startDestination = "calendar") {
        composable("calendar") {
            CalendarScreen(
                onOpenDay = { jdn -> navController.navigate("day/$jdn") },
                onOpenPlans = { navController.navigate("plans") },
                onOpenApps = { navController.navigate("apps") },
                darkMode = darkMode,
                onToggleTheme = onToggleTheme
            )
        }
        composable("day/{jdn}") { backStack ->
            val jdn = backStack.arguments?.getString("jdn")?.toIntOrNull() ?: Cal.todayJdn()
            DayScreen(jdn = jdn, onBack = { navController.popBackStack() },
                onNewPlan = { navController.navigate("day/$jdn/new") },
                onEditPlan = { planId -> navController.navigate("day/$jdn/edit/$planId") })
        }
        composable("day/{jdn}/new") { backStack ->
            val jdn = backStack.arguments?.getString("jdn")?.toIntOrNull() ?: Cal.todayJdn()
            EditPlanScreen(jdn = jdn, planId = null, onDone = { navController.popBackStack() })
        }
        composable("day/{jdn}/edit/{planId}") { backStack ->
            val jdn = backStack.arguments?.getString("jdn")?.toIntOrNull() ?: Cal.todayJdn()
            val planId = backStack.arguments?.getString("planId")?.toLongOrNull() ?: 0L
            EditPlanScreen(jdn = jdn, planId = planId, onDone = { navController.popBackStack() })
        }
        composable("plans") {
            PlansListScreen(
                onBack = { navController.popBackStack() },
                onEdit = { plan -> navController.navigate("day/${plan.jdn}/edit/${plan.id}") }
            )
        }
        composable("apps") {
            AppsScreen(onBack = { navController.popBackStack() })
        }
    }
}
