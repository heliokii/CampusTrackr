package io.github.heliokii.campustrackr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.heliokii.campustrackr.navigation.AppRoute
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = AppContainer(applicationContext)
        runBlocking { container.settings.load() }
        container.initStartupSync()

        val initialRoute = if (container.settings.seenHome) AppRoute.Browse() else AppRoute.Home

        setContent {
            CampusTrackrApp(
                container = container,
                initialRoute = initialRoute,
            )
        }
    }
}
