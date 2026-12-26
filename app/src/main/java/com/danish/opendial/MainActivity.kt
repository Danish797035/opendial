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
import androidx.compose.foundation.background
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
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.danish.opendial.ui.AboutScreen
import com.danish.opendial.ui.AnsweringStylesScreen
import com.danish.opendial.ui.AppIconScreen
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
import com.danish.opendial.ui.DialpadSheet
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDialIntent(intent)
        handleOpenIntent(intent)

        setContent {
            val vm = viewModel
            OpenDialTheme(themeMode = vm.themeMode) {
                DialerRoot(
                    vm = vm,
                    dialRequest = pendingDial.value,
                    openNotesRequest = openNotesRequest.value,
                    onDialRequestHandled = { pendingDial.value = null },
                    onOpenNotesHandled = { openNotesRequest.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
        handleOpenIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshOnResume(this)
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_DIAL && action != Intent.ACTION_VIEW &&
            action != Intent.ACTION_CALL_BUTTON
        ) return
        val data: Uri? = intent.data
        val isTel = data != null && data.scheme.equals("tel", ignoreCase = true)
        val number = if (isTel) data?.schemeSpecificPart?.let { Uri.decode(it) }?.trim().orEmpty() else ""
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialerRoot(
    vm: DialerViewModel,
    dialRequest: String?,
    openNotesRequest: Boolean,
    onDialRequestHandled: () -> Unit,
    onOpenNotesHandled: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var stack by rememberSaveable { mutableStateOf(listOf("home")) }
    var selectedTabName by rememberSaveable { mutableStateOf(BottomTab.RECENTS.name) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(RecentFilter.ALL.name) }
    var showDialpad by rememberSaveable { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }

    val selectedTab = BottomTab.entries.firstOrNull { it.name == selectedTabName } ?: BottomTab.RECENTS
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
            stack = listOf("home")
            searchActive = false
            showDialpad = true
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

    if (route == "home") {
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
                        filterLabel = currentFilter.label,
                        onGroups = { push("groups") }
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        BottomTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab && !searchActive,
                                onClick = {
                                    selectedTabName = tab.name
                                    searchActive = false
                                    searchQuery = ""
                                    if (tab == BottomTab.RECENTS && vm.hasCallLogPermission) vm.reloadCallLog()
                                    if (tab == BottomTab.CONTACTS && vm.hasContactsPermission) vm.reloadContacts()
                                },
                                icon = {
                                    Icon(painterResource(tab.icon), contentDescription = tab.label)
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
                                onOpenDialpad = { showDialpad = true },
                                onOpenHistory = { number -> push("history:" + Uri.encode(number)) },
                                onOpenContact = { number -> push("contact:" + Uri.encode(number)) },
                                onRequestPermissions = requestPermissions,
                                onRequestDefaultDialer = requestDefaultDialer
                            )
                            BottomTab.CONTACTS -> ContactsTab(
                                vm = vm,
                                onOpenDialpad = { showDialpad = true },
                                onOpenContact = { number -> push("contact:" + Uri.encode(number)) },
                                onRequestPermissions = requestPermissions
                            )
                        }
                    }
                }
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
                    onOpenAppearance = { push("appearance") },
                    onOpenBackup = { push("backup") },
                    onOpenRecentlyDeleted = { push("deleted") },
                    onOpenPrivacy = { push("privacy") },
                    onOpenAbout = { push("about") },
                    onOpenCustomize = { push("customize") },
                    onOpenPersonalize = { push("personalize") },
                    onOpenManageCalls = { push("manage") },
                    onOpenAfterCall = { push("aftercall") },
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
                    onOpenAppIcon = { push("icons") }
                )
                route == "styles" -> AnsweringStylesScreen(vm = vm, onBack = { pop() })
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
                route == "privacy" -> PrivacyScreen(onBack = { pop() })
                route == "about" -> AboutScreen(onBack = { pop() })
                else -> {
                    LaunchedEffect(route) { stack = listOf("home") }
                }
            }
        }
    }

    if (showDialpad) {
        DialpadSheet(vm = vm, onDismiss = { showDialpad = false })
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
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFF365A), Color(0xFFB3123A))
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_icon_glyph_default),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            "OpenDial",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Private dialer · no ads · no internet",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Full-featured dialer · every feature unlocked free",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
            Spacer(Modifier.height(8.dp))
            DrawerItem(R.drawable.ic_wallpaper, "Customize call screen") { onNavigate("customize") }
            DrawerItem(R.drawable.ic_palette, "Personalize") { onNavigate("personalize") }
            DrawerItem(R.drawable.ic_mood, "Call Status") { onNavigate("status") }
            DrawerItem(R.drawable.ic_notes, "Notes") { onNavigate("notes") }
            DrawerItem(R.drawable.ic_style, "Manage Calls") { onNavigate("manage") }
            DrawerItem(R.drawable.ic_voicemail, "After Call Options") { onNavigate("aftercall") }
            DrawerItem(R.drawable.ic_settings, "Settings") { onNavigate("settings") }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                "MORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 22.dp, top = 4.dp, bottom = 4.dp)
            )
            DrawerItem(R.drawable.ic_delete, "Recently deleted") { onNavigate("deleted") }
            DrawerItem(R.drawable.ic_backup, "Backup & restore") { onNavigate("backup") }
            DrawerItem(R.drawable.ic_share, "Share OpenDial") { onShare() }
            DrawerItem(R.drawable.ic_lock, "Privacy") { onNavigate("privacy") }
            DrawerItem(R.drawable.ic_info, "About OpenDial") { onNavigate("about") }
            Spacer(Modifier.height(16.dp))
            Text(
                "Version ${BuildConfigInfo.VERSION_NAME} · GPL-3.0\nNo ads · No tracking · No INTERNET permission",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DrawerItem(iconRes: Int, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
