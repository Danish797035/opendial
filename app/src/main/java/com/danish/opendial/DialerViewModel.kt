package com.danish.opendial

import android.Manifest
import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.danish.opendial.data.AppCustomSettings
import com.danish.opendial.data.BackgroundConfig
import com.danish.opendial.data.BackgroundManager
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.BackupManager
import com.danish.opendial.data.CallGroup
import com.danish.opendial.data.CallLogAccess
import com.danish.opendial.data.CallLogItem
import com.danish.opendial.data.CallLogRepository
import com.danish.opendial.data.CallLogResult
import com.danish.opendial.data.CallProfile
import com.danish.opendial.data.ContactItem
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.CustomizationData
import com.danish.opendial.data.CustomizationStore
import com.danish.opendial.data.Favourite
import com.danish.opendial.data.Note
import com.danish.opendial.data.NotesRepository
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.data.RecentlyDeletedRepository
import com.danish.opendial.data.UiPrefs
import com.danish.opendial.util.AnswerGestureResolve
import com.danish.opendial.util.AppIcons
import com.danish.opendial.util.NoteReminders
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.RecentCallGroup
import com.danish.opendial.util.RecentsGrouping
import com.danish.opendial.util.SystemState
import com.danish.opendial.util.WhatsAppIndex
import com.danish.opendial.util.WhatsAppLookup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsStore(application)
    private val notesRepo = NotesRepository.get(application)
    private val customStore = CustomizationStore(application)
    private val deletedRepo = RecentlyDeletedRepository.get(application)

    var contacts by mutableStateOf<List<ContactItem>>(emptyList())
        private set
    private var contactsByNormalized: Map<String, ContactItem> = emptyMap()
    var whatsAppIndex by mutableStateOf(WhatsAppIndex.EMPTY)
        private set
    private val _callLog = MutableStateFlow<List<CallLogItem>>(emptyList())
    val callLog: StateFlow<List<CallLogItem>> = _callLog.asStateFlow()
    val groupedCallLog: StateFlow<List<RecentCallGroup>> = _callLog
        .map { RecentsGrouping.group(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    var favourites by mutableStateOf<List<Favourite>>(emptyList())
        private set
    var speedDial by mutableStateOf<Map<Int, Favourite>>(emptyMap())
        private set
    var notes by mutableStateOf<List<Note>>(emptyList())
        private set
    var deletedCalls by mutableStateOf<List<RecentlyDeletedRepository.DeletedCall>>(emptyList())
        private set
    var custom by mutableStateOf(CustomizationData())
        private set
    var themeMode by mutableStateOf(prefs.themeMode)
        private set
    var uiPrefs by mutableStateOf(prefs.getUiPrefs())
        private set
    var background by mutableStateOf(prefs.getBackground())
        private set
    var isDefaultDialer by mutableStateOf(false)
        private set
    var isCallScreeningRole by mutableStateOf(false)
        private set
    var hasContactsPermission by mutableStateOf(false)
        private set
    var hasCallLogPermission by mutableStateOf(false)
        private set
    var callLogRestricted by mutableStateOf(false)
        private set
    var hasPhonePermission by mutableStateOf(false)
        private set
    var missingCorePermissions by mutableStateOf<List<String>>(emptyList())
        private set
    var dialDraft by mutableStateOf("")

    private var contactsLoaded = false
    private var callLogLoaded = false
    private var contactsLoading = false
    private var whatsAppRefreshing = false
    private var contactsJob: Job? = null
    private var whatsAppJob: Job? = null
    private var notesJob: Job? = null
    private var callLogObserverJob: Job? = null
    private var callLogRefreshJob: Job? = null
    private var callLogObserveRequested = false
    private val appIconMutex = Mutex()

    init {
        loadLocalPrefs()
        custom = customStore.load()
        refreshSystemState(application)
        loadNotes()
        loadDeleted()
    }

    private fun loadLocalPrefs() {
        favourites = prefs.getFavourites()
        val savedSpeed = prefs.getSpeedDialNumbers()
        speedDial = savedSpeed.mapNotNull { (key, number) ->
            favourites.firstOrNull { PhoneUtils.normalize(it.number) == PhoneUtils.normalize(number) }
                ?.let { key to it }
        }.toMap()
        themeMode = prefs.themeMode
        uiPrefs = prefs.getUiPrefs()
        background = prefs.getBackground()
    }

    fun refreshSystemState(context: android.content.Context) {
        val app = context.applicationContext
        val prevContacts = hasContactsPermission
        val prevCallLog = hasCallLogPermission

        isDefaultDialer = SystemState.isDefaultDialer(app)
        isCallScreeningRole = SystemState.isCallScreeningRoleHeld(app)
        hasContactsPermission = SystemState.isGranted(app, Manifest.permission.READ_CONTACTS)
        hasCallLogPermission = SystemState.isGranted(app, Manifest.permission.READ_CALL_LOG)
        hasPhonePermission = SystemState.isGranted(app, Manifest.permission.CALL_PHONE)
        missingCorePermissions = SystemState.missingCorePermissions(app)

        if (!hasContactsPermission) {
            contactsJob?.cancel()
            contactsJob = null
            whatsAppJob?.cancel()
            whatsAppJob = null
            contactsLoading = false
            whatsAppRefreshing = false
            contacts = emptyList()
            contactsByNormalized = emptyMap()
            whatsAppIndex = WhatsAppIndex.EMPTY
            contactsLoaded = false
            ContactsRepository.clearAvatarCache()
        }
        if (!hasCallLogPermission) {
            _callLog.value = emptyList()
            callLogRestricted = false
            callLogLoaded = false
            callLogRefreshJob?.cancel()
            callLogRefreshJob = null
        }

        if (hasContactsPermission && (!prevContacts || !contactsLoaded)) loadContacts()
        if (hasCallLogPermission) {
            syncCallLogObserver()
            if (callLogObserverJob?.isActive != true && (!prevCallLog || !callLogLoaded)) loadCallLog()
        } else {
            syncCallLogObserver()
        }
    }

    fun refreshOnResume(context: android.content.Context) {
        refreshSystemState(context)
        loadLocalPrefs()
        custom = customStore.load()
        if (hasContactsPermission && !contactsLoaded) loadContacts()
        else if (hasContactsPermission) refreshWhatsAppIndex()
        if (hasCallLogPermission) loadCallLog()
        loadNotes()
        loadDeleted()
    }

    /** Instant O(1) lookup against the cached offline WhatsApp index. */
    fun whatsAppPhone(rawNumber: String): String? =
        WhatsAppLookup.resolvePhone(rawNumber, whatsAppIndex)

    fun hasWhatsApp(rawNumber: String): Boolean = whatsAppPhone(rawNumber) != null

    fun loadContacts() {
        if (contactsLoading) return
        contactsLoading = true
        whatsAppJob?.cancel()
        whatsAppJob = null
        whatsAppRefreshing = false
        contactsJob?.cancel()
        contactsJob = viewModelScope.launch {
            val (list, waIndex, indexMap) = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val loaded = ContactsRepository.loadContacts(app)
                val map = HashMap<String, ContactItem>(loaded.size * 2)
                for (c in loaded) {
                    if (c.normalized.isNotEmpty() && c.normalized !in map) {
                        map[c.normalized] = c
                    }
                }
                Triple(loaded, ContactsRepository.loadWhatsAppIndex(app, loaded), map)
            }
            if (!hasContactsPermission) {
                contactsLoading = false
                return@launch
            }
            contacts = list
            contactsByNormalized = indexMap
            whatsAppIndex = waIndex
            contactsLoaded = true
            contactsLoading = false
        }
    }

    private fun refreshWhatsAppIndex() {
        if (whatsAppRefreshing || contactsLoading) return
        val snapshot = contacts
        whatsAppRefreshing = true
        whatsAppJob?.cancel()
        whatsAppJob = viewModelScope.launch {
            val waIndex = withContext(Dispatchers.IO) {
                ContactsRepository.loadWhatsAppIndex(getApplication(), snapshot)
            }
            if (hasContactsPermission) whatsAppIndex = waIndex
            whatsAppRefreshing = false
        }
    }

    fun reloadContacts() {
        contactsLoaded = false
        loadContacts()
    }

    fun loadCallLog() {
        callLogRefreshJob?.cancel()
        callLogRefreshJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                CallLogRepository.loadCallLogResult(getApplication())
            }
            applyCallLogResult(result)
        }
    }

    fun reloadCallLog() {
        callLogLoaded = false
        loadCallLog()
    }

    /** Registers the CallLog ContentObserver while the UI is started (call from onStart). */
    fun startCallLogObserver() {
        callLogObserveRequested = true
        syncCallLogObserver()
    }

    /** Unregisters the CallLog ContentObserver when the UI is stopped (call from onStop). */
    fun stopCallLogObserver() {
        callLogObserveRequested = false
        stopCallLogObserverJob()
    }

    private fun syncCallLogObserver() {
        if (callLogObserveRequested && hasCallLogPermission) {
            if (callLogObserverJob?.isActive == true) return
            callLogObserverJob = viewModelScope.launch {
                CallLogRepository.observeCallLog(getApplication()).collect { result ->
                    applyCallLogResult(result)
                }
            }
        } else {
            stopCallLogObserverJob()
        }
    }

    private fun stopCallLogObserverJob() {
        callLogObserverJob?.cancel()
        callLogObserverJob = null
    }

    private fun applyCallLogResult(result: CallLogResult) {
        when (result.access) {
            CallLogAccess.NO_PERMISSION -> {
                callLogRestricted = false
                _callLog.value = emptyList()
                callLogLoaded = false
                hasCallLogPermission = false
                missingCorePermissions = SystemState.missingCorePermissions(getApplication())
                stopCallLogObserverJob()
            }
            CallLogAccess.RESTRICTED -> {
                callLogRestricted = true
                _callLog.value = emptyList()
                callLogLoaded = true
            }
            CallLogAccess.OK -> {
                callLogRestricted = false
                _callLog.value = result.items
                callLogLoaded = true
                if (!hasCallLogPermission) {
                    hasCallLogPermission = true
                    missingCorePermissions = SystemState.missingCorePermissions(getApplication())
                }
            }
        }
    }

    fun loadNotes() {
        notesJob?.cancel()
        notesJob = viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { notesRepo.getAll() }
            notes = list
            withContext(Dispatchers.IO) { NoteReminders.rescheduleAll(getApplication(), list) }
        }
    }

    fun loadDeleted() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val days = customStore.load().settings.recentlyDeletedDays
                val cutoff = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
                val all = deletedRepo.getAll()
                val expired = all.filter { it.deletedAt < cutoff }
                expired.forEach { deletedRepo.delete(it.id) }
                all.filter { it.deletedAt >= cutoff }
            }
            deletedCalls = result
        }
    }

    private fun syncCustom(): CustomizationData {
        val data = customStore.load()
        custom = data
        return data
    }

    // ---- contacts / favourites / speed dial -----------------------------

    fun findContact(number: String): ContactItem? {
        if (number.isBlank()) return null
        val key = PhoneUtils.normalize(number)
        if (key.isEmpty()) return null
        return contactsByNormalized[key] ?: contacts.firstOrNull { it.normalized == key }
    }

    fun contactName(number: String): String? = findContact(number)?.name

    private fun favKey(number: String): String =
        PhoneUtils.normalize(number).ifEmpty { number.trim() }

    fun isFavourite(number: String): Boolean {
        val key = favKey(number)
        if (key.isEmpty()) return false
        return favourites.any { favKey(it.number) == key }
    }

    fun toggleFavourite(contact: ContactItem) {
        val key = favKey(contact.number)
        val existing = favourites.firstOrNull { favKey(it.number) == key }
        if (existing != null) removeFavourite(existing) else addFavourite(contact)
    }

    fun addFavourite(contact: ContactItem) {
        if (isFavourite(contact.number)) return
        favourites = favourites + Favourite(contact.contactId, contact.name, contact.number)
        persistFavouritesAndSpeedDial()
    }

    fun removeFavourite(favourite: Favourite) {
        val key = favKey(favourite.number)
        favourites = favourites.filterNot { favKey(it.number) == key }
        speedDial = speedDial.filterValues { favKey(it.number) != key }
        persistFavouritesAndSpeedDial()
    }

    fun reorderFavourite(from: Int, to: Int) {
        if (from !in favourites.indices || to !in favourites.indices || from == to) return
        val list = favourites.toMutableList()
        val item = list.removeAt(from)
        list.add(to, item)
        favourites = list
        persistFavouritesAndSpeedDial()
    }

    fun setSpeedDial(key: Int, number: String, name: String) {
        if (key !in 2..9) return
        val existing = favourites.firstOrNull { PhoneUtils.normalize(it.number) == PhoneUtils.normalize(number) }
        var fav = existing
        if (fav == null) {
            fav = Favourite(contactId = -1L, name = name.ifBlank { number }, number = number)
            favourites = favourites + fav
        }
        speedDial = speedDial + (key to fav)
        persistFavouritesAndSpeedDial()
    }

    fun clearSpeedDial(key: Int) {
        speedDial = speedDial - key
        persistFavouritesAndSpeedDial()
    }

    private fun persistFavouritesAndSpeedDial() {
        prefs.saveFavourites(favourites)
        prefs.saveSpeedDialNumbers(speedDial.mapValues { it.value.number })
        com.danish.opendial.widget.QuickDialWidgetProvider.refreshAll(getApplication())
    }

    fun updateThemeMode(mode: String) {
        if (mode != "system" && mode != "light" && mode != "dark") return
        themeMode = mode
        prefs.themeMode = mode
    }

    fun updateUiPrefs(transform: (UiPrefs) -> UiPrefs) {
        uiPrefs = transform(uiPrefs)
        prefs.saveUiPrefs(uiPrefs)
    }

    // ---- call screen / media --------------------------------------------

    fun setBackgroundFromUri(uri: Uri, type: BackgroundType) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackgroundManager.saveFromUri(getApplication(), uri, type)
            }
            result.onSuccess { config ->
                background = config
                syncCustom()
                toast("Call screen background saved")
            }.onFailure {
                toast("Could not set background: ${it.message ?: "unknown error"}")
            }
        }
    }

    fun removeBackground() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { BackgroundManager.remove(getApplication()) }
            background = BackgroundConfig()
            toast("Call screen background removed")
        }
    }

    fun setDefaultGradient(wallpaperId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                BackgroundManager.remove(getApplication())
                prefs.saveBackground(BackgroundConfig(BackgroundType.GRADIENT, wallpaperId))
            }
            background = PrefsStore(getApplication()).getBackground()
            toast("Call screen background saved")
        }
    }

    fun setContactGradient(number: String, wallpaperId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                customStore.setContactBackground(number, BackgroundType.GRADIENT, wallpaperId)
            }
            syncCustom()
            toast("Contact background saved")
        }
    }

    fun setGroupGradient(groupId: String, wallpaperId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                customStore.setGroupBackground(groupId, BackgroundType.GRADIENT, wallpaperId)
            }
            syncCustom()
            toast("Group background saved")
        }
    }

    fun setProfileGradient(profileId: String, wallpaperId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                customStore.setProfileBackground(profileId, BackgroundType.GRADIENT, wallpaperId)
            }
            syncCustom()
            toast("Profile background saved")
        }
    }

    /** Restores default app settings; contacts, groups, profiles and blocked numbers are kept. */
    fun resetDefaultSettings() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                BackgroundManager.remove(getApplication())
                prefs.themeMode = "system"
                prefs.saveUiPrefs(UiPrefs())
                val data = customStore.load()
                customStore.save(data.copy(settings = AppCustomSettings()))
            }
            themeMode = prefs.themeMode
            uiPrefs = prefs.getUiPrefs()
            background = BackgroundConfig()
            custom = customStore.load()
            applyAppIconSerialized(custom.settings.appIcon)
            toast("Default settings restored")
        }
    }

    fun setContactBackground(number: String, uri: Uri, type: BackgroundType) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val path = BackgroundManager.copyToPrivate(getApplication(), uri, "contact_bg")
                        .getOrThrow()
                    customStore.setContactBackground(number, type, path)
                }
            }
            result.onSuccess {
                syncCustom()
                toast("Contact background saved")
            }.onFailure { toast("Could not save background: ${it.message ?: "unknown error"}") }
        }
    }

    fun removeContactBackground(number: String) {
        syncCustomAfter { customStore.removeContactBackground(number) }
        toast("Contact background removed")
    }

    fun setContactRingtone(number: String, uri: Uri, isVideo: Boolean) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val prefix = if (isVideo) "video_ringtone" else "ringtone"
                    val path = BackgroundManager.copyToPrivate(getApplication(), uri, prefix).getOrThrow()
                    customStore.setContactRingtone(number, path, isVideo)
                }
            }
            result.onSuccess {
                syncCustom()
                toast(if (isVideo) "Video ringtone saved" else "Ringtone saved")
            }.onFailure { toast("Could not save ringtone: ${it.message ?: "unknown error"}") }
        }
    }

    fun clearContactRingtone(number: String, isVideo: Boolean) {
        syncCustomAfter { customStore.clearContactRingtone(number, isVideo) }
        toast(if (isVideo) "Video ringtone removed" else "Ringtone removed")
    }

    fun setDefaultRingtone(uri: Uri?) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val previous = customStore.load().settings.defaultRingtoneUri
                    if (uri == null) {
                        customStore.updateSettings { it.copy(defaultRingtoneUri = "") }
                        if (previous.isNotBlank()) BackgroundManager.deletePrivate(getApplication(), previous)
                    } else {
                        val path = BackgroundManager.copyToPrivate(getApplication(), uri, "default_ringtone").getOrThrow()
                        customStore.updateSettings { it.copy(defaultRingtoneUri = path) }
                        if (previous.isNotBlank() && previous != path) {
                            BackgroundManager.deletePrivate(getApplication(), previous)
                        }
                    }
                }
            }
            custom = customStore.load()
            result.onSuccess { toast(if (uri == null) "Default ringtone cleared" else "Default ringtone saved") }
                .onFailure { toast("Could not save ringtone: ${it.message ?: "unknown error"}") }
        }
    }

    fun setContactStatus(number: String, emoji: String, text: String) {
        syncCustomAfter { customStore.setContactStatus(number, emoji, text) }
        toast("Call status saved")
    }

    fun removeContactStatus(number: String) {
        syncCustomAfter { customStore.removeContactStatus(number) }
        toast("Call status removed")
    }

    fun setContactGroup(number: String, groupId: String?) {
        syncCustomAfter { customStore.setContactGroup(number, groupId) }
    }

    fun setBlocked(number: String, blocked: Boolean) {
        syncCustomAfter { customStore.setBlocked(number, blocked) }
        toast(if (blocked) "Number blocked" else "Number unblocked")
    }

    fun isBlocked(number: String): Boolean {
        val key = CustomizationStore.keyOf(number)
        return key.isNotEmpty() && key in custom.blockedNumbers
    }

    fun addBlockedPrefix(rawRule: String) {
        val normalized = com.danish.opendial.util.SpamShield.normalizeRule(rawRule)
        if (normalized.isEmpty()) {
            toast("Enter at least 3 digits (e.g. 140*)")
            return
        }
        syncCustomAfter { customStore.addBlockedPrefix(normalized) }
        toast("Blocked prefix $normalized")
    }

    fun removeBlockedPrefix(rule: String) {
        syncCustomAfter { customStore.removeBlockedPrefix(rule) }
        toast("Removed prefix $rule")
    }

    fun setBlockPrivateNumbers(enabled: Boolean) {
        syncCustomAfter { customStore.setBlockPrivateNumbers(enabled) }
    }

    fun setVipBypassSpamShield(enabled: Boolean) {
        syncCustomAfter { customStore.setVipBypassSpamShield(enabled) }
    }

    fun saveQuickRejectMessages(messages: List<String>) {
        syncCustomAfter { customStore.setQuickRejectMessages(messages) }
        toast(if (messages.isEmpty()) "Reset to default quick replies" else "Quick replies saved")
    }

    fun setGroupBackground(groupId: String, uri: Uri, type: BackgroundType) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val path = BackgroundManager.copyToPrivate(getApplication(), uri, "group_bg").getOrThrow()
                    customStore.setGroupBackground(groupId, type, path)
                }
            }
            result.onSuccess {
                syncCustom()
                toast("Group background saved")
            }.onFailure { toast("Could not save background: ${it.message ?: "unknown error"}") }
        }
    }

    fun removeGroupBackground(groupId: String) {
        syncCustomAfter { customStore.removeGroupBackground(groupId) }
    }

    fun setGroupRingtone(groupId: String, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val path = BackgroundManager.copyToPrivate(getApplication(), uri, "group_ringtone").getOrThrow()
                    customStore.setGroupRingtone(groupId, path)
                }
            }
            result.onSuccess {
                syncCustom()
                toast("Group ringtone saved")
            }.onFailure { toast("Could not save ringtone: ${it.message ?: "unknown error"}") }
        }
    }

    fun removeGroupRingtone(groupId: String) {
        syncCustomAfter { customStore.setGroupRingtone(groupId, null) }
    }

    fun addGroup(name: String, numbers: List<String>) {
        syncCustomAfter { customStore.addGroup(name, numbers) }
        toast("Group created")
    }

    fun updateGroup(group: CallGroup) {
        syncCustomAfter { customStore.updateGroup(group) }
    }

    fun deleteGroup(groupId: String) {
        syncCustomAfter { customStore.removeGroup(groupId) }
        toast("Group deleted")
    }

    fun addProfile(name: String, startHour: Int, endHour: Int, daysMask: Int, action: String) {
        syncCustomAfter { customStore.addProfile(name, startHour, endHour, daysMask, action) }
        toast("Profile created")
    }

    fun updateProfile(profile: CallProfile) {
        syncCustomAfter { customStore.updateProfile(profile) }
    }

    fun deleteProfile(profileId: String) {
        syncCustomAfter { customStore.removeProfile(profileId) }
        toast("Profile deleted")
    }

    fun setProfileBackground(profileId: String, uri: Uri, type: BackgroundType) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val path = BackgroundManager.copyToPrivate(getApplication(), uri, "profile_bg").getOrThrow()
                    customStore.setProfileBackground(profileId, type, path)
                }
            }
            result.onSuccess {
                syncCustom()
                toast("Profile background saved")
            }.onFailure { toast("Could not save background: ${it.message ?: "unknown error"}") }
        }
    }

    fun removeProfileBackground(profileId: String) {
        syncCustomAfter { customStore.removeProfileBackground(profileId) }
    }

    fun setProfileRingtone(profileId: String, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val path = BackgroundManager.copyToPrivate(getApplication(), uri, "profile_ringtone").getOrThrow()
                    customStore.setProfileRingtone(profileId, path)
                }
            }
            result.onSuccess {
                syncCustom()
                toast("Profile ringtone saved")
            }.onFailure { toast("Could not save ringtone: ${it.message ?: "unknown error"}") }
        }
    }

    fun removeProfileRingtone(profileId: String) {
        syncCustomAfter { customStore.setProfileRingtone(profileId, null) }
    }

    private fun syncCustomAfter(block: () -> CustomizationData) {
        syncCustom()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { block() }
            custom = customStore.load()
        }
    }

    fun updateSettings(transform: (AppCustomSettings) -> AppCustomSettings) {
        customStore.updateSettings(transform)
        custom = customStore.load()
    }

    fun setAnswerStyle(style: String) {
        // Picking a style clears any explicit gesture override so its pickup layout shows.
        updateSettings {
            it.copy(answerStyle = style, answerGesture = AnswerGestureResolve.STYLE_PICK_GESTURE)
        }
    }

    private suspend fun applyAppIconSerialized(id: String): Boolean =
        appIconMutex.withLock {
            withContext(Dispatchers.IO) { AppIcons.apply(getApplication(), id) }
        }

    fun applyAppIcon(id: String) {
        updateSettings { it.copy(appIcon = id) }
        viewModelScope.launch {
            val ok = applyAppIconSerialized(id)
            toast(
                if (ok) "App icon changed. It may take a moment to update on the home screen."
                else "Could not change app icon"
            )
        }
    }

    /** Returns the active custom ringtone / video ringtone for a number, if any. */
    fun resolvedForNumber(number: String): com.danish.opendial.data.ResolvedCall =
        customStore.resolveForCall(getApplication(), number)

    // ---- notes ----------------------------------------------------------

    fun addNote(number: String, name: String, text: String, reminderAt: Long = 0L) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) {
                notesRepo.insert(number, name, text, reminderAt = reminderAt)
            }
            if (reminderAt > System.currentTimeMillis()) {
                NoteReminders.schedule(getApplication(), id, name.ifBlank { number.ifBlank { "Note reminder" } }, text, reminderAt)
            }
            loadNotes()
            toast(if (reminderAt > 0) "Note saved with reminder" else "Note saved")
        }
    }

    fun updateNote(note: Note, number: String, name: String, text: String, reminderAt: Long = 0L) {
        if (text.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { notesRepo.update(note.id, number, name, text, reminderAt) }
            NoteReminders.cancel(getApplication(), note.id)
            if (reminderAt > System.currentTimeMillis()) {
                NoteReminders.schedule(
                    getApplication(), note.id,
                    name.ifBlank { number.ifBlank { "Note reminder" } }, text, reminderAt
                )
            }
            loadNotes()
            toast("Note updated")
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            NoteReminders.cancel(getApplication(), note.id)
            withContext(Dispatchers.IO) { notesRepo.delete(note.id) }
            loadNotes()
            toast("Note deleted")
        }
    }

    // ---- recents / recently deleted ------------------------------------

    fun deleteCallLogEntries(items: List<CallLogItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val moved = withContext(Dispatchers.IO) {
                var count = 0
                items.forEach { item ->
                    val backupId = deletedRepo.insert(item)
                    val removed = CallLogRepository.deleteFromSystem(getApplication(), item.id)
                    if (removed) {
                        count++
                    } else if (backupId > 0L) {
                        deletedRepo.delete(backupId)
                    }
                }
                count
            }
            loadCallLog()
            loadDeleted()
            if (moved > 0) toast("$moved call(s) moved to Recently deleted")
            else toast("Could not delete call log. Make OpenDial the default dialer.")
        }
    }

    fun restoreDeletedCall(entry: RecentlyDeletedRepository.DeletedCall) {
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                val ok = CallLogRepository.restoreToSystem(getApplication(), entry)
                if (ok) deletedRepo.delete(entry.id)
                ok
            }
            if (restored) {
                loadDeleted()
                loadCallLog()
                toast("Call restored")
            } else {
                toast("Could not restore: make OpenDial the default dialer")
            }
        }
    }

    fun deleteDeletedCall(entry: RecentlyDeletedRepository.DeletedCall) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { deletedRepo.delete(entry.id) }
            loadDeleted()
        }
    }

    fun clearRecentlyDeleted() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { deletedRepo.clear() }
            loadDeleted()
            toast("Recently deleted cleared")
        }
    }

    // ---- backup ---------------------------------------------------------

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.export(getApplication(), uri)
            result.onSuccess { toast("Backup exported") }
                .onFailure { toast("Export failed: ${it.message ?: "unknown error"}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.import(getApplication(), uri)
            result.onSuccess { summary ->
                loadLocalPrefs()
                custom = customStore.load()
                com.danish.opendial.widget.QuickDialWidgetProvider.refreshAll(getApplication())
                loadNotes()
                loadDeleted()
                loadCallLog()
                applyAppIconSerialized(custom.settings.appIcon)
                toast(
                    "Backup restored: ${summary.favourites} favourites, ${summary.notes} notes, " +
                        "${summary.customProfiles} profiles, ${summary.deletedCalls} recently deleted"
                )
            }.onFailure {
                toast("Import failed: ${it.message ?: "unknown error"}")
            }
        }
    }

    fun exportZipBackup(
        uri: Uri,
        includeMedia: Boolean,
        includeCallLogs: Boolean,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                com.danish.opendial.data.ZipBackupManager.exportZip(
                    context = getApplication(),
                    destination = uri,
                    includeCallLogs = includeCallLogs,
                    includeMedia = includeMedia
                )
            }
            onDone(result)
        }
    }

    fun importZipBackup(
        uri: Uri,
        restoreCallLogs: Boolean,
        onDone: (Result<com.danish.opendial.data.ZipBackupManager.ZipSummary>) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                com.danish.opendial.data.ZipBackupManager.importZip(
                    context = getApplication(),
                    source = uri,
                    restoreCallLogs = restoreCallLogs
                )
            }
            result.onSuccess {
                loadLocalPrefs()
                custom = customStore.load()
                com.danish.opendial.widget.QuickDialWidgetProvider.refreshAll(getApplication())
                loadNotes()
                loadDeleted()
                loadCallLog()
                applyAppIconSerialized(custom.settings.appIcon)
            }
            onDone(result)
        }
    }

    private fun toast(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }
}
