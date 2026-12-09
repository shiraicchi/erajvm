# Design

## Context

Greenfield libGDX frontend. References: Emuera.EM `UI/Game/*.cs`, `HtmlManager.cs`; emuera-tty `console.rs`, `tty.rs`, `frontend.rs`, `html.rs`, `gamefont.rs`. Depends on `erajvm.vm`, `erajvm.config`.

## Goals / Non-Goals

**Goals:**
- Console model with segments, buttons, wrapping
- HTML_PRINT tag parser/renderer
- Input request handling (all types)
- Settings window from config/settings-model
- libGDX integration (fonts, sprites, input, render loop)

**Non-Goals:**
- VM execution (core-vm-interpreter)
- Config loading (config-system)
- Resource loading (resources change)

## Decisions

### 1. Package: `erajvm.frontend`
**Rationale**: All frontend code isolated; main entry point `EraJvmApplication extends ApplicationAdapter`.

### 2. Console model: `ConsoleBuffer` + `ConsoleLine` + `Segment`
**Decision**: `ConsoleBuffer` holds `ArrayDeque<ConsoleLine>` (maxLines). `ConsoleLine` = `List<Segment>` + `lineHeight` + `alignment`. `Segment` sealed: `Text`, `Image`, `Button`, `Shape`, `Input`.
**Rationale**: Matches Emuera's `PrintStringBuffer` + `ConsoleDisplayLine`; segments map to renderables.

### 3. Button management: `ButtonManager`
**Decision**: Tracks auto-buttons since last input. `Button(id, label, target, bounds)`. On input, `clearSinceLastInput()`.
**Rationale**: Emuera's buttons live only since last input; `ButtonStringCreator` logic ported.

### 4. Text wrapping: `TextWrapper` with half/full-width
**Decision**: Measure string width using `BitmapFont` + custom half-width (1) / full-width (2) mapping for Japanese. Wrap at `consoleWidth` (config). Indent continuation lines.
**Rationale**: Emuera's two-column rules; libGDX `BitmapFont` measures don't know half/full-width.

### 5. HTML_PRINT: `HtmlParser` → `HtmlRenderer`
**Decision**: `HtmlParser` (recursive descent) produces `HtmlNode` tree. `HtmlRenderer.visit(node, ConsoleBuffer)` emits segments. Tag handlers in `Map<String, TagHandler>`.
**Rationale**: Extensible; matches `HtmlManager.cs` tag handling.

### 6. Input: `InputManager` with `InputRequest` hierarchy
**Decision**: `InputManager` holds current `InputRequest?`. `processKey()`, `processMouse()` delegate to request. Requests implement `handleKey()`, `handleMouse()`, `tick(delta)`.
**Rationale**: Matches Emuera's `InputRequest` polymorphism; clean separation.

### 7. Settings window: `SettingsWindow` using `Stage` + `Table` layout
**Decision**: libGDX `Scene2d` `Stage` with `Skin` for widgets. `SettingsWindow` builds UI from `SettingsModel` (tabs→groups→fields). `ChangeListener` on widgets → `ConfigRuntime.set()`.
**Rationale**: Scene2d provides buttons, sliders, dropdowns, text fields, dialogs out of box.

### 8. Fonts: FreeTypeFontGenerator for TTF
**Decision**: Use `gdx-freetype` to generate `BitmapFont` from TTF at runtime (supports any font file). Cache by (fontFile, size, style).
**Rationale**: Emuera uses system fonts; TTF loading required.

### 9. Render loop: dirty line tracking
**Decision**: `ConsoleBuffer` tracks `dirtyLines: BitSet`. `render()` only draws dirty lines. `markDirty(lineIndex)` called on append, button change, scroll.
**Rationale**: Performance; console is mostly static.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| Japanese font rendering | Test with multiple TTFs (IPA, Noto, MS Gothic); fallback chain |
| Half/full-width wrapping | Implement custom width calc; test with mixed ASCII/Japanese |
| HTML tag completeness | Prioritize tags used in sample/compat; log unimplemented tags |
| Input latency | Process input in `render()` before draw; keep request handling sync |
| Settings UI layout | Copy ConfigDialog.Designer.cs coordinates; use Scene2d Table |
| libGDX version | Pin to stable LTS (1.12.x or 1.13.x); avoid SNAPSHOT |