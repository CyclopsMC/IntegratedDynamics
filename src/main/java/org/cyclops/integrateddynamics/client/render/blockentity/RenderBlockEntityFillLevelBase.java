package org.cyclops.integrateddynamics.client.render.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4f;

/**
 * Base renderer for blocks that show how full they are through a fill level on their faces,
 * such as the {@link org.cyclops.integrateddynamics.block.BlockEnergyBattery}.
 *
 * By default, a single band is rendered on each horizontal face,
 * from the bottom of the block up to the height that corresponds to the fill fraction.
 * Subclasses that need multiple bands per face can override {@link #render}
 * and call {@link #renderBand} for each band.
 *
 * @param <T> The block entity type.
 * @author rubensworks
 */
public abstract class RenderBlockEntityFillLevelBase<T extends BlockEntity> implements BlockEntityRenderer<T> {

    public static final int COLOR_WHITE = 0xFFFFFFFF;

    private static final float OFFSET = 0.001F;
    private static final float MIN = 0F - OFFSET;
    private static final float MAX = 1F + OFFSET;
    // The four corners of each face, where a y of 0 is the bottom of a band and 1 is the top
    private static final float[][][] COORDINATES = {
            { // DOWN
                    {MIN, 0, MIN},
                    {MIN, 0, MAX},
                    {MAX, 0, MAX},
                    {MAX, 0, MIN}
            },
            { // UP
                    {MIN, 1, MIN},
                    {MIN, 1, MAX},
                    {MAX, 1, MAX},
                    {MAX, 1, MIN}
            },
            { // NORTH
                    {MIN, 0, MIN},
                    {MIN, 1, MIN},
                    {MAX, 1, MIN},
                    {MAX, 0, MIN}
            },
            { // SOUTH
                    {MAX, 0, MAX},
                    {MAX, 1, MAX},
                    {MIN, 1, MAX},
                    {MIN, 0, MAX}
            },
            { // WEST
                    {MIN, 0, MAX},
                    {MIN, 1, MAX},
                    {MIN, 1, MIN},
                    {MIN, 0, MIN}
            },
            { // EAST
                    {MAX, 0, MIN},
                    {MAX, 1, MIN},
                    {MAX, 1, MAX},
                    {MAX, 0, MAX}
            }
    };

    /**
     * @param blockEntity The block entity.
     * @return How full the block is, where 0 is empty and 1 is full. Nothing is rendered when this is not positive.
     */
    protected abstract float getFillFraction(T blockEntity);

    /**
     * @param blockEntity The block entity.
     * @param side The face that is being rendered.
     * @return The sprite of the fill level on the given face.
     */
    protected abstract TextureAtlasSprite getSprite(T blockEntity, Direction side);

    /**
     * @param blockEntity The block entity.
     * @param side The face that is being rendered.
     * @return The ARGB color with which the sprite is tinted.
     */
    protected int getColor(T blockEntity, Direction side) {
        return COLOR_WHITE;
    }

    /**
     * @return The height of a fill level of zero, as a fraction of the block height.
     */
    protected float getFillHeightMin() {
        return 0F;
    }

    /**
     * @return The height of a fill level of one, as a fraction of the block height.
     */
    protected float getFillHeightMax() {
        return 1F;
    }

    /**
     * @param blockEntity The block entity.
     * @return The faces on which the fill level is rendered.
     */
    protected Iterable<Direction> getSides(T blockEntity) {
        return Direction.Plane.HORIZONTAL;
    }

    /**
     * @param blockEntity The block entity.
     * @param side The face that is being rendered.
     * @return The packed light value for the given face.
     */
    protected int getLight(T blockEntity, Direction side) {
        return LevelRenderer.getLightColor(blockEntity.getLevel(), blockEntity.getBlockPos().relative(side));
    }

    /**
     * @param blockEntity The block entity.
     * @return The height of the fill level, as a fraction of the block height.
     */
    protected float getFillHeight(T blockEntity) {
        float fill = Math.min(1F, getFillFraction(blockEntity));
        return getFillHeightMin() + fill * (getFillHeightMax() - getFillHeightMin());
    }

    @Override
    public void render(T blockEntity, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
                       int combinedLight, int combinedOverlay) {
        if (getFillFraction(blockEntity) > 0) {
            float height = getFillHeight(blockEntity);
            for (Direction side : getSides(blockEntity)) {
                renderBand(poseStack, buffer, side, 0F, height, getSprite(blockEntity, side),
                        getColor(blockEntity, side), getLight(blockEntity, side));
            }
        }
    }

    /**
     * Render a band on a face of the block, from one height to another.
     *
     * On side faces, the band shows the part of the sprite at the same heights,
     * so that stacked bands combine into one sprite.
     * On the top and bottom faces, the full sprite is shown at the top and bottom height respectively.
     *
     * @param poseStack The pose stack.
     * @param buffer The buffer source.
     * @param side The face to render on.
     * @param minY The bottom of the band, as a fraction of the block height.
     * @param maxY The top of the band, as a fraction of the block height.
     * @param sprite The sprite to render.
     * @param color The ARGB color with which the sprite is tinted.
     * @param light The packed light value.
     */
    public static void renderBand(PoseStack poseStack, MultiBufferSource buffer, Direction side, float minY, float maxY,
                                  TextureAtlasSprite sprite, int color, int light) {
        float[][] c = COORDINATES[side.ordinal()];
        boolean horizontal = side.getAxis().isHorizontal();
        float vBottom = horizontal ? getV(sprite, minY) : sprite.getV1();
        float vTop = horizontal ? getV(sprite, maxY) : sprite.getV0();

        VertexConsumer vb = buffer.getBuffer(RenderType.text(sprite.atlasLocation()));
        Matrix4f matrix = poseStack.last().pose();
        vb.addVertex(matrix, c[0][0], c[0][1] == 0 ? minY : maxY, c[0][2]).setColor(color).setUv(sprite.getU0(), vBottom).setLight(light);
        vb.addVertex(matrix, c[1][0], c[1][1] == 0 ? minY : maxY, c[1][2]).setColor(color).setUv(sprite.getU0(), vTop).setLight(light);
        vb.addVertex(matrix, c[2][0], c[2][1] == 0 ? minY : maxY, c[2][2]).setColor(color).setUv(sprite.getU1(), vTop).setLight(light);
        vb.addVertex(matrix, c[3][0], c[3][1] == 0 ? minY : maxY, c[3][2]).setColor(color).setUv(sprite.getU1(), vBottom).setLight(light);
    }

    /**
     * @param sprite A sprite.
     * @param y A height, as a fraction of the block height.
     * @return The V coordinate in the sprite at the given height, where the bottom of the sprite is at height zero.
     */
    public static float getV(TextureAtlasSprite sprite, float y) {
        return (sprite.getV0() - sprite.getV1()) * y + sprite.getV1();
    }

}
