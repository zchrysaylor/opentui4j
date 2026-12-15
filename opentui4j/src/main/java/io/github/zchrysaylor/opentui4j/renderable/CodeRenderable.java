package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Context;
import io.github.zchrysaylor.opentui4j.nativeapi.EditorViewport;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionColors;
import io.github.zchrysaylor.opentui4j.nativeapi.SelectionUnit;
import io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle;
import io.github.zchrysaylor.opentui4j.nativeapi.TextBuffer;
import io.github.zchrysaylor.opentui4j.nativeapi.TextView;
import io.github.zchrysaylor.opentui4j.nativeapi.WrapMode;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Style;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import io.github.zchrysaylor.opentui4j.theme.ThemeMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Read-only source code over a native {@link TextBuffer} and {@link TextView}, with an optional
 * {@link LineNumberRenderable} gutter and a built-in lightweight highlighter for {@code java}, {@code json}, {@code bash} /
 * {@code sh}, {@code yaml}, and {@code xml} (keywords, strings, comments, numbers, types, annotations, and so on).
 * Other languages show as plain text.
 *
 * <p>Token styles are registered by name ({@code keyword}, {@code string}, {@code comment}, ...) in a native
 * {@link SyntaxStyle} the buffer uses; highlights are painted through OpenTUI's native syntax layer
 * ({@code ot_text_buffer_set_layer}), so changing {@link #fg(Color)} or {@link #tokenStyle(String, Style)} restyles
 * in O(1) without re-tokenizing. Large sources in interactive apps are tokenized off the UI thread on a virtual
 * thread. While focused, Up / Down / j / k scroll a line, PageUp / PageDown a view, Home / End to the ends; the
 * wheel scrolls 3 lines.
 */
public class CodeRenderable extends Renderable<CodeRenderable> {
    /** A highlighted range of the source: UTF-16 indices {@code start..end} and its token kind. */
    public record Token(int start, int end, String kind) {}

    /** Token kinds the built-in highlighter produces. */
    public static final List<String> TOKEN_KINDS = List.of("keyword", "string", "comment", "number", "type",
            "annotation", "constant", "property", "variable", "tag", "attribute", "punctuation");

    private static final int SYNTAX_LAYER_ID = 0;
    /** Interactive sources at or above this character length tokenize on a virtual thread to keep the UI smooth. */
    private static final int ASYNC_HIGHLIGHT_THRESHOLD = 8 * 1024;

    private record ByteRuns(int[] starts, int[] ends, String[] kinds, int count, int totalUtf8Bytes) {}

    private final TextBuffer buffer;
    private final TextView view;
    private final SyntaxStyle syntaxStyle;
    private final ViewNode body;
    private final LineNumberRenderable gutter;
    private final Map<String, Style> styles = new LinkedHashMap<>();
    private String content = "";
    private String language = "";
    private WrapMode wrapMode = WrapMode.NONE;
    private int lineCount = 1;
    private int scroll;
    private Color fg;
    private long highlightGeneration;

    /** The text view node, a leaf that the native text view paints. */
    final class ViewNode extends Renderable<ViewNode> {
        ViewNode(App app) {
            super(app, NodeKind.TEXT_VIEW);
            addHooks(Hooks.RESIZE);
        }

        @Override
        protected void handleResize(Cx cx, int width, int height) {
            applyScroll();
        }

        @Override
        public boolean isSelectable() {
            return true;
        }

        @Override
        public void dispatchSelect(int anchorX, int anchorY, int focusX, int focusY, boolean extend,
                SelectionUnit unit) {
            if (isDestroyed() || app().isClosed()) {
                return;
            }
            Rect rect = layout();
            Theme theme = app().theme();
            SelectionColors colors = new SelectionColors(theme.selectionForeground(), theme.selection());
            if (view.selectLocal(anchorX - rect.x(), anchorY - rect.y(), focusX - rect.x(), focusY - rect.y(),
                    extend, unit, colors)) {
                requestRender();
            }
        }

        @Override
        public void dispatchClearSelection() {
            if (!isDestroyed() && !app().isClosed()) {
                view.clearSelection();
                requestRender();
            }
        }

        @Override
        public String selectedText() {
            if (isDestroyed() || app().isClosed()) {
                return null;
            }
            String text = view.selectedText();
            return text == null || text.isEmpty() ? null : text;
        }
    }

    public CodeRenderable(App app) {
        this(app, "", "");
    }

    public CodeRenderable(App app, String content, String language) {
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
        gutter = new LineNumberRenderable(app);
        body = new ViewNode(app).grow(1);
        body.node().setTextView(view);
        super.insert(0, gutter);
        super.insert(1, body);
        focusable(true);
        code(content, language);
    }

    @Override
    public CodeRenderable add(Renderable<?> child) {
        throw new UnsupportedOperationException("CodeRenderable manages its own internal children");
    }

    @Override
    public CodeRenderable insert(int index, Renderable<?> child) {
        throw new UnsupportedOperationException("CodeRenderable manages its own internal children");
    }

    @Override
    public CodeRenderable remove(Renderable<?> child) {
        throw new UnsupportedOperationException("CodeRenderable manages its own internal children");
    }

    @Override
    public CodeRenderable clearChildren() {
        throw new UnsupportedOperationException("CodeRenderable manages its own internal children");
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
    public CodeRenderable code(String content, String language) {
        this.content = Objects.requireNonNullElse(content, "").replace("\r\n", "\n");
        this.language = Objects.requireNonNullElse(language, "").toLowerCase(Locale.ROOT);
        lineCount = countLines(this.content);
        highlight();
        gutter.lineCount(lineCount);
        scroll = Math.clamp(scroll, 0, Math.max(0, lineCount - 1));
        applyScroll();
        return this;
    }

    private static int countLines(String text) {
        int newlines = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                newlines++;
            }
        }
        int lines = newlines + 1;
        if (text.endsWith("\n") && lines > 1) {
            lines--;
        }
        return Math.max(1, lines);
    }

    public CodeRenderable content(String content) {
        return code(content, language);
    }

    public CodeRenderable language(String language) {
        return code(content, language);
    }

    /** Alias for {@link #language(String)}, matching {@code @opentui/core}'s {@code filetype}. */
    public CodeRenderable filetype(String filetype) {
        return language(filetype);
    }

    public String content() {
        return content;
    }

    public String language() {
        return language;
    }

    /** Alias for {@link #language()}, matching {@code @opentui/core}'s {@code filetype}. */
    public String filetype() {
        return language;
    }

    public int lineCount() {
        return lineCount;
    }

    public CodeRenderable showLineNumbers(boolean show) {
        gutter.visible(show);
        return this;
    }

    public boolean isShowLineNumbers() {
        return gutter.isVisible();
    }

    /** The line-number gutter. */
    public LineNumberRenderable lineNumbers() {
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

    /** The color of text outside tokens. Updates natively in O(1) without re-tokenizing. */
    public CodeRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        buffer.setDefaults(fg, null, null);
        requestRender();
        return this;
    }

    /** Replaces the style of a token kind, such as {@code "keyword"}. Updates natively in O(1) without re-tokenizing. */
    public CodeRenderable tokenStyle(String kind, Style style) {
        styles.put(Objects.requireNonNull(kind, "kind"), Objects.requireNonNull(style, "style"));
        syntaxStyle.register(kind, style.fg(), style.bg(), style.attributes());
        requestRender();
        return this;
    }

    public Style tokenStyle(String kind) {
        return styles.get(kind);
    }

    /** Sets text wrapping mode, matching {@code @opentui/core}'s {@code wrapMode}. */
    public CodeRenderable wrapMode(WrapMode mode) {
        this.wrapMode = Objects.requireNonNull(mode, "mode");
        view.setWrapMode(this.wrapMode);
        scroll = Math.clamp(scroll, 0, maxScroll());
        applyScroll();
        return this;
    }

    /** Alias for {@link #wrapMode(WrapMode)}. */
    public CodeRenderable wrap(WrapMode mode) {
        return wrapMode(mode);
    }

    public WrapMode wrapMode() {
        return wrapMode;
    }

    private void highlight() {
        long gen = ++highlightGeneration;
        buffer.setText(content);
        Grammar grammar = grammarFor(language);
        if (grammar == null || content.isEmpty()) {
            requestRender();
            return;
        }
        String src = content;
        if (!app().isHeadless() && src.length() >= ASYNC_HIGHLIGHT_THRESHOLD) {
            requestRender();
            app().spawn(() -> tokenizeBytes(src, grammar), (cx, runs) -> {
                if (!isDestroyed() && !app().isClosed() && gen == highlightGeneration) {
                    applyLayer(runs);
                }
            });
            return;
        }
        applyLayer(tokenizeBytes(src, grammar));
    }

    private void applyLayer(ByteRuns runs) {
        if (runs.count() == 0) {
            requestRender();
            return;
        }
        Context context = app().context();
        int count = runs.count();
        int[] groupSets = new int[count];
        for (int i = 0; i < count; i++) {
            groupSets[i] = context.internGroupSet(runs.kinds()[i]);
        }
        buffer.setHighlightLayer(SYNTAX_LAYER_ID, 0, runs.totalUtf8Bytes(), runs.starts(), runs.ends(), groupSets,
                count);
        requestRender();
    }

    // ---- scrolling ----------------------------------------------------------------------------------------------

    /** The first line shown. */
    public int scrollOffset() {
        return scroll;
    }

    /** Alias for {@link #scrollOffset()}. */
    public int scrollTop() {
        return scroll;
    }

    /** Alias for {@link #scrollTo(int)}. */
    public CodeRenderable scrollTop(int line) {
        return scrollTo(line);
    }

    /** Shows {@code line} first, clamped so the view stays filled. */
    public CodeRenderable scrollTo(int line) {
        scroll = Math.clamp(line, 0, maxScroll());
        applyScroll();
        return this;
    }

    private int viewHeight() {
        int h = body.layout(Observation.PAINT).intHeight();
        return Math.max(1, h > 0 ? h : layout().intHeight());
    }

    private int visualLineCount() {
        if (wrapMode == WrapMode.NONE) {
            return lineCount;
        }
        int width = body.layout(Observation.PAINT).intWidth();
        if (width <= 0) {
            return lineCount;
        }
        return Math.max(lineCount, view.measure(width)[0]);
    }

    private int maxScroll() {
        return Math.max(0, visualLineCount() - viewHeight());
    }

    private void applyScroll() {
        int width = Math.max(0, body.layout(Observation.PAINT).intWidth());
        int height = Math.max(0, body.layout(Observation.PAINT).intHeight());
        scroll = Math.clamp(scroll, 0, maxScroll());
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
        if (!RenderableKeys.plainKey(key)) {
            return false;
        }
        int page = Math.max(1, viewHeight() - 1);
        return RenderableKeys.lineScrollKey(key, page, this::scrollBy, this::scrollTo, maxScroll());
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        return RenderableKeys.wheelScroll(event, this::scrollBy);
    }

    @Override
    protected void onDestroy() {
        highlightGeneration++;
        if (!body.node().isClosed()) {
            body.node().setTextView(null);
        }
        view.close();
        buffer.close();
        syntaxStyle.close();
    }

    // ---- highlighter --------------------------------------------------------------------------------------------

    private record Grammar(Pattern pattern, int[] groupIndices, String[] groupKinds) {
        static Grammar compile(String regex, int flags) {
            Pattern p = Pattern.compile(regex, flags);
            Map<String, Integer> named = p.namedGroups();
            int[] indices = new int[named.size()];
            String[] kinds = new String[named.size()];
            int i = 0;
            for (Map.Entry<String, Integer> entry : named.entrySet()) {
                kinds[i] = entry.getKey();
                indices[i] = entry.getValue();
                i++;
            }
            return new Grammar(p, indices, kinds);
        }

        static Grammar compile(String regex) {
            return compile(regex, 0);
        }
    }

    private static final String STRING = "\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'";
    private static final String NUMBER =
            "\\b(?:0[xX][0-9a-fA-F_]+|\\d[\\d_]*(?:\\.\\d+)?(?:[eE][+-]?\\d+)?)[lLfFdD]?\\b";

    private static final Grammar JAVA = Grammar.compile(String.join("|",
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

    private static final Grammar JSON = Grammar.compile(String.join("|",
            "(?<property>\"(?:\\\\.|[^\"\\\\])*\"(?=\\s*:))",
            "(?<string>\"(?:\\\\.|[^\"\\\\])*\")",
            "(?<number>-?\\b\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?\\b)",
            "(?<constant>\\b(?:true|false|null)\\b)",
            "(?<punctuation>[{}\\[\\]:,])"));

    private static final Grammar BASH = Grammar.compile(String.join("|",
            "(?<comment>(?:^|(?<=[\\s;]))#[^\\n]*)",
            "(?<string>\"(?:\\\\.|[^\"\\\\])*\"|'[^']*')",
            "(?<variable>\\$\\{[^}\\n]*\\}|\\$[A-Za-z_]\\w*|\\$[@#?$!*0-9-])",
            "(?<keyword>\\b(?:if|then|else|elif|fi|for|while|until|do|done|case|esac|in|function|select|return"
                    + "|local|export|readonly|declare|unset|shift|break|continue|exit|source|alias|set|trap)\\b)",
            "(?<constant>\\b(?:true|false)\\b)",
            "(?<number>\\b\\d+\\b)"), Pattern.MULTILINE);

    private static final Grammar YAML = Grammar.compile(String.join("|",
            "(?<comment>(?:^|(?<=\\s))#[^\\n]*)",
            "(?<property>^[ \\t]*(?:-[ \\t]+)?[^\\s#:\"'][^:\\n#]*?(?=[ \\t]*:(?:[ \\t]|$)))",
            "(?<string>" + STRING + ")",
            "(?<constant>\\b(?:true|false|null|yes|no|on|off|~)\\b)",
            "(?<number>(?<![\\w.])-?\\d+(?:\\.\\d+)?(?![\\w.]))",
            "(?<punctuation>^[ \\t]*-(?=[ \\t])|---|\\.\\.\\.|[|>](?=[ \\t]*$))"), Pattern.MULTILINE);

    private static final Grammar XML = Grammar.compile(String.join("|",
            "(?<comment><!--[\\s\\S]*?(?:-->|$))",
            "(?<keyword><\\?[\\w-]+|\\?>|<!\\[CDATA\\[|\\]\\]>|<![A-Z]+)",
            "(?<tag></?[A-Za-z_][\\w:.-]*|/?>)",
            "(?<attribute>\\b[A-Za-z_][\\w:.-]*(?=\\s*=))",
            "(?<string>\"[^\"]*\"|'[^']*')",
            "(?<constant>&[#\\w]+;)"));

    /** The language a name or file extension names, or {@code null} for one without a highlighter. */
    private static Grammar grammarFor(String language) {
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
        return grammarFor(language) != null;
    }

    /** The tokens of {@code code} in {@code language}, in order and not overlapping; empty for unknown languages. */
    public static List<Token> tokenize(String code, String language) {
        Grammar grammar = grammarFor(language);
        if (grammar == null || code == null || code.isEmpty()) {
            return List.of();
        }
        int[] indices = grammar.groupIndices();
        String[] kinds = grammar.groupKinds();
        List<Token> tokens = new ArrayList<>();
        Matcher matcher = grammar.pattern().matcher(code);
        while (matcher.find()) {
            if (matcher.end() == matcher.start()) {
                continue;
            }
            for (int i = 0; i < indices.length; i++) {
                int start = matcher.start(indices[i]);
                if (start >= 0) {
                    tokens.add(new Token(start, matcher.end(indices[i]), kinds[i]));
                    break;
                }
            }
        }
        return List.copyOf(tokens);
    }

    private static ByteRuns tokenizeBytes(String code, Grammar grammar) {
        int[] indices = grammar.groupIndices();
        String[] kinds = grammar.groupKinds();
        int capacity = Math.max(16, code.length() / 16);
        int[] starts = new int[capacity];
        int[] ends = new int[capacity];
        String[] runKinds = new String[capacity];
        int count = 0;
        int charCursor = 0;
        int byteCursor = 0;
        Matcher matcher = grammar.pattern().matcher(code);
        while (matcher.find()) {
            int matchStart = matcher.start();
            int matchEnd = matcher.end();
            if (matchEnd == matchStart) {
                continue;
            }
            String matchedKind = null;
            for (int i = 0; i < indices.length; i++) {
                if (matcher.start(indices[i]) >= 0) {
                    matchedKind = kinds[i];
                    break;
                }
            }
            if (matchedKind == null) {
                continue;
            }
            byteCursor = advanceUtf8Bytes(code, charCursor, matchStart, byteCursor);
            int startByte = byteCursor;
            byteCursor = advanceUtf8Bytes(code, matchStart, matchEnd, byteCursor);
            int endByte = byteCursor;
            charCursor = matchEnd;
            if (endByte <= startByte) {
                continue;
            }
            if (count == starts.length) {
                int nextCap = starts.length * 2;
                starts = Arrays.copyOf(starts, nextCap);
                ends = Arrays.copyOf(ends, nextCap);
                runKinds = Arrays.copyOf(runKinds, nextCap);
            }
            starts[count] = startByte;
            ends[count] = endByte;
            runKinds[count] = matchedKind;
            count++;
        }
        byteCursor = advanceUtf8Bytes(code, charCursor, code.length(), byteCursor);
        return new ByteRuns(starts, ends, runKinds, count, byteCursor);
    }

    private static int advanceUtf8Bytes(String s, int fromChar, int toChar, int currentBytes) {
        int bytes = currentBytes;
        for (int i = fromChar; i < toChar; i++) {
            char c = s.charAt(i);
            if (c < 0x80) {
                bytes += 1;
            } else if (c < 0x800) {
                bytes += 2;
            } else if (Character.isHighSurrogate(c) && i + 1 < toChar && Character.isLowSurrogate(s.charAt(i + 1))) {
                bytes += 4;
                i++;
            } else {
                bytes += 3;
            }
        }
        return bytes;
    }
}
