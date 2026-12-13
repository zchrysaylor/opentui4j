package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.nativeapi.BoxDetails;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Alignment;
import io.opentui.style.Color;

/** A flexbox container with an optional border, background, and titles, over a native box node. */
public class View extends Widget<View> {
    private BoxDetails details = BoxDetails.NONE;

    public View(App app) {
        super(app, NodeKind.BOX);
    }

    /** For subclasses over another container kind. */
    protected View(App app, NodeKind kind) {
        super(app, kind);
    }

    /** The scene root of {@code app}. Only the app creates it, once. */
    public static View createRoot(App app) {
        if (app.root() != null) {
            throw new IllegalStateException("the app already has a root");
        }
        return new View(app, NodeKind.ROOT);
    }

    private View details(BoxDetails value) {
        details = value;
        node().setBoxDetails(details);
        requestRender();
        return this;
    }

    public BoxDetails boxDetails() {
        return details;
    }

    /** A single-row title on the top border. */
    public View title(String title) {
        return details(details.withTitle(title, details.titleAlignment()));
    }

    public View titleAlignment(Alignment alignment) {
        return details(details.withTitle(details.title(), alignment));
    }

    public View bottomTitle(String title) {
        return details(details.withBottomTitle(title, details.bottomTitleAlignment()));
    }

    public View bottomTitleAlignment(Alignment alignment) {
        return details(details.withBottomTitle(details.bottomTitle(), alignment));
    }

    /** The titles' color; the border color by default. */
    public View titleColor(Color color) {
        return details(details.withTitleColor(color));
    }

    /** Custom border glyphs: 11 code points in {@link io.opentui.style.BorderStyle#chars()} order, or {@code null}. */
    public View borderChars(int[] chars) {
        return details(details.withBorderChars(chars));
    }

    /** Appends a child. */
    public View child(Widget<?> child) {
        return add(child);
    }

    /** Appends children in order. */
    public View children(Widget<?>... children) {
        return add(children);
    }
}
