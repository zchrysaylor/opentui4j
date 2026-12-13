package io.opentui.parts;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.nativeapi.Hooks;
import io.opentui.widget.View;
import io.opentui.widget.Widget;
import java.util.ArrayList;
import java.util.List;

/**
 * A non-focusable container that owns one {@link RovingCollection}: it supplies the rendered item order (a tree walk
 * over {@link RovingMember} descendants), tracks the collection's availability across visibility changes, and
 * reconciles once per frame so hiding an ancestor hands focus to a fallback item.
 */
public class RovingGroupView extends PartView {
    private final RovingCollection collection;

    protected RovingGroupView(App app, RovingCollection collection) {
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
    public View visible(boolean visible) {
        super.visible(visible);
        refreshCollection();
        return this;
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

    private void visit(Widget<?> widget, List<RovingCollection.ItemRegistration> order) {
        for (Widget<?> child : widget.children()) {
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
