package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.AppLanguage
import com.example.model.UiState
import com.example.ui.components.BotanicalCard
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProductLibraryScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.SkinJournalScreen
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.SkincareViewModel

object AppRoutes {
    const val HOME = "route_home"
    const val ROUTINE = "route_routine"
    const val AI_ASSISTANT = "route_ai_assistant"
    const val SKIN_JOURNAL = "route_skin_journal"
    const val PROFILE = "route_profile"
    const val PRODUCT_LIBRARY = "route_product_library"
    const val EDIT_PROFILE = "route_edit_profile"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDestinationItem(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestinationItem(AppRoutes.ROUTINE, "My Routine", Icons.Filled.Spa, Icons.Outlined.Spa, "nav_routine"),
    NavDestinationItem(AppRoutes.AI_ASSISTANT, "AI Assistant", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
    NavDestinationItem(AppRoutes.SKIN_JOURNAL, "Skin Journal", Icons.Filled.Book, Icons.Outlined.Book, "nav_journal"),
    NavDestinationItem(AppRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun MainAppScaffold(
    skincareViewModel: SkincareViewModel,
    aiViewModel: AiAssistantViewModel,
    isGuestMode: Boolean,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val uiState by skincareViewModel.uiState.collectAsStateWithLifecycle()
    val actionMessage by skincareViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by skincareViewModel.isBusy.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiChatState by aiViewModel.chatState.collectAsStateWithLifecycle()
    val aiPendingPhoto by aiViewModel.pendingPhotoUri.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var dismissedOnboarding by remember { mutableStateOf(false) }
    var aiPrefillPrompt by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            skincareViewModel.clearMessage()
        }
    }

    when (val state = uiState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Loading your skincare space...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                BotanicalCard(modifier = Modifier.widthIn(max = 460.dp)) {
                    Text("Could not load skincare data", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = onSignOut) {
                        Text(if (isGuestMode) "Return to Welcome" else "Sign Out")
                    }
                }
            }
        }

        is UiState.Success -> {
            val data = state.data

            if (!data.profile.onboardingCompleted && !dismissedOnboarding) {
                OnboardingScreen(
                    initialProfile = data.profile,
                    isEditingExisting = false,
                    isSaving = isBusy,
                    onSaveProfile = { updated, regenerate ->
                        skincareViewModel.saveSkinProfile(updated, regenerate) {
                            dismissedOnboarding = true
                        }
                    },
                    onCancelOrSkip = {
                        dismissedOnboarding = true
                    }
                )
                return
            }

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination
            val currentRoute = currentDestination?.route
            val showTopLevelNav = mainDestinations.any { it.route == currentRoute }

            fun navigateToTab(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showTopLevelNav && !useNavigationRail) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                mainDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.testTag)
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
                        if (showTopLevelNav && useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                mainDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(AppRoutes.HOME) {
                                DashboardScreen(
                                    data = data,
                                    isGuestMode = isGuestMode,
                                    onToggleStep = { step ->
                                        skincareViewModel.toggleStepCompletion(step, data.routineSteps)
                                    },
                                    onNavigateToRoutine = { navigateToTab(AppRoutes.ROUTINE) },
                                    onNavigateToAssistant = { prompt ->
                                        if (!prompt.isNullOrBlank()) aiPrefillPrompt = prompt
                                        navigateToTab(AppRoutes.AI_ASSISTANT)
                                    },
                                    onNavigateToProducts = { navController.navigate(AppRoutes.PRODUCT_LIBRARY) },
                                    onNavigateToJournal = { navigateToTab(AppRoutes.SKIN_JOURNAL) },
                                    onNavigateToEditProfile = { navController.navigate(AppRoutes.EDIT_PROFILE) },
                                    onNavigateToSettings = { navigateToTab(AppRoutes.PROFILE) },
                                    onClearDemoData = { skincareViewModel.clearDemoData() }
                                )
                            }

                            composable(AppRoutes.ROUTINE) {
                                RoutineScreen(
                                    data = data,
                                    isBusy = isBusy,
                                    onToggleStep = { step ->
                                        skincareViewModel.toggleStepCompletion(step, data.routineSteps)
                                    },
                                    onSaveStep = { step -> skincareViewModel.saveRoutineStep(step) },
                                    onDeleteStep = { stepId -> skincareViewModel.deleteRoutineStep(stepId) },
                                    onUpdateReminder = { updatedProfile ->
                                        skincareViewModel.updateReminderSettings(updatedProfile)
                                    },
                                    onRegenerateRoutine = { skinType, concerns ->
                                        skincareViewModel.saveSkinProfile(
                                            data.profile.copy(skinType = skinType.label, concerns = concerns),
                                            regenerateRoutine = true
                                        )
                                    }
                                )
                            }

                            composable(AppRoutes.AI_ASSISTANT) {
                                AiAssistantScreen(
                                    data = data,
                                    messages = aiMessages,
                                    chatState = aiChatState,
                                    pendingPhotoUri = aiPendingPhoto,
                                    prefillPrompt = aiPrefillPrompt,
                                    onPrefillConsumed = { aiPrefillPrompt = null },
                                    onLanguageChange = { lang ->
                                        skincareViewModel.updateLanguage(data.profile, lang)
                                    },
                                    onSetPendingPhoto = { uri -> aiViewModel.setPendingPhoto(uri) },
                                    onSendMessage = { prompt, photoUri ->
                                        aiViewModel.sendMessage(
                                            context = context,
                                            prompt = prompt,
                                            profile = data.profile,
                                            routineSteps = data.routineSteps,
                                            products = data.products,
                                            language = AppLanguage.fromRaw(data.profile.language),
                                            photoUriWithConsent = photoUri
                                        )
                                    },
                                    onClearChat = { aiViewModel.clearConversation() }
                                )
                            }

                            composable(AppRoutes.SKIN_JOURNAL) {
                                SkinJournalScreen(
                                    data = data,
                                    onSaveLog = { log, uri -> skincareViewModel.saveProgressLog(log, uri) },
                                    onDeleteLog = { id -> skincareViewModel.deleteProgressLog(id) }
                                )
                            }

                            composable(AppRoutes.PROFILE) {
                                ProfileAndSettingsScreen(
                                    data = data,
                                    isGuestMode = isGuestMode,
                                    onEditProfile = { navController.navigate(AppRoutes.EDIT_PROFILE) },
                                    onOpenProductLibrary = { navController.navigate(AppRoutes.PRODUCT_LIBRARY) },
                                    onUpdateProfile = { updated -> skincareViewModel.updateReminderSettings(updated) },
                                    onUpdateLanguage = { lang -> skincareViewModel.updateLanguage(data.profile, lang) },
                                    onClearDemoData = { skincareViewModel.clearDemoData() },
                                    onClearAllPhotos = { skincareViewModel.clearAllProgressPhotos(data.progressLogs) },
                                    onDeleteAllData = {
                                        skincareViewModel.deleteAllDataAndReset {
                                            if (isGuestMode) onSignOut()
                                        }
                                    },
                                    onSignOut = onSignOut,
                                    onShowMessage = { msg -> skincareViewModel.showMessage(msg) }
                                )
                            }

                            composable(AppRoutes.PRODUCT_LIBRARY) {
                                ProductLibraryScreen(
                                    products = data.products,
                                    onBack = { navController.popBackStack() },
                                    onSaveProduct = { prod -> skincareViewModel.saveProduct(prod) },
                                    onDeleteProduct = { id -> skincareViewModel.deleteProduct(id) },
                                    onAskAiAboutProduct = { prod ->
                                        aiPrefillPrompt = "Please explain these ingredients in ${prod.name} (${prod.category}) for my ${data.profile.skinType} skin, and flag any sensitivities or layering cautions: ${prod.ingredients.ifBlank { prod.name }}"
                                        navController.popBackStack()
                                        navigateToTab(AppRoutes.AI_ASSISTANT)
                                    }
                                )
                            }

                            composable(AppRoutes.EDIT_PROFILE) {
                                OnboardingScreen(
                                    initialProfile = data.profile,
                                    isEditingExisting = true,
                                    isSaving = isBusy,
                                    onSaveProfile = { updated, regenerate ->
                                        skincareViewModel.saveSkinProfile(updated, regenerate) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onCancelOrSkip = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
