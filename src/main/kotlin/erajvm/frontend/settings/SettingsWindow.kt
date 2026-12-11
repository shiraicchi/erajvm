package erajvm.frontend.settings

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.*
import com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox.SelectBoxStyle
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import erajvm.config.*
import erajvm.config.settings.SettingsField
import erajvm.config.settings.SettingsGroup
import erajvm.config.settings.SettingsInputType
import erajvm.config.settings.SettingsModel
import erajvm.config.settings.SettingsTab
import java.io.File

/**
 * A trivial [Drawable] that renders nothing. Suitable for headless testing;
 * widgets are functional (they respond to input) but invisible until themed
 * assets are provided.
 */
private class SolidColorDrawable(private val color: Color) : Drawable {
    override fun draw(batch: Batch, x: Float, y: Float, width: Float, height: Float) {}
    override fun getLeftWidth(): Float = 0f
    override fun setLeftWidth(leftWidth: Float) {}
    override fun getRightWidth(): Float = 0f
    override fun setRightWidth(rightWidth: Float) {}
    override fun getTopHeight(): Float = 0f
    override fun setTopHeight(topHeight: Float) {}
    override fun getBottomHeight(): Float = 0f
    override fun setBottomHeight(bottomHeight: Float) {}
    override fun getMinWidth(): Float = 0f
    override fun setMinWidth(minWidth: Float) {}
    override fun getMinHeight(): Float = 0f
    override fun setMinHeight(minHeight: Float) {}
}

/**
 * Builds a [Skin] with the styles needed by [SettingsWindow], using only
 * programmatic `SolidColorDrawable`s and a shared [BitmapFont] so no external
 * texture atlas or image assets are required.
 */
object SettingsSkin {

    private fun drawable(c: Color) = SolidColorDrawable(c)

    /** Creates a skin with Window, Label, TextButton, CheckBox, SelectBox, TextField and Slider styles. */
    fun create(font: BitmapFont): Skin {
        val skin = Skin()

        val white = drawable(Color.WHITE)
        val gray = drawable(Color.GRAY)
        val darkGray = drawable(Color.DARK_GRAY)
        val lightGray = drawable(Color.LIGHT_GRAY)
        val black = drawable(Color.BLACK)

        // Window.
        val windowStyle = Window.WindowStyle()
        windowStyle.background = darkGray
        windowStyle.titleFont = font
        windowStyle.titleFontColor = Color.WHITE
        skin.add("default", windowStyle)

        // Label.
        val labelStyle = Label.LabelStyle()
        labelStyle.font = font
        labelStyle.fontColor = Color.WHITE
        skin.add("default", labelStyle)

        // Text button.
        val buttonStyle = TextButton.TextButtonStyle()
        buttonStyle.up = lightGray
        buttonStyle.down = gray
        buttonStyle.font = font
        buttonStyle.fontColor = Color.BLACK
        skin.add("default", buttonStyle)

        // Check box.
        val checkBoxStyle = CheckBox.CheckBoxStyle()
        checkBoxStyle.checkboxOn = white
        checkBoxStyle.checkboxOff = white
        checkBoxStyle.font = font
        checkBoxStyle.fontColor = Color.WHITE
        skin.add("default", checkBoxStyle)

        // Select box (needs a list style for its drop-down).
        val listStyle = ListStyle()
        listStyle.font = font
        listStyle.fontColorSelected = Color.BLACK
        listStyle.fontColorUnselected = Color.GRAY
        listStyle.selection = gray
        val selectBoxStyle = SelectBoxStyle()
        selectBoxStyle.background = white
        selectBoxStyle.font = font
        selectBoxStyle.fontColor = Color.BLACK
        selectBoxStyle.listStyle = listStyle
        skin.add("default", selectBoxStyle)

        // Text field.
        val textFieldStyle = TextField.TextFieldStyle()
        textFieldStyle.background = white
        textFieldStyle.cursor = black
        textFieldStyle.selection = lightGray
        textFieldStyle.font = font
        textFieldStyle.fontColor = Color.BLACK
        skin.add("default", textFieldStyle)

        // Slider.
        val sliderStyle = Slider.SliderStyle()
        sliderStyle.background = white
        sliderStyle.knob = gray
        skin.add("default", sliderStyle)

        return skin
    }

    /** Generates a [BitmapFont] from a TTF file at the given size. */
    fun loadFont(ttfFile: String, size: Int = 14): BitmapFont {
        val generator = FreeTypeFontGenerator(FileHandle(java.io.File(ttfFile)))
        val param = FreeTypeFontGenerator.FreeTypeFontParameter().apply {
            this.size = size
        }
        return generator.generateFont(param).also { generator.dispose() }
    }
}

/**
 * The value captured from a single settings field while the dialog is open.
 */
private data class FieldBinding(
    val key: ConfigKey,
    val inputType: SettingsInputType,
    /** The widget that displays and edits the value. */
    val widget: Actor,
    /** Reads the current widget value into an `Any?`. */
    val read: () -> Any?,
    /** Writes a value into the widget. */
    val write: (Any?) -> Unit,
)

/**
 * EraJVM's settings dialog: a libGDX Scene2D [Window] that builds tabs, groups
 * and fields from [`SettingsModel`] and wires each field to [`Config`] via
 * [`Config.set`].
 *
 * Window geometry (position/size) is read from the `WindowX`, `WindowY`,
 * `WindowPosX` and `WindowPosY` config keys on open and written back on
 * Apply/OK.
 *
 * Mirrors Emuera's `ConfigDialog` (references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs).
 */
class SettingsWindow(
    private val config: Config,
    private val font: BitmapFont,
    skin: Skin,
    private val onClose: (() -> Unit)? = null,
) : Window("Settings", skin) {

    private val original = config.snapshot()
    private val pending = mutableMapOf<ConfigKey, Any?>()
    private val bindings = mutableMapOf<ConfigKey, FieldBinding>()

    /** Tab buttons, keyed by tab id. */
    private val tabButtons = mutableMapOf<String, TextButton>()

    private val contentContainer = Table()
    private val buttonBar = Table()

    private var currentTabId: String? = null
    /** Guards against `setChecked` firing `ChangeListener.changed` while we are already switching tabs. */
    private var uiUpdating = false

    init {
        defaults().space(4f)
        pad(10f)

        // Build tab bar.
        val tabBar = Table()
        for (tab in SettingsModel.tabs) {
            val btn = TextButton(tab.label, skin)
            btn.addListener(object : ChangeListener() {
                override fun changed(event: ChangeListener.ChangeEvent, actor: Actor) {
                    if (uiUpdating) return
                    showTab(tab.id)
                }
            })
            tabBar.add(btn).padRight(8f)
            tabButtons[tab.id] = btn
        }
        add(tabBar).expandX().fillX().padBottom(10f).row()

        // Content area.
        add(contentContainer).expand().fill().padBottom(10f).row()

        // Button bar.
        buildButtonBar()
        add(buttonBar).expandX().fillX()

        pack()

        // Read geometry from config.
        setPosition(
            config.getInt(ConfigKey.WindowPosX).coerceAtLeast(0).toFloat(),
            config.getInt(ConfigKey.WindowPosY).coerceAtLeast(0).toFloat(),
        )

        // Show the first tab.
        showTab(SettingsModel.tabs.first().id)
    }

    /** Shows the tab with the given id, rebuilding the content area. */
    private fun showTab(tabId: String) {
        currentTabId = tabId
        // Update tab button states (programmatically; guard against reentrant ChangeEvents).
        uiUpdating = true
        for ((id, btn) in tabButtons) {
            btn.isChecked = (id == tabId)
        }
        uiUpdating = false
        // Swap content.
        contentContainer.clearChildren()
        val tab = SettingsModel.tabs.find { it.id == tabId } ?: return
        val content = buildTabContent(tab)
        contentContainer.add(content).expand().fill()
        contentContainer.row()
        pack()
    }

    /** Builds the UI for a single tab: one group per row, fields within. */
    private fun buildTabContent(tab: SettingsTab): Table {
        val table = Table()
        table.defaults().space(4f)
        for (group in tab.groups) {
            // Group header.
            table.add(Label(group.label, skin)).expandX().fillX().colspan(2).row()
            table.defaults().space(2f)
            for (field in group.fields) {
                table.add(Label(field.label, skin)).left()
                val binding = buildFieldBinding(field)
                table.add(binding.widget).width(200f).expandX().fillX()
                bindings[field.key] = binding
                // Initialize widget from config.
                binding.write(config.merged[field.key])
                table.row()
            }
            table.defaults().space(4f)
        }
        return table
    }

    /** Creates the widget for a single field and returns a [FieldBinding]. */
    private fun buildFieldBinding(field: SettingsField): FieldBinding {
        val current = config.merged[field.key]
        return when (field.inputType) {
            SettingsInputType.CHECKBOX -> {
                val checked = (current as? Boolean) ?: false
                val checkBox = CheckBox("", skin)
                checkBox.isChecked = checked
                checkBox.addListener(object : ChangeListener() {
                    override fun changed(event: ChangeListener.ChangeEvent, actor: Actor) {
                        pending[field.key] = checkBox.isChecked
                    }
                })
                FieldBinding(field.key, field.inputType, checkBox,
                    { checkBox.isChecked },
                    { v -> checkBox.isChecked = (v as? Boolean) ?: false })
            }
            SettingsInputType.NUMBER -> {
                val min = (field.min ?: 0L).toFloat()
                val max = (field.max ?: 100L).toFloat()
                val step = field.step.toFloat()
                val sliderStyle = Slider.SliderStyle()
                sliderStyle.background = SolidColorDrawable(Color.WHITE)
                sliderStyle.knob = SolidColorDrawable(Color.GRAY)
                val slider = Slider(min, max, step, false, sliderStyle)
                val value = (current as? Number)?.toFloat() ?: min
                slider.setValue(value)
                slider.addListener(object : ChangeListener() {
                    override fun changed(event: ChangeListener.ChangeEvent, actor: Actor) {
                        pending[field.key] = slider.value.toLong()
                    }
                })
                FieldBinding(field.key, field.inputType, slider,
                    { slider.value.toLong() },
                    { v -> slider.setValue(((v as? Number)?.toFloat() ?: min)) })
            }
            SettingsInputType.TEXT -> {
                val textField = TextField(current as? String ?: "", skin)
                textField.addListener(object : ChangeListener() {
                    override fun changed(event: ChangeListener.ChangeEvent, actor: Actor) {
                        pending[field.key] = textField.text
                    }
                })
                FieldBinding(field.key, field.inputType, textField,
                    { textField.text },
                    { v -> textField.setText(v as? String ?: "") })
            }
            SettingsInputType.COLOR -> {
                val textField = TextField(colorToHex(current as? Int ?: 0), skin)
                textField.addListener(object : ChangeListener() {
                    override fun changed(event: ChangeListener.ChangeEvent, actor: Actor) {
                        pending[field.key] = parseColor(textField.text)
                    }
                })
                FieldBinding(field.key, field.inputType, textField,
                    { parseColor(textField.text) },
                    { v -> textField.setText(colorToHex(((v as? Number)?.toInt() ?: 0))) })
            }
            SettingsInputType.ENUM -> {
                val items = field.options.toTypedArray()
                val listStyle = ListStyle()
                listStyle.font = font
                listStyle.fontColorSelected = Color.BLACK
                listStyle.fontColorUnselected = Color.GRAY
                listStyle.selection = SolidColorDrawable(Color.GRAY)
                val selectBoxStyle = SelectBoxStyle()
                selectBoxStyle.background = SolidColorDrawable(Color.WHITE)
                selectBoxStyle.font = font
                selectBoxStyle.fontColor = Color.BLACK
                selectBoxStyle.listStyle = listStyle
                val scrollStyle = ScrollPane.ScrollPaneStyle()
                scrollStyle.background = SolidColorDrawable(Color.WHITE)
                scrollStyle.vScroll = SolidColorDrawable(Color.GRAY)
                selectBoxStyle.scrollStyle = scrollStyle
                val selectBox = SelectBox<String>(selectBoxStyle)
                selectBox.setItems(*items)
                val currentStr = current as? String ?: field.options.firstOrNull() ?: ""
                selectBox.setSelected(currentStr)
                selectBox.addListener(object : ChangeListener() {
                    override fun changed(event: ChangeListener.ChangeEvent, actor: Actor) {
                        pending[field.key] = selectBox.selected
                    }
                })
                FieldBinding(field.key, field.inputType, selectBox,
                    { selectBox.selected },
                    { v -> selectBox.setSelected(v as? String ?: field.options.firstOrNull() ?: "") })
            }
        }
    }

    /** Builds the OK / Apply / Cancel / Reset button bar. */
    private fun buildButtonBar() {
        buttonBar.defaults().space(8f)

        val ok = TextButton("OK", skin)
        ok.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                apply()
                saveGeometry()
                onClose?.invoke()
                setVisible(false)
            }
        })
        buttonBar.add(ok)

        val apply = TextButton("Apply", skin)
        apply.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                apply()
                saveGeometry()
            }
        })
        buttonBar.add(apply)

        val cancel = TextButton("Cancel", skin)
        cancel.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                cancel()
                onClose?.invoke()
                setVisible(false)
            }
        })
        buttonBar.add(cancel)

        val resetBtn = TextButton("Reset", skin)
        resetBtn.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                reset()
            }
        })
        buttonBar.add(resetBtn)
    }

    /** Applies all pending changes to config. */
    fun apply() {
        for ((key, value) in pending) {
            config.set(key, value)
        }
        pending.clear()
    }

    /** Discards pending changes and restores widgets to their original values. */
    fun cancel() {
        pending.clear()
        for ((key, binding) in bindings) {
            binding.write(original[key])
        }
    }

    /** Resets all fields to their registry defaults. */
    fun resetFields() {
        // Reset every field in the model (all tabs) to its registry default, persisting to config.
        // `config.set` only accepts single values; some STR-typed keys hold list defaults, which we skip here.
        for (field in SettingsModel.fieldByKey.values) {
            val meta = ConfigKeyRegistry.byKey(field.key) ?: continue
            val default = meta.default
            val settable = when (meta.type) {
                ConfigType.BOOL -> default is Boolean
                ConfigType.INT -> default is Number
                ConfigType.STR, ConfigType.PATH -> default is String
                ConfigType.ENUM -> default is String
            }
            if (settable) config.set(field.key, default)
        }
        // Restore the widgets that are currently visible.
        for ((key, binding) in bindings) {
            val meta = ConfigKeyRegistry.byKey(key) ?: continue
            binding.write(meta.default)
        }
        pending.clear()
    }

    /** Persists the window's current position and size to config. */
    fun saveGeometry() {
        config.set(ConfigKey.WindowX, getWidth().toInt())
        config.set(ConfigKey.WindowY, getHeight().toInt())
        config.set(ConfigKey.WindowPosX, getX().toInt())
        config.set(ConfigKey.WindowPosY, getY().toInt())
    }

    private fun colorToHex(color: Int): String = "%06X".format(color)
    private fun parseColor(hex: String): Int = try {
        Integer.parseInt(hex, 16)
    } catch (_: NumberFormatException) {
        0
    }
}
