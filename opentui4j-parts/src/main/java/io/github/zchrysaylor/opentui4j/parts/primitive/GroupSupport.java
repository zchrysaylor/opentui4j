package io.github.zchrysaylor.opentui4j.parts.primitive;

import io.github.zchrysaylor.opentui4j.parts.Orientation;
import io.github.zchrysaylor.opentui4j.parts.RovingCollection;
import io.github.zchrysaylor.opentui4j.parts.Store;
import io.github.zchrysaylor.opentui4j.renderable.Renderable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Value and layout helpers shared by the group primitives. */
final class GroupSupport {
    private GroupSupport() {}

    /**
     * The values after toggling {@code value}: in multiple mode it is added or removed; in single mode it becomes the
     * only value, or none if it was already present.
     */
    static List<String> toggle(List<String> list, String value, boolean multiple) {
        if (!multiple) {
            return list.contains(value) ? List.of() : List.of(value);
        }
        List<String> next = new ArrayList<>(list);
        if (!next.remove(value)) {
            next.add(value);
        }
        return List.copyOf(next);
    }

    /** Keeps only the first value in single mode. */
    static List<String> normalize(List<String> list, boolean multiple) {
        return !multiple && list.size() > 1 ? List.of(list.getFirst()) : list;
    }

    /** Makes the item whose value is {@code selected} the preferred tab stop, refreshing on every state change. */
    static <S> void preferValue(RovingCollection roving, Store<S> store, Function<S, String> selected) {
        roving.setPreferredTabStop(enabled -> enabled.stream()
                .filter(item -> item.value().equals(selected.apply(store.state()))).findFirst().orElse(null));
        store.subscribe(state -> roving.refresh());
    }

    /** Lays children out along {@code orientation}, or across it when {@code invert}. */
    static void applyOrientation(Renderable<?> renderable, Orientation orientation, boolean invert) {
        if ((orientation == Orientation.HORIZONTAL) != invert) {
            renderable.row();
        } else {
            renderable.column();
        }
    }
}
