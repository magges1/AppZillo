package dk.appzillo

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/** Hvor langt vi er med at opdatere appen. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val versionName: String) : UpdateState
    data class Available(val release: Updater.Release) : UpdateState
    data class NeedsPermission(val release: Updater.Release) : UpdateState
    data class Downloading(val progress: Float) : UpdateState
    data class Failed(val message: String) : UpdateState
}

class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    var state by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    private val context get() = getApplication<Application>()

    fun check() {
        if (state is UpdateState.Checking || state is UpdateState.Downloading) return
        state = UpdateState.Checking
        viewModelScope.launch {
            state = try {
                val latest = Updater.fetchLatest()
                if (latest.versionCode > Updater.installedVersionCode(context)) {
                    UpdateState.Available(latest)
                } else {
                    UpdateState.UpToDate(Updater.installedVersionName(context))
                }
            } catch (e: Exception) {
                UpdateState.Failed(e.message ?: "Kunne ikke tjekke for opdatering. Er du på nettet?")
            }
        }
    }

    /** Brugeren har sagt ja til at hente og installere. */
    fun startUpdate(release: Updater.Release) {
        if (!Updater.canInstall(context)) {
            state = UpdateState.NeedsPermission(release)
            return
        }
        state = UpdateState.Downloading(0f)
        viewModelScope.launch {
            try {
                val apk = Updater.download(context, release) { p -> state = UpdateState.Downloading(p) }
                Updater.install(context, apk)
                state = UpdateState.Idle
            } catch (e: Exception) {
                state = UpdateState.Failed(e.message ?: "Download fejlede. Prøv igen.")
            }
        }
    }

    fun openPermissionSettings() = Updater.openInstallPermissionSettings(context)

    /** Kaldes når appen kommer i forgrunden igen, fx efter brugeren har givet tilladelse. */
    fun onResume() {
        val s = state
        if (s is UpdateState.NeedsPermission && Updater.canInstall(context)) startUpdate(s.release)
    }

    fun dismiss() {
        if (state !is UpdateState.Downloading) state = UpdateState.Idle
    }
}
