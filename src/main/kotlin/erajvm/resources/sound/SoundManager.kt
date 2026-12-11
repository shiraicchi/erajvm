package erajvm.resources.sound

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import erajvm.resources.csvtables.ResourceTables
import erajvm.resources.csvtables.SoundRes
import java.io.File

/**
 * Manages music (BGM) and sound effects (SE) for a loaded game.
 *
 * Mirrors Emuera's `Sound.NAudio.cs` model:
 *   - One BGM at a time, streamed from a `Music` instance, with volume + looping.
 *   - Many concurrent SE from decoded `Sound` instances, each returning a play handle.
 *   - `MAX_SE_VOICES` (16) concurrent SE; the oldest voice is stolen on overflow.
 *
 * `setTables` must be called with the loaded `ResourceTables` before playback so
 * resource ids can be resolved to files. Caches `Music`/`Sound` by id for reuse.
 *
 * Play handles are allocated by this manager (a simple counter) so they remain
 * stable and unique regardless of the backend's `Sound.play()` return value.
 */
object SoundManager {

    private const val MAX_SE_VOICES = 16

    /** Tables resolved when a game loads; used to map sound id → file. */
    private var tables: ResourceTables? = null

    private val musicById = mutableMapOf<Int, Music>()
    private val soundById = mutableMapOf<Int, Sound>()

    /** Currently playing BGM, if any. Non-null means BGM is playing. */
    private var currentBgm: Music? = null
    private var bgmVolume = 1f
    private var bgmLoop = false

    /** Default SE volume applied to newly played (and currently playing) SE. */
    private var seVolume = 1f
    /** Whether newly played SE loop by default. */
    private var seLoop = false

    /** Next SE play handle to hand out. */
    private var nextSeHandle = 1L
    /** Playing SE instance handles, oldest first (for voice stealing). */
    private val seHandles = mutableListOf<Long>()
    /** Instance handle → the `Sound` it was played from (needed to stop it). */
    private val seInstanceSound = mutableMapOf<Long, Sound>()
    /** Instance handle → libGDX play handle returned by `Sound.play`. */
    private val seLibGdxHandle = mutableMapOf<Long, Long>()
    /** Instance handle → current volume (libGDX `Sound` exposes no per-instance getter). */
    private val seVolumeByHandle = mutableMapOf<Long, Float>()

    // ---------------- setup ----------------

    /** Sets the resource tables used to resolve sound ids to files. */
    fun setTables(t: ResourceTables?) {
        tables = t
    }

    private fun soundRes(id: Int): SoundRes? = tables?.sounds[id]

    /** Loads (once) and returns the `Sound` for sound resource `id`. */
    private fun loadSound(id: Int): Sound? = soundById.getOrPut(id) {
        val res = soundRes(id) ?: return null
        Gdx.audio.newSound(Gdx.files.absolute(File(res.file).absolutePath))
    }

    /** Loads (once) and returns the `Music` for sound resource `id`. */
    private fun loadMusic(id: Int): Music? = musicById.getOrPut(id) {
        val res = soundRes(id) ?: return null
        Gdx.audio.newMusic(Gdx.files.absolute(File(res.file).absolutePath))
    }

    // ---------------- BGM ----------------

    /** Plays BGM resource `id`, stopping any currently playing BGM. */
    fun playBgm(id: Int) {
        stopBgm()
        val music = loadMusic(id) ?: return
        music.setLooping(bgmLoop)
        music.setVolume(bgmVolume)
        music.play()
        currentBgm = music
    }

    /** Stops the currently playing BGM, if any. */
    fun stopBgm() {
        currentBgm?.stop()
        currentBgm = null
    }

    /** Returns true if a BGM is currently playing. */
    fun isBgmPlaying(): Boolean = currentBgm != null

    /** Sets BGM volume (0–1) and applies it to the current BGM. */
    fun setBgmVolume(volume: Float) {
        bgmVolume = volume.coerceIn(0f, 1f)
        currentBgm?.setVolume(bgmVolume)
    }

    /** Sets whether the current (and next) BGM loops. */
    fun setBgmLoop(loop: Boolean) {
        bgmLoop = loop
        currentBgm?.setLooping(loop)
    }

    // ---------------- SE ----------------

    /**
     * Plays SE resource `id` and returns a play handle used to stop/control that instance.
     * Returns `-1` if the resource cannot be loaded.
     */
    fun playSe(id: Int): Long {
        val sound = loadSound(id) ?: return -1
        stealOldestVoiceIfNeeded()
        val libHandle = sound.play(seVolume)
        sound.setLooping(libHandle, seLoop)
        val handle = nextSeHandle
        nextSeHandle += 1
        seInstanceSound[handle] = sound
        seLibGdxHandle[handle] = libHandle
        seVolumeByHandle[handle] = seVolume
        seHandles.add(handle)
        return handle
    }

    /** Stops the SE instance identified by `handle` (as returned by `playSe`). */
    fun stopSe(handle: Long) {
        val sound = seInstanceSound.remove(handle) ?: return
        seHandles.remove(handle)
        seVolumeByHandle.remove(handle)
        val libHandle = seLibGdxHandle.remove(handle)
        if (libHandle != null) sound.stop(libHandle)
    }

    /** Stops all currently playing SE. */
    fun stopAllSe() {
        for (handle in seHandles.toList()) {
            stopSe(handle)
        }
    }

    /** Returns the number of SE voices currently playing. */
    fun seVoiceCount(): Int = seHandles.size

    /** Sets default SE volume (0–1) and applies it to currently playing SE. */
    fun setSeVolume(volume: Float) {
        seVolume = volume.coerceIn(0f, 1f)
        for ((handle, sound) in seInstanceSound) {
            seVolumeByHandle[handle] = seVolume
            sound.setVolume(handle, seVolume)
        }
    }

    /** Sets whether newly played SE loop by default. */
    fun setSeLoop(loop: Boolean) {
        seLoop = loop
    }

    /** Stops the oldest SE voice when at capacity. */
    private fun stealOldestVoiceIfNeeded() {
        while (seHandles.size >= MAX_SE_VOICES) {
            stopSe(seHandles.first())
        }
    }

    // ---------------- fade ----------------

    private data class FadeState(
        val startVol: Float,
        val targetVol: Float,
        val durationMs: Long,
        var elapsedMs: Long = 0,
    )

    private var bgmFade: FadeState? = null
    private val seFades = mutableMapOf<Long, FadeState>()

    /**
     * Fades the current BGM from its current volume to `targetVolume` over `durationMs`.
     * Call [`update`] each frame to advance the fade.
     */
    fun fadeBgm(targetVolume: Float, durationMs: Long) {
        val current = currentBgm?.volume ?: bgmVolume
        bgmFade = FadeState(startVol = current.coerceIn(0f, 1f),
            targetVol = targetVolume.coerceIn(0f, 1f), durationMs = durationMs.coerceAtLeast(0))
    }

    /**
     * Fades SE instance `handle` from its current volume to `targetVolume` over `durationMs`.
     * Call [`update`] each frame to advance the fade. No-op if `handle` is not playing.
     */
    fun fadeSe(handle: Long, targetVolume: Float, durationMs: Long) {
        val current = seVolumeByHandle[handle] ?: return
        seFades[handle] = FadeState(startVol = current.coerceIn(0f, 1f),
            targetVol = targetVolume.coerceIn(0f, 1f), durationMs = durationMs.coerceAtLeast(0))
    }

    /** Advances all active fades by `deltaMs`. Call once per frame from the game loop. */
    fun update(deltaMs: Long) {
        bgmFade = advanceBgmFade(bgmFade, deltaMs)
        for (handle in seFades.keys.toList()) {
            val advanced = advanceSeFade(handle, seFades[handle]!!, deltaMs)
            if (advanced == null) {
                seFades.remove(handle)
            } else {
                seFades[handle] = advanced
            }
        }
    }

    private fun advanceBgmFade(state: FadeState?, deltaMs: Long): FadeState? = state?.let { s ->
        val next = s.copy(elapsedMs = s.elapsedMs + deltaMs)
        val t = if (next.durationMs <= 0) 1f else (next.elapsedMs / next.durationMs.toFloat()).coerceIn(0f, 1f)
        val vol = s.startVol + (s.targetVol - s.startVol) * t
        currentBgm?.setVolume(vol)
        if (next.elapsedMs >= next.durationMs) null else next
    }

    private fun advanceSeFade(handle: Long, state: FadeState, deltaMs: Long): FadeState? {
        val sound = seInstanceSound[handle] ?: return null
        val next = state.copy(elapsedMs = state.elapsedMs + deltaMs)
        val t = if (next.durationMs <= 0) 1f else (next.elapsedMs / next.durationMs.toFloat()).coerceIn(0f, 1f)
        val vol = state.startVol + (state.targetVol - state.startVol) * t
        seVolumeByHandle[handle] = vol
        sound.setVolume(handle, vol)
        return if (next.elapsedMs >= next.durationMs) null else next
    }

    /** Disposes all cached music, sounds, and stops playback. */
    fun dispose() {
        stopBgm()
        stopAllSe()
        musicById.values.forEach { it.dispose() }
        soundById.values.forEach { it.dispose() }
        musicById.clear()
        soundById.clear()
        seInstanceSound.clear()
        seHandles.clear()
        seLibGdxHandle.clear()
        seVolumeByHandle.clear()
        bgmFade = null
        seFades.clear()
        nextSeHandle = 1L
    }
}
