package io.opentui.nativeapi;

import io.opentui.OpenTuiException;
import io.opentui.sys.OpenTuiConstants;
import io.opentui.sys.OpenTuiStructs.OtImageInfo;
import io.opentui.sys.OpenTuiSymbols;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/** A decoded image owned by a Context, for {@link Node#setImage}. */
public final class ImageResource extends NativeResource {
    private ImageResource(Context context, MemorySegment handle) {
        super(context, handle);
    }

    /** Decodes PNG, JPEG, WebP, or GIF bytes (at most 64 MiB, 16384 pixels per side). */
    public static ImageResource decode(Context context, byte[] bytes) {
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_image_decode",
                    OpenTuiSymbols.ot_image_decode(context.raw(), Native.bytes(arena, bytes), bytes.length, handle));
        }
        return new ImageResource(context, handle);
    }

    /** Wraps straight-alpha RGBA8 pixels, {@code width * height * 4} bytes in rows without padding. */
    public static ImageResource fromRgba(Context context, int width, int height, byte[] pixels) {
        MemorySegment handle = Native.newHandle();
        try (Arena arena = Arena.ofConfined()) {
            OpenTuiException.check("ot_image_create_pixels", OpenTuiSymbols.ot_image_create_pixels(context.raw(),
                    Native.bytes(arena, pixels), pixels.length, width, height, Math.multiplyExact(width, 4),
                    OpenTuiConstants.OT_IMAGE_RGBA8, OpenTuiConstants.OT_IMAGE_ALPHA_STRAIGHT, handle));
        }
        return new ImageResource(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_image_destroy", OpenTuiSymbols.ot_image_destroy(ctx, handle));
    }

    public ImageInfo info() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment raw = OtImageInfo.allocate(arena);
            OpenTuiException.check("ot_image_get_info", OpenTuiSymbols.ot_image_get_info(ctx(), h(), raw));
            return new ImageInfo(raw.get(Native.U32, OtImageInfo.WIDTH_OFFSET),
                    raw.get(Native.U32, OtImageInfo.HEIGHT_OFFSET),
                    raw.get(Native.U32, OtImageInfo.HAS_ALPHA_OFFSET) != 0);
        }
    }
}
