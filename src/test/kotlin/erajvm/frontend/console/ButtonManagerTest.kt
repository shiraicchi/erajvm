package erajvm.frontend.console

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class ButtonManagerTest {

    @Test
    fun addButtonReturnsSequentialIdsFromOne() {
        val mgr = ButtonManager()
        assertEquals(1, mgr.addButton("A", "@A"))
        assertEquals(2, mgr.addButton("B", "@B"))
        assertEquals(3, mgr.addButton("C", "@C"))
        assertEquals(3, mgr.count)
    }

    @Test
    fun clearSinceLastInputResetsIds() {
        val mgr = ButtonManager()
        mgr.addButton("A", "@A")
        mgr.addButton("B", "@B")
        mgr.clearSinceLastInput()
        assertEquals(0, mgr.count)
        assertEquals(1, mgr.addButton("C", "@C"))
    }

    @Test
    fun getReturnsUnknownAsNull() {
        val mgr = ButtonManager()
        assertNull(mgr.get(1))
    }

    @Test
    fun hitTestReturnsButtonIdContainingPoint() {
        val mgr = ButtonManager()
        val id = mgr.addButton("A", "@A")
        mgr.setBounds(id, Rect(0f, 0f, 10f, 10f))
        assertEquals(id, mgr.hitTest(5f, 5f))
        assertNull(mgr.hitTest(20f, 20f))
    }

    @Test
    fun buttonEntryStoresLabelAndTarget() {
        val mgr = ButtonManager()
        val id = mgr.addButton("Start", "@START")
        val entry = mgr.get(id)!!
        assertEquals("Start", entry.label)
        assertEquals("@START", entry.target)
    }

    @Test
    fun layoutTwoColumnsFillsLeftThenRight() {
        val mgr = ButtonManager()
        repeat(3) { i -> mgr.addButton("b$i", "@t$i") }
        mgr.layoutTwoColumns(0f, 0f, 10f, 5f)
        // 3 buttons: left column rows 0-1, right column row 0
        assertEquals(Rect(0f, 0f, 10f, 5f), mgr.get(1)!!.bounds)
        assertEquals(Rect(0f, 5f, 10f, 5f), mgr.get(2)!!.bounds)
        assertEquals(Rect(10f, 0f, 10f, 5f), mgr.get(3)!!.bounds)
    }
}
