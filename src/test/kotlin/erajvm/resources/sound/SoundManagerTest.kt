package erajvm.resources.sound

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import erajvm.resources.csvtables.ResourceTables
import erajvm.resources.csvtables.SoundRes
import erajvm.resources.csvtables.SoundType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class SoundManagerTest {

    private lateinit var app: HeadlessApplication

    private fun soundRes(id: Int, file: String, type: SoundType = SoundType.SE): SoundRes =
        SoundRes(id = id, file = file, type = type)

    private fun tables(vararg sounds: SoundRes): ResourceTables {
        val soundMap = sounds.associateBy { it.id }
        return ResourceTables(
            sounds = soundMap,
            soundsByName = soundMap.entries.associate { it.value.file to it.key },
        )
    }

    @BeforeAll
    fun setUp() {
        val listener = object : ApplicationAdapter() {
        }
        app = HeadlessApplication(listener, HeadlessApplicationConfiguration())
        SoundManager.setTables(tables(
            soundRes(1, "se1.wav"),
            soundRes(2, "se2.wav"),
            soundRes(3, "bgm1.wav", SoundType.BGM),
        ))
    }

    @AfterAll
    fun tearDown() {
        SoundManager.dispose()
        app.exit()
    }

    // --- BGM ---

    @Test
    fun playBgmStartsAndStops() {
        SoundManager.playBgm(3)
        assertTrue(SoundManager.isBgmPlaying())
        SoundManager.stopBgm()
        assertFalse(SoundManager.isBgmPlaying())
    }

    @Test
    fun playBgmReplacesCurrent() {
        SoundManager.playBgm(3)
        assertTrue(SoundManager.isBgmPlaying())
        SoundManager.playBgm(3) // same id: stops previous, starts again
        assertTrue(SoundManager.isBgmPlaying())
        SoundManager.stopBgm()
    }

    @Test
    fun setBgmVolumeAndLoopDoNotThrow() {
        SoundManager.playBgm(3)
        SoundManager.setBgmVolume(0.5f)
        SoundManager.setBgmLoop(true)
        assertTrue(SoundManager.isBgmPlaying())
        SoundManager.stopBgm()
    }

    // --- SE ---

    @Test
    fun playSeReturnsHandleAndCounts() {
        assertEquals(0, SoundManager.seVoiceCount())
        val h1 = SoundManager.playSe(1)
        assertNotEquals(-1L, h1)
        assertEquals(1, SoundManager.seVoiceCount())
        val h2 = SoundManager.playSe(2)
        assertNotEquals(-1L, h2)
        assertNotEquals(h1, h2)
        assertEquals(2, SoundManager.seVoiceCount())
        SoundManager.stopAllSe()
    }

    @Test
    fun stopSeRemovesVoice() {
        val h = SoundManager.playSe(1)
        assertEquals(1, SoundManager.seVoiceCount())
        SoundManager.stopSe(h)
        assertEquals(0, SoundManager.seVoiceCount())
        // stopping again is a no-op
        SoundManager.stopSe(h)
        assertEquals(0, SoundManager.seVoiceCount())
    }

    @Test
    fun stopAllSeStopsEverything() {
        SoundManager.playSe(1)
        SoundManager.playSe(2)
        assertEquals(2, SoundManager.seVoiceCount())
        SoundManager.stopAllSe()
        assertEquals(0, SoundManager.seVoiceCount())
    }

    @Test
    fun unknownIdReturnsMinusOne() {
        assertEquals(-1L, SoundManager.playSe(999))
        assertEquals(0, SoundManager.seVoiceCount())
    }

    @Test
    fun setSeVolumeAndLoopDoNotThrow() {
        val h = SoundManager.playSe(1)
        SoundManager.setSeVolume(0.25f)
        SoundManager.setSeLoop(true)
        SoundManager.stopSe(h)
    }

    @Test
    fun maxSeVoicesStealsOldest() {
        val handles = mutableListOf<Long>()
        repeat(17) { handles.add(SoundManager.playSe(1)) }
        // capped at MAX_SE_VOICES
        assertEquals(16, SoundManager.seVoiceCount())
        // the first (oldest) handle should no longer be stoppable (it was stolen)
        SoundManager.stopSe(handles[0])
        assertEquals(16, SoundManager.seVoiceCount()) // unchanged: already gone
        SoundManager.stopAllSe()
        assertEquals(0, SoundManager.seVoiceCount())
    }

    // --- fade ---

    @Test
    fun fadeBgmAndUpdateComplete() {
        SoundManager.playBgm(3)
        SoundManager.fadeBgm(0.0f, 50)
        SoundManager.update(100) // beyond duration: fade completes and is removed
        assertTrue(SoundManager.isBgmPlaying())
        SoundManager.stopBgm()
    }

    @Test
    fun fadeSeAndUpdateComplete() {
        val h = SoundManager.playSe(1)
        SoundManager.fadeSe(h, 0.0f, 50)
        SoundManager.update(100)
        assertEquals(1, SoundManager.seVoiceCount()) // still playing, just faded
        SoundManager.stopSe(h)
    }

    @Test
    fun fadeUnknownSeHandleIsNoop() {
        SoundManager.fadeSe(42L, 0.0f, 50)
        SoundManager.update(100)
        assertEquals(0, SoundManager.seVoiceCount())
    }

    // --- FileHandle resolution used by loader ---

    @Test
    fun loadSoundResolvesFileFromTables() {
        // headless MockAudio accepts any FileHandle; this just confirms no crash
        val h = SoundManager.playSe(1)
        assertNotEquals(-1L, h)
        SoundManager.stopSe(h)
    }
}
