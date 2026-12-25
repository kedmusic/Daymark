package com.daymark.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.ui.theme.DaymarkTheme
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple
import com.daymark.app.ui.screens.home.HomeScreen
import com.daymark.app.data.FakeData
import com.daymark.app.model.Person
import com.daymark.app.ui.screens.wish.WishPersonPickerScreen
import com.daymark.app.ui.screens.wish.WishScreen
import com.daymark.app.ui.screens.sharing.ShareDatesScreen
import com.daymark.app.ui.screens.sharing.SharingViewModel
import com.daymark.app.ui.screens.groups.CircleDetailScreen
import com.daymark.app.ui.screens.groups.GroupsScreen
import com.daymark.app.ui.screens.groups.GroupsViewModel

const val WishPickerRoute = "wish-picker"
const val WishRoute = "wish/{personId}"
const val SharingRoute = "sharing/{tab}/{circleId}"
private const val CircleDetailRoute = "circle/{circleId}"
private const val AddEditPersonRoute = "person/{personId}/{circleId}"
private const val WishReadySnackbarKey = "wish_ready_snackbar"
private const val PersonSavedSnackbarKey = "person_saved_snackbar"

private fun sharingRoute(tab: Int = 0, circleId: String = FakeData.circles.first().id): String =
    "sharing/$tab/${android.net.Uri.encode(circleId)}"

private fun wishRoute(person: Person): String =
    "wish/${android.net.Uri.encode(person.id)}"

private fun addEditPersonRoute(personId: String = "new", circleId: String? = null): String =
    "person/${android.net.Uri.encode(personId)}/${android.net.Uri.encode(circleId ?: "none")}"

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Calendar : Screen("calendar", "Calendar", Icons.Default.CalendarMonth)
    object Groups : Screen("groups", "Groups", Icons.Default.Group)
    object Lists : Screen("lists", "Lists", Icons.Default.List)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
}

val NavigationRoutes = listOf(
    Screen.Home,
    Screen.Calendar,
    Screen.Groups,
    Screen.Lists,
    Screen.Profile
)

@Composable
fun AppNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val sharingViewModel: SharingViewModel = viewModel()
    val sharingState by sharingViewModel.uiState.collectAsState()
    val groupsViewModel: GroupsViewModel = viewModel()
    val groupsState by groupsViewModel.uiState.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Home.route
    val showBottomBar = currentRoute != WishRoute &&
        currentRoute != WishPickerRoute &&
        currentRoute != SharingRoute &&
        currentRoute != CircleDetailRoute &&
        currentRoute != AddEditPersonRoute

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                DaymarkBottomBar(
                    currentRoute = currentRoute,
                    onTabSelected = { screen ->
                        if (currentRoute != screen.route) {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            NavigationRoutes.forEach { screen ->
                composable(screen.route) { backStackEntry ->
                    if (screen == Screen.Home) {
                        val pendingSnackbar by backStackEntry.savedStateHandle
                            .getStateFlow<String?>(WishReadySnackbarKey, null)
                            .collectAsState()
                        val personSavedSnackbar by backStackEntry.savedStateHandle
                            .getStateFlow<String?>(PersonSavedSnackbarKey, null)
                            .collectAsState()
                        HomeScreen(
                            onWishClick = { person ->
                                navController.navigate(wishRoute(person))
                            },
                            onAddPerson = {
                                navController.navigate(addEditPersonRoute())
                            },
                            onEditPerson = { person ->
                                navController.navigate(
                                    addEditPersonRoute(
                                        personId = person.id,
                                        circleId = groupsState.circleByPersonId[person.id]
                                    )
                                )
                            },
                            onPrepareWishClick = {
                                navController.navigate(WishPickerRoute)
                            },
                            pendingRequestCount = sharingState.pendingRequestCount,
                            onRequestsClick = {
                                navController.navigate(sharingRoute(tab = 1))
                            },
                            people = sharingViewModel.homePeople(groupsState.people),
                            pendingSnackbarMessage = personSavedSnackbar ?: pendingSnackbar,
                            onPendingSnackbarConsumed = {
                                backStackEntry.savedStateHandle[WishReadySnackbarKey] = null
                                backStackEntry.savedStateHandle[PersonSavedSnackbarKey] = null
                            }
                        )
                    } else if (screen == Screen.Groups) {
                        GroupsScreen(
                            viewModel = groupsViewModel,
                            pendingSnackbarMessage = backStackEntry.savedStateHandle
                                .getStateFlow<String?>(PersonSavedSnackbarKey, null)
                                .collectAsState().value,
                            onPendingSnackbarConsumed = {
                                backStackEntry.savedStateHandle[PersonSavedSnackbarKey] = null
                            },
                            onCircleSelected = { circleId ->
                                navController.navigate("circle/${android.net.Uri.encode(circleId)}")
                            }
                        )
                    } else {
                        PlaceholderScreen(title = screen.title)
                    }
                }
            }
            composable(WishPickerRoute) {
                WishPersonPickerScreen(
                    people = sharingViewModel.homePeople(groupsState.people),
                    onPersonSelected = { person ->
                        navController.navigate(wishRoute(person)) {
                            popUpTo(WishPickerRoute) { inclusive = true }
                        }
                    },
                    onCancel = { navController.popBackStack() }
                )
            }
            composable(WishRoute) { backStackEntry ->
                val personId = backStackEntry.arguments?.getString("personId")
                val person = sharingViewModel.homePeople(groupsState.people)
                    .firstOrNull { it.id == personId }
                if (person != null) {
                    WishScreen(
                        person = person,
                        onCancel = { navController.popBackStack() },
                        onShareSheetClosed = {
                            navController.getBackStackEntry(Screen.Home.route)
                                .savedStateHandle[WishReadySnackbarKey] = "Wish ready to send"
                            navController.popBackStack(Screen.Home.route, inclusive = false)
                        }
                    )
                } else {
                    WishPersonPickerScreen(
                        onPersonSelected = { selectedPerson ->
                            navController.navigate(wishRoute(selectedPerson)) {
                                popUpTo(WishRoute) { inclusive = true }
                            }
                        },
                        onCancel = { navController.popBackStack() }
                    )
                }
            }
            composable(SharingRoute) { backStackEntry ->
                val initialTab = backStackEntry.arguments?.getString("tab")?.toIntOrNull() ?: 0
                val initialCircleId = backStackEntry.arguments?.getString("circleId")
                    ?: FakeData.circles.first().id
                ShareDatesScreen(
                    viewModel = sharingViewModel,
                    initialTab = initialTab,
                    initialCircleId = initialCircleId,
                    circles = groupsState.circles,
                    people = groupsState.people,
                    onCancel = { navController.popBackStack() }
                )
            }
            composable(CircleDetailRoute) { backStackEntry ->
                val circleId = backStackEntry.arguments?.getString("circleId").orEmpty()
                val personSavedSnackbar by backStackEntry.savedStateHandle
                    .getStateFlow<String?>(PersonSavedSnackbarKey, null)
                    .collectAsState()
                CircleDetailScreen(
                    circleId = circleId,
                    viewModel = groupsViewModel,
                    onBack = { navController.popBackStack() },
                    pendingSnackbarMessage = personSavedSnackbar,
                    onPendingSnackbarConsumed = {
                        backStackEntry.savedStateHandle[PersonSavedSnackbarKey] = null
                    },
                    onAddPerson = { selectedCircleId ->
                        navController.navigate(addEditPersonRoute(circleId = selectedCircleId))
                    },
                    onShareDates = { selectedCircleId ->
                        navController.navigate(sharingRoute(circleId = selectedCircleId))
                    }
                )
            }
            composable(AddEditPersonRoute) { backStackEntry ->
                val personId = backStackEntry.arguments?.getString("personId") ?: "new"
                val circleArgument = backStackEntry.arguments?.getString("circleId")
                val initialCircleId = circleArgument?.takeUnless { it == "none" }
                val allPeople = sharingViewModel.homePeople(groupsState.people)
                val person = if (personId == "new") null else {
                    allPeople.firstOrNull { it.id == personId }
                }
                com.daymark.app.ui.screens.person.AddEditPersonScreen(
                    people = allPeople,
                    circles = groupsState.circles,
                    person = person,
                    initialCircleId = initialCircleId,
                    onCancel = { navController.popBackStack() },
                    onSave = { updatedPerson, circleId, removePersonId ->
                        groupsViewModel.savePerson(updatedPerson, circleId, removePersonId)
                        navController.previousBackStackEntry?.savedStateHandle
                            ?.set(PersonSavedSnackbarKey, "Saved")
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}

@Composable
fun DaymarkBottomBar(
    currentRoute: String,
    onTabSelected: (Screen) -> Unit
) {
    NavigationBar(
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        NavigationRoutes.forEach { screen ->
            val selected = currentRoute == screen.route
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(screen) },
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) },
                alwaysShowLabel = true,
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = Purple,
                    selectedTextColor = Purple,
                    unselectedIconColor = Muted,
                    unselectedTextColor = Muted
                )
            )
        }
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "$title Screen")
    }
}

@Preview(name = "Small Phone", widthDp = 320, heightDp = 640)
@Preview(name = "Pixel 6", widthDp = 412, heightDp = 915)
@Composable
fun AppNavPreview() {
    DaymarkTheme {
        AppNavGraph()
    }
}

@Preview(name = "Bottom Bar Preview", widthDp = 412, heightDp = 80)
@Composable
fun BottomBarPreview() {
    DaymarkTheme {
        DaymarkBottomBar(
            currentRoute = Screen.Home.route,
            onTabSelected = {}
        )
    }
}
