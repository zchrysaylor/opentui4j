package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.ArrowDirection;
import io.github.zchrysaylor.opentui4j.nativeapi.ArrowOptions;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import java.util.Objects;

/**
 * One arrow glyph over a native arrow node, as the arrows of {@code @opentui/core}'s {@code ScrollBarRenderable}: a
 * triangle pointing in {@link #direction(ArrowDirection)}, or a {@link #glyph(String)} of your own.
 */
public class ArrowRenderable extends Renderable<ArrowRenderable> {
    private ArrowDirection direction;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private Attributes attributes = Attributes.NONE;
    private String glyph;
    private boolean explicitWidth;
    private boolean explicitHeight;

    public ArrowRenderable(App app) {
        this(app, ArrowDirection.UP);
    }

    public ArrowRenderable(App app, ArrowDirection direction) {
        super(app, NodeKind.ARROW);
        this.direction = Objects.requireNonNull(direction, "direction");
        fg = app.theme().foreground();
        apply();
    }

    private void apply() {
        node().setArrow(new ArrowOptions(direction, attributes, fg, bg), glyph);
        if (!explicitWidth) {
            super.width(glyph == null ? 1 : Math.max(1, Cells.width(app(), glyph)));
        }
        if (!explicitHeight) {
            super.height(1);
        }
        requestRender();
    }

    @Override
    public ArrowRenderable width(float cells) {
        explicitWidth = true;
        return super.width(cells);
    }

    @Override
    public ArrowRenderable height(float cells) {
        explicitHeight = true;
        return super.height(cells);
    }

    public ArrowRenderable direction(ArrowDirection direction) {
        this.direction = Objects.requireNonNull(direction, "direction");
        apply();
        return this;
    }

    public ArrowDirection direction() {
        return direction;
    }

    public ArrowRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        apply();
        return this;
    }

    public ArrowRenderable fg(String color) {
        return fg(Color.parse(color));
    }

    public Color fg() {
        return fg;
    }

    /** The cell's background; transparent by default. */
    @Override
    public ArrowRenderable bg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        apply();
        return this;
    }

    public Color bg() {
        return bg;
    }

    public ArrowRenderable attributes(Attributes attributes) {
        this.attributes = Objects.requireNonNull(attributes, "attributes");
        apply();
        return this;
    }

    /** The text drawn in place of the triangle; null or empty draws the triangle. */
    public ArrowRenderable glyph(String glyph) {
        this.glyph = glyph == null || glyph.isEmpty() ? null : glyph;
        apply();
        return this;
    }

    /** The custom glyph, or null for the triangle. */
    public String glyph() {
        return glyph;
    }
}
