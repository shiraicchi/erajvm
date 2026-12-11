package erajvm.frontend.input_handler

import com.badlogic.gdx.Input
import erajvm.frontend.InputManager
import erajvm.frontend.console.ButtonManager
import erajvm.frontend.console.Rect
import erajvm.frontend.input_handler.InputRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 30, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class InputHandlerTest {

    // ---------- LineInputRequest ----------

    @Test
    fun lineInputCollectsCharsUntilEnter() {
        val req = LineInputRequest("Prompt: ")
        assertTrue(req.handleKeyTyped('h'))
        assertTrue(req.handleKeyTyped('i'))
        assertEquals("hi", req.text)
        assertFalse(req.isCompleted)
        assertTrue(req.handleKeyTyped('\n'))
        assertTrue(req.isCompleted)
        assertEquals("hi", req.result)
    }

    @Test
    fun lineInputBackspaceDeletes() {
        val req = LineInputRequest("p")
        assertTrue(req.handleKeyTyped('a'))
        assertTrue(req.handleKeyTyped('b'))
        assertTrue(req.handleKeyTyped('c'))
        assertEquals("abc", req.text)
        assertTrue(req.handleKeyDown(Input.Keys.BACK))
        assertEquals("ab", req.text)
    }

    @Test
    fun lineInputHistoryUpDownCycles() {
        val history = mutableListOf("first", "second", "third")
        val req = LineInputRequest("p>", history)
        assertTrue(req.handleKeyTyped('x'))
        assertEquals("x", req.text)
        assertTrue(req.handleKeyDown(Input.Keys.UP))
        assertEquals("third", req.text)
        assertTrue(req.handleKeyDown(Input.Keys.UP))
        assertEquals("second", req.text)
        assertTrue(req.handleKeyDown(Input.Keys.DOWN))
        assertEquals("third", req.text)
        assertTrue(req.handleKeyDown(Input.Keys.DOWN))
        assertEquals("", req.text)
        assertTrue(req.handleKeyDown(Input.Keys.DOWN))
        assertEquals("", req.text)
    }

    @Test
    fun lineInputStoresSubmittedInHistory() {
        val history = mutableListOf<String>()
        val req = LineInputRequest("p>", history)
        assertTrue(req.handleKeyTyped('n'))
        assertTrue(req.handleKeyTyped('e'))
        assertTrue(req.handleKeyTyped('w'))
        assertTrue(req.handleKeyTyped('\n'))
        assertEquals("new", req.result)
        assertTrue(history.contains("new"))
    }

    // ---------- TimedInputRequest ----------

    @Test
    fun timedInputSubmitsOnEnter() {
        val req = TimedInputRequest(10f, "default")
        assertTrue(req.handleKeyTyped('a'))
        assertTrue(req.handleKeyTyped('b'))
        assertEquals("ab", req.text)
        assertTrue(req.handleKeyTyped('\n'))
        assertTrue(req.isCompleted)
        assertEquals("ab", req.result)
    }

    @Test
    fun timedInputReturnsDefaultOnTimeout() {
        val req = TimedInputRequest(0.01f, "timeout-value")
        assertTrue(req.tick(0.02f))
        assertTrue(req.isCompleted)
        assertEquals("timeout-value", req.result)
    }

    @Test
    fun timedInputNotCompletedBeforeTimeout() {
        val req = TimedInputRequest(10f, "default")
        assertFalse(req.tick(0.001f))
        assertFalse(req.isCompleted)
    }

    // ---------- OneKeyInputRequest ----------

    @Test
    fun oneKeyReturnsFirstKeyDown() {
        val req = OneKeyInputRequest()
        assertFalse(req.isCompleted)
        assertTrue(req.handleKeyDown(Input.Keys.SPACE))
        assertTrue(req.isCompleted)
        assertEquals(Input.Keys.SPACE, req.result)
        assertTrue(req.handleKeyDown(Input.Keys.ENTER))
        assertEquals(Input.Keys.SPACE, req.result)
    }

    // ---------- MenuInputRequest ----------

    @Test
    fun menuInputReturnsClickedButtonId() {
        val manager = ButtonManager()
        manager.addButton("Yes", "@yes")
        manager.addButton("No", "@no")
        manager.setBounds(1, Rect(0f, 0f, 100f, 30f))
        manager.setBounds(2, Rect(0f, 40f, 100f, 30f))

        val req = MenuInputRequest(manager)
        assertFalse(req.isCompleted)
        assertTrue(req.handleTouchDown(10, 10, 0, 0))
        assertTrue(req.isCompleted)
        assertEquals(1, req.result)
    }

    @Test
    fun menuInputIgnoresClicksOutsideButtons() {
        val manager = ButtonManager()
        manager.addButton("Yes", "@yes")
        manager.setBounds(1, Rect(0f, 0f, 100f, 30f))

        val req = MenuInputRequest(manager)
        assertFalse(req.handleTouchDown(999, 999, 0, 0))
        assertFalse(req.isCompleted)
        assertNull(req.result)
    }

    // ---------- NumberInputRequest ----------

    @Test
    fun numberInputAcceptsDigitsOnly() {
        val req = NumberInputRequest()
        assertTrue(req.handleKeyTyped('1'))
        assertTrue(req.handleKeyTyped('2'))
        assertTrue(req.handleKeyTyped('3'))
        assertEquals("123", req.text)
        assertTrue(req.handleKeyTyped('a'))
        assertEquals("123", req.text)
    }

    @Test
    fun numberInputAcceptsLeadingMinus() {
        val req = NumberInputRequest()
        assertTrue(req.handleKeyTyped('-'))
        assertTrue(req.handleKeyTyped('5'))
        assertEquals("-5", req.text)
        assertTrue(req.handleKeyTyped('-'))
        assertEquals("-5", req.text)
    }

    @Test
    fun numberInputSubmitsInRange() {
        val req = NumberInputRequest(min = 0, max = 100)
        assertTrue(req.handleKeyTyped('5'))
        assertTrue(req.handleKeyTyped('0'))
        assertTrue(req.handleKeyTyped('\n'))
        assertTrue(req.isCompleted)
        assertEquals(50L, req.result)
    }

    @Test
    fun numberInputRejectsOutOfRange() {
        val req = NumberInputRequest(min = 0, max = 100)
        assertTrue(req.handleKeyTyped('1'))
        assertTrue(req.handleKeyTyped('5'))
        assertTrue(req.handleKeyTyped('0'))
        assertTrue(req.handleKeyTyped('\n'))
        assertFalse(req.isCompleted)
        assertNull(req.result)
    }

    // ---------- InputManager wiring ----------

    @Test
    fun inputManagerDeliversResult() {
        val manager = InputManager()
        var received: Pair<InputRequest, Any?>? = null
        manager.onResult = { req, result -> received = req to result }

        val req = OneKeyInputRequest()
        manager.setRequest(req)
        assertSame(req, manager.current)

        manager.keyDown(Input.Keys.ENTER)
        val result = received
        assertTrue(result != null)
        assertSame(req, result.first)
        assertEquals(Input.Keys.ENTER, result.second)
        assertNull(manager.current)
    }

    @Test
    fun inputManagerSubmitCompletes() {
        val manager = InputManager()
        var received: Any? = null
        manager.onResult = { _, result -> received = result }

        val req = LineInputRequest("p")
        manager.setRequest(req)
        manager.submit("manual")
        assertEquals("manual", received)
        assertNull(manager.current)
    }

    @Test
    fun inputManagerCancelClears() {
        val manager = InputManager()
        var received: Any? = null
        manager.onResult = { _, _ -> received = "should-not-happen" }

        val req = LineInputRequest("p")
        manager.setRequest(req)
        manager.cancel()
        assertNull(received)
        assertNull(manager.current)
    }

    @Test
    fun inputManagerTickCompletesTimedRequest() {
        val manager = InputManager()
        var received: Any? = null
        manager.onResult = { _, result -> received = result }

        val req = TimedInputRequest(0.01f, "tick-default")
        manager.setRequest(req)
        manager.tick(0.02f)
        assertEquals("tick-default", received)
        assertNull(manager.current)
    }
}
