package bo.edu.ucb.encuentra.core

import bo.edu.ucb.encuentra.core.util.AppEnvironment
import bo.edu.ucb.encuentra.core.util.AppErrors
import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppErrorsTest {

    @Test
    fun everyReporterReceivesTheErrorWithWhereItHappenedEvenIfOneFails() {
        val received = mutableListOf<String>()
        AppErrors.addReporter { _, _ -> error("Sentry caído") }
        AppErrors.addReporter { e, where -> received += "$where:${e.message}" }
        AppErrors.report(IllegalStateException("sin permiso"), "sync:claims")
        assertTrue("sync:claims:sin permiso" in received)
    }

    @Test
    fun aCancellationIsNotAnError() {
        var count = 0
        AppErrors.addReporter { _, _ -> count++ }
        AppErrors.report(CancellationException("cerró sesión"), "sync")
        assertEquals(0, count)
    }

    @Test
    fun theDevHubIsOnByDefaultAndTheFlavorDecides() {
        assertTrue(AppEnvironment().debugHub)
        assertEquals(false, AppEnvironment(flavor = "prod", debugHub = false).debugHub)
    }
}
