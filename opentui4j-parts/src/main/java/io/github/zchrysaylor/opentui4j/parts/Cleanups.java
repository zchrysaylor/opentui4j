package io.github.zchrysaylor.opentui4j.parts;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Actions run once when a part is destroyed, such as store and theme unsubscriptions. */
public final class Cleanups {
    private final List<Runnable> actions = new ArrayList<>();
    private boolean ran;

    /** Adds an action; after {@link #run()} it runs immediately. */
    public void add(Runnable action) {
        Objects.requireNonNull(action, "action");
        if (ran) {
            action.run();
        } else {
            actions.add(action);
        }
    }

    /** Runs every action once, newest first. */
    public void run() {
        if (ran) {
            return;
        }
        ran = true;
        for (Runnable action : actions.reversed()) {
            action.run();
        }
        actions.clear();
    }
}
