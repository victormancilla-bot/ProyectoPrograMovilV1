package bo.edu.ucb.encuentra.feature.foundcapture.di

import bo.edu.ucb.encuentra.feature.foundcapture.presentation.viewmodel.FoundCaptureViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import bo.edu.ucb.encuentra.core.domain.repository.CapturedPhotosStore
import bo.edu.ucb.encuentra.feature.foundcapture.data.InMemoryCapturedPhotosStore
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.AddCapturedPhotoUseCase
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.DiscardCapturedPhotosUseCase
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.ObserveCapturedPhotosUseCase
import bo.edu.ucb.encuentra.feature.foundcapture.domain.usecase.RemoveCapturedPhotoUseCase
import org.koin.core.module.dsl.singleOf

// Dueño: Integrante D. Aquí van los repositorios, use cases y ViewModels de esta feature.
val foundCaptureModule = module {
    // H01: el registro en curso (datos) y sus reglas (dominio).
    single<CapturedPhotosStore> { InMemoryCapturedPhotosStore() }
    singleOf(::ObserveCapturedPhotosUseCase)
    singleOf(::AddCapturedPhotoUseCase)
    singleOf(::RemoveCapturedPhotoUseCase)
    singleOf(::DiscardCapturedPhotosUseCase)
    viewModelOf(::FoundCaptureViewModel)
}
