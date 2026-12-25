package com.danish.opendial

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.danish.opendial.ui.ContactsScreen
import com.danish.opendial.ui.FavouritesScreen
import com.danish.opendial.ui.KeypadScreen
import com.danish.opendial.ui.NotesScreen
import com.danish.opendial.ui.RecentsScreen
import com.danish.opendial.ui.SettingsScreen
import com.danish.opendial.ui.theme.OpenDialTheme
import com.danish.opendial.util.SystemState

private enum class DialerTab(val label: String, @DrawableRes val icon: Int) {
    KEYPAD("Keypad", R.drawable.ic_dialpad),
    RECENTS("Recents", R.drawable.ic_history),
    CONTACTS("Contacts", R.drawable.ic_contacts),
    FAVOURITES("Favourites", R.drawable.ic_star),
    NOTES("Notes", R.drawable.ic_notes)
}

class MainActivity : ComponentActivity() {

    private val viewModel: DialerViewModel by viewModels()
    private val pendingDial = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDialIntent(intent)

        setContent {
            val vm = viewModel
            val request = pendingDial.value
            OpenDialTheme(themeMode = vm.themeMode) {
                DialerRoot(
                    vm = vm,
                    dialRequest = request,
                    onDialRequestHandled = { pendingDial.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshOnResume(this)
    }

    private fun handleDialIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_DIAL && action != Intent.ACTION_VIEW) return
        val data: Uri? = intent.data
        if (data == null || !data.scheme.equals("tel", ignoreCase = true)) return
        val number = data.schemeSpecificPart?.let { Uri.decode(it) }?.trim().orEmpty()
        if (number.isNotEmpty()) {
            pendingDial.value = number
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialerRoot(
    vm: DialerViewModel,
    dialRequest: String?,
    onDialRequestHandled: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(DialerTab.KEYPAD) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(dialRequest) {
        if (!dialRequest.isNullOrBlank()) {
            vm.dialDraft = dialRequest
            showSettings = false
            selectedTab = DialerTab.KEYPAD
            onDialRequestHandled()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshOnResume(context)
    }
    val defaultDialerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        vm.refreshOnResume(context)
    }

    val requestPermissions: () -> Unit = {
        val missing = SystemState.missingCorePermissions(context)
        if (missing.isEmpty()) {
            vm.refreshOnResume(context)
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }
    val requestDefaultDialer: () -> Unit = {
        try {
            defaultDialerLauncher.launch(SystemState.defaultDialerRequestIntent(context))
        } catch (_: Exception) {
            // Some devices do not expose the role picker; the user can pick OpenDial in system settings.
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (showSettings) "Settings" else "OpenDial") },
                navigationIcon = {
                    if (showSettings) {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (!showSettings) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = "Settings"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            if (!showSettings) {
                NavigationBar {
                    DialerTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                if (tab == DialerTab.RECENTS && vm.hasCallLogPermission) {
                                    vm.reloadCallLog()
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.icon),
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
            if (showSettings) {
                SettingsScreen(
                    vm = vm,
                    onRequestDefaultDialer = requestDefaultDialer,
                    onRequestPermissions = requestPermissions
                )
            } else {
                when (selectedTab) {
                    DialerTab.KEYPAD -> KeypadScreen(
                        vm = vm,
                        onRequestDefaultDialer = requestDefaultDialer,
                        onRequestPermissions = requestPermissions
                    )
                    DialerTab.RECENTS -> RecentsScreen(
                        vm = vm,
                        onRequestPermissions = requestPermissions
                    )
                    DialerTab.CONTACTS -> ContactsScreen(
                        vm = vm,
                        onRequestPermissions = requestPermissions
                    )
                    DialerTab.FAVOURITES -> FavouritesScreen(
                        vm = vm,
                        onRequestPermissions = requestPermissions
                    )
                    DialerTab.NOTES -> NotesScreen(vm = vm)
                }
            }
        }
    }
}
