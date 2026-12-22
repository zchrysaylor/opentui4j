package io.github.zchrysaylor.opentui4j.renderable;

import io.github.zchrysaylor.opentui4j.nativeapi.EditBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Marks over ranges of an {@link EditBuffer}'s text that move with edits, carry data, and paint a highlight, as
 * {@code @opentui/core}'s extmarks do. A <em>virtual</em> mark is one unit, such as a file chip in a prompt: the cursor
 * steps over it, Backspace at its end deletes all of it, and an edit inside it drops it.
 *
 * <p>Offsets are document display cells, counting one cell per line break, like {@link
 * io.github.zchrysaylor.opentui4j.nativeapi.EditInfo#cursorOffset()}.
 *
 * <p>The controller does not see edits by itself. Whoever edits the buffer reports them: {@link #saveSnapshot()} before
 * an edit that adds an undo step, {@link #adjustForInsert} or {@link #adjustForDelete} after the edit, {@link #undo()}
 * and {@link #redo()} with the buffer's own, and {@link #clear()} after replacing the text. These also put the marks'
 * highlights back onto the buffer. The highlights use one tag of the buffer, so they leave others alone.
 */
public final class ExtmarksController {
    /** The tag of the marks' highlights unless the constructor gets another. */
    public static final int DEFAULT_HIGHLIGHT_TAG = 0xE47A;

    private static final int MAX_TAG = 0xffff;
    private static final int MAX_STYLED_PRIORITY = 255;

    /**
     * A mark.
     *
     * @param id identifies the mark in its controller; never reused
     * @param start first cell
     * @param end cell after the last
     * @param virtual whether the mark is one unit
     * @param styleId a {@link io.github.zchrysaylor.opentui4j.nativeapi.SyntaxStyle} id to paint with, or 0
     * @param priority paint order; higher paints over lower
     * @param typeId a type from {@link #registerType}, or 0
     * @param data the caller's data, or {@code null}
     */
    public record Extmark(int id, int start, int end, boolean virtual, int styleId, int priority, int typeId,
            Object data) {
        private Extmark withRange(int start, int end) {
            return new Extmark(id, start, end, virtual, styleId, priority, typeId, data);
        }

        /** Whether the mark covers the cell at {@code offset}. */
        public boolean contains(int offset) {
            return offset >= start && offset < end;
        }

        private boolean isPainted() {
            return styleId != 0 && end > start;
        }
    }

    /** What to {@link #create}. Immutable; the fields are those of {@link Extmark}, plus {@code metadata}. */
    public record Options(int start, int end, boolean virtual, int styleId, int priority, int typeId, Object data,
            Object metadata) {

        /** A plain mark over cells {@code start} to {@code end}, exclusive. */
        public static Options range(int start, int end) {
            return new Options(start, end, false, 0, 0, 0, null, null);
        }

        public Options virtual(boolean virtual) {
            return new Options(start, end, virtual, styleId, priority, typeId, data, metadata);
        }

        public Options styleId(int styleId) {
            return new Options(start, end, virtual, styleId, priority, typeId, data, metadata);
        }

        public Options priority(int priority) {
            return new Options(start, end, virtual, styleId, priority, typeId, data, metadata);
        }

        public Options typeId(int typeId) {
            return new Options(start, end, virtual, styleId, priority, typeId, data, metadata);
        }

        public Options data(Object data) {
            return new Options(start, end, virtual, styleId, priority, typeId, data, metadata);
        }

        /** Data that {@link #getMetadataFor} returns, apart from the mark's own data. */
        public Options metadata(Object metadata) {
            return new Options(start, end, virtual, styleId, priority, typeId, data, metadata);
        }
    }

    private record Entry(Extmark mark, Object metadata) {}

    /** The marks at one moment, for {@link #restoreSnapshot}. */
    public static final class Snapshot {
        private final List<Entry> entries;

        private Snapshot(Collection<Entry> entries) {
            this.entries = List.copyOf(entries);
        }

        public List<Extmark> extmarks() {
            return entries.stream().map(Entry::mark).toList();
        }
    }

    private final EditBuffer buffer;
    private final int highlightTag;
    /** By id, so in order of creation. */
    private final TreeMap<Integer, Entry> entries = new TreeMap<>();
    private final Map<String, Integer> typeIds = new HashMap<>();
    private final Map<Integer, String> typeNames = new HashMap<>();
    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();
    private int nextId = 1;
    private boolean highlighted;
    private boolean destroyed;

    public ExtmarksController(EditBuffer buffer) {
        this(buffer, DEFAULT_HIGHLIGHT_TAG);
    }

    /** @param highlightTag the {@link EditBuffer#addHighlight} tag for the marks, which nothing else may use */
    public ExtmarksController(EditBuffer buffer, int highlightTag) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        if (highlightTag < 0 || highlightTag > MAX_TAG) {
            throw new IllegalArgumentException("highlight tag out of range 0..65535: " + highlightTag);
        }
        this.highlightTag = highlightTag;
    }

    public EditBuffer buffer() {
        return buffer;
    }

    // ---- marks ------------------------------------------------------------------------------------------------------

    /**
     * Adds a mark and returns its id, or 0 without adding one if the range is negative or reversed or another number is
     * negative. The end should not be past the end of the text.
     *
     * @throws IllegalArgumentException if a styled mark's priority is over 255
     */
    public int create(Options options) {
        checkLive();
        if (options.start < 0 || options.end < options.start || options.styleId < 0 || options.priority < 0
                || options.typeId < 0) {
            return 0;
        }
        if (options.styleId != 0 && options.priority > MAX_STYLED_PRIORITY) {
            throw new IllegalArgumentException("a styled extmark's priority is at most 255, got " + options.priority);
        }
        Extmark mark = new Extmark(nextId, options.start, options.end, options.virtual, options.styleId,
                options.priority, options.typeId, options.data);
        if (mark.isPainted() && !buffer.isClosed()) {
            boolean multiline = buffer.info().lineCount() > 1;
            int startBreaks = multiline ? lineBreaks(0, mark.start) : 0;
            int endBreaks = multiline ? startBreaks + lineBreaks(mark.start, mark.end) : 0;
            paint(mark.start - startBreaks, mark.end - endBreaks, mark);
            highlighted = true;
        }
        entries.put(nextId++, new Entry(mark, options.metadata));
        return mark.id;
    }

    /** Adds a mark over cells {@code start} to {@code end}, exclusive. */
    public int create(int start, int end) {
        return create(Options.range(start, end));
    }

    /** Removes a mark. Returns whether there was one. */
    public boolean delete(int id) {
        checkLive();
        Entry removed = entries.remove(id);
        if (removed != null && removed.mark.isPainted()) {
            syncHighlights();
        }
        return removed != null;
    }

    /** The mark with an id, or {@code null}. */
    public Extmark get(int id) {
        Entry entry = entries.get(id);
        return entry == null ? null : entry.mark;
    }

    /** Every mark, by start and then by id. */
    public List<Extmark> getAll() {
        return find(mark -> true);
    }

    public List<Extmark> getVirtual() {
        return find(Extmark::virtual);
    }

    public List<Extmark> getAllForTypeId(int typeId) {
        return find(mark -> mark.typeId == typeId);
    }

    /** The marks that cover the cell at {@code offset}. */
    public List<Extmark> getAtOffset(int offset) {
        return find(mark -> mark.contains(offset));
    }

    private List<Extmark> find(Predicate<Extmark> filter) {
        List<Extmark> found = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (filter.test(entry.mark)) {
                found.add(entry.mark);
            }
        }
        // Stable, and the entries are in id order.
        found.sort((a, b) -> Integer.compare(a.start, b.start));
        return List.copyOf(found);
    }

    /** The metadata a mark was created with, or {@code null}. */
    public Object getMetadataFor(int id) {
        Entry entry = entries.get(id);
        return entry == null ? null : entry.metadata;
    }

    /** Removes every mark. Undo can still restore them. */
    public void clear() {
        entries.clear();
        syncHighlights();
    }

    // ---- types ------------------------------------------------------------------------------------------------------

    /** The id for a type name, new if the name is. */
    public int registerType(String typeName) {
        checkLive();
        Objects.requireNonNull(typeName, "typeName");
        Integer existing = typeIds.get(typeName);
        if (existing != null) {
            return existing;
        }
        int typeId = typeIds.size() + 1;
        typeIds.put(typeName, typeId);
        typeNames.put(typeId, typeName);
        return typeId;
    }

    /** The id of a registered type, or {@code null}. */
    public Integer getTypeId(String typeName) {
        return typeIds.get(typeName);
    }

    /** The name of a registered type, or {@code null}. */
    public String getTypeName(int typeId) {
        return typeNames.get(typeId);
    }

    // ---- edits ------------------------------------------------------------------------------------------------------

    /**
     * Moves the marks for {@code length} cells inserted at {@code offset}. Text at a mark's start shifts it, text at its
     * end leaves it, and text strictly inside grows it, or drops it if it is virtual.
     */
    public void adjustForInsert(int offset, int length) {
        checkLive();
        checkEdit(offset, length);
        if (length == 0) {
            return;
        }
        adjust(mark -> {
            if (mark.end <= offset) {
                return mark;
            }
            if (mark.start >= offset) {
                return mark.withRange(mark.start + length, mark.end + length);
            }
            return mark.virtual ? null : mark.withRange(mark.start, mark.end + length);
        });
    }

    /**
     * Moves the marks for {@code length} cells deleted from {@code offset}. A mark loses the deleted part, and is dropped
     * when nothing is left of it or, if it is virtual, when any part was deleted.
     */
    public void adjustForDelete(int offset, int length) {
        checkLive();
        checkEdit(offset, length);
        if (length == 0) {
            return;
        }
        int deletedEnd = offset + length;
        adjust(mark -> {
            if (mark.end <= offset) {
                return mark;
            }
            if (mark.start >= deletedEnd) {
                return mark.withRange(mark.start - length, mark.end - length);
            }
            if (mark.virtual || (mark.start >= offset && mark.end <= deletedEnd)) {
                return null;
            }
            return mark.withRange(Math.min(mark.start, offset), mark.end > deletedEnd ? mark.end - length : offset);
        });
    }

    private interface Adjustment {
        /** The moved mark, or {@code null} to drop it. */
        Extmark apply(Extmark mark);
    }

    private void adjust(Adjustment adjustment) {
        var it = entries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Entry> e = it.next();
            Extmark next = adjustment.apply(e.getValue().mark);
            if (next == null) {
                it.remove();
            } else {
                e.setValue(new Entry(next, e.getValue().metadata));
            }
        }
        // Even if no mark moved, the edit may have changed the buffer's highlights.
        syncHighlights();
    }

    private static void checkEdit(int offset, int length) {
        if (offset < 0 || length < 0) {
            throw new IllegalArgumentException("negative edit range: offset " + offset + ", length " + length);
        }
    }

    // ---- cursor -----------------------------------------------------------------------------------------------------

    /**
     * Where the cursor goes when it moves from {@code current} to {@code target}, so that it steps over virtual marks:
     * forward onto a mark to its end, and backward into one to one cell before its start, or to its start if another virtual mark ends
     * there. The result is never strictly inside a virtual mark. For {@code current == target} it is the nearer edge of
     * the marks around the cursor, the end if both are as near.
     *
     * <p>Do not apply this while extending a selection.
     */
    public int resolveCursorOffset(int current, int target) {
        if (target > current) {
            Extmark mark = oldestVirtual(target, current, Integer.MAX_VALUE);
            return outside(mark == null ? target : mark.end, true);
        }
        if (target < current) {
            Extmark mark = oldestVirtual(target, 0, current);
            return outside(mark == null ? target : beforeMark(mark.start), false);
        }
        int start = outside(current, false);
        int end = outside(current, true);
        return end - current <= current - start ? end : start;
    }

    /**
     * The virtual mark that Backspace ({@code forward} false) or Delete ({@code forward} true) at {@code cursor} deletes
     * as a whole, or {@code null} if the key deletes normally.
     */
    public Extmark virtualToDelete(int cursor, boolean forward) {
        if (forward) {
            return oldestVirtual(cursor, cursor, Integer.MAX_VALUE);
        }
        return cursor > 0 ? oldestVirtual(cursor - 1, 0, cursor) : null;
    }

    /** The virtual mark created first of those that contain {@code offset} and lie within the bounds, or {@code null}. */
    private Extmark oldestVirtual(int offset, int minStart, int maxEnd) {
        for (Entry entry : entries.values()) {
            Extmark mark = entry.mark;
            if (mark.virtual && mark.contains(offset) && mark.start >= minStart && mark.end <= maxEnd) {
                return mark;
            }
        }
        return null;
    }

    private int beforeMark(int start) {
        int edge = outside(start, false);
        int before = Math.max(0, edge - 1);
        return oldestVirtual(before, 0, Integer.MAX_VALUE) != null ? edge : before;
    }

    /** The first offset from {@code offset} toward the end or the start that is not strictly inside a virtual mark. */
    private int outside(int offset, boolean toEnd) {
        int at = offset;
        boolean moved = true;
        while (moved) {
            moved = false;
            for (Entry entry : entries.values()) {
                Extmark mark = entry.mark;
                if (mark.virtual && mark.start < at && at < mark.end) {
                    at = toEnd ? mark.end : mark.start;
                    moved = true;
                }
            }
        }
        return at;
    }

    // ---- history ----------------------------------------------------------------------------------------------------

    /**
     * Records the marks as an undo step and forgets the redo steps. Call it once for each undo step the buffer adds,
     * before the edit.
     */
    public Snapshot saveSnapshot() {
        checkLive();
        Snapshot snapshot = snapshot();
        undoStack.push(snapshot);
        redoStack.clear();
        return snapshot;
    }

    /** The marks as they are now, without recording an undo step. */
    public Snapshot snapshot() {
        return new Snapshot(entries.values());
    }

    /** Replaces the marks with those of a snapshot. Does not change the undo steps. */
    public void restoreSnapshot(Snapshot snapshot) {
        checkLive();
        entries.clear();
        for (Entry entry : snapshot.entries) {
            entries.put(entry.mark.id, entry);
        }
        syncHighlights();
    }

    /** Restores the marks from before the last step. Call it after the buffer's undo. Returns whether there was a step. */
    public boolean undo() {
        return step(undoStack, redoStack);
    }

    /** Restores the marks from before the last undo. Call it after the buffer's redo. Returns whether there was a step. */
    public boolean redo() {
        return step(redoStack, undoStack);
    }

    private boolean step(Deque<Snapshot> from, Deque<Snapshot> to) {
        checkLive();
        Snapshot snapshot = from.poll();
        if (snapshot == null) {
            return false;
        }
        to.push(snapshot());
        restoreSnapshot(snapshot);
        return true;
    }

    /** Forgets the undo and redo steps. */
    public void clearHistory() {
        undoStack.clear();
        redoStack.clear();
    }

    // ---- highlights -------------------------------------------------------------------------------------------------

    /**
     * Puts the highlights of the styled marks onto the buffer again. Changes to the marks do this; call it after something
     * else removed the buffer's highlights.
     */
    public void syncHighlights() {
        if (buffer.isClosed()) {
            return;
        }
        if (highlighted) {
            buffer.removeHighlights(highlightTag);
            highlighted = false;
        }
        // Highlight offsets do not count line breaks. One walk over the text finds how many come before each edge.
        TreeMap<Integer, Integer> highlightOffsets = new TreeMap<>();
        for (Entry entry : entries.values()) {
            if (entry.mark.isPainted()) {
                highlightOffsets.put(entry.mark.start, 0);
                highlightOffsets.put(entry.mark.end, 0);
            }
        }
        if (highlightOffsets.isEmpty()) {
            return;
        }
        boolean multiline = buffer.info().lineCount() > 1;
        int previous = 0;
        int breaks = 0;
        for (Map.Entry<Integer, Integer> edge : highlightOffsets.entrySet()) {
            int offset = edge.getKey();
            if (multiline) {
                breaks += lineBreaks(previous, offset);
            }
            edge.setValue(offset - breaks);
            previous = offset;
        }
        highlighted = true;
        for (Entry entry : entries.values()) {
            Extmark mark = entry.mark;
            if (mark.isPainted()) {
                paint(highlightOffsets.get(mark.start), highlightOffsets.get(mark.end), mark);
            }
        }
    }

    private void paint(int start, int end, Extmark mark) {
        if (end > start) {
            buffer.addHighlight(start, end, mark.styleId, mark.priority, highlightTag);
        }
    }

    private int lineBreaks(int start, int end) {
        return end > start ? (int) buffer.getRange(start, end).chars().filter(c -> c == '\n').count() : 0;
    }

    // ---- lifecycle --------------------------------------------------------------------------------------------------

    public boolean isDestroyed() {
        return destroyed;
    }

    /** Removes the marks, their highlights, the types, and the undo steps. Adding marks throws afterwards. */
    public void destroy() {
        if (destroyed) {
            return;
        }
        clear();
        clearHistory();
        typeIds.clear();
        typeNames.clear();
        destroyed = true;
    }

    private void checkLive() {
        if (destroyed) {
            throw new IllegalStateException("the ExtmarksController is destroyed");
        }
    }
}
