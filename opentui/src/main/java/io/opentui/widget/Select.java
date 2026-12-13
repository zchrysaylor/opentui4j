package io.opentui.widget;

import io.opentui.app.App;
import io.opentui.app.Cx;
import io.opentui.app.HandlerId;
import io.opentui.app.Handlers;
import io.opentui.input.KeyCode;
import io.opentui.input.KeyEvent;
import io.opentui.input.MouseButton;
import io.opentui.input.MouseEvent;
import io.opentui.layout.Rect;
import io.opentui.nativeapi.Hooks;
import io.opentui.nativeapi.NodeKind;
import io.opentui.style.Attributes;
import io.opentui.style.Color;
import io.opentui.theme.Theme;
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
public class Select extends Widget<Select> {
    private final Handlers<Integer> changeHandlers = new Handlers<>();
    private final Handlers<SelectOption> selectHandlers = new Handlers<>();
    private List<SelectOption> options = List.of();
    private int selected;
    private int offset;
    private boolean showDescription = true;
    private boolean showScrollIndicator = true;
    private boolean showIndicator = true;
    private boolean wrapSelection;
    private int itemSpacing;
    private Color fg;
    private Color bg = Color.TRANSPARENT;
    private Color focusedBg = Color.TRANSPARENT;
    private Color selectedBg;
    private Color selectedFg;
    private Color descriptionColor;
    private Color selectedDescriptionColor;
    private Color indicatorColor;
    /** Rows the last paint showed, for paging before the first frame. */
    private int paintedHeight;

    public Select(App app) {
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

    public Select options(List<SelectOption> options) {
        this.options = List.copyOf(options);
        selected = options.isEmpty() ? 0 : Math.clamp(selected, 0, this.options.size() - 1);
        offset = 0;
        requestRender();
        return this;
    }

    /** Options with these names and no descriptions. */
    public Select options(String... names) {
        return options(Arrays.stream(names).map(SelectOption::of).toList());
    }

    public List<SelectOption> options() {
        return options;
    }

    public Select showDescription(boolean show) {
        showDescription = show;
        requestRender();
        return this;
    }

    public boolean isShowDescription() {
        return showDescription;
    }

    public Select showScrollIndicator(boolean show) {
        showScrollIndicator = show;
        requestRender();
        return this;
    }

    /** Whether a {@code ▶} marks the selected option. On by default. */
    public Select showSelectionIndicator(boolean show) {
        showIndicator = show;
        requestRender();
        return this;
    }

    /** Whether moving past either end wraps to the other. */
    public Select wrapSelection(boolean wrap) {
        wrapSelection = wrap;
        return this;
    }

    /** Blank rows between options. */
    public Select itemSpacing(int rows) {
        itemSpacing = Math.max(0, rows);
        requestRender();
        return this;
    }

    /** Selects an option without calling the change handlers. */
    public Select selectedIndex(int index) {
        if (!options.isEmpty()) {
            selected = Math.clamp(index, 0, options.size() - 1);
            requestRender();
        }
        return this;
    }

    public int selectedIndex() {
        return options.isEmpty() ? -1 : selected;
    }

    public Optional<SelectOption> selectedOption() {
        return options.isEmpty() ? Optional.empty() : Optional.of(options.get(selected));
    }

    // ---- colors -------------------------------------------------------------------------------------------------

    public Select fg(Color color) {
        fg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    /** The list background; transparent by default. */
    public Select listBg(Color color) {
        bg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Select focusedBg(Color color) {
        focusedBg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Select selectedBg(Color color) {
        selectedBg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Select selectedFg(Color color) {
        selectedFg = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Select descriptionColor(Color color) {
        descriptionColor = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    public Select selectedDescriptionColor(Color color) {
        selectedDescriptionColor = Objects.requireNonNull(color, "color");
        requestRender();
        return this;
    }

    // ---- callbacks ----------------------------------------------------------------------------------------------

    /** Called with the new index when the selection moves. */
    public HandlerId onChange(BiConsumer<Cx, Integer> handler) {
        return changeHandlers.add(handler);
    }

    /** Called with the option chosen with Enter, Space, or a click. */
    public HandlerId onSelect(BiConsumer<Cx, SelectOption> handler) {
        return selectHandlers.add(handler);
    }

    @Override
    public boolean removeHandler(HandlerId id) {
        return changeHandlers.remove(id) | selectHandlers.remove(id) | super.removeHandler(id);
    }

    // ---- behavior -----------------------------------------------------------------------------------------------

    private int linesPerItem() {
        return (showDescription ? 2 : 1) + itemSpacing;
    }

    private int height() {
        int height = paintedHeight > 0 ? paintedHeight : layout().intHeight();
        return Math.max(1, height);
    }

    private int visibleItems() {
        return Math.max(1, height() / linesPerItem());
    }

    /** Keeps the selection in view. */
    private void follow(int visible) {
        int count = options.size();
        if (selected < offset) {
            offset = selected;
        } else if (selected >= offset + visible) {
            offset = selected - visible + 1;
        }
        offset = Math.clamp(offset, 0, Math.max(0, count - visible));
    }

    private void move(Cx cx, int delta, boolean wrap) {
        int count = options.size();
        if (count == 0) {
            return;
        }
        int next = selected + delta;
        if (wrap && wrapSelection) {
            next = Math.floorMod(next, count);
        } else {
            next = Math.clamp(next, 0, count - 1);
        }
        moveTo(cx, next);
    }

    private void moveTo(Cx cx, int index) {
        if (options.isEmpty() || index == selected) {
            return;
        }
        selected = Math.clamp(index, 0, options.size() - 1);
        follow(visibleItems());
        requestRender();
        changeHandlers.emit(cx, selected);
    }

    private void choose(Cx cx) {
        if (!options.isEmpty()) {
            selectHandlers.emit(cx, options.get(selected));
        }
    }

    @Override
    protected boolean handleKey(Cx cx, KeyEvent key) {
        if (key.isRelease() || options.isEmpty()) {
            return false;
        }
        if (!key.modifiers().withoutLocks().without(io.opentui.input.Modifiers.SHIFT).isEmpty()) {
            return false;
        }
        KeyCode code = key.code();
        if (code instanceof KeyCode.Char character) {
            switch (character.codePoint()) {
                case 'k' -> move(cx, -1, true);
                case 'j' -> move(cx, 1, true);
                case ' ' -> choose(cx);
                default -> {
                    return false;
                }
            }
            return true;
        }
        if (code instanceof KeyCode.Special special) {
            switch (special) {
                case UP -> move(cx, -1, true);
                case DOWN -> move(cx, 1, true);
                case PAGE_UP -> move(cx, -visibleItems(), false);
                case PAGE_DOWN -> move(cx, visibleItems(), false);
                case HOME -> moveTo(cx, 0);
                case END -> moveTo(cx, options.size() - 1);
                case ENTER, LINE_FEED -> choose(cx);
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
        if (options.isEmpty()) {
            return false;
        }
        switch (event.kind()) {
            case DOWN -> {
                if (event.button() != MouseButton.LEFT) {
                    return false;
                }
                Rect rect = layout();
                int row = event.y() - rect.y();
                int index = offset + row / linesPerItem();
                if (row < 0 || index >= options.size()) {
                    return false;
                }
                moveTo(cx, index);
                choose(cx);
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
        int count = options.size();
        int indicatorWidth = showIndicator ? 2 : 0;
        boolean scrollbar = showScrollIndicator && count > visible;
        int textWidth = Math.max(0, width - 1 - (scrollbar ? 1 : 0));
        for (int row = 0; row < visible && offset + row < count; row++) {
            int index = offset + row;
            SelectOption option = options.get(index);
            int y = row * lines;
            boolean isSelected = index == selected;
            if (isSelected) {
                painter.fillRect(0, y, width - (scrollbar ? 1 : 0), Math.min(lines - itemSpacing, height - y),
                        selectedBg);
            }
            Color color = isSelected ? selectedFg : fg;
            String indicator = !showIndicator ? "" : isSelected ? "▶ " : "  ";
            painter.drawText(Cells.truncate(indicator + option.name(), textWidth), 1, y, color, null,
                    isSelected ? Attributes.BOLD : Attributes.NONE);
            if (showDescription && y + 1 < height && !option.description().isEmpty()) {
                Color described = isSelected ? selectedDescriptionColor : descriptionColor;
                painter.drawText(Cells.truncate(option.description(), Math.max(0, textWidth - indicatorWidth)),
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
