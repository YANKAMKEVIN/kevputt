package dev.kevin.kevputt.di

import dev.kevin.kevputt.data.repository.CurrentRoundRepositoryImpl
import dev.kevin.kevputt.data.repository.SaveRepositoryImpl
import dev.kevin.kevputt.domain.repository.CurrentRoundRepository
import dev.kevin.kevputt.domain.repository.SaveRepository
import dev.kevin.kevputt.domain.usecase.FinishRoundUseCase
import dev.kevin.kevputt.domain.usecase.KeepRoundUseCase
import dev.kevin.kevputt.domain.usecase.LoadRoundUseCase
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.domain.usecase.RecordHoleUseCase
import dev.kevin.kevputt.domain.usecase.RenamePlayerUseCase
import dev.kevin.kevputt.domain.usecase.ResetProgressUseCase
import dev.kevin.kevputt.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevputt.presentation.AppConfig
import dev.kevin.kevputt.presentation.AppController
import dev.kevin.kevputt.presentation.carnet.CarnetViewModel
import dev.kevin.kevputt.presentation.feedback.GameFeedback
import dev.kevin.kevputt.presentation.islands.IslandsViewModel
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.RoundStarter
import dev.kevin.kevputt.presentation.navigation.RoundSummary
import dev.kevin.kevputt.presentation.play.PlayDeps
import dev.kevin.kevputt.presentation.play.PlayViewModel
import dev.kevin.kevputt.presentation.players.PlayersViewModel
import dev.kevin.kevputt.presentation.results.ResultsViewModel
import dev.kevin.kevputt.presentation.session.PlayerSession
import dev.kevin.kevputt.presentation.settings.SettingsViewModel
import dev.kevin.kevputt.presentation.title.TitleViewModel
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

@OptIn(ExperimentalTime::class)
val dataModule: Module =
    module {
        single<SaveRepository> { SaveRepositoryImpl(get()) { Clock.System.now().toEpochMilliseconds() } }
        single<CurrentRoundRepository> { CurrentRoundRepositoryImpl(get()) }
    }

val domainModule: Module =
    module {
        factory { ObserveSaveUseCase(get()) }
        factory { RecordHoleUseCase(get()) }
        factory { FinishRoundUseCase(get(), get()) }
        factory { KeepRoundUseCase(get()) }
        factory { LoadRoundUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { RenamePlayerUseCase(get()) }
        factory { ResetProgressUseCase(get(), get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single { PlayerSession() }
        single { RoundStarter(get(), get()) }
        single {
            val save = get<ObserveSaveUseCase>()
            GameFeedback(get(), get(), { save().value.settings })
        }
        single { AppController(get(), get(), get()) }
        factory { PlayDeps(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        viewModel { TitleViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { IslandsViewModel(get(), get(), get()) }
        viewModel { PlayersViewModel(get(), get(), get(), get()) }
        viewModel { CarnetViewModel(get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get()) }
        viewModel { (launch: PlayLaunch) -> PlayViewModel(launch, get()) }
        viewModel { (summary: RoundSummary) -> ResultsViewModel(summary, get(), get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
