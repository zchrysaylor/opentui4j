package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.MeasureCallback;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import java.util.function.Consumer;

/**
 * A renderable the app paints itself: each frame, the paint callback records drawing into a {@link Painter} in place of
 * a native body. Give it a size with the layout setters, or measure it with {@link #onMeasure(MeasureCallback)}.
 */
public class CustomRenderable extends Renderable<CustomRenderable> {
    private Consumer<Painter> paint;

    public CustomRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        addHooks(Hooks.RENDER_SELF);
    }

    public CustomRenderable(App app, Consumer<Painter> paint) {
        this(app);
        setPaint(paint);
    }

    /** Sets the paint callback, replacing any previous one. */
    public CustomRenderable setPaint(Consumer<Painter> paint) {
        this.paint = paint;
        return rendered();
    }

    /** Alias for {@link #setPaint(Consumer)}, matching {@code @opentui/core}'s {@code renderSelf}. */
    public CustomRenderable renderSelf(Consumer<Painter> paint) {
        return setPaint(paint);
    }

    /** Alias for {@link #setPaint(Consumer)} (replaces any previous paint callback). */
    public CustomRenderable onPaint(Consumer<Painter> paint) {
        return setPaint(paint);
    }

    /** Measures the renderable during layout, or stops measuring with {@code null}. */
    public CustomRenderable onMeasure(MeasureCallback measure) {
        node().setMeasure(measure);
        return rendered();
    }

    /** Asks for another frame, for example after the state the paint callback draws changed. */
    public CustomRenderable redraw() {
        return rendered();
    }

    @Override
    protected void handlePaint(Painter painter) {
        if (paint != null) {
            paint.accept(painter);
        }
    }
}
