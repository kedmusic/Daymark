package com.daymark.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.daymark.app.model.ShareCircle

const val WishPickerRoute = "wish-picker"
const val WishRoute = "wish/{personId}"
const val SharingRoute = "sharing/{tab}/{circleId}"
private const val WishReadySnackbarKey = "wish_ready_snackbar"

private fun sharingRoute(tab: Int = 0, circleId: String = FakeData.circles.first().id): String =
    "sharing/$tab/${android.net.Uri.encode(circleId)}"

private fun wishRoute(person: Person): String =
    "wish/${android.net.Uri.encode(person.id)}"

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
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Home.route
    val showBottomBar = currentRoute != WishRoute &&
        currentRoute != WishPickerRoute &&
        currentRoute != SharingRoute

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
                        HomeScreen(
                            onWishClick = { person ->
                                navController.navigate(wishRoute(person))
                            },
                            onPrepareWishClick = {
                                navController.navigate(WishPickerRoute)
                            },
                            pendingRequestCount = sharingState.pendingRequestCount,
                            onRequestsClick = {
                                navController.navigate(sharingRoute(tab = 1))
                            },
                            people = sharingViewModel.homePeople(),
                            pendingSnackbarMessage = pendingSnackbar,
                            onPendingSnackbarConsumed = {
                                backStackEntry.savedStateHandle[WishReadySnackbarKey] = null
                            }
                        )
                    } else if (screen == Screen.Groups) {
                        CircleDirectoryScreen(
                            circles = FakeData.circles,
                            onShareDates = { circle ->
                                navController.navigate(sharingRoute(circleId = circle.id))
                            }
                        )
                    } else {
                        PlaceholderScreen(title = screen.title)
                    }
                }
            }
            composable(WishPickerRoute) {
                WishPersonPickerScreen(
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
                val person = FakeData.samplePeople.firstOrNull { it.id == personId }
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
                    people = FakeData.samplePeople,
                    onCancel = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun CircleDirectoryScreen(
    circles: List<ShareCircle>,
    onShareDates: (ShareCircle) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Your circles",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        items(circles, key = { it.id }) { circle ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(circle.name, style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { onShareDates(circle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Share dates")
                    }
                }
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
