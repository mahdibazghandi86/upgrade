package ir.vandad.upgrade.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.vandad.upgrade.ui.calendar.CalendarRoute
import ir.vandad.upgrade.ui.dashboard.DashboardRoute
import ir.vandad.upgrade.ui.day.DayRoute
import ir.vandad.upgrade.ui.navigation.BottomTab
import ir.vandad.upgrade.ui.notes.NoteEditorRoute
import ir.vandad.upgrade.ui.notes.NotesRoute
import ir.vandad.upgrade.ui.project.ProjectDetailRoute
import ir.vandad.upgrade.ui.search.SearchRoute
import ir.vandad.upgrade.ui.screens.PlaceholderScreen
import ir.vandad.upgrade.ui.screens.SettingsRoute
import ir.vandad.upgrade.ui.tasks.TasksRoute
import ir.vandad.upgrade.ui.theme.UpgradeColors

const val PROJECT_DETAIL_ROUTE = "project/{projectId}"
const val DAY_ROUTE = "day/{epochDay}?add={add}"
const val NOTE_ROUTE = "note/{epochDay}"
const val SEARCH_ROUTE = "search"

fun projectDetailRoute(projectId: Long): String = "project/$projectId"

fun dayRoute(epochDay: Long): String = "day/$epochDay"

/** Opens the day page with the new task form already open (used by the widget). */
fun dayRouteWithAddTask(epochDay: Long): String = "day/$epochDay?add=true"

fun noteRoute(epochDay: Long): String = "note/$epochDay"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeApp(
    openDayEpochDay: Long? = null,
    openAddTask: Boolean = false,
    onOpenDayConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTab = BottomTab.entries.firstOrNull { it.route == currentRoute } ?: BottomTab.Dashboard
    val isDetailRoute = currentRoute == PROJECT_DETAIL_ROUTE ||
        currentRoute == DAY_ROUTE ||
        currentRoute == NOTE_ROUTE ||
        currentRoute == SEARCH_ROUTE

    // A reminder notification opens the day page of its task.
    LaunchedEffect(openDayEpochDay) {
        val epochDay = openDayEpochDay ?: return@LaunchedEffect
        navController.navigate(
            if (openAddTask) dayRouteWithAddTask(epochDay) else dayRoute(epochDay),
        )
        onOpenDayConsumed()
    }

    Scaffold(
        containerColor = UpgradeColors.Background,
        topBar = {
            // Dashboard, project detail and day screen have their own headers.
            if (!isDetailRoute && currentTab != BottomTab.Dashboard) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(currentTab.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = UpgradeColors.Background,
                        titleContentColor = UpgradeColors.Text,
                    ),
                )
            }
        },
        bottomBar = {
            if (!isDetailRoute) {
                Column {
                    HorizontalDivider(color = UpgradeColors.Border)
                    NavigationBar(
                        containerColor = UpgradeColors.Surface,
                        contentColor = UpgradeColors.Text,
                        tonalElevation = androidx.compose.ui.unit.Dp.Hairline,
                    ) {
                        BottomTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.titleRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = UpgradeColors.Blue,
                                    selectedTextColor = UpgradeColors.Blue,
                                    indicatorColor = UpgradeColors.Blue.copy(alpha = 0.16f),
                                    unselectedIconColor = UpgradeColors.TextMuted,
                                    unselectedTextColor = UpgradeColors.TextMuted,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomTab.Dashboard.route,
            modifier = Modifier
                .fillMaxSize()
                .background(UpgradeColors.Background)
                .padding(innerPadding),
        ) {
            BottomTab.entries.forEach { tab ->
                composable(tab.route) {
                    when (tab) {
                        BottomTab.Dashboard -> DashboardRoute(
                            onOpenCalendar = { date ->
                                navController.navigate(dayRoute(date.toEpochDay()))
                            },
                            onOpenProject = { projectId ->
                                navController.navigate(projectDetailRoute(projectId))
                            },
                            onOpenSearch = { navController.navigate(SEARCH_ROUTE) },
                        )

                        BottomTab.Calendar -> CalendarRoute(
                            onOpenDay = { date ->
                                navController.navigate(dayRoute(date.toEpochDay()))
                            },
                            onOpenNotes = {
                                navController.navigate(BottomTab.Notes.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )

                        BottomTab.Notes -> NotesRoute(
                            onOpenNote = { date ->
                                navController.navigate(noteRoute(date.toEpochDay()))
                            },
                        )

                        BottomTab.Tasks -> TasksRoute()

                        BottomTab.Settings -> SettingsRoute()

                        else -> PlaceholderScreen(
                            title = stringResource(tab.titleRes),
                            icon = tab.icon,
                        )
                    }
                }
            }

            composable(
                route = PROJECT_DETAIL_ROUTE,
                arguments = listOf(navArgument("projectId") { type = NavType.LongType }),
            ) { entry ->
                val projectId = entry.arguments?.getLong("projectId") ?: return@composable
                ProjectDetailRoute(
                    projectId = projectId,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = DAY_ROUTE,
                arguments = listOf(
                    navArgument("epochDay") { type = NavType.LongType },
                    navArgument("add") {
                        type = NavType.StringType
                        defaultValue = "false"
                    },
                ),
            ) { entry ->
                val epochDay = entry.arguments?.getLong("epochDay") ?: return@composable
                DayRoute(
                    epochDay = epochDay,
                    onBack = { navController.popBackStack() },
                    onOpenNote = { navController.navigate(noteRoute(epochDay)) },
                    openTaskFormInitially = entry.arguments?.getString("add") == "true",
                )
            }

            composable(
                route = NOTE_ROUTE,
                arguments = listOf(navArgument("epochDay") { type = NavType.LongType }),
            ) { entry ->
                val epochDay = entry.arguments?.getLong("epochDay") ?: return@composable
                NoteEditorRoute(
                    epochDay = epochDay,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(route = SEARCH_ROUTE) {
                SearchRoute(
                    onBack = { navController.popBackStack() },
                    onOpenNote = { epochDay -> navController.navigate(noteRoute(epochDay)) },
                )
            }
        }
    }
}
