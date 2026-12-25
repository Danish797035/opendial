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
import com.danish.opendial.data.BackgroundConfig
import com.danish.opendial.data.BackgroundManager
import com.danish.opendial.data.BackgroundType
import com.danish.opendial.data.BackupManager
import com.danish.opendial.data.CallLogItem
import com.danish.opendial.data.CallLogRepository
import com.danish.opendial.data.ContactItem
import com.danish.opendial.data.ContactsRepository
import com.danish.opendial.data.Favourite
import com.danish.opendial.data.Note
import com.danish.opendial.data.NotesRepository
import com.danish.opendial.data.PrefsStore
import com.danish.opendial.util.PhoneUtils
import com.danish.opendial.util.SystemState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsStore(application)
    private val notesRepo = NotesRepository.get(application)

    var contacts by mutableStateOf<List<ContactItem>>(emptyList())
        private set
    var callLog by mutableStateOf<List<CallLogItem>>(emptyList())
        private set
    var favourites by mutableStateOf<List<Favourite>>(emptyList())
        private set
    var speedDial by mutableStateOf<Map<Int, Favourite>>(emptyMap())
        private set
    var notes by mutableStateOf<List<Note>>(emptyList())
        private set
    var themeMode by mutableStateOf(prefs.themeMode)
        private set
    var background by mutableStateOf(prefs.getBackground())
        private set
    var isDefaultDialer by mutableStateOf(false)
        private set
    var hasContactsPermission by mutableStateOf(false)
        private set
    var hasCallLogPermission by mutableStateOf(false)
        private set
    var hasPhonePermission by mutableStateOf(false)
        private set
    var missingCorePermissions by mutableStateOf<List<String>>(emptyList())
        private set
    var dialDraft by mutableStateOf("")

    private var contactsLoaded = false
    private var callLogLoaded = false
    private var contactsLoading = false
    private var callLogLoading = false

    init {
        loadLocalPrefs()
        refreshSystemState(application)
    }

    private fun loadLocalPrefs() {
        favourites = prefs.getFavourites()
        val savedSpeed = prefs.getSpeedDialNumbers()
        speedDial = savedSpeed.mapNotNull { (key, number) ->
            favourites.firstOrNull { it.number == number }?.let { key to it }
        }.toMap()
        themeMode = prefs.themeMode
        background = prefs.getBackground()
    }

    fun refreshSystemState(context: android.content.Context) {
        val app = context.applicationContext
        val prevContacts = hasContactsPermission
        val prevCallLog = hasCallLogPermission

        isDefaultDialer = SystemState.isDefaultDialer(app)
        hasContactsPermission = SystemState.isGranted(app, Manifest.permission.READ_CONTACTS)
        hasCallLogPermission = SystemState.isGranted(app, Manifest.permission.READ_CALL_LOG)
        hasPhonePermission = SystemState.isGranted(app, Manifest.permission.CALL_PHONE)
        missingCorePermissions = SystemState.missingCorePermissions(app)

        if (!hasContactsPermission) {
            contacts = emptyList()
            contactsLoaded = false
            ContactsRepository.clearAvatarCache()
        }
        if (!hasCallLogPermission) {
            callLog = emptyList()
            callLogLoaded = false
        }

        if (hasContactsPermission && (!prevContacts || !contactsLoaded)) loadContacts()
        if (hasCallLogPermission && (!prevCallLog || !callLogLoaded)) loadCallLog()
    }

    fun refreshOnResume(context: android.content.Context) {
        refreshSystemState(context)
        loadLocalPrefs()
        if (hasContactsPermission && !contactsLoaded) loadContacts()
        if (hasCallLogPermission) loadCallLog()
        loadNotes()
    }

    fun loadContacts() {
        if (contactsLoading) return
        contactsLoading = true
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                ContactsRepository.loadContacts(getApplication())
            }
            contacts = list
            contactsLoaded = true
            contactsLoading = false
        }
    }

    fun reloadContacts() {
        contactsLoaded = false
        loadContacts()
    }

    fun loadCallLog() {
        if (callLogLoading) return
        callLogLoading = true
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                CallLogRepository.loadCallLog(getApplication())
            }
            callLog = list
            callLogLoaded = true
            callLogLoading = false
        }
    }

    fun reloadCallLog() {
        callLogLoaded = false
        loadCallLog()
    }

    fun loadNotes() {
        viewModelScope.launch {
            notes = withContext(Dispatchers.IO) { notesRepo.getAll() }
        }
    }

    fun isFavourite(number: String): Boolean {
        val normalized = PhoneUtils.normalize(number)
        return favourites.any { PhoneUtils.normalize(it.number) == normalized }
    }

    fun toggleFavourite(contact: ContactItem) {
        val existing = favourites.firstOrNull {
            PhoneUtils.normalize(it.number) == contact.normalized
        }
        if (existing != null) {
            removeFavourite(existing)
        } else {
            addFavourite(contact)
        }
    }

    fun addFavourite(contact: ContactItem) {
        if (isFavourite(contact.number)) return
        favourites = favourites + Favourite(contact.contactId, contact.name, contact.number)
        prefs.saveFavourites(favourites)
    }

    fun removeFavourite(favourite: Favourite) {
        val normalized = PhoneUtils.normalize(favourite.number)
        favourites = favourites.filterNot { PhoneUtils.normalize(it.number) == normalized }
        speedDial = speedDial.filterValues { PhoneUtils.normalize(it.number) != normalized }
        persistFavouritesAndSpeedDial()
    }

    fun setSpeedDial(key: Int, contact: ContactItem) {
        if (key !in 2..9) return
        addFavourite(contact)
        val fav = favourites.firstOrNull { PhoneUtils.normalize(it.number) == contact.normalized } ?: return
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
    }

    fun updateThemeMode(mode: String) {
        if (mode != "system" && mode != "light" && mode != "dark") return
        themeMode = mode
        prefs.themeMode = mode
    }

    fun setBackgroundFromUri(uri: Uri, type: BackgroundType) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackgroundManager.saveFromUri(getApplication(), uri, type)
            }
            result.onSuccess {
                background = it
                toast("Call background saved")
            }.onFailure {
                toast("Could not set background: ${it.message ?: "unknown error"}")
            }
        }
    }

    fun removeBackground() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { BackgroundManager.remove(getApplication()) }
            background = BackgroundConfig()
            toast("Call background removed")
        }
    }

    fun addNote(number: String, name: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { notesRepo.insert(number, name, text) }
            loadNotes()
            toast("Note saved")
        }
    }

    fun updateNote(note: Note, number: String, name: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { notesRepo.update(note.id, number, name, text) }
            loadNotes()
            toast("Note updated")
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { notesRepo.delete(note.id) }
            loadNotes()
            toast("Note deleted")
        }
    }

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
                loadNotes()
                toast(
                    "Backup restored: ${summary.favourites} favourites, " +
                        "${summary.notes} notes, ${summary.speedDial} speed-dial keys"
                )
            }.onFailure {
                toast("Import failed: ${it.message ?: "unknown error"}")
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }
}
