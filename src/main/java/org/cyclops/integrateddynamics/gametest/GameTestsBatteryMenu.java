package org.cyclops.integrateddynamics.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.cyclops.cyclopscore.helper.ValueNotifierHelpers;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.network.IEnergyNetwork;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonsNetwork;
import org.cyclops.integrateddynamics.api.part.PrioritizedPartPos;
import org.cyclops.integrateddynamics.block.BlockEnergyBatteryBase;
import org.cyclops.integrateddynamics.block.BlockEnergyBatteryConfig;
import org.cyclops.integrateddynamics.blockentity.BlockEntityEnergyBattery;
import org.cyclops.integrateddynamics.core.blockentity.BatteryAbsorbResult;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;
import org.cyclops.integrateddynamics.core.recipe.type.RecipeCapacityCombinationBase;
import org.cyclops.integrateddynamics.inventory.container.ContainerEnergyBattery;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

import static org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY;
import static org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE;

/**
 * Tests the energy battery menu: absorbing battery items, and the priority and channel of batteries.
 * @author rubensworks
 */
public class GameTestsBatteryMenu {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";
    private static final BlockPos CABLE = new BlockPos(2, 1, 2);
    private static final BlockPos BATTERY = CABLE.east();
    private static final BlockPos BATTERY_OTHER = CABLE.west();
    private static final int CHANNEL = 3;
    private static final int MAX_CAPACITY = 655_360_000;
    private static final int BASE = BlockEnergyBatteryConfig.capacity;

    private static FakePlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "integrateddynamics_test"));
    }

    private static BlockEntityEnergyBattery battery(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        return helper.getBlockEntity(pos, BlockEntityEnergyBattery.class);
    }

    private static BlockEntityEnergyBattery creativeBattery(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, RegistryEntries.BLOCK_ENERGY_BATTERY_CREATIVE.value());
        return helper.getBlockEntity(pos, BlockEntityEnergyBattery.class);
    }

    private static ItemStack batteryItem(int capacity, int energy, int count) {
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY, count);
        if (capacity != BASE) {
            itemStack.set(COMPONENT_CAPACITY, capacity);
        }
        itemStack.set(COMPONENT_ENERGY_STORAGE, energy);
        return itemStack;
    }

    private static IEnergyNetwork energyNetwork(GameTestHelper helper) {
        return NetworkHelpers.getEnergyNetworkChecked(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(CABLE), null));
    }

    private static Optional<PrioritizedPartPos> position(GameTestHelper helper, int channel, BlockPos pos) {
        BlockPos absolutePos = helper.absolutePos(pos);
        return energyNetwork(helper).getPrioritizedPositions(channel).stream()
                .filter(p -> p.getPartPos().getPos().getBlockPos().equals(absolutePos))
                .findFirst();
    }

    private static long positions(GameTestHelper helper) {
        return energyNetwork(helper).getPrioritizedPositions().size();
    }

    private static ContainerEnergyBattery openContainer(Player player, BlockEntityEnergyBattery battery) {
        ContainerEnergyBattery container = new ContainerEnergyBattery(0, player.getInventory(), battery);
        // Like a server player opening the container, which initializes its values
        container.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack itemStack) {
            }

            @Override
            public void dataChanged(AbstractContainerMenu menu, int id, int value) {
            }
        });
        return container;
    }

    private static ContainerEnergyBattery openClientContainer(GameTestHelper helper, BlockEntityEnergyBattery battery, Player player) {
        BlockPos pos = battery.getBlockPos();
        RegistryFriendlyByteBuf packetBuffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        ((BlockEnergyBatteryBase) battery.getBlockState().getBlock()).writeExtraGuiData(packetBuffer, helper.getLevel(), player, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        return new ContainerEnergyBattery(0, player.getInventory(), packetBuffer);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryDefaultSettings(GameTestHelper helper) {
        helper.setBlock(CABLE, RegistryEntries.BLOCK_CABLE.value());
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        helper.assertValueEqual(battery.getPriority(), 0, Component.literal("priority"));
        helper.assertValueEqual(battery.getChannel(), IPositionedAddonsNetwork.DEFAULT_CHANNEL, Component.literal("channel"));
        helper.succeedWhen(() -> helper.assertValueEqual(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).map(PrioritizedPartPos::getPriority), Optional.of(0), Component.literal("position on the default channel")));
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryChannelChange(GameTestHelper helper) {
        helper.setBlock(CABLE, RegistryEntries.BLOCK_CABLE.value());
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).isPresent(), "battery in the network"))
                .thenExecute(() -> {
                    battery.setPriorityAndChannel(0, CHANNEL);
                    helper.assertTrue(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).isEmpty(), "no position on the default channel");
                    helper.assertTrue(position(helper, CHANNEL, BATTERY).isPresent(), "position on the new channel");
                    helper.assertValueEqual(positions(helper), 1L, Component.literal("positions in the network"));

                    helper.assertValueEqual(energyNetwork(helper).getChannel(IPositionedAddonsNetwork.DEFAULT_CHANNEL).insert(100L, false), 100L, Component.literal("energy not accepted on the default channel"));
                    helper.assertValueEqual(energyNetwork(helper).getChannel(CHANNEL).insert(100L, false), 0L, Component.literal("energy accepted on the new channel"));
                    helper.assertValueEqual(battery.getEnergyStored(), 100, Component.literal("energy in the battery"));

                    battery.setPriorityAndChannel(0, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
                    helper.assertTrue(position(helper, CHANNEL, BATTERY).isEmpty(), "no position on the old channel");
                    helper.assertTrue(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).isPresent(), "position back on the default channel");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryPriorityOrdersInsertion(GameTestHelper helper) {
        helper.setBlock(CABLE, RegistryEntries.BLOCK_CABLE.value());
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        BlockEntityEnergyBattery batteryOther = battery(helper, BATTERY_OTHER);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(positions(helper), 2L, Component.literal("both batteries in the network")))
                .thenExecute(() -> {
                    battery.setPriorityAndChannel(5, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
                    helper.assertValueEqual(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).map(PrioritizedPartPos::getPriority), Optional.of(5), Component.literal("new priority in the network"));
                    energyNetwork(helper).getChannel(IPositionedAddonsNetwork.DEFAULT_CHANNEL).insert(100L, false);
                    helper.assertValueEqual(battery.getEnergyStored(), 100, Component.literal("energy in the prioritized battery"));
                    helper.assertValueEqual(batteryOther.getEnergyStored(), 0, Component.literal("energy in the other battery"));

                    batteryOther.setPriorityAndChannel(10, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
                    energyNetwork(helper).getChannel(IPositionedAddonsNetwork.DEFAULT_CHANNEL).insert(40L, false);
                    helper.assertValueEqual(battery.getEnergyStored(), 100, Component.literal("energy in the battery after reprioritizing"));
                    helper.assertValueEqual(batteryOther.getEnergyStored(), 40, Component.literal("energy in the reprioritized battery"));
                    helper.assertValueEqual(positions(helper), 2L, Component.literal("positions in the network"));
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryUnchangedSettingsKeepPosition(GameTestHelper helper) {
        helper.setBlock(CABLE, RegistryEntries.BLOCK_CABLE.value());
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).isPresent(), "battery in the network"))
                .thenExecute(() -> {
                    PrioritizedPartPos before = position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).orElseThrow();
                    battery.setPriorityAndChannel(0, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
                    helper.assertTrue(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).orElseThrow() == before, "position is not re-added");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatterySettingsWithoutNetwork(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        battery.setPriorityAndChannel(2, CHANNEL);
        helper.assertValueEqual(battery.getPriority(), 2, Component.literal("priority"));
        helper.assertValueEqual(battery.getChannel(), CHANNEL, Component.literal("channel"));
        // Connecting a cable afterwards uses the settings
        helper.setBlock(CABLE, RegistryEntries.BLOCK_CABLE.value());
        helper.succeedWhen(() -> helper.assertValueEqual(position(helper, CHANNEL, BATTERY).map(PrioritizedPartPos::getPriority), Optional.of(2), Component.literal("position on the channel")));
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatterySettingsSaveAndLoad(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        battery.setPriorityAndChannel(-4, CHANNEL);
        CompoundTag tag = battery.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(battery.getBlockPos(), battery.getBlockState(), tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof BlockEntityEnergyBattery, "loaded a battery");
        helper.assertValueEqual(((BlockEntityEnergyBattery) loaded).getPriority(), -4, Component.literal("loaded priority"));
        helper.assertValueEqual(((BlockEntityEnergyBattery) loaded).getChannel(), CHANNEL, Component.literal("loaded channel"));

        // Batteries saved before these settings existed
        tag.remove("priority");
        tag.remove("channel");
        BlockEntity loadedOld = BlockEntity.loadStatic(battery.getBlockPos(), battery.getBlockState(), tag, helper.getLevel().registryAccess());
        helper.assertValueEqual(((BlockEntityEnergyBattery) loadedOld).getPriority(), 0, Component.literal("default priority"));
        helper.assertValueEqual(((BlockEntityEnergyBattery) loadedOld).getChannel(), IPositionedAddonsNetwork.DEFAULT_CHANNEL, Component.literal("default channel"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryRightClickOpensGui(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        BlockPos absolutePos = helper.absolutePos(BATTERY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false);

        FakePlayer player = player(helper);
        player.setShiftKeyDown(true);
        helper.assertValueEqual(battery.getBlockState().useWithoutItem(helper.getLevel(), player, hit), InteractionResult.PASS, Component.literal("sneaking passes"));
        player.setShiftKeyDown(false);
        helper.assertValueEqual(battery.getBlockState().useWithoutItem(helper.getLevel(), player, hit), InteractionResult.SUCCESS, Component.literal("using succeeds"));

        // Fake players do not open menus, so the parts are tested instead
        MenuProvider menuProvider = battery.getBlockState().getMenuProvider(helper.getLevel(), absolutePos);
        helper.assertTrue(menuProvider == battery, "battery is the menu provider");
        helper.assertValueEqual(menuProvider.getDisplayName(), battery.getBlockState().getBlock().getName(), Component.literal("menu title"));
        helper.assertTrue(menuProvider.createMenu(0, player.getInventory(), player) instanceof ContainerEnergyBattery, "battery menu");
        helper.assertTrue(openClientContainer(helper, battery, player).getBlock() == RegistryEntries.BLOCK_ENERGY_BATTERY.value(), "block of the client menu");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryRightClickWithItemOpensGui(GameTestHelper helper) {
        battery(helper, BATTERY);
        BlockPos absolutePos = helper.absolutePos(BATTERY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false);

        FakePlayer player = player(helper);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        helper.assertValueEqual(player.gameMode.useItemOn(player, helper.getLevel(), pickaxe, InteractionHand.MAIN_HAND, hit), InteractionResult.SUCCESS, Component.literal("using with an item succeeds"));
        player.setShiftKeyDown(true);
        helper.assertValueEqual(player.gameMode.useItemOn(player, helper.getLevel(), pickaxe, InteractionHand.MAIN_HAND, hit), InteractionResult.PASS, Component.literal("sneaking with an item passes"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryContainerValues(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        battery.setEnergyStored(1000);
        ContainerEnergyBattery container = openContainer(player(helper), battery);
        container.broadcastChanges();
        helper.assertValueEqual(container.getUsed(), 1000L, Component.literal("used"));
        helper.assertValueEqual(container.getCapacity(), (long) BASE, Component.literal("capacity"));

        battery.setEnergyStored(2000);
        container.broadcastChanges();
        helper.assertValueEqual(container.getUsed(), 2000L, Component.literal("used after filling"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryContainerChangesSettings(GameTestHelper helper) {
        helper.setBlock(CABLE, RegistryEntries.BLOCK_CABLE.value());
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        ContainerEnergyBattery container = openContainer(player(helper), battery);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(position(helper, IPositionedAddonsNetwork.DEFAULT_CHANNEL, BATTERY).isPresent(), "battery in the network"))
                .thenExecute(() -> {
                    helper.assertValueEqual(container.getPriority(), 0, Component.literal("initial priority"));
                    helper.assertValueEqual(container.getChannel(), IPositionedAddonsNetwork.DEFAULT_CHANNEL, Component.literal("initial channel"));
                    // Like the value packets that the gui sends on closing
                    ValueNotifierHelpers.setValue(container, container.getPriorityValueId(), 6);
                    container.onUpdate(container.getPriorityValueId(), container.getValue(container.getPriorityValueId()));
                    ValueNotifierHelpers.setValue(container, container.getChannelValueId(), CHANNEL);
                    container.onUpdate(container.getChannelValueId(), container.getValue(container.getChannelValueId()));
                    helper.assertValueEqual(battery.getPriority(), 6, Component.literal("priority"));
                    helper.assertValueEqual(battery.getChannel(), CHANNEL, Component.literal("channel"));
                    helper.assertValueEqual(position(helper, CHANNEL, BATTERY).map(PrioritizedPartPos::getPriority), Optional.of(6), Component.literal("position on the new channel"));
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorb(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        battery.setEnergyStored(1000);
        ItemStack item = batteryItem(BASE, 500, 1);

        helper.assertValueEqual(battery.absorb(item), BatteryAbsorbResult.ABSORBED, Component.literal("result"));
        helper.assertTrue(item.isEmpty(), "item consumed");
        helper.assertValueEqual(battery.getMaxEnergyStored(), 2 * BASE, Component.literal("capacity"));
        helper.assertValueEqual(battery.getEnergyStored(), 1500, Component.literal("energy"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorbStack(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        ItemStack item = batteryItem(BASE, 10, 3);

        helper.assertValueEqual(battery.absorb(item), BatteryAbsorbResult.ABSORBED, Component.literal("result"));
        helper.assertTrue(item.isEmpty(), "items consumed");
        helper.assertValueEqual(battery.getMaxEnergyStored(), 4 * BASE, Component.literal("capacity"));
        helper.assertValueEqual(battery.getEnergyStored(), 30, Component.literal("energy"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorbUpToMaxCapacity(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        battery.getEnergyHandler().setCapacity(MAX_CAPACITY - BASE - BASE / 2);
        ItemStack item = batteryItem(BASE, 10, 3);

        helper.assertValueEqual(battery.absorb(item), BatteryAbsorbResult.MAX_CAPACITY, Component.literal("result"));
        helper.assertValueEqual(item.getCount(), 2, Component.literal("items left"));
        helper.assertValueEqual(battery.getMaxEnergyStored(), MAX_CAPACITY - BASE / 2, Component.literal("capacity"));
        helper.assertValueEqual(battery.absorb(item), BatteryAbsorbResult.MAX_CAPACITY, Component.literal("result when full"));
        helper.assertValueEqual(item.getCount(), 2, Component.literal("items left when full"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorbRefusesInvalidItems(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        ItemStack stone = new ItemStack(Items.STONE);
        helper.assertValueEqual(battery.absorb(stone), BatteryAbsorbResult.INVALID, Component.literal("stone"));
        ItemStack creativeItem = new ItemStack(RegistryEntries.BLOCK_ENERGY_BATTERY_CREATIVE.value());
        helper.assertValueEqual(battery.absorb(creativeItem), BatteryAbsorbResult.INVALID, Component.literal("creative battery"));
        helper.assertValueEqual(creativeItem.getCount(), 1, Component.literal("creative battery kept"));

        BlockEntityEnergyBattery creative = creativeBattery(helper, BATTERY_OTHER);
        ItemStack item = batteryItem(BASE, 0, 1);
        helper.assertValueEqual(creative.absorb(item), BatteryAbsorbResult.INVALID, Component.literal("absorbed by a creative battery"));
        helper.assertValueEqual(item.getCount(), 1, Component.literal("battery kept"));
        helper.assertValueEqual(battery.getMaxEnergyStored(), BASE, Component.literal("capacity"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryMaxCapacityFromRecipes(GameTestHelper helper) {
        helper.assertValueEqual(RecipeCapacityCombinationBase.getMaxCombinedCapacity(helper.getLevel(), new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY)),
                OptionalLong.of(MAX_CAPACITY), Component.literal("energy battery"));
        helper.assertValueEqual(RecipeCapacityCombinationBase.getMaxCombinedCapacity(helper.getLevel(), new ItemStack(Items.STONE)),
                OptionalLong.empty(), Component.literal("stone"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorbSlotAbsorbs(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        ContainerEnergyBattery container = openContainer(player(helper), battery);

        container.getAbsorbSlot().set(batteryItem(BASE, 200, 1));
        container.broadcastChanges();
        helper.assertTrue(!container.getAbsorbSlot().hasItem(), "slot emptied");
        helper.assertTrue(container.getAbsorbResult() == null, "no result shown");
        helper.assertValueEqual(container.getCapacity(), 2L * BASE, Component.literal("capacity shown"));
        helper.assertValueEqual(container.getUsed(), 200L, Component.literal("energy shown"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorbSlotKeepsRefusedItems(GameTestHelper helper) {
        BlockEntityEnergyBattery battery = battery(helper, BATTERY);
        battery.getEnergyHandler().setCapacity(MAX_CAPACITY);
        FakePlayer player = player(helper);
        player.getInventory().clearContent();
        ContainerEnergyBattery container = openContainer(player, battery);
        ItemStack item = batteryItem(BASE, 50, 1);

        container.getAbsorbSlot().set(item.copy());
        container.broadcastChanges();
        helper.assertTrue(container.getAbsorbSlot().hasItem(), "item kept in the slot");
        helper.assertValueEqual(container.getAbsorbResult(), BatteryAbsorbResult.MAX_CAPACITY, Component.literal("result shown"));

        container.removed(player);
        helper.assertTrue(ItemStack.matches(player.getInventory().getItem(0), item), "item returned to the player");
        helper.assertTrue(!container.getAbsorbSlot().hasItem(), "slot emptied when closed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryAbsorbSlotAcceptsSameType(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ContainerEnergyBattery container = openClientContainer(helper, battery(helper, BATTERY), player);
        helper.assertTrue(container.getAbsorbSlot().isActive(), "slot active");
        helper.assertTrue(container.getAbsorbSlot().mayPlace(batteryItem(BASE, 0, 1)), "energy battery");
        helper.assertFalse(container.getAbsorbSlot().mayPlace(new ItemStack(RegistryEntries.BLOCK_ENERGY_BATTERY_CREATIVE.value())), "creative battery");
        helper.assertFalse(container.getAbsorbSlot().mayPlace(new ItemStack(Items.STONE)), "other item");

        ContainerEnergyBattery creativeContainer = openClientContainer(helper, creativeBattery(helper, BATTERY_OTHER), player);
        helper.assertTrue(creativeContainer.isCreative(), "creative client menu");
        helper.assertFalse(creativeContainer.getAbsorbSlot().isActive(), "no slot for creative batteries");
        helper.assertFalse(creativeContainer.getAbsorbSlot().mayPlace(new ItemStack(RegistryEntries.BLOCK_ENERGY_BATTERY_CREATIVE.value())), "creative battery");
        helper.succeed();
    }

}
