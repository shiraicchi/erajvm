package erajvm.vm

import java.util.concurrent.TimeUnit.MINUTES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout

/** EventScheduler: #PRI / #LATER / #SINGLE / #ONLY (task 4.5). */
@Timeout(value = 30, unit = MINUTES, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EventSchedulerTest {
    private val scheduler = EventScheduler()

    @Test
    fun priRunsBeforeNormalBeforeLater() {
        val order = mutableListOf<String>()
        scheduler.register("EVENT", "t1", EventScheduler.PRI) { order += "PRI" }
        scheduler.register("EVENT", "t1", EventScheduler.NORMAL) { order += "NORMAL" }
        scheduler.register("EVENT", "t1", EventScheduler.LATER) { order += "LATER" }

        scheduler.trigger("EVENT")

        assertEquals(listOf("PRI", "NORMAL", "LATER"), order)
    }

    @Test
    fun onlyCancelsNonOnlyRegistrations() {
        val order = mutableListOf<String>()
        scheduler.register("EVENT", "t1", EventScheduler.NORMAL, only = false) { order += "NORMAL" }
        scheduler.register("EVENT", "t1", EventScheduler.PRI, only = true) { order += "ONLY" }
        scheduler.register("EVENT", "t1", EventScheduler.LATER, only = false) { order += "LATER2" }

        scheduler.trigger("EVENT")

        assertEquals(listOf("ONLY"), order)
    }

    @Test
    fun singleDedupsByFunctionNameAndTriggerId() {
        val order = mutableListOf<String>()
        scheduler.register("EVENT", "t1", EventScheduler.PRI, single = true) { order += "SINGLE1" }
        scheduler.register("EVENT", "t1", EventScheduler.NORMAL, single = true) { order += "SINGLE2" }
        scheduler.register("EVENT", "t2", EventScheduler.PRI, single = true) { order += "SINGLE3" }

        scheduler.trigger("EVENT")

        // t1's #SINGLE runs once (highest priority), t2's #SINGLE is a different key and runs too.
        assertEquals(listOf("SINGLE1", "SINGLE3"), order)
    }

    @Test
    fun equalPrioritiesKeepRegistrationOrder() {
        val order = mutableListOf<String>()
        scheduler.register("EVENT", "t1", EventScheduler.NORMAL) { order += "FIRST" }
        scheduler.register("EVENT", "t1", EventScheduler.NORMAL) { order += "SECOND" }

        scheduler.trigger("EVENT")

        assertEquals(listOf("FIRST", "SECOND"), order)
    }

    @Test
    fun unknownNameTriggersNothing() {
        var ran = false
        scheduler.register("OTHER", "t1") { ran = true }
        scheduler.trigger("UNKNOWN")
        assertTrue(!ran)
    }

    @Test
    fun normalRunsWhenNoOnlyPresent() {
        val order = mutableListOf<String>()
        scheduler.register("EVENT", "t1", EventScheduler.NORMAL) { order += "NORMAL" }
        scheduler.trigger("EVENT")
        assertEquals(listOf("NORMAL"), order)
    }
}
