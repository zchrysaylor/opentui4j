package io.github.zchrysaylor.opentui4j.examples;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.CodeRenderable;
import io.github.zchrysaylor.opentui4j.renderable.DiffRenderable;
import io.github.zchrysaylor.opentui4j.renderable.InputRenderable;
import io.github.zchrysaylor.opentui4j.renderable.LineNumberRenderable;
import io.github.zchrysaylor.opentui4j.renderable.MarkdownRenderable;
import io.github.zchrysaylor.opentui4j.renderable.ScrollBoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SelectOption;
import io.github.zchrysaylor.opentui4j.renderable.SelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.SliderRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TabSelectRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TableRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextareaRenderable;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * A tour of the OpenTUI Core widgets: a form, a data table with a log, highlighted code beside a diff, and native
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
            | Table      | yes       | rows and columns |
            | Markdown   | no        | this very tab    |
            """;

    private ShowcaseExample() {}

    public static void main(String[] args) {
        try (App app = App.create(AppOptions.defaults().withTitle("opentui4j · showcase"))) {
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
                .wrapSelection(true);

        ScrollBoxRenderable log = logPane(app, theme);
        List<BoxRenderable> panels = List.of(formPanel(app, theme, log), dataPanel(app, theme, log), codePanel(app),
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
        tabs.onChange((cx, index) -> {
            sync.run();
            appendLog(app, log, theme, "Switched to tab " + TABS.get(index));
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
        name.onChange((cx, value) -> refresh.run());
        name.onSubmit((cx, value) -> appendLog(app, log, theme, "Submitted name " + value));
        notes.onChange((cx, value) -> refresh.run());
        volume.onChange((cx, value) -> {
            volumeLabel.text("Volume: " + value.intValue());
            refresh.run();
        });
        priority.onChange((cx, index) -> refresh.run());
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
        TableRenderable table = new TableRenderable(app)
                .columns(List.of(
                        TableRenderable.Column.of("Renderable", new TableRenderable.Fixed(14)),
                        TableRenderable.Column.of("Kind"),
                        new TableRenderable.Column("Lines", new TableRenderable.Fixed(7), Alignment.RIGHT),
                        TableRenderable.Column.of("Status")))
                .rows(List.of(
                        List.of("BoxRenderable", "container", "77", "stable"),
                        List.of("TextRenderable", "content", "146", "stable"),
                        List.of("Input", "editor", "219", "stable"),
                        List.of("Textarea", "editor", "269", "stable"),
                        List.of("Select", "list", "370", "stable"),
                        List.of("TabSelect", "list", "328", "stable"),
                        List.of("Table", "data", "416", "stable"),
                        List.of("Code", "content", "419", "beta"),
                        List.of("Diff", "content", "575", "beta"),
                        List.of("Markdown", "content", "310", "beta")))
                .striped(true)
                .selectedRow(0);
        table.onChange((cx, row) -> appendLog(app, log, theme, "Selected " + table.rows().get(row).getFirst()));

        BoxRenderable tableBox = new BoxRenderable(app).column().grow(2).border(BorderStyle.ROUNDED).title(" Renderables ")
                .focusedBorderColor(theme.focus()).add(table.grow(1));
        BoxRenderable logBox = new BoxRenderable(app).column().grow(1).border(BorderStyle.ROUNDED).title(" Log ")
                .focusedBorderColor(theme.focus()).add(log.grow(1));
        return new BoxRenderable(app).row().gap(1).grow(1).padding(1, 0).children(tableBox, logBox);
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

    private static BoxRenderable codePanel(App app) {
        // The standalone LineNumberRenderable gutter replaces CodeRenderable's built-in one.
        CodeRenderable code = new CodeRenderable(app, JAVA_SOURCE, "java").showLineNumbers(false).grow(1);
        LineNumberRenderable gutter = new LineNumberRenderable(app).lineCount(code.lineCount()).activeLine(6);
        BoxRenderable codeBox = new BoxRenderable(app).row().grow(3).border(BorderStyle.ROUNDED).title(" Main.java ")
                .children(gutter, code);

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
