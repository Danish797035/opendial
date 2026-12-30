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
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.danish.opendial.ui.SearchResults
import com.danish.opendial.ui.SettingsScreen
import com.danish.opendial.ui.SpeedDialScreen
import com.danish.opendial.ui.theme.OpenDialTheme
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SystemState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: DialerViewModel by viewModels()
    private val pendingDial = mutableStateOf<String?>(null)
    private val openNotesRequest = mutableStateOf(false)
    private val pendingSharedMedia = mutableStateOf<Pair<Uri, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDialIntent(intent)
        handleOpenIntent(intent)
        handleShareIntent(intent)

        setContent {
            val vm = viewModel
            OpenDialTheme(
                themeMode = vm.themeMode,
                blackTheme = vm.uiPrefs.blackTheme,
                accentColor = vm.uiPrefs.accentColor
            ) {
                DialerRoot(
                    vm = vm,
                    dialRequest = pendingDial.value,
                    openNotesRequest = openNotesRequest.value,
                    sharedMediaRequest = pendingSharedMedia.value,
                    onDialRequestHandled = { pendingDial.value = null },
                    onOpenNotesHandled = { openNotesRequest.value = false },
                    onSharedMediaHandled = { pendingSharedMedia.value = null }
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
        val number = if (isTel) data.schemeSpecificPart?.let { Uri.decode(it) }?.trim().orEmpty() else ""
        when {
            number.isNotEmpty() -> pendingDial.value = number
            // DIAL without a number opens the keypad (also how the system launches the role holder).
            action == Intent.ACTION_DIAL && (data == null || isTel) -> pendingDial.value = ""
            action == Intent.ACTION_CALL_BUTTON -> pendingDial.value = ""
        }
    }

    private fun handleOpenIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("open_notes", false) == true) openNotesRequest.value = true
    }

    @Suppress("DEPRECATION")
    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val mime = intent.type.orEmpty()
        if (!mime.startsWith("image/") && !mime.startsWith("video/")) return
        val uri: Uri? = if (android.os.Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        if (uri != null) {
            // Copy into app-private cache immediately so rotation or Gallery URI expiry never breaks Crop 9:16.
            lifecycleScope.launch {
                val cached = withContext(Dispatchers.IO) {
                    try {
                        val dir = java.io.File(cacheDir, "shared_incoming").apply { mkdirs() }
                        dir.listFiles()?.forEach { it.delete() }
                        val ext = if (mime.startsWith("video/")) "mp4" else "img"
                        val out = java.io.File(dir, "share_${System.currentTimeMillis()}.$ext")
                        contentResolver.openInputStream(uri)?.use { input ->
                            out.outputStream().use { output ->
                                val buf = ByteArray(64 * 1024)
                                var total = 0L
                                val maxBytes = 100L * 1024L * 1024L
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    total += n
                                    if (total > maxBytes) {
                                        out.delete()
                                        return@withContext null
                                    }
                                    output.write(buf, 0, n)
                                }
                            }
                        } ?: return@withContext null
                        if (out.length() > 0L) Uri.fromFile(out) else null
                    } catch (_: Exception) {
                        null
                    }
                }
                pendingSharedMedia.value = (cached ?: uri) to mime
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
    sharedMediaRequest: Pair<Uri, String>?,
    onDialRequestHandled: () -> Unit,
    onOpenNotesHandled: () -> Unit,
    onSharedMediaHandled: () -> Unit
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onSharedMediaHandled,
            title = { Text("Set call-screen background?") },
            text = {
                Text(
                    if (isVideo) "Use this shared video as your default incoming call background?"
                    else "Use this shared image as your default incoming call background? You can also crop it to portrait 9:16 first."
                )
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = onSharedMediaHandled) { Text("Cancel") }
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
            stack = listOf("home")
            selectedTabName = BottomTab.NOTES.name
            searchActive = false
            onOpenNotesHandled()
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
            "notes" -> {
                stack = listOf("home")
                selectedTabName = BottomTab.NOTES.name
                searchActive = false
            }
            "home" -> {
                stack = listOf("home")
                searchActive = false
            }
            else -> push(target)
        }
    }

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
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        visibleTabs.forEach { tab ->
                            val active = selectedTab == tab && !searchActive
                            NavigationBarItem(
                                selected = active,
                                onClick = {
                                    selectedTabName = tab.name
                                    searchActive = false
                                    searchQuery = ""
                                    if (tab == BottomTab.RECENTS && vm.hasCallLogPermission) vm.reloadCallLog()
                                    if (tab == BottomTab.CONTACTS && vm.hasContactsPermission) vm.reloadContacts()
                                },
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
                            onOpenNote = { id -> push("note:$id") },
                            onCall = { number -> PhoneUtils.call(context, number) }
                        )
                    } else {
                        when (selectedTab) {
                            BottomTab.NOTES -> NotesTab(
                                vm = vm,
                                onOpenNote = { id -> push("note:$id") },
                                onNewNote = { push("note:new") }
                            )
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
                                onRequestDefaultDialer = requestDefaultDialer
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
            }
        }
        if (keypadOverHome) {
            // Popup backdrop: Home (Recents / Contacts) stays visible through the dim scrim.
            // Tapping anywhere outside the dial pad card closes the popup instead of touching Home.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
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
                    selectedTabName = BottomTab.CONTACTS.name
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
                    NoteEditorScreen(vm = vm, noteId = id, onBack = { pop() })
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
                route == "recordings" -> RecordingsScreen(onBack = { pop() })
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

@Composable
private fun DrawerContent(
    onNavigate: (String) -> Unit,
    onShare: () -> Unit
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val textPrimary = if (dark) Color.White else Color.Black
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    "OpenDial",
                    fontSize = 35.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    "The customizable offline dialer",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textPrimary
                )
                Text(
                    "Version ${BuildConfigInfo.VERSION_NAME}",
                    fontSize = 12.sp,
                    color = com.danish.opendial.ui.theme.TextGrey
                )
            }
            DrawerItem(R.drawable.ic_phonelink_setup_fill_2, "Customize call screen", textPrimary) { onNavigate("customize") }
            DrawerItem(R.drawable.palette_fill_w200, "Personalize", textPrimary) { onNavigate("personalize") }
            DrawerItem(R.drawable.stream_apps_fill, "Call Status", textPrimary) { onNavigate("status") }
            DrawerItem(R.drawable.event_note_fill, "Notes", textPrimary) { onNavigate("notes") }
            DrawerItem(R.drawable.ic_record, "Recordings", textPrimary) { onNavigate("recordings") }
            DrawerItem(R.drawable.ic_settings_phone_fill, "Manage Calls", textPrimary) { onNavigate("manage") }
            DrawerItem(R.drawable.rule_settings_fill, "After Call Options", textPrimary) { onNavigate("aftercall") }
            DrawerItem(R.drawable.settings_fill, "Settings", textPrimary) { onNavigate("settings") }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(vertical = 5.dp)
            )
            DrawerItem(R.drawable.ic_contact_support_fill, "Contact us", textPrimary) { onNavigate("about") }
            DrawerItem(R.drawable.ic_ios_share_fill, "Share OpenDial", textPrimary) { onShare() }
            DrawerItem(R.drawable.ic_favorite_fill, "Give feedback", textPrimary) { onNavigate("about") }
            DrawerItem(R.drawable.privacy_tip_fill, "Privacy policy", textPrimary) { onNavigate("privacy") }

            // Reference-style filled "Having trouble?" card at the bottom of the list.
            val troubleRed = Color(0xFFE04231)
            Surface(
                onClick = { onNavigate("about") },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 15.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 15.dp, end = 22.dp, top = 15.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_report_fill),
                        contentDescription = null,
                        tint = troubleRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(20.dp))
                    Text(
                        "Having trouble or issue?",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = troubleRed
                    )
                }
            }
            Text(
                "OpenDial ${BuildConfigInfo.VERSION_NAME} · GPL-3.0\nNo ads · No tracking · No INTERNET permission",
                fontSize = 12.sp,
                color = com.danish.opendial.ui.theme.TextGrey,
                modifier = Modifier.padding(horizontal = 25.dp, vertical = 18.dp)
            )
        }
    }
}

@Composable
private fun DrawerItem(iconRes: Int, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 25.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(20.dp))
        Text(
            label,
            fontSize = 14.sp,
            color = tint
        )
    }
}

