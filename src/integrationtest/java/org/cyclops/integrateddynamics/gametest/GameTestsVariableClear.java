package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.evaluate.variable.ValueDeseralizationContext;
import org.cyclops.integrateddynamics.core.evaluate.expression.tree.ExpressionParseException;
import org.cyclops.integrateddynamics.core.evaluate.expression.tree.ExpressionParser;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypeBoolean;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypes;
import org.cyclops.integrateddynamics.core.logicprogrammer.ExpressionEditor;
import org.cyclops.integrateddynamics.core.persist.world.LabelsWorldStorage;

import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.createVariableForValue;
import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.getVariableFacade;

/**
 * @author rubensworks
 */
@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsVariableClear {

    public static final String TEMPLATE_EMPTY = "empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(1, 1, 1);

    @GameTest(template = TEMPLATE_EMPTY)
    public void testClearVariableRemovesLabel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LabelsWorldStorage labels = LabelsWorldStorage.getInstance(IntegratedDynamics._instance);

        ItemStack card = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true));
        int id = getVariableFacade(level, card).getId();
        String label = uniqueLabel("ClearRemovesLabel", id);
        labels.put(id, label);

        ItemStack cleared = craftClear(helper, card, ClickType.PICKUP);

        helper.assertTrue(!getVariableFacade(level, cleared).isValid(), "The card was not cleared");
        helper.assertTrue(labels.getLabel(id) == null, "The label of the cleared card was not removed");
        helper.assertTrue(labels.getVariableIds(label).isEmpty(), "The label still refers to a variable");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testClearVariableRemovesLabelQuickMove(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LabelsWorldStorage labels = LabelsWorldStorage.getInstance(IntegratedDynamics._instance);

        ItemStack card = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true));
        int id = getVariableFacade(level, card).getId();
        labels.put(id, uniqueLabel("ClearRemovesLabelQuickMove", id));

        craftClear(helper, card, ClickType.QUICK_MOVE);

        helper.assertTrue(labels.getLabel(id) == null, "The label of the cleared card was not removed");

        helper.succeed();
    }

    /**
     * A new card may reuse the label of a cleared card, without the label becoming ambiguous. (#1872)
     */
    @GameTest(template = TEMPLATE_EMPTY)
    public void testClearVariableAllowsReusingLabel(GameTestHelper helper) throws ExpressionParseException {
        ServerLevel level = helper.getLevel();
        LabelsWorldStorage labels = LabelsWorldStorage.getInstance(IntegratedDynamics._instance);

        ItemStack oldCard = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true));
        int oldId = getVariableFacade(level, oldCard).getId();
        String label = uniqueLabel("ReusedLabel", oldId);
        labels.put(oldId, label);
        craftClear(helper, oldCard, ClickType.PICKUP);

        ItemStack newCard = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(false));
        int newId = getVariableFacade(level, newCard).getId();
        labels.put(newId, label);

        ExpressionParser.Context context = ExpressionEditor.getParserContext(ValueDeseralizationContext.of(level),
                id -> ValueTypes.BOOLEAN, labels::getVariableIds);
        helper.assertTrue(ExpressionParser.parse("#" + label, context).equals(ExpressionParser.parse("#" + newId, context)),
                "The label does not refer to the new card");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testClearVariableKeepsOtherLabels(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LabelsWorldStorage labels = LabelsWorldStorage.getInstance(IntegratedDynamics._instance);

        ItemStack card = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true));
        int id = getVariableFacade(level, card).getId();
        String label = uniqueLabel("ClearKeepsOtherLabels", id);
        labels.put(id, label);
        ItemStack otherCard = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true));
        int otherId = getVariableFacade(level, otherCard).getId();
        labels.put(otherId, label);

        craftClear(helper, card, ClickType.PICKUP);

        helper.assertTrue(label.equals(labels.getLabel(otherId)), "The label of another card was removed");

        helper.succeed();
    }

    /**
     * The cards that remain in a stack refer to the same variable, so they must keep its label.
     */
    @GameTest(template = TEMPLATE_EMPTY)
    public void testClearVariableInStackKeepsLabel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LabelsWorldStorage labels = LabelsWorldStorage.getInstance(IntegratedDynamics._instance);

        ItemStack card = createVariableForValue(level, ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true));
        int id = getVariableFacade(level, card).getId();
        String label = uniqueLabel("ClearInStackKeepsLabel", id);
        labels.put(id, label);

        craftClear(helper, card.copyWithCount(2), ClickType.PICKUP);

        helper.assertTrue(label.equals(labels.getLabel(id)), "The label of the remaining card was removed");

        helper.succeed();
    }

    /**
     * Labels are stored in the world, which is kept between test runs, so labels must differ between runs.
     * @param prefix A label prefix.
     * @param variableId A variable id, which is unique across runs.
     * @return A label that is unique across runs.
     */
    protected String uniqueLabel(String prefix, int variableId) {
        return prefix + variableId;
    }

    /**
     * Clear the given variable card, as a player would in a crafting table.
     * @param helper The game test helper.
     * @param card A variable card.
     * @param clickType How the player takes the result out of the result slot.
     * @return The cleared card.
     */
    protected ItemStack craftClear(GameTestHelper helper, ItemStack card, ClickType clickType) {
        helper.setBlock(POS, Blocks.CRAFTING_TABLE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            CraftingMenu menu = new CraftingMenu(1, player.getInventory(),
                    ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(POS)));

            int count = card.getCount();
            menu.getSlot(1).set(card);
            helper.assertTrue(menu.getSlot(0).getItem().is(RegistryEntries.ITEM_VARIABLE.get()), "No crafting result was produced");

            menu.clicked(0, 0, clickType, player);

            helper.assertValueEqual(menu.getSlot(1).getItem().getCount(), clickType == ClickType.QUICK_MOVE ? 0 : count - 1,
                    "Number of cards left in the crafting grid");
            if (clickType == ClickType.QUICK_MOVE) {
                for (int i = 10; i < menu.slots.size(); i++) {
                    if (menu.getSlot(i).getItem().is(RegistryEntries.ITEM_VARIABLE.get())) {
                        return menu.getSlot(i).getItem();
                    }
                }
                throw new IllegalStateException("The cleared card was not moved into the inventory");
            }
            return menu.getCarried();
        } finally {
            player.getServer().getPlayerList().remove(player);
        }
    }
}
