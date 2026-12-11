package erajvm.config.settings

import erajvm.config.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 10, unit = SECONDS, threadMode = SEPARATE_THREAD)
class SettingsModelTest {

    @Test
    fun modelHasEightTabs() {
        assertEquals(8, SettingsModel.tabs.size)
        assertEquals(listOf(
            "environment", "display", "window", "font",
            "system", "system2", "compatibility", "debug",
        ), SettingsModel.tabs.map { it.id })
    }

    @Test
    fun everyTabHasLabelAndGroups() {
        for (tab in SettingsModel.tabs) {
            assertTrue(tab.label.isNotBlank(), "tab ${tab.id} missing label")
            assertTrue(tab.groups.isNotEmpty(), "tab ${tab.id} missing groups")
            for (group in tab.groups) {
                assertTrue(group.label.isNotBlank(), "group ${group.id} missing label")
                assertTrue(group.fields.isNotEmpty(), "group ${group.id} missing fields")
            }
        }
    }

    @Test
    fun everyFieldResolvesToRegisteredKey() {
        for (field in SettingsModel.tabs.flatMap { it.groups.flatMap { it.fields } }) {
            assertNotNull(ConfigKeyRegistry.byKey(field.key),
                "field ${field.label} uses unknown key ${field.key}")
        }
    }

    @Test
    fun noDuplicateKeysAcrossModel() {
        val keys = SettingsModel.tabs.flatMap { it.groups.flatMap { it.fields.map { it.key } } }
        assertEquals(keys.size, keys.toSet().size, "duplicate keys in settings model")
    }

    @Test
    fun fieldByKeyLookupWorks() {
        val windowX = SettingsModel.fieldFor(ConfigKey.WindowX)
        assertNotNull(windowX)
        assertEquals("Window width", windowX.label)
        assertEquals(SettingsInputType.NUMBER, windowX.inputType)

        val autoSave = SettingsModel.fieldFor(ConfigKey.AutoSave)
        assertNotNull(autoSave)
        assertEquals(SettingsInputType.CHECKBOX, autoSave.inputType)

        val textDrawing = SettingsModel.fieldFor(ConfigKey.TextDrawingMode)
        assertNotNull(textDrawing)
        assertEquals(listOf("GRAPHICS", "TEXTRENDERER", "WINAPI"), textDrawing.options)

        assertEquals(0, SettingsModel.fieldByKey.keys.filter { it !in ConfigKeyRegistry.all.map { it.code } }.size)
    }

    @Test
    fun fieldCountMatchesSumOfTabs() {
        val expected = SettingsModel.tabs.sumOf { t ->
            t.groups.sumOf { g -> g.fields.size }
        }
        assertEquals(expected, SettingsModel.fieldCount)
    }

    @Test
    fun environmentTabHasExpectedFields() {
        val env = SettingsModel.tabs.find { it.id == "environment" }!!
        val keys = env.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.UseMouse in keys)
        assertTrue(ConfigKey.AutoSave in keys)
        assertTrue(ConfigKey.MaxLog in keys)
        assertTrue(ConfigKey.TextEditor in keys)
        assertTrue(ConfigKey.EditorType in keys)
    }

    @Test
    fun displayTabHasExpectedFields() {
        val disp = SettingsModel.tabs.find { it.id == "display" }!!
        val keys = disp.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.TextDrawingMode in keys)
        assertTrue(ConfigKey.FPS in keys)
        assertTrue(ConfigKey.PrintCPerLine in keys)
        assertTrue(ConfigKey.PrintCLength in keys)
        assertTrue(ConfigKey.ButtonWrap in keys)
    }

    @Test
    fun windowTabHasExpectedFields() {
        val win = SettingsModel.tabs.find { it.id == "window" }!!
        val keys = win.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.WindowX in keys)
        assertTrue(ConfigKey.WindowY in keys)
        assertTrue(ConfigKey.SizableWindow in keys)
        assertTrue(ConfigKey.WindowPosX in keys)
        assertTrue(ConfigKey.WindowPosY in keys)
        assertTrue(ConfigKey.ScrollHeight in keys)
    }

    @Test
    fun fontTabHasExpectedFields() {
        val font = SettingsModel.tabs.find { it.id == "font" }!!
        val keys = font.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.BackColor in keys)
        assertTrue(ConfigKey.ForeColor in keys)
        assertTrue(ConfigKey.FocusColor in keys)
        assertTrue(ConfigKey.LogColor in keys)
        assertTrue(ConfigKey.FontName in keys)
        assertTrue(ConfigKey.FontSize in keys)
        assertTrue(ConfigKey.LineHeight in keys)
    }

    @Test
    fun systemTabHasExpectedFields() {
        val sys = SettingsModel.tabs.find { it.id == "system" }!!
        val keys = sys.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.IgnoreCase in keys)
        assertTrue(ConfigKey.UseRenameFile in keys)
        assertTrue(ConfigKey.UseReplaceFile in keys)
        assertTrue(ConfigKey.SearchSubdirectory in keys)
        assertTrue(ConfigKey.SortWithFilename in keys)
        assertTrue(ConfigKey.AllowFunctionOverloading in keys)
        assertTrue(ConfigKey.useLanguage in keys)
    }

    @Test
    fun system2TabHasExpectedFields() {
        val sys2 = SettingsModel.tabs.find { it.id == "system2" }!!
        val keys = sys2.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.SystemIgnoreTripleSymbol in keys)
        assertTrue(ConfigKey.SystemSaveInBinary in keys)
        assertTrue(ConfigKey.ZipSaveData in keys)
        assertTrue(ConfigKey.SystemNoTarget in keys)
        assertTrue(ConfigKey.ForbidUpdateCheck in keys)
        assertTrue(ConfigKey.UseERD in keys)
        assertTrue(ConfigKey.VarsizeDimConfig in keys)
        assertTrue(ConfigKey.ValidExtension in keys)
    }

    @Test
    fun compatibilityTabHasExpectedFields() {
        val comp = SettingsModel.tabs.find { it.id == "compatibility" }!!
        val keys = comp.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.CompatiErrorLine in keys)
        assertTrue(ConfigKey.CompatiCALLNAME in keys)
        assertTrue(ConfigKey.CompatiRAND in keys)
        assertTrue(ConfigKey.TimesNotRigorousCalculation in keys)
        assertTrue(ConfigKey.CompatiFunctionNoignoreCase in keys)
        assertTrue(ConfigKey.CompatiCallEvent in keys)
        assertTrue(ConfigKey.CompatiSPChara in keys)
        assertTrue(ConfigKey.CompatiLinefeedAs1739 in keys)
        assertTrue(ConfigKey.CompatiFuncArgOptional in keys)
        assertTrue(ConfigKey.CompatiFuncArgAutoConvert in keys)
    }

    @Test
    fun debugTabHasExpectedFields() {
        val dbg = SettingsModel.tabs.find { it.id == "debug" }!!
        val keys = dbg.groups.flatMap { it.fields.map { it.key } }.toSet()
        assertTrue(ConfigKey.WarnBackCompatibility in keys)
        assertTrue(ConfigKey.DisplayReport in keys)
        assertTrue(ConfigKey.CheckDuplicateIdentifier in keys)
        assertTrue(ConfigKey.IgnoreUncalledFunction in keys)
        assertTrue(ConfigKey.ReduceArgumentOnLoad in keys)
        assertTrue(ConfigKey.DisplayWarningLevel in keys)
        assertTrue(ConfigKey.FunctionNotFoundWarning in keys)
        assertTrue(ConfigKey.FunctionNotCalledWarning in keys)
    }

    @Test
    fun numberFieldsDeriveBoundsFromMetadata() {
        // WindowX metadata: min 320, max 1920
        val wx = SettingsModel.fieldFor(ConfigKey.WindowX)!!
        assertEquals(320L, wx.min)
        assertEquals(1920L, wx.max)

        // FontSize metadata: min 1, max 200
        val fs = SettingsModel.fieldFor(ConfigKey.FontSize)!!
        assertEquals(1L, fs.min)
        assertEquals(200L, fs.max)

        // FPS metadata: min 1, max 240
        val fps = SettingsModel.fieldFor(ConfigKey.FPS)!!
        assertEquals(1L, fps.min)
        assertEquals(240L, fps.max)
    }

    @Test
    fun enumFieldsCarryOptions() {
        val td = SettingsModel.fieldFor(ConfigKey.TextDrawingMode)!!
        assertEquals(listOf("GRAPHICS", "TEXTRENDERER", "WINAPI"), td.options)

        val lang = SettingsModel.fieldFor(ConfigKey.useLanguage)!!
        assertEquals(listOf("JAPANESE", "KOREAN", "CHINESE_HANS", "CHINESE_HANT"), lang.options)

        val ra = SettingsModel.fieldFor(ConfigKey.ReduceArgumentOnLoad)!!
        assertEquals(listOf("NO", "ONCE", "YES"), ra.options)
    }

    @Test
    fun validationAcceptsValidValues() {
        val wx = SettingsModel.fieldFor(ConfigKey.WindowX)!!
        assertTrue(wx.validate(760).valid)
        assertTrue(wx.validate(320).valid)
        assertTrue(wx.validate(1920).valid)
    }

    @Test
    fun validationRejectsOutOfRangeNumbers() {
        val wx = SettingsModel.fieldFor(ConfigKey.WindowX)!!
        assertFalse(wx.validate(100).valid)
        assertFalse(wx.validate(5000).valid)
        assertFalse(wx.validate("notanumber").valid)
    }

    @Test
    fun validationRejectsUnknownEnum() {
        val td = SettingsModel.fieldFor(ConfigKey.TextDrawingMode)!!
        assertTrue(td.validate("GRAPHICS").valid)
        assertFalse(td.validate("NOTANENUM").valid)
    }

    @Test
    fun checkboxAndTextAlwaysValid() {
        val asv = SettingsModel.fieldFor(ConfigKey.AutoSave)!!
        assertTrue(asv.validate(true).valid)
        assertTrue(asv.validate(false).valid)

        val fn = SettingsModel.fieldFor(ConfigKey.FontName)!!
        assertTrue(fn.validate("ＭＳ ゴシック").valid)
        assertTrue(fn.validate("anything").valid)
    }
}
