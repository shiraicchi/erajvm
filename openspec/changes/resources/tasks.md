# Tasks

## 1. Project Setup

- [x] 1.1 Create `erajvm.resources` package; verify Gradle builds — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs

## 2. CSV Tables (resources/csv-tables)

- [x] 2.1 Implement `CsvResourceParser`: encoding detection, quoted fields, column mapping — file: references/emuera-em/Emuera/Runtime/Utils/EncodingHandler.cs
- [x] 2.2 Parse GRAPHICS.CSV → `Map<Int, GraphicRes>` + name→ID map — file: references/emuera-em/Emuera/AppContents.cs
- [x] 2.3 Parse SOUND.CSV → `Map<Int, SoundRes>` + name→ID map — file: references/emuera-em/Emuera/AppContents.cs
- [x] 2.4 Parse FONT.CSV → `Map<Int, FontRes>` + name→ID map — file: references/emuera-em/Emuera/AppContents.cs
- [x] 2.5 Implement `ResourceTables` container with all maps + reverse lookups — file: references/emuera-em/Emuera/AppContents.cs
- [x] 2.6 Write CSV parser tests with Emuera sample CSVs — file: references/emuera-em/Emuera/AppContents.cs

## 3. Graphics (resources/graphics)

- [x] 3.1 Implement `TextureCache`: `getTexture(path) -> Texture`, `getRegion(id) -> TextureRegion` — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs
- [x] 3.2 Implement `GBufferManager`: `getBuffer(id, w, h) -> FrameBuffer`, `resize(id, w, h)`, `dispose(id)` — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs
- [x] 3.3 Implement G* operations: clear, drawSprite, drawText, drawRect, copyBuffer (delegated to frontend render context) — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs
- [x] 3.4 Implement `CroppedImage`: sub-rect TextureRegion from sprite sheet — file: references/emuera-em/Emuera/UI/Game/Image/CroppedImage.cs
- [x] 3.5 Implement resource disposal on game end/reload — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs
- [x] 3.6 Write graphics tests: load sprite, create G buffer, draw, crop — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs

## 4. Sound (resources/sound)

- [x] 4.1 Implement `SoundManager`: `Music` cache (BGM), `Sound` cache (SE) — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [x] 4.2 Implement playback: `playBgm(id)`, `stopBgm()`, `playSe(id)`, `stopSe(id)`, `stopAllSe()` — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [x] 4.3 Implement volume: `setBgmVolume(0-1)`, `setSeVolume(0-1)`, per-instance volume — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [x] 4.4 Implement loop: `setBgmLoop(bool)`, `setSeLoop(bool)` — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [x] 4.5 Implement fade: `fadeBgm(targetVol, durationMs)`, `fadeSe(id, targetVol, durationMs)` — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [x] 4.6 Implement max SE voices (default 16); steal oldest on overflow — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [x] 4.7 Write sound tests: play BGM/SE, volume, loop, fade, multi-voice — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs

## 5. Fonts (resources/fonts)

- [x] 5.1 Implement `FontManager` (shared with frontend): `FreeTypeFontGenerator` per TTF — file: references/emuera-em/Emuera/UI/FontFactory.cs
- [x] 5.2 Implement font discovery: config path → system dirs → bundled fallback — file: references/emuera-em/Emuera/UI/FontFactory.cs
- [x] 5.3 Implement `BitmapFont` cache by (file, size, style) — file: references/emuera-em/Emuera/UI/FontFactory.cs
- [x] 5.4 Generate glyphs for ASCII + Hiragana + Katakana + JIS Kanji + symbols — file: references/emuera-em/Emuera/UI/FontFactory.cs
- [x] 5.5 Write font tests: load TTF, render Japanese, cache reuse — file: references/emuera-em/Emuera/UI/FontFactory.cs

## 6. Integration

- [x] 6.1 `ResourceManager` singleton: holds `ResourceTables`, `TextureCache`, `GBufferManager`, `SoundManager`, `FontManager` — file: references/emuera-em/Emuera/AppContents.cs
- [x] 6.2 `loadGame(gameDir)`: loads all CSVs, preloads critical resources — file: references/emuera-em/Emuera/AppContents.cs
- [x] 6.3 `unloadGame()`: disposes all resources — file: references/emuera-em/Emuera/AppContents.cs
- [ ] 6.4 Connect to VM: `GRAPHICSEXIST`, `SOUNDEXIST`, `FONTEXIST` functions — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 6.5 Connect to frontend: `FontManager` shared; `TextureCache` for HTML_PRINT IMG — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs

## 7. Testing

- [ ] 7.1 Run `sample/ERB/TEST.ERB` — verify graphics/sound CHECKs pass — file: sample/ERB/TEST.ERB
- [ ] 7.2 Run `compat/ERB/SYSTEM.ERB` — verify resource CHECKs pass — file: compat/ERB/SYSTEM.ERB
- [ ] 7.3 Test G* buffer operations in sample game — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs
- [ ] 7.4 Test BGM/SE playback, volume, fade — file: references/emuera-em/Emuera/Runtime/Utils/Sound.NAudio.cs
- [ ] 7.5 Memory test: load/unload game repeatedly; no leaks — file: references/emuera-em/Emuera/UI/Game/Image/GraphicsImage.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.