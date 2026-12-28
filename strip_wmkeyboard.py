#!/usr/bin/env python3
"""
strip_wmkeyboard.py

1) 只保留英文和中文（界面翻译、语言列表、键盘布局、词典数据）
2) 移除 设置 > Extensions 的全部功能
3) 移除在线工具、AI 和指定的其他工具, 删除相应源码
4) 权限只保留麦克风、照片、通知、传感器
5) 默认中文; librime 打进 APK

用法（在仓库根目录）:
    python3 strip_wmkeyboard.py --dry-run    # 只检查，不修改
    python3 strip_wmkeyboard.py              # 执行

任何一处源码匹配不上，脚本会报错并且什么都不改。请在原始源码上运行。
"""
import argparse
import json
import re
import shutil
import sys
from pathlib import Path

# ---------------------------------------------------------------- 配置

KEEP_UI_LANGS = {"en", "zh", "yue"}
# fancy 是花体字工具用的伪语言
KEEP_TYPING_LANGS = ("en", "zh", "yue", "fancy")

REMOVED_TOOLS = [
    # Extensions
    "GIF", "STICKER", "EMOJI_MIX", "OCR", "QR_SCAN", "DOC_SCAN", "HANDWRITING",
    "NOTES", "QUICK_NOTE", "VOCABULARY", "CALCULATOR", "UNIT_CONVERT", "CURRENCY",
    "WEB_SEARCH", "IMAGE_SEARCH", "WIKIPEDIA", "CAMERA", "GALLERY", "CALENDAR",
    "CLOCK", "PASSWORD_GEN", "QR_GEN", "TEXT_REPEAT", "TYPING_TEST", "READ_BACK",
    "LEARN_FROM_TEXT", "FIND_REPLACE", "MODES", "MEDIA_CONTROL", "APP_LAUNCHER",
    "WEATHER", "LOCATION", "FLASHLIGHT", "COMPASS", "LEVEL", "MOON_PHASE",
    "MUSIC_ID", "SPEED_TEST", "KDE_CONNECT", "SEND_FILES", "HOME_ASSISTANT",
    "REMOTE", "BROWSER",
    # 在线工具
    "TRANSLATE",
    # 之前要求的其余工具(含 create & convert、utilities)
    "SNIPPETS", "TODO", "TRACKPAD", "DICTIONARY", "SYMBOLS", "SCREENSHOT", "TIMESTAMP",
    "PLUGINS", "SYSTEM_BACK", "SYSTEM_HOME", "SYSTEM_RECENTS", "SYSTEM_NOTIFICATIONS",
    "SYSTEM_QUICK_SETTINGS",
    # 内置文件管理器 / Files / WM Pass / WM Chroma
    "FILES", "WM_PASS", "WM_CHROMA",
    # AI
    "AI", "AI_REPLY", "VOICE", "GRAMMAR",
]

REMOVED_ROOT_ROWS = ["voice", "ai", "extensions"]

# 这些设置页面的内容换成“直接返回”，页面代码随之变成无引用代码
STUB_ROUTES = [
    # AI / 语音
    '"voice"', '"ai"', '"ai_actions"', '"ai_reply_tones"', '"ai_history"',
    '"ai_memory"', '"ai_chat"', '"ai_chat/{conversationId}"',
    '"ai_action_edit/{actionId}"', "AI_BUILT_IN_TOOLS_ROUTE", '"ai_mcp"',
    '"ai_mcp_edit/{serverId}"', "SelectionMacroAiRoute", '"settings_assistant"',
    # Extensions
    "ExtensionsRoute", "ExtensionRoutePattern", '"sticker_packs"',
    "SIGNAL_STICKERS_ROUTE", "TELEGRAM_STICKERS_ROUTE", "WHATSAPP_STICKERS_ROUTE",
    '"clink_community/{itemId}"', '"telegram_pack/{setName}"',
    '"signal_pack/{packId}/{packKey}"', '"sticker_pack/{packId}"',
    '"sticker_pack/{packId}/add"', '"sticker_pack/{packId}/edit/{stickerId}"',
    '"$STICKER_GENERATOR_ROUTE?pack={pack}"', "STICKER_EDITOR_ROUTE",
    '"emoji/mixes"', '"dynamic_stickers"', '"dynamic_sticker_pack/{packId}"',
    '"dynamic_sticker_builder/{template}"', '"notes"', '"notes/edit/{noteId}"',
    '"notes/edit/{noteId}/add/{kind}"', '"notes/tags"', '"notes/trash"',
    '"vocab/packs"', '"vocab/lists"', '"vocab/list/{packId}"', '"vocab/review"',
    '"vocab/browse?pack={pack}"', '"vocab/word/{packId}/{word}"', '"clock"',
    '"modes"', '"mode_edit/{modeId}"', "MusicApps.ROUTE", "LauncherCombos.ROUTE",
    "LauncherAppIcons.ROUTE", "MUSIC_HISTORY_ROUTE", '"kdeconnect/devices"',
    '"send/instances"', '"send/history"', '"homeassistant/entities"',
    '"files/servers"', '"feature_libraries"',
]

DISABLE_COMPONENTS = [
    "AskAiActivity", "AskAiSelectionMenu", "TranslateSelectionMenu",
    "WmRecognitionService", "VoiceInputActivity", "AssistService",
    "AssistSessionService", "NoteShareAlias", "VideoGifShareAlias",
]

# ---------------------------------------------------------------- 框架

S = "core/settings/src/main/java/com/wasimaster/wmkeyboard/core/settings"
APP = "app/src/main/java/com/wasimaster/wmkeyboard/app"
LANG = "core/language/src/main/java/com/wasimaster/wmkeyboard/core"
IME = "feature/ime/src/main/java/com/wasimaster/wmkeyboard/ime"


class Plan:
    def __init__(self, root):
        self.root = root
        self.writes = {}
        self.deletes = []
        self.errors = []
        self.warnings = []

    def read(self, rel):
        if rel in self.writes:
            return self.writes[rel]
        p = self.root / rel
        if not p.is_file():
            self.errors.append(f"找不到文件: {rel}")
            return None
        return p.read_text(encoding="utf-8")

    def patch(self, rel, old, new):
        assert "[strip]" in new, new
        text = self.read(rel)
        if text is None or new in text:
            return
        n = text.count(old)
        if n != 1:
            self.errors.append(f"{rel}: 应匹配 1 处，实际 {n} 处:\n      {old.strip().splitlines()[0]}")
            return
        self.writes[rel] = text.replace(old, new)

    def delete(self, path):
        if path.exists():
            self.deletes.append(path)


# ---------------------------------------------------------------- Kotlin 扫描

def mask_kotlin(src):
    """把注释和字符串内容换成空格（长度不变），保留字符串模板里的代码。"""
    out = list(src)
    n = len(src)

    def blank(a, b):
        for k in range(a, min(b, n)):
            if out[k] != "\n":
                out[k] = " "

    def code(i, in_template):
        depth = 0
        while i < n:
            c = src[i]
            if src.startswith("//", i):
                j = src.find("\n", i)
                j = n if j < 0 else j
                blank(i, j)
                i = j
            elif src.startswith("/*", i):
                level, j = 1, i + 2
                while j < n and level:
                    if src.startswith("/*", j):
                        level, j = level + 1, j + 2
                    elif src.startswith("*/", j):
                        level, j = level - 1, j + 2
                    else:
                        j += 1
                blank(i, j)
                i = j
            elif src.startswith('"""', i):
                i = string(i + 3, True)
            elif c == '"':
                i = string(i + 1, False)
            elif c == "'":
                j = i + 1
                while j < n and src[j] != "'":
                    j += 2 if src[j] == "\\" else 1
                blank(i + 1, j)
                i = j + 1
            elif c == "{":
                depth += 1
                i += 1
            elif c == "}":
                if in_template and depth == 0:
                    return i + 1
                depth -= 1
                i += 1
            else:
                i += 1
        return i

    def string(i, raw):
        while i < n:
            if raw and src.startswith('"""', i):
                while src.startswith('""""', i):
                    i += 1
                return i + 3
            c = src[i]
            if not raw and c == '"':
                return i + 1
            if not raw and c == "\\":
                blank(i, i + 2)
                i += 2
            elif src.startswith("${", i):
                i = code(i + 2, True)
            elif c == "$":
                m = re.compile(r"\$[A-Za-z_]\w*").match(src, i)
                if m:
                    i = m.end()
                else:
                    blank(i, i + 1)
                    i += 1
            else:
                blank(i, i + 1)
                i += 1
        return i

    code(0, False)
    return "".join(out)


def match_pair(masked, start, open_ch, close_ch):
    depth = 0
    for i in range(start, len(masked)):
        if masked[i] == open_ch:
            depth += 1
        elif masked[i] == close_ch:
            depth -= 1
            if depth == 0:
                return i
    raise ValueError("括号不匹配")


def stub_routes(plan):
    rel = f"{APP}/MainActivity.kt"
    src = plan.read(rel)
    if src is None:
        return
    masked = mask_kotlin(src)
    found, edits = set(), []
    stub = "LaunchedEffect(Unit) { navController.popBackStack() } // [strip]"
    for m in re.finditer(r"\bcomposable\(", masked):
        close = match_pair(masked, m.end() - 1, "(", ")")
        args = src[m.end():close]
        first = re.match(r'\s*(?:route\s*=\s*)?("(?:[^"\\]|\\.)*"|[A-Za-z_][\w.]*)', args)
        if not first or first.group(1) not in STUB_ROUTES:
            continue
        found.add(first.group(1))
        brace = close + 1
        while masked[brace].isspace():
            brace += 1
        if masked[brace] != "{":
            plan.errors.append(f"MainActivity: {first.group(1)} 后面不是代码块")
            continue
        end = match_pair(masked, brace, "{", "}")
        if src[brace + 1:end].strip() == stub:
            continue
        line_start = src.rfind("\n", 0, m.start()) + 1
        indent = " " * (m.start() - line_start)
        edits.append((brace + 1, end, f"\n{indent}    {stub}\n{indent}"))
    for route in STUB_ROUTES:
        if route not in found:
            plan.errors.append(f"MainActivity: 找不到页面路由 {route}")
    for a, b, text in sorted(edits, reverse=True):
        src = src[:a] + text + src[b:]
    if edits:
        plan.writes[rel] = src


# ---------------------------------------------------------------- 语言

def remove_languages(plan):
    root = plan.root
    qualifier = re.compile(r"^values-(?:b\+)?([a-z]{2,3})(?:(?:-r|\+)[A-Za-z0-9]+)*(?:-.*)?$")
    for d in list(root.glob("*/src/*/res/values-*")) + list(root.glob("*/*/src/*/res/values-*")):
        m = qualifier.match(d.name)
        if m and m.group(1) != "car" and m.group(1) not in KEEP_UI_LANGS:
            plan.delete(d)

    assets = root / "app/src/main/assets"
    kept = 0
    for f in (assets / "layouts").glob("*.json"):
        lang = json.loads(f.read_text(encoding="utf-8")).get("layout", {}).get("langId", "")
        if lang.split("-")[0] in KEEP_TYPING_LANGS:
            kept += 1
        else:
            plan.delete(f)
    if not kept:
        plan.errors.append("布局过滤后一个都不剩，检查 assets/layouts 的格式")

    dic = assets / "dictionaries"
    for pattern in ("*_rom.tsv", "en_??.tsv", "ja_glide_counts.tsv", "jp_shinjitai_*.txt"):
        for f in dic.glob(pattern):
            plan.delete(f)
    for sub in ("offensive", "swearing"):
        for f in (dic / sub).glob("*.txt"):
            if f.stem not in KEEP_UI_LANGS:
                plan.delete(f)
    for name in ("avro", "varnam", "nikud", "input_methods"):
        plan.delete(assets / name)
    for name in ("arabic_hamza", "ethiopic_sera", "lao", "thai", "wakalito", "wakalito_ucsur"):
        plan.delete(assets / "sequence_rules" / f"{name}.json")
    plan.delete(root / "app/dictionaries-src/bn.txt")

    langs = ", ".join(f'"{x}"' for x in KEEP_TYPING_LANGS)
    reg = f"{LANG}/script/Language.kt"
    plan.patch(reg,
               "(handWritten + handWrittenMore + CorpusLanguages.all).map(::withOtherTables)",
               "(handWritten + handWrittenMore + CorpusLanguages.all)\n"
               "            .filter(::isKeptLanguage) /* [strip] */.map(::withOtherTables)")
    plan.patch(reg,
               "+ SamsungLanguages.all + RomanizedLanguages.all)\n",
               "+ SamsungLanguages.all + RomanizedLanguages.all)\n"
               "            .filter(::isKeptLanguage) // [strip]\n")
    plan.patch(reg,
               "    /** [lang] with the layouts the tables of layouts by language give it. */\n",
               "    // [strip]\n"
               "    private fun isKeptLanguage(lang: LanguageDef): Boolean =\n"
               f"        lang.id.substringBefore('-') in setOf({langs})\n\n"
               "    /** [lang] with the layouts the tables of layouts by language give it. */\n")
    plan.patch(f"{S}/SettingsRepository.kt",
               'listOf(LanguageRegistry.byId("en"), LanguageRegistry.byId("bn")),',
               'listOf(LanguageRegistry.byId("en")), // [strip]')
    plan.patch(f"{LANG}/layout/BuiltInLayouts.kt",
               "val defaultEnabledIds: List<String> = listOf(QWERTY_ID, AVRO_ID)",
               "val defaultEnabledIds: List<String> = listOf(QWERTY_ID) // [strip]")


# ---------------------------------------------------------------- 功能

def remove_tools(plan):
    rel = "core/common/src/main/java/com/wasimaster/wmkeyboard/core/settings/ToolbarTool.kt"
    text = plan.read(rel)
    if text is None:
        return
    enum = re.search(r"enum class ToolbarTool\b.*?\n}", mask_kotlin(text), re.S)
    if not enum:
        plan.errors.append("找不到 enum class ToolbarTool")
        return
    for name in REMOVED_TOOLS:
        if not re.search(rf"\b{name}\b", enum.group(0)):
            plan.errors.append(f"ToolbarTool 里没有 {name}")
    plan.patch(rel,
               "fun isSupportedTool(tool: ToolbarTool): Boolean = when {\n",
               "fun isSupportedTool(tool: ToolbarTool): Boolean = when {\n"
               "    isStrippedTool(tool) -> false // [strip]\n")
    text = plan.read(rel)
    cases = "".join(f"    ToolbarTool.{n},\n" for n in REMOVED_TOOLS)
    marker = "\n\n// [strip] Extensions, online tools and AI\n"
    updated = (text.split(marker)[0].rstrip("\n") + marker +
               "private fun isStrippedTool(tool: ToolbarTool): Boolean = when (tool) {\n"
               f"{cases}    -> true\n    else -> false\n}}\n")
    # 重新生成这一段，所以改了 REMOVED_TOOLS 再运行也会生效
    if updated != text:
        plan.writes[rel] = updated


def source_patches(plan):
    repo = f"{S}/SettingsRepository.kt"

    # Extensions 永远关闭
    plan.patch(f"{S}/Extensions.kt",
               "fun KeyboardSettings.extensionsResolved(): Set<Extension> = appUi.extensions ?: Extension.All",
               "fun KeyboardSettings.extensionsResolved(): Set<Extension> = emptySet() // [strip]")
    plan.patch(repo,
               "                    val bundles = p[EXTENSIONS_ENABLED]?.let(Extension::decode) ?: Extension.All\n"
               "                    tools.filter(bundles::allows)\n",
               "                    val bundles = emptySet<Extension>() // [strip]\n"
               "                    tools.filter { bundles.allows(it) && isSupportedTool(it) }\n")
    plan.patch(f"{APP}/ExtensionsScreen.kt",
               "internal val LocalExtensions = compositionLocalOf { Extension.All }",
               "internal val LocalExtensions = compositionLocalOf<Set<Extension>> { emptySet() } // [strip]")

    # 设置搜索里不再出现这些页面
    screen = f"{APP}/ExtensionsScreen.kt"
    plan.patch(screen,
               "    else filter { entry ->\n        extensionRedirect(entry.route, enabled) == null &&\n",
               "    else filter { entry ->\n        !isStrippedRoute(entry.route) && // [strip]\n"
               "        extensionRedirect(entry.route, enabled) == null &&\n")
    text = plan.read(screen)
    if text is not None and "private fun isStrippedRoute" not in text:
        plan.writes[screen] = (text.rstrip("\n") +
                               "\n\n// [strip]\n"
                               "private fun isStrippedRoute(route: String): Boolean =\n"
                               '    route == "ai" || route.startsWith("ai_") || route == "voice" ||\n'
                               '        route == "extensions" || route.startsWith("extension/") ||\n'
                               '        route == "feature_libraries" || route.startsWith("files/")\n')

    # 首页入口
    entries = f"{APP}/RootEntries.kt"
    for route in REMOVED_ROOT_ROWS:
        text = plan.read(entries)
        if text is None or f"// [strip] removed: {route}\n" in text:
            continue
        pattern = rf'    RootEntry\(\n        "{route}",.*?\n    \),\n'
        new, n = re.subn(pattern, f"    // [strip] removed: {route}\n", text, flags=re.S)
        if n != 1:
            plan.errors.append(f"RootEntries: 找不到入口 {route}")
        else:
            plan.writes[entries] = new
    plan.patch(f"{APP}/MainActivity.kt",
               "        item {\n"
               "            NavRow(R.string.extensions_title, stringResource(R.string.extensions_subtitle), route = ExtensionsRoute) {\n"
               "                onNavigate(ExtensionsRoute)\n"
               "            }\n"
               "        }\n",
               "        // [strip] Extensions row removed\n")

    # AI / 语音的自动行为一律关闭（包括旧备份里打开过的）
    for key, pref, default in [
        ("selectionMenu", "AI_SELECTION_MENU", "defaults.ai.selectionMenu"),
        ("assistant", "AI_ASSISTANT", "defaults.ai.assistant"),
        ("assistantVoice", "AI_ASSISTANT_VOICE", "defaults.ai.assistantVoice"),
        ("stripSuggest", "AI_STRIP_SUGGEST", "defaults.ai.stripSuggest"),
        ("stripSuggestChat", "AI_STRIP_SUGGEST_CHAT", "defaults.ai.stripSuggestChat"),
        ("catchScreenshots", "AI_REPLY_CATCH_SCREENSHOTS", "defaults.ai.reply.catchScreenshots"),
        ("systemInput", "VOICE_SYSTEM_INPUT", "defaults.voiceBar.systemInput"),
        ("settingsAssistant", "SETTINGS_ASSISTANT", "defaults.appUi.settingsAssistant"),
    ]:
        plan.patch(repo, f"{key} = p[{pref}] ?: {default},", f"{key} = false, // [strip]")
    plan.patch(repo,
               "semanticSearch = SemanticSearchPrefs.read(p, defaults.semanticSearch),",
               "semanticSearch = SemanticSearchSettings(), // [strip]")

    service = f"{IME}/WMKeyboardService.kt"
    for fn in ("startVoice", "openVoiceSession", "toggleVoiceStrip", "toggleVoiceBar"):
        head = f"    private fun {fn}() {{\n"
        plan.patch(service, head, head + "        if (!isSupportedTool(ToolbarTool.VOICE)) return // [strip]\n")

    for gradle in ("core/config/build.gradle.kts", "app/build.gradle.kts"):
        plan.patch(gradle,
                   'buildConfigField("Boolean", "ENABLE_LOCAL_LLM", "true")',
                   'buildConfigField("Boolean", "ENABLE_LOCAL_LLM", "false") // [strip]')

    plan.patch(f"{APP}/OnboardingDiscover.kt",
               "Chips, Modes, Hotwords,", "Chips, /* [strip] */ Hotwords,")
    plan.patch("core/tools/src/main/java/com/wasimaster/wmkeyboard/core/clock/ClockAppEntry.kt",
               "val wanted = !hasOtherClockApp(context)",
               "val wanted = false // [strip]")
    plan.patch("core/common/src/main/java/com/wasimaster/wmkeyboard/core/util/VideoGifShareAlias.kt",
               "    fun sync(context: Context, on: Boolean) {\n",
               "    fun sync(context: Context, @Suppress(\"UNUSED_PARAMETER\") requested: Boolean) {\n"
               "        val on = false // [strip]\n")


def extra_patches(plan):
    repo = f"{S}/SettingsRepository.kt"
    layout = f"{LANG}/layout/BuiltInLayouts.kt"

    # 默认中文(拼音) + 英文
    plan.patch(layout, "val defaultEnabledIds: List<String> = listOf(QWERTY_ID) // [strip]",
               "val defaultEnabledIds: List<String> = listOf(AssetLayouts.ZH_PINYIN_ID, QWERTY_ID) // [strip]")
    plan.patch(repo, 'listOf(LanguageRegistry.byId("en")), // [strip]',
               'listOf(LanguageRegistry.byId("zh"), LanguageRegistry.byId("en")), // [strip]')
    plan.patch(f"{LANG}/script/LanguageSuggestions.kt",
               "        val languages = LinkedHashSet<String>()\n        for (tag in signals.systemLocales) {\n",
               "        val languages = LinkedHashSet<String>()\n        languages += \"zh\" // [strip]\n"
               "        for (tag in signals.systemLocales) {\n")

    # “用其他应用选择图片”
    plan.patch(repo, "pickPicturesWithApps = p[SETTINGS_PICK_PICTURES_WITH_APPS] ?: defaults.appUi.pickPicturesWithApps,",
               "pickPicturesWithApps = false, // [strip]")
    screen = f"{APP}/AccessibilityScreens.kt"
    text = plan.read(screen)
    if text is not None and "// [strip] picker" not in text:
        new, n = re.subn(r"        item\(level = SettingLevel\.STANDARD\) \{\n            ToggleSetting\(\n"
                         r"                R\.string\.picture_pick_apps_title,.*?\n        \}\n",
                         "        // [strip] picker\n", text, flags=re.S)
        if n != 1:
            plan.errors.append("AccessibilityScreens: 找不到“用其他应用选择图片”开关")
        plan.writes[screen] = new
    plan.patch(f"{APP}/SettingsSearch.kt",
               "        access(R.string.picture_pick_apps_title, R.string.picture_pick_apps_subtitle),\n",
               "        // [strip] picker\n")
    plan.patch(f"{APP}/SettingsSearchKeywords.kt",
               "    put(R.string.picture_pick_apps_title, R.string.search_kw_picture_pick_apps)\n",
               "    // [strip] picker\n")
    main = f"{APP}/MainActivity.kt"
    plan.patch(main, "    SideEffect { PicturePicks.withApps = settings.appUi.pickPicturesWithApps }\n",
               "    // [strip] picker\n")
    plan.patch(main, "    val withApps = settings.watch { it.appUi.pickPicturesWithApps }\n"
                     "    SideEffect { PicturePicks.withApps = withApps }\n",
               "    // [strip] picker (live settings)\n")
    picks = f"{APP}/PicturePicks.kt"
    for count in ("1", "max"):
        plan.patch(picks, f"return PicturePicks.appsIntent(context, {count}) ?: photoPicker",
                   f"return photoPicker // [strip] {count}")

    # Feature libraries 的界面
    plan.patch(f"{APP}/FeatureLibrariesScreen.kt", "val offered: Boolean get() = rows.isNotEmpty()",
               "val offered: Boolean get() = false // [strip]")
    plan.patch(f"{APP}/PrivacyVoiceClipboardScreens.kt",
               "        item(visible = FeatureLibraryList.offered, waitsOnSetting = false) { FeatureLibrariesNavRow() }\n"
               "        item { FeatureLibrariesRows() }\n",
               "        // [strip] feature libraries\n")
    plan.patch(f"{APP}/storage/StorageScreen.kt",
               "    if (FeatureLibraryList.offered) SettingsGroup { item { FeatureLibrariesNavRow() } }\n",
               "    // [strip] feature libraries\n")

    # librime 打进 APK(原来要作为 feature library 另外下载/导入)
    gates_rel = "native/gates.json"
    text = plan.read(gates_rel)
    if text is not None:
        data = json.loads(text)
        gate = next((g for g in data["gates"] if g["id"] == "rime"), None)
        if gate is None:
            plan.errors.append("gates.json 里没有 rime")
        elif gate.get("libraries"):
            data["base"] += gate.pop("libraries")
            plan.writes[gates_rel] = json.dumps(data, indent=2, ensure_ascii=False) + "\n"

    # 没有 VIBRATE / USE_BIOMETRIC 权限时不能让 App 崩溃
    haptic = "core/feedback/src/main/java/com/wasimaster/wmkeyboard/core/feedback/HapticPlayer.kt"
    text = plan.read(haptic)
    if text is not None and "// [strip]" not in text:
        masked = mask_kotlin(text)
        spans = [(m.start(), match_pair(masked, m.end() - 1, "(", ")") + 1)
                 for m in re.finditer(r"\bvibrator\.vibrate\(", masked)]
        if not spans:
            plan.errors.append("HapticPlayer: 找不到 vibrator.vibrate")
        for a, b in reversed(spans):
            text = text[:a] + "runCatching { " + text[a:b] + " } /* [strip] */" + text[b:]
        plan.writes[haptic] = text
    lock = f"{APP}/lock/BiometricAppLock.kt"
    plan.patch(lock, "when (biometricManager.canAuthenticate(authenticators)) {",
               "when (runCatching { biometricManager.canAuthenticate(authenticators) } // [strip]\n"
               "            .getOrDefault(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE)) {")
    plan.patch(lock, "prompt.authenticate(promptInfo(sheet))",
               "runCatching { prompt.authenticate(promptInfo(sheet)) } // [strip]")


def permission_guards(plan):
    # 其余网络查询上游已有 runCatching; 这两处没有
    plan.patch("core/settings/src/main/java/com/wasimaster/wmkeyboard/core/settings/sync/SyncRunner.kt",
               "return cm.isActiveNetworkMetered || cm.activeNetwork == null",
               "return runCatching { cm.isActiveNetworkMetered || cm.activeNetwork == null }.getOrDefault(true) // [strip]")
    plan.patch(f"{APP}/FeedbackShortcuts.kt",
               "                        activity.registerScreenCaptureCallback(activity.mainExecutor, callback)\n"
               "                        registered = true\n",
               "                        registered = runCatching { // [strip]\n"
               "                            activity.registerScreenCaptureCallback(activity.mainExecutor, callback)\n"
               "                        }.isSuccess\n")


def disable_components(plan):
    rel = "app/src/main/AndroidManifest.xml"
    text = plan.read(rel)
    if text is None:
        return
    original = text
    for name in DISABLE_COMPONENTS:
        tag = re.compile(
            rf'<(?:activity|activity-alias|service)\b(?:[^<>"]|"[^"]*")*?'
            rf'android:name="(?:[\w.]*\.)?{name}"(?:[^<>"]|"[^"]*")*?/?>')
        m = tag.search(text)
        if not m:
            plan.warnings.append(f"Manifest 里没有组件 {name}，跳过")
            continue
        element = m.group(0)
        if "android:enabled=" in element:
            new = re.sub(r'android:enabled="[^"]*"', 'android:enabled="false"', element)
        else:
            new = re.sub(r"(?=(\s*/?>)$)", '\n            android:enabled="false"', element, count=1)
        text = text[:m.start()] + new + text[m.end():]
    if text != original:
        plan.writes[rel] = text


# ---------------------------------------------------------------- 删除功能源码
#
# 做法: 按缩进把全部 Kotlin 切成声明; 把对功能函数的调用换成 Unit;
# 再做可达性分析, 删掉“原来用得到、现在用不到”的声明, 以及功能文件里所有用不到的声明。
# 仍被引用的声明一律保留。

FEATURE_FILE = re.compile(
    r"^(Ai(?=[A-Z])|Llm|LocalLlm|Mcp|Voice|Whisper|Vosk|Sherpa|Parakeet|Kokoro|Speech|Dictation|ImageGen|"
    r"Translat|Bergamot|Gif|Klipy|Giphy|Tenor|Sticker|DynamicSticker|Telegram|Signal|Whats[Aa]pp|"
    r"EmojiMix|Ocr|Qr|DocScan|DocumentScan|Barcode|Scanner|Handwriting|Note(?=[A-Z]|s)|QuickNote|Vocab|"
    r"Calculator|UnitConv|Currency|WebSearch|ImageSearch|Wikipedia|Wiki(?=[A-Z])|Camera|Gallery|Calendar|"
    r"Clock|Password(?=Gen)|TextRepeat|TypingTest|ReadBack|ReadAloud|LearnFromText|FindReplace|"
    r"Mode(?=s|Panel|Screen|Edit)|MediaControl|Media(?=Panel|Tool)|AppLauncher|Launcher(?!Name)|Weather|Location|"
    r"Flashlight|Torch|Compass|Level(?=Panel|Tool|Screen)|Moon|MusicId|Music|SpeedTest|KdeConnect|"
    r"Kde(?=[A-Z])|Send(?=Files|Panel|Screen|Settings|Share|Nearby|History|Instances|Pick|Action)|LocalSend|"
    r"HomeAssistant|Remote(?=Adapters|Controller|Discovery|InputMath|Lan|Models|Panel|Session|Store|ToolSettings)|Browser|Grammar|Harper|Trackpad|Snippet|Todo|"
    r"Dictionary(?=Panel|Tool|Lookup)|Screenshot(?=Panel|Tool)|Timestamp|Plugin|Symbols(?=Panel|Tool)|"
    r"SmartHome|SettingsAssistant|Lookup|FileManager|FilesServers|FilesTool|FilesPermission|FileTreePick|"
    r"Wmpass|WmPass|WmChroma|Chroma(?=Panel|Wire|Controller|Bridge)|FeatureLibrar|PicturePick)")
FEATURE_PATH = re.compile(r"/(ime/files|ui/files|wmpass|wmchroma)/")

# 功能关键词: 只有名字本身指向功能的函数才会被切掉, 通用组件即使放在功能文件里也不动
CUT_NAME = re.compile(
    r"Ai(?=[A-Z]|$)|^ai[A-Z]|[Vv]oice|[Ww]hisper|[Dd]ictation|[Tt]ranslat|[Gg]if|[Ss]ticker|[Ee]mojiMix|"
    r"Ocr|^ocr|Qr|DocScan|[Hh]andwriting|Note(?=[A-Z]|s$|s[A-Z])|^note[s][A-Z]|[Vv]ocab|Calculator|Currency|"
    r"WebSearch|ImageSearch|Wikipedia|Camera|Gallery|Calendar|Clock|[Kk]de|Send|HomeAssistant|SmartHome|"
    r"SpeedTest|Browser|[Gg]rammar|Trackpad|[Ss]nippet|[Tt]odo|Music|Weather|Flashlight|Compass|[Pp]lugin|"
    r"TypingTest|FindReplace|ReadBack|Llm|Launcher|MediaControl|RemotePanel|RemoteTool|RemoteControl|Location|Dictionary|Lookup|"
    r"WmPass|WmChroma|Chroma|FileManager|FileTool|FeatureLibrar")
# 功能文件之外的小写函数, 只按这些更明确的词匹配
ACTION_NAME = re.compile(
    r"[a-z](?:Ai(?=[A-Z]|$)|Voice|Dictation|Whisper|Translat|Gif|Sticker|EmojiMix|Ocr|Handwriting|Vocab|"
    r"Calculator|Currency|WebSearch|ImageSearch|Wikipedia|Camera|Calendar|KdeConnect|HomeAssistant|SpeedTest|"
    r"Grammar|Trackpad|Snippet|Todo|Music|Weather|Flashlight|Plugin|FindReplace|Llm|SmartHome|Note(?=[A-Z]|s$)|"
    r"WmPass|Chroma|FileManager|FileTool)|"
    r"^(?:voice|translate|gif|sticker|emojiMix|handwriting|vocab|grammar|snippet|todo|plugin|ai)[A-Z]")

_MODS = (r"(?:public|private|internal|protected|override|open|abstract|final|sealed|data|enum|annotation|"
         r"inner|value|inline|suspend|operator|infix|external|tailrec|const|lateinit|actual|expect|companion|"
         r"fun(?=\s+interface))")
_ANN = r"(?:@[\w.:]+(?:\([^()]*(?:\([^()]*\))?[^()]*\))?)"
DECL = re.compile(rf"^(?P<pre>(?:{_ANN}\s+|{_MODS}\s+)*)(?P<kw>fun|val|var|class|interface|object|typealias)\b\s*(?P<rest>.*)$")
IDENT = re.compile(r"[A-Za-z_]\w*")
_CONT = ("}", ")", "]", "{", ":", "->", ".", "?:", "?.", "=", "&&", "||", "+", "-", '"')


class Node:
    def __init__(self, name, kind, a, b, file, parent, flags):
        self.name, self.kind, self.a, self.b = name, kind, a, b
        self.file, self.parent, self.flags = file, parent, flags
        self.kids, self.refs = [], set()

    def key(self):
        return (self.file.path, self.kind, self.name, self.parent.name if self.parent else "")

    def fqn(self):
        chain, n = [], self
        while n:
            chain.append(n.name)
            n = n.parent
        return ".".join([self.file.pkg] + chain[::-1])


def _decl_name(kw, rest):
    if kw in ("fun", "val", "var"):
        r = rest
        if r.startswith("<"):
            depth = 0
            for i, c in enumerate(r):
                if c == "<":
                    depth += 1
                elif c == ">" and r[i - 1] != "-":
                    depth -= 1
                    if depth == 0:
                        r = r[i + 1:].lstrip()
                        break
        if r.startswith("("):
            return None
        prev = None
        while prev != r:
            prev, r = r, re.sub(r"<[^<>()]*>", "", r)
        head = re.split(r"[(:={]|\bby\b", r)[0].strip()
        m = IDENT.match(head.split(".")[-1].strip().strip("`?")) if head else None
        return m.group(0) if m else None
    m = IDENT.match(rest.strip("` "))
    return m.group(0) if m else "Companion"


class KtFile:
    def __init__(self, path, text):
        self.path, self.text = path, text
        self.feature = bool(FEATURE_FILE.match(path.stem) or FEATURE_PATH.search(path.as_posix()))
        self.lines = text.split("\n")
        self.masked = mask_kotlin(text)
        self.m = self.masked.split("\n")
        p = re.search(r"^package\s+([\w.]+)", text, re.M)
        self.pkg = p.group(1) if p else ""
        self.imports, self.wild = {}, []
        for m in re.finditer(r"^import\s+([\w.`]+)(\.\*)?(?:\s+as\s+(\w+))?", text, re.M):
            if m.group(2):
                self.wild.append(m.group(1))
            else:
                self.imports[m.group(3) or m.group(1).split(".")[-1]] = m.group(1)
        self.top = self._parse(0, len(self.m), 0, None)
        for n in self.walk():
            self._collect(n)

    def walk(self):
        stack = list(self.top)
        while stack:
            n = stack.pop()
            yield n
            stack.extend(n.kids)

    def _indent(self, i):
        return len(self.m[i]) - len(self.m[i].lstrip(" "))

    def _parse(self, lo, hi, indent, parent):
        out, i, pending = [], lo, None
        while i < hi:
            st = self.m[i].strip()
            if not st or self._indent(i) != indent:
                i += 1
                continue
            d = DECL.match(st)
            if not d:
                if st.startswith("@"):
                    pending = i if pending is None else pending
                elif not st.startswith((")", "]")):
                    pending = None
                i += 1
                continue
            start = i if pending is None else pending
            pending = None
            j, last = i + 1, i
            depth = sum(self._depth(k) for k in range(start, i + 1))
            while j < hi:
                sj = self.m[j].strip()
                if sj:
                    ij = self._indent(j)
                    # 括号还没闭合时, 即使这一行缩进异常也仍属于当前声明
                    if not (depth > 0 or ij > indent or (ij == indent and sj.startswith(_CONT))):
                        break
                    last = j
                    depth += self._depth(j)
                j += 1
            kw, pre = d.group("kw"), d.group("pre")
            name = _decl_name(kw, d.group("rest"))
            if name:
                flags = {w for w in ("override", "operator", "external", "companion", "private", "abstract", "open", "sealed")
                         if re.search(rf"\b{w}\b", pre)}
                # JNI、WebView 脚本、反射调用的成员, 按名字查不到引用, 一律保留
                if re.search(r"@(?:Jvm\w+|Keep|JavascriptInterface)\b", "\n".join(self.m[start:i + 1])):
                    flags.add("external")
                if kw == "interface" and re.search(r"\bfun\b", pre):
                    flags.add("funinterface")
                node = Node(name, kw, start, last + 1, self, parent, flags)
                if kw in ("class", "interface", "object"):
                    body = self._body(i, last + 1)
                    if body:
                        node.kids = self._parse(body, last + 1, indent + 4, node)
                out.append(node)
            i = last + 1
        return out

    def _depth(self, i):
        line = self.m[i]
        return sum(line.count(c) for c in "({[") - sum(line.count(c) for c in ")}]")

    def orphan_refs(self):
        covered = set()
        for n in self.top:
            covered.update(range(n.a, n.b))
        out = set()
        for i, line in enumerate(self.m):
            if i not in covered and not line.startswith(("import ", "package ")):
                out.update(IDENT.findall(line))
        return out

    def _body(self, i, end):
        depth = 0
        for k in range(i, end):
            for c in self.m[k]:
                if c in "([":
                    depth += 1
                elif c in ")]":
                    depth -= 1
                elif c == "{" and depth == 0:
                    return k + 1
        return None

    def _collect(self, node):
        skip = set()
        for k in node.kids:
            skip.update(range(k.a, k.b))
        ids = set()
        for i in range(node.a, node.b):
            if i not in skip:
                ids.update(IDENT.findall(self.m[i]))
        for w in list(ids):
            if w in self.imports:
                ids.update(self.imports[w].split("."))
        ids.update(q.split(".")[-1] for q in self.wild)
        node.refs = ids


def mark_live(files, roots):
    byname = {}
    for f in files:
        for n in f.walk():
            byname.setdefault(n.name, []).append(n)
    live, seen, work = set(), set(), []
    overridden = {name for name, ns in byname.items() if any("override" in n.flags for n in ns)}

    def add(n):
        if n not in live and (n.parent is None or n.parent in live):
            live.add(n)
            work.append(n)

    def ref(name):
        if name not in seen:
            seen.add(name)
            for n in byname.get(name, ()):
                add(n)

    roots = set(roots)
    for f in files:
        roots |= f.orphan_refs()
    for name in roots:
        ref(name)
    while work:
        n = work.pop()
        for w in n.refs:
            ref(w)
        for k in n.kids:
            if k.flags & {"override", "operator", "external", "companion"} or "funinterface" in n.flags:
                if "override" in k.flags:
                    ref(k.name)
                add(k)
            elif k.name in seen or (k.name in overridden and (
                    n.kind == "interface" or (n.flags | k.flags) & {"abstract", "open", "sealed"})):
                ref(k.name)  # 有人 override 的基类声明要保留, 连同它用到的东西
                add(k)
    return live


def _is_unit_fun(n):
    if n.kind != "fun":
        return False
    text = "\n".join(n.file.m[n.a:n.b])
    m = re.search(rf"\bfun\b[^={{\n]*?\b{re.escape(n.name)}\s*\(", text)
    if not m:
        return False
    close = match_pair(text, m.end() - 1, "(", ")")
    return text[close + 1:].lstrip().startswith("{")


def _is_extension(n):
    text = "\n".join(n.file.m[n.a:n.b])
    return bool(re.search(rf"\bfun\b[^=({{\n]*\.\s*{re.escape(n.name)}\s*\(", text))


def _call_span(masked, start, name_end):
    """把 name(...) 或 a.b.name(...) 的范围找出来; 后面还有链式调用时返回 None。"""
    k = name_end
    while k < len(masked) and masked[k] in " \t":
        k += 1
    if k >= len(masked) or masked[k] != "(":
        return None
    try:
        end = match_pair(masked, k, "(", ")")
        j = end + 1
        while j < len(masked) and masked[j] in " \t":
            j += 1
        if j < len(masked) and masked[j] == "{":
            end = match_pair(masked, j, "{", "}")
    except ValueError:
        return None
    end += 1
    if masked[end:end + 120].lstrip().startswith((".", "?.", "?:", "{", "!!", "[")):
        return None
    cs = start
    while True:
        m = re.search(r"\b[A-Za-z_]\w*\s*(?:\?\.|\.)$", masked[max(0, cs - 80):cs])
        if not m:
            break
        cs -= len(m.group(0))
    if re.search(r"(::|\.|\bfun\s+(?:<[^>]*>\s*)?(?:[\w.?<>]+\.)?)\s*$", masked[max(0, cs - 60):cs]):
        return None
    return cs, end


def _returns_boolean(n):
    if n.kind != "fun":
        return False
    text = "\n".join(n.file.m[n.a:n.b])
    m = re.search(rf"\bfun\b[^={{\n]*?\b{re.escape(n.name)}\s*\(", text)
    if not m:
        return False
    close = match_pair(text, m.end() - 1, "(", ")")
    return bool(re.match(r"\s*:\s*Boolean\b(?!\?)", text[close + 1:]))


def _default_instance(owner, prop, byname):
    """owner.prop 的类型如果所有构造参数都有默认值, 返回 `包名.类型()`。"""
    for k in owner.kids:
        if k.name != prop:
            continue
        text = "\n".join(k.file.m[k.a:k.b])
        m = re.search(rf"\bval\s+{prop}\s*(?::\s*(\w+)|=\s*(\w+)\()", text)
        if not m:
            return None
        types = [t for t in byname.get(m.group(1) or m.group(2), ()) if t.kind == "class" and t.parent is None]
        if len(types) != 1:
            return None
        t = types[0]
        head = "\n".join(t.file.m[t.a:t.b])
        open_at = head.find("(", head.find("class "))
        if open_at < 0:
            return None
        params = head[open_at + 1:match_pair(head, open_at, "(", ")")]
        depth, start, parts = 0, 0, []
        for i, c in enumerate(params):
            if c in "([{<" and not (c == "<" and params[i - 1] == " "):
                depth += 1
            elif c in ")]}>" and not (c == ">" and params[i - 1] in "- "):
                depth -= 1
            elif c == "," and depth == 0:
                parts.append(params[start:i])
                start = i + 1
        parts.append(params[start:])
        if all("=" in part for part in parts if part.strip()):
            return f"{t.fqn()}()"
    return None


def _const_value(owner, name):
    """功能类里的 `const val NAME = 数字` 直接内联。"""
    stack = list(owner.kids)
    while stack:
        k = stack.pop()
        if k.name == "Companion":
            stack.extend(k.kids)
        elif k.name == name:
            m = re.match(rf"\s*(?:(?:internal|public)\s+)?const\s+val\s+{name}\s*(?::\s*\w+\s*)?=\s*([0-9][0-9_]*L?)\s*$",
                         k.file.lines[k.a if k.b - k.a == 1 else k.b - 1])
            return m.group(1) if m else None
    return None


def _unused_delegates(f, live, feature_classes):
    """`private val x by d`(d 是功能控制器的 lazy)如果在留下来的代码里没有直接引用, 返回这两个声明。
    `a.x` 和具名参数 `x =` 指的是别的东西, 不算引用。"""
    nodes = {n.name: n for n in f.walk()}
    offsets = [0]
    for line in f.m:
        offsets.append(offsets[-1] + len(line) + 1)
    out = set()
    gone = None
    for m in re.finditer(r"\bprivate\s+val\s+(\w+)\s+by\s+(\w+)", f.masked):
        prop, delegate = nodes.get(m.group(1)), nodes.get(m.group(2))
        if prop is None or delegate is None or not (delegate.refs & feature_classes):
            continue
        if gone is None:
            gone = [(offsets[n.a], offsets[n.b]) for n in f.walk() if n not in live]
        skip = gone + [(offsets[n.a], offsets[n.b]) for n in (prop, delegate)]
        names = f"(?:{prop.name}|{delegate.name})"
        uses = re.finditer(rf"(?<![.\w]){names}\b(?!\s*=(?!=))|\bthis\.{names}\b", f.masked)
        if all(any(a <= u.start() < b for a, b in skip) for u in uses):
            out |= {prop, delegate}
    return out


def cut_calls(files):
    """返回 {path: 新文本}: 非功能文件里对功能函数的调用换成 Unit。"""
    byname = {}
    for f in files:
        for n in f.walk():
            byname.setdefault(n.name, []).append(n)
    unit = {name: ns for name, ns in byname.items() if all(_is_unit_fun(x) for x in ns)}
    classes = {n.name: n for f in files if f.feature for n in f.walk()
               if n.kind in ("class", "object", "interface") and n.name != "Companion"
               and all(x.file.feature for x in byname[n.name])}
    methods = {c: {k.name for k in n.kids if _is_unit_fun(k)} - {k.name for k in n.kids if not _is_unit_fun(k)}
               for c, n in classes.items()}
    booleans = {c: {k.name for k in n.kids if _returns_boolean(k)} - {k.name for k in n.kids if not _returns_boolean(k)}
                for c, n in classes.items()}
    flags = {c: {k.name for k in n.kids if k.kind in ("val", "var") and re.search(
                 rf"\b{k.name}\s*:\s*Boolean\b(?!\?)", k.file.m[k.a] + " ".join(k.file.m[k.a:k.a + 3]))}
             for c, n in classes.items()}
    no_arg = {c: {k.name for k in n.kids if _is_unit_fun(k) and re.search(
                  rf"\b{k.name}\s*\(\s*\)", "\n".join(k.file.m[k.a:k.b]))}
              for c, n in classes.items()}
    tools = "|".join(REMOVED_TOOLS)
    branch = re.compile(rf"^[ \t]*(?:ToolbarTool\.(?:{tools})\b\s*,\s*)*ToolbarTool\.(?:{tools})\b\s*->[ \t]*", re.M)
    out = {}
    for f in files:
        if f.feature:
            continue
        masked, spans = f.masked, []
        # 1) 功能文件的顶层函数(同包或显式 import), 以及本文件里名字指向功能的函数
        targets, qualified = set(), set()
        for name in set(re.findall(r"\b([A-Za-z_]\w*)\s*\(", masked)):
            ns = unit.get(name)
            if not ns:
                continue
            tops = [x for x in ns if x.parent is None and not _is_extension(x)]
            # 用全限定名调用功能界面的写法
            fq = {x.fqn() for x in tops if x.file.feature and CUT_NAME.search(name)}
            if fq and all(x.file.feature for x in ns):
                qualified |= fq
            visible = tops and len(tops) == len(ns) and any(
                (x.file.pkg == f.pkg and name not in f.imports) or f.imports.get(name) == x.fqn() for x in tops)
            if visible and all(x.file.feature for x in ns):
                if CUT_NAME.search(name):
                    targets.add(name)
            elif name[0].islower() and ACTION_NAME.search(name) \
                    and any(x.file is f and not _is_extension(x) for x in ns):
                targets.add(name)
        names = targets | {q.rsplit(".", 1)[1] for q in qualified}
        if names:
            for m in re.finditer(r"\b(" + "|".join(sorted(names)) + r")\b(?=\s*\()", masked):
                span = _call_span(masked, m.start(), m.end())
                if not span:
                    continue
                chain = re.sub(r"\s+", "", masked[span[0]:m.start()])
                if (chain in ("", "this.") and m.group(1) in targets) or chain + m.group(1) in qualified:
                    spans.append(span)
        # 2) 类型是功能类的对象上的方法
        recv = {}
        for m in re.finditer(r"\b(?:val|var)\s+(\w+)\s*(?::\s*(?:com(?:\.\w+)+\.)??([A-Z]\w*)|(?:by\s+lazy(?:\([^)]*\))?\s*\{\s*|=\s*)(?:com(?:\.\w+)+?\.)??([A-Z]\w*)\()", masked):
            if (m.group(2) or m.group(3)) in classes:
                recv[m.group(1)] = m.group(2) or m.group(3)
        # 同名变量或参数在本文件里还有别的类型时, 不能确定调用对象, 跳过
        for var, cls in list(recv.items()):
            total = len(re.findall(rf"\b(?:val|var)\s+{var}\b|[(,]\s*{var}\s*:", masked))
            same = len(re.findall(
                rf"\b(?:val|var)\s+{var}\b\s*(?::\s*(?:com(?:\.\w+)+\.)??{cls}\b"
                rf"|(?:by\s+lazy(?:\([^)]*\))?\s*\{{\s*|=\s*)(?:com(?:\.\w+)+?\.)??{cls}\()"
                rf"|[(,]\s*{var}\s*:\s*(?:com(?:\.\w+)+\.)??{cls}\b", masked))
            if total != same:
                del recv[var]
        # val xDelegate = lazy { Controller(...) }; val x by xDelegate
        delegates = {m.group(1): m.group(2) for m in re.finditer(
            r"\bval\s+(\w+)\s*=\s*lazy(?:\([^)]*\))?\s*\{\s*(?:com(?:\.\w+)+?\.)??([A-Z]\w*)\(", masked)
            if m.group(2) in classes}
        for m in re.finditer(r"\bval\s+(\w+)\s+by\s+(\w+)", masked):
            if m.group(2) in delegates:
                recv[m.group(1)] = delegates[m.group(2)]
        for name, n in classes.items():
            if n.kind == "object" and name in f.masked:
                recv.setdefault(name, name)
        if recv:
            for m in re.finditer(r"\b(" + "|".join(sorted(recv)) + r")\s*\??\.\s*(\w+)", masked):
                if m.group(2) in methods.get(recv[m.group(1)], ()):
                    span = _call_span(masked, m.start(2), m.end(2))
                    if span and span[0] <= m.start():
                        spans.append(span)
        subs = []  # (起, 止, 新内容)
        for d in delegates:
            for m in re.finditer(rf"\b{d}\.isInitialized\(\)", masked):
                subs.append((m.start(), m.end(), "false"))
        for var, cls in recv.items():
            for m in re.finditer(rf"\b{var}\.callbacks\b(?!\s*[.(?])", masked):
                made = _default_instance(classes[cls], "callbacks", byname)
                if made:
                    subs.append((m.start(), m.end(), made))
            for m in re.finditer(rf"[A-Za-z_][\w.]*\?\.let\({var}::(\w+)\)", masked):
                if m.group(1) in methods.get(cls, ()):
                    subs.append((m.start(), m.end(), "Unit"))
            for m in re.finditer(rf"(?<![.\w]){var}\.(\w+)\b(?!\s*(?:[(\[{{.?]|=(?!=)))", masked):
                if m.group(1) in flags.get(cls, ()):
                    subs.append((m.start(), m.end(), "false"))
            for m in re.finditer(rf"(?<![.\w(]){var}::(\w+)\b", masked):
                if m.group(1) in no_arg.get(cls, ()):
                    subs.append((m.start(), m.end(), "{ Unit }"))
            for m in re.finditer(rf"\b{var}\.(\w+)(?=\s*\()", masked):
                if m.group(1) in booleans.get(cls, ()):
                    span = _call_span(masked, m.start(1), m.end())
                    if span and span[0] == m.start():
                        subs.append((span[0], span[1], "false"))
        for m in re.finditer(r"(?:\bcom(?:\.\w+)+?\.)?\b([A-Z]\w*)\.([A-Z][A-Z0-9_]+)\b", masked):
            if m.group(1) in classes and m.start() > 0 and masked[m.start() - 1] != ".":
                value = _const_value(classes[m.group(1)], m.group(2))
                if value:
                    subs.append((m.start(), m.end(), value))
        spans += subs
        # 3) when 里已移除工具的分支
        for m in branch.finditer(masked):
            c = re.compile(r"(?:[A-Za-z_]\w*\??\.)*([A-Za-z_]\w*)").match(masked, m.end())
            if c and c.group(1) in unit:
                span = _call_span(masked, c.start(1), c.end(1))
                if span and span[0] == m.end():
                    spans.append(span)
        parts, pos = [], 0
        edits = {(x[0], x[1]): (x[2] if len(x) == 3 else "Unit") for x in spans}
        for (a, b), new in sorted(edits.items()):
            if a >= pos:
                parts += [f.text[pos:a], new]
                pos = b
        if parts:
            out[f.path] = "".join(parts) + f.text[pos:]
        if delegates:
            text = out.get(f.path, f.text)
            text = re.sub(r"\bif \(false\) \w+\??\.\w+\([^()\n]*\)", "Unit", text)
            if text != f.text:
                out[f.path] = text
    return out


OPTIONAL_COMPONENTS = ["PicturePickActivity", "FilesPermissionActivity", "FileTreePickActivity",
                       "RemoteFilesProvider", "ClockRingService", "ClockReceiver", "ClockRingActivity"]


def _source_files(root):
    kt, roots = [], set()
    for p in root.rglob("*"):
        if p.suffix not in (".kt", ".xml", ".java"):
            continue
        parts = p.relative_to(root).parts
        if "build" in parts or "src" not in parts or parts[0] == "build-logic":
            continue
        if parts[parts.index("src") + 1].startswith(("test", "androidTest")):
            continue
        if parts[0] in ("tools", "benchmark", "baselineprofile"):
            roots.update(IDENT.findall(p.read_text(encoding="utf-8", errors="replace")))
        elif p.suffix == ".kt":
            kt.append(p)
        elif p.suffix == ".java":
            roots.update(IDENT.findall(p.read_text(encoding="utf-8", errors="replace")))
        elif not p.parent.name.startswith("values"):
            text = p.read_text(encoding="utf-8", errors="replace")
            pattern = (r'(?:android:name|class|android:settingsActivity|android:targetActivity|'
                       r'android:backupAgent)="([\w.$]+)"|<([a-z]+(?:\.\w+)+)')
            for m in re.finditer(pattern, text):
                name = (m.group(1) or m.group(2)).split(".")[-1].split("$")[-1]
                if name not in OPTIONAL_COMPONENTS:
                    roots.add(name)
    return kt, roots


def delete_code(plan):
    root = plan.root
    paths, roots = _source_files(root)
    before = {p: KtFile(p, p.read_text(encoding="utf-8")) for p in paths}
    live_before = {n.key() for n in mark_live(before.values(), roots)}

    now = {}
    for p, f in before.items():
        rel = p.relative_to(root).as_posix()
        now[p] = KtFile(p, plan.writes[rel]) if rel in plan.writes else f
    for p, text in cut_calls(list(now.values())).items():
        now[p] = KtFile(p, text)

    live = mark_live(now.values(), roots)
    everything = [n for f in now.values() for n in f.walk()]
    feature_classes = {n.name for n in everything if n.file.feature and n.kind == "class"}
    forced = set()
    for _ in range(4):
        found = set()
        for f in now.values():
            if not f.feature:
                found |= _unused_delegates(f, live, feature_classes) - forced
        if not found:
            break
        for n in found:
            n.refs, n.kids = set(), []
        forced |= found
        live = mark_live(now.values(), roots)
    dead = {n for n in everything
            if n not in live and "operator" not in n.flags and (n.key() in live_before or n.file.feature)}
    dead |= forced
    live -= forced
    while True:  # 本来就没人用、但还引用着被删名字的代码, 一起删
        names_left = {n.name for n in everything if n not in dead}
        gone = {n.name for n in dead} - names_left
        more = {n for n in everything if n not in dead and n not in live and n.refs & gone}
        if not more:
            break
        dead |= more

    kept = [n for n in everything if n not in dead]
    kept_fqn = {n.fqn() for n in kept}
    gone_fqn = {n.fqn() for n in dead} - kept_fqn
    packages = {n.file.pkg for n in kept}
    gone_types = {n.fqn() for n in dead if n.kind in ("class", "object", "interface")} - kept_fqn - packages
    removed_lines = removed_files = 0
    for p, f in now.items():
        drop = set()
        for n in f.walk():
            if n not in dead:
                continue
            a = n.a
            while a > 0 and f.lines[a - 1].strip().startswith(("/*", "*", "//")) and not f.m[a - 1].strip():
                a -= 1
            drop.update(range(a, n.b))
        removed_lines += len(drop)
        if f.top and all(n in dead for n in f.top):
            plan.delete(p)
            plan.writes.pop(p.relative_to(root).as_posix(), None)
            removed_files += 1
            continue
        lines = []
        for i, line in enumerate(f.lines):
            if i in drop:
                continue
            m = re.match(r"import\s+([\w.`]+?)(\.\*)?(?:\s+as\s+\w+)?\s*$", line)
            if m:
                q = m.group(1)
                pieces = q.split(".")
                if q in gone_fqn and q not in packages or \
                        any(".".join(pieces[:k]) in gone_types for k in range(2, len(pieces))):
                    continue
                if m.group(2) and q.startswith("com.wasimaster") and q not in packages and q not in kept_fqn:
                    continue
            lines.append(line)
        text = re.sub(r"\n{3,}", "\n\n", "\n".join(lines))
        if drop or text != before[p].text or f is not before[p]:
            if text != before[p].text:
                plan.writes[p.relative_to(root).as_posix()] = text
    rel = "app/src/main/AndroidManifest.xml"
    left = {n.name for n in kept}
    for path in root.glob("**/src/*/AndroidManifest.xml"):
        rel = path.relative_to(root).as_posix()
        text = plan.read(rel)
        for name in OPTIONAL_COMPONENTS:
            if name in left:
                continue
            element = (rf'[ \t]*<(activity|provider|service|receiver)\b(?:[^<>"]|"[^"]*")*?android:name="(?:[\w.]*\.)?{name}"'
                       rf'(?:[^<>"]|"[^"]*")*?(?:/>|>.*?</\1>)\n?')
            text = re.sub(element, "", text, flags=re.S)
        if text != path.read_text(encoding="utf-8"):
            plan.writes[rel] = text
    plan.stats = (removed_lines, removed_files)


# ---------------------------------------------------------------- 权限

# 只保留: 麦克风、照片、通知、传感器
KEPT_PERMISSIONS = {
    "android.permission.RECORD_AUDIO",
    "android.permission.READ_MEDIA_IMAGES",
    "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",  # “仅选中的照片”
    "android.permission.POST_NOTIFICATIONS",
}
# 依赖库在合并 Manifest 时带进来的权限, 也要显式移除
LIBRARY_PERMISSIONS = [
    "android.permission." + p for p in (
        "INTERNET", "ACCESS_NETWORK_STATE", "WAKE_LOCK", "RECEIVE_BOOT_COMPLETED", "FOREGROUND_SERVICE",
        "USE_BIOMETRIC", "USE_FINGERPRINT", "VIBRATE", "QUERY_ALL_PACKAGES")
]


def remove_permissions(plan):
    root = plan.root
    main_rel = "app/src/main/AndroidManifest.xml"
    declared = set(LIBRARY_PERMISSIONS)
    for path in root.glob("**/src/*/AndroidManifest.xml"):
        declared |= set(re.findall(r'<uses-permission(?:-sdk-23)?\b[^>]*?android:name="([^"]+)"',
                                   path.read_text(encoding="utf-8")))
    removed = sorted(p for p in declared
                     if p not in KEPT_PERMISSIONS and "SENSORS" not in p and "${" not in p)

    text = plan.read(main_rel)
    if text is None:
        return
    if "xmlns:tools=" not in text:
        text = text.replace("<manifest", '<manifest xmlns:tools="http://schemas.android.com/tools"', 1)
    for name in removed:
        line = f'<uses-permission android:name="{name}" tools:node="remove" />'
        element = rf'<uses-permission(?:-sdk-23)?\b[^>]*?android:name="{re.escape(name)}"[^>]*?/>'
        text, n = re.subn(element, "\x00", text)
        if n:
            text = text.replace("\x00", line, 1).replace("\x00", "")
        else:
            text = text.replace("<application", f"{line}\n\n    <application", 1)
    plan.writes[main_rel] = text

    # 其他 app 源集优先级更高, 里面的声明要直接删掉
    for path in root.glob("app/src/*/AndroidManifest.xml"):
        rel = path.relative_to(root).as_posix()
        if rel == main_rel:
            continue
        other = plan.read(rel)
        for name in removed:
            other = re.sub(rf'[ \t]*<uses-permission(?:-sdk-23)?\b(?![^>]*tools:node)[^>]*?'
                           rf'android:name="{re.escape(name)}"(?![^>]*tools:node)[^>]*?/>\n?', "", other)
        if other != path.read_text(encoding="utf-8"):
            plan.writes[rel] = other


# ---------------------------------------------------------------- 主流程

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("repo", nargs="?", default=".", help="仓库根目录")
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args()

    root = Path(args.repo).resolve()
    if not (root / "settings.gradle.kts").is_file() or not (root / APP).is_dir():
        sys.exit(f"{root} 不是 WMKeyboard 仓库根目录")

    done = root / ".strip_wmkeyboard.done"
    if done.exists():
        print("已经执行过。要重新执行，请先恢复原始源码并删除 .strip_wmkeyboard.done")
        return

    plan = Plan(root)
    plan.stats = (0, 0)
    remove_languages(plan)
    remove_tools(plan)
    source_patches(plan)
    stub_routes(plan)
    extra_patches(plan)
    permission_guards(plan)
    disable_components(plan)
    remove_permissions(plan)
    if not plan.errors:
        delete_code(plan)

    for w in plan.warnings:
        print("警告:", w)
    if plan.errors:
        print("\n失败，没有做任何修改:")
        for e in plan.errors:
            print("  -", e)
        sys.exit(1)

    values = sum(1 for p in plan.deletes if p.is_dir() and p.name.startswith("values-"))
    layouts = sum(1 for p in plan.deletes if p.parent.name == "layouts")
    print(f"修改文件 {len(plan.writes)} 个")
    for rel in sorted(plan.writes):
        print("  M", rel)
    print(f"删除语言资源目录 {values} 个，布局 {layouts} 个，其他文件/目录 {len(plan.deletes) - values - layouts} 项")
    print(f"删除 Kotlin 代码 {plan.stats[0]} 行，其中整个删除的源文件 {plan.stats[1]} 个")
    if args.dry_run:
        print("\n--dry-run: 未写入任何内容")
        return

    for rel, text in plan.writes.items():
        (root / rel).write_text(text, encoding="utf-8")
    for p in plan.deletes:
        if p.is_dir():
            shutil.rmtree(p)
        elif p.exists():
            p.unlink()
    done.write_text("done\n", encoding="utf-8")
    print("\n完成。")


if __name__ == "__main__":
    main()
