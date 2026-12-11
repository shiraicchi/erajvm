package erajvm.config

/**
 * Emuera's config keys (task 2.1), mirroring
 * `references/emuera-em/Emuera/Runtime/Config/ConfigCode.cs`.
 *
 * Every entry carries Emuera's own ordinal value. The ordinal is the key's stable
 * identity, so these must match the C# source exactly and never drift.
 *
 * Commented-out entries in ConfigCode.cs (ReduceFormattedStringOnLoad, 29;
 * IgnoreWarningFiles, 33; ForbidOneCodeVariable) are intentionally absent — they
 * don't exist as keys.
 */
enum class ConfigKey private constructor(val code: Int) {

    // System block — codes 0-99
    IgnoreCase(0),
    UseRenameFile(1),
    UseReplaceFile(2),
    UseMouse(3),
    UseMenu(4),
    UseDebugCommand(5),
    AllowMultipleInstances(6),
    AutoSave(7),
    SizableWindow(8),
    TextDrawingMode(9),
    UseImageBuffer(10),
    WindowX(11),
    WindowY(12),
    MaxLog(13),
    PrintCPerLine(14),
    PrintCLength(15),
    FontName(16),
    FontSize(17),
    LineHeight(18),
    ForeColor(19),
    BackColor(20),
    FocusColor(21),
    LogColor(22),
    FPS(23),
    SkipFrame(24),
    InfiniteLoopAlertTime(25),
    DisplayWarningLevel(26),
    DisplayReport(27),
    ReduceArgumentOnLoad(28),
    IgnoreUncalledFunction(30),
    FunctionNotFoundWarning(31),
    FunctionNotCalledWarning(32),
    ChangeMasterNameIfDebug(34),
    LastKey(35),
    ButtonWrap(36),
    SearchSubdirectory(37),
    SortWithFilename(38),
    SetWindowPos(39),
    WindowPosX(40),
    WindowPosY(41),
    ScrollHeight(42),
    SaveDataNos(43),
    WarnBackCompatibility(44),
    AllowFunctionOverloading(45),
    WarnFunctionOverloading(46),
    WindowMaximixed(47),
    TextEditor(48),
    EditorType(99),
    EditorArgument(49),
    WarnNormalFunctionOverloading(50),
    CompatiErrorLine(51),
    CompatiCALLNAME(52),
    DebugShowWindow(53),
    DebugWindowTopMost(54),
    DebugWindowWidth(55),
    DebugWindowHeight(56),
    DebugSetWindowPos(57),
    DebugWindowPosX(58),
    DebugWindowPosY(59),
    UseSaveFolder(60),
    CompatiRAND(61),
    CompatiDRAWLINE(62),
    CompatiFunctionNoignoreCase(63),
    SystemAllowFullSpace(64),
    CompatiLinefeedAs1739(65),
    useLanguage(66),
    SystemSaveInBinary(67),
    CompatiFuncArgAutoConvert(68),
    CompatiFuncArgOptional(69),
    AllowLongInputByMouse(70),
    CompatiCallEvent(71),
    SystemIgnoreTripleSymbol(72),
    CompatiSPChara(73),
    TimesNotRigorousCalculation(74),
    SystemNoTarget(75),
    SystemIgnoreStringSet(76),

    // Replace block — codes 100-115
    MoneyLabel(100),
    MoneyFirst(101),
    LoadLabel(102),
    MaxShopItem(103),
    DrawLineString(104),
    BarChar1(105),
    BarChar2(106),
    TitleMenuString0(107),
    TitleMenuString1(108),
    ComAbleDefault(109),
    StainDefault(110),
    TimeupLabel(111),
    ExpLvDef(112),
    PalamLvDef(113),
    pbandDef(114),
    RelationDef(115),

    UseKeyMacro(162),

    // EE_UPDATECHECK
    ForbidUpdateCheck(163),
    // EE_ERDConfig
    UseERD(164),
    // EE_ERDNAME
    VarsizeDimConfig(165),
    // EE_重複定義の確認
    CheckDuplicateIdentifier(166),
    // EE_行連結の改行コード置換
    ReplaceContinuationBR(167),
    // EE_CALLSHARP注意
    PluginAvailableWarn(168),

    // EM_私家版_LoadText＆SaveText機能拡張
    ValidExtension(200),
    // EM_私家版_セーブ圧縮
    ZipSaveData(201),

    // EmuEra-Rikaichan related settings
    RikaiEnabled(250),
    RikaiFilename(251),
    RikaiColorBack(252),
    RikaiColorText(253),
    RikaiUseSeparateBoxes(254),

    Ctrl_Z_Enabled(255),

    // EM_私家版_Emuera多言語化改造
    EnglishConfigOutput(256),
    EmueraLang(257),

    // EM_私家版_Icon指定機能
    EmueraIcon(258),

    // EE_AnchorのCB機能移植
    CBUseClipboard(259),
    CBIgnoreTags(260),
    CBReplaceTags(261),
    CBNewLinesOnly(262),
    CBClearBuffer(263),
    CBTriggerLeftClick(264),
    CBTriggerMiddleClick(265),
    CBTriggerDoubleLeftClick(266),
    CBTriggerAnyKeyWait(267),
    CBTriggerInputWait(268),
    CBMaxCB(269),
    CBBufferSize(270),
    CBScrollCount(271),
    CBMinTimer(272)
}
