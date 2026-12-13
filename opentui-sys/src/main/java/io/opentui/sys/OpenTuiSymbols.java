// Generated from OpenTUI opentui.h (ABI v2). Do not edit manually.
package io.opentui.sys;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Raw Java 27 FFM downcall bindings for all 293 C ABI functions in {@code opentui.h}.
 */
public final class OpenTuiSymbols {
    private static final Linker LINKER = Linker.nativeLinker();

    private OpenTuiSymbols() {}

    private static MethodHandle downcall(String name, FunctionDescriptor descriptor) {
        SymbolLookup lookup = OpenTuiLibrary.lookup();
        MemorySegment addr = lookup.find(name).orElseThrow(() ->
            new UnsatisfiedLinkError("OpenTUI native symbol not found: " + name));
        return LINKER.downcallHandle(addr, descriptor);
    }

    private static final class Handles {
        static final MethodHandle ot_scene_set_hooks = downcall("ot_scene_set_hooks", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_frame_step_with_geometry = downcall("ot_scene_frame_step_with_geometry", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_frame_get_paint_slots = downcall("ot_scene_frame_get_paint_slots", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_frame_cancel = downcall("ot_scene_frame_cancel", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        static final MethodHandle ot_scene_create_node = downcall("ot_scene_create_node", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_destroy_node = downcall("ot_scene_destroy_node", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_move_node = downcall("ot_scene_move_node", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_clear_children = downcall("ot_scene_clear_children", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_measure = downcall("ot_scene_set_measure", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_has_measure = downcall("ot_scene_has_measure", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_reaches_hooks = downcall("ot_scene_reaches_hooks", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_painted = downcall("ot_scene_painted", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_mark_dirty = downcall("ot_scene_mark_dirty", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_style = downcall("ot_scene_set_style", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_get_style = downcall("ot_scene_get_style", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_paint = downcall("ot_scene_set_paint", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_flush = downcall("ot_scene_flush", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_surface = downcall("ot_scene_set_surface", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_box_details = downcall("ot_scene_set_box_details", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_set_viewport = downcall("ot_scene_set_viewport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_scroll = downcall("ot_scene_set_scroll", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_scroll_arrow = downcall("ot_scene_set_scroll_arrow", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_scroll_to = downcall("ot_scene_scroll_to", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_scroll_request = downcall("ot_scene_scroll_request", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_scroll = downcall("ot_scene_get_scroll", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_focus = downcall("ot_scene_set_focus", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_set_slider = downcall("ot_scene_set_slider", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_arrow = downcall("ot_scene_set_arrow", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_get_slider_thumb = downcall("ot_scene_get_slider_thumb", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_text = downcall("ot_scene_set_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_set_styled_text = downcall("ot_scene_set_styled_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_set_text_options = downcall("ot_scene_set_text_options", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_text_selection = downcall("ot_scene_set_text_selection", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_text_selection = downcall("ot_scene_get_text_selection", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_selected_text = downcall("ot_scene_get_selected_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_text = downcall("ot_scene_get_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_text_info = downcall("ot_scene_get_text_info", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_text_lines = downcall("ot_scene_get_text_lines", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_text_byte_at = downcall("ot_scene_get_text_byte_at", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_layout = downcall("ot_scene_get_layout", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_paint = downcall("ot_scene_paint", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_hit_test = downcall("ot_scene_hit_test", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_hit_test_excluding = downcall("ot_scene_hit_test_excluding", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_get_stats = downcall("ot_scene_get_stats", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_debug_flags = downcall("ot_scene_set_debug_flags", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_get_cursor_state = downcall("ot_scene_get_cursor_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_frame_copy_buffer = downcall("ot_scene_frame_copy_buffer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_measure_layout = downcall("ot_scene_measure_layout", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_render_split = downcall("ot_session_render_split", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_split_control = downcall("ot_session_split_control", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_set_screen = downcall("ot_session_set_screen", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_sync_detached = downcall("ot_session_sync_detached", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_unicode_create = downcall("ot_unicode_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_unicode_destroy = downcall("ot_unicode_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_unicode_get = downcall("ot_unicode_get", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_draw_unicode = downcall("ot_buffer_draw_unicode", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_embedded_terminal_create = downcall("ot_embedded_terminal_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_destroy = downcall("ot_embedded_terminal_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_write = downcall("ot_embedded_terminal_write", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_embedded_terminal_resize = downcall("ot_embedded_terminal_resize", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_embedded_terminal_command = downcall("ot_embedded_terminal_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_embedded_terminal_set_selection = downcall("ot_embedded_terminal_set_selection", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_embedded_terminal_get_selected_text = downcall("ot_embedded_terminal_get_selected_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_compose = downcall("ot_embedded_terminal_compose", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_embedded_terminal_cursor_get = downcall("ot_embedded_terminal_cursor_get", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_scrollbar_get = downcall("ot_embedded_terminal_scrollbar_get", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_encode_key = downcall("ot_embedded_terminal_encode_key", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_encode_mouse = downcall("ot_embedded_terminal_encode_mouse", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_encode_paste = downcall("ot_embedded_terminal_encode_paste", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_encode_focus = downcall("ot_embedded_terminal_encode_focus", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_embedded_terminal_drain_responses = downcall("ot_embedded_terminal_drain_responses", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_create = downcall("ot_edit_buffer_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_destroy = downcall("ot_edit_buffer_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_create = downcall("ot_editor_view_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_destroy = downcall("ot_editor_view_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_syntax_style_create = downcall("ot_syntax_style_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_syntax_style_destroy = downcall("ot_syntax_style_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_set_syntax_style = downcall("ot_edit_buffer_set_syntax_style", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_set_text = downcall("ot_edit_buffer_set_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_insert_text = downcall("ot_edit_buffer_insert_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_delete_range = downcall("ot_edit_buffer_delete_range", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_set_cursor = downcall("ot_edit_buffer_set_cursor", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_get_text = downcall("ot_edit_buffer_get_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_get_info = downcall("ot_edit_buffer_get_info", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_set_tab_width = downcall("ot_edit_buffer_set_tab_width", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_command = downcall("ot_edit_buffer_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_history = downcall("ot_edit_buffer_history", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_get_position = downcall("ot_edit_buffer_get_position", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_get_range = downcall("ot_edit_buffer_get_range", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_convert_offset = downcall("ot_edit_buffer_convert_offset", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_measure_text = downcall("ot_edit_buffer_measure_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_measure_text = downcall("ot_edit_measure_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_set_defaults = downcall("ot_edit_buffer_set_defaults", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_syntax_style_register = downcall("ot_syntax_style_register", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_syntax_style_resolve = downcall("ot_syntax_style_resolve", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_syntax_style_get_count = downcall("ot_syntax_style_get_count", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_highlight = downcall("ot_edit_buffer_highlight", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_get_highlights = downcall("ot_edit_buffer_get_highlights", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_group_set = downcall("ot_context_group_set", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_set_layer = downcall("ot_edit_buffer_set_layer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_edit_buffer_mark = downcall("ot_edit_buffer_mark", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_edit_buffer_get_marks = downcall("ot_edit_buffer_get_marks", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_create = downcall("ot_markdown_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_destroy = downcall("ot_markdown_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_set_options = downcall("ot_markdown_set_options", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_append = downcall("ot_markdown_append", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_set = downcall("ot_markdown_set", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_finish = downcall("ot_markdown_finish", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_get_source = downcall("ot_markdown_get_source", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_read_changes = downcall("ot_markdown_read_changes", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_read_source = downcall("ot_markdown_read_source", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_read_leaf = downcall("ot_markdown_read_leaf", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_markdown_bind = downcall("ot_markdown_bind", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_set_viewport = downcall("ot_editor_view_set_viewport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_editor_view_get_viewport = downcall("ot_editor_view_get_viewport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_set_scroll_margin = downcall("ot_editor_view_set_scroll_margin", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_FLOAT));
        static final MethodHandle ot_editor_view_command = downcall("ot_editor_view_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_editor_view_replace_selection = downcall("ot_editor_view_replace_selection", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_set_tab_color = downcall("ot_editor_view_set_tab_color", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_select = downcall("ot_editor_view_select", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_get_info = downcall("ot_editor_view_get_info", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_get_selection = downcall("ot_editor_view_get_selection", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_get_selected_text = downcall("ot_editor_view_get_selected_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_get_position = downcall("ot_editor_view_get_position", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_get_lines = downcall("ot_editor_view_get_lines", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_measure = downcall("ot_editor_view_measure", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_editor_view_set_placeholder = downcall("ot_editor_view_set_placeholder", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_context_set_edit_event_callback = downcall("ot_context_set_edit_event_callback", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_set_selection_colors = downcall("ot_context_set_selection_colors", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_editor_view = downcall("ot_scene_set_editor_view", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_editor_options = downcall("ot_scene_set_editor_options", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_destroy = downcall("ot_image_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_inspect = downcall("ot_image_inspect", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_decode = downcall("ot_image_decode", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_create_pixels = downcall("ot_image_create_pixels", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_update_pixels = downcall("ot_image_update_pixels", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_image_clone = downcall("ot_image_clone", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_retain = downcall("ot_image_retain", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_get_info = downcall("ot_image_get_info", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_resize = downcall("ot_image_resize", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_extract = downcall("ot_image_extract", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_extend = downcall("ot_image_extend", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_transform = downcall("ot_image_transform", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_composite = downcall("ot_image_composite", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_copy_pixels = downcall("ot_image_copy_pixels", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_image_copy_png = downcall("ot_image_copy_png", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_take_pixels = downcall("ot_image_take_pixels", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_image_pixels_release = downcall("ot_image_pixels_release", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_image = downcall("ot_scene_set_image", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_crop = downcall("ot_scene_set_crop", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_set_video = downcall("ot_scene_set_video", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_video_open = downcall("ot_video_open", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_video_play = downcall("ot_video_play", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_video_pause = downcall("ot_video_pause", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_video_seek = downcall("ot_video_seek", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        static final MethodHandle ot_video_set_loop = downcall("ot_video_set_loop", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_video_set_muted = downcall("ot_video_set_muted", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_video_set_volume = downcall("ot_video_set_volume", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_FLOAT));
        static final MethodHandle ot_video_set_av_sync_offset = downcall("ot_video_set_av_sync_offset", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        static final MethodHandle ot_video_set_max_fps = downcall("ot_video_set_max_fps", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_video_get_state = downcall("ot_video_get_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_video_get_error = downcall("ot_video_get_error", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_audio_create = downcall("ot_audio_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_audio_destroy = downcall("ot_audio_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_audio_start = downcall("ot_audio_start", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_audio_stop = downcall("ot_audio_stop", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_audio_load = downcall("ot_audio_load", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        static final MethodHandle ot_audio_play = downcall("ot_audio_play", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_FLOAT, ValueLayout.ADDRESS));
        static final MethodHandle ot_audio_stop_voice = downcall("ot_audio_stop_voice", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_audio_set_volume = downcall("ot_audio_set_volume", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_FLOAT));
        static final MethodHandle ot_audio_mix = downcall("ot_audio_mix", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_image = downcall("ot_buffer_draw_image", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_set_image_resolution = downcall("ot_session_set_image_resolution", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_set_kitty_image_transport = downcall("ot_session_set_kitty_image_transport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_get_kitty_image_transport = downcall("ot_session_get_kitty_image_transport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_poll_kitty_image_transport = downcall("ot_session_poll_kitty_image_transport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_cancel_kitty_image_transport = downcall("ot_session_cancel_kitty_image_transport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_process_kitty_image_reply = downcall("ot_session_process_kitty_image_reply", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_start_kitty_file_probe = downcall("ot_session_start_kitty_file_probe", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_create = downcall("ot_text_buffer_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_destroy = downcall("ot_text_buffer_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_create = downcall("ot_text_buffer_view_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_destroy = downcall("ot_text_buffer_view_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_set_text = downcall("ot_text_buffer_set_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_append = downcall("ot_text_buffer_append", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_clear = downcall("ot_text_buffer_clear", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_set_styled_text = downcall("ot_text_buffer_set_styled_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_replace_styled_batch = downcall("ot_text_buffer_replace_styled_batch", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_set_syntax_style = downcall("ot_text_buffer_set_syntax_style", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_get_info = downcall("ot_text_buffer_get_info", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_get_text = downcall("ot_text_buffer_get_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_get_range = downcall("ot_text_buffer_get_range", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_set_defaults = downcall("ot_text_buffer_set_defaults", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_set_tab_width = downcall("ot_text_buffer_set_tab_width", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_set_width_method = downcall("ot_text_buffer_set_width_method", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_highlight = downcall("ot_text_buffer_highlight", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_get_highlights = downcall("ot_text_buffer_get_highlights", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_set_layer = downcall("ot_text_buffer_set_layer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_view_set_viewport = downcall("ot_text_buffer_view_set_viewport", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_view_command = downcall("ot_text_buffer_view_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_text_buffer_view_set_tab_color = downcall("ot_text_buffer_view_set_tab_color", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_select = downcall("ot_text_buffer_view_select", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_get_info = downcall("ot_text_buffer_view_get_info", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_get_selected_text = downcall("ot_text_buffer_view_get_selected_text", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_get_lines = downcall("ot_text_buffer_view_get_lines", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_text_buffer_view_measure = downcall("ot_text_buffer_view_measure", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_text_view = downcall("ot_scene_set_text_view", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_set_text_view_paint = downcall("ot_scene_set_text_view_paint", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_text_view = downcall("ot_buffer_draw_text_view", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_editor_view = downcall("ot_buffer_draw_editor_view", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_scene_body = downcall("ot_buffer_draw_scene_body", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_frame_acquire_buffer_lease = downcall("ot_scene_frame_acquire_buffer_lease", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_scene_frame_commit = downcall("ot_scene_frame_commit", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_abi_version = downcall("ot_context_abi_version", FunctionDescriptor.of(ValueLayout.JAVA_INT));
        static final MethodHandle ot_context_create = downcall("ot_context_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_destroy = downcall("ot_context_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_get_last_error = downcall("ot_context_get_last_error", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_drain_diagnostics = downcall("ot_context_drain_diagnostics", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_context_get_link_url = downcall("ot_context_get_link_url", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_create = downcall("ot_buffer_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_destroy = downcall("ot_buffer_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_resize = downcall("ot_buffer_resize", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw = downcall("ot_buffer_draw", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_stack = downcall("ot_buffer_stack", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_draw_grid = downcall("ot_buffer_draw_grid", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_packed = downcall("ot_buffer_draw_packed", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_supersample = downcall("ot_buffer_draw_supersample", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_draw_grayscale = downcall("ot_buffer_draw_grayscale", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_color_matrix = downcall("ot_buffer_color_matrix", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_buffer_acquire_lease = downcall("ot_buffer_acquire_lease", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_create = downcall("ot_session_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_attach_renderer = downcall("ot_session_attach_renderer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_attach_renderer_with_env = downcall("ot_session_attach_renderer_with_env", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_render = downcall("ot_session_render", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_resize_renderer = downcall("ot_session_resize_renderer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_draw_buffer = downcall("ot_session_draw_buffer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_scene_frame_draw_buffer = downcall("ot_scene_frame_draw_buffer", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_set_debug_overlay = downcall("ot_session_set_debug_overlay", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_update_stats = downcall("ot_session_update_stats", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_INT, ValueLayout.JAVA_DOUBLE));
        static final MethodHandle ot_session_update_memory_stats = downcall("ot_session_update_memory_stats", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_dump_hit_grid = downcall("ot_session_dump_hit_grid", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_get_renderer_state = downcall("ot_session_get_renderer_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_acquire_buffer_lease = downcall("ot_session_acquire_buffer_lease", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_get_link_id = downcall("ot_session_get_link_id", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_lease_validate = downcall("ot_buffer_lease_validate", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_lease_release = downcall("ot_buffer_lease_release", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_lease_get_real_char_size = downcall("ot_buffer_lease_get_real_char_size", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_buffer_lease_write_resolved_chars = downcall("ot_buffer_lease_write_resolved_chars", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_setup_terminal = downcall("ot_session_setup_terminal", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_suspend = downcall("ot_session_suspend", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_resume = downcall("ot_session_resume", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_get_terminal_state = downcall("ot_session_get_terminal_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_control = downcall("ot_session_control", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_get_capabilities = downcall("ot_session_get_capabilities", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_clipboard = downcall("ot_session_clipboard", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_set_palette_state = downcall("ot_session_set_palette_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_notification = downcall("ot_session_notification", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_pump = downcall("ot_session_pump", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_input_feed = downcall("ot_session_input_feed", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_input_expect = downcall("ot_session_input_expect", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_input_reset = downcall("ot_session_input_reset", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_get_write_limit = downcall("ot_session_get_write_limit", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_write = downcall("ot_session_write", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_read_output = downcall("ot_session_read_output", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_drain_output = downcall("ot_session_drain_output", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_drain_stdout = downcall("ot_session_drain_stdout", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_post_stdout = downcall("ot_session_post_stdout", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_complete_output = downcall("ot_session_complete_output", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_close = downcall("ot_session_close", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_drop_output = downcall("ot_session_drop_output", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_pump_exit = downcall("ot_session_pump_exit", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_terminal_flush_input = downcall("ot_terminal_flush_input", FunctionDescriptor.of(ValueLayout.JAVA_INT));
        static final MethodHandle ot_session_cancel = downcall("ot_session_cancel", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_get_state = downcall("ot_session_get_state", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_session_destroy = downcall("ot_session_destroy", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_service_create = downcall("ot_clipboard_service_create", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_clipboard_service_begin_shutdown = downcall("ot_clipboard_service_begin_shutdown", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_service_poll_shutdown = downcall("ot_clipboard_service_poll_shutdown", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_service_destroy = downcall("ot_clipboard_service_destroy", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_service_drain = downcall("ot_clipboard_service_drain", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_read_operation_start = downcall("ot_clipboard_read_operation_start", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_BYTE, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_write_operation_start = downcall("ot_clipboard_write_operation_start", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_BYTE, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_clear_operation_start = downcall("ot_clipboard_clear_operation_start", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.JAVA_BYTE, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_poll = downcall("ot_clipboard_operation_poll", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_cancel = downcall("ot_clipboard_operation_cancel", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_result_mime_length = downcall("ot_clipboard_operation_result_mime_length", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_result_mime_copy = downcall("ot_clipboard_operation_result_mime_copy", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_clipboard_operation_result_data_length = downcall("ot_clipboard_operation_result_data_length", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_result_data_copy = downcall("ot_clipboard_operation_result_data_copy", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_clipboard_operation_result_error_code = downcall("ot_clipboard_operation_result_error_code", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_result_diagnostic_length = downcall("ot_clipboard_operation_result_diagnostic_length", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        static final MethodHandle ot_clipboard_operation_result_diagnostic_copy = downcall("ot_clipboard_operation_result_diagnostic_copy", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        static final MethodHandle ot_clipboard_operation_destroy = downcall("ot_clipboard_operation_destroy", FunctionDescriptor.of(ValueLayout.JAVA_BYTE, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    }

    public static int ot_scene_set_hooks(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_hooks.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_step_with_geometry(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, MemorySegment a4, int a5, MemorySegment a6, MemorySegment a7) {
        try {
            return (int) Handles.ot_scene_frame_step_with_geometry.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_get_paint_slots(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_frame_get_paint_slots.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_cancel(MemorySegment a0, MemorySegment a1, long a2) {
        try {
            return (int) Handles.ot_scene_frame_cancel.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_create_node(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_create_node.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_destroy_node(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_scene_destroy_node.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_move_node(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_scene_move_node.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_clear_children(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_scene_clear_children.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_measure(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_measure.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_has_measure(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_has_measure.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_reaches_hooks(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_reaches_hooks.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_painted(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_painted.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_mark_dirty(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_scene_mark_dirty.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_style(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5, float a6, int a7) {
        try {
            return (int) Handles.ot_scene_set_style.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_style(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_get_style.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_paint(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_paint.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_flush(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_scene_flush.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_surface(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_surface.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_box_details(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, MemorySegment a5, int a6) {
        try {
            return (int) Handles.ot_scene_set_box_details.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_viewport(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_viewport.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_scroll(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_scroll.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_scroll_arrow(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4, MemorySegment a5, int a6) {
        try {
            return (int) Handles.ot_scene_set_scroll_arrow.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_scroll_to(MemorySegment a0, MemorySegment a1, double a2, double a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_scroll_to.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_scroll_request(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_scene_scroll_request.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_scroll(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_get_scroll.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_focus(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_scene_set_focus.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_slider(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_slider.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_arrow(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4) {
        try {
            return (int) Handles.ot_scene_set_arrow.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_slider_thumb(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_get_slider_thumb.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_scene_set_text.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_styled_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, int a5, MemorySegment a6, int a7) {
        try {
            return (int) Handles.ot_scene_set_styled_text.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_text_options(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_text_options.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_text_selection(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_scene_set_text_selection.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_text_selection(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_get_text_selection.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_selected_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_get_selected_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_get_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_text_info(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_get_text_info.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_text_lines(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_get_text_lines.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_text_byte_at(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_get_text_byte_at.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_layout(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_scene_get_layout.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_paint(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_paint.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_hit_test(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_hit_test.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_hit_test_excluding(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_hit_test_excluding.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_stats(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_get_stats.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_debug_flags(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_scene_set_debug_flags.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_get_cursor_state(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_get_cursor_state.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_copy_buffer(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_scene_frame_copy_buffer.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_measure_layout(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_measure_layout.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_render_split(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5, int a6, MemorySegment a7) {
        try {
            return (int) Handles.ot_session_render_split.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_split_control(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_session_split_control.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_set_screen(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5, int a6) {
        try {
            return (int) Handles.ot_session_set_screen.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_sync_detached(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_sync_detached.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_unicode_create(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_unicode_create.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_unicode_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_unicode_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_unicode_get(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_unicode_get.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_unicode(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5, int a6, MemorySegment a7, MemorySegment a8, int a9) {
        try {
            return (int) Handles.ot_buffer_draw_unicode.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_embedded_terminal_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_embedded_terminal_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_write(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_embedded_terminal_write.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_resize(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_embedded_terminal_resize.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_command(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_embedded_terminal_command.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_set_selection(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5) {
        try {
            return (int) Handles.ot_embedded_terminal_set_selection.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_get_selected_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_embedded_terminal_get_selected_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_compose(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5) {
        try {
            return (int) Handles.ot_embedded_terminal_compose.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_cursor_get(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_embedded_terminal_cursor_get.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_scrollbar_get(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_embedded_terminal_scrollbar_get.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_encode_key(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, MemorySegment a5, int a6, MemorySegment a7, int a8, MemorySegment a9) {
        try {
            return (int) Handles.ot_embedded_terminal_encode_key.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_encode_mouse(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_embedded_terminal_encode_mouse.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_encode_paste(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_embedded_terminal_encode_paste.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_encode_focus(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_embedded_terminal_encode_focus.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_embedded_terminal_drain_responses(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_embedded_terminal_drain_responses.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_edit_buffer_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_edit_buffer_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_create(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_editor_view_create.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_editor_view_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_syntax_style_create(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_syntax_style_create.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_syntax_style_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_syntax_style_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_set_syntax_style(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_edit_buffer_set_syntax_style.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_set_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4) {
        try {
            return (int) Handles.ot_edit_buffer_set_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_insert_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_edit_buffer_insert_text.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_delete_range(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5) {
        try {
            return (int) Handles.ot_edit_buffer_delete_range.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_set_cursor(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_edit_buffer_set_cursor.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_get_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_edit_buffer_get_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_get_info(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_edit_buffer_get_info.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_set_tab_width(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_edit_buffer_set_tab_width.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_command(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_edit_buffer_command.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_history(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_edit_buffer_history.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_get_position(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_edit_buffer_get_position.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_get_range(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5, int a6, MemorySegment a7, int a8, MemorySegment a9) {
        try {
            return (int) Handles.ot_edit_buffer_get_range.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_convert_offset(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_edit_buffer_convert_offset.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_measure_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_edit_buffer_measure_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_measure_text(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_edit_measure_text.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_set_defaults(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_edit_buffer_set_defaults.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_syntax_style_register(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_syntax_style_register.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_syntax_style_resolve(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_syntax_style_resolve.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_syntax_style_get_count(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_syntax_style_get_count.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_highlight(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_edit_buffer_highlight.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_get_highlights(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_edit_buffer_get_highlights.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_group_set(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_context_group_set.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_set_layer(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5, int a6) {
        try {
            return (int) Handles.ot_edit_buffer_set_layer.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_mark(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_edit_buffer_mark.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_edit_buffer_get_marks(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_edit_buffer_get_marks.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_markdown_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_markdown_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_set_options(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_markdown_set_options.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_append(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_markdown_append.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_set(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_markdown_set.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_finish(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_markdown_finish.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_get_source(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_markdown_get_source.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_read_changes(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_markdown_read_changes.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_read_source(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_markdown_read_source.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_read_leaf(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5, MemorySegment a6, MemorySegment a7, int a8, MemorySegment a9, MemorySegment a10, int a11, MemorySegment a12) {
        try {
            return (int) Handles.ot_markdown_read_leaf.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9, a10, a11, a12);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_markdown_bind(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_markdown_bind.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_set_viewport(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4) {
        try {
            return (int) Handles.ot_editor_view_set_viewport.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_get_viewport(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_editor_view_get_viewport.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_set_scroll_margin(MemorySegment a0, MemorySegment a1, float a2) {
        try {
            return (int) Handles.ot_editor_view_set_scroll_margin.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_command(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_editor_view_command.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_replace_selection(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_editor_view_replace_selection.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_set_tab_color(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_editor_view_set_tab_color.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_select(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_editor_view_select.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_get_info(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_editor_view_get_info.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_get_selection(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_editor_view_get_selection.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_get_selected_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_editor_view_get_selected_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_get_position(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_editor_view_get_position.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_get_lines(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_editor_view_get_lines.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_measure(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_editor_view_measure.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_editor_view_set_placeholder(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, int a5) {
        try {
            return (int) Handles.ot_editor_view_set_placeholder.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_set_edit_event_callback(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_context_set_edit_event_callback.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_set_selection_colors(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_context_set_selection_colors.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_editor_view(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_editor_view.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_editor_options(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_editor_options.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_image_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_inspect(MemorySegment a0, MemorySegment a1, long a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_image_inspect.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_decode(MemorySegment a0, MemorySegment a1, long a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_image_decode.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_create_pixels(MemorySegment a0, MemorySegment a1, long a2, int a3, int a4, int a5, int a6, int a7, MemorySegment a8) {
        try {
            return (int) Handles.ot_image_create_pixels.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_update_pixels(MemorySegment a0, MemorySegment a1, MemorySegment a2, long a3, int a4, int a5, int a6) {
        try {
            return (int) Handles.ot_image_update_pixels.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_clone(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_image_clone.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_retain(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_image_retain.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_get_info(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_image_get_info.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_resize(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_image_resize.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_extract(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_image_extract.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_extend(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5, MemorySegment a6, MemorySegment a7) {
        try {
            return (int) Handles.ot_image_extend.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_transform(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_image_transform.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_composite(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4, int a5, byte a6, MemorySegment a7) {
        try {
            return (int) Handles.ot_image_composite.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_copy_pixels(MemorySegment a0, MemorySegment a1, MemorySegment a2, long a3, int a4, int a5) {
        try {
            return (int) Handles.ot_image_copy_pixels.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_copy_png(MemorySegment a0, MemorySegment a1, MemorySegment a2, long a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_image_copy_png.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_take_pixels(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_image_take_pixels.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_image_pixels_release(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_image_pixels_release.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_image(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_scene_set_image.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_crop(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5) {
        try {
            return (int) Handles.ot_scene_set_crop.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_video(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_scene_set_video.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_open(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_video_open.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_play(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_video_play.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_pause(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_video_pause.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_seek(MemorySegment a0, MemorySegment a1, long a2) {
        try {
            return (int) Handles.ot_video_seek.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_set_loop(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_video_set_loop.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_set_muted(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_video_set_muted.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_set_volume(MemorySegment a0, MemorySegment a1, float a2) {
        try {
            return (int) Handles.ot_video_set_volume.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_set_av_sync_offset(MemorySegment a0, MemorySegment a1, long a2) {
        try {
            return (int) Handles.ot_video_set_av_sync_offset.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_set_max_fps(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_video_set_max_fps.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_get_state(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_video_get_state.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_video_get_error(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_video_get_error.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_create(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_audio_create.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_audio_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_start(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_audio_start.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_stop(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_audio_stop.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_load(MemorySegment a0, MemorySegment a1, MemorySegment a2, long a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_audio_load.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_play(MemorySegment a0, MemorySegment a1, int a2, float a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_audio_play.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_stop_voice(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_audio_stop_voice.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_set_volume(MemorySegment a0, MemorySegment a1, float a2) {
        try {
            return (int) Handles.ot_audio_set_volume.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_audio_mix(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4) {
        try {
            return (int) Handles.ot_audio_mix.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_image(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, MemorySegment a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_buffer_draw_image.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_set_image_resolution(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, int a5) {
        try {
            return (int) Handles.ot_session_set_image_resolution.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_set_kitty_image_transport(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_session_set_kitty_image_transport.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_kitty_image_transport(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_get_kitty_image_transport.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_poll_kitty_image_transport(MemorySegment a0, MemorySegment a1, long a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_session_poll_kitty_image_transport.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_cancel_kitty_image_transport(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_session_cancel_kitty_image_transport.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_process_kitty_image_reply(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_session_process_kitty_image_reply.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_start_kitty_file_probe(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_start_kitty_file_probe.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_text_buffer_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_text_buffer_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_text_buffer_view_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_text_buffer_view_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_text_buffer_set_text.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_append(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_text_buffer_append.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_clear(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_text_buffer_clear.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_styled_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, int a5, MemorySegment a6, int a7) {
        try {
            return (int) Handles.ot_text_buffer_set_styled_text.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_replace_styled_batch(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5, int a6, MemorySegment a7, int a8, MemorySegment a9) {
        try {
            return (int) Handles.ot_text_buffer_replace_styled_batch.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_syntax_style(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_text_buffer_set_syntax_style.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_get_info(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_text_buffer_get_info.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_get_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_text_buffer_get_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_get_range(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_text_buffer_get_range.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_defaults(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_text_buffer_set_defaults.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_tab_width(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_text_buffer_set_tab_width.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_width_method(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_text_buffer_set_width_method.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_highlight(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_text_buffer_highlight.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_get_highlights(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_text_buffer_get_highlights.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_set_layer(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4, MemorySegment a5, int a6) {
        try {
            return (int) Handles.ot_text_buffer_set_layer.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_set_viewport(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_text_buffer_view_set_viewport.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_command(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_text_buffer_view_command.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_set_tab_color(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_text_buffer_view_set_tab_color.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_select(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_text_buffer_view_select.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_get_info(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_text_buffer_view_get_info.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_get_selected_text(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_text_buffer_view_get_selected_text.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_get_lines(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_text_buffer_view_get_lines.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_text_buffer_view_measure(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_text_buffer_view_measure.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_text_view(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_scene_set_text_view.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_set_text_view_paint(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_scene_set_text_view_paint.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_text_view(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5) {
        try {
            return (int) Handles.ot_buffer_draw_text_view.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_editor_view(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5) {
        try {
            return (int) Handles.ot_buffer_draw_editor_view.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_scene_body(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5) {
        try {
            return (int) Handles.ot_buffer_draw_scene_body.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_acquire_buffer_lease(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_frame_acquire_buffer_lease.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_commit(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_scene_frame_commit.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_abi_version() {
        try {
            return (int) Handles.ot_context_abi_version.invokeExact();
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_create(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_context_create.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_destroy(MemorySegment a0) {
        try {
            return (int) Handles.ot_context_destroy.invokeExact(a0);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_get_last_error(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_context_get_last_error.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_drain_diagnostics(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_context_drain_diagnostics.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_context_get_link_url(MemorySegment a0, int a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_context_get_link_url.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_buffer_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_buffer_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_resize(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_buffer_resize.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, MemorySegment a4, MemorySegment a5, int a6, MemorySegment a7, int a8) {
        try {
            return (int) Handles.ot_buffer_draw.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_stack(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4, int a5, int a6, int a7, MemorySegment a8, MemorySegment a9) {
        try {
            return (int) Handles.ot_buffer_stack.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_grid(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, MemorySegment a4, int a5, MemorySegment a6, int a7) {
        try {
            return (int) Handles.ot_buffer_draw_grid.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_packed(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5, int a6, int a7, int a8) {
        try {
            return (int) Handles.ot_buffer_draw_packed.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_supersample(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5, int a6, int a7, int a8) {
        try {
            return (int) Handles.ot_buffer_draw_supersample.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_draw_grayscale(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5, int a6, int a7, int a8, MemorySegment a9, MemorySegment a10, int a11) {
        try {
            return (int) Handles.ot_buffer_draw_grayscale.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9, a10, a11);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_color_matrix(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, MemorySegment a5, int a6, MemorySegment a7, int a8) {
        try {
            return (int) Handles.ot_buffer_color_matrix.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_acquire_lease(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_buffer_acquire_lease.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_create(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_create.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_attach_renderer(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_attach_renderer.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_attach_renderer_with_env(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_session_attach_renderer_with_env.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_render(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_session_render.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_resize_renderer(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_session_resize_renderer.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_draw_buffer(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4) {
        try {
            return (int) Handles.ot_session_draw_buffer.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_scene_frame_draw_buffer(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4, int a5) {
        try {
            return (int) Handles.ot_scene_frame_draw_buffer.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_set_debug_overlay(MemorySegment a0, MemorySegment a1, int a2, int a3) {
        try {
            return (int) Handles.ot_session_set_debug_overlay.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_update_stats(MemorySegment a0, MemorySegment a1, double a2, int a3, double a4) {
        try {
            return (int) Handles.ot_session_update_stats.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_update_memory_stats(MemorySegment a0, MemorySegment a1, int a2, int a3, int a4) {
        try {
            return (int) Handles.ot_session_update_memory_stats.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_dump_hit_grid(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_dump_hit_grid.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_renderer_state(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_get_renderer_state.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_acquire_buffer_lease(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_session_acquire_buffer_lease.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_link_id(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_session_get_link_id.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_lease_validate(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_buffer_lease_validate.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_lease_release(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_buffer_lease_release.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_lease_get_real_char_size(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_buffer_lease_get_real_char_size.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_buffer_lease_write_resolved_chars(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, int a4, MemorySegment a5, int a6, MemorySegment a7) {
        try {
            return (int) Handles.ot_buffer_lease_write_resolved_chars.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_setup_terminal(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_setup_terminal.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_suspend(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_suspend.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_resume(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_resume.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_terminal_state(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_get_terminal_state.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_control(MemorySegment a0, MemorySegment a1, MemorySegment a2, MemorySegment a3, int a4) {
        try {
            return (int) Handles.ot_session_control.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_capabilities(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_get_capabilities.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_clipboard(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, int a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_session_clipboard.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_set_palette_state(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, MemorySegment a5, int a6) {
        try {
            return (int) Handles.ot_session_set_palette_state.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_notification(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4, int a5, MemorySegment a6) {
        try {
            return (int) Handles.ot_session_notification.invokeExact(a0, a1, a2, a3, a4, a5, a6);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_pump(MemorySegment a0, MemorySegment a1, long a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_session_pump.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_input_feed(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, long a4, MemorySegment a5, int a6, MemorySegment a7, int a8, MemorySegment a9) {
        try {
            return (int) Handles.ot_session_input_feed.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8, a9);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_input_expect(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_session_input_expect.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_input_reset(MemorySegment a0, MemorySegment a1, int a2) {
        try {
            return (int) Handles.ot_session_input_reset.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_write_limit(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_get_write_limit.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_write(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_session_write.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_read_output(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3, MemorySegment a4) {
        try {
            return (int) Handles.ot_session_read_output.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_drain_output(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3, MemorySegment a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_session_drain_output.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_drain_stdout(MemorySegment a0, MemorySegment a1, int a2, MemorySegment a3) {
        try {
            return (int) Handles.ot_session_drain_stdout.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_post_stdout(MemorySegment a0, MemorySegment a1, int a2, int a3, MemorySegment a4, MemorySegment a5) {
        try {
            return (int) Handles.ot_session_post_stdout.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_complete_output(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (int) Handles.ot_session_complete_output.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_close(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_close.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_drop_output(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_drop_output.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_pump_exit(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_pump_exit.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_terminal_flush_input() {
        try {
            return (int) Handles.ot_terminal_flush_input.invokeExact();
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_cancel(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_cancel.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_get_state(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (int) Handles.ot_session_get_state.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_session_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (int) Handles.ot_session_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static int ot_clipboard_service_create(MemorySegment a0, int a1, int a2, MemorySegment a3, int a4) {
        try {
            return (int) Handles.ot_clipboard_service_create.invokeExact(a0, a1, a2, a3, a4);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_service_begin_shutdown(MemorySegment a0) {
        try {
            return (byte) Handles.ot_clipboard_service_begin_shutdown.invokeExact(a0);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_service_poll_shutdown(MemorySegment a0) {
        try {
            return (byte) Handles.ot_clipboard_service_poll_shutdown.invokeExact(a0);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_service_destroy(MemorySegment a0) {
        try {
            return (byte) Handles.ot_clipboard_service_destroy.invokeExact(a0);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_service_drain(MemorySegment a0) {
        try {
            return (byte) Handles.ot_clipboard_service_drain.invokeExact(a0);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_read_operation_start(MemorySegment a0, MemorySegment a1, int a2, byte a3, int a4, int a5, int a6, int a7, MemorySegment a8) {
        try {
            return (byte) Handles.ot_clipboard_read_operation_start.invokeExact(a0, a1, a2, a3, a4, a5, a6, a7, a8);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_write_operation_start(MemorySegment a0, MemorySegment a1, int a2, byte a3, int a4, MemorySegment a5) {
        try {
            return (byte) Handles.ot_clipboard_write_operation_start.invokeExact(a0, a1, a2, a3, a4, a5);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_clear_operation_start(MemorySegment a0, byte a1, int a2, MemorySegment a3) {
        try {
            return (byte) Handles.ot_clipboard_clear_operation_start.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_poll(MemorySegment a0, MemorySegment a1) {
        try {
            return (byte) Handles.ot_clipboard_operation_poll.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_cancel(MemorySegment a0, MemorySegment a1) {
        try {
            return (byte) Handles.ot_clipboard_operation_cancel.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_mime_length(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_mime_length.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_mime_copy(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_mime_copy.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_data_length(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_data_length.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_data_copy(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_data_copy.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_error_code(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_error_code.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_diagnostic_length(MemorySegment a0, MemorySegment a1, MemorySegment a2) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_diagnostic_length.invokeExact(a0, a1, a2);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_result_diagnostic_copy(MemorySegment a0, MemorySegment a1, MemorySegment a2, int a3) {
        try {
            return (byte) Handles.ot_clipboard_operation_result_diagnostic_copy.invokeExact(a0, a1, a2, a3);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    public static byte ot_clipboard_operation_destroy(MemorySegment a0, MemorySegment a1) {
        try {
            return (byte) Handles.ot_clipboard_operation_destroy.invokeExact(a0, a1);
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) throw re;
            if (t instanceof Error e) throw e;
            throw new RuntimeException(t);
        }
    }

    /** Callback FunctionDescriptors for FFM upcall stubs. */
    public static final class CallbackDescriptors {
        private CallbackDescriptors() {}
        public static final FunctionDescriptor OT_SCENE_MEASURE_CALLBACK = FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS);
        public static final FunctionDescriptor OT_EDIT_EVENT_CALLBACK = FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT);
        public static final FunctionDescriptor OT_OUTPUT_WRITE_CALLBACK = FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT);
    }
}
