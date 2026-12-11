package erajvm.config

/**
 * Metadata for a single Emuera config key (task 2.2), mirroring
 * `ConfigData.cs`'s `ConfigItem<T>` defaults plus the key's name/type/validation.
 *
 * `default` is Emuera's built-in default (a Boolean, Int, Long, String or list).
 * `min`/`max` are inclusive bounds for INT-typed keys where a natural bound exists;
 * otherwise null. `enumValues` holds the allowed value names for ENUM-typed keys.
 */
data class ConfigKeyMetadata(
    val code: ConfigKey,
    val nameJa: String,
    val nameEn: String,
    val type: ConfigType,
    val default: Any?,
    val min: Long?,
    val max: Long?,
    val enumValues: List<String>?,
    val category: String
)
