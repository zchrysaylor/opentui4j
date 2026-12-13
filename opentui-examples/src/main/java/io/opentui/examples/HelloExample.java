package io.opentui.examples;

import io.opentui.app.App;
import io.opentui.app.AppOptions;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEventKind;
import io.opentui.layout.Align;
import io.opentui.layout.Justify;
import io.opentui.style.BorderStyle;
import io.opentui.style.Span;
import io.opentui.theme.Theme;
import io.opentui.widget.Text;
import io.opentui.widget.View;

/**
 * A minimal, welcoming opentui4j starter: a centered card with a styled greeting, a pressable counter button, and a
 * status line that reports the last key and mouse events.
 *
 * <p>Press Tab to focus the button, Enter or Space (or click it) to count, and {@code q} or Ctrl+C to quit.
 */
public final class HelloExample {
    /** Label of the counter button; also used by smoke tests to find it. */
    static final String BUTTON_PREFIX = " Pressed ";

    private HelloExample() {}

    public static void main(String[] args) {
        try (App app = App.create(AppOptions.defaults().withTitle("opentui4j · hello"))) {
            build(app);
            app.run();
        }
    }

    /** Mounts the hello UI on {@code app.root()}. */
    public static void build(App app) {
        Theme theme = app.theme();
        View root = app.root();
        root.column().justify(Justify.CENTER).alignItems(Align.CENTER).bg(theme.background());

        View card = new View(app)
                .column()
                .gap(1)
                .padding(1, 3)
                .border(BorderStyle.ROUNDED)
                .borderColor(theme.accent())
                .bg(theme.surface())
                .title(" opentui4j ")
                .titleColor(theme.accent());

        Text greeting = new Text(app).spans(
                Span.plain("Hello, ").fg(theme.foreground()),
                Span.plain("terminal").fg(theme.accent()).bold(),
                Span.plain(" from ").fg(theme.foreground()),
                Span.plain("Java 27").fg(theme.focus()).bold().underline(),
                Span.plain("!").fg(theme.foreground()));
        Text subtitle = new Text(app).spans(
                Span.plain("OpenTUI Core").fg(theme.warning()).italic(),
                Span.plain(" via the Foreign Function & Memory API").fg(theme.muted()).italic());

        int[] count = {0};
        Text buttonLabel = new Text(app, buttonText(0)).fg(theme.accentForeground()).bold();
        View button = new View(app)
                .row()
                .alignSelf(Align.CENTER)
                .padding(0, 1)
                .bg(theme.accent())
                .focusable(true)
                .add(buttonLabel);
        Runnable press = () -> buttonLabel.text(buttonText(++count[0]));
        button.onFocus((cx, focused) -> {
            button.bg(focused ? theme.focus() : theme.accent());
            buttonLabel.fg(theme.accentForeground());
        });
        button.onKey((cx, key) -> {
            if (key.isPress() && (key.matches("enter") || key.matches("space"))) {
                press.run();
                cx.stopPropagation();
            }
        });
        button.onMouse((cx, event) -> {
            if (event.kind() == MouseEventKind.DOWN && event.button() == MouseButton.LEFT) {
                press.run();
            }
        });

        Text status = new Text(app, "Waiting for input…").fg(theme.muted());
        Text help = new Text(app).spans(
                Span.plain("Tab").fg(theme.focus()).bold(),
                Span.plain(" focus · ").fg(theme.muted()),
                Span.plain("Enter").fg(theme.focus()).bold(),
                Span.plain(" press · ").fg(theme.muted()),
                Span.plain("q").fg(theme.focus()).bold(),
                Span.plain(" quit").fg(theme.muted()));

        card.add(greeting, subtitle, button, status, help);
        root.add(card);

        // Observe every key before widgets see it, without consuming it.
        app.onKeyCapture((cx, key) -> {
            if (key.isPress()) {
                status.text("Last key: " + key.toShortcut()).fg(theme.foreground());
            }
        });
        app.onMouse((cx, event) -> {
            if (event.kind() != MouseEventKind.MOVE) {
                status.text("Last mouse: " + event.kind().name().toLowerCase() + " at " + event.x() + "," + event.y())
                        .fg(theme.foreground());
            }
        });
        // Keys no widget handled: q quits (Ctrl+C is handled by the app's default).
        app.onKey((cx, key) -> {
            if (key.isPress() && key.matches("q")) {
                cx.quit();
            }
        });
    }

    static String buttonText(int count) {
        return BUTTON_PREFIX + count + (count == 1 ? " time " : " times ");
    }
}
