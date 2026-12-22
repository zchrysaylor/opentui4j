package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.BoxDetails;
import io.github.zchrysaylor.opentui4j.nativeapi.BoxSides;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.style.Alignment;
import io.github.zchrysaylor.opentui4j.style.BorderStyle;
import io.github.zchrysaylor.opentui4j.style.Color;

/**
 * Shared base for flexbox box containers with optional border titles and custom border glyphs, parameterized by
 * {@code SELF} so subclasses (such as {@code BoxRenderable} and {@code PartBox}) retain fluent chaining.
 *
 * @param <SELF> the concrete box renderable type
 */
public abstract class AbstractBoxRenderable<SELF extends AbstractBoxRenderable<SELF>> extends Renderable<SELF> {
    private BoxDetails details = BoxDetails.NONE;
    private BoxSides sides = BoxSides.NONE;

    protected AbstractBoxRenderable(App app) {
        super(app, NodeKind.BOX);
    }

    /** For subclasses over another container kind. */
    protected AbstractBoxRenderable(App app, NodeKind kind) {
        super(app, kind);
    }

    private SELF details(BoxDetails value) {
        if (isDestroyed() || app().isClosed()) {
            return self();
        }
        node().setBoxDetails(value);
        details = value;
        return rendered();
    }

    public BoxDetails boxDetails() {
        return details;
    }

    /** A single-row title on the top border. */
    public SELF title(String title) {
        return details(details.withTitle(title, details.titleAlignment()));
    }

    public SELF titleAlignment(Alignment alignment) {
        return details(details.withTitle(details.title(), alignment));
    }

    public SELF bottomTitle(String title) {
        return details(details.withBottomTitle(title, details.bottomTitleAlignment()));
    }

    public SELF bottomTitleAlignment(Alignment alignment) {
        return details(details.withBottomTitle(details.bottomTitle(), alignment));
    }

    /** The titles' color; the border color by default. */
    public SELF titleColor(Color color) {
        return details(details.withTitleColor(color));
    }

    /** As {@link #titleColor(Color)}, with a color {@link Color#parse(String)} reads, or the default with {@code null}. */
    public SELF titleColor(String color) {
        return titleColor(parse(color));
    }

    private static Color parse(String color) {
        return color == null ? null : Color.parse(color);
    }

    /** Changes the border's style, dropping custom border glyphs and adding a border on every side if there is none. */
    @Override
    public SELF borderStyle(BorderStyle style) {
        if (details.borderChars() != null) {
            borderChars(null);
        }
        return super.borderStyle(style);
    }

    /** The per-side overrides of the border style and color. */
    public BoxSides boxSides() {
        return sides;
    }

    /** Replaces the per-side overrides; {@link BoxSides#NONE} clears them. They do not add a border. */
    public SELF boxSides(BoxSides value) {
        if (isDestroyed() || app().isClosed() || sides.equals(value)) {
            return self();
        }
        node().setBoxSides(value);
        sides = value;
        return rendered();
    }

    /** The top border's own style, or the box's with {@code null}; so for the other sides. */
    public SELF borderTopStyle(BorderStyle style) {
        return boxSides(sides.withTopStyle(style));
    }

    public SELF borderRightStyle(BorderStyle style) {
        return boxSides(sides.withRightStyle(style));
    }

    public SELF borderBottomStyle(BorderStyle style) {
        return boxSides(sides.withBottomStyle(style));
    }

    public SELF borderLeftStyle(BorderStyle style) {
        return boxSides(sides.withLeftStyle(style));
    }

    /**
     * The top border's own color, or the box's with {@code null}; so for the other sides. A focused box's
     * {@link #focusedBorderColor(Color)} wins over it.
     */
    public SELF borderTopColor(Color color) {
        return boxSides(sides.withTopColor(color));
    }

    public SELF borderTopColor(String color) {
        return borderTopColor(parse(color));
    }

    public SELF borderRightColor(Color color) {
        return boxSides(sides.withRightColor(color));
    }

    public SELF borderRightColor(String color) {
        return borderRightColor(parse(color));
    }

    public SELF borderBottomColor(Color color) {
        return boxSides(sides.withBottomColor(color));
    }

    public SELF borderBottomColor(String color) {
        return borderBottomColor(parse(color));
    }

    public SELF borderLeftColor(Color color) {
        return boxSides(sides.withLeftColor(color));
    }

    public SELF borderLeftColor(String color) {
        return borderLeftColor(parse(color));
    }

    /** Custom border glyphs: 11 code points in {@link io.github.zchrysaylor.opentui4j.style.BorderStyle#chars()} order, or {@code null}. */
    public SELF borderChars(int[] chars) {
        return details(details.withBorderChars(chars));
    }

    /** Alias for {@link #borderChars(int[])}, matching {@code @opentui/core}'s {@code customBorderChars}. */
    public SELF customBorderChars(int[] chars) {
        return borderChars(chars);
    }

    /** Appends a child. */
    public SELF child(Renderable<?> child) {
        return add(child);
    }

    /** Appends children in order. */
    public SELF children(Renderable<?>... children) {
        return add(children);
    }
}
