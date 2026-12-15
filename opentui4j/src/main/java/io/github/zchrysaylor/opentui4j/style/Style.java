package io.github.zchrysaylor.opentui4j.style;

import java.util.Objects;

/**
 * Colors, attributes, and an optional hyperlink for a run of text. Absent ({@code null}) colors and links inherit
 * from the node. Immutable: every builder method returns a new style.
 *
 * @param fg foreground, or {@code null} to inherit
 * @param bg background, or {@code null} to inherit
 * @param attributes text attributes, never {@code null}
 * @param link OSC 8 hyperlink URL, or {@code null}
 */
public record Style(Color fg, Color bg, Attributes attributes, String link) {
    private static final Style EMPTY = new Style(null, null, Attributes.NONE, null);

    public Style {
        attributes = Objects.requireNonNullElse(attributes, Attributes.NONE);
    }

    public static Style empty() {
        return EMPTY;
    }

    public static Style of(Color fg) {
        return EMPTY.fg(fg);
    }

    public static Style of(Color fg, Color bg) {
        return EMPTY.fg(fg).bg(bg);
    }

    public Style fg(Color color) {
        return new Style(color, bg, attributes, link);
    }

    public Style bg(Color color) {
        return new Style(fg, color, attributes, link);
    }

    /** Adds attributes to these. */
    public Style add(Attributes more) {
        return new Style(fg, bg, attributes.or(more), link);
    }

    /** Replaces the attributes. */
    public Style attributes(Attributes replacement) {
        return new Style(fg, bg, replacement, link);
    }

    public Style bold() {
        return add(Attributes.BOLD);
    }

    public Style dim() {
        return add(Attributes.DIM);
    }

    public Style italic() {
        return add(Attributes.ITALIC);
    }

    public Style underline() {
        return add(Attributes.UNDERLINE);
    }

    public Style blink() {
        return add(Attributes.BLINK);
    }

    public Style inverse() {
        return add(Attributes.INVERSE);
    }

    public Style hidden() {
        return add(Attributes.HIDDEN);
    }

    public Style strikethrough() {
        return add(Attributes.STRIKETHROUGH);
    }

    /**
     * Makes the style an OSC 8 hyperlink. Native code ignores empty URLs, URLs over 512 bytes, and URLs with control
     * characters. {@code null} removes the link.
     */
    public Style link(String url) {
        return new Style(fg, bg, attributes, url);
    }

    /** Applies {@code other} on top of this style: its present colors and link replace these, its attributes add. */
    public Style merge(Style other) {
        if (other == null) {
            return this;
        }
        return new Style(
                other.fg != null ? other.fg : fg,
                other.bg != null ? other.bg : bg,
                attributes.or(other.attributes),
                other.link != null ? other.link : link);
    }

    public boolean isEmpty() {
        return fg == null && bg == null && attributes.isEmpty() && link == null;
    }
}
