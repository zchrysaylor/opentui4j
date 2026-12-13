package io.opentui.parts;

import io.opentui.app.App;
import io.opentui.widget.View;

/** A {@link View} that runs registered cleanups when destroyed: the base of the container parts. */
public class PartView extends View {
    private final Cleanups cleanups = new Cleanups();

    public PartView(App app) {
        super(app);
    }

    /** Runs {@code action} when this part is destroyed. */
    public final PartView addCleanup(Runnable action) {
        cleanups.add(action);
        return this;
    }

    @Override
    protected void onDestroy() {
        cleanups.run();
        super.onDestroy();
    }
}
