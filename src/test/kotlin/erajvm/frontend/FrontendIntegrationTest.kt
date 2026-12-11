package erajvm.frontend

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.math.Vector3
import java.nio.IntBuffer
import kotlin.test.Test
import kotlin.test.assertNotNull
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

/**
 * Integration test for `EraJvmApplication`'s lifecycle: `create`/`render`/`resize`/`dispose`
 * must run cleanly against a headless GL context.
 *
 * `SpriteBatch` (created by `RenderContext`) allocates native buffers, which a headless
 * test environment cannot provide. A `SpriteBatch` mock is injected into `RenderContext`
 * so the application layer can be exercised without a real GPU or LWJGL backend.
 */
@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class FrontendIntegrationTest {

    private lateinit var listener: EraJvmApplication

    @BeforeEach
    fun setUp() {
        val gl = mock(GL20::class.java)
        Gdx.gl20 = gl
        Gdx.gl = gl

        // Shader handles.
        `when`(gl.glCreateShader(anyInt())).thenReturn(1)
        `when`(gl.glCreateProgram()).thenReturn(1)
        // Uniform locations.
        `when`(gl.glGetUniformLocation(anyInt(), anyString())).thenReturn(0)
        // Compile / link status -> report success (IntBuffer param).
        `when`(gl.glGetShaderiv(anyInt(), anyInt(), any())).thenAnswer {
            it.getArgument<IntBuffer>(2).put(1)
        }
        `when`(gl.glGetProgramiv(anyInt(), anyInt(), any())).thenAnswer {
            it.getArgument<IntBuffer>(2).put(1)
        }
        // glGetIntegerv(int, IntBuffer) -> write a value into the buffer.
        `when`(gl.glGetIntegerv(anyInt(), any())).thenAnswer {
            it.getArgument<IntBuffer>(1).put(1)
        }

        val mockBatch = mock(SpriteBatch::class.java)
        val mockCamera = mock(OrthographicCamera::class.java)
        // Camera.position is a public final field; Mockito leaves it null, so seed it with
        // a real Vector3 (pure Java, no native) so resize()'s position.set() doesn't NPE.
        OrthographicCamera::class.java.getField("position").apply {
            isAccessible = true
        }.set(mockCamera, Vector3())
        listener = EraJvmApplication(RenderContext(800, 600, mockBatch, mockCamera))
        listener.create()
    }

    @AfterEach
    fun tearDown() {
        listener.dispose()
    }

    @Test
    fun eraJvmApplicationLifecycleRunsCleanly() {
        assertNotNull(listener.renderContext)
        assertDoesNotThrow { listener.render() }
        assertDoesNotThrow { listener.resize(800, 600) }
    }
}
