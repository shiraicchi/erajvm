package erajvm.resources

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import erajvm.resources.csvtables.ResourceTables
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import org.mockito.Mockito
import org.mockito.Mockito.mock
import java.io.File

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class ResourceManagerTest {

    private lateinit var app: HeadlessApplication
    private lateinit var gameDir: File

    @BeforeAll
    fun setUp() {
        val listener = object : ApplicationAdapter() {}
        app = HeadlessApplication(listener, HeadlessApplicationConfiguration())
        val gl = mock(GL20::class.java)
        Gdx.gl20 = gl
        Gdx.gl = gl
        Mockito.`when`(gl.glGenTexture()).thenReturn(1)
    }

    @BeforeEach
    fun reset() {
        ResourceManager.unloadGame()
        gameDir = File(java.io.File.createTempFile("erajvm-game", "").absolutePath)
        gameDir.delete()
        gameDir.mkdirs()
    }

    @AfterAll
    fun tearDown() {
        ResourceManager.unloadGame()
        app.exit()
    }

    private fun writeCsv(name: String, content: String) {
        File(gameDir, name).writeText(content)
    }

    private fun writePngInWorkingDir(name: String) {
        val file = File(name)
        val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
        PixmapIO.writePNG(FileHandle(file), pixmap)
        pixmap.dispose()
    }

    // --- 6.1 / 6.2: loadGame builds tables and wires managers ---

    @Test
    fun loadGameLoadsAllCsvsAndWiresManagers() {
        writeCsv("GRAPHICS.CSV", """ID,FileName,Type,Width,Height
1,chara.png,sprite,64,64
2,background.png,background,800,600
""")
        writeCsv("SOUND.CSV", """ID,FileName,Type,Volume,Loop
1,bgm.ogg,BGM,100,true
10,se.wav,SE,80,false
""")
        writeCsv("FONT.CSV", """ID,FontName,Size,Style
1,MS Gothic,12,regular
2,ＭＳ ゴシック,16,bold
""")

        ResourceManager.loadGame(gameDir)

        val tables = ResourceManager.getTables() ?: error("tables should not be null")
        assertEquals(2, tables.graphics.size)
        assertEquals(2, tables.sounds.size)
        assertEquals(2, tables.fonts.size)

        // TextureCache wired: getRegion(id) resolves via tables (file exists → non-null)
        writePngInWorkingDir("chara.png")
        try {
            val region = ResourceManager.textureCache.getRegion(1)
            assertNotNull(region)
            assertEquals(1, region.texture.width)
            assertEquals(1, region.texture.height)
        } finally {
            File("chara.png").delete()
        }

        // SoundManager / FontManager tables set — exist checks confirm wiring
        assertTrue(ResourceManager.graphicExists(1))
        assertTrue(ResourceManager.graphicExists(2))
        assertTrue(ResourceManager.soundExists(1))
        assertTrue(ResourceManager.soundExists(10))
        assertTrue(ResourceManager.fontExists(1))
        assertTrue(ResourceManager.fontExists(2))
    }

    @Test
    fun loadGameMissingCsvsAreEmptyTables() {
        ResourceManager.loadGame(gameDir)

        val tables = ResourceManager.getTables() ?: error("tables should not be null")
        assertEquals(0, tables.graphics.size)
        assertEquals(0, tables.sounds.size)
        assertEquals(0, tables.fonts.size)
    }

    @Test
    fun existChecksReturnFalseForUnknownIds() {
        writeCsv("GRAPHICS.CSV", "ID,FileName\n1,chara.png\n")
        writeCsv("SOUND.CSV", "ID,FileName,Type\n1,bgm.ogg,BGM\n")
        writeCsv("FONT.CSV", "ID,FontName,Size\n1,MS Gothic,12\n")

        ResourceManager.loadGame(gameDir)

        assertFalse(ResourceManager.graphicExists(999))
        assertFalse(ResourceManager.soundExists(999))
        assertFalse(ResourceManager.fontExists(999))
        assertFalse(ResourceManager.graphicExists(0))
        assertFalse(ResourceManager.soundExists(0))
        assertFalse(ResourceManager.fontExists(0))
    }

    @Test
    fun existChecksReturnFalseBeforeLoadGame() {
        assertFalse(ResourceManager.graphicExists(1))
        assertFalse(ResourceManager.soundExists(1))
        assertFalse(ResourceManager.fontExists(1))
    }

    // --- 6.3: unloadGame disposes everything ---

    @Test
    fun unloadGameClearsTables() {
        writeCsv("GRAPHICS.CSV", "ID,FileName\n1,chara.png\n")
        ResourceManager.loadGame(gameDir)
        assertTrue(ResourceManager.graphicExists(1))

        ResourceManager.unloadGame()

        assertNull(ResourceManager.getTables())
        assertFalse(ResourceManager.graphicExists(1))
        assertFalse(ResourceManager.soundExists(1))
        assertFalse(ResourceManager.fontExists(1))
    }

    @Test
    fun loadGameCanBeCalledRepeatedly() {
        writeCsv("GRAPHICS.CSV", "ID,FileName\n1,chara.png\n")
        ResourceManager.loadGame(gameDir)
        assertTrue(ResourceManager.graphicExists(1))

        writeCsv("GRAPHICS.CSV", "ID,FileName\n2,item.png\n")
        ResourceManager.loadGame(gameDir)
        assertFalse(ResourceManager.graphicExists(1))
        assertTrue(ResourceManager.graphicExists(2))
    }
}
