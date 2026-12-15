package io.github.zchrysaylor.opentui4j.nativeapi;

/**
 * Resource limits for a {@link Context}. Native code has no defaults; both limits must be positive.
 *
 * @param objectCapacity the initial number of native object slots, shared by Sessions, nodes, buffers, and leases
 * @param renderCellsMax the largest renderer or buffer, in terminal cells
 */
public record ContextOptions(int objectCapacity, int renderCellsMax) {
    public static final ContextOptions DEFAULT = new ContextOptions(16_384, 512 * 512);

    public ContextOptions {
        if (objectCapacity <= 0 || renderCellsMax <= 0) {
            throw new IllegalArgumentException("context limits must be positive");
        }
    }
}
