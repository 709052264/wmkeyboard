#!/usr/bin/env python3
"""
strip_wmkeyboard.py

1) 只保留英文和中文（界面翻译、语言列表、键盘布局、词典数据）
2) 移除 设置 > Extensions 的全部功能
3) 移除全部在线工具和 AI 功能

用法（在仓库根目录）:
    python3 strip_wmkeyboard.py --dry-run    # 只检查，不修改
    python3 strip_wmkeyboard.py              # 执行

任何一处源码匹配不上，脚本会报错并且什么都不改。重复运行是安全的。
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
]

DISABLE_COMPONENTS = [
    "AskAiActivity", "AskAiSelectionMenu", "TranslateSelectionMenu",
    "WmRecognitionService", "VoiceInputActivity", "AssistService",
    "AssistSessionService", "NoteShareAlias", "VideoGifShareAlias",
]

# 只有这些名字开头的设置页源码会被考虑删除，且仅当别处没有任何引用时
DEAD_CODE_CANDIDATES = re.compile(
    r"^(Ai|Voice|Mcp|Extension|Note|Vocab|Sticker|DynamicSticker|Signal|Telegram|"
    r"WhatsApp|Whatsapp|Clink|EmojiMix|Mode|Music|Launcher|KdeConnect|Send|"
    r"HomeAssistant|Clock|Semantic|Whisper|SettingsAssistant|Llm|ImageGen)"
)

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
                               '        route == "extensions" || route.startsWith("extension/")\n')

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


# ---------------------------------------------------------------- 删除无引用源码

DECL = re.compile(
    r"^(?P<mods>(?:(?:@[\w.]+(?:\([^)\n]*\))?|public|internal|private|const|data|sealed|enum|"
    r"annotation|abstract|open|inline|suspend|value|fun(?=\s+interface)|operator|infix|tailrec|"
    r"lateinit|external|expect|actual)\s+)*)"
    r"(?:fun|val|var|class|interface|object|typealias)\s+(?:<[^>]*>\s*)?"
    r"(?:[\w.]+(?:<[^()=]*>)?\??\.)?(?P<name>\w+)",
    re.M)


def top_level_names(masked):
    """返回非 private 的顶层声明名；含 operator 的文件返回 None（不删）。"""
    depth, flat = 0, []
    for line in masked.split("\n"):
        flat.append(line if depth == 0 else "")
        depth += line.count("{") + line.count("(") - line.count("}") - line.count(")")
    names = set()
    for m in DECL.finditer("\n".join(flat)):
        if "operator" in m.group("mods"):
            return None
        if "private" not in m.group("mods"):
            names.add(m.group("name"))
    return names


def delete_dead_code(plan):
    root = plan.root
    app = root / APP
    sources = []
    for pattern in ("*/src/*/**/*.kt", "*/*/src/*/**/*.kt", "*/src/*/**/*.java",
                    "*/*/src/*/**/*.java", "*/src/*/**/*.xml", "*/*/src/*/**/*.xml"):
        for p in root.glob(pattern):
            parts = p.relative_to(root).parts
            source_set = parts[parts.index("src") + 1]
            if not source_set.startswith(("test", "androidTest")) and "build" not in parts:
                sources.append(p)

    texts = {p: plan.writes.get(p.relative_to(root).as_posix()) or p.read_text(encoding="utf-8", errors="replace")
             for p in sources}

    names, packages = {}, {}
    for p, text in texts.items():
        if p.suffix == ".kt" and app in p.parents and DEAD_CODE_CANDIDATES.match(p.stem):
            declared = top_level_names(mask_kotlin(text))
            if declared is not None:
                names[p] = declared
                pkg = re.search(r"^package\s+([\w.]+)", text, re.M)
                packages[p] = pkg.group(1) if pkg else ""
    if not names:
        return

    all_names = set().union(*names.values())
    word = re.compile(r"\b(" + "|".join(sorted(map(re.escape, all_names), key=len, reverse=True)) + r")\b")
    refs = {}
    for p, text in texts.items():
        if not word.search(text):
            continue
        if p.suffix == ".xml":
            body = re.sub(r"<!--.*?-->", "", text, flags=re.S)
        else:
            body = re.sub(r"^import [^\n]*$", "", mask_kotlin(text), flags=re.M)
        refs[p] = set(word.findall(body))

    dead = set(names)
    changed = True
    while changed:
        alive_refs = set().union(set(), *(r for p, r in refs.items() if p not in dead))
        still = {p for p in dead if names[p] & alive_refs}
        changed = bool(still)
        dead -= still

    gone = {f"{packages[p]}.{n}" for p in dead for n in names[p]}
    for p, text in texts.items():
        if p.suffix != ".kt" or p in dead or "import " not in text:
            continue
        new = "".join(
            line for line in text.splitlines(keepends=True)
            if not (line.startswith("import ") and line.split()[1] in gone))
        if new != text:
            plan.writes[p.relative_to(root).as_posix()] = new
    for p in sorted(dead):
        plan.delete(p)
    plan.dead = sorted(p.name for p in dead)


# ---------------------------------------------------------------- 主流程

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("repo", nargs="?", default=".", help="仓库根目录")
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args()

    root = Path(args.repo).resolve()
    if not (root / "settings.gradle.kts").is_file() or not (root / APP).is_dir():
        sys.exit(f"{root} 不是 WMKeyboard 仓库根目录")

    plan = Plan(root)
    plan.dead = []
    remove_languages(plan)
    remove_tools(plan)
    source_patches(plan)
    stub_routes(plan)
    disable_components(plan)
    if not plan.errors:
        delete_dead_code(plan)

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
    if plan.dead:
        print(f"删除无引用源码 {len(plan.dead)} 个:", ", ".join(plan.dead))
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
    print("\n完成。")


if __name__ == "__main__":
    main()
