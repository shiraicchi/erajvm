package erajvm.resources.graphics

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap

import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import erajvm.resources.csvtables.GraphicRes
import erajvm.resources.csvtables.GraphicType
import erajvm.resources.csvtables.ResourceTables
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import java.io.File

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class GraphicsTest {

    private lateinit var app: HeadlessApplication

    private fun onePixelTexture(): Texture {
        val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
        val texture = Texture(pixmap)
        pixmap.dispose()
        return texture
    }

    private fun makePng(path: String, width: Int, height: Int, color: Color) {
        val pixmap = Pixmap(width, height, Pixmap.Format.RGBA8888)
        pixmap.setColor(color)
        pixmap.fill()
        PixmapIO.writePNG(FileHandle(path), pixmap)
        pixmap.dispose()
    }

    @BeforeAll
    fun setUp() {
        val listener = object : ApplicationAdapter() {
        }
        app = HeadlessApplication(listener, HeadlessApplicationConfiguration())
        // Headless backend leaves Gdx.gl / Gdx.gl20 null; stub them so Texture/FrameBuffer can be created.
        val gl = mock(GL20::class.java)
        Gdx.gl20 = gl
        Gdx.gl = gl
        // A real GL driver returns valid handles and a complete framebuffer status; the Mockito mock
        // returns 0 for both, which makes FrameBuffer.build() throw "unknown error 0".
        Mockito.`when`(gl.glGenFramebuffer()).thenReturn(1)
        Mockito.`when`(gl.glGenTexture()).thenReturn(1)
        Mockito.`when`(gl.glCheckFramebufferStatus(GL20.GL_FRAMEBUFFER)).thenReturn(GL20.GL_FRAMEBUFFER_COMPLETE)
    }

    @AfterAll
    fun tearDown() {
        app.exit()
    }

    // --- 3.1 TextureCache --------------------------------------------------

    @Test
    fun textureCacheLoadsAndCachesByPath() {
        val png = File(java.io.File.createTempFile("erajvm-tex", ".png").absolutePath)
        makePng(png.absolutePath, 64, 32, Color.GREEN)
        try {
            val cache = TextureCache()
            val t1 = cache.getTexture(png.absolutePath)
            val t2 = cache.getTexture(png.absolutePath) // cached: same instance
            assertEquals(64, t1.width)
            assertEquals(32, t1.height)
            assertTrue(t1 === t2, "expected cached texture instance")
            assertTrue(cache.hasTexture(png.absolutePath))
            cache.dispose()
        } finally {
            png.delete()
        }
    }

    @Test
    fun textureCacheRegionForPathAndId() {
        val png = File(java.io.File.createTempFile("erajvm-tex2", ".png").absolutePath)
        makePng(png.absolutePath, 100, 50, Color.BLUE)
        try {
            val cache = TextureCache()
            val region = cache.getRegion(png.absolutePath)
            assertNotNull(region)
            assertEquals(100, region.regionWidth.toInt())
            assertEquals(50, region.regionHeight.toInt())

            // getRegion(id) resolves via tables
            val tables = ResourceTables(
                graphics = mapOf(7 to GraphicRes(7, png.absolutePath, GraphicType.SPRITE)),
            )
            val cacheWithTables = TextureCache(tables)
            val regionById = cacheWithTables.getRegion(7)
            assertNotNull(regionById)
            assertEquals(100, regionById.regionWidth.toInt())

            // unknown id without tables → null
            assertNull(cache.getRegion(999))
            cache.dispose()
            cacheWithTables.dispose()
        } finally {
            png.delete()
        }
    }

    // --- 3.2 GBufferManager ------------------------------------------------

    @Test
    fun gBufferManagerAllocatesAndResizes() {
        val mgr = GBufferManager()
        try {
            val b1 = mgr.getBuffer(1, 100, 100)
            assertNotNull(b1)
            assertEquals(100, b1.width)
            assertEquals(100, b1.height)

            // Same id returns the same instance until disposed/resized
            val b1b = mgr.getBuffer(1, 100, 100)
            assertTrue(b1 === b1b)

            // Resize changes dimensions and reallocates
            mgr.resize(1, 200, 150)
            val b1c = mgr.buffer(1)
            assertNotNull(b1c)
            assertEquals(200, b1c!!.width)
            assertEquals(150, b1c.height)
            assertTrue(b1c !== b1, "resized buffer should be a new instance")

            // buffer(2) is null until allocated
            assertNull(mgr.buffer(2))

            // Dispose single buffer
            mgr.dispose(1)
            assertNull(mgr.buffer(1))

            // disposeAll clears everything
            mgr.getBuffer(3, 10, 10)
            mgr.getBuffer(4, 10, 10)
            mgr.disposeAll()
            assertNull(mgr.buffer(3))
            assertNull(mgr.buffer(4))
        } finally {
            mgr.disposeAll()
        }
    }

    // --- 3.4 CroppedImage --------------------------------------------------

    @Test
    fun croppedImageFromTextureAndRect() {
        val png = File(java.io.File.createTempFile("erajvm-crop", ".png").absolutePath)
        makePng(png.absolutePath, 128, 128, Color.WHITE)
        val texture = Texture(FileHandle(png.absolutePath))
        try {
            val crop = CroppedImage(texture, 10, 20, 30, 40)
            assertEquals(30, crop.width)
            assertEquals(40, crop.height)
            assertEquals(30, crop.region.regionWidth.toInt())
            assertEquals(40, crop.region.regionHeight.toInt())
            assertTrue(crop.texture === texture)
        } finally {
            texture.dispose()
            png.delete()
        }
    }

    // --- 3.3 GraphicsOps (stub + real context) -----------------------------

    private class StubContext : GfxRenderContext {
        var beginCount = 0
        var endCount = 0
        var clearCalled = false
        var drawSpriteCalled = false
        override fun begin(target: FrameBuffer?) { beginCount++ }
        override fun end() { endCount++ }
        override fun clear(color: Color) { clearCalled = true }
        override fun drawSprite(texture: Texture, x: Float, y: Float) { drawSpriteCalled = true }
        override fun drawRect(x: Float, y: Float, w: Float, h: Float, color: Color) {}
        override fun copyBuffer(src: FrameBuffer, dst: FrameBuffer) {}
        override fun drawText(text: String, x: Float, y: Float, color: Color, font: BitmapFont) {}
    }

    @Test
    fun graphicsOpsDelegatesToContext() {
        val mgr = GBufferManager()
        val ctx = StubContext()
        val ops = GraphicsOps(mgr, ctx)
        try {
            mgr.getBuffer(1, 64, 64)
            ops.clearBuffer(1, Color.RED)
            ops.drawSprite(1, onePixelTexture(), 10f, 20f)
            ops.drawRect(1, 0f, 0f, 10f, 10f, Color.GREEN)
            ops.copyBuffer(1, 1)
            ops.drawText(1, "hi", 0f, 0f, Color.WHITE, BitmapFont())

            assertEquals(5, ctx.beginCount, "one begin per op")
            assertEquals(5, ctx.endCount, "one end per op")
            assertTrue(ctx.clearCalled)
            assertTrue(ctx.drawSpriteCalled)

            ops.dispose()
            assertNull(mgr.buffer(1))
        } finally {
            mgr.disposeAll()
        }
    }

    @Test
    fun graphicsOpsIsNoopWithoutContext() {
        val mgr = GBufferManager()
        val ops = GraphicsOps(mgr, null)
        try {
            mgr.getBuffer(1, 32, 32)
            // Should not throw even with no context bound
            ops.clearBuffer(1)
            ops.drawSprite(1, onePixelTexture(), 0f, 0f)
            ops.drawRect(1, 0f, 0f, 4f, 4f, Color.WHITE)
            ops.copyBuffer(1, 1)
            ops.drawText(1, "x", 0f, 0f, Color.WHITE, BitmapFont())
            ops.dispose()
        } finally {
            mgr.disposeAll()
        }
    }
}
