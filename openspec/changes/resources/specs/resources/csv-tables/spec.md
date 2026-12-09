# Spec Delta

## Purpose

Parses resource CSV files (GRAPHICS.CSV, SOUND.CSV, FONT.CSV, etc.) into name→ID maps and resource metadata, matching Emuera's `AppContents.cs` CSV loading and emuera-tty's `resources.rs`.

## ADDED Requirements

### Requirement: GRAPHICS.CSV parsing
The parser SHALL load GRAPHICS.CSV with columns: ID, FileName, Type (sprite/background), Width, Height, (optional) crop rect. Returns `Map<Int, GraphicResource>`.

#### Scenario: Graphic resource map built
- **WHEN** GRAPHICS.CSV has "1,chara.png,sprite,64,64"
- **THEN** map[1] = GraphicResource(id=1, file="chara.png", type=SPRITE, w=64, h=64)

### Requirement: SOUND.CSV parsing
The parser SHALL load SOUND.CSV with columns: ID, FileName, Type (BGM/SE), Volume, Loop. Returns `Map<Int, SoundResource>`.

#### Scenario: Sound resource map built
- **WHEN** SOUND.CSV has "1,bgm.ogg,BGM,100,true"
- **THEN** map[1] = SoundResource(id=1, file="bgm.ogg", type=BGM, vol=100, loop=true)

### Requirement: FONT.CSV parsing
The parser SHALL load FONT.CSV with columns: ID, FontName, Size, Style. Returns `Map<Int, FontResource>`.

#### Scenario: Font resource map built
- **WHEN** FONT.CSV has "1,MS Gothic,12,regular"
- **THEN** map[1] = FontResource(id=1, name="MS Gothic", size=12, style=REGULAR)

### Requirement: Resource lookup by name
The system SHALL support reverse lookup: name → ID for all resource types (used by VM functions like `GRAPHICSEXIST`, `SOUNDEXIST`).

#### Scenario: Name to ID lookup
- **WHEN** VM calls `GRAPHICSEXIST("chara.png")`
- **THEN** returns 1 (found in GRAPHICS.CSV)