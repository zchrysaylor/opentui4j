package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.app.Handlers;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/** The options, selected index, and change / select handlers {@link SelectRenderable} and {@link TabSelectRenderable} share. */
final class OptionList {
    private final Handlers<Integer> changeHandlers = new Handlers<>();
    private final Handlers<SelectOption> selectHandlers = new Handlers<>();
    private List<SelectOption> options = List.of();
    private int selected;

    /** Replaces the options, keeping the selection within them. */
    void set(List<SelectOption> options) {
        this.options = List.copyOf(options);
        selected = this.options.isEmpty() ? 0 : Math.clamp(selected, 0, this.options.size() - 1);
    }

    List<SelectOption> options() {
        return options;
    }

    boolean isEmpty() {
        return options.isEmpty();
    }

    int size() {
        return options.size();
    }

    SelectOption get(int index) {
        return options.get(index);
    }

    /** The selected index, 0 while empty. */
    int selected() {
        return selected;
    }

    /** Selects an option, clamped, without calling the change handlers; returns false while empty. */
    boolean select(int index) {
        if (options.isEmpty()) {
            return false;
        }
        selected = Math.clamp(index, 0, options.size() - 1);
        return true;
    }

    /** The selected index, or -1 while empty. */
    int selectedIndex() {
        return options.isEmpty() ? -1 : selected;
    }

    Optional<SelectOption> selectedOption() {
        return options.isEmpty() ? Optional.empty() : Optional.of(options.get(selected));
    }

    HandlerId onChange(BiConsumer<Cx, Integer> handler) {
        return changeHandlers.add(handler);
    }

    HandlerId onSelect(BiConsumer<Cx, SelectOption> handler) {
        return selectHandlers.add(handler);
    }

    boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | selectHandlers.remove(id);
    }

    /** Tells the change handlers the selected index. */
    void changed(Cx cx) {
        changeHandlers.emit(cx, selected);
    }

    /** Tells the select handlers the selected option, unless empty. */
    void choose(Cx cx) {
        if (!options.isEmpty()) {
            selectHandlers.emit(cx, options.get(selected));
        }
    }

    /**
     * The first visible item that keeps {@code selected} in a view of {@code visible} of {@code count} items, starting
     * from {@code offset}; a negative {@code selected} (none) only clamps.
     */
    static int follow(int selected, int offset, int visible, int count) {
        if (selected >= 0) {
            if (selected < offset) {
                offset = selected;
            } else if (selected >= offset + visible) {
                offset = selected - visible + 1;
            }
        }
        return Math.clamp(offset, 0, Math.max(0, count - visible));
    }
}
