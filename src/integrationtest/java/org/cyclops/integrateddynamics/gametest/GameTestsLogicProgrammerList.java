package org.cyclops.integrateddynamics.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypes;
import org.cyclops.integrateddynamics.core.ingredient.ItemMatchProperties;
import org.cyclops.integrateddynamics.core.logicprogrammer.ValueTypeRecipeLPElement;
import org.cyclops.integrateddynamics.inventory.container.ContainerLogicProgrammer;
import org.cyclops.integrateddynamics.network.packet.LogicProgrammerSetElementInventory;
import org.cyclops.integrateddynamics.network.packet.LogicProgrammerValueTypeRecipeSlotPropertiesChangedPacket;

/**
 * Game tests for recipe entries inside a list in the Logic Programmer.
 * @author rubensworks
 */
@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsLogicProgrammerList {

    public static final String TEMPLATE_EMPTY = "empty10";

    /**
     * Open a list of recipes in a Logic Programmer, as the client does when adding an entry, and put stone in its first input slot.
     */
    private static ValueTypeRecipeLPElement openListRecipeEntry(ServerPlayer player, ContainerLogicProgrammer container) {
        player.containerMenu = container;
        container.setActiveElement(ValueTypes.LIST.createLogicProgrammerElement(), 0, 0);
        new LogicProgrammerSetElementInventory(ValueTypes.OBJECT_RECIPE, 0, 0).actionServer(player.level(), player);
        container.getTemporaryInputSlots().setItem(0, new ItemStack(Items.STONE));
        return (ValueTypeRecipeLPElement) container.getTemporarySlotsElement();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testListRecipeEntrySlotClickAdjustsTagQuantity(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ContainerLogicProgrammer container = new ContainerLogicProgrammer(0, player.getInventory());
        ValueTypeRecipeLPElement recipe = openListRecipeEntry(player, container);

        container.clicked(ValueTypeRecipeLPElement.SLOT_OFFSET, 1, ClickType.PICKUP, player);

        helper.assertTrue(recipe.getInputStacks().get(0).getTagQuantity() == 2, "Clicking a list recipe slot did not reach the recipe entry");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testListRecipeEntrySlotPropertiesPacket(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ContainerLogicProgrammer container = new ContainerLogicProgrammer(0, player.getInventory());
        ValueTypeRecipeLPElement recipe = openListRecipeEntry(player, container);

        new LogicProgrammerValueTypeRecipeSlotPropertiesChangedPacket(0, true, "", 1, true).actionServer(player.level(), player);

        ItemMatchProperties props = recipe.getInputStacks().get(0);
        helper.assertTrue(props.isNbt(), "Strict NBT was not applied to the list recipe entry");
        helper.assertTrue(props.isReusable(), "Reusable was not applied to the list recipe entry");
        helper.succeed();
    }

}
