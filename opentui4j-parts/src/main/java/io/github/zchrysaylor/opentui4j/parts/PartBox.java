package io.github.zchrysaylor.opentui4j.parts;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.renderable.AbstractBoxRenderable;

/**
 * A box renderable that runs registered cleanups when destroyed: the base of the container parts, parameterized by
 * {@code SELF} so subclasses preserve fluent chaining.
 *
 * @param <SELF> the concrete part type
 */
public class PartBox<SELF extends PartBox<SELF>> extends AbstractBoxRenderable<SELF> {
    private final Cleanups cleanups = new Cleanups();

    public PartBox(App app) {
        super(app);
    }

    /** Runs {@code action} when this part is destroyed. */
    public final SELF addCleanup(Runnable action) {
        cleanups.add(action);
        return self();
    }

    @Override
    protected void onDestroy() {
        cleanups.run();
        super.onDestroy();
    }
}
