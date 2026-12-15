package io.github.zchrysaylor.opentui4j.style;

import java.util.Objects;

/**
 * A run of text with one {@link Style}. Immutable: every builder method returns a new span with its style patched.
 *
 * <pre>{@code
 * Span done = Span.plain("done").fg(Color.GREEN).bold();
 * }</pre>
 */
public record Span(String text, Style style) {
    public Span {
        Objects.requireNonNull(text, "text");
        style = Objects.requireNonNullElse(style, Style.empty());
    }

    public static Span plain(String text) {
        return new Span(text, Style.empty());
    }

    public static Span of(String text, Color fg) {
        return new Span(text, Style.of(fg));
    }

    public static Span of(String text, Style style) {
        return new Span(text, style);
    }

    /** Patches this span's style with {@code patch}, as {@link Style#merge(Style)} does. */
    public Span style(Style patch) {
        return new Span(text, style.merge(patch));
    }

    public Span fg(Color color) {
        return new Span(text, style.fg(color));
    }

    public Span bg(Color color) {
        return new Span(text, style.bg(color));
    }

    public Span attributes(Attributes attributes) {
        return new Span(text, style.add(attributes));
    }

    public Span bold() {
        return attributes(Attributes.BOLD);
    }

    public Span dim() {
        return attributes(Attributes.DIM);
    }

    public Span italic() {
        return attributes(Attributes.ITALIC);
    }

    public Span underline() {
        return attributes(Attributes.UNDERLINE);
    }

    public Span inverse() {
        return attributes(Attributes.INVERSE);
    }

    public Span strikethrough() {
        return attributes(Attributes.STRIKETHROUGH);
    }

    public Span blink() {
        return attributes(Attributes.BLINK);
    }

    public Span hidden() {
        return attributes(Attributes.HIDDEN);
    }

    /** Makes the span an OSC 8 hyperlink. */
    public Span link(String url) {
        return new Span(text, style.link(url));
    }

    /** The span's hyperlink URL, or {@code null}. */
    public String linkUrl() {
        return style.link();
    }

    public boolean isEmpty() {
        return text.isEmpty();
    }
}
