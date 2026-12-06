package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appcheck.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.CheckpointsFeedScreen
import com.example.ui.screens.GeminiCoPilotScreen
import com.example.ui.screens.MapNavigationScreen
import com.example.ui.screens.OfflineMapsScreen
import com.example.ui.theme.CheckDanNavTheme
import com.example.viewmodel.CheckDanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AppNavigationRoot()
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private data class NavDestinationItem(
    val routeKey: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavDestinationItem("nav_map", "นำทาง", Icons.Filled.Navigation, Icons.Outlined.Navigation),
    NavDestinationItem("nav_alerts", "แจ้งด่าน", Icons.Filled.Shield, Icons.Outlined.Shield),
    NavDestinationItem("nav_copilot", "เสียง AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavDestinationItem("nav_offline", "ออฟไลน์", Icons.Filled.CloudDownload, Icons.Outlined.CloudDownload)
)

@Composable
fun AppNavigationRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        CheckDanNavTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedCheckDanApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedCheckDanApp(currentUserId: String) {
    val viewModel: CheckDanViewModel = viewModel(
        key = currentUserId,
        factory = CheckDanViewModel.provideFactory(currentUserId)
    )
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val firestoreErr by viewModel.firestoreError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var openReportSheetPending by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(firestoreErr) {
        val err = firestoreErr
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.dismissFirestoreError()
        }
    }

    // Handle system back button cleanly from secondary tabs back to Map Home
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    CheckDanNavTheme(darkTheme = prefs.darkModeEnabled) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEachIndexed { index, item ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == index) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag(item.routeKey)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            navItems.forEachIndexed { index, item ->
                                NavigationRailItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == index) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag(item.routeKey)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (selectedTab) {
                            0 -> MapNavigationScreen(
                                viewModel = viewModel,
                                onOpenQuickReport = {
                                    openReportSheetPending = true
                                    selectedTab = 1
                                },
                                onOpenVoiceCoPilot = {
                                    selectedTab = 2
                                },
                                onOpenOfflinePacks = {
                                    selectedTab = 3
                                }
                            )
                            1 -> CheckpointsFeedScreen(
                                viewModel = viewModel,
                                openReportSheetInitially = openReportSheetPending,
                                onConsumedInitialSheet = { openReportSheetPending = false },
                                onJumpToMapDetour = { alert ->
                                    viewModel.focusDetourForCheckpoint(alert)
                                    selectedTab = 0
                                }
                            )
                            2 -> GeminiCoPilotScreen(viewModel = viewModel)
                            else -> OfflineMapsScreen(
                                viewModel = viewModel,
                                onOpenRegionOnMap = { regionId ->
                                    viewModel.selectRegionOnMap(regionId)
                                    selectedTab = 0
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
