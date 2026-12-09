# Spec Delta

## Purpose

Loads font files (TTF) for FreeTypeFontGenerator, supporting Emuera's font configuration (FONT_NAME, FONT_SIZE, FONT_STYLE), with fallback chain for Japanese glyphs.

## ADDED Requirements

### Requirement: Font file discovery
The system SHALL locate font files: configured FONT_NAME (path or system font name), with fallback to bundled default (e.g., Noto Sans JP).

#### Scenario: System font used
- **WHEN** config FONT_NAME="MS Gothic"
- **THEN** searches system font dirs; loads if found

#### Scenario: Bundled fallback
- **WHEN** configured font not found
- **THEN** loads bundled NotoSansJP-Regular.ttf

### Requirement: FreeTypeFontGenerator cache
The system SHALL cache `BitmapFont` by (fontFile, size, style) to avoid regeneration.

#### Scenario: Same font reused
- **WHEN** console and settings window both use 12pt MS Gothic
- **THEN** single BitmapFont instance shared

### Requirement: Glyph coverage for Japanese
The system SHALL generate glyphs for required Unicode ranges: ASCII, Hiragana, Katakana, Kanji (JIS Level 1+2), common symbols.

#### Scenario: Japanese text renders
- **WHEN** rendering "漢字かなカナ"
- **THEN** all glyphs present; no missing glyph squares