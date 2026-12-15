package nl.juiced.guhs.feature.guhscape.wereldbeeld.client;

/**
 * Daken verbergen: the setting a chunk section's block snapshot ({@code RenderSectionRegion}) is meshed with. The compile mixin
 * sets it before meshing; the region's own mixin then answers hidden blocks as air ({@link GsDaken}).
 */
public interface GsDakenRegio {
    void guhs$zetSig(int sig);
}
