# Tasks

## 1. Project Setup & libGDX

- [ ] 1.1 Create `erajvm.frontend` package; add libGDX deps (gdx, gdx-freetype, gdx-platform, gdx-box2d); verify Gradle builds — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs
- [ ] 1.2 Implement `EraJvmApplication extends ApplicationAdapter` with basic lifecycle — file: references/emuera-em/Emuera/Program.cs
- [ ] 1.3 Configure window: title "EraJVM", size from config, resizable, icon — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs (WINDOW_WIDTH/WINDOW_HEIGHT)

## 2. libGDX Integration (frontend/libgdx-integration)

- [ ] 2.1 Implement `FontManager`: FreeTypeFontGenerator cache by (file, size, style); `getFont()` returns BitmapFont — file: references/emuera-em/Emuera/UI/FontFactory.cs
- [ ] 2.2 Implement `RenderContext`: SpriteBatch, font cache, dirty tracking — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs
- [ ] 2.3 Implement `InputProcessor` delegation to `InputManager` — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 2.4 Implement `resize()`: update console width, relayout settings window — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs
- [ ] 2.5 Implement `dispose()`: dispose all fonts, textures, batch, stage — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs
- [ ] 2.6 Write integration test: window opens, renders "Hello", closes cleanly — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs

## 3. Console Model (frontend/console-model)

- [ ] 3.1 Define `Segment` sealed hierarchy: `Text`, `Image`, `Button`, `Shape`, `Input` — file: references/emuera-em/Emuera/UI/Game/PrintStringBuffer.cs
- [ ] 3.2 Define `ConsoleLine`: `segments`, `lineHeight`, `alignment`, `dirty` — file: references/emuera-em/Emuera/UI/Game/ConsoleDisplayLine.cs
- [ ] 3.3 Implement `ConsoleBuffer`: `ArrayDeque<ConsoleLine>`, `maxLines`, `append(line)`, `clear()`, `scroll(delta)`, `markDirty(index)` — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs
- [ ] 3.4 Implement `ButtonManager`: `addButton(label, target) -> id`, `clearSinceLastInput()`, `hitTest(x,y) -> id?` — file: references/emuera-em/Emuera/UI/Game/ButtonStringCreator.cs
- [ ] 3.5 Implement `TextWrapper`: `wrap(text, width, font) -> List<String>` with half/full-width (1/2) mapping — file: references/emuera-em/Emuera/UI/Game/StringMeasure.cs
- [ ] 3.6 Implement two-column button layout per Emuera rules — file: references/emuera-em/Emuera/UI/Game/ButtonStringCreator.cs
- [ ] 3.7 Write console model tests: append, wrap, buttons, scroll, dirty tracking — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs

## 4. HTML_PRINT (frontend/html-print)

- [ ] 4.1 Define `HtmlNode` tree: `tag`, `attributes`, `children`, `text` — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs
- [ ] 4.2 Implement `HtmlParser.parse(html: String): HtmlNode` (recursive descent) — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs
- [ ] 4.3 Implement `HtmlRenderer.visit(node, ConsoleBuffer)` with tag handler registry — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs
- [ ] 4.4 Implement core tag handlers: DIV, SPAN, IMG, TABLE/TR/TD, HR, BR, FONT, B/I/U/S, RUBY/RT/RP, A, INPUT/BUTTON/SELECT/TEXTAREA — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs
- [ ] 4.5 Implement attribute parsing: color (#RRGGBB/named), size, width/height/%, align, colspan/rowspan — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs
- [ ] 4.6 Write HTML parser/renderer tests; verify against Emuera HTML_PRINT test cases — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs

## 5. Input Handler (frontend/input-handler)

- [ ] 5.1 Define `InputRequest` sealed hierarchy: `Line`, `Timed`, `OneKey`, `Menu`, `Number` — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.2 Implement `InputManager`: `currentRequest`, `submit(result)`, `cancel()`, `tick(delta)` — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.3 Implement `LineInputRequest`: shows prompt, collects chars until Enter, history (up/down) — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.4 Implement `TimedInputRequest`: timer, cancels on any key, returns empty on timeout — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.5 Implement `OneKeyInputRequest`: returns first key code — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.6 Implement `MenuInputRequest`: uses ButtonManager; returns clicked button index — file: references/emuera-em/Emuera/UI/Game/ButtonStringCreator.cs
- [ ] 5.7 Implement `NumberInputRequest`: numeric only, range validation — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.8 Implement key/mouse event translation in InputProcessor — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 5.9 Write input handler tests for each request type — file: references/emuera-em/Emuera/Runtime/InputRequest.cs

## 6. Settings Window (frontend/settings-window)

- [ ] 6.1 Create Scene2d `Skin` (or use default) for widgets — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [ ] 6.2 Implement `SettingsWindow extends Window`: builds tabs/groups/fields from `SettingsModel` — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [ ] 6.3 Implement field widgets: Slider, CheckBox, SelectBox (dropdown), TextField, FilePicker, ColorPicker — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [ ] 6.4 Wire field changes → `ConfigRuntime.set(key, value)` with validation — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [ ] 6.5 Implement OK/Apply/Cancel/Reset buttons with correct semantics — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [ ] 6.6 Persist window geometry (position/size) to config — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [ ] 6.7 Write settings window test: open, change value, Apply, verify config updated — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs

## 7. VM Integration

- [ ] 7.1 Connect VM output (PRINT, HTML_PRINT, PRINTBUTTON) → ConsoleBuffer — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.Print.cs
- [ ] 7.2 Connect VM input requests → InputManager — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 7.3 Connect VM SAVEGAME/LOADGAME → frontend save/load dialogs — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 7.4 Connect config changes → frontend (font size, window size, colors) — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs

## 8. Integration Testing

- [ ] 8.1 Run `sample/ERB/TEST.ERB` — verify console output matches Emuera — file: sample/ERB/TEST.ERB
- [ ] 8.2 Run `compat/ERB/SYSTEM.ERB` — verify all CHECKs pass visually — file: compat/ERB/SYSTEM.ERB
- [ ] 8.3 Test settings window: all tabs, all field types, persistence — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [ ] 8.4 Test input: INPUT, TINPUT, ONEINPUT, MENU, NUMINPUT — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [ ] 8.5 Performance: 60fps with 10000-line scrollback — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.