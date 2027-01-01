package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PendingSignupMetadata
import com.example.core.UiState
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.signOutFromVyora
import com.example.data.model.LiveEvent
import com.example.data.model.MysteryCase
import com.example.data.model.UniversePortalItem
import com.example.data.model.UniverseZone
import com.example.data.model.UserProfile
import com.example.data.repository.ExpansionRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.UniverseRepository
import com.example.data.repository.VyoraAdminRepository
import com.example.data.repository.VyoraAiRepository
import com.example.data.repository.VyoraRepository
import com.example.ui.components.CosmicBackground
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LiveEventRoomScreen
import com.example.ui.screens.LivingUniverseMapScreen
import com.example.ui.screens.MarketplaceAndBillingScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.MysteryCasePlayScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PortalEntryScreen
import com.example.ui.screens.PortalMiniGameScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupWizardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SocialFeedScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UniverseDiscoveryScreen
import com.example.ui.screens.UniverseHomeScreen
import com.example.ui.screens.VirtualLifeScreen
import com.example.core.VyoraNotificationHelper
import com.example.ui.screens.WorldDetailsScreen
import com.example.ui.screens.WorldMultiplayerRoomScreen
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NebulaMutedText
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VyoraTheme
import com.example.viewmodel.AdminAccessState
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.ExpansionViewModel
import com.example.viewmodel.SocialViewModel
import com.example.viewmodel.UniverseViewModel
import com.example.viewmodel.VyoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    UNIVERSE("Universe", Icons.Rounded.Public, Icons.Outlined.Public),
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    CREATE("Create", Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline),
    MISSIONS("Missions", Icons.Rounded.Flag, Icons.Outlined.Flag),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
}

private enum class SecondaryRoute {
    NONE, VIRTUAL_LIFE, CHAT, SOCIAL_FEED, SETTINGS, NOTIFICATIONS, ADMIN_PORTAL,
    UNIVERSE_MAP, UNIVERSE_DISCOVERY, WORLD_DETAILS, PORTAL_ENTRY, WORLD_MULTIPLAYER_ROOM,
    MYSTERY_PLAY, PORTAL_MINIGAME, EVENT_ROOM, MARKETPLACE_STORE
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Wire App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge full-bleed dark universe canvas
        enableEdgeToEdge()

        setContent {
            VyoraTheme {
                VyoraRootApp()
            }
        }
    }
}

@Composable
private fun VyoraRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var onboardingDone by rememberSaveable { mutableStateOf(false) }
    var pendingSignupMeta by remember { mutableStateOf<PendingSignupMetadata?>(null) }

    val auth = remember(context) {
        val ready = FirebaseApp.getApps(context).isNotEmpty() ||
            runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
        if (ready) runCatching { Firebase.auth }.getOrNull() else null
    }
    if (auth == null) {
        CosmicBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = CyanHighlight,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.config_required_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.config_required_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NebulaMutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                )
            }
        }
        return
    }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { onboardingDone = true },
                onUnauthenticated = {},
                scope = scope
            )
        } else {
            onboardingDone = true
        }
    }

    val user = currentUser
    when {
        showSplash -> SplashScreen(onFinished = { showSplash = false })
        user == null && !onboardingDone -> OnboardingScreen(onComplete = { onboardingDone = true })
        user == null -> AuthScreen(
            onSignupMetaReady = { pendingSignupMeta = it },
            onAuthSuccess = { onboardingDone = true }
        )
        else -> {
            key(user.uid) {
                AuthenticatedVyoraShell(
                    user = user,
                    signupMeta = pendingSignupMeta,
                    onSignOut = {
                        pendingSignupMeta = null
                        signOutFromVyora(credentialManager, scope)
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedVyoraShell(
    user: FirebaseUser,
    signupMeta: PendingSignupMetadata?,
    onSignOut: () -> Unit
) {
    val vyoraViewModel: VyoraViewModel = viewModel(
        key = "vyora_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                VyoraViewModel(
                    repository = VyoraRepository(db),
                    aiRepository = VyoraAiRepository(),
                    currentUserId = user.uid,
                    user = user,
                    signupMeta = signupMeta
                )
            }
        }
    )

    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AdminViewModel(VyoraAdminRepository(db))
            }
        }
    )

    val socialViewModel: SocialViewModel = viewModel(
        key = "social_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SocialViewModel(SocialRepository(db), user.uid)
            }
        }
    )

    val universeViewModel: UniverseViewModel = viewModel(
        key = "universe_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                UniverseViewModel(UniverseRepository(db), user.uid)
            }
        }
    )

    val expansionViewModel: ExpansionViewModel = viewModel(
        key = "expansion_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ExpansionViewModel(ExpansionRepository(db), user.uid)
            }
        }
    )
    val appContext = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember(appContext) {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    val adminAccessState by adminViewModel.accessState.collectAsStateWithLifecycle()
    val isVerifiedAdmin = adminAccessState is AdminAccessState.Authorized
    LaunchedEffect(user.uid) {
        adminViewModel.verifyAccess()
    }

    // Real lifecycle-backed online presence tracking
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, socialViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> socialViewModel.setOnline(true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> socialViewModel.setOnline(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            socialViewModel.setOnline(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val accountState by vyoraViewModel.userAccount.collectAsStateWithLifecycle()
    val profileState by vyoraViewModel.userProfile.collectAsStateWithLifecycle()
    val publicWorlds by vyoraViewModel.publicWorlds.collectAsStateWithLifecycle()
    val myWorlds by vyoraViewModel.myWorlds.collectAsStateWithLifecycle()
    val characters by vyoraViewModel.publicCharacters.collectAsStateWithLifecycle()
    val aiCreations by vyoraViewModel.myAiCreations.collectAsStateWithLifecycle()
    val creatorItems by vyoraViewModel.creatorItems.collectAsStateWithLifecycle()
    val missions by vyoraViewModel.missions.collectAsStateWithLifecycle()
    val mysteries by vyoraViewModel.mysteryCases.collectAsStateWithLifecycle()
    val marketplace by vyoraViewModel.marketplace.collectAsStateWithLifecycle()
    val liveEvents by vyoraViewModel.liveEvents.collectAsStateWithLifecycle()
    val notifications by vyoraViewModel.notifications.collectAsStateWithLifecycle()
    val avatars by vyoraViewModel.avatars.collectAsStateWithLifecycle()
    val publicProfiles by vyoraViewModel.publicProfiles.collectAsStateWithLifecycle()
    val friendships by vyoraViewModel.friendships.collectAsStateWithLifecycle()
    val conversations by vyoraViewModel.conversations.collectAsStateWithLifecycle()
    val aiState by vyoraViewModel.aiState.collectAsStateWithLifecycle()
    val companionState by vyoraViewModel.companionState.collectAsStateWithLifecycle()
    val usernameStatus by vyoraViewModel.usernameStatus.collectAsStateWithLifecycle()
    val emailVerified by vyoraViewModel.emailVerified.collectAsStateWithLifecycle()
    val verificationBusy by vyoraViewModel.verificationBusy.collectAsStateWithLifecycle()
    val isBusy by vyoraViewModel.actionBusy.collectAsStateWithLifecycle()
    val toastMessage by vyoraViewModel.toastMessage.collectAsStateWithLifecycle()

    val socialBlocks by socialViewModel.myBlocks.collectAsStateWithLifecycle()
    val socialPresence by socialViewModel.visiblePresence.collectAsStateWithLifecycle()
    val sharePresenceEnabled by socialViewModel.sharePresenceEnabled.collectAsStateWithLifecycle()
    val publicPosts by socialViewModel.publicPosts.collectAsStateWithLifecycle()
    val myPosts by socialViewModel.myPosts.collectAsStateWithLifecycle()
    val myLikes by socialViewModel.myLikes.collectAsStateWithLifecycle()
    val mySavedPosts by socialViewModel.mySavedPosts.collectAsStateWithLifecycle()
    val socialBusy by socialViewModel.actionBusy.collectAsStateWithLifecycle()
    val socialToast by socialViewModel.toastMessage.collectAsStateWithLifecycle()

    val universeCategories by universeViewModel.categories.collectAsStateWithLifecycle()
    val publicCreatorWorlds by universeViewModel.publicCreatorWorlds.collectAsStateWithLifecycle()
    val universeVisits by universeViewModel.myVisits.collectAsStateWithLifecycle()
    val universeFavorites by universeViewModel.myFavorites.collectAsStateWithLifecycle()
    val myAccessRequests by universeViewModel.myAccessRequests.collectAsStateWithLifecycle()
    val incomingAccessRequests by universeViewModel.incomingAccessRequests.collectAsStateWithLifecycle()
    val activeWorldSession by universeViewModel.activeSession.collectAsStateWithLifecycle()
    val universeBusy by universeViewModel.busy.collectAsStateWithLifecycle()
    val universeToast by universeViewModel.toastMessage.collectAsStateWithLifecycle()

    val myMysteryProgress by expansionViewModel.myMysteryProgress.collectAsStateWithLifecycle()
    val myOrders by expansionViewModel.myOrders.collectAsStateWithLifecycle()
    val myOwnedItems by expansionViewModel.myOwnedItems.collectAsStateWithLifecycle()
    val expansionBusy by expansionViewModel.busy.collectAsStateWithLifecycle()
    val expansionToast by expansionViewModel.toastMessage.collectAsStateWithLifecycle()
    val solvedMysteryIds = remember(myMysteryProgress) {
        (myMysteryProgress as? UiState.Success)?.data
            ?.filter { it.status == "SOLVED" }
            ?.map { it.caseId }
            ?.toSet()
            .orEmpty()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vyoraViewModel.clearToast()
        }
    }
    LaunchedEffect(socialToast) {
        val msg = socialToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            socialViewModel.clearToast()
        }
    }
    LaunchedEffect(universeToast) {
        val msg = universeToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            universeViewModel.clearToast()
        }
    }
    LaunchedEffect(expansionToast) {
        val msg = expansionToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            expansionViewModel.clearToast()
        }
    }

    // System notification channel, device registration & real-time local tray alert dispatch
    val seenNotifIds = remember(user.uid) { mutableSetOf<String>() }
    var notifBaselineLoaded by remember(user.uid) { mutableStateOf(false) }
    LaunchedEffect(user.uid) {
        VyoraNotificationHelper.createChannel(appContext)
        val enabled = VyoraNotificationHelper.isPushPreferenceEnabled(appContext) &&
            VyoraNotificationHelper.hasNotificationPermission(appContext)
        VyoraNotificationHelper.syncFcmToken(appContext, db, user.uid, enabled)
    }
    LaunchedEffect(notifications) {
        val list = (notifications as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!notifBaselineLoaded) {
            list.forEach { seenNotifIds.add(it.id) }
            notifBaselineLoaded = true
        } else {
            list.filter { !it.read && it.id !in seenNotifIds }.forEach { notif ->
                seenNotifIds.add(notif.id)
                VyoraNotificationHelper.showAlert(appContext, notif.id, notif.title, notif.body)
            }
        }
    }

    val account = (accountState as? UiState.Success)?.data
    val profile = (profileState as? UiState.Success)?.data
    val needsProfileSetup = account != null && (!account.profileCompleted || !account.onboardingCompleted)

    if (needsProfileSetup) {
        ProfileSetupWizardScreen(
            initialDisplayName = signupMeta?.fullName?.takeIf { it.isNotBlank() }
                ?: user.displayName
                ?: account.displayName,
            initialUsername = signupMeta?.username.orEmpty(),
            usernameStatus = usernameStatus,
            isSaving = isBusy,
            onCheckUsername = { vyoraViewModel.checkUsernameAvailability(it) },
            onSave = { handle, displayName, archetype, bio, photoUrl, avatarId, theme, interests, visibility, friendPref, discovery ->
                vyoraViewModel.saveProfileWizard(
                    handle = handle,
                    displayName = displayName,
                    archetype = archetype,
                    bio = bio,
                    photoUrl = photoUrl,
                    avatarId = avatarId,
                    profileTheme = theme,
                    interests = interests,
                    profileVisibility = visibility,
                    friendRequestPreference = friendPref,
                    discoveryEnabled = discovery
                )
            }
        )
        return
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.UNIVERSE) }
    var secondaryRoute by rememberSaveable { mutableStateOf(SecondaryRoute.NONE) }
    var selectedPortal by remember { mutableStateOf<UniversePortalItem?>(null) }
    var selectedMystery by remember { mutableStateOf<MysteryCase?>(null) }
    var selectedEvent by remember { mutableStateOf<LiveEvent?>(null) }
    var miniGameWorldId by rememberSaveable { mutableStateOf("global_arcade") }
    var miniGameWorldTitle by rememberSaveable { mutableStateOf("Cosmic Arcade") }
    var discoveryInitialZone by remember { mutableStateOf<UniverseZone?>(null) }
    var detailsReturnRoute by rememberSaveable { mutableStateOf(SecondaryRoute.UNIVERSE_MAP) }
    var expansionReturnRoute by rememberSaveable { mutableStateOf(SecondaryRoute.NONE) }

    CosmicBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && secondaryRoute == SecondaryRoute.NONE) {
                        NavigationBar(
                            containerColor = ObsidianSurface.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanHighlight,
                                        selectedTextColor = CyanHighlight,
                                        indicatorColor = ElectricViolet.copy(alpha = 0.28f),
                                        unselectedIconColor = NebulaMutedText,
                                        unselectedTextColor = NebulaMutedText
                                    )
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
                    if (useRail && secondaryRoute == SecondaryRoute.NONE) {
                        NavigationRail(containerColor = ObsidianSurface.copy(alpha = 0.92f)) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyanHighlight,
                                        selectedTextColor = CyanHighlight,
                                        indicatorColor = ElectricViolet.copy(alpha = 0.28f),
                                        unselectedIconColor = NebulaMutedText,
                                        unselectedTextColor = NebulaMutedText
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (secondaryRoute) {
                            SecondaryRoute.VIRTUAL_LIFE -> VirtualLifeScreen(
                                avatarsState = avatars,
                                creatorItemsState = creatorItems,
                                marketplaceState = marketplace,
                                myWorldsState = myWorlds,
                                isBusy = isBusy,
                                onSaveAvatar = { n, s, h -> vyoraViewModel.saveAvatar(n, s, h) },
                                onOpenCreate = {
                                    secondaryRoute = SecondaryRoute.NONE
                                    currentTab = MainTab.CREATE
                                },
                                onBack = { secondaryRoute = SecondaryRoute.NONE }
                            )

                            SecondaryRoute.CHAT -> ChatScreen(
                                currentUserId = user.uid,
                                currentUserName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer",
                                conversationsState = conversations,
                                friendshipsState = friendships,
                                publicProfilesState = publicProfiles,
                                blocksState = socialBlocks,
                                presenceState = socialPresence,
                                sharePresenceEnabled = sharePresenceEnabled,
                                onToggleSharePresence = { socialViewModel.toggleSharePresence(it) },
                                observeMessages = { cid -> vyoraViewModel.observeMessages(cid) },
                                fetchMediaAsset = { assetId -> expansionViewModel.fetchMediaAsset(assetId) },
                                onUploadImage = { uri, onUploaded ->
                                    expansionViewModel.uploadImage(appContext, uri, "CHAT", 1080, onUploaded)
                                },
                                onUploadVoice = { path, dur, onUploaded ->
                                    expansionViewModel.uploadVoiceNote(path, dur, onUploaded)
                                },
                                onAcceptFriend = { fr ->
                                    socialViewModel.acceptFriendRequest(fr, profile?.displayName?.ifBlank { profile.handle } ?: "Explorer")
                                },
                                onRemoveOrCancelFriend = { id, msg ->
                                    socialViewModel.removeOrCancelFriendship(id, msg)
                                },
                                onAddFriend = { uid ->
                                    socialViewModel.sendFriendRequest(uid, profile?.displayName?.ifBlank { profile.handle } ?: "Explorer")
                                },
                                onBlockUser = { uid, label -> socialViewModel.blockUser(uid, label) },
                                onUnblockUser = { uid, label -> socialViewModel.unblockUser(uid, label) },
                                onCreateConversation = { t, other, cb ->
                                    socialViewModel.openOrCreateDirectChat(t, other, cb)
                                },
                                onCreateGroup = { title, desc, members, cb ->
                                    socialViewModel.createGroupChat(
                                        title,
                                        desc,
                                        members,
                                        profile?.displayName?.ifBlank { profile.handle } ?: "Explorer",
                                        cb
                                    )
                                },
                                onUpdateGroupMembers = { convo, members, newTitle ->
                                    socialViewModel.updateGroupMembers(convo, members, newTitle)
                                },
                                onLeaveGroup = { convo, onLeft ->
                                    socialViewModel.leaveGroup(convo, onLeft)
                                },
                                onSendMessage = { convo, body, type, dur, mediaAssetId, replyTo ->
                                    socialViewModel.sendEnhancedMessage(
                                        convo,
                                        body,
                                        type,
                                        dur,
                                        mediaAssetId,
                                        replyTo,
                                        profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                    )
                                },
                                onSetTyping = { cid, typing -> socialViewModel.setTyping(cid, typing) },
                                onMarkRead = { cid, msgs -> socialViewModel.markMessagesRead(cid, msgs) },
                                onToggleReaction = { cid, msg, emoji -> socialViewModel.toggleReaction(cid, msg, emoji) },
                                onDeleteForSelf = { cid, mid -> socialViewModel.deleteMessageForSelf(cid, mid) },
                                onDeleteForEveryone = { cid, mid -> socialViewModel.deleteMessageForEveryone(cid, mid) },
                                onReport = { type, id, reason -> vyoraViewModel.submitReport(type, id, reason) },
                                onBack = { secondaryRoute = SecondaryRoute.NONE }
                            )

                            SecondaryRoute.SOCIAL_FEED -> SocialFeedScreen(
                                currentUserId = user.uid,
                                profile = profile,
                                publicPostsState = publicPosts,
                                myPostsState = myPosts,
                                myLikesState = myLikes,
                                mySavedState = mySavedPosts,
                                isBusy = socialBusy || expansionBusy,
                                observeComments = { postId -> socialViewModel.observeComments(postId) },
                                fetchMediaAsset = { assetId -> expansionViewModel.fetchMediaAsset(assetId) },
                                onUploadImage = { uri, onUploaded ->
                                    expansionViewModel.uploadImage(appContext, uri, "FEED", 1080, onUploaded)
                                },
                                onCreatePost = { name, handle, arch, type, content, refTitle, vis, mediaAssetId, onDone ->
                                    socialViewModel.createPost(name, handle, arch, type, content, refTitle, vis, mediaAssetId, onDone)
                                },
                                onEditPost = { pid, content, vis, onDone ->
                                    socialViewModel.editOwnPost(pid, content, vis, onDone)
                                },
                                onDeletePost = { pid -> socialViewModel.deleteOwnPost(pid) },
                                onToggleLike = { post, name -> socialViewModel.toggleLike(post, name) },
                                onAddComment = { post, name, handle, body, parentId, onDone ->
                                    socialViewModel.addComment(post, name, handle, body, parentId, onDone)
                                },
                                onSharePost = { pid -> socialViewModel.sharePost(pid) },
                                onToggleSave = { pid -> socialViewModel.toggleSavePost(pid) },
                                onReportPost = { pid, reason -> vyoraViewModel.submitReport("post", pid, reason) },
                                onSubmitAppeal = { reason, onDone -> socialViewModel.submitAppeal(reason, onDone) },
                                onBack = { secondaryRoute = SecondaryRoute.NONE }
                            )

                            SecondaryRoute.SETTINGS -> SettingsScreen(
                                accountEmail = user.email,
                                currentHandle = profile?.handle,
                                emailVerified = emailVerified,
                                phoneVerified = account?.phoneVerified == true,
                                verificationBusy = verificationBusy,
                                isVerifiedAdmin = isVerifiedAdmin,
                                membershipTier = account?.membershipTier ?: "FREE",
                                creditsBalance = account?.creditsBalance ?: 0L,
                                onSendVerificationEmail = { vyoraViewModel.sendVerificationEmail() },
                                onRefreshVerificationStatus = { vyoraViewModel.refreshEmailVerification() },
                                onDeleteAccount = { handle ->
                                    vyoraViewModel.deleteMyAccount(handle) { onSignOut() }
                                },
                                onTogglePushAlerts = { enabled ->
                                    scope.launch {
                                        VyoraNotificationHelper.syncFcmToken(appContext, db, user.uid, enabled)
                                    }
                                },
                                onBack = { secondaryRoute = SecondaryRoute.NONE },
                                onOpenAdminPortal = { secondaryRoute = SecondaryRoute.ADMIN_PORTAL },
                                onSignOut = onSignOut
                            )

                            SecondaryRoute.NOTIFICATIONS -> NotificationsScreen(
                                notificationsState = notifications,
                                onBack = { secondaryRoute = SecondaryRoute.NONE },
                                onMarkRead = { vyoraViewModel.markNotificationRead(it) },
                                onDelete = { vyoraViewModel.deleteNotification(it) }
                            )

                            SecondaryRoute.ADMIN_PORTAL -> AdminPortalScreen(
                                adminViewModel = adminViewModel,
                                onBack = { secondaryRoute = SecondaryRoute.NONE },
                                onSignOut = onSignOut
                            )

                            SecondaryRoute.UNIVERSE_MAP -> LivingUniverseMapScreen(
                                currentUserId = user.uid,
                                currentUserName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer",
                                publicWorldsState = publicWorlds,
                                myWorldsState = myWorlds,
                                creatorWorldsState = publicCreatorWorlds,
                                mysteriesState = mysteries,
                                missionsState = missions,
                                eventsState = liveEvents,
                                charactersState = characters,
                                publicProfilesState = publicProfiles,
                                friendshipsState = friendships,
                                favoritesState = universeFavorites,
                                onOpenPortalDetails = { portal ->
                                    selectedPortal = portal
                                    detailsReturnRoute = SecondaryRoute.UNIVERSE_MAP
                                    secondaryRoute = SecondaryRoute.WORLD_DETAILS
                                },
                                onOpenDiscovery = { zone ->
                                    discoveryInitialZone = zone
                                    secondaryRoute = SecondaryRoute.UNIVERSE_DISCOVERY
                                },
                                onCreatePersonalWorld = { title, theme, category, desc, rules, vis ->
                                    universeViewModel.createWorld(title, theme, category, desc, "Cosmic Glow", rules, vis)
                                },
                                onInviteFriend = { recipientUid, senderName, worldTitle ->
                                    universeViewModel.inviteFriend(recipientUid, senderName, worldTitle)
                                },
                                onBack = { secondaryRoute = SecondaryRoute.NONE }
                            )

                            SecondaryRoute.UNIVERSE_DISCOVERY -> UniverseDiscoveryScreen(
                                currentUserId = user.uid,
                                userInterests = profile?.interests.orEmpty(),
                                initialZone = discoveryInitialZone,
                                publicWorldsState = publicWorlds,
                                myWorldsState = myWorlds,
                                creatorWorldsState = publicCreatorWorlds,
                                categoriesState = universeCategories,
                                mysteriesState = mysteries,
                                missionsState = missions,
                                eventsState = liveEvents,
                                charactersState = characters,
                                publicProfilesState = publicProfiles,
                                friendshipsState = friendships,
                                visitsState = universeVisits,
                                favoritesState = universeFavorites,
                                incomingRequestsState = incomingAccessRequests,
                                onOpenPortal = { portal ->
                                    selectedPortal = portal
                                    detailsReturnRoute = SecondaryRoute.UNIVERSE_DISCOVERY
                                    secondaryRoute = SecondaryRoute.WORLD_DETAILS
                                },
                                onSubmitCreatorWorld = { title, cat, desc, rules, price, vis ->
                                    universeViewModel.submitCreatorWorld(title, cat, desc, rules, price, vis)
                                },
                                onRespondAccessRequest = { reqId, status ->
                                    universeViewModel.respondAccessRequest(reqId, status)
                                },
                                onBack = { secondaryRoute = SecondaryRoute.UNIVERSE_MAP }
                            )

                            SecondaryRoute.WORLD_DETAILS -> {
                                val portal = selectedPortal
                                if (portal == null) {
                                    secondaryRoute = SecondaryRoute.UNIVERSE_MAP
                                } else {
                                    val favList = (universeFavorites as? UiState.Success)?.data.orEmpty()
                                    val reqList = (myAccessRequests as? UiState.Success)?.data.orEmpty()
                                    val worldId = portal.sourceWorld?.id ?: portal.id
                                    val displayName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                    WorldDetailsScreen(
                                        portal = portal,
                                        currentUserId = user.uid,
                                        currentUserName = displayName,
                                        isFavorite = favList.any { it.worldId == worldId },
                                        myAccessRequests = reqList,
                                        participantsFlow = universeViewModel.observeParticipants(worldId),
                                        isBusy = universeBusy,
                                        onToggleFavorite = { id, title, cat, isDoc ->
                                            universeViewModel.toggleFavorite(id, title, cat, isDoc)
                                        },
                                        onEnterWorld = {
                                            universeViewModel.enterWorld(
                                                worldId = worldId,
                                                worldTitle = portal.title,
                                                category = portal.zone.id,
                                                displayName = displayName,
                                                isVirtualWorldDoc = portal.sourceWorld != null
                                            ) {
                                                secondaryRoute = SecondaryRoute.PORTAL_ENTRY
                                            }
                                        },
                                        onOpenMystery = { m ->
                                            selectedMystery = m
                                            expansionReturnRoute = SecondaryRoute.WORLD_DETAILS
                                            secondaryRoute = SecondaryRoute.MYSTERY_PLAY
                                        },
                                        onOpenEventRoom = { ev ->
                                            selectedEvent = ev
                                            expansionReturnRoute = SecondaryRoute.WORLD_DETAILS
                                            secondaryRoute = SecondaryRoute.EVENT_ROOM
                                        },
                                        onRequestAccess = { world, msg ->
                                            universeViewModel.requestAccess(world, displayName, msg)
                                        },
                                        onUpdateWorldSettings = { id, t, d, r, v, c ->
                                            universeViewModel.updateWorldSettings(id, t, d, r, v, c)
                                        },
                                        onReport = { type, id, reason ->
                                            vyoraViewModel.submitReport(type, id, reason)
                                        },
                                        onBack = { secondaryRoute = detailsReturnRoute }
                                    )
                                }
                            }

                            SecondaryRoute.PORTAL_ENTRY -> {
                                val portal = selectedPortal
                                val session = activeWorldSession
                                if (portal == null || session == null) {
                                    secondaryRoute = SecondaryRoute.UNIVERSE_MAP
                                } else {
                                    val frList = (friendships as? UiState.Success)?.data.orEmpty()
                                    val profMap = (publicProfiles as? UiState.Success)?.data.orEmpty().associateBy { it.userId }
                                    val friendProfiles = frList.filter { it.status == "ACCEPTED" }.mapNotNull { fr ->
                                        val other = if (fr.requesterId == user.uid) fr.recipientId else fr.requesterId
                                        profMap[other] ?: UserProfile(userId = other, displayName = "Explorer ${other.take(6)}", handle = other.take(6))
                                    }
                                    val displayName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                    PortalEntryScreen(
                                        portal = portal,
                                        session = session,
                                        participantsFlow = universeViewModel.observeParticipants(session.worldId),
                                        friends = friendProfiles,
                                        currentUserName = displayName,
                                        onInviteFriend = { fUid, wTitle ->
                                            universeViewModel.inviteFriend(fUid, displayName, wTitle)
                                        },
                                        onEnterLiveWorld = {
                                            secondaryRoute = SecondaryRoute.WORLD_MULTIPLAYER_ROOM
                                        },
                                        onPlayMiniGame = {
                                            miniGameWorldId = session.worldId
                                            miniGameWorldTitle = portal.title
                                            secondaryRoute = SecondaryRoute.PORTAL_MINIGAME
                                        },
                                        onExitWorld = {
                                            universeViewModel.exitActiveWorld {
                                                secondaryRoute = SecondaryRoute.WORLD_DETAILS
                                            }
                                        }
                                    )
                                }
                            }

                            SecondaryRoute.WORLD_MULTIPLAYER_ROOM -> {
                                val portal = selectedPortal
                                val session = activeWorldSession
                                if (portal == null || session == null) {
                                    secondaryRoute = SecondaryRoute.UNIVERSE_MAP
                                } else {
                                    val displayName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                    val archetype = profile?.archetype?.ifBlank { "Explorer" } ?: "Explorer"
                                    WorldMultiplayerRoomScreen(
                                        portal = portal,
                                        worldId = session.worldId,
                                        currentUserId = user.uid,
                                        currentUserName = displayName,
                                        currentArchetype = archetype,
                                        positionsFlow = expansionViewModel.observeWorldPositions(session.worldId),
                                        onSyncPosition = { x, y, hex, emote ->
                                            expansionViewModel.updateWorldPosition(session.worldId, displayName, archetype, x, y, hex, emote)
                                        },
                                        onLeavePosition = {
                                            expansionViewModel.leaveWorldPosition(session.worldId)
                                        },
                                        onPlayMiniGame = {
                                            miniGameWorldId = session.worldId
                                            miniGameWorldTitle = portal.title
                                            secondaryRoute = SecondaryRoute.PORTAL_MINIGAME
                                        },
                                        onBack = { secondaryRoute = SecondaryRoute.PORTAL_ENTRY }
                                    )
                                }
                            }

                            SecondaryRoute.MYSTERY_PLAY -> {
                                val m = selectedMystery
                                if (m == null) {
                                    secondaryRoute = expansionReturnRoute
                                } else {
                                    val saved = (myMysteryProgress as? UiState.Success)?.data
                                        ?.firstOrNull { it.caseId == m.id }
                                    MysteryCasePlayScreen(
                                        mysteryCase = m,
                                        savedProgress = saved,
                                        onSaveProgress = { caseId, clues, hyp, att, status ->
                                            expansionViewModel.saveMysteryProgress(caseId, clues, hyp, att, status)
                                        },
                                        onBack = { secondaryRoute = expansionReturnRoute }
                                    )
                                }
                            }

                            SecondaryRoute.PORTAL_MINIGAME -> {
                                val displayName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                PortalMiniGameScreen(
                                    worldId = miniGameWorldId,
                                    worldTitle = miniGameWorldTitle,
                                    currentUserName = displayName,
                                    leaderboardFlow = expansionViewModel.observeLeaderboard(miniGameWorldId),
                                    onSaveScore = { name, wId, score, dur ->
                                        expansionViewModel.submitMiniGameScore(name, wId, score, dur)
                                    },
                                    onBack = {
                                        secondaryRoute = if (activeWorldSession != null) {
                                            SecondaryRoute.PORTAL_ENTRY
                                        } else {
                                            SecondaryRoute.NONE
                                        }
                                    }
                                )
                            }

                            SecondaryRoute.EVENT_ROOM -> {
                                val ev = selectedEvent
                                if (ev == null) {
                                    secondaryRoute = expansionReturnRoute
                                } else {
                                    val displayName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                    LiveEventRoomScreen(
                                        event = ev,
                                        currentUserId = user.uid,
                                        currentUserName = displayName,
                                        rsvpsFlow = expansionViewModel.observeEventRsvps(ev.id),
                                        messagesFlow = expansionViewModel.observeEventMessages(ev.id),
                                        onSetRsvp = { status ->
                                            expansionViewModel.setEventRsvp(ev.id, displayName, status)
                                        },
                                        onSendMessage = { body ->
                                            expansionViewModel.sendEventMessage(ev.id, displayName, body)
                                        },
                                        onBack = { secondaryRoute = expansionReturnRoute }
                                    )
                                }
                            }

                            SecondaryRoute.MARKETPLACE_STORE -> {
                                val displayName = profile?.displayName?.ifBlank { profile.handle } ?: "Explorer"
                                MarketplaceAndBillingScreen(
                                    currentUserName = displayName,
                                    membershipTier = account?.membershipTier ?: "FREE",
                                    creditsBalance = account?.creditsBalance ?: 0L,
                                    marketplaceState = marketplace,
                                    ownedItemsState = myOwnedItems,
                                    ordersState = myOrders,
                                    isBusy = expansionBusy,
                                    onClaimFree = { item -> expansionViewModel.claimFreeItem(item) },
                                    onSubmitOrder = { kind, itemId, title, cat, credits, cents, paymentRef ->
                                        expansionViewModel.submitOrder(displayName, kind, itemId, title, cat, credits, cents, paymentRef)
                                    },
                                    onToggleEquipped = { owned -> expansionViewModel.toggleEquipped(owned) },
                                    onBack = { secondaryRoute = expansionReturnRoute }
                                )
                            }

                            SecondaryRoute.NONE -> when (currentTab) {
                                MainTab.UNIVERSE -> UniverseHomeScreen(
                                    currentUserId = user.uid,
                                    accountState = accountState,
                                    profileState = profileState,
                                    worldsState = publicWorlds,
                                    eventsState = liveEvents,
                                    missionsState = missions,
                                    mysteriesState = mysteries,
                                    friendshipsState = friendships,
                                    publicProfilesState = publicProfiles,
                                    notificationsState = notifications,
                                    onOpenCreate = { currentTab = MainTab.CREATE },
                                    onOpenDiscover = { currentTab = MainTab.DISCOVER },
                                    onOpenMissions = { currentTab = MainTab.MISSIONS },
                                    onOpenVirtualLife = { secondaryRoute = SecondaryRoute.VIRTUAL_LIFE },
                                    onOpenChat = { secondaryRoute = SecondaryRoute.CHAT },
                                    onOpenSocialFeed = { secondaryRoute = SecondaryRoute.SOCIAL_FEED },
                                    onOpenUniverseMap = { secondaryRoute = SecondaryRoute.UNIVERSE_MAP },
                                    solvedMysteryIds = solvedMysteryIds,
                                    onOpenMystery = { m ->
                                        selectedMystery = m
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.MYSTERY_PLAY
                                    },
                                    onOpenEventRoom = { ev ->
                                        selectedEvent = ev
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.EVENT_ROOM
                                    },
                                    onOpenMarketplace = {
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.MARKETPLACE_STORE
                                    },
                                    onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                    onOpenSettings = { secondaryRoute = SecondaryRoute.SETTINGS }
                                )

                                MainTab.DISCOVER -> DiscoverScreen(
                                    currentUserId = user.uid,
                                    currentUserInterests = profile?.interests.orEmpty(),
                                    worldsState = publicWorlds,
                                    publicProfilesState = publicProfiles,
                                    friendshipsState = friendships,
                                    charactersState = characters,
                                    mysteriesState = mysteries,
                                    marketplaceState = marketplace,
                                    eventsState = liveEvents,
                                    blocksState = socialBlocks,
                                    presenceState = socialPresence,
                                    companionChatState = companionState,
                                    onChatCompanion = { comp, msg ->
                                        vyoraViewModel.chatWithCompanion(comp, msg)
                                    },
                                    onResetCompanionChat = { vyoraViewModel.resetCompanionChat() },
                                    onAddFriend = { uid ->
                                        socialViewModel.sendFriendRequest(uid, profile?.displayName?.ifBlank { profile.handle } ?: "Explorer")
                                    },
                                    onMessageUser = { title, otherUid ->
                                        socialViewModel.openOrCreateDirectChat(title, otherUid) {
                                            secondaryRoute = SecondaryRoute.CHAT
                                        }
                                    },
                                    onBlockUser = { uid, label -> socialViewModel.blockUser(uid, label) },
                                    onReport = { type, id, reason ->
                                        vyoraViewModel.submitReport(type, id, reason)
                                    },
                                    solvedMysteryIds = solvedMysteryIds,
                                    onOpenMystery = { m ->
                                        selectedMystery = m
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.MYSTERY_PLAY
                                    },
                                    onOpenEventRoom = { ev ->
                                        selectedEvent = ev
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.EVENT_ROOM
                                    },
                                    onOpenMarketplace = {
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.MARKETPLACE_STORE
                                    },
                                    onOpenSocialFeed = { secondaryRoute = SecondaryRoute.SOCIAL_FEED },
                                    onOpenCreate = { currentTab = MainTab.CREATE }
                                )

                                MainTab.CREATE -> CreateScreen(
                                    aiState = aiState,
                                    myCreationsState = aiCreations,
                                    myCreatorItemsState = creatorItems,
                                    isBusy = isBusy,
                                    onGenerateAi = { type, prompt ->
                                        vyoraViewModel.generateWithAi(type, prompt)
                                    },
                                    onSaveAiBlueprint = { type, prompt, bp, publish ->
                                        vyoraViewModel.saveAiBlueprint(type, prompt, bp, publish)
                                    },
                                    onResetAi = { vyoraViewModel.resetAiState() },
                                    onSubmitCreatorItem = { t, c, d, p ->
                                        vyoraViewModel.submitCreatorItem(t, c, d, p)
                                    }
                                )

                                MainTab.MISSIONS -> MissionsScreen(
                                    currentUserId = user.uid,
                                    missionsState = missions,
                                    mysteriesState = mysteries,
                                    publicProfilesState = publicProfiles,
                                    solvedMysteryIds = solvedMysteryIds,
                                    onOpenMystery = { m ->
                                        selectedMystery = m
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.MYSTERY_PLAY
                                    },
                                    onCreateMission = { t, d, c, diff, xp, cr ->
                                        vyoraViewModel.createMission(t, d, c, diff, xp, cr)
                                    },
                                    onCompleteMission = { vyoraViewModel.completeMission(it) }
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    accountState = accountState,
                                    profileState = profileState,
                                    avatarsState = avatars,
                                    creationsState = aiCreations,
                                    myWorldsState = myWorlds,
                                    creatorItemsState = creatorItems,
                                    friendshipsState = friendships,
                                    emailVerified = emailVerified,
                                    isVerifiedAdmin = isVerifiedAdmin,
                                    onUpdateProfile = { h, n, a, b ->
                                        vyoraViewModel.completeProfileSetup(h, n, a, b)
                                    },
                                    fetchMediaAsset = { assetId -> expansionViewModel.fetchMediaAsset(assetId) },
                                    onUploadAvatarPhoto = { uri ->
                                        expansionViewModel.uploadImage(appContext, uri, "PROFILE", 400) { assetId ->
                                            vyoraViewModel.updateProfilePhoto("media:$assetId")
                                        }
                                    },
                                    onOpenVirtualLife = { secondaryRoute = SecondaryRoute.VIRTUAL_LIFE },
                                    onOpenChat = { secondaryRoute = SecondaryRoute.CHAT },
                                    onOpenSocialFeed = { secondaryRoute = SecondaryRoute.SOCIAL_FEED },
                                    onOpenMarketplace = {
                                        expansionReturnRoute = SecondaryRoute.NONE
                                        secondaryRoute = SecondaryRoute.MARKETPLACE_STORE
                                    },
                                    onOpenSettings = { secondaryRoute = SecondaryRoute.SETTINGS },
                                    onOpenNotifications = { secondaryRoute = SecondaryRoute.NOTIFICATIONS },
                                    onOpenAdminPortal = { secondaryRoute = SecondaryRoute.ADMIN_PORTAL }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
