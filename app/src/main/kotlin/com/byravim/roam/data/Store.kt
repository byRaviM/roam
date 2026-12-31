package com.byravim.roam.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import android.util.Log
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class BackupState(
    val fileName: String? = null,
    val lastSaved: Long = 0,
    val saving: Boolean = false,
    val error: String? = null,
)

/** Travels on disk, plus the copy in a backup file the user chose (in Google Drive or anywhere else). */
class Store(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file = AtomicFile(File(context.filesDir, "travels.json"))
    private val prefs = context.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private val writing = Mutex()
    private var backupJob: Job? = null

    val countries: List<Country> by lazy {
        val text = context.assets.open("world.json").bufferedReader().use { it.readText() }
        Json.decodeFromString(ListSerializer(Country.serializer()), text)
    }
    val byCode: Map<String, Country> by lazy { countries.associateBy { it.code } }

    private val state = MutableStateFlow<Travels?>(null)
    /** Null until the first read finishes. */
    val travels: StateFlow<Travels?> = state.asStateFlow()

    private val backupState = MutableStateFlow(
        BackupState(prefs.getString("name", null), prefs.getLong("saved", 0), error = prefs.getString("error", null)),
    )
    val backup: StateFlow<BackupState> = backupState.asStateFlow()

    /** Set when the saved file can't be read. It is moved aside, never overwritten. */
    val problem = MutableStateFlow<String?>(null)

    var onChange: () -> Unit = {}

    init {
        scope.launch {
            writing.withLock { load() }
            // A change saved just before the app was closed may not have reached the backup.
            if (prefs.getBoolean("dirty", false)) scheduleBackup(0)
        }
    }

    private fun load(): Travels {
        state.value?.let { return it }
        countries // Read here, off the main thread, since every screen needs them next.
        val loaded = if (!file.baseFile.exists()) Travels() else try {
            decodeTravels(file.readFully().decodeToString(), countries)
        } catch (failure: Exception) {
            Log.e("Roam", "Could not read travels", failure)
            val aside = File(context.filesDir, "travels-unreadable-${System.currentTimeMillis()}.json")
            file.baseFile.renameTo(aside)
            problem.value = "Your saved travels couldn't be read. Restore them from a backup."
            Travels()
        }
        state.value = loaded
        return loaded
    }

    /** For the widget, which can run before anything else has loaded. */
    suspend fun current(): Travels = withContext(Dispatchers.IO) { writing.withLock { load() } }

    fun update(change: (Travels) -> Travels) {
        scope.launch {
            val changed = writing.withLock {
                val old = load()
                val new = change(old)
                if (new == old) return@withLock false
                val out = file.startWrite()
                try {
                    out.write(encodeTravels(new).encodeToByteArray())
                    file.finishWrite(out)
                } catch (failure: Exception) {
                    file.failWrite(out)
                    Log.e("Roam", "Could not save travels", failure)
                    problem.value = "Your last change couldn't be saved. Check that the phone has free space."
                    return@withLock false
                }
                state.value = new
                true
            }
            if (changed) {
                onChange()
                if (prefs.getString("uri", null) != null) {
                    prefs.edit().putBoolean("dirty", true).apply()
                    scheduleBackup(1500)
                }
            }
        }
    }

    @Synchronized
    private fun scheduleBackup(wait: Long) {
        backupJob?.cancel()
        backupJob = scope.launch {
            delay(wait)
            writeBackup()
        }
    }

    fun backUpNow() = scheduleBackup(0)

    private suspend fun writeBackup() {
        val uri = prefs.getString("uri", null)?.let(Uri::parse) ?: return
        val snapshot = current()
        backupState.value = backupState.value.copy(saving = true)
        try {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("No stream")
            out.use { it.write(encodeTravels(snapshot).encodeToByteArray()) }
            val now = System.currentTimeMillis()
            // Another edit may have landed while this one was being written.
            val stale = state.value != snapshot
            prefs.edit().putLong("saved", now).putBoolean("dirty", stale).remove("error").apply()
            backupState.value = BackupState(prefs.getString("name", null), now)
        } catch (failure: Exception) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            Log.w("Roam", "Backup failed", failure)
            val message = "The last backup didn't go through. Try again, or choose the backup file again."
            prefs.edit().putString("error", message).apply()
            backupState.value = backupState.value.copy(saving = false, error = message)
        }
    }

    fun chooseBackup(uri: Uri) {
        scope.launch {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            // Without this, access to the file ends when the phone restarts.
            val kept = runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }.isSuccess
            val name = nameOf(uri) ?: "Roam backup"
            prefs.edit().putString("uri", uri.toString()).putString("name", name).remove("error").apply()
            backupState.value = BackupState(name)
            writeBackup()
            if (!kept) {
                val message = "This location doesn't allow automatic backups. Choose another one, such as Google Drive."
                prefs.edit().putString("error", message).apply()
                backupState.value = backupState.value.copy(error = message)
            }
        }
    }

    fun stopBackup() {
        prefs.getString("uri", null)?.let(Uri::parse)?.let { uri ->
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.releasePersistableUriPermission(uri, flags) }
        }
        prefs.edit().clear().apply()
        backupState.value = BackupState()
    }

    private fun nameOf(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    suspend fun readBackup(uri: Uri): Travels = withContext(Dispatchers.IO) {
        val bytes = open(uri).use { it.readBytes() }
        decodeTravels(bytes.decodeToString(), countries)
    }

    suspend fun readAdventureLog(uri: Uri): RegionImport = withContext(Dispatchers.IO) {
        open(uri).use { readAdventureLogBackup(it, countries) }
    }

    private fun open(uri: Uri) =
        context.contentResolver.openInputStream(uri) ?: throw BackupProblem("That file couldn't be opened.")
}
