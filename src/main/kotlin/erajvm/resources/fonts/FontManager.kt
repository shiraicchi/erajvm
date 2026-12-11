package erajvm.resources.fonts

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import erajvm.config.Config
import erajvm.config.ConfigKey
import erajvm.resources.csvtables.FontRes
import erajvm.resources.csvtables.FontStyle
import erajvm.resources.csvtables.ResourceTables
import java.io.File

/**
 * Key for caching a [BitmapFont] by the source font file, size and style.
 */
data class FontKey(
    val file: String,
    val size: Int,
    val style: FontStyle,
)

/**
 * Manages fonts for a loaded game.
 *
 * Mirrors Emuera's `FontFactory`:
 *   - `BitmapFont` cache keyed by (file, size, style).
 *   - One `FreeTypeFontGenerator` per TTF file, reused across sizes/styles.
 *   - Font name → file resolution: config path → system font dirs → bundled fallback.
 *
 * `setTables` must be called with the loaded `ResourceTables` before `getFont(id)`
 * can resolve a font id → `FontRes` → file → `BitmapFont`.
 */
object FontManager {

    private var tables: ResourceTables? = null

    /** Config used for font discovery (loaded once, lazily). */
    private val config: Config by lazy { Config.load() }

    /** One FreeTypeFontGenerator per TTF file, reused across sizes/styles. */
    private val generators = mutableMapOf<String, FreeTypeFontGenerator>()

    /** Cached BitmapFont instances by (file, size, style). */
    private val fonts = mutableMapOf<FontKey, BitmapFont>()

    // ---------------- setup ----------------

    /** Sets the resource tables used to resolve font ids to files. */
    fun setTables(t: ResourceTables?) {
        tables = t
    }

    private fun fontRes(id: Int): FontRes? = tables?.fonts[id]

    // ---------------- font discovery (5.2) ----------------

    /**
     * Resolves a font name (from FONT.CSV's FontName column) to an actual font
     * file on disk, in this order:
     *   1. Config path — if `name` (or [ConfigKey.FontName]) is an absolute path
     *      to an existing file.
     *   2. System font directories — Linux /usr/share/fonts, Windows Fonts,
     *      macOS /Library/Fonts, searched for a file whose name matches.
     *   3. Bundled fallback — `fonts/<name>.ttf` next to the working directory.
     *
     * Returns null when no matching file is found.
     */
    fun resolveFontFile(name: String): String? {
        if (name.isBlank()) return null

        // 1. Config path / direct path.
        val configured = config.getString(ConfigKey.FontName).takeIf { it.isNotBlank() }
        if (configured != null) {
            val direct = File(configured)
            if (direct.exists() && direct.isFile) return direct.absolutePath
            if (configured == name) {
                val f = File(name)
                if (f.exists() && f.isFile) return f.absolutePath
            }
        }

        // If name itself is an existing file, use it.
        val direct = File(name)
        if (direct.exists() && direct.isFile) return direct.absolutePath

        // 2. System font directories (one level, then one nested level).
        val target = normalize(name)
        val systemHit = systemDirs()
            .flatMap { dir -> dir.listFiles()?.toList() ?: emptyList() }
            .filter { it.isFile && normalize(it.name).contains(target) }
            .firstOrNull()
            ?.absolutePath
        if (systemHit != null) return systemHit

        val systemHitDeep = systemDirs()
            .flatMap { dir ->
                dir.listFiles()?.flatMap { sub ->
                    if (sub.isDirectory) sub.listFiles()?.toList() ?: emptyList() else emptyList()
                } ?: emptyList()
            }
            .filter { it.isFile && normalize(it.name).contains(target) }
            .firstOrNull()
            ?.absolutePath
        if (systemHitDeep != null) return systemHitDeep

        // 3. Bundled fallback: a font shipped with the game.
        val bundled = File("fonts", "$name.ttf")
        if (bundled.exists() && bundled.isFile) return bundled.absolutePath

        return null
    }

    private fun systemDirs(): List<File> = buildList {
        // Linux.
        add(File("/usr/share/fonts"))
        add(File("/usr/local/share/fonts"))
        val home = File(System.getProperty("user.home"), ".fonts")
        if (home.exists()) add(home)
        // Windows.
        val windir = System.getenv("WINDIR")
        if (windir != null) add(File(windir, "Fonts"))
        // macOS.
        add(File("/Library/Fonts"))
        add(File(System.getProperty("user.home"), "Library/Fonts"))
    }

    /** Lowercases and strips everything but alphanumerics, so "MS Gothic" matches "msgothic.ttc". */
    private fun normalize(s: String): String = s.lowercase().replace(Regex("[^a-z0-9]"), "")

    /** Returns the cached (or newly created) FreeTypeFontGenerator for `file`. */
    private fun generatorFor(file: String): FreeTypeFontGenerator? {
        return generators[file] ?: run {
            val gen = try { FreeTypeFontGenerator(FileHandle(file)) } catch (_: Exception) { null }
            if (gen != null) generators[file] = gen
            gen
        }
    }

    // ---------------- access (5.1, 5.3) ----------------

    /**
     * Returns the cached (or newly generated) `BitmapFont` for font resource `id`.
     * Resolves the font's name → file via [resolveFontFile], then generates/caches
     * by (file, size, style). Returns null when the id is unknown or no font file
     * can be found.
     */
    fun getFont(id: Int): BitmapFont? {
        val res = fontRes(id) ?: return null
        val file = resolveFontFile(res.name) ?: return null
        return getFont(file, res.size, res.style)
    }

    /**
     * Returns the cached (or newly generated) `BitmapFont` for `file` at `size`
     * in `style`. The generator is reused across sizes/styles for the same file.
     */
    fun getFont(file: String, size: Int, style: FontStyle): BitmapFont? {
        val key = FontKey(file, size, style)
        return fonts.getOrPut(key) {
            val generator = generatorFor(file) ?: return null
            val param = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
                this.size = size.coerceAtLeast(1)
                this.characters = defaultChars()
            }
            generator.generateFont(param)
        }
    }

    // ---------------- glyph generation (5.4) ----------------

    /**
     * Characters pre-generated for every font: ASCII, Latin-1 symbols, Hiragana,
     * Katakana (incl. half-width), JIS Kanji (CJK Unified Ideographs superset)
     * and common symbols.
     */
    private fun defaultChars(): String = buildString {
            // ASCII + common symbols (0x20-0x7E).
            for (i in 0x20..0x7E) append(i.toChar())
            // Latin-1 supplement symbols (0xA0-0xFF).
            for (i in 0xA0..0xFF) append(i.toChar())
            // Hiragana (U+3040-U+309F).
            for (i in 0x3040..0x309F) append(i.toChar())
            // Katakana (U+30A0-U+30FF).
            for (i in 0x30A0..0x30FF) append(i.toChar())
            // Half-width Katakana (U+FF60-U+FF9F).
            for (i in 0xFF60..0xFF9F) append(i.toChar())
            // JIS Kanji — CJK Unified Ideographs (superset of JIS X 0208 kanji).
            for (i in 0x4E00..0x9FFF) append(i.toChar())
        }

    // ---------------- disposal ----------------

    /** Disposes every cached font and generator. */
    fun dispose() {
        fonts.values.forEach { it.dispose() }
        fonts.clear()
        generators.values.forEach { it.dispose() }
        generators.clear()
    }
}
