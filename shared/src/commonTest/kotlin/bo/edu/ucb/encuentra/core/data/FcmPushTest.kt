package bo.edu.ucb.encuentra.core.data

import bo.edu.ucb.encuentra.core.data.push.FcmPushTokenRegistry
import bo.edu.ucb.encuentra.core.data.push.PushMessageMapper
import bo.edu.ucb.encuentra.core.data.push.PushTokenDto
import bo.edu.ucb.encuentra.core.data.push.PushTopics
import bo.edu.ucb.encuentra.core.domain.model.Campus
import bo.edu.ucb.encuentra.core.domain.model.NotificationType
import bo.edu.ucb.encuentra.core.domain.model.Role
import bo.edu.ucb.encuentra.core.domain.repository.PushMessaging
import bo.edu.ucb.encuentra.feature.foundform.FixedClock
import bo.edu.ucb.encuentra.feature.login.FakeRemoteAuth
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeMessaging(var currentToken: String? = "token-1") : PushMessaging {
    val topics = mutableSetOf<String>()
    var deleted = false
    override suspend fun token() = currentToken
    override suspend fun subscribe(topic: String) {
        topics += topic
    }
    override suspend fun unsubscribe(topic: String) {
        topics -= topic
    }
    override suspend fun deleteToken() {
        deleted = true
    }
}

private class DeletableRemote : FakeRemoteWithDelete<PushTokenDto>()

internal open class FakeRemoteWithDelete<D> : bo.edu.ucb.encuentra.core.data.sync.RemoteCollection<D> {
    val inner = FakeRemote<D>()
    val deleted = mutableListOf<String>()
    override fun observe(filter: bo.edu.ucb.encuentra.core.data.sync.RemoteFilter?) = inner.observe(filter)
    override suspend fun push(id: String, dto: D) = inner.push(id, dto)
    override suspend fun delete(id: String) {
        deleted += id
        inner.docs.value = inner.docs.value - id
    }
}

private val alumno = mateo.copy(id = "uid-mateo")
private val encargada = mateo.copy(id = "uid-ana", role = Role.STAFF, campus = Campus.COCHABAMBA)

class FcmPushTest {

    private val messaging = FakeMessaging()
    private val tokens = DeletableRemote()
    private val auth = FakeRemoteAuth()
    private val registry = FcmPushTokenRegistry(messaging, tokens, auth, Campus.entries.map { it.name }, "android", FixedClock)

    @Test
    fun aStudentSavesTheTokenAndListensToTheStudentTopic() = runTest {
        auth.uid = alumno.id
        registry.register(alumno)
        assertEquals(alumno.id, tokens.inner.docs.value["token-1"]?.userId)
        assertEquals(setOf(PushTopics.ESTUDIANTE), messaging.topics)
    }

    @Test
    fun staffListensToTheirCampusAndLeavesTheStudentTopic() = runTest {
        messaging.topics += PushTopics.ESTUDIANTE
        auth.uid = encargada.id
        registry.register(encargada)
        assertEquals(setOf("staff", "staff-cochabamba"), messaging.topics)
    }

    @Test
    fun loggingOutLeavesTheTopicsAndDeletesTheToken() = runTest {
        auth.uid = alumno.id
        registry.register(alumno)
        registry.unregister()
        assertTrue(messaging.topics.isEmpty())
        assertEquals(listOf("token-1"), tokens.deleted)
        assertTrue(messaging.deleted)
    }

    @Test
    fun demoAccountsAndPhonesWithoutTokenDoNothing() = runTest {
        registry.register(mateo)
        assertTrue(tokens.inner.pushes.isEmpty())
        auth.uid = alumno.id
        messaging.currentToken = null
        registry.register(alumno)
        assertTrue(messaging.topics.isEmpty())
    }

    @Test
    fun aPushBecomesAnInboxNoticeWithItsDeepLink() {
        val n = PushMessageMapper.toNotification(
            alumno.id, "msg-7", "Coincidencia nueva", "Encontramos tu calculadora",
            mapOf("link" to "ucbencuentra://match/m-1", "type" to "NEW_MATCH"), FixedClock.now()
        )!!
        assertEquals("n-push-msg-7", n.id.value)
        assertEquals(NotificationType.NEW_MATCH, n.type)
        assertEquals("ucbencuentra://match/m-1", n.deepLink)
    }

    @Test
    fun aPushWithAForeignLinkOrNoTextIsSafe() {
        val n = PushMessageMapper.toNotification(alumno.id, null, "Hola", null, mapOf("link" to "https://phishing.com", "type" to "RARO"), FixedClock.now())!!
        assertNull(n.deepLink)
        assertEquals(NotificationType.GENERAL, n.type)
        assertNull(PushMessageMapper.toNotification(alumno.id, null, null, null, emptyMap(), FixedClock.now()))
    }
}
