package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AdoptionPetReport
import com.example.data.model.LostPetReport
import com.example.data.model.PrivacyMasker
import com.example.data.model.ReportedSighting
import com.example.data.remote.HuellasRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.AdoptionScreen
import com.example.ui.screens.CreateAdoptionPetScreen
import com.example.ui.screens.CreateSightingScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.LostPetsBrowseScreen
import com.example.ui.screens.MyPostsScreen
import com.example.ui.screens.PrivateChatThreadScreen
import com.example.ui.screens.PrivateChatsListScreen
import com.example.ui.screens.PublishLostPetScreen
import com.example.ui.screens.SightingsScreen
import com.example.ui.theme.HuellasTheme
import com.example.ui.viewmodel.HuellasViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.AppUpdateChecker
import com.example.util.AvailableUpdate
import com.example.util.ChatNotificationHelper
import com.example.util.UpdateCheckResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_LOST_PETS = "lost_pets"
private const val ROUTE_REPORTED_PETS = "reported_pets"
private const val ROUTE_ADOPTION = "adoption"
private const val ROUTE_CHATS = "chats"
private const val ROUTE_MY_POSTS = "my_posts"
private const val ROUTE_PUBLISH_LOST_PET = "publish_lost_pet"
private const val ROUTE_CREATE_SIGHTING = "create_sighting"
private const val ROUTE_CREATE_ADOPTION = "create_adoption"
private const val ROUTE_CHAT_THREAD = "chat/{chatId}"

private data class NavDestinationItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val showInPhoneBar: Boolean = true,
)

private val TopDestinations =
  listOf(
    NavDestinationItem(ROUTE_HOME, "Inicio", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestinationItem(
      ROUTE_LOST_PETS,
      "Perdidas",
      Icons.Rounded.Search,
      Icons.Outlined.Search,
      "nav_lost_pets",
    ),
    NavDestinationItem(
      ROUTE_REPORTED_PETS,
      "Reportes",
      Icons.Rounded.CameraAlt,
      Icons.Outlined.CameraAlt,
      "nav_reported_pets",
    ),
    NavDestinationItem(
      ROUTE_ADOPTION,
      "Adopción",
      Icons.Rounded.Favorite,
      Icons.Outlined.FavoriteBorder,
      "nav_adoption",
    ),
    NavDestinationItem(
      ROUTE_CHATS,
      "Chats",
      Icons.Rounded.Chat,
      Icons.Outlined.ChatBubbleOutline,
      "nav_chats",
    ),
    NavDestinationItem(
      ROUTE_MY_POSTS,
      "Cuenta",
      Icons.Rounded.Security,
      Icons.Outlined.Security,
      "nav_my_posts",
      showInPhoneBar = false,
    ),
  )

class MainActivity : ComponentActivity() {
  private var pendingChatId by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    ChatNotificationHelper.ensureChannel(this)
    pendingChatId = intent?.getStringExtra(ChatNotificationHelper.EXTRA_OPEN_CHAT_ID)
    enableEdgeToEdge()
    setContent {
      HuellasTheme {
        AppContent(
          pendingChatId = pendingChatId,
          onPendingChatConsumed = {
            pendingChatId = null
            intent?.removeExtra(ChatNotificationHelper.EXTRA_OPEN_CHAT_ID)
          },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.getStringExtra(ChatNotificationHelper.EXTRA_OPEN_CHAT_ID)?.let { chatId ->
      pendingChatId = chatId
    }
  }
}

@Composable
fun AppContent(
  pendingChatId: String? = null,
  onPendingChatConsumed: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var availableUpdate by remember { mutableStateOf<AvailableUpdate?>(null) }
  var dismissedVersionCode by remember { mutableStateOf<Int?>(null) }
  var lastCheckMs by remember { mutableStateOf(0L) }
  var isCheckingUpdate by remember { mutableStateOf(false) }
  var updateStatusMessage by remember { mutableStateOf<String?>(null) }

  fun runUpdateCheck(manual: Boolean) {
    val now = System.currentTimeMillis()
    if (!manual && now - lastCheckMs < 60_000L) return
    if (isCheckingUpdate) return
    lastCheckMs = now
    if (manual) {
      isCheckingUpdate = true
      updateStatusMessage = null
    }
    scope.launch {
      val result = AppUpdateChecker.checkForUpdateDetailed()
      if (manual) isCheckingUpdate = false
      when (result) {
        is UpdateCheckResult.UpdateAvailable -> {
          val update = result.update
          if (manual || dismissedVersionCode != update.versionCode) {
            availableUpdate = update
            updateStatusMessage = null
          }
        }
        is UpdateCheckResult.UpToDate -> {
          if (manual) {
            updateStatusMessage = "Ya tienes la última versión (v${result.currentVersion})."
          }
        }
        is UpdateCheckResult.NoRepoConfigured -> {
          if (manual) {
            updateStatusMessage =
              "Esta copia no tiene el repositorio de GitHub configurado. Instala el APK compilado por GitHub Actions."
          }
        }
        is UpdateCheckResult.HttpError -> {
          if (manual) {
            updateStatusMessage =
              when (result.code) {
                404 ->
                  "No se encontraron versiones publicadas o el repositorio de GitHub es privado (HTTP 404)."
                403 -> "GitHub limitó temporalmente la consulta (HTTP 403). Intenta más tarde."
                else -> "No se pudo consultar GitHub (HTTP ${result.code})."
              }
          }
        }
        is UpdateCheckResult.NetworkError -> {
          if (manual) {
            updateStatusMessage = "Error de conexión al buscar actualizaciones."
          }
        }
      }
    }
  }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_START) {
        runUpdateCheck(manual = false)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    key(user.uid) {
      AuthenticatedMascotApp(
        user = user,
        pendingChatId = pendingChatId,
        onPendingChatConsumed = onPendingChatConsumed,
        isCheckingUpdate = isCheckingUpdate,
        updateStatusMessage = updateStatusMessage,
        onCheckForUpdates = { runUpdateCheck(manual = true) },
      )
    }
  }

  availableUpdate?.let { update ->
    UpdateAvailableDialog(
      update = update,
      onUpdateNow = {
        availableUpdate = null
        try {
          val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl))
          context.startActivity(openIntent)
        } catch (_: Exception) {
          // No browser available to open the download URL
        }
      },
      onDismiss = {
        dismissedVersionCode = update.versionCode
        availableUpdate = null
      },
    )
  }
}

@Composable
private fun AuthenticatedMascotApp(
  user: FirebaseUser,
  pendingChatId: String?,
  onPendingChatConsumed: () -> Unit,
  isCheckingUpdate: Boolean,
  updateStatusMessage: String?,
  onCheckForUpdates: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: HuellasViewModel =
    viewModel(
      key = user.uid,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val defaultAlias = PrivacyMasker.defaultAliasFrom(user.displayName)
            HuellasViewModel(
              repository = HuellasRepository(db),
              currentUserId = user.uid,
              currentUserName = defaultAlias,
            )
          }
        },
    )

  LaunchedEffect(user.uid) { viewModel.syncProfile(user) }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val effectiveAlias by viewModel.effectiveAlias.collectAsStateWithLifecycle()
  val fuzzyLocationDefault by viewModel.fuzzyLocationDefault.collectAsStateWithLifecycle()
  val activeLostPetsState by viewModel.activeLostPetsState.collectAsStateWithLifecycle()
  val filteredLostPets by viewModel.filteredLostPets.collectAsStateWithLifecycle()
  val nearbyLostPets by viewModel.nearbyLostPets.collectAsStateWithLifecycle()
  val openSightingsState by viewModel.openSightingsState.collectAsStateWithLifecycle()
  val filteredSightings by viewModel.filteredSightings.collectAsStateWithLifecycle()
  val availableAdoptionsState by viewModel.availableAdoptionsState.collectAsStateWithLifecycle()
  val filteredAdoptions by viewModel.filteredAdoptions.collectAsStateWithLifecycle()
  val myLostPetsState by viewModel.myLostPetsState.collectAsStateWithLifecycle()
  val mySightingsState by viewModel.mySightingsState.collectAsStateWithLifecycle()
  val myAdoptionsState by viewModel.myAdoptionsState.collectAsStateWithLifecycle()
  val myChatsState by viewModel.myChatsState.collectAsStateWithLifecycle()

  val filters by viewModel.filters.collectAsStateWithLifecycle()
  val sightingFilters by viewModel.sightingFilters.collectAsStateWithLifecycle()
  val adoptionFilters by viewModel.adoptionFilters.collectAsStateWithLifecycle()
  val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
  val isFetchingLocation by viewModel.isFetchingLocation.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  val lifecycleOwner = LocalLifecycleOwner.current
  var isAppInForeground by remember {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isAppInForeground = true
        Lifecycle.Event.ON_STOP -> isAppInForeground = false
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

  LaunchedEffect(Unit) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !ChatNotificationHelper.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  val activeChatId =
    if (currentRoute == ROUTE_CHAT_THREAD) navBackStackEntry?.arguments?.getString("chatId")
    else null

  LaunchedEffect(myChatsState, activeChatId, isAppInForeground) {
    val chatsSuccess = myChatsState as? UiState.Success ?: return@LaunchedEffect
    ChatNotificationHelper.processChatsSnapshot(
      context = context,
      chats = chatsSuccess.data,
      currentUserId = user.uid,
      activeChatId = activeChatId,
      isAppInForeground = isAppInForeground,
    )
  }

  LaunchedEffect(pendingChatId) {
    val targetChatId = pendingChatId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
    navController.navigate("chat/$targetChatId") { launchSingleTop = true }
    onPendingChatConsumed()
  }

  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  fun navigateTopLevel(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun openChatForLostPet(report: LostPetReport) {
    scope.launch {
      viewModel.openOrCreateChatForLostPet(report)
        .onSuccess { chatId -> navController.navigate("chat/$chatId") }
        .onFailure { err ->
          viewModel.showMessage(err.localizedMessage ?: "No se pudo abrir el chat privado.")
        }
    }
  }

  fun openChatForSighting(sighting: ReportedSighting) {
    scope.launch {
      viewModel.openOrCreateChatForSighting(sighting)
        .onSuccess { chatId -> navController.navigate("chat/$chatId") }
        .onFailure { err ->
          viewModel.showMessage(err.localizedMessage ?: "No se pudo abrir el chat privado.")
        }
    }
  }

  fun openChatForAdoption(adoption: AdoptionPetReport) {
    scope.launch {
      viewModel.openOrCreateChatForAdoption(adoption)
        .onSuccess { chatId -> navController.navigate("chat/$chatId") }
        .onFailure { err ->
          viewModel.showMessage(err.localizedMessage ?: "No se pudo abrir el chat privado.")
        }
    }
  }

  val topLevelRoutes = remember { TopDestinations.map { it.route }.toSet() }
  val showTopLevelNav = currentRoute in topLevelRoutes

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (showTopLevelNav && useNavRail) {
        NavigationRail {
          TopDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
              selected = selected,
              onClick = { navigateTopLevel(dest.route) },
              icon = {
                Icon(
                  if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = dest.label,
                )
              },
              label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              modifier = Modifier.testTag("${dest.testTag}_rail"),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
          if (showTopLevelNav && !useNavRail) {
            NavigationBar {
              TopDestinations.filter { it.showInPhoneBar }.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(dest.route) },
                  icon = {
                    Icon(
                      if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = null,
                    )
                  },
                  label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier =
            Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        ) {
          NavHost(navController = navController, startDestination = ROUTE_HOME) {
            composable(ROUTE_HOME) {
              val lostCount = (activeLostPetsState as? UiState.Success)?.data?.size ?: 0
              val sightingsCount = (openSightingsState as? UiState.Success)?.data?.size ?: 0
              val adoptionCount = (availableAdoptionsState as? UiState.Success)?.data?.size ?: 0
              val chatsCount = (myChatsState as? UiState.Success)?.data?.size ?: 0
              HomeHubScreen(
                userAlias = effectiveAlias,
                currentUserId = viewModel.currentUserId,
                userLocation = userLocation,
                isFetchingLocation = isFetchingLocation,
                nearbyLostPets = nearbyLostPets,
                activeLostCount = lostCount,
                openSightingsCount = sightingsCount,
                availableAdoptionCount = adoptionCount,
                activeChatsCount = chatsCount,
                onOpenLostPetForm = { navController.navigate(ROUTE_PUBLISH_LOST_PET) },
                onOpenLostPetsBrowse = { nearMe ->
                  if (nearMe) {
                    if (userLocation != null) {
                      viewModel.updateLostPetFilters { it.copy(nearMeOnly = true) }
                    } else {
                      viewModel.refreshUserLocation(context, activateNearMeFilter = true)
                    }
                  }
                  navigateTopLevel(ROUTE_LOST_PETS)
                },
                onOpenSightingsFeed = { navigateTopLevel(ROUTE_REPORTED_PETS) },
                onOpenCreateSighting = { navController.navigate(ROUTE_CREATE_SIGHTING) },
                onOpenAdoptionFeed = { navigateTopLevel(ROUTE_ADOPTION) },
                onOpenCreateAdoption = { navController.navigate(ROUTE_CREATE_ADOPTION) },
                onOpenChats = { navigateTopLevel(ROUTE_CHATS) },
                onOpenMyPostsAndPrivacy = { navigateTopLevel(ROUTE_MY_POSTS) },
                onStartPrivateChatForPet = ::openChatForLostPet,
                onReportLostPet = { petId, reason ->
                  viewModel.reportContent(targetId = petId, targetType = "LOST_PET", reason = reason)
                },
                onBlockUser = { targetUid -> viewModel.blockUser(targetUid) },
                onRefreshLocation = { viewModel.refreshUserLocation(context) },
                onSignOut = { signOut(credentialManager = credentialManager, scope = scope) },
              )
            }

            composable(ROUTE_LOST_PETS) {
              val sightingsList = (openSightingsState as? UiState.Success)?.data ?: emptyList()
              LostPetsBrowseScreen(
                state = filteredLostPets,
                sightingsForMap = sightingsList,
                filters = filters,
                userLocation = userLocation,
                currentUserId = viewModel.currentUserId,
                onFiltersChange = viewModel::updateLostPetFilters,
                onResetFilters = viewModel::resetLostPetFilters,
                onRequestLocation = { activateNearMe ->
                  viewModel.refreshUserLocation(context, activateNearMeFilter = activateNearMe)
                },
                onOpenPublishLostPet = { navController.navigate(ROUTE_PUBLISH_LOST_PET) },
                onStartPrivateChatForPet = ::openChatForLostPet,
                onOpenMyChats = { navigateTopLevel(ROUTE_CHATS) },
                onReportPost = { petId, reason ->
                  viewModel.reportContent(targetId = petId, targetType = "LOST_PET", reason = reason)
                },
                onBlockUser = { targetUid -> viewModel.blockUser(targetUid) },
              )
            }

            composable(ROUTE_REPORTED_PETS) {
              SightingsScreen(
                state = filteredSightings,
                filters = sightingFilters,
                userLocation = userLocation,
                currentUserId = viewModel.currentUserId,
                onFiltersChange = viewModel::updateSightingFilters,
                onResetFilters = viewModel::resetSightingFilters,
                onRequestLocation = { viewModel.refreshUserLocation(context) },
                onOpenCreateSighting = { navController.navigate(ROUTE_CREATE_SIGHTING) },
                onStartPrivateChatForSighting = ::openChatForSighting,
                onOpenMyChats = { navigateTopLevel(ROUTE_CHATS) },
                onReportPost = { sightingId, reason ->
                  viewModel.reportContent(targetId = sightingId, targetType = "SIGHTING", reason = reason)
                },
                onBlockUser = { targetUid -> viewModel.blockUser(targetUid) },
              )
            }

            composable(ROUTE_ADOPTION) {
              AdoptionScreen(
                state = filteredAdoptions,
                filters = adoptionFilters,
                currentUserId = viewModel.currentUserId,
                onFiltersChange = viewModel::updateAdoptionFilters,
                onResetFilters = viewModel::resetAdoptionFilters,
                onOpenCreateAdoption = { navController.navigate(ROUTE_CREATE_ADOPTION) },
                onStartPrivateChatForAdoption = ::openChatForAdoption,
                onOpenMyChats = { navigateTopLevel(ROUTE_CHATS) },
                onReportPost = { adoptionId, reason ->
                  viewModel.reportContent(targetId = adoptionId, targetType = "ADOPTION", reason = reason)
                },
                onBlockUser = { targetUid -> viewModel.blockUser(targetUid) },
              )
            }

            composable(ROUTE_CHATS) {
              PrivateChatsListScreen(
                chatsState = myChatsState,
                currentUserId = viewModel.currentUserId,
                onOpenChat = { chat -> navController.navigate("chat/${chat.id}") },
              )
            }

            composable(
              route = ROUTE_CHAT_THREAD,
              arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
            ) { backStack ->
              val chatId = backStack.arguments?.getString("chatId").orEmpty()
              val chatList = (myChatsState as? UiState.Success)?.data.orEmpty()
              val chat = chatList.firstOrNull { it.id == chatId }
              if (chat == null) {
                BackHandler { navController.popBackStack() }
                Column(
                  modifier = Modifier.fillMaxSize().padding(24.dp),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  if (myChatsState is UiState.Loading) {
                    CircularProgressIndicator()
                  } else {
                    Text("Esta conversación no está disponible.")
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { navController.popBackStack() }) {
                      Text("Volver a chats")
                    }
                  }
                }
              } else {
                val messagesFlow = remember(chat.id) { viewModel.observeChatMessages(chat.id) }
                val messagesState by
                  messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                PrivateChatThreadScreen(
                  chat = chat,
                  messagesState = messagesState,
                  currentUserId = viewModel.currentUserId,
                  onSendMessage = { text -> viewModel.sendChatMessage(chat, text) },
                  onCloseChat = { viewModel.closeChat(chat.id) },
                  onBlockOtherUser = { otherUid -> viewModel.blockUser(otherUid) },
                  onBack = { navController.popBackStack() },
                )
              }
            }

            composable(ROUTE_MY_POSTS) {
              MyPostsScreen(
                currentAlias = effectiveAlias,
                fuzzyLocationDefault = fuzzyLocationDefault,
                isDeletingAccount = isSubmitting,
                myLostPetsState = myLostPetsState,
                mySightingsState = mySightingsState,
                myAdoptionsState = myAdoptionsState,
                onSavePrivacyPreferences = viewModel::updatePrivacyPreferences,
                onMarkLostPetFound = viewModel::markLostPetFound,
                onDeleteLostPet = viewModel::deleteLostPet,
                onUpdateSightingCareStatus = viewModel::updateSightingCareStatus,
                onMarkSightingResolved = viewModel::markSightingResolved,
                onDeleteSighting = viewModel::deleteSighting,
                onMarkAdoptionAdopted = viewModel::markAdoptionPetAdopted,
                onDeleteAdoption = viewModel::deleteAdoptionPet,
                onDeleteAllMyDataAndSignOut = {
                  scope.launch {
                    val res = viewModel.deleteAllMyData()
                    if (res.isSuccess) {
                      signOut(credentialManager = credentialManager, scope = scope)
                    } else {
                      viewModel.showMessage(
                        res.exceptionOrNull()?.localizedMessage ?: "No se pudieron eliminar tus datos."
                      )
                    }
                  }
                },
                isCheckingUpdate = isCheckingUpdate,
                updateStatusMessage = updateStatusMessage,
                onCheckForUpdates = onCheckForUpdates,
              )
            }

            composable(ROUTE_PUBLISH_LOST_PET) {
              PublishLostPetScreen(
                userLocation = userLocation,
                fuzzyLocationDefault = fuzzyLocationDefault,
                isSubmitting = isSubmitting,
                onSubmit = viewModel::publishLostPet,
                onSuccessNavigateBack = {
                  viewModel.showMessage("¡Aviso publicado con privacidad protegida!")
                  navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_CREATE_SIGHTING) {
              CreateSightingScreen(
                userLocation = userLocation,
                fuzzyLocationDefault = fuzzyLocationDefault,
                isSubmitting = isSubmitting,
                onSubmit = viewModel::publishSighting,
                onSuccessNavigateBack = {
                  viewModel.showMessage("¡Reporte publicado de forma segura!")
                  navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_CREATE_ADOPTION) {
              CreateAdoptionPetScreen(
                isSubmitting = isSubmitting,
                onSubmit = viewModel::publishAdoptionPet,
                onSuccessNavigateBack = {
                  viewModel.showMessage("¡Publicación en adopción creada con privacidad protegida!")
                  navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }
    }
  }
}
