package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreSkincareRepository
import com.example.data.GuestLocalStore
import com.example.data.LocalGuestSkincareRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.ui.MainAppScaffold
import com.example.ui.screens.WelcomeAndAuthScreen
import com.example.ui.theme.SkinCareAiTheme
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.SkincareViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            SkinCareAiTheme {
                SkinCareAiAppRoot()
            }
        }
    }
}

@Composable
private fun SkinCareAiAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val guestStore = remember { GuestLocalStore(context.applicationContext) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    val isGuestMode by guestStore.isGuestMode.collectAsStateWithLifecycle(initialValue = false)

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && !isGuestMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    autoSignInChecked = true
                },
                onUnauthenticated = {
                    autoSignInChecked = true
                },
                scope = scope
            )
        } else {
            autoSignInChecked = true
        }
    }

    if (!autoSignInChecked && currentUser == null && !isGuestMode) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            val displayName = user.displayName.orEmpty().ifBlank { "Friend" }
            val email = user.email.orEmpty()
            key(uid) {
                val skincareViewModel: SkincareViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            SkincareViewModel(
                                repository = FirestoreSkincareRepository(db, app),
                                userId = uid,
                                displayName = displayName,
                                email = email,
                                appContext = app
                            )
                        }
                    }
                )
                val aiViewModel: AiAssistantViewModel = viewModel(
                    key = "ai_$uid",
                    factory = viewModelFactory {
                        initializer { AiAssistantViewModel() }
                    }
                )
                MainAppScaffold(
                    skincareViewModel = skincareViewModel,
                    aiViewModel = aiViewModel,
                    isGuestMode = false,
                    onSignOut = {
                        signOutUser(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }

        isGuestMode -> {
            val guestKey = "guest_local"
            key(guestKey) {
                val skincareViewModel: SkincareViewModel = viewModel(
                    key = guestKey,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            SkincareViewModel(
                                repository = LocalGuestSkincareRepository(GuestLocalStore(app)),
                                userId = guestKey,
                                displayName = "Guest",
                                email = "",
                                appContext = app
                            )
                        }
                    }
                )
                val aiViewModel: AiAssistantViewModel = viewModel(
                    key = "ai_$guestKey",
                    factory = viewModelFactory {
                        initializer { AiAssistantViewModel() }
                    }
                )
                MainAppScaffold(
                    skincareViewModel = skincareViewModel,
                    aiViewModel = aiViewModel,
                    isGuestMode = true,
                    onSignOut = {
                        scope.launch {
                            guestStore.setGuestMode(false)
                        }
                    }
                )
            }
        }

        else -> {
            WelcomeAndAuthScreen(
                onGoogleAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    scope.launch {
                        guestStore.setGuestMode(true)
                    }
                }
            )
        }
    }
}
