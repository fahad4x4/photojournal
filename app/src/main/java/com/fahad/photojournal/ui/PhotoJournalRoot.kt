package com.fahad.photojournal.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fahad.photojournal.ui.components.BottomTabBar
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.detail.DetailScreen
import com.fahad.photojournal.ui.editor.EditorScreen
import com.fahad.photojournal.ui.editor.EditorViewModel
import com.fahad.photojournal.ui.home.HomeScreen
import com.fahad.photojournal.ui.map.LocationPickerScreen
import com.fahad.photojournal.ui.map.MemoryMapScreen
import com.fahad.photojournal.ui.stats.StatsScreen
import com.fahad.photojournal.ui.navigation.AppTabs
import com.fahad.photojournal.ui.navigation.Routes
import com.fahad.photojournal.ui.calendar.CalendarScreen
import com.fahad.photojournal.ui.settings.SettingsScreen

/**
 * جذر التطبيق: التنقّل + شريط التبويبات.
 * الشريط يُرسم فوق المحتوى، وكل شاشة تعرف المساحة المحجوزة عبر LocalBottomSpace.
 */
@Composable
fun PhotoJournalRoot(onRequestSetPin: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isTabRoute = AppTabs.any { it.route == currentRoute }
    val bottomSpace = if (isTabRoute) 57.dp + navInset else navInset

    CompositionLocalProvider(LocalBottomSpace provides bottomSpace) {
        Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.Journal,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.Journal) {
                    HomeScreen(
                        onAddEntry = { tripId -> navController.navigate(Routes.editor(tripId = tripId)) },
                        onOpenEntry = { id -> navController.navigate(Routes.detail(id)) },
                    )
                }
                composable(Routes.Calendar) {
                    CalendarScreen(
                        onOpenEntry = { id -> navController.navigate(Routes.detail(id)) },
                    )
                }
                composable(Routes.Map) {
                    MemoryMapScreen(
                        onOpenEntry = { id -> navController.navigate(Routes.detail(id)) },
                    )
                }
                composable(Routes.Stats) { StatsScreen() }
                composable(Routes.Settings) { SettingsScreen(onSetPin = onRequestSetPin) }

                composable(
                    route = Routes.Detail,
                    arguments = listOf(navArgument("entryId") { type = NavType.LongType }),
                ) {
                    DetailScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { id ->
                            // التعديل يفتح المحرّر فوق شاشة العرض، والعودة تُظهر التحديث تلقائياً (Flow)
                            navController.navigate(Routes.editor(id))
                        },
                    )
                }

                composable(
                    route = Routes.Editor,
                    arguments = listOf(
                        navArgument("entryId") {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                        // ٠ = لم يُحدَّد نطاق (الانضمام التلقائي بحسب التاريخ)
                        navArgument("tripId") {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                    ),
                ) {
                    EditorScreen(
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                        onPickOnMap = { latitude, longitude ->
                            navController.navigate(Routes.locationPicker(latitude, longitude))
                        },
                    )
                }

                composable(
                    route = Routes.LocationPicker,
                    arguments = listOf(
                        navArgument("lat") {
                            type = NavType.FloatType
                            defaultValue = Float.NaN
                        },
                        navArgument("lng") {
                            type = NavType.FloatType
                            defaultValue = Float.NaN
                        },
                    ),
                ) { entry ->
                    val lat = entry.arguments?.getFloat("lat")?.takeIf { !it.isNaN() }?.toDouble()
                    val lng = entry.arguments?.getFloat("lng")?.takeIf { !it.isNaN() }?.toDouble()
                    LocationPickerScreen(
                        initialLatitude = lat,
                        initialLongitude = lng,
                        onBack = { navController.popBackStack() },
                        onConfirm = { latitude, longitude, name ->
                            // نُعيد النتيجة إلى المحرّر عبر SavedStateHandle ثم نغلق الشاشة
                            navController.previousBackStackEntry?.savedStateHandle?.apply {
                                set(EditorViewModel.KEY_PICKED_LAT, latitude)
                                set(EditorViewModel.KEY_PICKED_LNG, longitude)
                                set(EditorViewModel.KEY_PICKED_NAME, name)
                            }
                            navController.popBackStack()
                        },
                    )
                }
            }

            if (isTabRoute) {
                BottomTabBar(
                    selectedRoute = currentRoute,
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
