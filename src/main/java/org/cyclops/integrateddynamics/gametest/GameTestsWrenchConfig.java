package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.cyclopscore.inventory.SimpleInventory;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.evaluate.variable.ValueDeseralizationContext;
import org.cyclops.integrateddynamics.api.network.INetwork;
import org.cyclops.integrateddynamics.api.part.IPartState;
import org.cyclops.integrateddynamics.api.part.IPartType;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PartTarget;
import org.cyclops.integrateddynamics.api.part.aspect.IAspect;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;
import org.cyclops.integrateddynamics.core.helper.PartConfigHelpers;
import org.cyclops.integrateddynamics.core.helper.PartHelpers;
import org.cyclops.integrateddynamics.core.part.PartConfigApplyResult;
import org.cyclops.integrateddynamics.core.part.PartConfigEntry;
import org.cyclops.integrateddynamics.core.part.PartConfigSection;
import org.cyclops.integrateddynamics.core.part.PartConfigSnapshot;
import org.cyclops.integrateddynamics.core.part.PartStateActiveVariableBase;
import org.cyclops.integrateddynamics.core.part.PartStateAspectVariablesHandler;
import org.cyclops.integrateddynamics.core.part.PartStateOffsetHandler;
import org.cyclops.integrateddynamics.core.part.PartTypes;
import org.cyclops.integrateddynamics.core.part.panel.PartTypePanelVariableDriven;
import org.cyclops.integrateddynamics.item.ItemEnhancement;
import org.cyclops.integrateddynamics.item.ItemWrench;
import org.cyclops.integrateddynamics.part.aspect.Aspects;
import org.cyclops.integrateddynamics.part.aspect.write.AspectWriteBuilders;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypeBoolean;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypeInteger;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypes;

import javax.annotation.Nullable;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.createVariableForValue;
import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.getEffectiveAspectProperty;
import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.placeVariableInWriter;
import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.setAspectProperty;
import static org.cyclops.integrateddynamics.gametest.GameTestHelpersIntegratedDynamics.setAspectPropertyVariable;

/**
 * Tests for copying and pasting part configurations with the Wrench.
 * @author rubensworks
 */
public class GameTestsWrenchConfig {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";
    public static final BlockPos POS_SOURCE = BlockPos.ZERO.offset(2, 0, 2);
    public static final BlockPos POS_TARGET = BlockPos.ZERO.offset(2, 0, 4);
    public static final String EXTRA_KEY = "testExtraValue";
    public static final String EXTRA_APPLIED = "test extra";

    protected static PartPos placePart(GameTestHelper helper, BlockPos pos, IPartType<?, ?> partType) {
        helper.setBlock(pos, RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(pos), Direction.WEST, partType,
                new ItemStack(partType.getItem()));
        return PartPos.of(helper.getLevel(), helper.absolutePos(pos), Direction.WEST);
    }

    protected static ItemWrench wrenchItem() {
        return (ItemWrench) RegistryEntries.ITEM_WRENCH.value();
    }

    protected static ItemStack createWrench(ItemWrench.Mode mode) {
        ItemStack wrench = new ItemStack(wrenchItem());
        wrenchItem().setMode(wrench, mode);
        return wrench;
    }

    /**
     * Click on the given part with the given item, in the same way as a player would.
     */
    protected static void clickPart(GameTestHelper helper, Player player, ItemStack itemStack, PartPos partPos,
                                    boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        GameTestsOffsets.facePlayerToPart(player, partPos);
        BlockPos blockPos = partPos.getPos().getBlockPos();
        helper.getLevel().getBlockState(blockPos).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(blockPos), partPos.getSide(), blockPos, false));
    }

    protected static IPartType<?, ?> partType(PartPos partPos) {
        return PartHelpers.getPart(partPos).getPart();
    }

    protected static IPartState<?> partState(PartPos partPos) {
        return PartHelpers.getPart(partPos).getState();
    }

    /**
     * Give the given part a non-default configuration, so that copying it is observable.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected static void configurePart(GameTestHelper helper, PartPos partPos, Vec3i offset) {
        IPartType partType = partType(partPos);
        IPartState state = partState(partPos);
        partType.setUpdateInterval(state, 40);
        state.setPriority(3);
        state.setChannel(2);
        partType.setTargetSideOverride(state, Direction.SOUTH);
        if (offset.compareTo(Vec3i.ZERO) != 0) {
            GameTestsOffsets.increaseMaxOffset(helper, partPos, 4);
            partType.setTargetOffset(state, partPos, offset);
        }
        setAspectProperty(partPos, Aspects.Write.Redstone.BOOLEAN,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER, ValueTypeBoolean.ValueBoolean.of(true));
    }

    protected static PartConfigApplyResult applyConfig(GameTestHelper helper, PartPos partPos,
                                                       PartConfigSnapshot snapshot, Player player) {
        return applyConfigSections(helper, partPos, snapshot, player, PartConfigSection.ALL);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    protected static PartConfigApplyResult applyConfigSections(GameTestHelper helper, PartPos partPos,
                                                               PartConfigSnapshot snapshot, Player player,
                                                               Set<PartConfigSection> sections) {
        IPartType partType = partType(partPos);
        IPartState state = partState(partPos);
        INetwork network = NetworkHelpers.getNetwork(partPos).orElse(null);
        PartTarget target = partType.getTarget(partPos, state);
        return partType.applyConfig(ValueDeseralizationContext.of(helper.getLevel()), network,
                NetworkHelpers.getPartNetwork(network).orElse(null), target, state, snapshot,
                sections, player);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    protected static PartConfigSnapshot snapshotConfig(GameTestHelper helper, PartPos partPos) {
        IPartType partType = partType(partPos);
        return partType.snapshotConfig(ValueDeseralizationContext.of(helper.getLevel()),
                partState(partPos), PartConfigSection.ALL);
    }

    @Nullable
    protected static ItemStack getActiveVariable(PartPos partPos) {
        SimpleInventory inventory = ((PartStateActiveVariableBase<?>) partState(partPos)).getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) {
                return inventory.getItem(slot);
            }
        }
        return null;
    }

    protected static int getVariableId(GameTestHelper helper, ItemStack itemStack) {
        return RegistryEntries.ITEM_VARIABLE.get()
                .getVariableFacade(ValueDeseralizationContext.of(helper.getLevel()), itemStack).getId();
    }

    protected static int countBlankVariables(Player player) {
        return PartConfigHelpers.countBlankVariables(player);
    }

    protected static ItemStack getAspectVariable(PartPos partPos, IAspect<?, ?> aspect, int slot) {
        return PartStateAspectVariablesHandler.getVariablesInventory(partState(partPos), aspect).getItem(slot);
    }

    protected static void setOffsetVariable(PartPos partPos, int slot, ItemStack variable) {
        SimpleInventory inventory = new SimpleInventory(3, 1);
        partState(partPos).loadInventoryNamed(PartStateOffsetHandler.INVENTORY_NAME, inventory);
        inventory.setItem(slot, variable);
        partState(partPos).saveInventoryNamed(PartStateOffsetHandler.INVENTORY_NAME, inventory);
    }

    protected static ItemStack getOffsetVariable(PartPos partPos, int slot) {
        SimpleInventory inventory = new SimpleInventory(3, 1);
        partState(partPos).loadInventoryNamed(PartStateOffsetHandler.INVENTORY_NAME, inventory);
        return inventory.getItem(slot);
    }

    protected static void giveBlankVariables(Player player, int count) {
        player.getInventory().add(new ItemStack(RegistryEntries.ITEM_VARIABLE.value(), count));
    }

    protected static void giveOffsetEnhancements(Player player, int count, int value) {
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_ENHANCEMENT_OFFSET.value(), count);
        RegistryEntries.ITEM_ENHANCEMENT_OFFSET.value().setEnhancementValue(itemStack, value);
        player.getInventory().add(itemStack);
    }

    protected static int countOffsetEnhancements(Player player) {
        return PartConfigHelpers.countOffsetEnhancements(player);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigCopyPasteSamePartType(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, new Vec3i(1, 0, 0));
        GameTestsOffsets.increaseMaxOffset(helper, target, 4);
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        // The wrench occupies the selected hotbar slot, so it must be given before the blank variable cards
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 1);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            IPartType partType = partType(target);
            IPartState state = partState(target);
            helper.assertValueEqual(partType.getUpdateInterval(state), 40, Component.literal("Update interval was not pasted"));
            helper.assertValueEqual(partType.getPriority(state), 3, Component.literal("Priority was not pasted"));
            helper.assertValueEqual(partType.getChannel(state), 2, Component.literal("Channel was not pasted"));
            helper.assertValueEqual(partType.getTargetSideOverride(state), Direction.SOUTH, Component.literal("Target side was not pasted"));
            helper.assertValueEqual(partType.getTargetOffset(state), new Vec3i(1, 0, 0), Component.literal("Target offset was not pasted"));
            helper.assertValueEqual(
                    getEffectiveAspectProperty(target, Aspects.Write.Redstone.BOOLEAN,
                            AspectWriteBuilders.Redstone.PROP_STRONG_POWER),
                    ValueTypeBoolean.ValueBoolean.of(true), Component.literal("Aspect property was not pasted"));
            helper.assertTrue(getActiveVariable(target) != null, Component.literal("Variable card was not pasted"));
            helper.assertValueEqual(countBlankVariables(player), 0, Component.literal("Blank variable card was not consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteOtherPartType(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_READER);
        configurePart(helper, source, Vec3i.ZERO);

        int updateInterval = ((IPartType) partType(target)).getUpdateInterval(partState(target));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            IPartType partType = partType(target);
            IPartState state = partState(target);
            helper.assertValueEqual(partType.getUpdateInterval(state), updateInterval, Component.literal("Update interval was pasted"));
            helper.assertValueEqual(partType.getPriority(state), 0, Component.literal("Priority was pasted"));
            helper.assertValueEqual(partType.getChannel(state), 0, Component.literal("Channel was pasted"));
            helper.assertTrue(partType.getTargetSideOverride(state) == null, Component.literal("Target side was pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteCardsGetNewIdAndEjectExisting(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        ItemStack sourceVariable = createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN,
                ValueTypeBoolean.ValueBoolean.of(true));
        ItemStack targetVariable = createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN,
                ValueTypeBoolean.ValueBoolean.of(false));
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN, sourceVariable);
        placeVariableInWriter(helper, helper.getLevel(), target, Aspects.Write.Redstone.BOOLEAN, targetVariable);
        int sourceId = getVariableId(helper, sourceVariable);
        int ejectedId = getVariableId(helper, targetVariable);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        // The wrench occupies the selected hotbar slot, so it must be given before the blank variable cards
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 3);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            ItemStack pasted = getActiveVariable(target);
            helper.assertTrue(pasted != null, Component.literal("Variable card was not pasted"));
            helper.assertTrue(getVariableId(helper, pasted) != sourceId,
                    Component.literal("Pasted variable card has the same id as the copied one"));
            helper.assertValueEqual(countBlankVariables(player), 2, Component.literal("Wrong number of blank variable cards consumed"));
            helper.assertTrue(hasVariableWithId(helper, player, ejectedId),
                    Component.literal("The variable card that was in the target part was not given back to the player"));
        });
    }

    /**
     * A Wrench rotates panels, but not while it is in a configuration mode.
     */
    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteOntoPanel(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.DISPLAY_PANEL);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.DISPLAY_PANEL);
        ((PartStateActiveVariableBase<?>) partState(source)).getInventory().setItem(0,
                createVariableForValue(helper.getLevel(), ValueTypes.INTEGER, ValueTypeInteger.ValueInteger.of(5)));
        Direction rotation = ((PartTypePanelVariableDriven.State<?, ?>) partState(target)).getFacingRotation();

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        // The wrench occupies the selected hotbar slot, so it must be given before the blank variable cards
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 1);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            helper.assertTrue(getActiveVariable(target) != null, "Variable card was not pasted onto the panel");
            helper.assertValueEqual(((PartTypePanelVariableDriven.State<?, ?>) partState(target)).getFacingRotation(),
                    rotation, "The panel was rotated");
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigKeepsVariablesThatAreAlreadyThere(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        // The same variable, only with another id, as every card has one of its own
        ItemStack sourceVariable = createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN,
                ValueTypeBoolean.ValueBoolean.of(true));
        ItemStack targetVariable = createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN,
                ValueTypeBoolean.ValueBoolean.of(true));
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN, sourceVariable);
        placeVariableInWriter(helper, helper.getLevel(), target, Aspects.Write.Redstone.BOOLEAN, targetVariable);
        int targetId = getVariableId(helper, targetVariable);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        giveBlankVariables(player, 1);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            ItemStack pasted = getActiveVariable(target);
            helper.assertTrue(pasted != null && getVariableId(helper, pasted) == targetId,
                    Component.literal("The variable card that was already there was replaced by the same one"));
            helper.assertValueEqual(countBlankVariables(player), 1,
                    Component.literal("A blank variable card was consumed for a variable that was already there"));
            helper.assertValueEqual(result.getCardsPasted(), 0, Component.literal("A variable card was reported as pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteAspectVariableGetsNewIdAndEjectsExisting(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        ItemStack sourceVariable = createVariableForValue(helper.getLevel(), ValueTypes.INTEGER,
                ValueTypeInteger.ValueInteger.of(5));
        ItemStack targetVariable = createVariableForValue(helper.getLevel(), ValueTypes.INTEGER,
                ValueTypeInteger.ValueInteger.of(9));
        setAspectPropertyVariable(source, Aspects.Write.Redstone.BOOLEAN_PULSE,
                AspectWriteBuilders.Redstone.PROP_PULSE_LENGTH, sourceVariable);
        setAspectPropertyVariable(target, Aspects.Write.Redstone.BOOLEAN_PULSE,
                AspectWriteBuilders.Redstone.PROP_PULSE_LENGTH, targetVariable);
        // Only the settings of the aspect that a writer is writing are copied
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN_PULSE,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));
        int slot = PartStateAspectVariablesHandler.getPropertyTypes(Aspects.Write.Redstone.BOOLEAN_PULSE)
                .indexOf(AspectWriteBuilders.Redstone.PROP_PULSE_LENGTH);
        int sourceId = getVariableId(helper, sourceVariable);
        int ejectedId = getVariableId(helper, targetVariable);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_ASPECT);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 3);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            ItemStack pasted = getAspectVariable(target, Aspects.Write.Redstone.BOOLEAN_PULSE, slot);
            helper.assertTrue(!pasted.isEmpty(), Component.literal("The aspect setting variable was not pasted"));
            helper.assertTrue(getVariableId(helper, pasted) != sourceId,
                    Component.literal("The pasted aspect setting variable has the same id as the copied one"));
            // One for the setting variable, and one for the variable that makes its aspect the active one
            helper.assertValueEqual(countBlankVariables(player), 1, Component.literal("Wrong number of blank variable cards consumed"));
            helper.assertTrue(hasVariableWithId(helper, player, ejectedId),
                    Component.literal("The aspect setting variable that was in the target part was not given back to the player"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteOffsetVariableGetsNewIdAndEjectsExisting(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        ItemStack sourceVariable = createVariableForValue(helper.getLevel(), ValueTypes.INTEGER,
                ValueTypeInteger.ValueInteger.of(2));
        ItemStack targetVariable = createVariableForValue(helper.getLevel(), ValueTypes.INTEGER,
                ValueTypeInteger.ValueInteger.of(3));
        setOffsetVariable(source, 1, sourceVariable);
        setOffsetVariable(target, 1, targetVariable);
        int sourceId = getVariableId(helper, sourceVariable);
        int ejectedId = getVariableId(helper, targetVariable);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_SETTINGS);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 3);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            ItemStack pasted = getOffsetVariable(target, 1);
            helper.assertTrue(!pasted.isEmpty(), Component.literal("The offset variable was not pasted"));
            helper.assertTrue(getVariableId(helper, pasted) != sourceId,
                    Component.literal("The pasted offset variable has the same id as the copied one"));
            helper.assertValueEqual(countBlankVariables(player), 2, Component.literal("Wrong number of blank variable cards consumed"));
            helper.assertTrue(hasVariableWithId(helper, player, ejectedId),
                    Component.literal("The offset variable that was in the target part was not given back to the player"));
        });
    }

    protected static boolean hasVariableWithId(GameTestHelper helper, Player player, int id) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack itemStack = player.getInventory().getItem(slot);
            if (itemStack.is(RegistryEntries.ITEM_VARIABLE.value())
                    && itemStack.has(RegistryEntries.DATACOMPONENT_VARIABLE_FACADE.get())
                    && getVariableId(helper, itemStack) == id) {
                return true;
            }
        }
        return false;
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteWithoutBlanks(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        ItemStack sourceVariable = createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN,
                ValueTypeBoolean.ValueBoolean.of(true));
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN, sourceVariable);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getMissingBlanks(), 1, Component.literal("Wrong number of missing blank variable cards"));
            helper.assertValueEqual(result.getCardsPasted(), 0, Component.literal("Variable cards were pasted"));
            helper.assertTrue(getActiveVariable(target) == null, Component.literal("The target part received a variable card"));
            helper.assertTrue(result.isPartSettingsApplied(), Component.literal("The part settings were not applied"));
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)), 40,
                    Component.literal("Update interval was not pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteCreativeWithoutBlanks(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.CREATIVE);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getCardsPasted(), 1, Component.literal("The variable card was not pasted"));
            helper.assertValueEqual(result.getMissingBlanks(), 0, Component.literal("Blank variable cards were reported as missing"));
            helper.assertValueEqual(countBlankVariables(player), 0, Component.literal("Blank variable cards were consumed"));
            helper.assertTrue(getActiveVariable(target) != null, Component.literal("The target part did not receive a variable card"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteOffsetOutOfRange(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        // The target part has no offset enhancements, so the copied offset can not be applied
        configurePart(helper, source, new Vec3i(3, 0, 0));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertTrue(result.isOffsetFailed(), Component.literal("The offset failure was not reported"));
            helper.assertValueEqual(((IPartType) partType(target)).getTargetOffset(partState(target)), Vec3i.ZERO,
                    Component.literal("The offset was changed"));
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)), 40,
                    Component.literal("Update interval was not pasted"));
            helper.assertValueEqual(((IPartType) partType(target)).getTargetSideOverride(partState(target)),
                    Direction.SOUTH, Component.literal("Target side was not pasted"));
        });
    }

    /**
     * A part type that behaves like the given one, but that stores and reads back an extra value,
     * the way an addon would override these methods on its own part types.
     *
     * @param delegate The part type to behave like.
     * @param key The key to store the extra value under.
     * @param value The extra value to store when copying.
     * @param applied Where the extra value that is read back when pasting is put.
     * @return The part type.
     */
    protected static IPartType<?, ?> withExtraConfig(IPartType<?, ?> delegate, String key, int value,
                                                     AtomicInteger applied) {
        return (IPartType<?, ?>) Proxy.newProxyInstance(GameTestsWrenchConfig.class.getClassLoader(),
                new Class[]{IPartType.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "snapshotConfigExtra" -> {
                        CompoundTag tag = new CompoundTag();
                        // Only one of the sections, to show that they are stored apart
                        if (args[2] == PartConfigSection.PART_SETTINGS) {
                            tag.putInt(key, value);
                        }
                        yield tag;
                    }
                    case "applyConfigExtra" -> {
                        PartConfigSnapshot snapshot = (PartConfigSnapshot) args[4];
                        applied.set(snapshot.getExtraData((PartConfigSection) args[3]).getIntOr(key, 0));
                        ((PartConfigApplyResult) args[6]).addApplied(Component.literal(EXTRA_APPLIED));
                        yield null;
                    }
                    // Routed through the proxy, so that the hooks above are the ones that the helpers reach
                    case "snapshotConfig" -> PartConfigHelpers.snapshot(
                            (ValueDeseralizationContext) args[0], (IPartType<?, ?>) proxy,
                            (IPartState<?>) args[1], (Set<PartConfigSection>) args[2]);
                    case "applyConfig" -> PartConfigHelpers.apply(
                            (ValueDeseralizationContext) args[0], (INetwork) args[1], (PartTarget) args[3],
                            (IPartType<?, ?>) proxy, (IPartState<?>) args[4], (PartConfigSnapshot) args[5],
                            (Set<PartConfigSection>) args[6], (Player) args[7]);
                    default -> method.invoke(delegate, args);
                });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteMaxOffsetConsumesEnhancements(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        // This gives the source part a maximum offset of 4, and an offset within it
        configurePart(helper, source, new Vec3i(3, 0, 0));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        giveOffsetEnhancements(player, 1, 4);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getAppliedMaxOffset(), 4, Component.literal("The maximum offset was not raised"));
            helper.assertValueEqual(result.getMissingMaxOffset(), 0, Component.literal("Offset enhancements were reported as missing"));
            helper.assertValueEqual(partState(target).getMaxOffset(), 4,
                    Component.literal("The target part did not receive the maximum offset"));
            helper.assertValueEqual(countOffsetEnhancements(player), 0, Component.literal("The offset enhancement was not consumed"));
            helper.assertTrue(!result.isOffsetFailed(), Component.literal("The offset could not be applied"));
            helper.assertValueEqual(((IPartType) partType(target)).getTargetOffset(partState(target)),
                    new Vec3i(3, 0, 0), Component.literal("The offset was not pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteMaxOffsetWithoutEnhancements(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, new Vec3i(3, 0, 0));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        giveOffsetEnhancements(player, 1, 1);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getMissingMaxOffset(), 3, Component.literal("The missing offset value was not reported"));
            helper.assertValueEqual(result.getAppliedMaxOffset(), 0, Component.literal("The maximum offset was raised anyway"));
            helper.assertValueEqual(partState(target).getMaxOffset(), 0, Component.literal("The target part received a maximum offset"));
            helper.assertValueEqual(countOffsetEnhancements(player), 1, Component.literal("The offset enhancement was consumed anyway"));
            helper.assertTrue(result.isOffsetFailed(), Component.literal("The offset failure was not reported"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteMaxOffsetCreativeWithoutEnhancements(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, new Vec3i(3, 0, 0));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.CREATIVE);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getAppliedMaxOffset(), 4, Component.literal("The maximum offset was not raised"));
            helper.assertValueEqual(partState(target).getMaxOffset(), 4,
                    Component.literal("The target part did not receive the maximum offset"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteMaxOffsetKeepsHigherOne(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, new Vec3i(3, 0, 0));
        GameTestsOffsets.increaseMaxOffset(helper, target, 8);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        giveOffsetEnhancements(player, 1, 4);
        PartConfigApplyResult result = applyConfig(helper, target, snapshotConfig(helper, source), player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getAppliedMaxOffset(), 0, Component.literal("The maximum offset was raised"));
            helper.assertValueEqual(partState(target).getMaxOffset(), 8, Component.literal("The maximum offset was lowered"));
            helper.assertValueEqual(countOffsetEnhancements(player), 4, Component.literal("An offset enhancement was consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigAspectModeSkipsMaxOffset(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, new Vec3i(3, 0, 0));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        giveOffsetEnhancements(player, 1, 4);
        PartConfigSnapshot snapshot = snapshotConfig(helper, source);
        PartConfigApplyResult result = applyConfigSections(helper, target, snapshot, player,
                ItemWrench.Mode.CONFIG_ASPECT.getConfigSections());

        helper.succeedWhen(() -> {
            helper.assertValueEqual(result.getAppliedMaxOffset(), 0, Component.literal("The maximum offset was raised"));
            helper.assertValueEqual(partState(target).getMaxOffset(), 0, Component.literal("The target part received a maximum offset"));
            helper.assertValueEqual(countOffsetEnhancements(player), 4, Component.literal("An offset enhancement was consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigEntriesListEverything(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        List<String> ids = snapshotConfig(helper, source)
                .getEntries(ValueDeseralizationContext.of(helper.getLevel())).stream()
                .map(PartConfigEntry::id)
                .toList();

        helper.succeedWhen(() -> {
            helper.assertTrue(ids.contains(PartConfigEntry.idPartSetting(PartConfigSnapshot.SETTING_UPDATE_INTERVAL)),
                    Component.literal("The update interval is not listed"));
            helper.assertTrue(ids.contains(PartConfigEntry.idPartSetting(PartConfigSnapshot.SETTING_PRIORITY)),
                    Component.literal("The priority is not listed"));
            helper.assertTrue(ids.contains(PartConfigEntry.idAspectProperty(
                            Aspects.Write.Redstone.BOOLEAN.getUniqueName(),
                            AspectWriteBuilders.Redstone.PROP_STRONG_POWER.getTranslationKey())),
                    Component.literal("The aspect property is not listed"));
            helper.assertTrue(ids.contains(PartConfigEntry.idVariableCard(PartConfigSnapshot.INVENTORY_NAME_ACTIVE, 0)),
                    Component.literal("The variable card is not listed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigEntriesCarryValuesAndIcons(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        List<PartConfigEntry> entries = snapshotConfig(helper, source)
                .getEntries(ValueDeseralizationContext.of(helper.getLevel()));
        PartConfigEntry setting = findEntry(entries,
                PartConfigEntry.idPartSetting(PartConfigSnapshot.SETTING_UPDATE_INTERVAL));
        PartConfigEntry property = findEntry(entries, PartConfigEntry.idAspectProperty(
                Aspects.Write.Redstone.BOOLEAN.getUniqueName(),
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER.getTranslationKey()));
        PartConfigEntry card = findEntry(entries,
                PartConfigEntry.idVariableCard(PartConfigSnapshot.INVENTORY_NAME_ACTIVE, 0));

        helper.succeedWhen(() -> {
            helper.assertTrue(setting != null && !setting.value().getString().isEmpty(),
                    Component.literal("A part setting does not show its value"));
            helper.assertTrue(property != null && !property.value().getString().isEmpty(),
                    Component.literal("An aspect property does not show its value"));
            helper.assertTrue(property != null && !property.group().getString().isEmpty(),
                    Component.literal("An aspect property does not name its aspect"));
            helper.assertTrue(card != null && !card.icon().isEmpty(),
                    Component.literal("A variable card does not show its item"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigCopiesOnlyTheActiveAspect(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        setAspectProperty(source, Aspects.Write.Redstone.BOOLEAN,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER, ValueTypeBoolean.ValueBoolean.of(true));
        setAspectProperty(source, Aspects.Write.Redstone.INTEGER,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER, ValueTypeBoolean.ValueBoolean.of(true));
        setAspectPropertyVariable(source, Aspects.Write.Redstone.INTEGER,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        PartConfigSnapshot snapshot = snapshotConfig(helper, source);

        helper.succeedWhen(() -> {
            helper.assertTrue(snapshot.aspectProperties()
                            .containsKey(Aspects.Write.Redstone.BOOLEAN.getUniqueName()),
                    Component.literal("The properties of the active aspect were not copied"));
            helper.assertTrue(!snapshot.aspectProperties()
                            .containsKey(Aspects.Write.Redstone.INTEGER.getUniqueName()),
                    Component.literal("The properties of an aspect that is not active were copied"));
            helper.assertTrue(snapshot.variableCards().stream()
                            .noneMatch(card -> card.inventoryName().equals(PartStateAspectVariablesHandler
                                    .getInventoryName(Aspects.Write.Redstone.INTEGER))),
                    Component.literal("A setting variable of an aspect that is not active was copied"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigVariableCardEntriesNameTheirAspect(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        setAspectPropertyVariable(source, Aspects.Write.Redstone.BOOLEAN,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        List<PartConfigEntry> entries = snapshotConfig(helper, source)
                .getEntries(ValueDeseralizationContext.of(helper.getLevel()));
        PartConfigEntry active = findEntry(entries,
                PartConfigEntry.idVariableCard(PartConfigSnapshot.INVENTORY_NAME_ACTIVE, 0));
        PartConfigEntry setting = findEntry(entries, PartConfigEntry.idVariableCard(
                PartStateAspectVariablesHandler.getInventoryName(Aspects.Write.Redstone.BOOLEAN), 0));
        String aspectName = Component.translatable(Aspects.Write.Redstone.BOOLEAN.getTranslationKey()).getString();

        helper.succeedWhen(() -> {
            helper.assertTrue(active != null && active.label().getString().equals(aspectName),
                    Component.literal("The active variable is not named after the aspect that it enables"));
            helper.assertTrue(setting != null && setting.group().getString().equals(aspectName),
                    Component.literal("A setting variable does not name its aspect"));
            helper.assertTrue(setting != null && setting.label().getString().equals(Component
                            .translatable(AspectWriteBuilders.Redstone.PROP_STRONG_POWER.getTranslationKey())
                            .getString()),
                    Component.literal("A setting variable does not name its property"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigEntriesAreGroupedUnderTheirAspect(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        setAspectProperty(source, Aspects.Write.Redstone.BOOLEAN,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER, ValueTypeBoolean.ValueBoolean.of(true));
        setAspectPropertyVariable(source, Aspects.Write.Redstone.BOOLEAN,
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));
        int settingSlot = PartStateAspectVariablesHandler.getPropertyTypes(Aspects.Write.Redstone.BOOLEAN)
                .indexOf(AspectWriteBuilders.Redstone.PROP_STRONG_POWER);

        List<String> ids = snapshotConfig(helper, source)
                .getEntries(ValueDeseralizationContext.of(helper.getLevel())).stream()
                .map(PartConfigEntry::id)
                .toList();
        int active = ids.indexOf(PartConfigEntry.idVariableCard(PartConfigSnapshot.INVENTORY_NAME_ACTIVE, 0));
        int property = ids.indexOf(PartConfigEntry.idAspectProperty(
                Aspects.Write.Redstone.BOOLEAN.getUniqueName(),
                AspectWriteBuilders.Redstone.PROP_STRONG_POWER.getTranslationKey()));
        int setting = ids.indexOf(PartConfigEntry.idVariableCard(
                PartStateAspectVariablesHandler.getInventoryName(Aspects.Write.Redstone.BOOLEAN), settingSlot));

        helper.succeedWhen(() -> {
            helper.assertTrue(active >= 0, Component.literal("The variable that enables the aspect is not listed"));
            helper.assertValueEqual(property, active + 1,
                    Component.literal("A property is not listed right under the aspect that it belongs to"));
            helper.assertValueEqual(setting, property + 1,
                    Component.literal("A setting variable is not listed right under the property that it drives"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigMaxOffsetShowsItsEnhancements(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        GameTestsOffsets.increaseMaxOffset(helper, source, 8);

        PartConfigEntry entry = findEntry(snapshotConfig(helper, source)
                        .getEntries(ValueDeseralizationContext.of(helper.getLevel())),
                PartConfigEntry.idPartSetting(PartConfigSnapshot.SETTING_MAX_OFFSET));

        helper.succeedWhen(() -> {
            helper.assertTrue(entry != null && entry.icon().is(RegistryEntries.ITEM_ENHANCEMENT_OFFSET.get()),
                    Component.literal("The maximum offset does not show what it costs in enhancements"));
            helper.assertValueEqual(entry.icon().getCount(),
                    8 / ItemEnhancement.DEFAULT_OFFSET_VALUE, Component.literal("The wrong number of enhancements is shown"));
        });
    }

    @Nullable
    protected static PartConfigEntry findEntry(List<PartConfigEntry> entries, String id) {
        return entries.stream().filter(entry -> entry.id().equals(id)).findFirst().orElse(null);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigDisabledSettingIsNotPasted(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        int updateInterval = ((IPartType) partType(target)).getUpdateInterval(partState(target));

        PartConfigSnapshot snapshot = snapshotConfig(helper, source).withEntryEnabled(
                PartConfigEntry.idPartSetting(PartConfigSnapshot.SETTING_UPDATE_INTERVAL), false);
        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        applyConfig(helper, target, snapshot, player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)), updateInterval,
                    Component.literal("The update interval was pasted even though it was switched off"));
            // Everything that stayed switched on still is pasted
            helper.assertValueEqual(((IPartType) partType(target)).getPriority(partState(target)), 3,
                    Component.literal("The priority was not pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigDisabledAspectPropertyIsNotPasted(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        // Only the settings of the aspect that a writer is writing are copied
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        PartConfigSnapshot snapshot = snapshotConfig(helper, source).withEntryEnabled(
                PartConfigEntry.idAspectProperty(Aspects.Write.Redstone.BOOLEAN.getUniqueName(),
                        AspectWriteBuilders.Redstone.PROP_STRONG_POWER.getTranslationKey()), false);
        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        PartConfigApplyResult result = applyConfig(helper, target, snapshot, player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(
                    getEffectiveAspectProperty(target, Aspects.Write.Redstone.BOOLEAN,
                            AspectWriteBuilders.Redstone.PROP_STRONG_POWER),
                    ValueTypeBoolean.ValueBoolean.of(false),
                    Component.literal("The aspect property was pasted even though it was switched off"));
            helper.assertValueEqual(result.getAppliedProperties(), 0, Component.literal("An aspect property was reported as pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigDisabledVariableCardIsNotPasted(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        PartConfigSnapshot snapshot = snapshotConfig(helper, source).withEntryEnabled(
                PartConfigEntry.idVariableCard(PartConfigSnapshot.INVENTORY_NAME_ACTIVE, 0), false);
        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        giveBlankVariables(player, 1);
        PartConfigApplyResult result = applyConfig(helper, target, snapshot, player);

        helper.succeedWhen(() -> {
            helper.assertTrue(getActiveVariable(target) == null,
                    Component.literal("The variable card was pasted even though it was switched off"));
            helper.assertValueEqual(result.getCardsPasted(), 0, Component.literal("A variable card was reported as pasted"));
            helper.assertValueEqual(countBlankVariables(player), 1, Component.literal("A blank variable card was consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigWithEverythingSwitchedOffPastesNothing(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);

        PartConfigSnapshot snapshot = snapshotConfig(helper, source);
        for (PartConfigEntry entry : snapshot.getEntries(ValueDeseralizationContext.of(helper.getLevel()))) {
            snapshot = snapshot.withEntryEnabled(entry.id(), false);
        }
        int updateInterval = ((IPartType) partType(target)).getUpdateInterval(partState(target));
        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        PartConfigApplyResult result = applyConfig(helper, target, snapshot, player);
        PartConfigSnapshot empty = snapshot;

        helper.succeedWhen(() -> {
            helper.assertTrue(empty.isEmpty(), Component.literal("A configuration with everything switched off is not empty"));
            helper.assertTrue(!result.isPartSettingsApplied(), Component.literal("The part settings were pasted anyway"));
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)), updateInterval,
                    Component.literal("The update interval was pasted anyway"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPartTypeExtraData(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);

        AtomicInteger applied = new AtomicInteger(-1);
        PartConfigSnapshot snapshot = ((IPartType) withExtraConfig(partType(source), EXTRA_KEY, 42, applied))
                .snapshotConfig(ValueDeseralizationContext.of(helper.getLevel()), partState(source),
                        PartConfigSection.ALL);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        IPartType targetPartType = (IPartType) withExtraConfig(partType(target), EXTRA_KEY, 0, applied);
        IPartState targetState = partState(target);
        PartConfigApplyResult result = targetPartType.applyConfig(
                ValueDeseralizationContext.of(helper.getLevel()), null, null,
                targetPartType.getTarget(target, targetState), targetState, snapshot,
                PartConfigSection.ALL, player);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(snapshot.getExtraData(PartConfigSection.PART_SETTINGS).getIntOr(EXTRA_KEY, 0), 42,
                    Component.literal("The part type could not store its own state"));
            helper.assertTrue(snapshot.getExtraData(PartConfigSection.ASPECT).isEmpty(),
                    Component.literal("The stored state leaked into another section"));
            helper.assertValueEqual(applied.get(), 42, Component.literal("The part type did not read its own state back"));
            helper.assertTrue(result.getMessage().getString().contains(EXTRA_APPLIED),
                    Component.literal("The part type could not report what it pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPartTypeExtraDataSkipsOtherSections(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);

        AtomicInteger applied = new AtomicInteger(-1);
        // The extra state belongs to the part settings, so the aspect mode must not copy or paste it
        PartConfigSnapshot snapshot = ((IPartType) withExtraConfig(partType(source), EXTRA_KEY, 42, applied))
                .snapshotConfig(ValueDeseralizationContext.of(helper.getLevel()), partState(source),
                        ItemWrench.Mode.CONFIG_ASPECT.getConfigSections());

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        IPartType targetPartType = (IPartType) withExtraConfig(partType(target), EXTRA_KEY, 0, applied);
        IPartState targetState = partState(target);
        targetPartType.applyConfig(ValueDeseralizationContext.of(helper.getLevel()), null, null,
                targetPartType.getTarget(target, targetState), targetState, snapshot,
                ItemWrench.Mode.CONFIG_ASPECT.getConfigSections(), player);

        helper.succeedWhen(() -> {
            helper.assertTrue(snapshot.getExtraData(PartConfigSection.PART_SETTINGS).isEmpty(),
                    Component.literal("The part settings state was stored by the aspect mode"));
            helper.assertValueEqual(applied.get(), -1, Component.literal("The part type was asked to paste an unstored section"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigSettingsModeOnlyCopiesPartSettings(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        // Only the settings of the aspect that a writer is writing are copied
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_SETTINGS);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            IPartType partType = partType(target);
            IPartState state = partState(target);
            helper.assertValueEqual(partType.getUpdateInterval(state), 40, Component.literal("Update interval was not pasted"));
            helper.assertValueEqual(partType.getPriority(state), 3, Component.literal("Priority was not pasted"));
            helper.assertValueEqual(
                    getEffectiveAspectProperty(target, Aspects.Write.Redstone.BOOLEAN,
                            AspectWriteBuilders.Redstone.PROP_STRONG_POWER),
                    ValueTypeBoolean.ValueBoolean.of(false), Component.literal("An aspect setting was pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigAspectModeOnlyCopiesAspects(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        configurePart(helper, source, Vec3i.ZERO);
        // Only the settings of the aspect that a writer is writing are copied
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));
        int updateInterval = ((IPartType) partType(target)).getUpdateInterval(partState(target));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_ASPECT);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(
                    getEffectiveAspectProperty(target, Aspects.Write.Redstone.BOOLEAN,
                            AspectWriteBuilders.Redstone.PROP_STRONG_POWER),
                    ValueTypeBoolean.ValueBoolean.of(true), Component.literal("The aspect setting was not pasted"));
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)),
                    updateInterval, Component.literal("A part setting was pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigAspectModeCopiesTheActiveVariable(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        placeVariableInWriter(helper, helper.getLevel(), source, Aspects.Write.Redstone.BOOLEAN,
                createVariableForValue(helper.getLevel(), ValueTypes.BOOLEAN, ValueTypeBoolean.ValueBoolean.of(true)));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_ASPECT);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 1);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            helper.assertTrue(getActiveVariable(target) != null, Component.literal("The active variable was not pasted"));
            helper.assertValueEqual(countBlankVariables(player), 0, Component.literal("The blank variable card was not consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigSettingsModeCopiesOffsetVariables(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        // The offset variables are part of the settings, not of the aspects
        setOffsetVariable(source, 0,
                createVariableForValue(helper.getLevel(), ValueTypes.INTEGER, ValueTypeInteger.ValueInteger.of(1)));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_SETTINGS);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 1);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            helper.assertTrue(!getOffsetVariable(target, 0).isEmpty(), Component.literal("The offset variable was not pasted"));
            helper.assertValueEqual(countBlankVariables(player), 0, Component.literal("The blank variable card was not consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigAspectModeSkipsOffsetVariables(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        setOffsetVariable(source, 0,
                createVariableForValue(helper.getLevel(), ValueTypes.INTEGER, ValueTypeInteger.ValueInteger.of(1)));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_ASPECT);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        giveBlankVariables(player, 1);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            helper.assertTrue(getOffsetVariable(target, 0).isEmpty(), Component.literal("The offset variable was pasted"));
            helper.assertValueEqual(countBlankVariables(player), 1, Component.literal("A blank variable card was consumed"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigSubsetModeAcrossPartTypes(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_READER);
        configurePart(helper, source, Vec3i.ZERO);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG_SETTINGS);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            // Unlike a whole configuration, a single section can be pasted onto another part type
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)), 40,
                    Component.literal("Update interval was not pasted"));
            helper.assertValueEqual(((IPartType) partType(target)).getPriority(partState(target)), 3,
                    Component.literal("Priority was not pasted"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigSneakDoesNotRemovePart(GameTestHelper helper) {
        PartPos partPos = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        clickPart(helper, player, createWrench(ItemWrench.Mode.CONFIG), partPos, true);

        helper.succeedWhen(() -> {
            helper.assertTrue(PartHelpers.getPart(partPos) != null, Component.literal("The part was removed"));
            helper.assertItemEntityNotPresent(PartTypes.REDSTONE_WRITER.getItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigCopyOnlyStoresNonDefaultValues(GameTestHelper helper) {
        // A freshly placed part has nothing configured, so there is nothing to copy
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        clickPart(helper, player, wrench, source, true);

        helper.succeedWhen(() -> {
            helper.assertTrue(PartConfigHelpers.getSnapshot(helper.getLevel().registryAccess(), wrench).isEmpty(),
                    Component.literal("A default part was copied into the wrench"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteKeepsUntouchedSettings(GameTestHelper helper) {
        PartPos source = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        PartPos target = placePart(helper, POS_TARGET, PartTypes.REDSTONE_WRITER);
        // Only the update interval is non-default on the source part
        ((IPartType) partType(source)).setUpdateInterval(partState(source), 40);
        // While the target part has a priority that the source part does not have
        partState(target).setPriority(7);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        clickPart(helper, player, wrench, source, true);
        clickPart(helper, player, wrench, target, false);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(((IPartType) partType(target)).getUpdateInterval(partState(target)), 40,
                    Component.literal("Update interval was not pasted"));
            helper.assertValueEqual(((IPartType) partType(target)).getPriority(partState(target)), 7,
                    Component.literal("The priority of the target part was reset by a setting that was never configured"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigSurvivesModeCycling(GameTestHelper helper) {
        PartPos partPos = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        configurePart(helper, partPos, Vec3i.ZERO);

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack wrench = createWrench(ItemWrench.Mode.CONFIG);
        clickPart(helper, player, wrench, partPos, true);
        for (int i = 0; i < ItemWrench.Mode.values().length; i++) {
            wrenchItem().incrementMode(wrench);
        }

        helper.succeedWhen(() -> {
            helper.assertValueEqual(wrenchItem().getMode(wrench), ItemWrench.Mode.CONFIG, Component.literal("The mode did not cycle back"));
            helper.assertTrue(
                    PartConfigHelpers.getSnapshot(helper.getLevel().registryAccess(), wrench)
                            .map(snapshot -> snapshot.hasSection(PartConfigSection.PART_SETTINGS))
                            .orElse(false),
                    Component.literal("The copied configuration was lost when cycling the wrench mode"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testWrenchConfigPasteWithoutCopy(GameTestHelper helper) {
        PartPos partPos = placePart(helper, POS_SOURCE, PartTypes.REDSTONE_WRITER);
        IPartType partType = partType(partPos);
        int updateInterval = partType.getUpdateInterval(partState(partPos));

        Player player = GameTestHelpersIntegratedDynamics.makeMockPlayer(helper, GameType.SURVIVAL);
        clickPart(helper, player, createWrench(ItemWrench.Mode.CONFIG), partPos, false);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(partType.getUpdateInterval(partState(partPos)), updateInterval,
                    Component.literal("The part was changed"));
        });
    }

}
