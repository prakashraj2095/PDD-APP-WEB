package com.example.pddapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.example.pddapp.data.AppRepository
import com.example.pddapp.ui.analytics.AnalyticsScreen
import com.example.pddapp.ui.auth.AuthScreen
import com.example.pddapp.ui.deepwork.DeepWorkScreen
import com.example.pddapp.ui.focus.FocusScreen
import com.example.pddapp.ui.history.HistoryScreen
import com.example.pddapp.ui.home.HomeScreen
import com.example.pddapp.ui.planner.PlannerScreen
import com.example.pddapp.ui.profile.ProfileScreen
import com.example.pddapp.ui.splash.SplashScreen
import com.example.pddapp.ui.subjects.SubjectsScreen
import com.example.pddapp.ui.theme.PddAppTheme

sealed class Screen {
    object Splash : Screen()
    object Auth : Screen()
    data class Home(val userEmail: String) : Screen()
}

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PddAppTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true }
                ) {
                    PddAppNavigation()
                }
            }
        }
    }
}

@Composable
fun PddAppNavigation() {
    val context = LocalContext.current
    val repository = remember { AppRepository.getInstance(context) }
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }

    when (val screen = currentScreen) {
        is Screen.Splash -> {
            SplashScreen(
                onGetStartedClick = {
                    val signedInEmail = repository.currentFirebaseEmail()
                    currentScreen = if (repository.isFirebaseSignedIn() && !signedInEmail.isNullOrBlank()) {
                        Screen.Home(signedInEmail)
                    } else {
                        Screen.Auth
                    }
                }
            )
        }
        is Screen.Auth -> {
            AuthScreen(
                onAuthSuccess = { email ->
                    currentScreen = Screen.Home(email)
                }
            )
        }
        is Screen.Home -> {
            MainDashboard(
                userEmail = screen.userEmail,
                onSignOutClick = {
                    currentScreen = Screen.Auth
                }
            )
        }
    }
}

@Composable
fun MainDashboard(
    userEmail: String = "",
    onSignOutClick: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var isDeepWorkActive by remember { mutableStateOf(false) }
    var isSubjectsActive by remember { mutableStateOf(false) }
    var isHistoryActive by remember { mutableStateOf(false) }

    if (isDeepWorkActive) {
        DeepWorkScreen(
            userEmail = userEmail,
            onNavigateBack = { isDeepWorkActive = false },
            onTabSelected = { tab ->
                isDeepWorkActive = false
                selectedTab = tab
            },
            selectedTab = selectedTab
        )
    } else if (isSubjectsActive) {
        SubjectsScreen(
            userEmail = userEmail,
            onNavigateBack = { isSubjectsActive = false },
            onTabSelected = { tab ->
                isSubjectsActive = false
                selectedTab = tab
            },
            selectedTab = selectedTab
        )
    } else if (isHistoryActive) {
        HistoryScreen(
            userEmail = userEmail,
            onNavigateBack = { isHistoryActive = false },
            onTabSelected = { tab ->
                isHistoryActive = false
                selectedTab = tab
            },
            selectedTab = selectedTab
        )
    } else {
        when (selectedTab) {
            0 -> HomeScreen(
                userEmail = userEmail,
                onSignOutClick = onSignOutClick,
                onNavigateToFocus = { selectedTab = 1 },
                onNavigateToDeepWork = { isDeepWorkActive = true },
                onNavigateToSubjects = { isSubjectsActive = true },
                onNavigateToHistory = { isHistoryActive = true },
                onTabSelected = { tab -> selectedTab = tab },
                selectedTab = selectedTab
            )
            1 -> FocusScreen(
                userEmail = userEmail,
                onNavigateToDeepWork = { isDeepWorkActive = true },
                onTabSelected = { tab -> selectedTab = tab },
                selectedTab = selectedTab
            )
            2 -> AnalyticsScreen(
                userEmail = userEmail,
                onTabSelected = { tab -> selectedTab = tab },
                selectedTab = selectedTab
            )
            3 -> PlannerScreen(
                userEmail = userEmail,
                onTabSelected = { tab -> selectedTab = tab },
                selectedTab = selectedTab
            )
            4 -> ProfileScreen(
                userEmail = userEmail,
                onSignOutClick = onSignOutClick,
                onTabSelected = { tab -> selectedTab = tab },
                selectedTab = selectedTab
            )
            else -> HomeScreen(
                userEmail = userEmail,
                onSignOutClick = onSignOutClick,
                onNavigateToFocus = { selectedTab = 1 },
                onNavigateToDeepWork = { isDeepWorkActive = true },
                onNavigateToSubjects = { isSubjectsActive = true },
                onNavigateToHistory = { isHistoryActive = true },
                onTabSelected = { tab -> selectedTab = tab },
                selectedTab = selectedTab
            )
        }
    }
}
