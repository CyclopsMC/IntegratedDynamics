package org.cyclops.integrateddynamics.client.render.blockentity;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.blockentity.BlockEntityEnergyBattery;

/**
 * Renderer for rendering the energy overlay on the {@link org.cyclops.integrateddynamics.block.BlockEnergyBattery}.
 *
 * @author rubensworks
 *
 */
public class RenderBlockEntityEnergyBattery extends RenderBlockEntityFillLevelBase<BlockEntityEnergyBattery> {

    public RenderBlockEntityEnergyBattery(BlockEntityRendererProvider.Context context) {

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
    protected TextureAtlasSprite getSprite(BlockEntityEnergyBattery tile, Direction side) {
        return RegistryEntries.BLOCK_ENERGY_BATTERY.get().iconOverlay;
    }

    @Override
    protected int getColor(BlockEntityEnergyBattery tile, Direction side) {
        if (tile.isCreative()) {
            float tickFactor = (((float) tile.getLevel().getGameTime() % 20) / 10);
            if (tickFactor > 1) {
                tickFactor = -tickFactor + 1;
            }
            return FastColor.ARGB32.colorFromFloat(1, 0.8F + 0.2F * tickFactor, 0.42F, 0.60F + 0.40F * tickFactor);
        }
        return COLOR_WHITE;
    }

}
