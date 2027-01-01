package com.danish.opendial

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danish.opendial.ui.AboutScreen
import com.danish.opendial.ui.AnswerGestureScreen
import com.danish.opendial.ui.AnsweringStylesScreen
import com.danish.opendial.ui.AppIconScreen
import com.danish.opendial.ui.DialPadSettingsScreen
import com.danish.opendial.ui.AfterCallSettingsScreen
import com.danish.opendial.ui.AppearanceScreen
import com.danish.opendial.ui.AutoRedialScreen
import com.danish.opendial.ui.BackupScreen
import com.danish.opendial.ui.BlockedNumbersScreen
import com.danish.opendial.ui.BottomTab
import com.danish.opendial.ui.CallStatsScreen
import com.danish.opendial.ui.CallStatusScreen
import com.danish.opendial.ui.ContactsTab
import com.danish.opendial.ui.ContactDetailScreen
import com.danish.opendial.ui.ContactHistoryScreen
import com.danish.opendial.ui.CustomizeCallScreenScreen
import com.danish.opendial.ui.DialPadScreen
import com.danish.opendial.ui.FavouritesTab
import com.danish.opendial.ui.FilterDialog
import com.danish.opendial.ui.GroupEditorScreen
import com.danish.opendial.ui.GroupsScreen
import com.danish.opendial.ui.HomeTopBar
import com.danish.opendial.ui.ManageCallsScreen
import com.danish.opendial.ui.NoteEditorScreen
import com.danish.opendial.ui.NotesTab
import com.danish.opendial.ui.PersonalizeScreen
import com.danish.opendial.ui.PrivacyScreen
import com.danish.opendial.ui.ProfileEditorScreen
import com.danish.opendial.ui.ProfilesScreen
import com.danish.opendial.ui.RecentFilter
import com.danish.opendial.ui.RecentsTab
import com.danish.opendial.ui.RecentlyDeletedScreen
import com.danish.opendial.ui.RecordingsScreen
import com.danish.opendial.ui.ReturnCallsScreen
import com.danish.opendial.ui.SearchResults
import com.danish.opendial.ui.SettingsScreen
import com.danish.opendial.ui.SpeedDialScreen
import android.view.WindowManager
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import com.danish.opendial.ui.theme.LocalUiStyle
import com.danish.opendial.ui.theme.OpenDialTheme
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SystemState
import kotlinx.coroutines.launch

val LocalRequirePrivateAccess = compositionLocalOf<(() -> Unit) -> Unit> { { it() } }
val LocalPrivateLocked = compositionLocalOf { false }

class MainActivity : ComponentActivity() {

    private val viewModel: DialerViewModel by viewModels()
    private val pendingDial = mutableStateOf<String?>(null)
    private val openNotesRequest = mutableStateOf(false)
    private val openReturnCallsRequest = mutableStateOf(false)
    private val pendingSharedMedia = mutableStateOf<Pair<Uri, String>?>(null)
    private val privateUnlocked = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleDialIntent(intent)
            handleOpenIntent(intent)
            handleShareIntent(intent)
        }

        setContent {
            val vm = viewModel
            OpenDialTheme(
                themeMode = vm.themeMode,
                blackTheme = vm.uiPrefs.blackTheme,
                accentColor = vm.uiPrefs.accentColor,
                dynamicColor = vm.uiPrefs.dynamicColor,
                uiDensity = vm.uiPrefs.uiDensity,
                listCardStyle = vm.uiPrefs.listCardStyle,
                uiFontScale = vm.uiPrefs.uiFontScale,
                uiCornerStyle = vm.uiPrefs.uiCornerStyle,
                bottomBarStyle = vm.uiPrefs.bottomBarStyle
            ) {
                DialerRoot(
                    vm = vm,
                    dialRequest = pendingDial.value,
                    openNotesRequest = openNotesRequest.value,
                    openReturnCallsRequest = openReturnCallsRequest.value,
                    sharedMediaRequest = pendingSharedMedia.value,
                    onDialRequestHandled = { pendingDial.value = null },
                    onOpenNotesHandled = { openNotesRequest.value = false },
                    onOpenReturnCallsHandled = { openReturnCallsRequest.value = false },
                    onSharedMediaHandled = { pendingSharedMedia.value = null },
                    privateUnlocked = privateUnlocked.value,
                    onPrivateUnlocked = { privateUnlocked.value = true }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
        handleOpenIntent(intent)
        handleShareIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        viewModel.startCallLogObserver()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshOnResume(this)
    }

    override fun onStop() {
        viewModel.stopCallLogObserver()
        // Re-lock Recordings & Notes whenever app leaves foreground.
        if (!isChangingConfigurations) privateUnlocked.value = false
        super.onStop()
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_DIAL && action != Intent.ACTION_VIEW &&
            action != Intent.ACTION_CALL_BUTTON
        ) return
        val data: Uri? = intent.data
        val isTel = data != null && data.scheme.equals("tel", ignoreCase = true)
        val number = if (isTel) {
            data.schemeSpecificPart
                ?.replace(Regex("[\\p{Cntrl}\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]"), "")
                ?.trim()
                ?.take(40)
                .orEmpty()
        } else ""
        when {
            number.isNotEmpty() -> pendingDial.value = number
            // DIAL without a number opens the keypad (also how the system launches the role holder).
            action == Intent.ACTION_DIAL && (data == null || isTel) -> pendingDial.value = ""
            action == Intent.ACTION_CALL_BUTTON -> pendingDial.value = ""
        }
    }

    private fun handleOpenIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("open_notes", false) == true) openNotesRequest.value = true
        if (intent?.getBooleanExtra("open_return_calls", false) == true) openReturnCallsRequest.value = true
    }

    @Suppress("DEPRECATION")
    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val mime = intent.type.orEmpty()
        if (!mime.startsWith("image/") && !mime.startsWith("video/")) return
        val uri: Uri? = if (android.os.Build.VERSION.SDK_INT >= 33) {
            try {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } catch (_: Exception) {
                null
            }
        } else {
            try {
                intent.getParcelableExtra<android.os.Parcelable>(Intent.EXTRA_STREAM) as? Uri
            } catch (_: Exception) {
                null
            }
        }
        if (uri != null) {
            // Only accept content:// URIs from external share senders (never raw file:// paths).
            if (!uri.scheme.equals("content", ignoreCase = true)) {
                Toast.makeText(this, "Unsupported shared media link", Toast.LENGTH_SHORT).show()
                return
            }
            // Copy into app-private cache immediately so rotation or Gallery URI expiry never breaks Crop 9:16.
            lifecycleScope.launch {
                val cached = withContext(Dispatchers.IO) {
                    var out: java.io.File? = null
                    try {
                        val dir = java.io.File(cacheDir, "shared_incoming").apply { mkdirs() }
                        val existing = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()
                        val cutoff = System.currentTimeMillis() - 60 * 60_000L
                        existing.forEachIndexed { idx, old ->
                            if (idx >= 2 || old.lastModified() < cutoff) old.delete()
                        }
                        val ext = if (mime.startsWith("video/")) "mp4" else "img"
                        val file = java.io.File(dir, "share_${System.nanoTime()}.$ext")
                        out = file
                        contentResolver.openInputStream(uri)?.use { input ->
                            file.outputStream().use { output ->
                                val buf = ByteArray(64 * 1024)
                                var total = 0L
                                val maxBytes = 100L * 1024L * 1024L
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    total += n
                                    if (total > maxBytes) {
                                        file.delete()
                                        return@withContext null
                                    }
                                    output.write(buf, 0, n)
                                }
                            }
                        } ?: run {
                            file.delete()
                            return@withContext null
                        }
                        if (file.length() > 0L) Uri.fromFile(file) else {
                            file.delete()
                            null
                        }
                    } catch (_: Exception) {
                        out?.delete()
                        null
                    }
                }
                if (cached != null) {
                    pendingSharedMedia.value = cached to mime
                } else {
                    Toast.makeText(this@MainActivity, "Could not open shared media", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialerRoot(
    vm: DialerViewModel,
    dialRequest: String?,
    openNotesRequest: Boolean,
    openReturnCallsRequest: Boolean,
    sharedMediaRequest: Pair<Uri, String>?,
    onDialRequestHandled: () -> Unit,
    onOpenNotesHandled: () -> Unit,
    onOpenReturnCallsHandled: () -> Unit,
    onSharedMediaHandled: () -> Unit,
    privateUnlocked: Boolean,
    onPrivateUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val tabCfg = remember(vm.uiPrefs.tabOrder, vm.uiPrefs.hiddenTabs, vm.uiPrefs.defaultTab) {
        com.danish.opendial.util.TabConfig.normalize(
            com.danish.opendial.util.TabConfig.decodeOrder(vm.uiPrefs.tabOrder),
            com.danish.opendial.util.TabConfig.decodeHidden(vm.uiPrefs.hiddenTabs),
            vm.uiPrefs.defaultTab
        )
    }
    val visibleTabs = remember(tabCfg) {
        tabCfg.visible.mapNotNull { name -> BottomTab.entries.firstOrNull { it.name == name } }
            .ifEmpty { listOf(BottomTab.RECENTS) }
    }

    var stack by rememberSaveable { mutableStateOf(listOf("home")) }
    var selectedTabName by rememberSaveable { mutableStateOf(tabCfg.effectiveDefaultTab) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(RecentFilter.ALL.name) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val selectedTab = visibleTabs.firstOrNull { it.name == selectedTabName } ?: visibleTabs.first()
    var cropSharedUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(tabCfg) {
        if (visibleTabs.none { it.name == selectedTabName }) {
            selectedTabName = tabCfg.effectiveDefaultTab
        }
    }

    sharedMediaRequest?.let { (uri, mime) ->
        val isVideo = mime.startsWith("video/")
        fun cleanupShared() {
            if (uri.scheme == "file") {
                uri.path?.let { p ->
                    runCatching {
                        val f = java.io.File(p)
                        if (f.parentFile?.name == "shared_incoming") f.delete()
                    }
                }
            }
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                cleanupShared()
                onSharedMediaHandled()
            },
            title = { Text("Set call-screen background?") },
            text = {
                Text(
                    if (isVideo) "Use this shared video as your default incoming call background?"
                    else "Use this shared image as your default incoming call background? You can also crop it to portrait 9:16 first."
                )
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    cleanupShared()
                    onSharedMediaHandled()
                }) { Text("Cancel") }
            },
            confirmButton = {
                Row {
                    if (!isVideo) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                cropSharedUri = uri
                                onSharedMediaHandled()
                            }
                        ) { Text("Crop 9:16") }
                    }
                    androidx.compose.material3.TextButton(
                        onClick = {
                            vm.setBackgroundFromUri(
                                uri,
                                if (isVideo) com.danish.opendial.data.BackgroundType.VIDEO
                                else com.danish.opendial.data.BackgroundType.IMAGE
                            )
                            onSharedMediaHandled()
                        }
                    ) { Text("Use directly") }
                }
            }
        )
    }
    cropSharedUri?.let { uri ->
        com.danish.opendial.ui.PortraitCropDialog(
            sourceUri = uri,
            onSaved = { file ->
                vm.setBackgroundFromUri(Uri.fromFile(file), com.danish.opendial.data.BackgroundType.IMAGE)
                cropSharedUri = null
            },
            onDismiss = { cropSharedUri = null }
        )
    }
    val currentFilter = RecentFilter.entries.firstOrNull { it.name == filterName } ?: RecentFilter.ALL
    val route = stack.last()

    fun push(newRoute: String) { stack = stack + newRoute }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { vm.refreshOnResume(context) }
    val keyguard = remember(context) { context.getSystemService(android.app.KeyguardManager::class.java) }
    val isDeviceSecure = keyguard?.isDeviceSecure == true
    val isPrivateLocked = vm.uiPrefs.lockPrivateSections && !privateUnlocked && isDeviceSecure
    val hostActivity = context as? android.app.Activity
    androidx.compose.runtime.DisposableEffect(hostActivity, vm.uiPrefs.lockPrivateSections) {
        if (vm.uiPrefs.lockPrivateSections) {
            hostActivity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            hostActivity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {}
    }

    var pendingUnlockAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val unlockLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            onPrivateUnlocked()
            pendingUnlockAction?.invoke()
        }
        pendingUnlockAction = null
    }
    val requirePrivateAccess: (() -> Unit) -> Unit = { action ->
        if (!vm.uiPrefs.lockPrivateSections || privateUnlocked || !isDeviceSecure) {
            action()
        } else {
            @Suppress("DEPRECATION")
            val intent = keyguard?.createConfirmDeviceCredentialIntent(
                "Unlock private items",
                "Verify to view Notes and Call Recordings"
            )
            if (intent != null) {
                pendingUnlockAction = action
                try {
                    unlockLauncher.launch(intent)
                } catch (_: Exception) {
                    pendingUnlockAction = null
                    Toast.makeText(context, "Could not open screen lock verification", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Screen lock verification unavailable", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val defaultDialerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { vm.refreshOnResume(context) }
    val screeningLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { vm.refreshOnResume(context) }

    val requestPermissions: () -> Unit = {
        val missing = SystemState.missingCorePermissions(context)
        if (missing.isEmpty()) vm.refreshOnResume(context)
        else permissionLauncher.launch(missing.toTypedArray())
    }
    val requestDefaultDialer: () -> Unit = {
        try {
            defaultDialerLauncher.launch(SystemState.defaultDialerRequestIntent(context))
        } catch (_: Exception) {
            Toast.makeText(context, "Open system settings › Default apps › Phone app to choose OpenDial", Toast.LENGTH_LONG).show()
        }
    }
    val requestCallScreening: () -> Unit = {
        val intent = SystemState.callScreeningRequestIntent(context)
        if (intent == null) {
            Toast.makeText(context, "Call screening access needs Android 10 or newer", Toast.LENGTH_LONG).show()
        } else {
            try {
                screeningLauncher.launch(intent)
            } catch (_: Exception) {
                Toast.makeText(context, "Call screening role is not available on this device", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(dialRequest) {
        if (dialRequest != null) {
            vm.dialDraft = dialRequest
            stack = listOf("home", "keypad")
            searchActive = false
            onDialRequestHandled()
        }
    }
    LaunchedEffect(openNotesRequest) {
        if (openNotesRequest) {
            onOpenNotesHandled()
            requirePrivateAccess {
                stack = listOf("home")
                selectedTabName = BottomTab.NOTES.name
                searchActive = false
            }
        }
    }
    LaunchedEffect(openReturnCallsRequest) {
        if (openReturnCallsRequest) {
            onOpenReturnCallsHandled()
            searchActive = false
            if (stack.lastOrNull() != "reminders") push("reminders")
        }
    }

    BackHandler(enabled = stack.size > 1) { pop() }
    BackHandler(enabled = stack.size == 1 && searchActive) {
        searchActive = false
        searchQuery = ""
    }

    val openDrawerRoute: (String) -> Unit = { target ->
        scope.launch { drawerState.close() }
        when (target) {
            "notes" -> requirePrivateAccess {
                stack = listOf("home")
                selectedTabName = BottomTab.NOTES.name
                searchActive = false
            }
            "recordings" -> requirePrivateAccess { push("recordings") }
            "home" -> {
                stack = listOf("home")
                searchActive = false
            }
            else -> push(target)
        }
    }

    CompositionLocalProvider(
        LocalRequirePrivateAccess provides requirePrivateAccess,
        LocalPrivateLocked provides isPrivateLocked
    ) {
    val keypadOverHome = route == "keypad"
    if (route == "home" || keypadOverHome) {
        // The dial pad opens as a floating popup over Home, so the Recents / Contacts
        // list behind it stays visible (dimmed) and tapping outside closes the popup.
        Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DrawerContent(
                    onNavigate = openDrawerRoute,
                    onShare = {
                        scope.launch { drawerState.close() }
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "OpenDial – free & private dialer")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "OpenDial is a full-featured, offline, open-source dialer with no ads and no internet permission: https://github.com/Danish797035/opendial"
                            )
                        }
                        try {
                            context.startActivity(Intent.createChooser(send, "Share OpenDial"))
                        } catch (_: Exception) {
                        }
                    }
                )
            }
        ) {
            val uiStyle = LocalUiStyle.current
            val haptic = LocalHapticFeedback.current
            val onTabSelect: (BottomTab) -> Unit = { tab ->
                val switchTab: () -> Unit = {
                    if (selectedTab != tab || searchActive) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    selectedTabName = tab.name
                    searchActive = false
                    searchQuery = ""
                    if (tab == BottomTab.RECENTS && vm.hasCallLogPermission) vm.reloadCallLog()
                    if (tab == BottomTab.CONTACTS && vm.hasContactsPermission) vm.reloadContacts()
                }
                if (tab == BottomTab.NOTES) requirePrivateAccess(switchTab) else switchTab()
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    HomeTopBar(
                        searchActive = searchActive,
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onMenu = { scope.launch { drawerState.open() } },
                        onActivateSearch = { searchActive = true },
                        onDeactivateSearch = {
                            searchActive = false
                            searchQuery = ""
                        },
                        onFilter = { showFilterDialog = true },
                        filterLabel = currentFilter.label
                    )
                },
                bottomBar = {
                    if (!uiStyle.floatingNav) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            visibleTabs.forEach { tab ->
                                val active = selectedTab == tab && !searchActive
                                NavigationBarItem(
                                    selected = active,
                                    onClick = { onTabSelect(tab) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        Icon(
                                            painterResource(if (active) tab.iconSelected else tab.icon),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    if (searchActive) {
                        SearchResults(
                            vm = vm,
                            query = searchQuery,
                            onOpenContact = { number -> push("contact:" + Uri.encode(number)) },
                            onOpenNote = { id -> requirePrivateAccess { push("note:$id") } },
                            onCall = { number -> PhoneUtils.call(context, number) }
                        )
                    } else {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val fromIdx = visibleTabs.indexOf(initialState).coerceAtLeast(0)
                                val toIdx = visibleTabs.indexOf(targetState).coerceAtLeast(0)
                                val dir = if (toIdx >= fromIdx) 1 else -1
                                (fadeIn(tween(180)) + slideInHorizontally(tween(200)) { it / 16 * dir }) togetherWith
                                    (fadeOut(tween(140)) + slideOutHorizontally(tween(160)) { -it / 18 * dir })
                            },
                            label = "home_tab_transition"
                        ) { tab ->
                            when (tab) {
                                BottomTab.NOTES -> if (isPrivateLocked) {
                                    PrivateLockedScreen(
                                        title = "Notes are locked",
                                        onUnlock = { requirePrivateAccess {} }
                                    )
                                } else {
                                    NotesTab(
                                        vm = vm,
                                        onOpenNote = { id -> push("note:$id") },
                                        onNewNote = { push("note:new") }
                                    )
                                }
                                BottomTab.FAVOURITES -> FavouritesTab(
                                    vm = vm,
                                    onOpenContact = { number -> push("contact:" + Uri.encode(number)) }
                                )
                                BottomTab.RECENTS -> RecentsTab(
                                    vm = vm,
                                    filter = currentFilter,
                                    onOpenDialpad = { push("keypad") },
                                    onOpenContact = { number -> push("contact:" + Uri.encode(number)) },
                                    onOpenHistory = { number -> push("history:" + Uri.encode(number)) },
                                    onRequestPermissions = requestPermissions,
                                    onRequestDefaultDialer = requestDefaultDialer,
                                    onOpenStats = { push("callstats") },
                                    onOpenReminders = { push("reminders") }
                                )
                                BottomTab.CONTACTS -> ContactsTab(
                                    vm = vm,
                                    onOpenDialpad = { push("keypad") },
                                    onOpenContact = { number -> push("contact:" + Uri.encode(number)) },
                                    onRequestPermissions = requestPermissions
                                )
                            }
                        }
                    }
                    if (uiStyle.floatingNav && !searchActive) {
                        FloatingPillNavBar(
                            tabs = visibleTabs,
                            selectedTab = selectedTab,
                            onSelect = onTabSelect,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
        if (keypadOverHome) {
            // Popup backdrop: Home (Recents / Contacts) stays visible through the dim scrim.
            // Tapping anywhere outside the dial pad card closes the popup instead of touching Home.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { pop() }
                    )
            )
            DialPadScreen(
                vm = vm,
                onBack = { pop() },
                onOpenSettings = { push("dialpad") },
                onOpenContacts = {
                    stack = listOf("home")
                    val safeTab = visibleTabs.firstOrNull { it == BottomTab.CONTACTS }
                        ?: visibleTabs.firstOrNull { it != BottomTab.NOTES }
                        ?: BottomTab.RECENTS
                    selectedTabName = safeTab.name
                    searchActive = false
                }
            )
        }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
        ) {
            when {
                route.startsWith("contact:") -> {
                    val number = Uri.decode(route.removePrefix("contact:"))
                    ContactDetailScreen(
                        vm = vm,
                        rawNumber = number,
                        onBack = { pop() },
                        onOpenHistory = { n -> push("history:" + Uri.encode(n)) },
                        onRequestCallScreening = requestCallScreening
                    )
                }
                route.startsWith("history:") -> {
                    val number = Uri.decode(route.removePrefix("history:"))
                    ContactHistoryScreen(vm = vm, rawNumber = number, onBack = { pop() })
                }
                route.startsWith("note:") -> {
                    val id = route.removePrefix("note:").toLongOrNull() ?: 0L
                    if (isPrivateLocked) {
                        PrivateLockedScreen(
                            title = "Notes are locked",
                            onUnlock = { requirePrivateAccess {} }
                        )
                    } else {
                        NoteEditorScreen(vm = vm, noteId = id, onBack = { pop() })
                    }
                }
                route == "settings" -> SettingsScreen(
                    vm = vm,
                    onBack = { pop() },
                    onOpenAppIcons = { push("icons") },
                    onOpenAppearance = { push("appearance") },
                    onOpenDialPadSettings = { focus ->
                        push(if (focus.isNullOrBlank()) "dialpad" else "dialpad:$focus")
                    },
                    onOpenAnswerGesture = { push("gesture") },
                    onOpenBackup = { push("backup") },
                    onOpenRecentlyDeleted = { push("deleted") },
                    onOpenPrivacy = { push("privacy") },
                    onOpenAbout = { push("about") },
                    onOpenCustomize = { push("customize") },
                    onOpenPersonalize = { push("personalize") },
                    onOpenManageCalls = { push("manage") },
                    onOpenAfterCall = { push("aftercall") },
                    onOpenAutoRedial = { push("autoredial") },
                    onOpenBlocked = { push("blocked") },
                    onOpenSpeedDial = { push("speeddial") },
                    onRequestDefaultDialer = requestDefaultDialer,
                    onRequestPermissions = requestPermissions,
                    onRequestCallScreening = requestCallScreening
                )
                route == "customize" -> CustomizeCallScreenScreen(
                    vm = vm,
                    onBack = { pop() },
                    onOpenGroups = { push("groups") },
                    onOpenProfiles = { push("profiles") },
                    onRequestCallScreening = requestCallScreening
                )
                route == "personalize" -> PersonalizeScreen(
                    vm = vm,
                    onBack = { pop() },
                    onOpenAnswerStyles = { push("styles") },
                    onOpenAnswerGesture = { push("gesture") },
                    onOpenDialPad = { push("dialpad") },
                    onOpenAppIcon = { push("icons") }
                )
                route == "styles" -> AnsweringStylesScreen(vm = vm, onBack = { pop() }, onOpenGesture = { push("gesture") })
                route == "gesture" -> AnswerGestureScreen(vm = vm, onBack = { pop() })
                route == "dialpad" -> DialPadSettingsScreen(vm = vm, onBack = { pop() })
                route.startsWith("dialpad:") -> DialPadSettingsScreen(
                    vm = vm,
                    onBack = { pop() },
                    focusSection = route.removePrefix("dialpad:").ifBlank { null }
                )
                route == "icons" -> AppIconScreen(vm = vm, onBack = { pop() })
                route == "status" -> CallStatusScreen(vm = vm, onBack = { pop() })
                route == "manage" -> ManageCallsScreen(
                    vm = vm,
                    onBack = { pop() },
                    onOpenProfiles = { push("profiles") },
                    onOpenGroups = { push("groups") },
                    onOpenBlocked = { push("blocked") },
                    onOpenAutoRedial = { push("autoredial") },
                    onOpenSpeedDial = { push("speeddial") },
                    onRequestCallScreening = requestCallScreening
                )
                route == "profiles" -> ProfilesScreen(
                    vm = vm,
                    onBack = { pop() },
                    onAdd = { push("profile:new") },
                    onEdit = { id -> push("profile:$id") }
                )
                route.startsWith("profile:") -> {
                    val id = route.removePrefix("profile:").takeIf { it != "new" }
                    ProfileEditorScreen(
                        vm = vm,
                        profileId = id,
                        onBack = { pop() },
                        onRequestCallScreening = requestCallScreening
                    )
                }
                route == "groups" -> GroupsScreen(
                    vm = vm,
                    onBack = { pop() },
                    onEditGroup = { id -> push("group:$id") }
                )
                route.startsWith("group:") -> GroupEditorScreen(
                    vm = vm,
                    groupId = route.removePrefix("group:"),
                    onBack = { pop() }
                )
                route == "blocked" -> BlockedNumbersScreen(
                    vm = vm,
                    onBack = { pop() },
                    onRequestCallScreening = requestCallScreening
                )
                route == "autoredial" -> AutoRedialScreen(vm = vm, onBack = { pop() })
                route == "speeddial" -> SpeedDialScreen(vm = vm, onBack = { pop() })
                route == "aftercall" -> AfterCallSettingsScreen(vm = vm, onBack = { pop() })
                route == "appearance" -> AppearanceScreen(vm = vm, onBack = { pop() })
                route == "backup" -> BackupScreen(vm = vm, onBack = { pop() })
                route == "deleted" -> RecentlyDeletedScreen(vm = vm, onBack = { pop() })
                route == "recordings" -> if (isPrivateLocked) {
                    PrivateLockedScreen(
                        title = "Recordings are locked",
                        onUnlock = { requirePrivateAccess {} }
                    )
                } else {
                    RecordingsScreen(onBack = { pop() })
                }
                route == "callstats" -> CallStatsScreen(
                    vm = vm,
                    onBack = { pop() },
                    onOpenContact = { n -> push("contact:" + Uri.encode(n)) }
                )
                route == "reminders" -> ReturnCallsScreen(
                    vm = vm,
                    onBack = { pop() },
                    onOpenContact = { n -> push("contact:" + Uri.encode(n)) }
                )
                route == "privacy" -> PrivacyScreen(onBack = { pop() })
                route == "about" -> AboutScreen(onBack = { pop() })
                else -> {
                    LaunchedEffect(route) { stack = listOf("home") }
                }
            }
        }
    }

    if (showFilterDialog) {
        FilterDialog(
            current = currentFilter,
            onSelect = { filter ->
                filterName = filter.name
                selectedTabName = BottomTab.RECENTS.name
                searchActive = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
    }
}

@Composable
private fun PrivateLockedScreen(title: String, onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_shield),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "Verify your screen lock to view private Notes and Call Recordings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        androidx.compose.material3.Button(onClick = onUnlock) {
            Text("Unlock")
        }
    }
}

@Composable
private fun FloatingPillNavBar(
    tabs: List<BottomTab>,
    selectedTab: BottomTab,
    onSelect: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val pillShape = RoundedCornerShape(30.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (dark) 12.dp else 10.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.14f),
                spotColor = scheme.primary.copy(alpha = if (dark) 0.20f else 0.16f)
            ),
        shape = pillShape,
        color = scheme.surfaceContainerHigh.copy(alpha = if (dark) 0.94f else 0.96f),
        border = BorderStroke(
            1.dp,
            if (dark) Color.White.copy(alpha = 0.12f) else scheme.outlineVariant.copy(alpha = 0.85f)
        ),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val active = selectedTab == tab
                val bg by animateColorAsState(
                    targetValue = if (active) scheme.primaryContainer else Color.Transparent,
                    animationSpec = tween(180),
                    label = "pill_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "pill_fg"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (active) 1.08f else 1.0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pill_scale"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(tab) }
                        )
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painterResource(if (active) tab.iconSelected else tab.icon),
                        contentDescription = tab.label,
                        tint = fg,
                        modifier = Modifier
                            .size(21.dp)
                            .scale(iconScale)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerContent(
    onNavigate: (String) -> Unit,
    onShare: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val textPrimary = if (dark) Color.White else scheme.onSurface
    ModalDrawerSheet(
        drawerContainerColor = scheme.surface,
        modifier = Modifier.width(308.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 18.dp, bottom = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_call),
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "OpenDial",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            "v${BuildConfigInfo.VERSION_NAME} · Offline",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.surfaceContainerHigh)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        "No ads · No tracking · 0 Internet",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.primary
                    )
                }
            }
            DrawerSectionHeader("Look & Feel")
            DrawerItem(R.drawable.palette_fill_w200, "Appearance & theme", textPrimary) { onNavigate("appearance") }
            DrawerItem(R.drawable.ic_phonelink_setup_fill_2, "Customize call screen", textPrimary) { onNavigate("customize") }
            DrawerItem(R.drawable.ic_dialpad, "Personalize controls", textPrimary) { onNavigate("personalize") }

            DrawerSectionHeader("Calling & Tools")
            DrawerItem(R.drawable.phone_callback_fill, "Return calls", textPrimary) { onNavigate("reminders") }
            DrawerItem(R.drawable.ic_block, "Spam shield & blocked", textPrimary) { onNavigate("blocked") }
            DrawerItem(R.drawable.ic_history, "Call Analytics", textPrimary) { onNavigate("callstats") }
            DrawerItem(R.drawable.stream_apps_fill, "Call Status", textPrimary) { onNavigate("status") }
            DrawerItem(R.drawable.event_note_fill, "Notes", textPrimary) { onNavigate("notes") }
            DrawerItem(R.drawable.ic_record, "Recordings", textPrimary) { onNavigate("recordings") }
            DrawerItem(R.drawable.ic_settings_phone_fill, "Manage Calls", textPrimary) { onNavigate("manage") }
            DrawerItem(R.drawable.rule_settings_fill, "After Call Options", textPrimary) { onNavigate("aftercall") }
            DrawerItem(R.drawable.settings_fill, "All Settings", textPrimary) { onNavigate("settings") }

            HorizontalDivider(
                color = scheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
            DrawerSectionHeader("Privacy & Support")
            DrawerItem(R.drawable.ic_ios_share_fill, "Share OpenDial", textPrimary) { onShare() }
            DrawerItem(R.drawable.privacy_tip_fill, "Privacy policy", textPrimary) { onNavigate("privacy") }
            DrawerItem(R.drawable.ic_contact_support_fill, "About & feedback", textPrimary) { onNavigate("about") }

            val troubleRed = Color(0xFFE04231)
            Surface(
                onClick = { onNavigate("about") },
                shape = RoundedCornerShape(16.dp),
                color = scheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_report_fill),
                        contentDescription = null,
                        tint = troubleRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        "Having trouble or issue?",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = troubleRed
                    )
                }
            }
            Text(
                "OpenDial ${BuildConfigInfo.VERSION_NAME} · GPL-3.0",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun DrawerSectionHeader(label: String) {
    Text(
        text = label.uppercase(),
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.9.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerItem(iconRes: Int, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = tint.copy(alpha = 0.88f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

