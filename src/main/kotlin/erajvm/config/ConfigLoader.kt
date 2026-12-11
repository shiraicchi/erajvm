package erajvm.config

import java.io.File

/**
 * Parameters for [ConfigLoader]. Directory locations mirror Emuera's
 * `Program.ExeDir` / `Program.CsvDir`; defaults point at the current working
 * directory and its `csv/` subdirectory.
 */
data class ConfigLoaderParams(
    val exedir: File = File(System.getProperty("user.dir")),
    val csvdir: File = File(System.getProperty("user.dir"), "csv"),
)

/**
 * Loads config across the five precedence layers and returns a [ConfigLayers].
 *
 * Mirrors Emuera's `ConfigData.LoadConfig()`:
 * 1. Built-in defaults (from `ConfigKeyRegistry` metadata)
 * 2. `_default.config` / `default.config` in the csv dir
 * 3. `emuera.config` in the exe dir
 * 4. `_fixed.config` / `fixed.config` in the csv dir (fix=true)
 * 5. CLI overrides (empty by default)
 *
 * Missing files are silently skipped. Invalid values in a layer are skipped
 * so the previous layer's value (or the default) applies — matching Emuera's
 * lenient "skip bad lines" behaviour.
 */
object ConfigLoader {

    fun loadAll(params: ConfigLoaderParams = ConfigLoaderParams()): ConfigLayers {
        val defaults = ConfigKeyRegistry.all.associateBy({ it.code }, { it.default })

        val systemRaw = loadLayer(params.csvdir.resolve("_default.config"))
            ?: loadLayer(params.csvdir.resolve("default.config"))
            ?: emptyMap()

        val installRaw = loadLayer(params.exedir.resolve("emuera.config")) ?: emptyMap()

        val gameRaw = loadLayer(params.csvdir.resolve("_fixed.config"))
            ?: loadLayer(params.csvdir.resolve("fixed.config"))
            ?: emptyMap()

        return ConfigLayers(
            defaults = defaults,
            system = parseLayer(systemRaw),
            install = parseLayer(installRaw),
            game = parseLayer(gameRaw),
            cli = emptyMap(),
        )
    }

    private fun loadLayer(file: File): Map<String, String>? {
        if (!file.exists()) return null
        val bytes = file.readBytes()
        val charset = ConfigEncoding.detectEncoding(bytes)
        val content = String(bytes, charset)
        return ConfigFileParser.parse(content)
    }

    private fun parseLayer(raw: Map<String, String>): Map<ConfigKey, Any?> {
        val result = LinkedHashMap<ConfigKey, Any?>()
        for ((keyStr, rawValue) in raw) {
            val meta = ConfigKeyRegistry.byKeyName(keyStr)
                ?: ConfigKeyRegistry.byNameJa(keyStr)
                ?: ConfigKeyRegistry.byNameEn(keyStr)
                ?: continue
            try {
                result[meta.code] = ConfigValueParser.parse(rawValue, meta)
            } catch (_: Exception) {
                // Invalid value → skip; previous layer / default wins.
                continue
            }
        }
        return result
    }
}
