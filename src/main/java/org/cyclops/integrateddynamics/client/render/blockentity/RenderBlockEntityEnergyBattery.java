package org.cyclops.integrateddynamics.client.render.blockentity;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import org.cyclops.integrateddynamics.blockentity.BlockEntityEnergyBattery;
import org.cyclops.integrateddynamics.blockentity.BlockEntityEnergyBatteryConfigClient;
import org.jetbrains.annotations.Nullable;

/**
 * Renderer for rendering the energy overlay on the {@link org.cyclops.integrateddynamics.block.BlockEnergyBattery}.
 *
 * @author rubensworks
 *
 */
public class RenderBlockEntityEnergyBattery extends RenderBlockEntityFillLevelBase<BlockEntityEnergyBattery, RenderBlockEntityEnergyBattery.RenderState> {

    public RenderBlockEntityEnergyBattery(BlockEntityRendererProvider.Context context) {

    }

    @Override
    public boolean shouldRender(BlockEntityEnergyBattery blockEntity, Vec3 cameraPos) {
        return blockEntity.getBlockPos() == BlockPos.ZERO || super.shouldRender(blockEntity, cameraPos);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(BlockEntityEnergyBattery blockEntity, RenderState renderState, float partialTick, Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, renderState, partialTick, cameraPosition, breakProgress);
        renderState.creative = blockEntity.isCreative();
        renderState.gameTime = blockEntity.getLevel().getGameTime();
    }

    @Override
    protected float getFillFraction(BlockEntityEnergyBattery tile) {
        return tile.getEnergyStored() > 0 ? (float) tile.getEnergyStored() / tile.getMaxEnergyStored() : 0;
    }

    // The energy bar does not take up 100% of the height
    @Override
    protected float getFillHeightMin() {
        return 0.125F;
    }

    @Override
    protected float getFillHeightMax() {
        return 0.875F;
    }

    @Override
    protected TextureAtlasSprite getSprite(RenderState renderState, Direction side) {
        return BlockEntityEnergyBatteryConfigClient.ICON_OVERLAY;
    }

    @Override
    protected int getColor(RenderState renderState, Direction side) {
        if (renderState.creative) {
            float tickFactor = (((float) renderState.gameTime % 20) / 10);
            if (tickFactor > 1) {
                tickFactor = -tickFactor + 1;
            }
            return ARGB.colorFromFloat(1, 0.8F + 0.2F * tickFactor, 0.42F, 0.60F + 0.40F * tickFactor);
        }
        return COLOR_WHITE;
    }

    public static class RenderState extends RenderBlockEntityFillLevelBase.RenderState {
        public boolean creative;
        public long gameTime;
    }

}
