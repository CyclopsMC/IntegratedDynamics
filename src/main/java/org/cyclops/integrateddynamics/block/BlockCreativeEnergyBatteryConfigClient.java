package org.cyclops.integrateddynamics.block;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import org.cyclops.cyclopscore.config.extendedconfig.BlockClientConfig;
import org.cyclops.cyclopscore.config.extendedconfig.BlockConfigCommon;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.client.render.blockentity.ItemStackBlockEntityEnergyBatteryRender;

/**
 * @author rubensworks
 */
public class BlockCreativeEnergyBatteryConfigClient extends BlockClientConfig<IntegratedDynamics> {
    public BlockCreativeEnergyBatteryConfigClient(BlockConfigCommon<IntegratedDynamics> blockConfig) {
        super(blockConfig);
        blockConfig.getMod().getConfigHandler().registerToRegistry(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, blockConfig.getResourceKey().identifier(), () -> ItemStackBlockEntityEnergyBatteryRender.Unbaked.MAP_CODEC);
    }
}
