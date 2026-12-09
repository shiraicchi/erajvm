# Design

## Context

Greenfield resource system. References: Emuera.EM `UI/Game/Image/*.cs`, `AppContents.cs`, `Sound.NAudio.cs`; emuera-tty `resources.rs`, `gfx/`, `sound.rs`. Depends on libGDX, `erajvm.config`.

## Goals / Non-Goals

**Goals:**
- Graphics: sprite/background loading, G* buffers, cropping
- Sound: BGM/SE loading, playback control, multi-voice
- Fonts: TTF loading with fallback, glyph coverage
- CSV tables: GRAPHICS.CSV, SOUND.CSV, FONT.CSV parsing

**Non-Goals:**
- Rendering (console-frontend)
- VM instructions (core-vm-interpreter)

## Decisions

### 1. Package: `erajvm.resources`
**Rationale**: Isolated resource management; singleton `ResourceManager` per game.

### 2. Graphics: `TextureCache` + `GBufferManager`
**Decision**: `TextureCache` loads `Texture` from file, creates `TextureRegion` for sprites. `GBufferManager` manages `FrameBuffer` per G* ID (lazy allocation). Cropping via `TextureRegion` sub-rect.
**Rationale**: libGDX `TextureRegion` supports sub-rect; `FrameBuffer` for offscreen G* rendering.

### 3. Sound: `SoundManager` with `Music`/`Sound` cache
**Decision**: BGM → `Music` (streaming); SE → `Sound` (in-memory). `SoundManager` tracks playing instances for stop/fade/volume. Max SE voices configurable (default 16).
**Rationale**: Matches Emuera's BGM/SE separation; libGDX API matches.

### 4. Fonts: `FontManager` (shared with frontend)
**Decision**: Single `FontManager` used by both resources and frontend. `FreeTypeFontGenerator` per TTF; cache `BitmapFont` by (file, size, style). Fallback chain: config font → system search → bundled Noto Sans JP.
**Rationale**: Avoid duplicate font loading; frontend needs same fonts.

### 5. CSV tables: `ResourceTables` loaded at game start
**Decision**: `ResourceTables` holds `graphics: Map<Int, GraphicRes>`, `sounds: Map<Int, SoundRes>`, `fonts: Map<Int, FontRes>`, plus reverse name→ID maps. Loaded once per game (reload on game change).
**Rationale**: VM functions (`GRAPHICSEXIST`, etc.) need fast lookup.

### 6. Resource paths: relative to game directory
**Decision**: All CSV paths relative to game root. `ResourceManager` resolves via `gameDir.resolve(path)`.
**Rationale**: Matches Emuera's file layout; portable across platforms.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| Large texture memory | Dispose unused G* buffers; texture atlas for spritesheets |
| Sound format support | libGDX supports OGG, WAV, MP3; test target formats |
| Font fallback reliability | Bundle Noto Sans JP; test on clean system |
| CSV encoding | Same encoding detection as config-system |
| G* buffer resize | Reallocate FrameBuffer on size change; copy content if needed |