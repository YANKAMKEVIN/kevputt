package dev.kevin.kevputt

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.kevin.kevputt.di.appModules
import dev.kevin.kevputt.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin

/** Version de bureau, pour développer l'interface sans téléphone (sauvegarde en mémoire, sans son). */
fun main() {
    startKoin {
        modules(appModules(PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(version = "bureau")))
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "KevPutt",
            state = rememberWindowState(width = 420.dp, height = 860.dp),
        ) { App() }
    }
}
