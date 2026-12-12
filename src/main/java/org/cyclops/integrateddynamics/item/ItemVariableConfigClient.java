package org.cyclops.integrateddynamics.item;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.resources.Identifier;
import org.cyclops.cyclopscore.config.extendedconfig.ItemClientConfig;
import org.cyclops.cyclopscore.config.extendedconfig.ItemConfigCommon;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.client.render.blockentity.SpecialModelRendererVariableOverlay;
import org.cyclops.integrateddynamics.core.client.model.ItemModelVariableOverlay;

/**
 * @author rubensworks
 */
public class ItemVariableConfigClient extends ItemClientConfig<IntegratedDynamics> {
    public ItemVariableConfigClient(ItemConfigCommon<IntegratedDynamics> itemConfig) {
        super(itemConfig);
        itemConfig.getMod().getConfigHandler().registerToRegistry(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, Identifier.fromNamespaceAndPath(Reference.MOD_ID, "variable_overlay_special"), () -> SpecialModelRendererVariableOverlay.Unbaked.MAP_CODEC);
        itemConfig.getMod().getConfigHandler().registerToRegistry(BuiltInClientRegistries.ITEM_MODEL_TYPE, Identifier.fromNamespaceAndPath(Reference.MOD_ID, "variable_overlays"), () -> ItemModelVariableOverlay.Unbaked.MAP_CODEC);
    }
}
