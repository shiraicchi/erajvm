# Spec Delta

## Purpose

Parses and renders HTML_PRINT tagged content (DIV, SPAN, IMG, TABLE, TR, TD, HR, BR, FONT, B, I, U, S, RUBY, RT, RP, A, INPUT, BUTTON, SELECT, OPTION, TEXTAREA, etc.) with attributes, matching Emuera.EM's `HtmlManager.cs` and emuera-tty's `html.rs`.

## ADDED Requirements

### Requirement: HTML tag parser
The frontend SHALL parse HTML_PRINT strings into a tag tree: `HtmlNode` with tag name, attributes (Map), children (List<HtmlNode>), text content. Supports Emuera's tag set and self-closing tags.

#### Scenario: Simple tag parsed
- **WHEN** parsing "<DIV>Hello</DIV>"
- **THEN** tree: DIV(children=[Text("Hello")])

#### Scenario: Attributes parsed
- **WHEN** parsing "<FONT COLOR=#FF0000 SIZE=12>Text</FONT>"
- **THEN** FONT node: attributes {COLOR="#FF0000", SIZE="12"}

#### Scenario: Nested tags
- **WHEN** parsing "<DIV><SPAN>A</SPAN><SPAN>B</SPAN></DIV>"
- **THEN** DIV with two SPAN children

### Requirement: Tag renderer to console segments
Each tag SHALL render to console model segments (TextSegment, ImageSegment, ButtonSegment, ShapeSegment) with computed styles.

#### Scenario: DIV renders as block
- **WHEN** rendering <DIV>Content</DIV>
- **THEN** creates new line block; content flows within

#### Scenario: SPAN renders inline with style
- **WHEN** rendering <SPAN COLOR=RED>Red</SPAN>
- **THEN** TextSegment with red color style

#### Scenario: IMG renders sprite
- **WHEN** rendering <IMG NO=1>
- **THEN** ImageSegment with sprite from graphics buffer G1

#### Scenario: TABLE/TR/TD renders grid
- **WHEN** rendering <TABLE><TR><TD>A</TD><TD>B</TD></TR></TABLE>
- **THEN** grid layout with cell segments; borders per attributes

#### Scenario: HR renders horizontal rule
- **WHEN** rendering <HR>
- **THEN** ShapeSegment: full-width line

#### Scenario: BR forces line break
- **WHEN** rendering "A<BR>B"
- **THEN** two lines: "A", "B"

#### Scenario: FONT applies text styling
- **WHEN** rendering <FONT COLOR=BLUE SIZE=14>Text</FONT>
- **THEN** TextSegment with blue color, size 14

#### Scenario: B/I/U/S apply bold/italic/underline/strike
- **WHEN** rendering <B>Bold</B>
- **THEN** TextSegment with bold style

#### Scenario: RUBY/RT/RP for ruby annotations
- **WHEN** rendering <RUBY>漢字<RT>かんじ</RT></RUBY>
- **THEN** ruby annotation rendering (small text above base)

#### Scenario: A tag as clickable link
- **WHEN** rendering <A HREF="JUMP @TARGET">Link</A>
- **THEN** ButtonSegment with jump target

#### Scenario: INPUT/BUTTON/SELECT forms
- **WHEN** rendering <INPUT TYPE=TEXT NAME=VAR>
- **THEN** InputSegment for text input; triggers INPUT request on enter

### Requirement: Attribute value types
Attributes SHALL support: color (#RRGGBB, named), size (pt), width/height (px or %), align (left/center/right), valign, colspan/rowspan, style (CSS-like subset).

#### Scenario: Color attribute parsed
- **WHEN** COLOR=#FF0000 or COLOR=RED
- **THEN** resolves to Color(255,0,0)

#### Scenario: Size attribute parsed
- **WHEN** SIZE=12
- **THEN** font size 12pt