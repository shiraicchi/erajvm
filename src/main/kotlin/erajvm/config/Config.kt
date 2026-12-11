package erajvm.config

/**
 * A recorded change to a single config key, produced by [Config.reload].
 */
data class ConfigChange(
    val key: ConfigKey,
    val oldValue: Any?,
    val newValue: Any?
)

/**
 * Runtime config facade over the five-layer [ConfigLoader] result.
 *
 * Provides type-safe getters (`getInt`, `getBool`, `getString`, `getPath`,
 * `getEnum`), observer registration (`addObserver`/`removeObserver`/`notifyChange`),
 * hot-reload (`reload`) with diffing, and [snapshot] for save files.
 *
 * Mirrors Emuera's `ConfigData` runtime access plus its config-change
 * notification.
 */
class Config private constructor(
    private val params: ConfigLoaderParams,
    private var layers: ConfigLayers,
    private val observers: MutableList<ConfigObserver> = mutableListOf()
) {

    constructor(params: ConfigLoaderParams) : this(params, ConfigLoader.loadAll(params))

    companion object {
        /** Load config from disk using the five precedence layers. */
        fun load(params: ConfigLoaderParams = ConfigLoaderParams()): Config = Config(params)
    }

    /** Current merged view (highest precedence layer wins). Fresh map per access. */
    val merged: Map<ConfigKey, Any?>
        get() = layers.merged()

    // --- type-safe getters ---------------------------------------------------

    fun getInt(key: ConfigKey): Int {
        requireValueType(key, ConfigType.INT)
        val value = valueOf(key)
        return when (value) {
            is Int -> value
            is Long -> value.toInt()
            else -> throw IllegalStateException("Config key ${key.name} is not an INT value: $value")
        }
    }

    fun getBool(key: ConfigKey): Boolean {
        requireValueType(key, ConfigType.BOOL)
        val value = valueOf(key) ?: return false
        return when (value) {
            is Boolean -> value
            else -> throw IllegalStateException("Config key ${key.name} is not a BOOL value: $value")
        }
    }

    fun getString(key: ConfigKey): String {
        val value = valueOf(key) ?: return ""
        return when (value) {
            is String -> value
            else -> value.toString()
        }
    }

    /** A [ConfigType.PATH] key holds a file-system path as a string. */
    fun getPath(key: ConfigKey): String = getString(key)

    fun getEnum(key: ConfigKey): String {
        requireValueType(key, ConfigType.ENUM)
        val value = valueOf(key) ?: return ""
        return when (value) {
            is String -> value
            else -> throw IllegalStateException("Config key ${key.name} is not an ENUM value: $value")
        }
    }

    private fun valueOf(key: ConfigKey): Any? {
        val meta = ConfigKeyRegistry.byKey(key) ?: return null
        return merged[key] ?: meta.default
    }

    private fun requireValueType(key: ConfigKey, expected: ConfigType) {
        val meta = ConfigKeyRegistry.byKey(key)
            ?: throw IllegalArgumentException("Unknown config key: $key")
        if (meta.type != expected) {
            throw IllegalStateException("Config key ${key.name} is ${meta.type}, expected $expected")
        }
    }

    // --- observers -----------------------------------------------------------

    fun addObserver(observer: ConfigObserver) {
        if (observer !in observers) observers.add(observer)
    }

    fun removeObserver(observer: ConfigObserver) {
        observers.remove(observer)
    }

    /** Notify every observer of a single key change. */
    fun notifyChange(key: ConfigKey, oldValue: Any?, newValue: Any?) {
        val snapshot = observers.toList()
        for (observer in snapshot) {
            observer.onConfigChanged(key, oldValue, newValue)
        }
    }

    // --- hot-reload ----------------------------------------------------------

    /**
     * Re-runs the loader, diffs the new merged view against the old one, and
     * notifies observers of every changed key. Returns the list of changes.
     */
    fun reload(): List<ConfigChange> {
        val old = layers.merged().toMutableMap()
        layers = ConfigLoader.loadAll(params)
        val fresh = layers.merged()

        val changes = mutableListOf<ConfigChange>()
        for ((key, newValue) in fresh) {
            val oldValue = old.remove(key)
            if (oldValue != newValue) {
                changes.add(ConfigChange(key, oldValue, newValue))
            }
        }
        // Keys present before but absent now (only possible if defaults change).
        for ((key, oldValue) in old) {
            changes.add(ConfigChange(key, oldValue, null))
        }

        for (change in changes) {
            notifyChange(change.key, change.oldValue, change.newValue)
        }
        return changes
    }

    // --- snapshot ------------------------------------------------------------

    /**
     * Snapshot of the current merged config, suitable for writing to a save
     * file. The returned map is a copy; mutating it does not affect this config.
     */
    fun snapshot(): Map<ConfigKey, Any> {
        // All values here are non-null (filtered above); cast is safe.
        return layers.merged().filterValues { it != null }.toMap() as Map<ConfigKey, Any>
    }

    /**
     * Sets a config key's value in the highest-precedence (CLI) layer, after
     * validating the value type against the key's [ConfigType]. Notifies
     * observers of the change. Writing here overrides all lower layers; calling
     * [reload] discards CLI-layer changes, which gives the settings dialog its
     * Cancel semantics.
     */
    fun set(key: ConfigKey, value: Any?) {
        val meta = ConfigKeyRegistry.byKey(key)
            ?: throw IllegalArgumentException("Unknown config key: $key")
        when (meta.type) {
            ConfigType.BOOL -> require(value is Boolean) { "Expected Boolean for ${key.name}" }
            ConfigType.INT -> require(value is Number) { "Expected Number for ${key.name}" }
            ConfigType.STR, ConfigType.PATH -> require(value is String) { "Expected String for ${key.name}" }
            ConfigType.ENUM -> require(value is String) { "Expected String for ${key.name}" }
        }
        val oldValue = merged[key]
        val newCli = layers.cli.toMutableMap().apply { put(key, value) }
        layers = ConfigLayers(layers.defaults, layers.system, layers.install, layers.game, newCli)
        notifyChange(key, oldValue, value)
    }
}
