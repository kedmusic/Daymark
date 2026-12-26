package com.daymark.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.data.FakeData
import com.daymark.app.model.Category
import com.daymark.app.model.Person
import com.daymark.app.ui.screens.wishes.WishDialog
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.DaymarkTheme
import com.daymark.app.ui.theme.Purple
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
    scrollToTopSignal: Int = 0,
    onAddClick: () -> Unit = {},
    onPersonClick: (Person) -> Unit = { viewModel.onEventClicked(it) },
    onWishClick: (Person) -> Unit = {},
    onPrepareWishClick: () -> Unit = {},
    pendingRequestCount: Int = 0,
    onRequestsClick: () -> Unit = {},
    pendingSnackbarMessage: String? = null,
    onPendingSnackbarConsumed: () -> Unit = {}
) {
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val people by FakeData.people.collectAsStateWithLifecycle()
    var selectedPersonForWish by remember { mutableStateOf<Person?>(null) }
    val today = viewModel.getToday()
    val storedUiState = viewModel.getUiState(today)
    val visiblePeople = viewModel.processEvents(people, selectedCategory, today)
    val uiState = storedUiState.copy(
        events = visiblePeople,
        totalUpcomingMoments = visiblePeople.size,
        sharedMomentsCount = visiblePeople.count { !it.isPrivate }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }
    LaunchedEffect(pendingSnackbarMessage) {
        pendingSnackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onPendingSnackbarConsumed()
        }
    }

    HomeScreenContent(
        uiState = uiState,
        today = today,
        scrollToTopSignal = scrollToTopSignal,
        onCategorySelected = { viewModel.selectCategory(it) },
        onEventClick = onPersonClick,
        onQuickActionClick = { action, person ->
            if (action == "Message") {
                selectedPersonForWish = person
                onWishClick(person)
            } else {
                viewModel.onQuickActionClicked(action, person)
            }
        },
        onAddClick = onAddClick,
        pendingRequestCount = pendingRequestCount,
        onRequestsClick = onRequestsClick,
        onPrepareWishClick = onPrepareWishClick,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )

    selectedPersonForWish?.let { person ->
        WishDialog(
            person = person,
            onDismiss = { selectedPersonForWish = null },
            onWishCopied = { msg ->
                scope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }
}

@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    today: LocalDate,
    scrollToTopSignal: Int = 0,
    onCategorySelected: (Category) -> Unit,
    onEventClick: (Person) -> Unit,
    onQuickActionClick: (String, Person) -> Unit,
    onAddClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier,
    pendingRequestCount: Int = 0,
    onRequestsClick: () -> Unit = {},
    onPrepareWishClick: () -> Unit = {}
) {
    val listState = rememberLazyListState()

    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > 0) {
            listState.animateScrollToItem(0)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Canvas,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = Purple,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add someone"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                GreetingHeader(
                    pendingRequestCount = pendingRequestCount,
                    onRequestsClick = onRequestsClick
                )
            }
            item {
                HeroCard(
                    upcomingCount = uiState.totalUpcomingMoments,
                    onPrepareWish = onPrepareWishClick
                )
            }
            item {
                CategoryFilterRow(
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = onCategorySelected
                )
            }
            if (uiState.events.isEmpty()) {
                item {
                    EmptyStateComponent()
                }
            } else {
                items(
                    items = uiState.events,
                    key = { it.id }
                ) { person ->
                    EventCard(
                        person = person,
                        today = today,
                        onCardClick = { onEventClick(person) },
                        onQuickAction = { action -> onQuickActionClick(action, person) }
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// Previews
@Preview(name = "Normal Data - Pixel 6", widthDp = 412, heightDp = 915)
@Preview(name = "Normal Data - Small Phone", widthDp = 320, heightDp = 640)
@Composable
fun HomeScreenNormalPreview() {
    DaymarkTheme {
        HomeScreenContent(
            uiState = HomeUiState(
                selectedCategory = Category.ALL,
                events = FakeData.samplePeople,
                totalUpcomingMoments = FakeData.samplePeople.size
            ),
            today = LocalDate.of(2026, 5, 15),
            onCategorySelected = {},
            onEventClick = {},
            onQuickActionClick = { _, _ -> },
            onAddClick = {}
        )
    }
}

@Preview(name = "Empty State - Pixel 6", widthDp = 412, heightDp = 915)
@Preview(name = "Empty State - Small Phone", widthDp = 320, heightDp = 640)
@Composable
fun HomeScreenEmptyPreview() {
    DaymarkTheme {
        HomeScreenContent(
            uiState = HomeUiState(
                selectedCategory = Category.ALL,
                events = emptyList(),
                totalUpcomingMoments = 0
            ),
            today = LocalDate.of(2026, 5, 15),
            onCategorySelected = {},
            onEventClick = {},
            onQuickActionClick = { _, _ -> },
            onAddClick = {}
        )
    }
}

@Preview(name = "Long Name - Pixel 6", widthDp = 412, heightDp = 915)
@Preview(name = "Long Name - Small Phone", widthDp = 320, heightDp = 640)
@Composable
fun HomeScreenLongNamePreview() {
    val longNamePerson = Person(
        id = "99",
        name = "Alexander Bartholomew Christopher Montgomery III",
        category = Category.FAMILY,
        eventTitle = "50th Jubilee Celebration",
        eventMonth = 5,
        eventDay = 15,
        phoneNumber = "+1 555-9999",
        isPrivate = true
    )
    DaymarkTheme {
        HomeScreenContent(
            uiState = HomeUiState(
                selectedCategory = Category.ALL,
                events = listOf(longNamePerson),
                totalUpcomingMoments = 1
            ),
            today = LocalDate.of(2026, 5, 15),
            onCategorySelected = {},
            onEventClick = {},
            onQuickActionClick = { _, _ -> },
            onAddClick = {}
        )
    }
}
