package io.github.zchrysaylor.opentui4j.examples;

import static io.github.zchrysaylor.opentui4j.style.StyledText.bold;
import static io.github.zchrysaylor.opentui4j.style.StyledText.fg;
import static io.github.zchrysaylor.opentui4j.style.StyledText.italic;
import static io.github.zchrysaylor.opentui4j.style.StyledText.underline;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.AppOptions;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEventKind;
import io.github.zchrysaylor.opentui4j.layout.Align;
import io.github.zchrysaylor.opentui4j.layout.Justify;
import io.github.zchrysaylor.opentui4j.renderable.BoxRenderable;
import io.github.zchrysaylor.opentui4j.renderable.TextRenderable;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Span;
import io.github.zchrysaylor.opentui4j.style.StyledText;
import io.github.zchrysaylor.opentui4j.theme.Theme;

/**
 * A minimal, welcoming opentui4j starter: a centered card with a styled greeting, a pressable counter button, and a
 * status line that reports the last key and mouse events.
 *
 * <p>Press Tab to focus the button, Enter or Space (or click it) to count, and {@code q} or Ctrl+C to quit.
 */
public final class HelloExample {
    private HelloExample() {}

    public static void main(String[] args) {
        try (App app = App.create(AppOptions.themed().withTitle("opentui4j · hello"))) {
            build(app);
            app.run();
        }
    }

    /** Mounts the hello UI on {@code app.root()}. */
    public static void build(App app) {
        Theme theme = app.theme();
        BoxRenderable root = app.root();
        root.column().justify(Justify.CENTER).alignItems(Align.CENTER).bg(theme.background());

        BoxRenderable card = new BoxRenderable(app)
                .column()
                .gap(1)
                .padding(1, 3)
                .border(BorderStyle.ROUNDED)
                .borderColor(theme.accent())
                .bg(theme.surface())
                .title(" opentui4j ")
                .titleColor(theme.accent());

        // StyledText joins plain strings and styled spans, like @opentui/core's t`...` template.
        TextRenderable greeting = new TextRenderable(app, StyledText.t(
                "Hello, ",
                bold(fg(theme.accent(), "terminal")),
                " from ",
                underline(bold(fg(theme.focus(), "Java 27"))),
                "!")).fg(theme.foreground());
        TextRenderable subtitle = new TextRenderable(app, StyledText.t(
                italic(fg(theme.warning(), "OpenTUI Core")),
                italic(fg(theme.muted(), " via the Foreign Function & Memory API"))));

        int[] count = {0};
        TextRenderable buttonLabel = new TextRenderable(app, buttonText(0)).fg(theme.accentForeground()).bold();
        BoxRenderable button = new BoxRenderable(app)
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

        TextRenderable status = new TextRenderable(app, "Waiting for input…").fg(theme.muted());
        TextRenderable help = new TextRenderable(app).spans(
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
        return " Pressed " + count + (count == 1 ? " time " : " times ");
    }
}
