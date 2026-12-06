package bo.edu.ucb.encuentra.feature.holidays.di

import bo.edu.ucb.encuentra.feature.holidays.data.datasource.HolidayRemoteDataSource
import bo.edu.ucb.encuentra.feature.holidays.data.repository.HolidayRepositoryImpl
import bo.edu.ucb.encuentra.feature.holidays.data.service.NagerDateApiService
import bo.edu.ucb.encuentra.feature.holidays.domain.repository.HolidayRepository
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.FindHolidayUseCase
import bo.edu.ucb.encuentra.feature.holidays.domain.usecase.GetUpcomingHolidaysUseCase
import bo.edu.ucb.encuentra.feature.holidays.presentation.viewmodel.HolidaysViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Conectividad (Ktor REST): feriados de Bolivia (Nager.Date) para los días sin atención y la entrega (V04). */
val holidaysModule = module {
    single<HolidayRemoteDataSource> { NagerDateApiService() }
    single<HolidayRepository> { HolidayRepositoryImpl(get()) }
    singleOf(::GetUpcomingHolidaysUseCase)
    singleOf(::FindHolidayUseCase)
    viewModelOf(::HolidaysViewModel)
}
