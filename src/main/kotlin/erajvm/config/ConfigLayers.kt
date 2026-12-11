package erajvm.config

/**
 * The five config precedence layers, low to high:
 *
 * 1. `defaults`   — built-in defaults from `ConfigKeyRegistry` metadata
 * 2. `system`     — `_default.config` / `default.config` (csv dir)
 * 3. `install`    — `emuera.config` (exe dir)
 * 4. `game`       — `_fixed.config` / `fixed.config` (csv dir, fix=true)
 * 5. `cli`        — command-line overrides (empty by default)
 *
 * `merged()` applies each layer in order, so higher layers override lower ones.
 */
data class ConfigLayers(
    val defaults: Map<ConfigKey, Any?>,
    val system: Map<ConfigKey, Any?>,
    val install: Map<ConfigKey, Any?>,
    val game: Map<ConfigKey, Any?>,
    val cli: Map<ConfigKey, Any?>,
) {

    /** Merge all layers into a single map (highest precedence wins). */
    fun merged(): Map<ConfigKey, Any?> {
        val result = LinkedHashMap<ConfigKey, Any?>()
        result.putAll(defaults)
        result.putAll(system)
        result.putAll(install)
        result.putAll(game)
        result.putAll(cli)
        return result
    }
}
