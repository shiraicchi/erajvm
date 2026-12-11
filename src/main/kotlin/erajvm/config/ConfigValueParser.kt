package erajvm.config

/**
 * Converts a raw config-file string value into its typed value according to
 * the key's `ConfigType`, mirroring Emuera's `ConfigItem<T>.TryParse`.
 *
 * Invalid values throw `IllegalArgumentException`; the caller (ConfigLoader)
 * skips them so the previous layer's value (or the default) is used instead.
 */
object ConfigValueParser {

    fun parse(raw: String, meta: ConfigKeyMetadata): Any? {
        return when (meta.type) {
            ConfigType.BOOL -> parseBool(raw)
            ConfigType.INT -> parseIntOrLong(raw)
            ConfigType.STR, ConfigType.PATH -> raw
            ConfigType.ENUM -> raw
        }
    }

    private fun parseBool(raw: String): Boolean {
        val trimmed = raw.trim().uppercase()
        return when {
            trimmed == "TRUE" || trimmed == "YES" || trimmed == "1" -> true
            trimmed == "FALSE" || trimmed == "NO" || trimmed == "0" -> false
            else -> throw IllegalArgumentException("Invalid boolean value: '$raw'")
        }
    }

    private fun parseIntOrLong(raw: String): Any? {
        val trimmed = raw.trim()
        return try {
            trimmed.toInt()
        } catch (_: NumberFormatException) {
            trimmed.toLong() // may throw NumberFormatException → caller skips
        }
    }
}
