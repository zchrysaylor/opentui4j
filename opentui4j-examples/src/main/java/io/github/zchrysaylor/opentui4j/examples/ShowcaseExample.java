package io.github.zchrysaylor.opentui4j.examples;

import static io.github.zchrysaylor.opentui4j.style.StyledText.bold;
import static io.github.zchrysaylor.opentui4j.style.StyledText.fg;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable.LineSign;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable;
import io.github.zchrysaylor.opentui4j.renderable.ScrollBoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SelectOption;
import io.github.zchrysaylor.opentui4j.renderable.SelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SliderRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TabSelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextTableRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextareaRenderable;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * A tour of the OpenTUI Core widgets: a form, a styled text table with a log, highlighted code beside a diff, and native
 * Markdown, one per tab.
 *
 * <p>Tab moves focus, Left/Right switch tabs (when the focused widget doesn't use them), and {@code q} quits.
 */
public final class ShowcaseExample {
    static final List<String> TABS = List.of("Form", "Data", "Code & Diff", "Markdown");

    static final String JAVA_SOURCE = """
            package demo;

            /** Greets the terminal. */
            public final class Main {
                private static final int TIMES = 3;

                public static void main(String[] args) {
                    for (int i = 0; i < TIMES; i++) {
                        System.out.println("Hi #" + i);
                    }
                }
            }""";

    static final String DIFF_BEFORE = """
            record Point(int x, int y) {
                int sum() {
                    return x + y;
                }
            }
            """;

    static final String DIFF_AFTER = """
            record Point(int x, int y) {
                int sum() {
                    return Math.addExact(x, y);
                }

                Point flip() {
                    return new Point(y, x);
                }
            }
            """;

    static final String MARKDOWN = """
            # opentui4j

            Native **Markdown** rendering with *inline* formatting, `code spans`, and ~~strikethrough~~.

            ## Features

            - Flexbox layout through Yoga
            - Styled text, borders, and **themes**
            - Editors, tables, diffs, and more

            ```java
            try (App app = App.create()) {
                app.run();
            }
            ```

            | Renderable | Focusable | Notes            |
            |------------|-----------|------------------|
            | Input      | yes       | single line      |
            | TextTable  | no        | rich styled grid |
            | Markdown   | no        | this very tab    |
            """;

    private ShowcaseExample() {}

    public static void main(String[] args) {
        try (App app = App.create(AppOptions.themed().withTitle("opentui4j · showcase"))) {
            build(app);
            app.run();
        }
    }

    /** Mounts the showcase on {@code app.root()}. */
    public static void build(App app) {
        Theme theme = app.theme();
        BoxRenderable root = app.root();
        root.column().bg(theme.background());

        BoxRenderable header = new BoxRenderable(app).row().height(1).padding(0, 1).bg(theme.accent())
                .add(new TextRenderable(app).spans(
                        Span.plain("opentui4j").fg(theme.accentForeground()).bold(),
                        Span.plain("  ·  OpenTUI Core showcase").fg(theme.accentForeground())));

        TabSelectRenderable tabs = new TabSelectRenderable(app).options(TABS.toArray(String[]::new)).tabWidth(16)
                .showDescription(false).wrapSelection(true);

        ScrollBoxRenderable log = logPane(app, theme);
        List<BoxRenderable> panels = List.of(formPanel(app, theme, log), dataPanel(app, theme, log), codePanel(app, theme),
                markdownPanel(app));
        BoxRenderable content = new BoxRenderable(app).column().grow(1).padding(0, 1);
        panels.forEach(content::add);

        TextRenderable footer = new TextRenderable(app).spans(
                Span.plain(" Tab").fg(theme.focus()).bold(), Span.plain(": focus  |  ").fg(theme.muted()),
                Span.plain("Left/Right").fg(theme.focus()).bold(), Span.plain(": switch tabs  |  ").fg(theme.muted()),
                Span.plain("q").fg(theme.focus()).bold(), Span.plain(": quit").fg(theme.muted()));
        BoxRenderable footerBar = new BoxRenderable(app).row().height(1).bg(theme.surface()).add(footer);

        root.add(header, tabs, content, footerBar);

        Runnable sync = () -> {
            for (int i = 0; i < panels.size(); i++) {
                panels.get(i).visible(i == tabs.selectedIndex());
            }
        };
        tabs.onChange((cx, index, option) -> {
            sync.run();
            appendLog(app, log, theme, "Switched to tab " + option.name());
        });
        sync.run();
        tabs.focus();

        // Keys no focused renderable consumed.
        app.onKey((cx, key) -> {
            if (!key.isPress()) {
                return;
            }
            if (key.matches("q")) {
                cx.quit();
            } else if (key.matches("left") || key.matches("right")) {
                int delta = key.matches("left") ? -1 : 1;
                tabs.selectedIndex(Math.floorMod(tabs.selectedIndex() + delta, TABS.size()));
                sync.run();
                cx.stopPropagation();
            }
        });
    }

    // ---- Form -------------------------------------------------------------------------------------------------------

    private static BoxRenderable formPanel(App app, Theme theme, ScrollBoxRenderable log) {
        InputRenderable name = new InputRenderable(app).width(32).placeholder("Your name");
        TextareaRenderable notes = new TextareaRenderable(app).width(32).height(4).placeholder("Notes…");
        TextRenderable volumeLabel = new TextRenderable(app, "Volume: 50").fg(theme.foreground());
        SliderRenderable volume = new SliderRenderable(app).min(0).max(100).step(5).value(50).width(32).height(1);
        SelectRenderable priority = new SelectRenderable(app).options(List.of(
                SelectOption.of("Low", "Whenever"),
                SelectOption.of("Medium", "This week"),
                SelectOption.of("High", "Today"),
                SelectOption.of("Critical", "Right now"))).width(28).height(8);
        TextRenderable summary = new TextRenderable(app, "").fg(theme.accent());

        Runnable refresh = () -> {
            String who = name.value().isBlank() ? "anonymous" : name.value();
            String level = priority.selectedOption().map(SelectOption::name).orElse("-");
            summary.text("Summary: " + who + " · volume " + (int) volume.value() + " · priority " + level + " · "
                    + notes.text().length() + " chars of notes");
        };
        name.onInput((cx, value) -> refresh.run());
        name.onSubmit((cx, value) -> appendLog(app, log, theme, "Submitted name " + value));
        notes.onInput((cx, value) -> refresh.run());
        volume.onChange((cx, value) -> {
            volumeLabel.text("Volume: " + value.intValue());
            refresh.run();
        });
        priority.onChange((cx, index, option) -> refresh.run());
        refresh.run();

        BoxRenderable left = new BoxRenderable(app).column().gap(0).children(
                label(app, theme, "Name"), name,
                label(app, theme, "Notes"), notes,
                volumeLabel, volume);
        BoxRenderable right = new BoxRenderable(app).column().children(label(app, theme, "Priority"), priority);
        BoxRenderable fields = new BoxRenderable(app).row().gap(4).children(left, right);
        return new BoxRenderable(app).column().gap(1).grow(1).padding(1, 0).children(fields, summary);
    }

    private static TextRenderable label(App app, Theme theme, String text) {
        return new TextRenderable(app, text).fg(theme.muted()).bold();
    }

    // ---- Data -------------------------------------------------------------------------------------------------------

    private static BoxRenderable dataPanel(App app, Theme theme, ScrollBoxRenderable log) {
        // Rich cells: every cell is StyledText, so the status column carries its own color.
        List<List<StyledText>> rows = new ArrayList<>();
        rows.add(List.of(header("Renderable"), header("Kind"), header("Lines"), header("Status")));
        String[][] data = {
            {"BoxRenderable", "container", "77", "stable"},
            {"TextRenderable", "content", "146", "stable"},
            {"Input", "editor", "219", "stable"},
            {"Textarea", "editor", "269", "stable"},
            {"Select", "list", "370", "stable"},
            {"TabSelect", "list", "328", "stable"},
            {"TextTable", "data", "1290", "stable"},
            {"Code", "content", "1070", "beta"},
            {"Diff", "content", "1040", "beta"},
            {"Markdown", "content", "1210", "beta"},
        };
        for (String[] row : data) {
            Color status = row[3].equals("stable") ? theme.success() : theme.warning();
            rows.add(List.of(StyledText.of(row[0]), StyledText.of(fg(theme.muted(), row[1])), StyledText.of(row[2]),
                    StyledText.of(fg(status, row[3]))));
        }
        TextTableRenderable table = new TextTableRenderable(app, rows)
                .columnAlignments(List.of(Alignment.LEFT, Alignment.LEFT, Alignment.RIGHT, Alignment.LEFT))
                .borderStyle(BorderStyle.ROUNDED).borderColor(theme.border()).cellPaddingX(1);
        appendLog(app, log, theme, "Loaded " + (table.rowCount() - 1) + " renderables");

        BoxRenderable tableBox = new BoxRenderable(app).column().grow(2).border(BorderStyle.ROUNDED).title(" Renderables ")
                .add(table);
        BoxRenderable logBox = new BoxRenderable(app).column().grow(1).border(BorderStyle.ROUNDED).title(" Log ")
                .focusedBorderColor(theme.focus()).add(log.grow(1));
        return new BoxRenderable(app).row().gap(1).grow(1).padding(1, 0).children(tableBox, logBox);
    }

    private static StyledText header(String text) {
        return StyledText.of(bold(text));
    }

    private static ScrollBoxRenderable logPane(App app, Theme theme) {
        ScrollBoxRenderable log = new ScrollBoxRenderable(app).scrollY(true).stickyScroll(true)
                .stickyStart(ScrollBoxRenderable.StickyEdge.BOTTOM);
        appendLog(app, log, theme, "Showcase started");
        return log;
    }

    private static void appendLog(App app, ScrollBoxRenderable log, Theme theme, String message) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        log.add(new TextRenderable(app).spans(Span.plain(time + " ").fg(theme.muted()),
                Span.plain(message).fg(theme.foreground())));
    }

    // ---- Code & Diff ------------------------------------------------------------------------------------------------

    private static BoxRenderable codePanel(App app, Theme theme) {
        // LineNumberRenderable wraps its target, as in @opentui/core: the gutter follows the code's visual rows.
        CodeRenderable code = new CodeRenderable(app, JAVA_SOURCE, "java");
        LineNumberRenderable numbered = new LineNumberRenderable(app, code).grow(1)
                .setLineSign(8, LineSign.before("▶", theme.accent()))
                .highlightLines(8, 8, theme.surface());
        BoxRenderable codeBox = new BoxRenderable(app).row().grow(3).border(BorderStyle.ROUNDED).title(" Main.java ")
                .add(numbered);

        DiffRenderable diff = new DiffRenderable(app).compare(DIFF_BEFORE, DIFF_AFTER).grow(1);
        BoxRenderable diffBox = new BoxRenderable(app).column().grow(2).border(BorderStyle.ROUNDED)
                .title(" Point.java  +" + diff.added() + " -" + diff.removed() + " ").add(diff);
        return new BoxRenderable(app).row().gap(1).grow(1).padding(1, 0).alignItems(Align.STRETCH)
                .children(codeBox, diffBox);
    }

    // ---- Markdown ---------------------------------------------------------------------------------------------------

    private static BoxRenderable markdownPanel(App app) {
        ScrollBoxRenderable scroll = new ScrollBoxRenderable(app).scrollY(true).grow(1);
        scroll.add(new MarkdownRenderable(app, MARKDOWN));
        return new BoxRenderable(app).column().grow(1).padding(1, 0).add(scroll);
    }
}
