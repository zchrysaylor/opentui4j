package io.opentui.examples;

import io.opentui.app.App;
import io.opentui.app.AppOptions;
import io.opentui.layout.Align;
import io.opentui.style.Alignment;
import io.opentui.style.BorderStyle;
import io.opentui.style.Span;
import io.opentui.theme.Theme;
import io.opentui.widget.Code;
import io.opentui.widget.Diff;
import io.opentui.widget.Input;
import io.opentui.widget.LineNumbers;
import io.opentui.widget.Markdown;
import io.opentui.widget.ScrollBox;
import io.opentui.widget.Select;
import io.opentui.widget.SelectOption;
import io.opentui.widget.Slider;
import io.opentui.widget.TabSelect;
import io.opentui.widget.Table;
import io.opentui.widget.Text;
import io.opentui.widget.Textarea;
import io.opentui.widget.View;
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

            | Widget   | Focusable | Notes            |
            |----------|-----------|------------------|
            | Input    | yes       | single line      |
            | Table    | yes       | rows and columns |
            | Markdown | no        | this very tab    |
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
        View root = app.root();
        root.column().bg(theme.background());

        View header = new View(app).row().height(1).padding(0, 1).bg(theme.accent()).add(new Text(app).spans(
                Span.plain("opentui4j").fg(theme.accentForeground()).bold(),
                Span.plain("  ·  OpenTUI Core widget showcase").fg(theme.accentForeground())));

        TabSelect tabs = new TabSelect(app).options(TABS.toArray(String[]::new)).tabWidth(16).wrapSelection(true);

        ScrollBox log = logPane(app, theme);
        List<View> panels = List.of(formPanel(app, theme, log), dataPanel(app, theme, log), codePanel(app),
                markdownPanel(app));
        View content = new View(app).column().grow(1).padding(0, 1);
        panels.forEach(content::add);

        Text footer = new Text(app).spans(
                Span.plain(" Tab").fg(theme.focus()).bold(), Span.plain(": focus  |  ").fg(theme.muted()),
                Span.plain("Left/Right").fg(theme.focus()).bold(), Span.plain(": switch tabs  |  ").fg(theme.muted()),
                Span.plain("q").fg(theme.focus()).bold(), Span.plain(": quit").fg(theme.muted()));
        View footerBar = new View(app).row().height(1).bg(theme.surface()).add(footer);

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

        // Keys no focused widget consumed.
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

    private static View formPanel(App app, Theme theme, ScrollBox log) {
        Input name = new Input(app).width(32).placeholder("Your name");
        Textarea notes = new Textarea(app).width(32).height(4).placeholder("Notes…");
        Text volumeLabel = new Text(app, "Volume: 50").fg(theme.foreground());
        Slider volume = new Slider(app).min(0).max(100).step(5).value(50).width(32).height(1);
        Select priority = new Select(app).options(List.of(
                SelectOption.of("Low", "Whenever"),
                SelectOption.of("Medium", "This week"),
                SelectOption.of("High", "Today"),
                SelectOption.of("Critical", "Right now"))).width(28).height(8);
        Text summary = new Text(app, "").fg(theme.accent());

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

        View left = new View(app).column().gap(0).children(
                label(app, theme, "Name"), name,
                label(app, theme, "Notes"), notes,
                volumeLabel, volume);
        View right = new View(app).column().children(label(app, theme, "Priority"), priority);
        View fields = new View(app).row().gap(4).children(left, right);
        return new View(app).column().gap(1).grow(1).padding(1, 0).children(fields, summary);
    }

    private static Text label(App app, Theme theme, String text) {
        return new Text(app, text).fg(theme.muted()).bold();
    }

    // ---- Data -------------------------------------------------------------------------------------------------------

    private static View dataPanel(App app, Theme theme, ScrollBox log) {
        Table table = new Table(app)
                .columns(List.of(
                        Table.Column.of("Widget", new Table.Fixed(14)),
                        Table.Column.of("Kind"),
                        new Table.Column("Lines", new Table.Fixed(7), Alignment.RIGHT),
                        Table.Column.of("Status")))
                .rows(List.of(
                        List.of("View", "container", "77", "stable"),
                        List.of("Text", "content", "146", "stable"),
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

        View tableBox = new View(app).column().grow(2).border(BorderStyle.ROUNDED).title(" Widgets ")
                .focusedBorderColor(theme.focus()).add(table.grow(1));
        View logBox = new View(app).column().grow(1).border(BorderStyle.ROUNDED).title(" Log ")
                .focusedBorderColor(theme.focus()).add(log.grow(1));
        return new View(app).row().gap(1).grow(1).padding(1, 0).children(tableBox, logBox);
    }

    private static ScrollBox logPane(App app, Theme theme) {
        ScrollBox log = new ScrollBox(app).scrollY(true).stickyScroll(true).stickyStart(ScrollBox.StickyEdge.BOTTOM);
        appendLog(app, log, theme, "Showcase started");
        return log;
    }

    private static void appendLog(App app, ScrollBox log, Theme theme, String message) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        log.add(new Text(app).spans(Span.plain(time + " ").fg(theme.muted()), Span.plain(message).fg(theme.foreground())));
    }

    // ---- Code & Diff ------------------------------------------------------------------------------------------------

    private static View codePanel(App app) {
        // The standalone LineNumbers gutter replaces Code's built-in one.
        Code code = new Code(app, JAVA_SOURCE, "java").showLineNumbers(false).grow(1);
        LineNumbers gutter = new LineNumbers(app).lineCount(code.lineCount()).activeLine(6);
        View codeBox = new View(app).row().grow(3).border(BorderStyle.ROUNDED).title(" Main.java ")
                .children(gutter, code);

        Diff diff = new Diff(app).compare(DIFF_BEFORE, DIFF_AFTER).grow(1);
        View diffBox = new View(app).column().grow(2).border(BorderStyle.ROUNDED)
                .title(" Point.java  +" + diff.added() + " -" + diff.removed() + " ").add(diff);
        return new View(app).row().gap(1).grow(1).padding(1, 0).alignItems(Align.STRETCH).children(codeBox, diffBox);
    }

    // ---- Markdown ---------------------------------------------------------------------------------------------------

    private static View markdownPanel(App app) {
        ScrollBox scroll = new ScrollBox(app).scrollY(true).grow(1);
        scroll.add(new Markdown(app, MARKDOWN));
        return new View(app).column().grow(1).padding(1, 0).add(scroll);
    }
}
