package io.github.zchrysaylor.opentui4j.parts;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.util.ArrayList;
import java.util.List;

/**
 * A non-focusable container that owns one {@link RovingCollection}: it supplies the rendered item order (a tree walk
 * over {@link RovingMember} descendants), tracks the collection's availability across visibility changes, and
 * reconciles once per frame so hiding an ancestor hands focus to a fallback item.
 *
 * @param <SELF> the concrete group box type
 */
public class RovingGroupBox<SELF extends RovingGroupBox<SELF>> extends PartBox<SELF> {
    private final RovingCollection collection;

    protected RovingGroupBox(App app, RovingCollection collection) {
        super(app);
        this.collection = collection;
        collection.setOrderResolver(this::itemOrder);
        addHooks(Hooks.UPDATE);
        addCleanup(() -> collection.setOrderResolver(null));
    }

    /** The roving collection this group owns. */
    public RovingCollection collection() {
        return collection;
    }

    @Override
    public SELF visible(boolean visible) {
        super.visible(visible);
        refreshCollection();
        return self();
    }

    /** Reconciles collection availability and order now. */
    public void refreshCollection() {
        if (isDestroyed()) {
            return;
        }
        collection.setCollectionAvailable(isShown());
        collection.refresh();
    }

    @Override
    protected void handleUpdate(Cx cx) {
        refreshCollection();
    }

    @Override
    protected void onRemove() {
        refreshCollection();
        super.onRemove();
    }

    private List<RovingCollection.ItemRegistration> itemOrder() {
        List<RovingCollection.ItemRegistration> order = new ArrayList<>();
        visit(this, order);
        return order;
    }

    private void visit(Renderable<?> renderable, List<RovingCollection.ItemRegistration> order) {
        for (Renderable<?> child : renderable.children()) {
            if (child instanceof RovingMember member) {
                RovingCollection.ItemRegistration reg = member.registration();
                if (reg != null && reg.collection() == collection) {
                    order.add(reg);
                }
            }
            visit(child, order);
        }
    }
}
