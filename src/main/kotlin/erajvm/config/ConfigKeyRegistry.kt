package erajvm.config

/**
 * Registry of all Emuera config keys with metadata (task 2.3), mirroring
 * `ConfigData.cs`'s `setDefault()` plus `ConfigCode.cs`'s enum.
 *
 * Provides lookup by code, by `ConfigKey`, and by Japanese/English name (the
 * last two case-insensitive, as Emuera matches `Name`/`Text`/`EngText` after
 * `ToUpper()`).
 */
object ConfigKeyRegistry {

    private val byCodeMap = buildMap<Int, ConfigKeyMetadata> {
        put(0,  meta(ConfigKey.IgnoreCase, "大文字小文字の違いを無視する", "Ignore case", ConfigType.BOOL, true, null, null, null, "System"))
        put(1,  meta(ConfigKey.UseRenameFile, "_Rename.csvを利用する", "Use _Rename.csv file", ConfigType.BOOL, false, null, null, null, "System"))
        put(2,  meta(ConfigKey.UseReplaceFile, "_Replace.csvを利用する", "Use _Replace.csv file", ConfigType.BOOL, true, null, null, null, "System"))
        put(3,  meta(ConfigKey.UseMouse, "マウスを使用する", "Use mouse", ConfigType.BOOL, true, null, null, null, "Input"))
        put(4,  meta(ConfigKey.UseMenu, "メニューを使用する", "Show menu", ConfigType.BOOL, true, null, null, null, "Display"))
        put(5,  meta(ConfigKey.UseDebugCommand, "デバッグコマンドを使用する", "Allow debug commands", ConfigType.BOOL, false, null, null, null, "Debug"))
        put(6,  meta(ConfigKey.AllowMultipleInstances, "多重起動を許可する", "Allow multiple instances", ConfigType.BOOL, true, null, null, null, "System"))
        put(7,  meta(ConfigKey.AutoSave, "オートセーブを行なう", "Make autosaves", ConfigType.BOOL, true, null, null, null, "Game"))
        put(8,  meta(ConfigKey.SizableWindow, "ウィンドウの高さを可変にする", "Changeable window height", ConfigType.BOOL, true, null, null, null, "Display"))
        put(9,  meta(ConfigKey.TextDrawingMode, "描画インターフェース", "Drawing interface", ConfigType.ENUM, "TEXTRENDERER",
            null, null, listOf("GRAPHICS", "TEXTRENDERER", "WINAPI"), "Display"))
        put(10, meta(ConfigKey.UseImageBuffer, "イメージバッファを使用する", "Use image buffer", ConfigType.BOOL, false, null, null, null, "System"))
        put(11, meta(ConfigKey.WindowX, "ウィンドウ幅", "Window width", ConfigType.INT, 760, 320, 1920, null, "Display"))
        put(12, meta(ConfigKey.WindowY, "ウィンドウ高さ", "Window height", ConfigType.INT, 480, 240, 1080, null, "Display"))
        put(13, meta(ConfigKey.MaxLog, "履歴ログの行数", "Max history log lines", ConfigType.INT, 5000, 1, 100000, null, "System"))
        put(14, meta(ConfigKey.PrintCPerLine, "PRINTCを並べる数", "Items per line for PRINTC", ConfigType.INT, 3, 1, 32, null, "System"))
        put(15, meta(ConfigKey.PrintCLength, "PRINTCの文字数", "Number of Item characters for PRINTC", ConfigType.INT, 25, 1, 256, null, "System"))
        put(16, meta(ConfigKey.FontName, "フォント名", "Font name", ConfigType.STR, "ＭＳ ゴシック", null, null, null, "Display"))
        put(17, meta(ConfigKey.FontSize, "フォントサイズ", "Font size", ConfigType.INT, 18, 1, 200, null, "Display"))
        put(18, meta(ConfigKey.LineHeight, "一行の高さ", "Line height", ConfigType.INT, 19, 1, 100, null, "Display"))
        put(19, meta(ConfigKey.ForeColor, "文字色", "Text color", ConfigType.INT, 0xC0C0C0, null, null, null, "Display"))
        put(20, meta(ConfigKey.BackColor, "背景色", "Background color", ConfigType.INT, 0, null, null, null, "Display"))
        put(21, meta(ConfigKey.FocusColor, "選択中文字色", "Highlight color", ConfigType.INT, 0xFFFF00, null, null, null, "Display"))
        put(22, meta(ConfigKey.LogColor, "履歴文字色", "History log color", ConfigType.INT, 0xC0C0C0, null, null, null, "Display"))
        put(23, meta(ConfigKey.FPS, "フレーム毎秒", "FPS", ConfigType.INT, 5, 1, 240, null, "System"))
        put(24, meta(ConfigKey.SkipFrame, "最大スキップフレーム数", "Skip frames", ConfigType.INT, 3, 0, 60, null, "System"))
        put(25, meta(ConfigKey.InfiniteLoopAlertTime, "無限ループ警告までのミリ秒数", "Milliseconds for infinite loop warning",
            ConfigType.INT, 5000, 0, 3600000, null, "System"))
        put(26, meta(ConfigKey.DisplayWarningLevel, "表示する最低警告レベル", "Minimum warning level", ConfigType.INT, 1, 0, 3, null, "System"))
        put(27, meta(ConfigKey.DisplayReport, "ロード時にレポートを表示する", "Display loading report", ConfigType.BOOL, false, null, null, null, "System"))
        put(28, meta(ConfigKey.ReduceArgumentOnLoad, "ロード時に引数を解析する", "Reduce argument on load", ConfigType.ENUM, "NO",
            null, null, listOf("YES", "ONCE", "NO"), "System"))
        put(30, meta(ConfigKey.IgnoreUncalledFunction, "呼び出されなかった関数を無視する", "Ignore uncalled functions",
            ConfigType.BOOL, true, null, null, null, "System"))
        put(31, meta(ConfigKey.FunctionNotFoundWarning, "関数が見つからない警告の扱い", "Function is not found warning",
            ConfigType.ENUM, "IGNORE", null, null, listOf("IGNORE", "LATER", "ONCE", "DISPLAY"), "System"))
        put(32, meta(ConfigKey.FunctionNotCalledWarning, "関数が呼び出されなかった警告の扱い", "Function not called warning",
            ConfigType.ENUM, "IGNORE", null, null, listOf("IGNORE", "LATER", "ONCE", "DISPLAY"), "System"))
        put(34, meta(ConfigKey.ChangeMasterNameIfDebug, "デバッグコマンドを使用した時にMASTERの名前を変更する",
            "Change MASTER mame in debug", ConfigType.BOOL, true, null, null, null, "Debug"))
        put(35, meta(ConfigKey.LastKey, "最終更新コード", "Latest identify code", ConfigType.INT, 0, null, null, null, "System"))
        put(36, meta(ConfigKey.ButtonWrap, "ボタンの途中で行を折りかえさない", "Button wrapping", ConfigType.BOOL, false, null, null, null, "Display"))
        put(37, meta(ConfigKey.SearchSubdirectory, "サブディレクトリを検索する", "Search subfolders", ConfigType.BOOL, false, null, null, null, "System"))
        put(38, meta(ConfigKey.SortWithFilename, "読み込み順をファイル名順にソートする", "Sort filenames", ConfigType.BOOL, false, null, null, null, "System"))
        put(39, meta(ConfigKey.SetWindowPos, "起動時のウィンドウ位置を指定する", "Fixed window starting position", ConfigType.BOOL, false, null, null, null, "Display"))
        put(40, meta(ConfigKey.WindowPosX, "ウィンドウ位置X", "Window X position", ConfigType.INT, 0, null, null, null, "Display"))
        put(41, meta(ConfigKey.WindowPosY, "ウィンドウ位置Y", "Window Y position", ConfigType.INT, 0, null, null, null, "Display"))
        put(42, meta(ConfigKey.ScrollHeight, "スクロール行数", "Lines per scroll", ConfigType.INT, 1, 1, 100, null, "System"))
        put(43, meta(ConfigKey.SaveDataNos, "表示するセーブデータ数", "Save data count per page", ConfigType.INT, 20, 1, 100, null, "Game"))
        put(44, meta(ConfigKey.WarnBackCompatibility, "eramaker互換性に関する警告を表示する", "Eramaker compatibility warning",
            ConfigType.BOOL, true, null, null, null, "Compatibility"))
        put(45, meta(ConfigKey.AllowFunctionOverloading, "システム関数の上書きを許可する", "Allow overriding system functions",
            ConfigType.BOOL, true, null, null, null, "Compatibility"))
        put(46, meta(ConfigKey.WarnFunctionOverloading, "システム関数が上書きされたとき警告を表示する",
            "System function override warning", ConfigType.BOOL, true, null, null, null, "Compatibility"))
        put(47, meta(ConfigKey.WindowMaximixed, "起動時にウィンドウを最大化する", "Maximize window on startup",
            ConfigType.BOOL, false, null, null, null, "Display"))
        put(48, meta(ConfigKey.TextEditor, "関連づけるテキストエディタ", "Text editor", ConfigType.STR, "notepad", null, null, null, "System"))
        put(99, meta(ConfigKey.EditorType, "テキストエディタコマンドライン指定", "Text editor command line setting",
            ConfigType.ENUM, "USER_SETTING", null, null, listOf("SAKURA", "TERAPAD", "EMEDITOR", "USER_SETTING"), "System"))
        put(49, meta(ConfigKey.EditorArgument, "エディタに渡す行指定引数", "Text editor command line arguments",
            ConfigType.STR, "", null, null, null, "System"))
        put(50, meta(ConfigKey.WarnNormalFunctionOverloading, "同名の非イベント関数が複数定義されたとき警告する",
            "Duplicated functions warning", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(51, meta(ConfigKey.CompatiErrorLine, "解釈不可能な行があっても実行する", "Execute error lines",
            ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(52, meta(ConfigKey.CompatiCALLNAME, "CALLNAMEが空文字列の時にNAMEを代入する", "Use NAME if CALLNAME is empty",
            ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(53, meta(ConfigKey.DebugShowWindow, "起動時にデバッグウインドウを表示する", "Show debug window on startup",
            ConfigType.BOOL, true, null, null, null, "Debug"))
        put(54, meta(ConfigKey.DebugWindowTopMost, "デバッグウインドウを最前面に表示する", "Debug window always on top",
            ConfigType.BOOL, true, null, null, null, "Debug"))
        put(55, meta(ConfigKey.DebugWindowWidth, "デバッグウィンドウ幅", "Debug window width", ConfigType.INT, 400, 100, 4096, null, "Debug"))
        put(56, meta(ConfigKey.DebugWindowHeight, "デバッグウィンドウ高さ", "Debug window height", ConfigType.INT, 300, 100, 4096, null, "Debug"))
        put(57, meta(ConfigKey.DebugSetWindowPos, "デバッグウィンドウ位置を指定する", "Fixed debug window starting position",
            ConfigType.BOOL, false, null, null, null, "Debug"))
        put(58, meta(ConfigKey.DebugWindowPosX, "デバッグウィンドウ位置X", "Debug window X position", ConfigType.INT, 0, null, null, null, "Debug"))
        put(59, meta(ConfigKey.DebugWindowPosY, "デバッグウィンドウ位置Y", "Debug window Y position", ConfigType.INT, 0, null, null, null, "Debug"))
        put(60, meta(ConfigKey.UseSaveFolder, "セーブデータをsavフォルダ内に作成する", "Use sav folder", ConfigType.BOOL, false, null, null, null, "System"))
        put(61, meta(ConfigKey.CompatiRAND, "擬似変数RANDの仕様をeramakerに合わせる", "Imitate behavior for RAND",
            ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(62, meta(ConfigKey.CompatiDRAWLINE, "DRAWLINEを常に新しい行で行う", "Always start DRAWLINE in a new line",
            ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(63, meta(ConfigKey.CompatiFunctionNoignoreCase, "関数・属性については大文字小文字を無視しない",
            "Do not ignore case for functions and attributes", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(64, meta(ConfigKey.SystemAllowFullSpace, "全角スペースをホワイトスペースに含める",
            "Whitespace includes full-width space", ConfigType.BOOL, true, null, null, null, "Compatibility"))
        put(65, meta(ConfigKey.CompatiLinefeedAs1739, "ver1739以前の非ボタン折り返しを再現する",
            "Reproduce wrapping behavior like in pre ver1739", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(66, meta(ConfigKey.useLanguage, "内部で使用する東アジア言語", "Default ANSI encoding", ConfigType.ENUM, "JAPANESE",
            null, null, listOf("JAPANESE", "KOREAN", "CHINESE_HANS", "CHINESE_HANT"), "System"))
        put(67, meta(ConfigKey.SystemSaveInBinary, "セーブデータをバイナリ形式で保存する", "Use the binary format for saving data",
            ConfigType.BOOL, false, null, null, null, "System"))
        put(68, meta(ConfigKey.CompatiFuncArgAutoConvert, "ユーザー関数の引数に自動的にTOSTRを補完する",
            "Auto TOSTR conversion for user function arguments", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(69, meta(ConfigKey.CompatiFuncArgOptional, "ユーザー関数の全ての引数の省略を許可する",
            "Allow arguments omission for user functions", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(70, meta(ConfigKey.AllowLongInputByMouse, "ONEINPUT系命令でマウスによる2文字以上の入力を許可する",
            "Allow long input by mouse for ONEINPUT", ConfigType.BOOL, false, null, null, null, "Input"))
        put(71, meta(ConfigKey.CompatiCallEvent, "イベント関数のCALLを許可する", "Allow CALL on event functions",
            ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(72, meta(ConfigKey.SystemIgnoreTripleSymbol, "FORM中の三連記号を展開しない",
            "Do not process triple symbols inside FORM", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(73, meta(ConfigKey.CompatiSPChara, "SPキャラを使用する", "Allow SP characters", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(74, meta(ConfigKey.TimesNotRigorousCalculation, "TIMESの計算をeramakerにあわせる",
            "Imitate behavior for TIMES", ConfigType.BOOL, false, null, null, null, "Compatibility"))
        put(75, meta(ConfigKey.SystemNoTarget, "キャラクタ変数の引数を補完しない",
            "Do not auto-complete arguments for character variables", ConfigType.BOOL, false, null, null, null, "System"))
        put(76, meta(ConfigKey.SystemIgnoreStringSet, "文字列変数の代入に文字列式を強制する",
            "String variable assignment on valid with string expression", ConfigType.BOOL, false, null, null, null, "System"))

        // Replace block — codes 100-115
        put(100, meta(ConfigKey.MoneyLabel, "お金の単位", "Currency symbol", ConfigType.STR, "$", null, null, null, "Game"))
        put(101, meta(ConfigKey.MoneyFirst, "単位の位置", "Currency symbol position", ConfigType.BOOL, true, null, null, null, "Game"))
        put(102, meta(ConfigKey.LoadLabel, "起動時簡略表示", "Loading message", ConfigType.STR, "Now Loading...", null, null, null, "Game"))
        put(103, meta(ConfigKey.MaxShopItem, "販売アイテム数", "Max shop item storage", ConfigType.INT, 100, 1, 10000, null, "Game"))
        put(104, meta(ConfigKey.DrawLineString, "DRAWLINE文字", "DRAWLINE character", ConfigType.STR, "-", null, null, null, "Game"))
        put(105, meta(ConfigKey.BarChar1, "BAR文字1", "BAR character 1", ConfigType.STR, "*", null, null, null, "Game"))
        put(106, meta(ConfigKey.BarChar2, "BAR文字2", "BAR character 2", ConfigType.STR, ".", null, null, null, "Game"))
        put(107, meta(ConfigKey.TitleMenuString0, "システムメニュー0", "System menu 0", ConfigType.STR, "最初からはじめる", null, null, null, "Game"))
        put(108, meta(ConfigKey.TitleMenuString1, "システムメニュー1", "System menu 1", ConfigType.STR, "ロードしてはじめる", null, null, null, "Game"))
        put(109, meta(ConfigKey.ComAbleDefault, "COM_ABLE初期値", "Default COM_ABLE", ConfigType.INT, 1, 0, 100, null, "Game"))
        put(110, meta(ConfigKey.StainDefault, "汚れの初期値", "Default Stain", ConfigType.STR, listOf(0L, 0L, 2L, 1L, 8L), null, null, null, "Game"))
        put(111, meta(ConfigKey.TimeupLabel, "時間切れ表示", "Time up message", ConfigType.STR, "時間切れ", null, null, null, "Game"))
        put(112, meta(ConfigKey.ExpLvDef, "EXPLVの初期値", "Default EXPLV", ConfigType.STR,
            listOf(0L, 1L, 4L, 20L, 50L, 200L), null, null, null, "Game"))
        put(113, meta(ConfigKey.PalamLvDef, "PALAMLVの初期値", "Default PALAMLV", ConfigType.STR,
            listOf(0L, 100L, 500L, 3000L, 10000L, 30000L, 60000L, 100000L, 150000L, 250000L), null, null, null, "Game"))
        put(114, meta(ConfigKey.pbandDef, "PBANDの初期値", "Default PBAND", ConfigType.INT, 4, null, null, null, "Game"))
        put(115, meta(ConfigKey.RelationDef, "RELATIONの初期値", "Default RELATION", ConfigType.INT, 0, null, null, null, "Game"))

        put(162, meta(ConfigKey.UseKeyMacro, "キーボードマクロを使用する", "Use keyboard macros", ConfigType.BOOL, true, null, null, null, "Input"))

        // EE_UPDATECHECK
        put(163, meta(ConfigKey.ForbidUpdateCheck, "UPDATECHECKを許可しない", "Disallow UPDATECHECK", ConfigType.BOOL, false, null, null, null, "EE"))
        // EE_ERDConfig
        put(164, meta(ConfigKey.UseERD, "ERD機能を利用する", "Use ERD", ConfigType.BOOL, true, null, null, null, "EE"))
        // EE_ERDNAME
        put(165, meta(ConfigKey.VarsizeDimConfig, "VARSIZEの次元指定をERD機能に合わせる",
            "Imitate ERD to VARSIZE dimension specification", ConfigType.BOOL, false, null, null, null, "EE"))
        // EE_重複定義の確認
        put(166, meta(ConfigKey.CheckDuplicateIdentifier, "ERDで定義した識別子とローカル変数の重複を確認する",
            "Check duplicate ERD identifier and private variablea", ConfigType.BOOL, false, null, null, null, "EE"))
        // EE_行連結の改行コード置換
        put(167, meta(ConfigKey.ReplaceContinuationBR, "行連結の改行コードの置換文字列",
            "String of replacing new line code inside continuation", ConfigType.STR, "\" \"", null, null, null, "EE"))
        // EE_CALLSHARP注意
        put(168, meta(ConfigKey.PluginAvailableWarn, "外部プラグインが有効時に警告を表示する",
            "If available pllugins, Show warning", ConfigType.BOOL, true, null, null, null, "EE"))

        // EM_私家版_LoadText＆SaveText機能拡張
        put(200, meta(ConfigKey.ValidExtension, "LOADTEXTとSAVETEXTで使える拡張子",
            "Valid extensions for LOADTEXT and SAVETEXT", ConfigType.STR, listOf("txt"), null, null, null, "EM"))
        // EM_私家版_セーブ圧縮
        put(201, meta(ConfigKey.ZipSaveData, "セーブデータを圧縮して保存する", "Compress save data",
            ConfigType.BOOL, false, null, null, null, "EM"))

        // EmuEra-Rikaichan related settings
        put(250, meta(ConfigKey.RikaiEnabled, "Rikaichanを使用する", "Rikai- Enabled", ConfigType.BOOL, false, null, null, null, "Rikai"))
        put(251, meta(ConfigKey.RikaiFilename, "Rikaichanのファイルパス", "Rikai- Dictionary Filename",
            ConfigType.STR, "Emuera-Rikai-edict.txt-eucjp", null, null, null, "Rikai"))
        put(252, meta(ConfigKey.RikaiColorBack, "ポップアップの背景色", "Rikai- Back Color", ConfigType.INT, 0x00008B, null, null, null, "Rikai"))
        put(253, meta(ConfigKey.RikaiColorText, "ポップアップの文字色", "Rikai- Text Color", ConfigType.INT, 0xFFFFFF, null, null, null, "Rikai"))
        put(254, meta(ConfigKey.RikaiUseSeparateBoxes, "翻訳中の語句を強調表示する", "Rikai- Use Separate Boxes",
            ConfigType.BOOL, true, null, null, null, "Rikai"))

        put(255, meta(ConfigKey.Ctrl_Z_Enabled, "Ctrl-Zで元に戻す機能を有効にする", "Enable undo with ctrl-z",
            ConfigType.BOOL, false, null, null, null, "System"))

        // EM_私家版_Emuera多言語化改造
        put(256, meta(ConfigKey.EnglishConfigOutput, "CONFIGファイルの内容を英語で保存する",
            "Output English items in the config file", ConfigType.BOOL, false, null, null, null, "EM"))
        put(257, meta(ConfigKey.EmueraLang, "Emueraの表示言語", "Emuera interface language", ConfigType.STR, "", null, null, null, "EM"))

        // EM_私家版_Icon指定機能
        put(258, meta(ConfigKey.EmueraIcon, "Emueraのアイコンのパス", "Path to a custom window icon",
            ConfigType.STR, "", null, null, null, "EM"))

        // EE_AnchorのCB機能移植
        put(259, meta(ConfigKey.CBUseClipboard, "表示したテキストをクリップボードにコピーする",
            "Clipboard- Copy text to Clipboard during Game", ConfigType.BOOL, false, null, null, null, "Clipboard"))
        put(260, meta(ConfigKey.CBIgnoreTags, "テキスト中の<>タグを無視する",
            "Clipboard- ignore <> tags in text", ConfigType.BOOL, false, null, null, null, "Clipboard"))
        put(261, meta(ConfigKey.CBReplaceTags, "<>を次の文で置き換える", "Clipboard- Replace <> with this",
            ConfigType.STR, ".", null, null, null, "Clipboard"))
        put(262, meta(ConfigKey.CBNewLinesOnly, "新しい行のみコピーする", "Clipboard- Show new lines only",
            ConfigType.BOOL, true, null, null, null, "Clipboard"))
        put(263, meta(ConfigKey.CBClearBuffer, "画面のリフレッシュ時にクリップボードとバッファを消去する",
            "Clipboard- Clear Buffer when game clears screen", ConfigType.BOOL, false, null, null, null, "Clipboard"))
        put(264, meta(ConfigKey.CBTriggerLeftClick, "左クリックをトリガーにする", "Clipboard- LeftClick Trigger",
            ConfigType.BOOL, true, null, null, null, "Clipboard"))
        put(265, meta(ConfigKey.CBTriggerMiddleClick, "ホイールクリックをトリガーにする",
            "Clipboard- MiddleClick Trigger", ConfigType.BOOL, false, null, null, null, "Clipboard"))
        put(266, meta(ConfigKey.CBTriggerDoubleLeftClick, "ダブルクリックをトリガーにする",
            "Clipboard- Double Left Click Trigger", ConfigType.BOOL, false, null, null, null, "Clipboard"))
        put(267, meta(ConfigKey.CBTriggerAnyKeyWait, "WAITをトリガーにする",
            "Clipboard- AnyKey Wait Trigger ", ConfigType.BOOL, false, null, null, null, "Clipboard"))
        put(268, meta(ConfigKey.CBTriggerInputWait, "INPUTをトリガーにする", "Clipboard- Wait for Input Trigger",
            ConfigType.BOOL, true, null, null, null, "Clipboard"))
        put(269, meta(ConfigKey.CBMaxCB, "クリップボードに貼り付ける行数", "Clipboard- Length of Clipboard",
            ConfigType.INT, 25, 1, 1000, null, "Clipboard"))
        put(270, meta(ConfigKey.CBBufferSize, "総バッファサイズ", "Clipboard- Buffer Size", ConfigType.INT, 300, 1, 10000, null, "Clipboard"))
        put(271, meta(ConfigKey.CBScrollCount, "スクロールの行数", "Clipboard- Scrolled Lines per Key",
            ConfigType.INT, 5, 1, 100, null, "Clipboard"))
        put(272, meta(ConfigKey.CBMinTimer, "クリップボードの更新間隔(ミリ秒)", "Clipboard- min time between pastes",
            ConfigType.INT, 800, 0, 3600000, null, "Clipboard"))
    }

    private val byKeyMap = byCodeMap.values.associateBy { it.code }
    private val byKeyName = byCodeMap.values.associateBy { it.code.name.uppercase() }
    private val byNameJa = byCodeMap.values.associateBy { it.nameJa.lowercase() }
    private val byNameEn = byCodeMap.values.associateBy { it.nameEn.lowercase() }

    private fun meta(
        code: ConfigKey, nameJa: String, nameEn: String, type: ConfigType, default: Any?,
        min: Long?, max: Long?, enumValues: List<String>?, category: String
    ): ConfigKeyMetadata =
        ConfigKeyMetadata(code, nameJa, nameEn, type, default, min, max, enumValues, category)

    /** Number of registered keys — must equal Emuera's ConfigCode enum size (124). */
    val size: Int get() = byCodeMap.size

    /** Every registered key's metadata. */
    val all: List<ConfigKeyMetadata> get() = byCodeMap.values.toList()

    /** Lookup by Emuera ordinal code. */
    fun byCode(code: Int): ConfigKeyMetadata? = byCodeMap[code]

    /** Lookup by ConfigKey. */
    fun byKey(key: ConfigKey): ConfigKeyMetadata? = byKeyMap[key]

    /** Lookup by ConfigKey enum name (case-insensitive), e.g. "WINDOWX". */
    fun byKeyName(name: String): ConfigKeyMetadata? = byKeyName[name.uppercase()]

    /** Lookup by Japanese name (case-insensitive). */
    fun byNameJa(name: String): ConfigKeyMetadata? = byNameJa[name.lowercase()]

    /** Lookup by English name (case-insensitive). */
    fun byNameEn(name: String): ConfigKeyMetadata? = byNameEn[name.lowercase()]
}
