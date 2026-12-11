package erajvm.config

/**
 * Parses Emuera-style config file content into a flat `Map<String, String>`.
 *
 * Format (mirrors Emuera's `ConfigData.loadConfig` in Config.cs):
 * - Each non-empty, non-comment line is `Key:Value`
 * - `;` starts a full-line comment
 * - Empty lines are skipped
 * - `[Section]` headers are recognized but not stored
 * - A trailing `\` continues the value on the next content line
 *
 * Keys are preserved as written; callers perform case-insensitive lookup
 * against the registry (as Emuera does via `ToUpper()`).
 *
 * Splitting on the *first* `:` only means values may themselves contain `:`
 * (e.g. `TextEditor:C:\path\to\editor.exe`), matching Emuera's special-case
 * handling for that key without needing per-key logic here.
 */
object ConfigFileParser {

    fun parse(content: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        var pendingKey: String? = null
        var pendingBuilder: StringBuilder? = null

        for (rawLine in content.lines()) {
            val line = rawLine
            val isContentLine = line.isNotBlank() && line.first() != ';' && line.first() != '['

            if (pendingKey != null) {
                if (isContentLine) {
                    pendingBuilder!!.append(line)
                    val value = pendingBuilder.toString()
                    if (value.endsWith("\\")) {
                        pendingBuilder.setLength(value.length - 1)
                    } else {
                        result[pendingKey] = value
                        pendingKey = null
                        pendingBuilder = null
                    }
                    continue
                } else {
                    // Continuation broken by a blank/comment/section line.
                    result[pendingKey] = pendingBuilder!!.toString()
                    pendingKey = null
                    pendingBuilder = null
                }
            }

            if (!isContentLine) continue

            val colonIndex = line.indexOf(':')
            if (colonIndex < 0) continue

            val key = line.substring(0, colonIndex).trim()
            var value = line.substring(colonIndex + 1)

            if (value.endsWith("\\")) {
                pendingKey = key
                pendingBuilder = StringBuilder(value.substring(0, value.length - 1))
            } else {
                result[key] = value
            }
        }

        // Store any dangling continuation at end of content.
        if (pendingKey != null) {
            result[pendingKey] = pendingBuilder!!.toString()
        }

        return result
    }
}
