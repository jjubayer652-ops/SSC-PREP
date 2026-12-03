package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.isFirebaseConfigured
import com.example.auth.signOut
import com.example.data.SscAssetRepository
import com.example.data.StudentFirestoreRepository
import com.example.model.UiState
import com.example.ui.screens.BooksScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SubjectHubScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.SscPrepTheme
import com.example.viewmodel.MainTab
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            SscPrepTheme {
                SscPrepRoot()
            }
        }
    }
}

@Composable
fun SscPrepRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    var currentUser by remember(firebaseReady) {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    var offlineSessionActive by remember { mutableStateOf(false) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    if (currentUser == null && !offlineSessionActive) {
        AuthScreen(
            onAuthSuccess = {
                if (firebaseReady) {
                    currentUser = Firebase.auth.currentUser
                }
            },
            onContinueOffline = if (!firebaseReady) {
                { offlineSessionActive = true }
            } else null,
        )
    } else {
        val uid = currentUser?.uid ?: "offline_student"
        key(uid) {
            AuthenticatedAppShell(
                currentUserId = uid,
                firebaseReady = firebaseReady,
                onExitOffline = { offlineSessionActive = false },
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    firebaseReady: Boolean,
    onExitOffline: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val activityContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(activityContext) { CredentialManager.create(activityContext) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    currentUserId = currentUserId,
                    firestoreRepo = if (firebaseReady) StudentFirestoreRepository(context) else null,
                    assetRepo = SscAssetRepository(context),
                )
            }
        },
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeBookId by viewModel.activeBookId.collectAsStateWithLifecycle()
    val bookContentState by viewModel.bookContentState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val studyLogsState by viewModel.studyLogsState.collectAsStateWithLifecycle()
    val schedulesState by viewModel.examSchedulesState.collectAsStateWithLifecycle()
    val resultsState by viewModel.examResultsState.collectAsStateWithLifecycle()
    val timerRunning by viewModel.timerRunning.collectAsStateWithLifecycle()
    val timerElapsedSeconds by viewModel.timerElapsedSeconds.collectAsStateWithLifecycle()
    val timerSubjectId by viewModel.timerSubjectId.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val studentName = (profileState as? UiState.Success)?.data?.displayName ?: "SSC Student"

    val navItems = listOf(
        Triple(MainTab.DASHBOARD, stringResource(id = R.string.nav_dashboard), Icons.Filled.Home to Icons.Outlined.Home),
        Triple(MainTab.BOOKS, stringResource(id = R.string.nav_books), Icons.AutoMirrored.Filled.MenuBook to Icons.AutoMirrored.Outlined.MenuBook),
        Triple(MainTab.TRACKER, stringResource(id = R.string.nav_tracker), Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWideScreen && activeBookId == null) {
                    NavigationBar {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideScreen && activeBookId == null) {
                    NavigationRail {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("rail_nav_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val bookId = activeBookId
                    if (bookId != null) {
                        SubjectHubScreen(
                            bookId = bookId,
                            studentName = studentName,
                            contentState = bookContentState,
                            onBack = { viewModel.closeBook() },
                            onRecordExamResult = { sId, sTitle, correct, total, duration ->
                                viewModel.recordExamResult(
                                    subjectId = sId,
                                    subjectTitle = sTitle,
                                    mode = "EXAM",
                                    correctCount = correct,
                                    totalCount = total,
                                    durationSeconds = duration,
                                )
                            },
                        )
                    } else {
                        when (selectedTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                profileState = profileState,
                                studyLogsState = studyLogsState,
                                schedulesState = schedulesState,
                                resultsState = resultsState,
                                timerRunning = timerRunning,
                                timerElapsedSeconds = timerElapsedSeconds,
                                timerSubjectId = timerSubjectId,
                                onSelectTimerSubject = viewModel::setTimerSubject,
                                onToggleTimer = viewModel::toggleTimer,
                                onSaveTimerSession = viewModel::saveTimerSession,
                                onOpenBook = viewModel::openBookDirectly,
                                onGoToBooks = { viewModel.selectTab(MainTab.BOOKS) },
                                onGoToTracker = { viewModel.selectTab(MainTab.TRACKER) },
                                onSignOut = {
                                    if (firebaseReady) {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    } else {
                                        onExitOffline()
                                    }
                                },
                            )

                            MainTab.BOOKS -> BooksScreen(
                                isWideScreen = isWideScreen,
                                onOpenBook = viewModel::openBookDirectly,
                            )

                            MainTab.TRACKER -> TrackerScreen(
                                profileState = profileState,
                                studyLogsState = studyLogsState,
                                schedulesState = schedulesState,
                                resultsState = resultsState,
                                timerRunning = timerRunning,
                                timerElapsedSeconds = timerElapsedSeconds,
                                timerSubjectId = timerSubjectId,
                                onSelectTimerSubject = viewModel::setTimerSubject,
                                onToggleTimer = viewModel::toggleTimer,
                                onResetTimer = viewModel::resetTimer,
                                onSaveTimerSession = viewModel::saveTimerSession,
                                onUpdateDailyGoal = viewModel::updateDailyGoal,
                                onAddStudyLog = viewModel::addStudyLog,
                                onDeleteStudyLog = viewModel::deleteStudyLog,
                                onAddExamSchedule = viewModel::addExamSchedule,
                                onToggleScheduleCompleted = viewModel::toggleScheduleCompleted,
                                onDeleteSchedule = viewModel::deleteExamSchedule,
                                onOpenBook = viewModel::openBookDirectly,
                            )
                        }
                    }
                }
            }
        }
    }
}
