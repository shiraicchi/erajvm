# Spec Delta

## Purpose

Integrates libGDX for window management, rendering loop, font rendering, sprite batch, input processing, and resize handling, providing the foundation for console-model, html-print, input-handler, and settings-window.

## ADDED Requirements

### Requirement: libGDX application lifecycle
The frontend SHALL implement `ApplicationListener`: `create()`, `render()`, `resize()`, `pause()`, `resume()`, `dispose()`, managing resources and render loop.

#### Scenario: Window created with config size
- **WHEN** `create()` called
- **THEN** window opens at config WINDOW_WIDTH x WINDOW_HEIGHT; title "EraJVM"

#### Scenario: Resize updates console width
- **WHEN** `resize(w, h)` called
- **THEN** console model width updated; layout recalculated

### Requirement: Font rendering with BitmapFont
The frontend SHALL use libGDX `BitmapFont` (with FreeType extension for TTF) for text rendering, supporting Japanese glyphs, configurable font size, style (bold/italic), and color.

#### Scenario: Japanese text renders
- **WHEN** rendering "こんにちは"
- **THEN** glyphs rendered correctly; no tofu

#### Scenario: Font cache for performance
- **WHEN** multiple sizes/styles used
- **THEN** `BitmapFontCache` reused; glyph pages managed

### Requirement: SpriteBatch for images/shapes
The frontend SHALL use `SpriteBatch` for rendering ImageSegment (sprites), ShapeSegment (rects/lines), and HTML IMG/TABLE borders.

#### Scenario: Sprite drawn at position
- **WHEN** rendering ImageSegment(sprite, x, y)
- **THEN** sprite drawn via SpriteBatch at console coordinates

### Requirement: Input processing
The frontend SHALL process libGDX `InputProcessor` events: keyDown/keyUp/keyTyped, touchDown/touchUp/touchDragged, mouseMoved, scrolled, mapping to Emuera input model.

#### Scenario: Key typed goes to input handler
- **WHEN** user types 'a' at INPUT prompt
- **THEN** input handler receives 'a'

#### Scenario: Mouse click hit-tests buttons/links
- **WHEN** user clicks at (x,y)
- **THEN** hit-tests console-model buttons/links; triggers action

### Requirement: Render loop with dirty tracking
The frontend SHALL render only dirty regions (lines changed since last frame) for performance, using `SpriteBatch` begin/end per frame.

#### Scenario: Only changed lines redrawn
- **WHEN** new line appended
- **THEN** only new line + affected buttons redrawn

### Requirement: Resource disposal
On `dispose()`, all libGDX resources (fonts, textures, sprite batch, caches) SHALL be disposed to prevent leaks.

#### Scenario: Clean shutdown
- **WHEN** application exits
- **THEN** `dispose()` called; no native memory leaks