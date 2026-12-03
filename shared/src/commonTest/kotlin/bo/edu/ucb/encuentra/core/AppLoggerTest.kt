package bo.edu.ucb.encuentra.core

import bo.edu.ucb.encuentra.core.data.local.dao.AppLogDao
import bo.edu.ucb.encuentra.core.data.local.entity.AppLogEntity
import bo.edu.ucb.encuentra.core.logs.AppLogger
import bo.edu.ucb.encuentra.core.logs.LogLevel
import bo.edu.ucb.encuentra.core.logs.LogSender
import bo.edu.ucb.encuentra.core.logs.LogUploadResult
import bo.edu.ucb.encuentra.core.logs.UploadLogsUseCase
import bo.edu.ucb.encuentra.core.logs.toBatch
import bo.edu.ucb.encuentra.core.util.AppEnvironment
import bo.edu.ucb.encuentra.feature.foundform.FakeSession
import bo.edu.ucb.encuentra.feature.foundform.FixedClock
import bo.edu.ucb.encuentra.feature.myreports.mateo
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class InMemoryLogDao : AppLogDao {
    val rows = mutableListOf<AppLogEntity>()
    private var next = 1L
    override suspend fun insert(log: AppLogEntity) {
        rows += log.copy(id = next++)
    }
    override suspend fun oldest(limit: Int) = rows.sortedBy { it.id }.take(limit)
    override suspend fun deleteByIds(ids: List<Long>) {
        rows.removeAll { it.id in ids }
    }
    override suspend fun trimTo(keep: Int) {
        val kept = rows.sortedByDescending { it.id }.take(keep).map { it.id }.toSet()
        rows.removeAll { it.id !in kept }
    }
    override suspend fun count() = rows.size
}

class AppLoggerTest {

    private val dao = InMemoryLogDao()
    private var scheduled = 0

    private fun kotlinx.coroutines.test.TestScope.logger() =
        AppLogger(dao, FakeSession(mateo), FixedClock, backgroundScope) { scheduled++ }

    @Test
    fun anErrorIsBufferedWithUserAndStackAndSchedulesTheUpload() = runTest {
        logger().report(IllegalStateException("PERMISSION_DENIED"), "sync:claims")
        runCurrent()
        val log = dao.rows.single()
        assertEquals("ERROR", log.level)
        assertEquals("sync:claims", log.tag)
        assertEquals(mateo.id, log.userId)
        assertTrue("IllegalStateException" in log.stacktrace)
        assertEquals(1, scheduled)
    }

    @Test
    fun anEventWaitsForThePeriodicUploadAndTheBufferHasALimit() = runTest {
        val logger = logger()
        repeat(AppLogger.MAX_BUFFER + 20) { logger.log(LogLevel.INFO, "evento", "n$it") }
        runCurrent()
        assertEquals(0, scheduled)
        assertEquals(AppLogger.MAX_BUFFER, dao.rows.size)
        assertEquals("n${AppLogger.MAX_BUFFER + 19}", dao.rows.maxBy { it.id }.message)
    }

    @Test
    fun logsAreSentInBatchesAndDeletedWhenTheServerConfirms() = runTest {
        val logger = logger()
        repeat(250) { logger.event("evento", "n$it") }
        runCurrent()
        val batches = mutableListOf<Int>()
        val result = UploadLogsUseCase(dao, LogSender { batches += it.size; true })()
        assertEquals(LogUploadResult.SENT, result)
        assertEquals(listOf(100, 100, 50), batches)
        assertEquals(0, dao.count())
    }

    @Test
    fun withoutServerTheLogsStayAndTheWorkerRetries() = runTest {
        logger().event("evento", "uno")
        runCurrent()
        assertEquals(LogUploadResult.RETRY, UploadLogsUseCase(dao, LogSender { error("UNAVAILABLE") })())
        assertEquals(1, dao.count())
        dao.rows.clear()
        assertEquals(LogUploadResult.NOTHING, UploadLogsUseCase(dao, LogSender { true })())
    }

    @Test
    fun theProtobufBatchCarriesVersionFlavorAndPlatform() {
        val env = AppEnvironment(flavor = "prod", versionName = "1.0", versionCode = 7)
        val batch = listOf(AppLogEntity(1, "ERROR", "tag", "msg", "stack", "uid-1", 99)).toBatch(env, "android")
        val log = batch.logs.single()
        assertEquals("prod", log.flavor)
        assertEquals(7L, log.version_code)
        assertEquals("uid-1", log.user_id)
        assertEquals(99L, log.timestamp)
    }
}
