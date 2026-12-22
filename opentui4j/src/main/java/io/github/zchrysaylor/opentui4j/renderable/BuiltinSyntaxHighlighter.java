package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The dependency-free default highlighter: a lexical tokenizer for common languages.
 *
 * <p>It knows java, typescript, javascript, python, rust, go, c, cpp, json, yaml, bash, xml, html, css, sql and
 * markdown, by name or by file extension. Tokens never overlap, except in markdown, where inline markup nests. It is
 * lexical, so it does not tell a declaration from a use the way a parser does.
 */
public final class BuiltinSyntaxHighlighter implements TreeSitterClient {
    /** Token groups the programming-language grammars produce; markdown adds {@code markup.*} and {@code conceal*}. */
    public static final List<String> TOKEN_GROUPS = List.of("keyword", "string", "comment", "number", "type",
            "annotation", "constant", "property", "variable", "tag", "attribute", "punctuation", "function", "operator");

    private static final BuiltinSyntaxHighlighter SHARED = new BuiltinSyntaxHighlighter();
    /** Sources at or above this length are tokenized on a virtual thread. */
    private static final int ASYNC_THRESHOLD = 8 * 1024;
    private static final int MAX_INJECTION_DEPTH = 3;

    /** The stateless shared instance. */
    public static BuiltinSyntaxHighlighter shared() {
        return SHARED;
    }

    @Override
    public CompletableFuture<List<Highlight>> highlightOnce(String content, String filetype) {
        if (content == null || content.isEmpty() || content.length() < ASYNC_THRESHOLD || !supports(filetype)) {
            return CompletableFuture.completedFuture(highlightSync(content, filetype));
        }
        return CompletableFuture.supplyAsync(() -> highlightSync(content, filetype), Thread::startVirtualThread);
    }

    @Override
    public List<Highlight> highlightSync(String content, String filetype) {
        if (content == null || content.isEmpty()) {
            return List.of();
        }
        List<Highlight> out = new ArrayList<>();
        tokenize(content, language(filetype), 0, content.length(), 0, out);
        return out;
    }

    /** Whether {@code filetype}, a language name or file extension, has a grammar. */
    public static boolean supports(String filetype) {
        String language = language(filetype);
        return language.equals("markdown") || GRAMMARS.containsKey(language);
    }

    /** The canonical names of the languages with a grammar, sorted. */
    public static Set<String> languages() {
        Set<String> names = new TreeSet<>(GRAMMARS.keySet());
        names.add("markdown");
        return names;
    }

    /** The canonical language of a name, alias or extension; unknown names are only lower-cased. */
    static String language(String filetype) {
        String name = filetype == null ? "" : filetype.strip().toLowerCase(Locale.ROOT);
        if (name.startsWith(".")) {
            name = name.substring(1);
        }
        return switch (name) {
            case "ts", "tsx", "mts", "cts", "typescriptreact" -> "typescript";
            case "js", "jsx", "mjs", "cjs", "javascriptreact" -> "javascript";
            case "py", "pyi", "python3" -> "python";
            case "rs" -> "rust";
            case "golang" -> "go";
            case "h" -> "c";
            case "c++", "cc", "cxx", "hpp", "hh", "hxx" -> "cpp";
            case "jsonc", "json5", "jsonl" -> "json";
            case "yml" -> "yaml";
            case "sh", "zsh", "shell", "ksh", "shellscript", "console" -> "bash";
            case "htm", "xhtml", "vue", "svelte" -> "html";
            case "svg", "pom", "xsd", "xsl", "xslt" -> "xml";
            case "scss", "less" -> "css";
            case "md", "mdx", "markdown_inline" -> "markdown";
            default -> name;
        };
    }

    /**
     * Registers the default colors of every built-in group on {@code style}: One Dark colors for a dark theme, One
     * Light for a light one.
     */
    public static void registerDefaultStyles(SyntaxStyle style, ThemeMode mode) {
        defaultStyles(mode).forEach((name, value) ->
                style.register(name, value.fg(), value.bg(), value.attributes()));
    }

    /** The default style of every built-in group, by group name. */
    public static Map<String, Style> defaultStyles(ThemeMode mode) {
        boolean light = mode == ThemeMode.LIGHT;
        Color purple = Color.hex(light ? 0xa626a4 : 0xc678dd);
        Color green = Color.hex(light ? 0x50a14f : 0x98c379);
        Color gray = Color.hex(light ? 0xa0a1a7 : 0x7f848e);
        Color orange = Color.hex(light ? 0x986801 : 0xd19a66);
        Color yellow = Color.hex(light ? 0xc18401 : 0xe5c07b);
        Color blue = Color.hex(light ? 0x4078f2 : 0x61afef);
        Color cyan = Color.hex(light ? 0x0184bc : 0x56b6c2);
        Color red = Color.hex(light ? 0xe45649 : 0xe06c75);
        Color plain = Color.hex(light ? 0x383a42 : 0xabb2bf);
        Map<String, Style> styles = new LinkedHashMap<>();
        styles.put("keyword", Style.of(purple).bold());
        styles.put("string", Style.of(green));
        styles.put("comment", Style.of(gray).italic());
        styles.put("number", Style.of(orange));
        styles.put("type", Style.of(yellow));
        styles.put("annotation", Style.of(blue));
        styles.put("constant", Style.of(cyan));
        styles.put("property", Style.of(red));
        styles.put("variable", Style.of(red));
        styles.put("tag", Style.of(red));
        styles.put("attribute", Style.of(orange));
        styles.put("punctuation", Style.of(plain));
        styles.put("function", Style.of(blue));
        styles.put("operator", Style.of(cyan));
        styles.put("conceal", Style.of(gray));
        styles.put("markup.heading", Style.of(blue).bold());
        styles.put("markup.strong", Style.empty().bold());
        styles.put("markup.italic", Style.empty().italic());
        styles.put("markup.strikethrough", Style.empty().strikethrough());
        styles.put("markup.raw", Style.of(green));
        styles.put("markup.raw.block", Style.empty());
        styles.put("markup.link", Style.of(blue).underline());
        styles.put("markup.link.label", Style.of(blue).underline());
        styles.put("markup.link.url", Style.of(gray));
        styles.put("markup.list", Style.of(purple));
        styles.put("markup.list.checked", Style.of(green));
        styles.put("markup.list.unchecked", Style.of(gray));
        styles.put("markup.quote", Style.of(gray).italic());
        return styles;
    }

    private static void tokenize(String text, String language, int from, int to, int depth, List<Highlight> out) {
        if (language.equals("markdown")) {
            new Markdown(text, to, depth, out).scan(from);
            return;
        }
        Grammar grammar = GRAMMARS.get(language);
        if (grammar == null || from >= to) {
            return;
        }
        Matcher matcher = grammar.pattern.matcher(text).region(from, to);
        while (matcher.find()) {
            for (int i = 0; i < grammar.indices.length; i++) {
                int start = matcher.start(grammar.indices[i]);
                if (start >= 0) {
                    int end = matcher.end(grammar.indices[i]);
                    if (end > start) {
                        out.add(new Highlight(start, end, grammar.groups[i]));
                    }
                    break;
                }
            }
        }
    }

    // ---- markdown ---------------------------------------------------------------------------------------------------

    private static final Pattern HEADING = Pattern.compile("( {0,3}(#{1,6}))([ \\t]+|$)(.*)");
    private static final Pattern FENCE = Pattern.compile(" {0,3}(`{3,}|~{3,})[ \\t]*([^\\s`{]*)[^`]*");
    private static final Pattern RULE = Pattern.compile(
            " {0,3}(?:(?:\\*[ \\t]*){3,}|(?:-[ \\t]*){3,}|(?:_[ \\t]*){3,})");
    private static final Pattern QUOTE = Pattern.compile("(?: {0,3}>[ \\t]?)+");
    private static final Pattern LIST = Pattern.compile(
            "[ \\t]*+([-*+]|\\d{1,9}[.)])(?=[ \\t]|$)[ \\t]*+(\\[[ xX]\\](?=[ \\t]))?");

    /** A line scanner for markdown that marks up inline syntax and highlights the code in fences. */
    private record Markdown(String text, int end, int depth, List<Highlight> out) {
        void scan(int from) {
            int line = from;
            while (line < end) {
                int next = lineEnd(line);
                String row = text.substring(line, next);
                Matcher fence = FENCE.matcher(row);
                if (fence.matches()) {
                    line = fence(line, next, fence.group(1), fence.group(2));
                    continue;
                }
                block(line, next, row);
                line = next + 1;
            }
        }

        private int lineEnd(int from) {
            int newline = text.indexOf('\n', from);
            return newline < 0 || newline > end ? end : newline;
        }

        private void add(int start, int stop, String group) {
            if (stop > start) {
                out.add(new Highlight(start, stop, group));
            }
        }

        private int fence(int start, int lineEnd, String marker, String info) {
            add(start, lineEnd, "conceal.lines");
            int body = Math.min(end, lineEnd + 1);
            int line = body;
            while (line < end) {
                int next = lineEnd(line);
                String row = text.substring(line, next).strip();
                boolean closes = row.length() >= marker.length()
                        && row.chars().allMatch(c -> c == marker.charAt(0))
                        && text.substring(line, next).indexOf(marker.charAt(0)) <= 3;
                if (closes) {
                    code(body, line, info);
                    add(line, next, "conceal.lines");
                    return next + 1;
                }
                line = next + 1;
            }
            code(body, end, info);
            return end;
        }

        private void code(int from, int to, String info) {
            add(from, to, "markup.raw.block");
            if (depth < MAX_INJECTION_DEPTH) {
                tokenize(text, language(info), from, to, depth + 1, out);
            }
        }

        private void block(int start, int stop, String row) {
            Matcher heading = HEADING.matcher(row);
            if (heading.matches()) {
                add(start, stop, "markup.heading");
                add(start, stop, "markup.heading." + heading.group(2).length());
                add(start, start + heading.end(3), "conceal");
                inline(start + heading.start(4), stop);
                return;
            }
            if (RULE.matcher(row).matches()) {
                add(start, stop, "punctuation.special");
                return;
            }
            int content = 0;
            Matcher quote = QUOTE.matcher(row);
            if (quote.lookingAt()) {
                add(start, stop, "markup.quote");
                add(start, start + quote.end(), "punctuation.special");
                content = quote.end();
            }
            Matcher list = LIST.matcher(row).region(content, row.length());
            if (list.lookingAt()) {
                add(start + list.start(1), start + list.end(1), "markup.list");
                if (list.start(2) >= 0) {
                    boolean checked = list.group(2).charAt(1) != ' ';
                    add(start + list.start(2), start + list.end(2),
                            checked ? "markup.list.checked" : "markup.list.unchecked");
                }
                content = list.end();
            }
            inline(start + content, stop);
        }

        private void inline(int from, int to) {
            int at = from;
            while (at < to) {
                int next = switch (text.charAt(at)) {
                    case '\\' -> at + 2;
                    case '`' -> codeSpan(at, to);
                    case '*', '_', '~' -> emphasis(at, to);
                    case '!' -> at + 1 < to && text.charAt(at + 1) == '[' ? link(at, at + 1, to) : at + 1;
                    case '[' -> link(at, at, to);
                    default -> at + 1;
                };
                at = next;
            }
        }

        private int runLength(int at, int to) {
            int stop = at;
            while (stop < to && text.charAt(stop) == text.charAt(at)) {
                stop++;
            }
            return stop - at;
        }

        private int codeSpan(int at, int to) {
            int ticks = runLength(at, to);
            int search = at + ticks;
            while (search < to) {
                int close = text.indexOf('`', search);
                if (close < 0 || close >= to) {
                    break;
                }
                int length = runLength(close, to);
                if (length == ticks) {
                    add(at, close + ticks, "markup.raw");
                    add(at, at + ticks, "conceal");
                    add(close, close + ticks, "conceal");
                    return close + ticks;
                }
                search = close + length;
            }
            return at + ticks;
        }

        private int emphasis(int at, int to) {
            char marker = text.charAt(at);
            int run = runLength(at, to);
            int size = marker == '~' ? 2 : Math.min(run, 2);
            int inner = at + size;
            boolean intraword = marker == '_' && at > 0 && Character.isLetterOrDigit(text.charAt(at - 1));
            if (run > 3 || marker == '~' && run != 2 || intraword || inner >= to
                    || Character.isWhitespace(text.charAt(at + run >= to ? to - 1 : at + run))) {
                return at + run;
            }
            int close = closing(marker, size, inner, to);
            if (close < 0) {
                return at + run;
            }
            add(at, close + size,
                    marker == '~' ? "markup.strikethrough" : size == 2 ? "markup.strong" : "markup.italic");
            add(at, inner, "conceal");
            add(close, close + size, "conceal");
            inline(inner, close);
            return close + size;
        }

        private int closing(char marker, int size, int from, int to) {
            int at = from;
            while (at < to) {
                char c = text.charAt(at);
                if (c == '\\') {
                    at += 2;
                } else if (c == '`') {
                    int ticks = runLength(at, to);
                    int close = text.indexOf("`".repeat(ticks), at + ticks);
                    at = close < 0 || close >= to ? at + ticks : close + ticks;
                } else if (c == marker) {
                    int run = runLength(at, to);
                    boolean wordAfter = marker == '_' && at + run < to
                            && Character.isLetterOrDigit(text.charAt(at + run));
                    if (at > from && !Character.isWhitespace(text.charAt(at - 1)) && !wordAfter
                            && (run == size || run == 3)) {
                        // The outer delimiter of a triple run is the last one.
                        return at + run - size;
                    }
                    at += run;
                } else {
                    at++;
                }
            }
            return -1;
        }

        private int link(int start, int bracket, int to) {
            int depthInside = 0;
            int close = -1;
            for (int i = bracket; i < to; i++) {
                char c = text.charAt(i);
                if (c == '\\') {
                    i++;
                } else if (c == '[') {
                    depthInside++;
                } else if (c == ']' && --depthInside == 0) {
                    close = i;
                    break;
                }
            }
            if (close < 0 || close + 1 >= to || text.charAt(close + 1) != '(') {
                return bracket + 1;
            }
            int stop = text.indexOf(')', close + 2);
            if (stop < 0 || stop >= to) {
                return bracket + 1;
            }
            add(start, bracket + 1, "conceal");
            add(bracket + 1, close, "markup.link.label");
            add(close, close + 1, "conceal.with.space");
            add(close + 2, stop, "markup.link.url");
            inline(bracket + 1, close);
            return stop + 1;
        }
    }

    // ---- grammars ---------------------------------------------------------------------------------------------------

    /** One alternation whose named groups are the token groups. */
    private static final class Grammar {
        private final Pattern pattern;
        private final int[] indices;
        private final String[] groups;

        Grammar(int flags, String... alternatives) {
            pattern = Pattern.compile(String.join("|", alternatives), flags);
            Map<String, Integer> named = pattern.namedGroups();
            indices = new int[named.size()];
            groups = new String[named.size()];
            int i = 0;
            for (Map.Entry<String, Integer> entry : named.entrySet()) {
                groups[i] = entry.getKey();
                indices[i++] = entry.getValue();
            }
        }
    }

    // Possessive quantifiers throughout: a backtracking loop over a long literal would overflow the matcher's stack.
    private static final String DOUBLE_QUOTED = "\"[^\"\\\\\\n]*+(?:\\\\[\\s\\S][^\"\\\\\\n]*+)*+\"?";
    private static final String SINGLE_QUOTED = "'[^'\\\\\\n]*+(?:\\\\[\\s\\S][^'\\\\\\n]*+)*+'?";
    private static final String CHARACTER = "'(?:\\\\(?:[uUx][0-9a-fA-F{}]++|[0-7]{1,3}+|.)|[^'\\\\\\n])'";
    private static final String BACKTICKED = "`[^`\\\\]*+(?:\\\\[\\s\\S][^`\\\\]*+)*+`?";
    private static final String C_COMMENT = "(?<comment>//[^\\n]*+|/\\*(?:[^*]|\\*(?!/))*+(?:\\*/)?)";
    private static final String NUMBER = "(?<number>\\b(?:0[xX][0-9a-fA-F_]++|0[bB][01_]++|0[oO][0-7_]++"
            + "|\\d[\\d_]*+(?:\\.\\d[\\d_]*+)?(?:[eE][+-]?\\d++)?)(?:[uUiIfFlLdDnN]\\w{0,4})?+\\b)";
    private static final String TYPE = "(?<type>\\b[A-Z]\\w*+\\b)";
    private static final String FUNCTION = "(?<function>\\b[A-Za-z_$][\\w$]*+(?=\\s*+\\())";
    private static final String OPERATOR = "(?<operator>[-+*/%=<>!&|^~?]++)";

    private static String words(String group, String words) {
        return "(?<" + group + ">\\b(?:" + words.strip().replaceAll("\\s+", "|") + ")\\b)";
    }

    private static final Map<String, Grammar> GRAMMARS = grammars();

    private static Map<String, Grammar> grammars() {
        Map<String, Grammar> all = new LinkedHashMap<>();
        all.put("java", new Grammar(0, C_COMMENT,
                "(?<string>\"\"\"(?:[^\"\\\\]|\\\\[\\s\\S]|\"(?!\"\"))*+(?:\"\"\")?|" + DOUBLE_QUOTED + "|"
                        + CHARACTER + ")",
                "(?<annotation>@(?!interface\\b)[A-Za-z_][\\w.]*+)",
                "(?<keyword>\\bnon-sealed\\b|@interface\\b|\\b(?:abstract|assert|boolean|break|byte|case|catch|char"
                        + "|class|const|continue|default|do|double|else|enum|exports|extends|final|finally|float|for"
                        + "|goto|if|implements|import|instanceof|int|interface|long|module|native|new|package|permits"
                        + "|private|protected|public|record|requires|return|sealed|short|static|strictfp|super|switch"
                        + "|synchronized|this|throw|throws|transient|try|var|void|volatile|when|while|yield)\\b)",
                words("constant", "true false null"),
                TYPE, NUMBER, FUNCTION, OPERATOR));
        String script = "async await break case catch class const continue debugger default delete do else export"
                + " extends finally for from function get if import in instanceof let new of return set static super"
                + " switch this throw try typeof var void while with yield";
        String regex = "(?<=(?:[=(,:;!&|?{}\\[\\n]|\\breturn|^)[ \\t]{0,8})/(?![/*])"
                + "(?:[^/\\\\\\n\\[]|\\\\.|\\[(?:[^\\]\\\\\\n]|\\\\.)*+\\]){1,240}+/[a-z]*+";
        String scriptString = "(?<string>" + BACKTICKED + "|" + DOUBLE_QUOTED + "|" + SINGLE_QUOTED + "|" + regex + ")";
        String jsxTag = "(?<tag>(?:(?<![\\w$)\\]])<|</)[a-z][\\w-]*+(?=[\\s/>]))";
        all.put("javascript", new Grammar(0, C_COMMENT, scriptString,
                "(?<annotation>@[A-Za-z_$][\\w$.]*+)", jsxTag, words("keyword", script),
                words("constant", "true false null undefined NaN Infinity"), TYPE, NUMBER, FUNCTION, OPERATOR));
        all.put("typescript", new Grammar(0, C_COMMENT, scriptString,
                "(?<annotation>@[A-Za-z_$][\\w$.]*+)", jsxTag,
                words("keyword", script + " abstract as asserts declare enum implements infer interface is keyof"
                        + " module namespace override private protected public readonly satisfies type"),
                words("constant", "true false null undefined NaN Infinity"),
                "(?<type>\\b(?:any|bigint|boolean|never|number|object|string|symbol|unknown|[A-Z]\\w*+)\\b)",
                NUMBER, FUNCTION, OPERATOR));
        String prefix = "(?:\\b[rRbBuUfFtT]{1,2})?+";
        all.put("python", new Grammar(Pattern.MULTILINE, "(?<comment>#[^\\n]*+)",
                "(?<string>" + prefix + "(?:\"\"\"(?:[^\"\\\\]|\\\\[\\s\\S]|\"(?!\"\"))*+(?:\"\"\")?"
                        + "|'''(?:[^'\\\\]|\\\\[\\s\\S]|'(?!''))*+(?:''')?|" + DOUBLE_QUOTED + "|" + SINGLE_QUOTED + "))",
                "(?<annotation>^[ \\t]*+@[A-Za-z_][\\w.]*+)",
                words("keyword", "and as assert async await break case class continue def del elif else except finally"
                        + " for from global if import in is lambda match nonlocal not or pass raise return try while"
                        + " with yield"),
                words("constant", "True False None NotImplemented Ellipsis"),
                words("variable", "self cls"),
                "(?<type>\\b(?:bool|bytes|dict|float|frozenset|int|list|object|set|str|tuple|[A-Z]\\w*+)\\b)",
                NUMBER, FUNCTION, OPERATOR));
        all.put("rust", new Grammar(0, C_COMMENT,
                "(?<string>\\bb?+r\"[^\"]*+\"?|\\bb?+r#\"(?:[^\"]|\"(?!#))*+(?:\"#)?|\\bb?+r##\"(?:[^\"]|\"(?!##))*+(?:\"##)?"
                        + "|(?:\\bb)?+(?:" + DOUBLE_QUOTED + "|" + CHARACTER + "))",
                "(?<annotation>#!?\\[[^\\]\\n]*+\\]?|'[a-z_]\\w*+\\b)",
                words("keyword", "as async await break const continue crate dyn else enum extern fn for if impl in let"
                        + " loop match mod move mut pub ref return self static struct super trait type union unsafe use"
                        + " where while"),
                words("constant", "true false"),
                "(?<type>\\b(?:bool|char|f32|f64|[iu](?:8|16|32|64|128|size)|str|[A-Z]\\w*+)\\b)",
                "(?<function>\\b[a-z_]\\w*+(?:!(?!=)|(?=\\s*+\\()))", NUMBER, OPERATOR));
        all.put("go", new Grammar(0, C_COMMENT,
                "(?<string>`[^`]*+`?|" + DOUBLE_QUOTED + "|" + CHARACTER + ")",
                words("keyword", "break case chan const continue default defer else fallthrough for func go goto if"
                        + " import interface map package range return select struct switch type var"),
                words("constant", "true false nil iota"),
                "(?<type>\\b(?:any|bool|byte|comparable|complex64|complex128|error|float32|float64|u?int(?:8|16|32|64)?"
                        + "|uintptr|rune|string|[A-Z]\\w*+(?!\\s*+\\())\\b)",
                NUMBER, FUNCTION, OPERATOR));
        String directive = "(?<annotation>(?m:^)[ \\t]*+#[ \\t]*+\\w++)";
        String cWords = "auto break case const continue default do else enum extern for goto if inline register"
                + " restrict return sizeof static struct switch typedef union volatile while";
        String cTypes = "bool|char|double|float|int|long|short|signed|unsigned|void|\\w++_t";
        String cString = "(?<string>(?:\\b(?:u8|[uUL]))?+" + DOUBLE_QUOTED + "|(?:\\b(?:u8|[uUL]))?+" + CHARACTER
                + "|(?<=include[ \\t]{0,8})<[^>\\n]{0,240}+>)";
        all.put("c", new Grammar(0, C_COMMENT, directive, cString, words("keyword", cWords),
                words("constant", "true false NULL nullptr"), "(?<type>\\b(?:" + cTypes + ")\\b)",
                NUMBER, FUNCTION, OPERATOR));
        all.put("cpp", new Grammar(0, C_COMMENT, directive, cString,
                words("keyword", cWords + " alignas alignof catch class co_await co_return co_yield concept const_cast"
                        + " consteval constexpr constinit decltype delete dynamic_cast explicit export final friend"
                        + " import module mutable namespace new noexcept operator override private protected public"
                        + " reinterpret_cast requires static_assert static_cast template this throw try typeid typename"
                        + " using virtual"),
                words("constant", "true false NULL nullptr"),
                "(?<type>\\b(?:" + cTypes + "|string|vector|[A-Z]\\w*+(?!\\s*+\\())\\b)", NUMBER, FUNCTION, OPERATOR));
        all.put("json", new Grammar(0, C_COMMENT,
                "(?<property>\"[^\"\\\\\\n]*+(?:\\\\.[^\"\\\\\\n]*+)*+\"(?=\\s*+:))",
                "(?<string>" + DOUBLE_QUOTED + ")",
                "(?<number>(?<![\\w.])-?\\d++(?:\\.\\d++)?(?:[eE][+-]?\\d++)?\\b)",
                words("constant", "true false null"), "(?<punctuation>[{}\\[\\]:,])"));
        all.put("yaml", new Grammar(Pattern.MULTILINE,
                "(?<comment>(?:^|(?<=\\s))#[^\\n]*+)",
                "(?<property>(?<![^\\s,\\[{])(?:\"[^\"\\n]*+\"|'[^'\\n]*+'|(?!-[ \\t])[^\\s#:\"'\\[\\]{},][^:\\n#,]{0,80}?)"
                        + "(?=[ \\t]*+:(?:[ \\t]|$)))",
                "(?<string>\"[^\"\\\\]*+(?:\\\\[\\s\\S][^\"\\\\]*+)*+\"?|'[^']*+'?)",
                "(?<annotation>(?<=[\\s,\\[{])[&*!][\\w!./-]++)",
                "(?<constant>(?<![\\w.-])(?:true|false|null|yes|no|on|off|True|False|Null|~)(?![\\w.-]))",
                "(?<number>(?<![\\w.:/-])-?\\d++(?:\\.\\d++)?(?![\\w.:/-]))",
                "(?<punctuation>^[ \\t]*+-(?=[ \\t])|^---|^\\.\\.\\.|[\\[\\]{},]|[|>][+-]?(?=[ \\t]*+$))"));
        all.put("bash", new Grammar(Pattern.MULTILINE,
                "(?<comment>(?:^|(?<=[\\s;]))#[^\\n]*+)",
                "(?<string>\"[^\"\\\\]*+(?:\\\\[\\s\\S][^\"\\\\]*+)*+\"?|'[^']*+'?)",
                "(?<variable>\\$\\{[^}\\n]*+\\}|\\$[A-Za-z_]\\w*+|\\$[@#?$!*0-9-]|^[ \\t]*+[A-Za-z_]\\w*+(?=\\+?=))",
                "(?<keyword>(?<![\\w./-])(?:if|then|else|elif|fi|for|while|until|do|done|case|esac|in|function|select"
                        + "|return|local|export|readonly|declare|unset|shift|break|continue|exit|source|alias|set|trap)(?![\\w./-]))",
                "(?<constant>(?<![\\w./-])(?:true|false)(?![\\w./-]))",
                "(?<attribute>(?<=\\s)--?[A-Za-z][\\w-]*+)",
                "(?<number>(?<![\\w./-])\\d++(?![\\w./-]))",
                "(?<function>^[ \\t]*+[A-Za-z_][\\w.-]*+)",
                "(?<operator>&&|\\|\\|?|;;?|>>?|<<?|&)"));
        Grammar markup = new Grammar(0,
                "(?<comment><!--(?:[^-]|-(?!->))*+(?:-->)?)",
                "(?<keyword><\\?[\\w-]++|\\?>|<!\\[CDATA\\[|\\]\\]>|<![A-Za-z]++)",
                "(?<tag></?[A-Za-z_][\\w:.-]*+|/?>)",
                "(?<attribute>(?<=[\\s\"'])[A-Za-z_:@][\\w:.-]*+(?=\\s*+=))",
                "(?<string>(?<==)\\s*+(?:\"[^\"<]*+\"|'[^'<]*+'))",
                "(?<constant>&[#\\w]++;)");
        all.put("xml", markup);
        all.put("html", markup);
        all.put("css", new Grammar(0, "(?<comment>/\\*(?:[^*]|\\*(?!/))*+(?:\\*/)?|(?<!:)//[^\\n]*+)",
                "(?<string>" + DOUBLE_QUOTED + "|" + SINGLE_QUOTED + ")",
                "(?<keyword>@[\\w-]++|!important\\b)",
                "(?<variable>--[\\w-]++|\\$[\\w-]++)",
                "(?<property>(?<![\\w-])[a-z-]++(?=[ \\t]*+:(?!:)[^{}\\n;]{0,160}+(?:[;}]|\\n(?!\\s*+\\{)|\\z)))",
                "(?<number>(?<![\\w#-])-?(?:\\d++(?:\\.\\d++)?|\\.\\d++)(?:[a-z]++|%)?+|#[0-9a-fA-F]{3,8}\\b(?![^;{}]*+\\{))",
                "(?<tag>[.#][A-Za-z_][\\w-]*+|::?[a-z-]++(?=[^;}]*+\\{))",
                "(?<function>(?<![\\w-])[a-z-]++(?=\\())",
                "(?<punctuation>[{}:;,])"));
        all.put("sql", new Grammar(Pattern.CASE_INSENSITIVE,
                "(?<comment>--[^\\n]*+|/\\*(?:[^*]|\\*(?!/))*+(?:\\*/)?)",
                "(?<string>'[^']*+(?:''[^']*+)*+'?)",
                "(?<property>\"[^\"\\n]*+\"|`[^`\\n]*+`)",
                words("constant", "true false null"),
                words("type", "bigint binary blob boolean char date datetime decimal double float int integer interval"
                        + " json jsonb numeric real serial smallint text time timestamp timestamptz uuid varbinary"
                        + " varchar"),
                words("keyword", "add all alter and any as asc begin between by cascade case check column commit"
                        + " conflict constraint create cross database default delete desc distinct do drop else end"
                        + " except exists explain foreign from full function grant group having if ilike in index inner"
                        + " insert intersect into is join key lateral left like limit natural not nothing offset on or"
                        + " order outer over partition primary references replace returning revoke right rollback"
                        + " schema select set table then to transaction trigger truncate union unique update using"
                        + " values view when where window with"),
                NUMBER, FUNCTION, "(?<variable>[:@$]\\w++)", OPERATOR));
        return all;
    }
}
