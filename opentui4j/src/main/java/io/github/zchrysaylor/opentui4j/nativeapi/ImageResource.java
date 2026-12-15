package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.OpenTuiException;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtImageInfo;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiSymbols;
import java.lang.foreign.MemorySegment;

/** A decoded image owned by a Context, for {@link Node#setImage}. */
public final class ImageResource extends NativeResource {
    private ImageResource(Context context, MemorySegment handle) {
        super(context, handle);
    }

    /** Decodes PNG, JPEG, WebP, or GIF bytes (at most 64 MiB, 16384 pixels per side). */
    public static ImageResource decode(Context context, byte[] bytes) {
        MemorySegment ctx = context.raw();
        MemorySegment handle = Native.withBytes(context, bytes, (allocator, segment, length) ->
                Native.createHandle(context, "ot_image_decode",
                        out -> OpenTuiSymbols.ot_image_decode(ctx, segment, length, out)));
        return new ImageResource(context, handle);
    }

    /** Wraps straight-alpha RGBA8 pixels, {@code width * height * 4} bytes in rows without padding. */
    public static ImageResource fromRgba(Context context, int width, int height, byte[] pixels) {
        MemorySegment ctx = context.raw();
        int stride = Math.multiplyExact(width, 4);
        MemorySegment handle = Native.withBytes(context, pixels, (allocator, segment, length) ->
                Native.createHandle(context, "ot_image_create_pixels",
                        out -> OpenTuiSymbols.ot_image_create_pixels(ctx, segment, length, width, height, stride,
                                OpenTuiConstants.OT_IMAGE_RGBA8, OpenTuiConstants.OT_IMAGE_ALPHA_STRAIGHT, out)));
        return new ImageResource(context, handle);
    }

    @Override
    void destroy(MemorySegment ctx, MemorySegment handle) {
        Native.cleanup("ot_image_destroy", OpenTuiSymbols.ot_image_destroy(ctx, handle));
    }

    public ImageInfo info() {
        MemorySegment ctx = ctx();
        MemorySegment h = h();
        Scratch scratch = context.scratch();
        long mark = scratch.mark();
        try {
            MemorySegment raw = OtImageInfo.allocate(scratch);
            OpenTuiException.check("ot_image_get_info", OpenTuiSymbols.ot_image_get_info(ctx, h, raw));
            return new ImageInfo(raw.get(Native.U32, OtImageInfo.WIDTH_OFFSET),
                    raw.get(Native.U32, OtImageInfo.HEIGHT_OFFSET),
                    raw.get(Native.U32, OtImageInfo.HAS_ALPHA_OFFSET) != 0);
        } finally {
            scratch.reset(mark);
        }
    }
}
