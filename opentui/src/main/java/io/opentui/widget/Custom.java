package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.MeasureCallback;
import io.opentui.nativeapi.NodeKind;
import java.util.function.Consumer;

/**
 * A widget the app paints itself: each frame, the paint callback records drawing into a {@link Painter} in place of
 * a native body. Give it a size with the layout setters, or measure it with {@link #onMeasure(MeasureCallback)}.
 */
public class Custom extends Widget<Custom> {
    private Consumer<Painter> paint;

    public Custom(App app) {
        super(app, NodeKind.CUSTOM);
        addHooks(Hooks.RENDER_SELF);
    }

    public Custom(App app, Consumer<Painter> paint) {
        this(app);
        onPaint(paint);
    }

    /** Sets the paint callback, replacing the previous one. */
    public Custom onPaint(Consumer<Painter> paint) {
        this.paint = paint;
        requestRender();
        return this;
    }

    /** Measures the widget during layout, or stops measuring with {@code null}. */
    public Custom onMeasure(MeasureCallback measure) {
        node().setMeasure(measure);
        requestRender();
        return this;
    }

    /** Asks for another frame, for example after the state the paint callback draws changed. */
    public Custom redraw() {
        requestRender();
        return this;
    }

    @Override
    protected void handlePaint(Painter painter) {
        if (paint != null) {
            paint.accept(painter);
        }
    }
}
