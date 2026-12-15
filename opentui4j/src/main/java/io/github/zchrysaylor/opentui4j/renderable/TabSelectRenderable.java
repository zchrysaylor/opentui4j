package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.app.App;
import io.github.zchrysaylor.opentui4j.app.Cx;
import io.github.zchrysaylor.opentui4j.app.HandlerId;
import io.github.zchrysaylor.opentui4j.input.KeyCode;
import io.github.zchrysaylor.opentui4j.input.KeyEvent;
import io.github.zchrysaylor.opentui4j.input.MouseButton;
import io.github.zchrysaylor.opentui4j.input.MouseEvent;
import io.github.zchrysaylor.opentui4j.layout.Length;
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
 * A horizontal bar of tabs with one selected, as OpenTUI Core's {@code TabSelectRenderable}: each tab is
 * {@link #tabWidth(int)} cells wide, with an underline under the selected tab and the selected option's description
 * below. The bar scrolls to keep the selection in view, with {@code ‹ ›} arrows when tabs are hidden.
 *
 * <p>Keys while focused: Left / [ and Right / ] move, Home / End go to the ends, Enter or Space choose. A click selects
 * and chooses the tab under the pointer.
 */
public class TabSelectRenderable extends Renderable<TabSelectRenderable> {
    private final OptionList list = new OptionList();
    private int first;
    private int tabWidth = 20;
    private boolean showDescription;
    private boolean showUnderline = true;
    private boolean showArrows = true;
    private boolean wrapSelection;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private Color selectedBg;
    private Color selectedFg;
    private Color descriptionColor;
    private Color arrowColor;
    private boolean explicitHeight;

    public TabSelectRenderable(App app) {
        super(app, NodeKind.CUSTOM);
        Theme theme = app.theme();
        fg = theme.foreground();
        selectedBg = theme.highlight();
        selectedFg = theme.highlightForeground();
        descriptionColor = theme.muted();
        arrowColor = theme.muted();
        focusable(true);
        addHooks(Hooks.RENDER_SELF);
        applyHeight();
    }

    private void applyHeight() {
        if (!explicitHeight) {
            super.height((showUnderline ? 2 : 1) + (showDescription ? 1 : 0));
        }
    }

    @Override
    public TabSelectRenderable height(float cells) {
        explicitHeight = true;
        return super.height(cells);
    }

    @Override
    public TabSelectRenderable height(Length length) {
        explicitHeight = length != Length.AUTO;
        return super.height(length);
    }

    public TabSelectRenderable options(List<SelectOption> options) {
        list.set(options);
        first = 0;
        return rendered();
    }

    public TabSelectRenderable options(String... names) {
        return options(Arrays.stream(names).map(SelectOption::of).toList());
    }

    public List<SelectOption> options() {
        return list.options();
    }

    /** Cells per tab; 20 by default. */
    public TabSelectRenderable tabWidth(int width) {
        tabWidth = Math.max(1, width);
        return rendered();
    }

    public int tabWidth() {
        return tabWidth;
    }

    /** Whether the selected option's description shows on a row below the tabs. Off by default. */
    public TabSelectRenderable showDescription(boolean show) {
        showDescription = show;
        applyHeight();
        return this;
    }

    /** Whether a bar shows under the selected tab. On by default. */
    public TabSelectRenderable showUnderline(boolean show) {
        showUnderline = show;
        applyHeight();
        return this;
    }

    public TabSelectRenderable showScrollArrows(boolean show) {
        showArrows = show;
        return rendered();
    }

    public TabSelectRenderable wrapSelection(boolean wrap) {
        wrapSelection = wrap;
        return this;
    }

    public TabSelectRenderable selectedIndex(int index) {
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

    public TabSelectRenderable fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    /** Alias for {@link #fg(Color)}, matching {@code @opentui/core}'s {@code textColor}. */
    public TabSelectRenderable textColor(Color color) {
        return fg(color);
    }

    /** The tab bar background (overrides {@link Renderable#bg(Color)}). */
    @Override
    public TabSelectRenderable bg(Color color) {
        return barBg(color);
    }

    public TabSelectRenderable barBg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable selectedBg(Color color) {
        selectedBg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable selectedFg(Color color) {
        selectedFg = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable descriptionColor(Color color) {
        descriptionColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable arrowColor(Color color) {
        arrowColor = Objects.requireNonNull(color, "color");
        return rendered();
    }

    public TabSelectRenderable onChange(BiConsumer<Cx, Integer> handler) {
        addChangeHandler(handler);
        return this;
    }

    /** Adds a change handler and returns its {@link HandlerId} for {@link #removeHandler(HandlerId)}. */
    public HandlerId addChangeHandler(BiConsumer<Cx, Integer> handler) {
        return list.onChange(handler);
    }

    public TabSelectRenderable onSelect(BiConsumer<Cx, SelectOption> handler) {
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

    private int visibleTabs(int width) {
        return Math.max(1, width / tabWidth);
    }

    private void follow(int visible) {
        first = OptionList.follow(list.selected(), first, visible, list.size());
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
        follow(visibleTabs(Math.max(1, layout().intWidth())));
        requestRender();
        list.changed(cx);
    }

    private void move(Cx cx, int delta) {
        int count = list.size();
        if (count == 0) {
            return;
        }
        int next = list.selected() + delta;
        moveTo(cx, wrapSelection ? Math.floorMod(next, count) : next);
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (!RenderableKeys.plainKey(key) || list.isEmpty()) {
            return false;
        }
        if (key.code() instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case '[' -> move(cx, -1);
                case ']' -> move(cx, 1);
                case ' ' -> list.choose(cx);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (key.code() instanceof KeyCode.Special special) {
            switch (special) {
                case LEFT -> move(cx, -1);
                case RIGHT -> move(cx, 1);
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
                int column = event.x() - rect.x();
                int index = first + column / tabWidth;
                if (column < 0 || index >= list.size() || event.y() - rect.y() > (showUnderline ? 1 : 0)) {
                    return false;
                }
                moveTo(cx, index);
                list.choose(cx);
                return true;
            }
            case SCROLL_UP, SCROLL_LEFT -> {
                move(cx, -1);
                return true;
            }
            case SCROLL_DOWN, SCROLL_RIGHT -> {
                move(cx, 1);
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
        if (bg.a() > 0) {
            painter.clear(bg);
        }
        int visible = visibleTabs(width);
        follow(visible);
        int count = list.size();
        int selected = list.selected();
        for (int column = 0; first + column < count; column++) {
            int index = first + column;
            int x = column * tabWidth;
            if (x >= width) {
                break;
            }
            int cells = Math.min(tabWidth, width - x);
            boolean isSelected = index == selected;
            Color color = isSelected ? selectedFg : fg;
            if (isSelected) {
                painter.fillRect(x, 0, cells, 1, selectedBg);
            }
            String name = Cells.truncate(painter, list.get(index).name(), Math.max(0, cells - 2));
            painter.drawText(name, x + 1, 0, color, null, isSelected ? Attributes.BOLD : Attributes.NONE);
            if (isSelected && showUnderline && height >= 2) {
                painter.drawText("▬".repeat(cells), x, 1, color, selectedBg, Attributes.NONE);
            }
        }
        int descriptionRow = showUnderline ? 2 : 1;
        if (showDescription && height > descriptionRow && count > 0) {
            painter.drawText(Cells.truncate(painter, list.get(selected).description(), Math.max(0, width - 2)), 1,
                    descriptionRow, descriptionColor);
        }
        if (showArrows && count > visible) {
            if (first > 0) {
                painter.drawText("‹", 0, 0, arrowColor);
            }
            if (first + visible < count) {
                painter.drawText("›", width - 1, 0, arrowColor);
            }
        }
    }
}
