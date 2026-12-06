package bo.edu.ucb.encuentra.feature.login.di

import bo.edu.ucb.encuentra.feature.login.domain.usecase.AuthenticateUseCase
import bo.edu.ucb.encuentra.feature.login.domain.usecase.SignInWithGoogleUseCase
import bo.edu.ucb.encuentra.feature.login.domain.usecase.ValidateInstitutionalEmailUseCase
import bo.edu.ucb.encuentra.feature.login.presentation.viewmodel.LoginViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import bo.edu.ucb.encuentra.core.domain.repository.RemoteAuth
import bo.edu.ucb.encuentra.core.domain.repository.RemoteUserStore
import bo.edu.ucb.encuentra.feature.login.data.FirebaseRemoteAuth
import bo.edu.ucb.encuentra.feature.login.data.FirestoreUserStore

// Dueño: Integrante B. Aquí van los repositorios, use cases y ViewModels de esta feature.
val loginModule = module {
    // S02: cuentas en Firebase (Auth + colección users).
    single<RemoteAuth> { FirebaseRemoteAuth() }
    single<RemoteUserStore> { FirestoreUserStore() }
    singleOf(::AuthenticateUseCase)
    singleOf(::SignInWithGoogleUseCase)
    singleOf(::ValidateInstitutionalEmailUseCase)
    viewModelOf(::LoginViewModel)
}
