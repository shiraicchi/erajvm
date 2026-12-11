package erajvm.config

/**
 * Observes changes to a single config key at runtime.
 *
 * [Config.notifyChange] invokes [onConfigChanged] on every registered observer
 * whenever a key's value changes (e.g. after a hot-reload).
 */
fun interface ConfigObserver {

    /** Called when `key` changes from `oldValue` to `newValue`. */
    fun onConfigChanged(key: ConfigKey, oldValue: Any?, newValue: Any?)
}
