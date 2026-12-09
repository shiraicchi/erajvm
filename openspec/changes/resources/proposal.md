# Proposal

## Why

EraJVM needs a resource loading system for graphics (sprites, backgrounds, G* buffers), sound (BGM, SE), and fonts, matching Emuera.EM's `AppContents.cs`, `GraphicsImage.cs`, `CroppedImage.cs`, `Sound.NAudio.cs` and emuera-tty's `resources.rs`, `gfx/`, `sound.rs`. Resources are loaded from CSV-defined paths (GRAPHICS.CSV, SOUND.CSV, etc.) and used by VM instructions (HTML_PRINT IMG, PLAYBGM, PLAYSE) and frontend rendering.

## What Changes

- Graphics resource loading: SPRITE.CSV, GRAPHICS.CSV → Texture/TextureRegion cache
- G* buffer management: dynamic graphics buffers for runtime drawing
- Sound resource loading: SOUND.CSV → Music/SoundEffect cache with playback control
- Font resource loading: TTF files for BitmapFont generation
- CSV resource tables for name→ID mapping

## Capabilities

### New Capabilities

- `resources/graphics`: Sprite/background loading, G* buffer management, cropping
- `resources/sound`: BGM/SE loading, playback (play, stop, loop, volume, fade)
- `resources/fonts`: Font file loading for FreeTypeFontGenerator
- `resources/csv-tables`: Resource CSV parsing (GRAPHICS.CSV, SOUND.CSV, etc.)

### Modified Capabilities

None

## Impact

- New module: `erajvm.resources` (depends on libGDX, `erajvm.config`)
- References:
  - Emuera.EM: `UI/Game/Image/GraphicsImage.cs`, `AppContents.cs`, `CroppedImage.cs`, `Runtime/Utils/Sound.NAudio.cs`
  - emuera-tty: `resources.rs`, `gfx/`, `sound.rs`