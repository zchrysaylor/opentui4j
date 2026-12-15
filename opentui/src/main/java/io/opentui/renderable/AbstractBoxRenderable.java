package io.opentui.renderable;

import io.opentui.app.App;
import io.opentui.nativeapi.BoxDetails;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Alignment;
import io.opentui.style.Color;

/**
 * Shared base for flexbox box containers with optional border titles and custom border glyphs, parameterized by
 * {@code SELF} so subclasses (such as {@code BoxRenderable} and {@code PartBox}) retain fluent chaining.
 *
 * @param <SELF> the concrete box renderable type
 */
public abstract class AbstractBoxRenderable<SELF extends AbstractBoxRenderable<SELF>> extends Renderable<SELF> {
    private BoxDetails details = BoxDetails.NONE;

    protected AbstractBoxRenderable(App app) {
        super(app, NodeKind.BOX);
    }

    /** For subclasses over another container kind. */
    protected AbstractBoxRenderable(App app, NodeKind kind) {
        super(app, kind);
    }

    private SELF details(BoxDetails value) {
        details = value;
        node().setBoxDetails(details);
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

    /** Custom border glyphs: 11 code points in {@link io.opentui.style.BorderStyle#chars()} order, or {@code null}. */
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
