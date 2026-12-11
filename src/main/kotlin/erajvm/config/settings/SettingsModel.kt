package erajvm.config.settings

import erajvm.config.*

/**
 * Input widget type for a settings field, mirroring the control types used in
 * Emuera's `ConfigDialog` (check box, numeric up-down, text box, color box,
 * combo box).
 */
enum class SettingsInputType {
    CHECKBOX,   // BOOL → check box
    NUMBER,     // INT   → numeric up-down (with min/max/step)
    TEXT,       // STR/PATH → free text box
    COLOR,      // INT   → color box
    ENUM,       // ENUM  → combo box from `options`
}

/** Result of validating a field value. */
data class ValidationResult(
    val valid: Boolean,
    val message: String? = null,
)

/** Validates a value for a single config key. Returns `valid=true` when acceptable. */
typealias SettingsValidator = (key: ConfigKey, value: Any?) -> ValidationResult

/**
 * A single editable field in the settings model.
 *
 * `inputType` determines the widget; `min`/`max`/`step` apply to NUMBER;
 * `options` apply to ENUM; `tooltip` is the help text; `validator` is an
 * optional custom check (defaults to a type-appropriate built-in).
 */
data class SettingsField(
    val key: ConfigKey,
    val label: String,
    val inputType: SettingsInputType,
    val min: Long? = null,
    val max: Long? = null,
    val step: Long = 1,
    val options: List<String> = emptyList(),
    val tooltip: String? = null,
    val validator: SettingsValidator? = null,
) {

    /** Runs the field's validator (built-in or custom) against `value`. */
    fun validate(value: Any?): ValidationResult =
        validator?.invoke(key, value) ?: defaultValidator(key, inputType, min, max, options)
            .invoke(key, value)

    private fun defaultValidator(
        key: ConfigKey,
        type: SettingsInputType,
        min: Long?, max: Long?, options: List<String>,
    ): SettingsValidator = { _, value ->
        when (type) {
            SettingsInputType.NUMBER -> {
                val num = (value as? Number) ?: value?.toString()?.toLongOrNull()
                if (num == null) ValidationResult(false, "expected a number for ${key.name}")
                else {
                    val n = num.toLong()
                    if (min != null && n < min) ValidationResult(false, "below minimum $min for ${key.name}")
                    else if (max != null && n > max) ValidationResult(false, "above maximum $max for ${key.name}")
                    else ValidationResult(true)
                }
            }
            SettingsInputType.ENUM -> {
                if (value !in options) ValidationResult(false, "not one of $options for ${key.name}")
                else ValidationResult(true)
            }
            else -> ValidationResult(true)
        }
    }
}

/** A group of related fields within a settings tab. */
data class SettingsGroup(
    val id: String,
    val label: String,
    val fields: List<SettingsField>,
)

/** A tab in the settings dialog, mirroring one of Emuera's `ConfigDialog` pages. */
data class SettingsTab(
    val id: String,
    val label: String,
    val groups: List<SettingsGroup>,
)

/**
 * The complete settings model: the hardcoded tab/group/field structure matching
 * Emuera's `ConfigDialog`, wired to `ConfigKeyRegistry` so every field resolves
 * to a registered config key.
 *
 * Tabs (8, matching Emuera's ConfigDialog):
 *   Environment, Display, Window, Font, System, System2, Compatibility, Debug.
 */
object SettingsModel {

    // ------------------------------------------------------------------
    // Hardcoded tab/group/field structure matching Emuera's ConfigDialog.
    // ------------------------------------------------------------------

    private val BUILD_TABS: List<SettingsTab> = listOf(

        // 1. Environment ------------------------------------------------------
        SettingsTab(
            id = "environment",
            label = "Environment",
            groups = listOf(
                SettingsGroup(
                    id = "environment-behavior",
                    label = "Behavior",
                    fields = listOf(
                        field(ConfigKey.UseMouse, "Use mouse", SettingsInputType.CHECKBOX),
                        field(ConfigKey.UseMenu, "Show menu", SettingsInputType.CHECKBOX),
                        field(ConfigKey.UseDebugCommand, "Allow debug commands", SettingsInputType.CHECKBOX),
                        field(ConfigKey.AllowMultipleInstances, "Allow multiple instances", SettingsInputType.CHECKBOX),
                        field(ConfigKey.AutoSave, "Make autosaves", SettingsInputType.CHECKBOX),
                        field(ConfigKey.UseSaveFolder, "Use sav folder", SettingsInputType.CHECKBOX),
                        field(ConfigKey.EnglishConfigOutput, "Output English items in the config file", SettingsInputType.CHECKBOX),
                    )
                ),
                SettingsGroup(
                    id = "environment-limits",
                    label = "Limits",
                    fields = listOf(
                        field(ConfigKey.MaxLog, "Max history log lines", SettingsInputType.NUMBER, min = 1L, max = 100000L, step = 1L),
                        field(ConfigKey.InfiniteLoopAlertTime, "Milliseconds for infinite loop warning", SettingsInputType.NUMBER, min = 0L, max = 3600000L, step = 100L),
                        field(ConfigKey.SaveDataNos, "Save data count per page", SettingsInputType.NUMBER, min = 1L, max = 100L, step = 1L),
                    )
                ),
                SettingsGroup(
                    id = "environment-editor",
                    label = "Text editor",
                    fields = listOf(
                        field(ConfigKey.TextEditor, "Text editor", SettingsInputType.TEXT),
                        field(ConfigKey.EditorType, "Text editor command line setting", SettingsInputType.ENUM,
                            options = listOf("SAKURA", "TERAPAD", "EMEDITOR", "USER_SETTING")),
                        field(ConfigKey.EditorArgument, "Text editor command line arguments", SettingsInputType.TEXT),
                    )
                ),
            )
        ),

        // 2. Display ----------------------------------------------------------
        SettingsTab(
            id = "display",
            label = "Display",
            groups = listOf(
                SettingsGroup(
                    id = "display-drawing",
                    label = "Drawing",
                    fields = listOf(
                        field(ConfigKey.TextDrawingMode, "Drawing interface", SettingsInputType.ENUM,
                            options = listOf("GRAPHICS", "TEXTRENDERER", "WINAPI")),
                        field(ConfigKey.FPS, "FPS", SettingsInputType.NUMBER, min = 1L, max = 240L, step = 1L),
                        field(ConfigKey.ButtonWrap, "Button wrapping", SettingsInputType.CHECKBOX),
                    )
                ),
                SettingsGroup(
                    id = "display-printc",
                    label = "PRINTC",
                    fields = listOf(
                        field(ConfigKey.PrintCPerLine, "Items per line for PRINTC", SettingsInputType.NUMBER, min = 1L, max = 32L, step = 1L),
                        field(ConfigKey.PrintCLength, "Number of Item characters for PRINTC", SettingsInputType.NUMBER, min = 1L, max = 256L, step = 1L),
                    )
                ),
            )
        ),

        // 3. Window -----------------------------------------------------------
        SettingsTab(
            id = "window",
            label = "Window",
            groups = listOf(
                SettingsGroup(
                    id = "window-size",
                    label = "Size",
                    fields = listOf(
                        field(ConfigKey.WindowX, "Window width", SettingsInputType.NUMBER, min = 320L, max = 1920L, step = 1L),
                        field(ConfigKey.WindowY, "Window height", SettingsInputType.NUMBER, min = 240L, max = 1080L, step = 1L),
                        field(ConfigKey.SizableWindow, "Changeable window height", SettingsInputType.CHECKBOX),
                        field(ConfigKey.WindowMaximixed, "Maximize window on startup", SettingsInputType.CHECKBOX),
                    )
                ),
                SettingsGroup(
                    id = "window-position",
                    label = "Position",
                    fields = listOf(
                        field(ConfigKey.SetWindowPos, "Fixed window starting position", SettingsInputType.CHECKBOX),
                        field(ConfigKey.WindowPosX, "Window X position", SettingsInputType.NUMBER, min = 0L, max = 10000L, step = 1L),
                        field(ConfigKey.WindowPosY, "Window Y position", SettingsInputType.NUMBER, min = 0L, max = 10000L, step = 1L),
                        field(ConfigKey.ScrollHeight, "Lines per scroll", SettingsInputType.NUMBER, min = 1L, max = 100L, step = 1L),
                    )
                ),
            )
        ),

        // 4. Font -------------------------------------------------------------
        SettingsTab(
            id = "font",
            label = "Font",
            groups = listOf(
                SettingsGroup(
                    id = "font-colors",
                    label = "Colors",
                    fields = listOf(
                        field(ConfigKey.BackColor, "Background color", SettingsInputType.COLOR),
                        field(ConfigKey.ForeColor, "Text color", SettingsInputType.COLOR),
                        field(ConfigKey.FocusColor, "Highlight color", SettingsInputType.COLOR),
                        field(ConfigKey.LogColor, "History log color", SettingsInputType.COLOR),
                    )
                ),
                SettingsGroup(
                    id = "font-text",
                    label = "Text",
                    fields = listOf(
                        field(ConfigKey.FontName, "Font name", SettingsInputType.TEXT),
                        field(ConfigKey.FontSize, "Font size", SettingsInputType.NUMBER, min = 1L, max = 200L, step = 1L),
                        field(ConfigKey.LineHeight, "Line height", SettingsInputType.NUMBER, min = 1L, max = 100L, step = 1L),
                    )
                ),
            )
        ),

        // 5. System -----------------------------------------------------------
        SettingsTab(
            id = "system",
            label = "System",
            groups = listOf(
                SettingsGroup(
                    id = "system-behavior",
                    label = "Behavior",
                    fields = listOf(
                        field(ConfigKey.IgnoreCase, "Ignore case", SettingsInputType.CHECKBOX),
                        field(ConfigKey.UseRenameFile, "Use _Rename.csv file", SettingsInputType.CHECKBOX),
                        field(ConfigKey.UseReplaceFile, "Use _Replace.csv file", SettingsInputType.CHECKBOX),
                        field(ConfigKey.SearchSubdirectory, "Search subfolders", SettingsInputType.CHECKBOX),
                        field(ConfigKey.SortWithFilename, "Sort filenames", SettingsInputType.CHECKBOX),
                        field(ConfigKey.AllowFunctionOverloading, "Allow overriding system functions", SettingsInputType.CHECKBOX),
                        field(ConfigKey.WarnFunctionOverloading, "System function override warning", SettingsInputType.CHECKBOX),
                        field(ConfigKey.WarnNormalFunctionOverloading, "Duplicated functions warning", SettingsInputType.CHECKBOX),
                        field(ConfigKey.SystemAllowFullSpace, "Whitespace includes full-width space", SettingsInputType.CHECKBOX),
                    )
                ),
                SettingsGroup(
                    id = "system-language",
                    label = "Language",
                    fields = listOf(
                        field(ConfigKey.useLanguage, "Default ANSI encoding", SettingsInputType.ENUM,
                            options = listOf("JAPANESE", "KOREAN", "CHINESE_HANS", "CHINESE_HANT")),
                    )
                ),
            )
        ),

        // 6. System2 ----------------------------------------------------------
        SettingsTab(
            id = "system2",
            label = "System2",
            groups = listOf(
                SettingsGroup(
                    id = "system2-compat",
                    label = "Compatibility",
                    fields = listOf(
                        field(ConfigKey.SystemIgnoreTripleSymbol, "Do not process triple symbols inside FORM", SettingsInputType.CHECKBOX),
                        field(ConfigKey.SystemSaveInBinary, "Use the binary format for saving data", SettingsInputType.CHECKBOX),
                        field(ConfigKey.ZipSaveData, "Compress save data", SettingsInputType.CHECKBOX),
                        field(ConfigKey.SystemNoTarget, "Do not auto-complete arguments for character variables", SettingsInputType.CHECKBOX),
                    )
                ),
                SettingsGroup(
                    id = "system2-ee",
                    label = "EE",
                    fields = listOf(
                        field(ConfigKey.ForbidUpdateCheck, "Disallow UPDATECHECK", SettingsInputType.CHECKBOX),
                        field(ConfigKey.UseERD, "Use ERD", SettingsInputType.CHECKBOX),
                        field(ConfigKey.VarsizeDimConfig, "Imitate ERD to VARSIZE dimension specification", SettingsInputType.CHECKBOX),
                        field(ConfigKey.ValidExtension, "Valid extensions for LOADTEXT and SAVETEXT", SettingsInputType.TEXT),
                    )
                ),
            )
        ),

        // 7. Compatibility ----------------------------------------------------
        SettingsTab(
            id = "compatibility",
            label = "Compatibility",
            groups = listOf(
                SettingsGroup(
                    id = "compatibility-emuera",
                    label = "Emuera",
                    fields = listOf(
                        field(ConfigKey.CompatiErrorLine, "Execute error lines", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiCALLNAME, "Use NAME if CALLNAME is empty", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiRAND, "Imitate behavior for RAND", SettingsInputType.CHECKBOX),
                        field(ConfigKey.TimesNotRigorousCalculation, "Imitate behavior for TIMES", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiFunctionNoignoreCase, "Do not ignore case for functions and attributes", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiCallEvent, "Allow CALL on event functions", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiSPChara, "Allow SP characters", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiLinefeedAs1739, "Reproduce wrapping behavior like in pre ver1739", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiFuncArgOptional, "Allow arguments omission for user functions", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CompatiFuncArgAutoConvert, "Auto TOSTR conversion for user function arguments", SettingsInputType.CHECKBOX),
                    )
                ),
            )
        ),

        // 8. Debug ------------------------------------------------------------
        SettingsTab(
            id = "debug",
            label = "Debug",
            groups = listOf(
                SettingsGroup(
                    id = "debug-warnings",
                    label = "Warnings",
                    fields = listOf(
                        field(ConfigKey.WarnBackCompatibility, "Eramaker compatibility warning", SettingsInputType.CHECKBOX),
                        field(ConfigKey.DisplayReport, "Display loading report", SettingsInputType.CHECKBOX),
                        field(ConfigKey.CheckDuplicateIdentifier, "Check duplicate ERD identifier and private variablea", SettingsInputType.CHECKBOX),
                        field(ConfigKey.IgnoreUncalledFunction, "Ignore uncalled functions", SettingsInputType.CHECKBOX),
                    )
                ),
                SettingsGroup(
                    id = "debug-levels",
                    label = "Levels",
                    fields = listOf(
                        field(ConfigKey.ReduceArgumentOnLoad, "Reduce argument on load", SettingsInputType.ENUM,
                            options = listOf("NO", "ONCE", "YES")),
                        field(ConfigKey.DisplayWarningLevel, "Minimum warning level", SettingsInputType.NUMBER, min = 0L, max = 3L, step = 1L),
                        field(ConfigKey.FunctionNotFoundWarning, "Function is not found warning", SettingsInputType.ENUM,
                            options = listOf("IGNORE", "LATER", "ONCE", "DISPLAY")),
                        field(ConfigKey.FunctionNotCalledWarning, "Function not called warning", SettingsInputType.ENUM,
                            options = listOf("IGNORE", "LATER", "ONCE", "DISPLAY")),
                    )
                ),
            )
        ),

    )

    /** The 8 tabs, each with groups and fields. */
    val tabs: List<SettingsTab> = BUILD_TABS

    /** Lookup of field by config key, for the UI to bind a control to a key. */
    val fieldByKey: Map<ConfigKey, SettingsField> = keyRegistryFields()

    /** The config key exposed by `field`, or null if the key isn't in the model. */
    fun fieldFor(key: ConfigKey): SettingsField? = fieldByKey[key]

    /** Number of fields across all tabs. */
    val fieldCount: Int get() = tabs.sumOf { it.groups.sumOf { it.fields.size } }

    private fun keyRegistryFields(): Map<ConfigKey, SettingsField> =
        tabs.flatMap { it.groups.flatMap { it.fields } }.associateBy { it.key }

    /** Builds a field, deriving bounds from the key's metadata where sensible. */
    private fun field(
        key: ConfigKey,
        label: String,
        inputType: SettingsInputType,
        min: Long? = null,
        max: Long? = null,
        step: Long = 1,
        options: List<String> = emptyList(),
        tooltip: String? = null,
    ): SettingsField {
        val meta = ConfigKeyRegistry.byKey(key)
            ?: throw IllegalArgumentException("Unknown config key in settings model: $key")
        // Use metadata bounds when the caller didn't override them.
        val resolvedMin = if (min == null) meta.min else min
        val resolvedMax = if (max == null) meta.max else max
        return SettingsField(key, label, inputType, resolvedMin, resolvedMax, step, options, tooltip)
    }
}
