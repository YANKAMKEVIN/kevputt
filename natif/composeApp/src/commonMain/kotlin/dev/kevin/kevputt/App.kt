package dev.kevin.kevputt

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.kevin.kevputt.presentation.AppController
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.ui.components.LocalUiFeedback
import dev.kevin.kevputt.ui.navigation.AppNavHost
import dev.kevin.kevputt.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kit.ui.PlatformServices
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
) {
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    KevPuttTheme {
        CompositionLocalProvider(
            LocalUiFeedback provides controller::uiTap,
            LocalEdgeSwipeBack provides services.edgeSwipeBack,
        ) {
            AppNavHost(navigator)
        }
    }
}
