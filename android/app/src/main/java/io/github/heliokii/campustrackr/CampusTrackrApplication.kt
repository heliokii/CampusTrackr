package io.github.heliokii.campustrackr

import android.app.Application
import kotlinx.coroutines.runBlocking

/** One container per process: a re-created activity (Back, rotation, theme) must not subscribe to Realtime again. */
class CampusTrackrApplication : Application() {
    val container by lazy {
        AppContainer(this).also {
            runBlocking { it.settings.load() }
            it.initStartupSync()
        }
    }
}
