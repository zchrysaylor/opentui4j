package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Rect;
import io.github.zchrysaylor.opentui4j.nativeapi.Hooks;
import io.github.zchrysaylor.opentui4j.nativeapi.NodeKind;
import io.github.zchrysaylor.opentui4j.nativeapi.Observation;
import io.github.zchrysaylor.opentui4j.style.Attributes;
import io.github.zchrysaylor.opentui4j.style.Color;
import io.github.zchrysaylor.opentui4j.theme.Theme;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * A vertical list of options with one selected, as OpenTUI Core's {@code SelectRenderable}, painted each frame with a
 * {@link Painter}. Each option takes one row, or two with {@link #showDescription(boolean) descriptions}; the list
 * scrolls to keep the selection in view and shows a scroll indicator when it overflows.
 *
 * <p>Keys while focused: Up / k and Down / j move, PageUp / PageDown move a view, Home / End go to the ends, and Enter
 * or Space choose. A click selects and chooses the option under the pointer; the wheel moves the selection.
 */
public class SelectRenderable extends Renderable<SelectRenderable> {
    private final OptionList list = new OptionList();
    private int offset;
    private boolean showDescription = true;
    private boolean showScrollIndicator = true;
    private boolean showIndicator = true;
    private boolean wrapSelection;
    private int itemSpacing;
    private int fastScrollStep = 5;
    private Color fg;
    private Color focusedFg;
    private Color bg = Color.TRANSPARENT;
    private Color focusedBg = Color.TRANSPARENT;
    private Color selectedBg;
    private Color selectedFg;
    private Color descriptionColor;
    private Color selectedDescriptionColor;
    private Color indicatorColor;
    /** Rows the last paint showed, for paging before the first frame. */
    private int paintedHeight;

    public SelectRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        selectedBg = theme.highlight();
        selectedFg = theme.highlightForeground();
        descriptionColor = theme.muted();
        selectedDescriptionColor = theme.foreground();
        indicatorColor = theme.thumb();
        focusable(true);
        addHooks(Hooks.RENDER_SELF);
    }

    // ---- options ------------------------------------------------------------------------------------------------

    public SelectRenderable options(List<SelectOption> options) {
        list.set(options);
        offset = 0;
        return rendered();
    }

    /** Options with these names and no descriptions. */
    public SelectRenderable options(String... names) {
        return options(Arrays.stream(names).map(SelectOption::of).toList());
    }

    public List<SelectOption> options() {
        return list.options();
    }

    public SelectRenderable showDescription(boolean show) {
        showDescription = show;
        return rendered();
    }

    public boolean isShowDescription() {
        return showDescription;
    }

    public SelectRenderable showScrollIndicator(boolean show) {
        showScrollIndicator = show;
        return rendered();
    }

    /** Whether a {@code ▶} marks the selected option. On by default. */
    public SelectRenderable showSelectionIndicator(boolean show) {
        showIndicator = show;
        return rendered();
    }

    /** Whether moving past either end wraps to the other. */
    public SelectRenderable wrapSelection(boolean wrap) {
        wrapSelection = wrap;
        return this;
    }

    /** Blank rows between options. */
    public SelectRenderable itemSpacing(int rows) {
        itemSpacing = Math.max(0, rows);
        return rendered();
    }

    /** Number of items moved by Shift+Up / Shift+Down; 5 by default. */
    public SelectRenderable fastScrollStep(int step) {
        fastScrollStep = Math.max(1, step);
        return this;
    }

    public int fastScrollStep() {
        return fastScrollStep;
    }

    /** Selects an option without calling the change handlers. */
    public SelectRenderable selectedIndex(int index) {
        if (list.select(index)) {
            requestRender();
        }
        return this;
    }

    public int selectedIndex() {
        return list.selectedIndex();
    }

    public Optional<SelectOption> selectedOption() {
        return list.selectedOption();
    }

    // ---- colors -------------------------------------------------------------------------------------------------

    public SelectRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public SelectRenderable textColor(Color color) {
        return fg(color);
    }

    /** Foreground color for unselected options while focused (defaults to {@link #fg(Color)} when unset). */
    public SelectRenderable focusedFg(Color color) {
        focusedFg = color;
        return rendered();
    }

    /** The list background (overrides {@link Renderable#bg(Color)}). */
    @Override
    public SelectRenderable bg(Color color) {
        return listBg(color);
    }

    /** The list background; transparent by default. */
    public SelectRenderable listBg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable focusedBg(Color color) {
        focusedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable selectedBg(Color color) {
        selectedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable selectedFg(Color color) {
        selectedFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable descriptionColor(Color color) {
        descriptionColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable selectedDescriptionColor(Color color) {
        selectedDescriptionColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public SelectRenderable indicatorColor(Color color) {
        indicatorColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    // ---- callbacks ----------------------------------------------------------------------------------------------

    /** Called with the new index when the selection moves. */
    public SelectRenderable onChange(BiConsumer<Cx, Integer> handler) {
        addChangeHandler(handler);
        return this;
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(BiConsumer<Cx, Integer> handler) {
        return list.onChange(handler);
    }

    /** Called with the option chosen with Enter, Space, or a click. */
    public SelectRenderable onSelect(BiConsumer<Cx, SelectOption> handler) {
        addSelectHandler(handler);
        return this;
    }

    /** Adds a select handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addSelectHandler(BiConsumer<Cx, SelectOption> handler) {
        return list.onSelect(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return list.removeHandler(id) | super.removeHandler(id);
    }

    // ---- behavior -----------------------------------------------------------------------------------------------

    private int linesPerItem() {
        return (showDescription ? 2 : 1) + itemSpacing;
    }

    private int viewHeight() {
        int height = paintedHeight > 0 ? paintedHeight : layout().intHeight();
        return Math.max(1, height);
    }

    private int visibleItems() {
        return Math.max(1, viewHeight() / linesPerItem());
    }

    /** Keeps the selection in view. */
    private void follow(int visible) {
        offset = OptionList.follow(list.selected(), offset, visible, list.size());
    }

    private void move(Cx cx, int delta, boolean wrap) {
        int count = list.size();
        if (count == 0) {
            return;
        }
        int next = list.selected() + delta;
        if (wrap && wrapSelection) {
            next = Math.floorMod(next, count);
        } else {
            next = Math.clamp(next, 0, count - 1);
        }
        moveTo(cx, next);
    }

    private void moveTo(Cx cx, int index) {
        if (list.isEmpty()) {
            return;
        }
        int next = Math.clamp(index, 0, list.size() - 1);
        if (next == list.selected()) {
            return;
        }
        list.select(next);
        follow(visibleItems());
        requestRender();
        list.changed(cx);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || list.isEmpty()) {
            return false;
        }
        var mods = key.modifiers().withoutLocks();
        if (mods.hasCtrl() || mods.hasAlt() || mods.hasMeta() || mods.hasSuper()) {
            return false;
        }
        KeyCode code = key.code();
        if (!mods.hasShift() && code instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'k' -> move(cx, -1, true);
                case 'j' -> move(cx, 1, true);
                case ' ' -> list.choose(cx);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (code instanceof KeyCode.Special special) {
            int step = mods.hasShift() ? fastScrollStep : 1;
            switch (special) {
                case UP -> move(cx, -step, !mods.hasShift());
                case DOWN -> move(cx, step, !mods.hasShift());
                case PAGE_UP -> move(cx, -visibleItems(), false);
                case PAGE_DOWN -> move(cx, visibleItems(), false);
                case HOME -> moveTo(cx, 0);
                case END -> moveTo(cx, list.size() - 1);
                case ENTER, LINE_FEED -> list.choose(cx);
                default -> {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean handleMouse(Cx cx, MouseEvent event) {
        if (list.isEmpty()) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                Rect rect = layout(Observation.PAINT);
                int row = event.y() - rect.y();
                int index = offset + row / linesPerItem();
                if (row < 0 || index >= list.size()) {
                    return false;
                }
                moveTo(cx, index);
                list.choose(cx);
                return true;
            }
            case SCROLL_UP -> {
                move(cx, -1, false);
                return true;
            }
            case SCROLL_DOWN -> {
                move(cx, 1, false);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    protected void handlePaint(Painter painter) {
        int width = painter.width();
        int height = painter.height();
        paintedHeight = height;
        boolean focused = isFocused();
        Color background = focused && focusedBg.a() > 0 ? focusedBg : bg;
        if (background.a() > 0) {
            painter.clear(background);
        }
        int lines = linesPerItem();
        int visible = Math.max(1, height / lines);
        follow(visible);
        int count = list.size();
        int selected = list.selected();
        int indicatorWidth = showIndicator ? 2 : 0;
        boolean scrollbar = showScrollIndicator && count > visible;
        int textWidth = Math.max(0, width - 1 - (scrollbar ? 1 : 0));
        for (int row = 0; row < visible && offset + row < count; row++) {
            int index = offset + row;
            SelectOption option = list.get(index);
            int y = row * lines;
            boolean isSelected = index == selected;
            if (isSelected) {
                painter.fillRect(0, y, width - (scrollbar ? 1 : 0), Math.min(lines - itemSpacing, height - y),
                        selectedBg);
            }
            Color color = isSelected ? selectedFg : (focused && focusedFg != null ? focusedFg : fg);
            String indicator = !showIndicator ? "" : isSelected ? "▶ " : "  ";
            painter.drawText(Cells.truncate(painter, indicator + option.name(), textWidth), 1, y, color, null,
                    isSelected ? Attributes.BOLD : Attributes.NONE);
            if (showDescription && y + 1 < height && !option.description().isEmpty()) {
                Color described = isSelected ? selectedDescriptionColor : descriptionColor;
                painter.drawText(Cells.truncate(painter, option.description(), Math.max(0, textWidth - indicatorWidth)),
                        1 + indicatorWidth, y + 1, described);
            }
        }
        if (scrollbar) {
            int span = Math.max(1, height - 2);
            int y = 1 + (int) Math.floor(offset / (double) (count - visible) * span);
            painter.drawText("█", width - 1, Math.min(y, height - 1), indicatorColor);
        }
    }
}
