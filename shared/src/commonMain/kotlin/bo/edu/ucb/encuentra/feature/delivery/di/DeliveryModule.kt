package bo.edu.ucb.encuentra.feature.delivery.di

import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.delivery.presentation.viewmodel.DeliveryViewModel
import bo.edu.ucb.encuentra.feature.delivery.domain.usecase.ConfirmDeliveryUseCase
import bo.edu.ucb.encuentra.feature.delivery.domain.usecase.ScheduleDeliveryUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import bo.edu.ucb.encuentra.feature.delivery.data.ClaimDeliveryRepository
import bo.edu.ucb.encuentra.feature.delivery.domain.repository.DeliveryRepository

// Dueño: Integrante B. Aquí van los repositorios, use cases y ViewModels de esta feature.
val deliveryModule = module {
    // V04: programar la entrega y confirmarla con la verificación física.
    single<DeliveryRepository> { ClaimDeliveryRepository(get(), get()) }
    singleOf(::ScheduleDeliveryUseCase)
    singleOf(::ConfirmDeliveryUseCase)
    // El id llega desde la ruta: koinViewModel { parametersOf(claimId) }.
    viewModel { (claimId: String) -> DeliveryViewModel(ItemId(claimId), get(), get(), get(), get(), get()) }
}
