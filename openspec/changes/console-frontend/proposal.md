# Proposal

## Why

EraJVM needs a libGDX-based console frontend that renders the Emuera console model: scrollback of styled segments, auto `[N]` buttons, text wrapping/alignment, HTML_PRINT tags (DIV, SPAN, IMG, TABLE, etc.), input handling (INPUT/TINPUT/ONEINPUT), and the settings window. Must match Emuera.EM's `EmueraConsole.cs`, `PrintStringBuffer.cs`, `ButtonStringCreator.cs`, `ConsoleDisplayLine.cs`, `HtmlManager.cs` and emuera-tty's `console.rs`, `tty.rs`, `frontend.rs`.

## What Changes

- Console model: lines, segments, buttons, wrapping, alignment
- HTML_PRINT parser/renderer for tagged content
- Input request handling (INPUT, TINPUT, ONEINPUT, MENU, etc.)
- Settings window rendering using config/settings-model
- libGDX integration: font rendering, sprite batch, input processing

## Capabilities

### New Capabilities

- `frontend/console-model`: Console buffer, lines, styled segments, button management, wrapping
- `frontend/html-print`: HTML tag parser and renderer (DIV, SPAN, IMG, TABLE, HR, BR, FONT, etc.)
- `frontend/input-handler`: Input request types, timeout handling, key/mouse processing
- `frontend/settings-window`: Settings UI rendering from config/settings-model
- `frontend/libgdx-integration`: Font cache, sprite batch, render loop, resize handling

### Modified Capabilities

None

## Impact

- New module: `erajvm.frontend` (depends on libGDX, `erajvm.vm`, `erajvm.config`)
- References:
  - Emuera.EM: `UI/Game/EmueraConsole.cs`, `EmueraConsole.Print.cs`, `PrintStringBuffer.cs`, `ButtonStringCreator.cs`, `ConsoleDisplayLine.cs`, `ConsoleImagePart.cs`, `ConsoleStyledString.cs`, `StringMeasure.cs`, `StringStyle.cs`, `HtmlManager.cs`, `UI/Game/Image/GraphicsImage.cs`
  - emuera-tty: `console.rs`, `tty.rs`, `frontend.rs`, `html.rs`, `gamefont.rs`