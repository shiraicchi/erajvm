package erajvm.config

/** The kind of value a config key holds, mirroring Emuera's ConfigItem<T> types. */
enum class ConfigType {
    BOOL, INT, STR, PATH, ENUM
}
