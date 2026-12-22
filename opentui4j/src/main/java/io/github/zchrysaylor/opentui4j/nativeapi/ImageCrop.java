package io.github.zchrysaylor.opentui4j.nativeapi;

/** The region of an image's or video's source, in source pixels, that a node shows. */
public record ImageCrop(int left, int top, int width, int height) {
    public ImageCrop {
        if (left < 0 || top < 0 || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("crop needs a non-negative left and top and a positive width and height,"
                    + " got " + width + "x" + height + " at " + left + "," + top);
        }
    }

    /** Returns this crop, or throws {@link IllegalArgumentException} if it does not lie inside the source. */
    public ImageCrop checkBounds(int imgW, int imgH) {
        if ((long) left + width > imgW || (long) top + height > imgH) {
            throw new IllegalArgumentException("crop " + width + "x" + height + " at " + left + "," + top
                    + " lies outside the " + imgW + "x" + imgH + " source");
        }
        return this;
    }
}
