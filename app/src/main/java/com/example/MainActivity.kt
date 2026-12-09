package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.ErpViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge drawing
        enableEdgeToEdge()
        
        setContent {
            val viewModel: ErpViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            
            MyApplicationTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SdmErpApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun SdmErpApp(
    viewModel: ErpViewModel = viewModel()
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val timetableList by viewModel.timetable.collectAsState()
    val eventPosters by viewModel.eventPosters.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val isVerifying by viewModel.isVerifying.collectAsState()
    val loginError by viewModel.loginError.collectAsState()
    val isOffline by viewModel.isOffline.collectAsState()
    val syncFailed by viewModel.syncFailed.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val subjectRecords = viewModel.getSubjectRecords()

    when (currentScreen) {
        is AppScreen.Splash -> {
            SplashScreen()
        }
        is AppScreen.Login -> {
            LoginScreen(
                usnVal = "",
                dobVal = "",
                isVerifying = isVerifying,
                errorMessage = loginError,
                onLoginClick = { usn, dob ->
                    viewModel.attemptLogin(usn, dob)
                }
            )
        }
        is AppScreen.Main -> {
            currentUser?.let { student ->
                MainScreen(
                    student = student,
                    timetableList = timetableList,
                    eventPosters = eventPosters,
                    subjectRecords = subjectRecords,
                    currentTab = currentTab,

                    isLoading = isLoading,
                    isOffline = isOffline,
                    syncFailed = syncFailed,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                    onTabSelected = { tab ->
                        viewModel.setTab(tab)
                    },
                    onRefresh = {
                        viewModel.refreshData()
                    },
                    onLogout = {
                        viewModel.logout()
                    }
                )
            }
        }
    }
}
