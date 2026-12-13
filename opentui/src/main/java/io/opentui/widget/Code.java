package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.Modifiers;
import io.opentui.input.MouseEvent;
import io.opentui.layout.Align;
import io.opentui.nativeapi.EditorViewport;
import io.opentui.nativeapi.NodeKind;
import io.opentui.nativeapi.SyntaxStyle;
import io.opentui.nativeapi.TextBuffer;
import io.opentui.nativeapi.TextView;
import io.opentui.nativeapi.WrapMode;
import io.opentui.style.Color;
import io.opentui.style.Span;
import io.opentui.style.Style;
import io.opentui.theme.Theme;
import io.opentui.theme.ThemeMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Read-only source code over a native {@link TextBuffer} and {@link TextView}, with an optional
 * {@link LineNumbers} gutter and a built-in lightweight highlighter for {@code java}, {@code json}, {@code bash} /
 * {@code sh}, {@code yaml}, and {@code xml} (keywords, strings, comments, numbers, types, annotations, and so on).
 * Other languages show as plain text.
 *
 * <p>Token styles are registered by name ({@code keyword}, {@code string}, {@code comment}, ...) in a native
 * {@link SyntaxStyle} the buffer uses; {@link #tokenStyle(String, Style)} changes one. While focused, Up / Down / j / k
 * scroll a line, PageUp / PageDown a view, Home / End to the ends; the wheel scrolls 3 lines.
 */
public class Code extends Widget<Code> {
    /** A highlighted range of the source: UTF-16 indices {@code start..end} and its token kind. */
    public record Token(int start, int end, String kind) {}

    /** Token kinds the built-in highlighter produces. */
    public static final List<String> TOKEN_KINDS = List.of("keyword", "string", "comment", "number", "type",
            "annotation", "constant", "property", "variable", "tag", "attribute", "punctuation");

    private final TextBuffer buffer;
    private final TextView view;
    private final SyntaxStyle syntaxStyle;
    private final ViewNode body;
    private final LineNumbers gutter;
    private final Map<String, Style> styles = new LinkedHashMap<>();
    private String content = "";
    private String language = "";
    private int lineCount = 1;
    private int scroll;
    private Color fg;

    /** The text view node, a leaf that the native text view paints. */
    static final class ViewNode extends Widget<ViewNode> {
        ViewNode(App app) {
            super(app, NodeKind.TEXT_VIEW);
        }
    }

    public Code(App app) {
        this(app, "", "");
    }

    public Code(App app, String content, String language) {
        super(app, NodeKind.BOX);
        Theme theme = app.theme();
        fg = theme.foreground();
        buffer = TextBuffer.following(app.context(), app.widthMethod());
        TextView createdView = null;
        SyntaxStyle createdStyle = null;
        try {
            createdView = TextView.create(buffer);
            createdStyle = SyntaxStyle.create(app.context());
        } catch (RuntimeException error) {
            if (createdView != null) {
                createdView.close();
            }
            buffer.close();
            throw error;
        }
        view = createdView;
        syntaxStyle = createdStyle;
        defaultStyles(theme.mode());
        for (Map.Entry<String, Style> entry : styles.entrySet()) {
            Style style = entry.getValue();
            syntaxStyle.register(entry.getKey(), style.fg(), style.bg(), style.attributes());
        }
        buffer.setSyntaxStyle(syntaxStyle);
        buffer.setDefaults(fg, null, null);
        view.setWrapMode(WrapMode.NONE);
        row();
        alignItems(Align.STRETCH);
        gutter = new LineNumbers(app);
        body = new ViewNode(app).grow(1);
        body.node().setTextView(view);
        add(gutter, body);
        focusable(true);
        code(content, language);
    }

    private void defaultStyles(ThemeMode mode) {
        boolean light = mode == ThemeMode.LIGHT;
        styles.put("keyword", Style.of(Color.hex(light ? 0xa626a4 : 0xc678dd)).bold());
        styles.put("string", Style.of(Color.hex(light ? 0x50a14f : 0x98c379)));
        styles.put("comment", Style.of(Color.hex(light ? 0xa0a1a7 : 0x7f848e)).italic());
        styles.put("number", Style.of(Color.hex(light ? 0x986801 : 0xd19a66)));
        styles.put("type", Style.of(Color.hex(light ? 0xc18401 : 0xe5c07b)));
        styles.put("annotation", Style.of(Color.hex(light ? 0x4078f2 : 0x61afef)));
        styles.put("constant", Style.of(Color.hex(light ? 0x0184bc : 0x56b6c2)));
        styles.put("property", Style.of(Color.hex(light ? 0xe45649 : 0xe06c75)));
        styles.put("variable", Style.of(Color.hex(light ? 0xe45649 : 0xe06c75)));
        styles.put("tag", Style.of(Color.hex(light ? 0xe45649 : 0xe06c75)));
        styles.put("attribute", Style.of(Color.hex(light ? 0x986801 : 0xd19a66)));
        styles.put("punctuation", Style.of(Color.hex(light ? 0x383a42 : 0xabb2bf)));
    }

    // ---- content ------------------------------------------------------------------------------------------------

    /** Replaces the source and its language, and highlights it. */
    public Code code(String content, String language) {
        this.content = Objects.requireNonNullElse(content, "").replace("\r\n", "\n");
        this.language = Objects.requireNonNullElse(language, "").toLowerCase(Locale.ROOT);
        lineCount = Math.max(1, (int) this.content.chars().filter(c -> c == '\n').count() + 1);
        if (this.content.endsWith("\n") && lineCount > 1) {
            lineCount--;
        }
        highlight();
        gutter.lineCount(lineCount);
        scroll = Math.clamp(scroll, 0, Math.max(0, lineCount - 1));
        applyScroll();
        return this;
    }

    public Code content(String content) {
        return code(content, language);
    }

    public Code language(String language) {
        return code(content, language);
    }

    public String content() {
        return content;
    }

    public String language() {
        return language;
    }

    public int lineCount() {
        return lineCount;
    }

    public Code showLineNumbers(boolean show) {
        gutter.visible(show);
        return this;
    }

    public boolean isShowLineNumbers() {
        return gutter.isVisible();
    }

    /** The line-number gutter. */
    public LineNumbers lineNumbers() {
        return gutter;
    }

    public TextBuffer textBuffer() {
        return buffer;
    }

    public TextView textView() {
        return view;
    }

    public SyntaxStyle syntaxStyle() {
        return syntaxStyle;
    }

    /** The color of text outside tokens. */
    public Code fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        buffer.setDefaults(fg, null, null);
        highlight();
        return this;
    }

    /** Replaces the style of a token kind, such as {@code "keyword"}. */
    public Code tokenStyle(String kind, Style style) {
        styles.put(Objects.requireNonNull(kind, "kind"), Objects.requireNonNull(style, "style"));
        syntaxStyle.register(kind, style.fg(), style.bg(), style.attributes());
        highlight();
        return this;
    }

    public Style tokenStyle(String kind) {
        return styles.get(kind);
    }

    public Code wrap(WrapMode mode) {
        view.setWrapMode(Objects.requireNonNull(mode, "mode"));
        requestRender();
        return this;
    }

    private void highlight() {
        List<Span> spans = new ArrayList<>();
        int at = 0;
        Style plain = Style.of(fg);
        for (Token token : tokenize(content, language)) {
            if (token.start() > at) {
                spans.add(Span.of(content.substring(at, token.start()), plain));
            }
            Style style = styles.getOrDefault(token.kind(), plain);
            spans.add(Span.of(content.substring(token.start(), token.end()), style.fg() == null ? style.fg(fg) : style));
            at = token.end();
        }
        if (at < content.length()) {
            spans.add(Span.of(content.substring(at), plain));
        }
        if (spans.isEmpty()) {
            buffer.setText("");
        } else {
            buffer.setSpans(spans);
        }
        requestRender();
    }

    // ---- scrolling ----------------------------------------------------------------------------------------------

    /** The first line shown. */
    public int scrollOffset() {
        return scroll;
    }

    /** Shows {@code line} first, clamped so the view stays filled. */
    public Code scrollTo(int line) {
        scroll = Math.clamp(line, 0, maxScroll());
        applyScroll();
        return this;
    }

    private int viewHeight() {
        return Math.max(1, layout().intHeight());
    }

    private int maxScroll() {
        return Math.max(0, lineCount - viewHeight());
    }

    private void applyScroll() {
        int width = Math.max(0, body.layout().intWidth());
        int height = Math.max(0, body.layout().intHeight());
        view.setViewport(new EditorViewport(0, scroll, width, height));
        gutter.scrollOffset(scroll);
        requestRender();
    }

    private boolean scrollBy(int lines) {
        int before = scroll;
        scrollTo(scroll + lines);
        return scroll != before;
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || !key.modifiers().withoutLocks().without(Modifiers.SHIFT).isEmpty()) {
            return false;
        }
        int page = Math.max(1, viewHeight() - 1);
        if (key.code() instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'j' -> scrollBy(1);
                case 'k' -> scrollBy(-1);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case UP -> scrollBy(-1);
                case DOWN -> scrollBy(1);
                case PAGE_UP -> scrollBy(-page);
                case PAGE_DOWN -> scrollBy(page);
                case HOME -> scrollTo(0);
                case END -> scrollTo(maxScroll());
                default -> {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        int dy = event.scrollDeltaY();
        return dy != 0 && scrollBy(dy * ScrollBox.WHEEL_ROWS);
    }

    @Override
    protected void onDestroy() {
        if (!body.node().isClosed()) {
            body.node().setTextView(null);
        }
        view.close();
        buffer.close();
        syntaxStyle.close();
    }

    // ---- highlighter --------------------------------------------------------------------------------------------

    private static final String STRING = "\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'";
    private static final String NUMBER =
            "\\b(?:0[xX][0-9a-fA-F_]+|\\d[\\d_]*(?:\\.\\d+)?(?:[eE][+-]?\\d+)?)[lLfFdD]?\\b";

    private static final Pattern JAVA = Pattern.compile(String.join("|",
            "(?<comment>//[^\\n]*|/\\*[\\s\\S]*?(?:\\*/|$))",
            "(?<string>\"\"\"[\\s\\S]*?(?:\"\"\"|$)|" + STRING + ")",
            "(?<annotation>@[A-Za-z_][\\w.]*)",
            "(?<keyword>\\b(?:abstract|assert|boolean|break|byte|case|catch|char|class|const|continue|default|do"
                    + "|double|else|enum|exports|extends|final|finally|float|for|goto|if|implements|import"
                    + "|instanceof|int|interface|long|module|native|new|non-sealed|package|permits|private|protected"
                    + "|public|record|requires|return|sealed|short|static|strictfp|super|switch|synchronized|this"
                    + "|throw|throws|transient|try|var|void|volatile|while|yield)\\b)",
            "(?<constant>\\b(?:true|false|null)\\b)",
            "(?<type>\\b[A-Z][A-Za-z0-9_]*\\b)",
            "(?<number>" + NUMBER + ")"));

    private static final Pattern JSON = Pattern.compile(String.join("|",
            "(?<property>\"(?:\\\\.|[^\"\\\\])*\"(?=\\s*:))",
            "(?<string>\"(?:\\\\.|[^\"\\\\])*\")",
            "(?<number>-?\\b\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?\\b)",
            "(?<constant>\\b(?:true|false|null)\\b)",
            "(?<punctuation>[{}\\[\\]:,])"));

    private static final Pattern BASH = Pattern.compile(String.join("|",
            "(?<comment>(?:^|(?<=[\\s;]))#[^\\n]*)",
            "(?<string>\"(?:\\\\.|[^\"\\\\])*\"|'[^']*')",
            "(?<variable>\\$\\{[^}\\n]*\\}|\\$[A-Za-z_]\\w*|\\$[@#?$!*0-9-])",
            "(?<keyword>\\b(?:if|then|else|elif|fi|for|while|until|do|done|case|esac|in|function|select|return"
                    + "|local|export|readonly|declare|unset|shift|break|continue|exit|source|alias|set|trap)\\b)",
            "(?<constant>\\b(?:true|false)\\b)",
            "(?<number>\\b\\d+\\b)"), Pattern.MULTILINE);

    private static final Pattern YAML = Pattern.compile(String.join("|",
            "(?<comment>(?:^|(?<=\\s))#[^\\n]*)",
            "(?<property>^[ \\t]*(?:-[ \\t]+)?[^\\s#:\"'][^:\\n#]*?(?=[ \\t]*:(?:[ \\t]|$)))",
            "(?<string>" + STRING + ")",
            "(?<constant>\\b(?:true|false|null|yes|no|on|off|~)\\b)",
            "(?<number>(?<![\\w.])-?\\d+(?:\\.\\d+)?(?![\\w.]))",
            "(?<punctuation>^[ \\t]*-(?=[ \\t])|---|\\.\\.\\.|[|>](?=[ \\t]*$))"), Pattern.MULTILINE);

    private static final Pattern XML = Pattern.compile(String.join("|",
            "(?<comment><!--[\\s\\S]*?(?:-->|$))",
            "(?<keyword><\\?[\\w-]+|\\?>|<!\\[CDATA\\[|\\]\\]>|<![A-Z]+)",
            "(?<tag></?[A-Za-z_][\\w:.-]*|/?>)",
            "(?<attribute>\\b[A-Za-z_][\\w:.-]*(?=\\s*=))",
            "(?<string>\"[^\"]*\"|'[^']*')",
            "(?<constant>&[#\\w]+;)"));

    private static final List<String> GROUPS = List.of("comment", "string", "annotation", "keyword", "constant",
            "type", "number", "property", "variable", "tag", "attribute", "punctuation");

    /** The language a name or file extension names, or {@code null} for one without a highlighter. */
    static Pattern patternFor(String language) {
        return switch (language == null ? "" : language.toLowerCase(Locale.ROOT)) {
            case "java" -> JAVA;
            case "json", "jsonc" -> JSON;
            case "bash", "sh", "shell", "zsh" -> BASH;
            case "yaml", "yml" -> YAML;
            case "xml", "html", "svg", "pom" -> XML;
            default -> null;
        };
    }

    /** Whether the built-in highlighter knows {@code language}. */
    public static boolean supports(String language) {
        return patternFor(language) != null;
    }

    /** The tokens of {@code code} in {@code language}, in order and not overlapping; empty for unknown languages. */
    public static List<Token> tokenize(String code, String language) {
        Pattern pattern = patternFor(language);
        if (pattern == null || code == null || code.isEmpty()) {
            return List.of();
        }
        List<Token> tokens = new ArrayList<>();
        Matcher matcher = pattern.matcher(code);
        while (matcher.find()) {
            if (matcher.end() == matcher.start()) {
                continue;
            }
            for (String group : GROUPS) {
                int start;
                try {
                    start = matcher.start(group);
                } catch (IllegalArgumentException missing) {
                    continue;
                }
                if (start >= 0) {
                    tokens.add(new Token(start, matcher.end(group), group));
                    break;
                }
            }
        }
        return List.copyOf(tokens);
    }
}
