package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.InMemoryNotifications
import bo.edu.ucb.encuentra.core.RecordingNotifier
import bo.edu.ucb.encuentra.core.data.local.entity.AppNotificationEntity
import bo.edu.ucb.encuentra.core.data.local.mapper.toEntity
import bo.edu.ucb.encuentra.core.data.remote.dto.NotificationDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toDto
import bo.edu.ucb.encuentra.core.data.remote.dto.toEntity
import bo.edu.ucb.encuentra.core.data.sync.FirestoreNotificationOutbox
import bo.edu.ucb.encuentra.core.data.sync.NotificationSync
import bo.edu.ucb.encuentra.core.data.sync.PullRemoteEventsUseCase
import bo.edu.ucb.encuentra.core.domain.model.AppNotification
import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.model.UserModel
import bo.edu.ucb.encuentra.core.domain.repository.RemoteSync
import bo.edu.ucb.encuentra.core.domain.usecase.GetCurrentUserUseCase
import bo.edu.ucb.encuentra.core.domain.usecase.NotificationCenter
import bo.edu.ucb.encuentra.core.domain.vo.ItemId
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.foundform.FixedClock
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val alumno = mateo.copy(id = "uid-mateo")
private val encargada = mateo.copy(id = "uid-ana", role = Role.STAFF)

private fun aviso(id: String, to: String, read: Boolean = false) = AppNotification(
    id = ItemId(id), userId = to, type = NotificationType.CLAIM_UPDATE, title = "Reclamo aprobado",
    body = "Pasa por la oficina", deepLink = "ucbencuentra://claim/cl-1", read = read, createdAt = FixedClock.now()
)

class NotificationSyncTest {

    private val table = FakeTable<AppNotificationEntity>(emptyList()) { it.id }
    private val remote = FakeRemote<NotificationDto>(fieldOf = { dto, f -> if (f == "userId") dto.userId else null })
    private val auth = FakeRemoteAuth()
    private var deliveries = 0

    private fun TestScope.signIn(user: UserModel) {
        auth.uid = user.id
        backgroundScope.launch { NotificationSync(table.table, remote, auth, { deliveries++ }).syncWhileSignedIn(user) }
        runCurrent()
    }

    @Test
    fun aNoticeSentFromAnotherPhoneArrivesAndIsShown() = runTest {
        signIn(alumno)
        val before = deliveries
        remote.docs.value = mapOf("n-1" to aviso("n-1", alumno.id).toEntity().toDto())
        runCurrent()
        assertEquals(alumno.id, table.byId("n-1")?.userId)
        assertTrue(deliveries > before)
        assertEquals("userId", remote.lastFilter?.field)
    }

    @Test
    fun onlyMyReadFlagIsUploadedAndNoticesForOthersAreNot() = runTest {
        table.upsert(listOf(aviso("n-mio", alumno.id).toEntity(), aviso("n-ajeno", "uid-otro").toEntity()))
        signIn(alumno)
        table.upsert(listOf(aviso("n-mio", alumno.id, read = true).toEntity()))
        runCurrent()
        assertEquals(listOf("n-mio", "n-mio"), remote.pushes)
        assertEquals(true, remote.docs.value["n-mio"]?.read)
    }

    @Test
    fun aReadNoticeClearedOnThePhoneDoesNotComeBack() {
        val leido = aviso("n-1", alumno.id, read = true).toEntity()
        assertNull(leido.toDto().toEntity("n-1", local = null))
        // Si el teléfono la tiene, se queda leída aunque el remoto diga lo contrario.
        assertEquals(true, aviso("n-1", alumno.id).toEntity().toDto().toEntity("n-1", local = leido)?.read)
    }

    @Test
    fun theStaffApprovalReachesTheStudentThroughTheOutbox() = runTest {
        auth.uid = encargada.id
        val session = FakeSession(encargada)
        val outbox = FirestoreNotificationOutbox(remote, auth, session, backgroundScope, FakePendingStore())
        val notifier = RecordingNotifier()
        val center = NotificationCenter(InMemoryNotifications(), notifier, GetCurrentUserUseCase(session), outbox = outbox)

        center.publish(listOf(aviso("n-ana", encargada.id), aviso("n-mateo", alumno.id), aviso("n-demo", "u-mateo")))
        runCurrent()

        assertEquals(listOf("n-mateo"), remote.pushes)
        assertEquals(1, notifier.shown.size) // el propio se muestra aquí mismo
    }

    @Test
    fun withADemoAccountNothingIsSent() = runTest {
        val outbox = FirestoreNotificationOutbox(remote, auth, FakeSession(mateo), backgroundScope)
        outbox.send(listOf(aviso("n-1", alumno.id)))
        runCurrent()
        assertTrue(remote.pushes.isEmpty())
    }

    @Test
    fun theBackgroundCheckSyncsForAWhileAndShowsWhatArrived() = runTest {
        auth.uid = alumno.id
        var synced = false
        val sync = object : RemoteSync {
            override suspend fun syncWhileSignedIn(user: UserModel?) {
                synced = true
                awaitCancellation()
            }
        }
        val pull = PullRemoteEventsUseCase(FakeSession(alumno), sync, auth, { deliveries++ })
        assertTrue(pull())
        assertTrue(synced)
        assertEquals(1, deliveries)
        assertFalse(PullRemoteEventsUseCase(FakeSession(mateo), sync, auth, { deliveries++ })())
    }
}
