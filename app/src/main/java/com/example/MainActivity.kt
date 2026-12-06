package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AccountStatus
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.repository.AuthHelper
import com.example.data.repository.PgRepository
import com.example.data.repository.SessionRepository
import com.example.notifications.MonthlyFeeReminderWorker
import com.example.notifications.NotificationHelper
import com.example.ui.admin.AdminPortalShell
import com.example.ui.auth.AccountSuspendedScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.DivyanshiSplashScreen
import com.example.ui.auth.LoginIntentMode
import com.example.ui.components.ThemePickerDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.student.StudentPortalShell
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.StayLedgerTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.StudentViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        MonthlyFeeReminderWorker.schedule(this)

        val prefs = getSharedPreferences("divyanshi_prefs", Context.MODE_PRIVATE)
        val initialLang = if (prefs.getString("lang", "EN") == "HI") AppLanguage.HINDI else AppLanguage.ENGLISH
        val initialDark = prefs.getBoolean("dark_mode", false)
        val initialPalette = AppThemePalette.fromName(prefs.getString("theme_palette", AppThemePalette.ROSE_PURPLE.name))

        setContent {
            var language by remember { mutableStateOf(initialLang) }
            var isDarkTheme by remember { mutableStateOf(initialDark) }
            var themePalette by remember { mutableStateOf(initialPalette) }
            var showThemePicker by remember { mutableStateOf(false) }

            CompositionLocalProvider(LocalAppLanguage provides language) {
                StayLedgerTheme(palette = themePalette, darkTheme = isDarkTheme) {
                    DivyanshiPgApp(
                        language = language,
                        isDarkTheme = isDarkTheme,
                        onToggleLanguage = {
                            language = if (language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
                            prefs.edit().putString("lang", language.code).apply()
                        },
                        onToggleDarkTheme = {
                            isDarkTheme = !isDarkTheme
                            prefs.edit().putBoolean("dark_mode", isDarkTheme).apply()
                        },
                        onOpenThemePicker = { showThemePicker = true }
                    )

                    if (showThemePicker) {
                        ThemePickerDialog(
                            currentPalette = themePalette,
                            isDarkTheme = isDarkTheme,
                            onSelectPalette = { selected ->
                                themePalette = selected
                                prefs.edit().putString("theme_palette", selected.name).apply()
                            },
                            onToggleDarkTheme = {
                                isDarkTheme = !isDarkTheme
                                prefs.edit().putBoolean("dark_mode", isDarkTheme).apply()
                            },
                            onDismiss = { showThemePicker = false }
                        )
                    }
                }
            }
        }
    }
}

private sealed interface SessionLoadState {
    data object Loading : SessionLoadState
    data class Ready(val session: UserSession) : SessionLoadState
    data class Error(val message: String) : SessionLoadState
}

@Composable
private fun DivyanshiPgApp(
    language: AppLanguage,
    isDarkTheme: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenThemePicker: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by remember { mutableStateOf(true) }
    var loginIntentMode by remember { mutableStateOf<LoginIntentMode?>(null) }

    val authUser by AuthHelper.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            AuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        }
    }

    if (showSplash) {
        DivyanshiSplashScreen(onFinished = { showSplash = false })
        return
    }

    val user = authUser
    if (!autoSignInChecked && user == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else if (user == null) {
        AuthScreen(
            language = language,
            isDarkTheme = isDarkTheme,
            onToggleLanguage = onToggleLanguage,
            onToggleDarkTheme = onToggleDarkTheme,
            onOpenThemePicker = onOpenThemePicker,
            onAuthSuccessWithIntent = { mode -> loginIntentMode = mode }
        )
    } else {
        key(user.uid) {
            AuthenticatedRoot(
                uid = user.uid,
                loginIntentMode = loginIntentMode,
                language = language,
                isDarkTheme = isDarkTheme,
                onToggleLanguage = onToggleLanguage,
                onToggleDarkTheme = onToggleDarkTheme,
                onOpenThemePicker = onOpenThemePicker,
                onClearIntentMode = { loginIntentMode = null },
                onSignOut = {
                    loginIntentMode = null
                    AuthHelper.signOut(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    uid: String,
    loginIntentMode: LoginIntentMode?,
    language: AppLanguage,
    isDarkTheme: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onClearIntentMode: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val sessionRepo = remember(db) { SessionRepository(db) }
    var sessionState by remember(uid) { mutableStateOf<SessionLoadState>(SessionLoadState.Loading) }
    var retryCount by remember(uid) { mutableStateOf(0) }
    var adminPreviewStudentMode by remember(uid) { mutableStateOf(false) }

    LaunchedEffect(uid, retryCount) {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            sessionState = SessionLoadState.Error("Signed-in session expired")
            return@LaunchedEffect
        }
        val result = sessionRepo.resolveAndSyncSession(currentUser)
        sessionState = result.fold(
            onSuccess = { SessionLoadState.Ready(it) },
            onFailure = { SessionLoadState.Error(it.localizedMessage ?: "Failed to load user profile") }
        )
    }

    when (val state = sessionState) {
        is SessionLoadState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Loading Divyanshi Girls PG...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        is SessionLoadState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(onClick = {
                        sessionState = SessionLoadState.Loading
                        retryCount++
                    }) { Text("Retry") }
                    OutlinedButton(onClick = onSignOut) { Text("Sign Out") }
                }
            }
        }
        is SessionLoadState.Ready -> {
            val session = state.session
            if (session.accountStatus == AccountStatus.SUSPENDED) {
                AccountSuspendedScreen(email = session.email, onSignOut = onSignOut)
            } else if (loginIntentMode == LoginIntentMode.ADMIN && session.role != UserRole.ADMIN) {
                AdminAccessDeniedGate(
                    email = session.email,
                    onContinueAsStudent = onClearIntentMode,
                    onSignOut = onSignOut
                )
            } else if (session.role == UserRole.ADMIN && !adminPreviewStudentMode &&
                loginIntentMode != LoginIntentMode.STUDENT && loginIntentMode != LoginIntentMode.REGISTER
            ) {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_${session.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val firestore = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            AdminViewModel(PgRepository(firestore), session.uid)
                        }
                    }
                )
                AdminPortalShell(
                    session = session,
                    viewModel = adminViewModel,
                    language = language,
                    isDarkTheme = isDarkTheme,
                    onToggleLanguage = onToggleLanguage,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenThemePicker = onOpenThemePicker,
                    onSwitchToStudentPreview = { adminPreviewStudentMode = true },
                    onSignOut = onSignOut
                )
            } else {
                val studentViewModel: StudentViewModel = viewModel(
                    key = "student_${session.uid}",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val firestore = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            StudentViewModel(PgRepository(firestore), session.uid, session.email)
                        }
                    }
                )
                StudentPortalShell(
                    session = session,
                    viewModel = studentViewModel,
                    language = language,
                    isDarkTheme = isDarkTheme,
                    openRegistrationInitially = loginIntentMode == LoginIntentMode.REGISTER,
                    isAdminPreview = session.role == UserRole.ADMIN,
                    onToggleLanguage = onToggleLanguage,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenThemePicker = onOpenThemePicker,
                    onExitAdminPreview = {
                        adminPreviewStudentMode = false
                        onClearIntentMode()
                    },
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun AdminAccessDeniedGate(
    email: String,
    onContinueAsStudent: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 440.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Admin Access Info",
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text("Admin Login Info", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Aap abhi '$email' se signed in hain (Student role).\n\nAdmin Panel kholne ke liye Owner Google account '${AuthHelper.BOOTSTRAP_ADMIN_EMAIL}' se sign in karein, ya Owner Admin Drawer -> 'User Roles' se is account ko Admin banayein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Switch Google Account")
                }
                OutlinedButton(onClick = onContinueAsStudent, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Open Student Portal")
                }
            }
        }
    }
}
