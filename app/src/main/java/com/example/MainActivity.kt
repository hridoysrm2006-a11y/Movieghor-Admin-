package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PreferencesRepository
import com.example.core.UiState
import com.example.core.attemptAutoSignIn
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.performSignOut
import com.example.data.repository.AdminAuthRepository
import com.example.data.repository.AiAdminRepository
import com.example.data.repository.CommunityAndUsersRepository
import com.example.data.repository.ContentRepository
import com.example.data.repository.OperationsRepository
import com.example.data.repository.StreamingRepository
import com.example.ui.auth.AdminSignInScreen
import com.example.ui.auth.SuspendedAdminScreen
import com.example.ui.auth.UnauthorizedAdminScreen
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.screens.AdminShell
import com.example.ui.theme.MovieGhorAdminTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.AdminSessionViewModel
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.CommunityUsersViewModel
import com.example.ui.viewmodel.OperationsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure App Check BEFORE any ViewModel / Firebase AI Logic / Firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MovieGhorAdminTheme {
                MovieGhorAdminRoot()
            }
        }
    }
}

@Composable
fun MovieGhorAdminRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AdminSignInScreen(onAuthSuccess = {})
        return
    }

    key(user.uid) {
        val appContext = context.applicationContext
        val databaseId = remember(appContext) {
            appContext.getString(R.string.firestore_database_id)
        }
        val db = remember(databaseId) {
            FirebaseFirestore.getInstance(databaseId)
        }
        val authRepo = remember(db) { AdminAuthRepository(db) }
        val prefsRepo = remember(appContext) { PreferencesRepository(appContext) }

        val sessionVM: AdminSessionViewModel = viewModel(
            key = "session_${user.uid}",
            factory = viewModelFactory {
                initializer { AdminSessionViewModel(authRepo, prefsRepo, user.uid) }
            }
        )

        val adminProfileState by sessionVM.adminProfileState.collectAsStateWithLifecycle()
        val isBootstrapping by sessionVM.isBootstrapping.collectAsStateWithLifecycle()
        val bootstrapError by sessionVM.bootstrapError.collectAsStateWithLifecycle()

        when (val state = adminProfileState) {
            is UiState.Loading -> {
                Scaffold(containerColor = ObsidianBlack) { pad ->
                    LoadingStateView(
                        message = "Verifying Administrator Privileges in /admins/${user.uid}…",
                        modifier = Modifier.padding(pad)
                    )
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorStateCard(
                        message = "${state.message}\n\nSigned in as ${user.email}. Sign out or verify Firestore rules deployment.",
                        onRetry = { performSignOut(credentialManager, scope) }
                    )
                }
            }

            is UiState.Success -> {
                val admin = state.data
                if (admin == null) {
                    UnauthorizedAdminScreen(
                        user = user,
                        isBootstrapping = isBootstrapping,
                        errorMessage = bootstrapError,
                        onBootstrapSuperAdmin = { sessionVM.bootstrapOwnerSuperAdmin(user) },
                        onRetryVerification = { /* Live snapshot auto-updates when /admins/{uid} exists */ }
                    )
                } else if (admin.status != "active") {
                    SuspendedAdminScreen(
                        email = admin.email,
                        status = admin.status
                    )
                } else {
                    val catalogVM: CatalogViewModel = viewModel(
                        key = "catalog_${user.uid}",
                        factory = viewModelFactory {
                            initializer {
                                CatalogViewModel(
                                    contentRepo = ContentRepository(db, authRepo),
                                    streamingRepo = StreamingRepository(db, authRepo)
                                )
                            }
                        }
                    )
                    val communityUsersVM: CommunityUsersViewModel = viewModel(
                        key = "community_${user.uid}",
                        factory = viewModelFactory {
                            initializer {
                                CommunityUsersViewModel(CommunityAndUsersRepository(db, authRepo))
                            }
                        }
                    )
                    val opsVM: OperationsViewModel = viewModel(
                        key = "ops_${user.uid}",
                        factory = viewModelFactory {
                            initializer {
                                OperationsViewModel(
                                    opsRepo = OperationsRepository(db, authRepo),
                                    aiRepo = AiAdminRepository()
                                )
                            }
                        }
                    )

                    AdminShell(
                        currentAdmin = admin,
                        sessionVM = sessionVM,
                        catalogVM = catalogVM,
                        communityUsersVM = communityUsersVM,
                        opsVM = opsVM
                    )
                }
            }
        }
    }
}
