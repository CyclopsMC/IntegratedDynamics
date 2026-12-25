package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.integrateddynamics.Capabilities;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.network.IEnergyNetwork;
import org.cyclops.integrateddynamics.api.network.INetworkElementProvider;
import org.cyclops.integrateddynamics.api.network.INetworkIngredientsChannel;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonNetworkElement;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonsNetwork;
import org.cyclops.integrateddynamics.api.network.PositionedAddonsNetworkIngredientsFilter;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.block.BlockEnergyBatteryConfig;
import org.cyclops.integrateddynamics.blockentity.BlockEntityEnergyBattery;
import org.cyclops.integrateddynamics.capability.energystorage.SimpleEnergyHandlerCapacity;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;

public class GameTestsBattery {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(2, 1, 2);

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryTransfer(GameTestHelper helper) {
        // Place batteries
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.north(), RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        BlockEntityEnergyBattery battery1 = helper.getBlockEntity(POS, BlockEntityEnergyBattery.class);
        BlockEntityEnergyBattery battery2 = helper.getBlockEntity(POS.north(), BlockEntityEnergyBattery.class);

        // Fill battery 1
        battery1.setEnergyStored(100_000);

        // Enable transfer with redstone signal
        helper.setBlock(POS.south(), Blocks.REDSTONE_TORCH);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(battery1.getEnergyStored(), 0, Component.literal("Energy in battery 1 is not zero"));
            helper.assertValueEqual(battery2.getEnergyStored(), 100_000, Component.literal("Energy in battery 2 is not 5000"));

        });
    }

    protected static ItemStack getBatteryItemEntity(GameTestHelper helper) {
        return helper.findEntities(EntityTypes.ITEM, POS.getX(), POS.getY(), POS.getZ(), 10)
                .stream()
                .filter(i -> i.getItem().getItem() == RegistryEntries.ITEM_ENERGY_BATTERY.get())
                .findFirst()
                .map(ItemEntity::getItem)
                .orElse(ItemStack.EMPTY);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineEmpty(GameTestHelper helper) {
        // Set crafter
        helper.setBlock(POS, Blocks.CRAFTER);
        CrafterBlockEntity crafter = helper.getBlockEntity(POS, CrafterBlockEntity.class);
        helper.setBlock(POS.north(), Blocks.REDSTONE_TORCH);

        // Set recipe
        crafter.setItem(0, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));
        crafter.setItem(1, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));

        helper.succeedWhen(() -> {
            ItemStack result = getBatteryItemEntity(helper);
            helper.assertValueEqual(result.getItem(), RegistryEntries.ITEM_ENERGY_BATTERY.get(), Component.literal("Result item is incorrect"));
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY), BlockEnergyBatteryConfig.capacity * 2, Component.literal("Result item capacity is incorrect"));
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE), 0, Component.literal("Result item energy content is incorrect"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineFilled(GameTestHelper helper) {
        // Set crafter
        helper.setBlock(POS, Blocks.CRAFTER);
        CrafterBlockEntity crafter = helper.getBlockEntity(POS, CrafterBlockEntity.class);
        helper.setBlock(POS.north(), Blocks.REDSTONE_TORCH);

        // Set recipe
        crafter.setItem(0, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));
        crafter.setItem(1, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));

        // Add some energy
        crafter.getItem(0).set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE, 10_000);
        crafter.getItem(1).set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE, 10_000);

        helper.succeedWhen(() -> {
            ItemStack result = getBatteryItemEntity(helper);
            helper.assertValueEqual(result.getItem(), RegistryEntries.ITEM_ENERGY_BATTERY.get(), Component.literal("Result item is incorrect"));
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY), BlockEnergyBatteryConfig.capacity * 2, Component.literal("Result item capacity is incorrect"));
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE), 20_000, Component.literal("Result item energy content is incorrect"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineFilledHigherCapacity(GameTestHelper helper) {
        // Set crafter
        helper.setBlock(POS, Blocks.CRAFTER);
        CrafterBlockEntity crafter = helper.getBlockEntity(POS, CrafterBlockEntity.class);
        helper.setBlock(POS.north(), Blocks.REDSTONE_TORCH);

        // Set recipe
        crafter.setItem(0, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));
        crafter.setItem(1, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));

        // Set capacity
        crafter.getItem(0).set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY, BlockEnergyBatteryConfig.capacity * 2);
        crafter.getItem(1).set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY, BlockEnergyBatteryConfig.capacity * 2);

        // Add some energy
        crafter.getItem(0).set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE, 10_000);
        crafter.getItem(1).set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE, 10_000);

        helper.succeedWhen(() -> {
            ItemStack result = getBatteryItemEntity(helper);
            helper.assertValueEqual(result.getItem(), RegistryEntries.ITEM_ENERGY_BATTERY.get(), Component.literal("Result item is incorrect"));
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY), BlockEnergyBatteryConfig.capacity * 4, Component.literal("Result item capacity is incorrect"));
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE), 20_000, Component.literal("Result item energy content is incorrect"));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCapacityPersistence(GameTestHelper helper) {
        // Place battery
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        BlockEntityEnergyBattery battery = helper.getBlockEntity(POS, BlockEntityEnergyBattery.class);

        // Set a custom capacity (simulating a crafted higher-capacity battery) and energy above the default capacity
        int customCapacity = BlockEnergyBatteryConfig.capacity * 2;
        int customEnergy = BlockEnergyBatteryConfig.capacity + 500_000;
        battery.getEnergyHandler().setCapacity(customCapacity);
        battery.setEnergyStored(customEnergy);

        // Simulate save/load by serializing and deserializing the energy handler
        TagValueOutput output = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
        battery.getEnergyHandler().serialize(output);
        CompoundTag tag = output.buildResult();

        SimpleEnergyHandlerCapacity newHandler = new SimpleEnergyHandlerCapacity(BlockEnergyBatteryConfig.capacity);
        ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag);
        newHandler.deserialize(input);

        helper.assertValueEqual(newHandler.getCapacityAsInt(), customCapacity, Component.literal("Capacity was not persisted after save/load"));
        helper.assertValueEqual(newHandler.getAmountAsInt(), customEnergy, Component.literal("Energy was not persisted after save/load"));
        helper.succeed();
    }

    protected static CrafterBlockEntity placeCrafter(GameTestHelper helper, ItemStack... items) {
        helper.setBlock(POS, Blocks.CRAFTER);
        CrafterBlockEntity crafter = helper.getBlockEntity(POS, CrafterBlockEntity.class);
        helper.setBlock(POS.north(), Blocks.REDSTONE_TORCH);
        for (int i = 0; i < items.length; i++) {
            crafter.setItem(i, items[i]);
        }
        return crafter;
    }

    protected static void assertNotCrafted(GameTestHelper helper, CrafterBlockEntity crafter, int inputs) {
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(getBatteryItemEntity(helper).isEmpty(), "A battery was crafted");
            for (int i = 0; i < inputs; i++) {
                helper.assertFalse(crafter.getItem(i).isEmpty(), "Input " + i + " was consumed");
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineSingle(GameTestHelper helper) {
        CrafterBlockEntity crafter = placeCrafter(helper, new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY));
        assertNotCrafted(helper, crafter, 1);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineOtherItem(GameTestHelper helper) {
        CrafterBlockEntity crafter = placeCrafter(helper,
                new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY), new ItemStack(Items.STONE));
        assertNotCrafted(helper, crafter, 2);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineAboveMaxCapacity(GameTestHelper helper) {
        ItemStack battery1 = new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY);
        ItemStack battery2 = new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY);
        battery1.set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY, 400_000_000);
        battery2.set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY, 400_000_000);
        CrafterBlockEntity crafter = placeCrafter(helper, battery1, battery2);
        assertNotCrafted(helper, crafter, 2);
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryCombineToDefaultCapacity(GameTestHelper helper) {
        ItemStack battery1 = new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY);
        ItemStack battery2 = new ItemStack(RegistryEntries.ITEM_ENERGY_BATTERY);
        battery1.set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY, BlockEnergyBatteryConfig.capacity / 2);
        battery2.set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY, BlockEnergyBatteryConfig.capacity - BlockEnergyBatteryConfig.capacity / 2);
        battery1.set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE, 10_000);
        battery2.set(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE, 10_000);
        placeCrafter(helper, battery1, battery2);

        helper.succeedWhen(() -> {
            ItemStack result = getBatteryItemEntity(helper);
            helper.assertValueEqual(result.getItem(), RegistryEntries.ITEM_ENERGY_BATTERY.get(), Component.literal("Result item is incorrect"));
            // The default capacity is not stored, so that the result stacks with new batteries
            helper.assertFalse(result.has(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY), "Result item has a capacity component");
            helper.assertValueEqual(result.get(org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE), 20_000, Component.literal("Result item energy content is incorrect"));
        });
    }

    protected static IPositionedAddonNetworkElement getPositionedAddonElement(GameTestHelper helper, BlockPos pos) {
        BlockPos absolutePos = helper.absolutePos(pos);
        INetworkElementProvider provider = helper.getLevel().getCapability(Capabilities.NetworkElementProvider.BLOCK, absolutePos, null);
        if (provider == null) {
            throw new GameTestAssertException(Component.literal("No network element provider at " + pos), (int) helper.getTick());
        }
        return provider.createNetworkElements(helper.getLevel(), absolutePos).stream()
                .filter(element -> element instanceof IPositionedAddonNetworkElement)
                .map(element -> (IPositionedAddonNetworkElement) element)
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException(Component.literal("No positioned addon element at " + pos), (int) helper.getTick()));
    }

    protected static IEnergyNetwork getEnergyNetwork(GameTestHelper helper, BlockPos pos) {
        return NetworkHelpers.getEnergyNetworkChecked(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(pos), null));
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryPositionedInOwnNetworkOnly(GameTestHelper helper) {
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.west(2), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            IPositionedAddonNetworkElement element = getPositionedAddonElement(helper, POS.east());
            helper.assertTrue(element.isPositionedIn(getEnergyNetwork(helper, POS)), "Battery is not positioned in its network");
            helper.assertFalse(element.isPositionedIn(getEnergyNetwork(helper, POS.west(2))), "Battery is positioned in another network");
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryNotPositionedAfterRemoval(GameTestHelper helper) {
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        IPositionedAddonNetworkElement element = getPositionedAddonElement(helper, POS.east());

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(element.isPositionedIn(getEnergyNetwork(helper, POS)), "Battery is not positioned in its network"))
                .thenExecute(() -> helper.setBlock(POS.east(), Blocks.AIR))
                .thenWaitUntil(() -> helper.assertFalse(element.isPositionedIn(getEnergyNetwork(helper, POS)), "Removed battery is still positioned in the network"))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testBatteryExtractableAfterFilterRejectedExtraction(GameTestHelper helper) {
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        BlockEntityEnergyBattery battery = helper.getBlockEntity(POS.east(), BlockEntityEnergyBattery.class);
        battery.setEnergyStored(10_000);
        PositionedAddonsNetworkIngredientsFilter<Long> rejectExtractions = new PositionedAddonsNetworkIngredientsFilter<>(energy -> false, false, true, true);

        helper.startSequence()
                // Wait until the network has indexed the energy of the battery
                .thenWaitUntil(() -> helper.assertValueEqual(getEnergyNetwork(helper, POS).getChannel(IPositionedAddonsNetwork.DEFAULT_CHANNEL).extract(1_000, true), 1_000L, "Battery is not extractable from the network"))
                .thenExecute(() -> {
                    IEnergyNetwork network = getEnergyNetwork(helper, POS);
                    PartPos pos = network.getPositions(IPositionedAddonsNetwork.DEFAULT_CHANNEL).iterator().next();
                    INetworkIngredientsChannel<Long, Boolean> channel = network.getChannel(IPositionedAddonsNetwork.DEFAULT_CHANNEL);
                    for (boolean simulate : new boolean[]{true, false}) {
                        network.setPositionedStorageFilter(pos, rejectExtractions);
                        helper.assertValueEqual(channel.extract(1_000, simulate), 0L, "Filter did not reject the extraction");
                        network.setPositionedStorageFilter(pos, null);
                        helper.assertFalse(network.isPositionDisabled(pos), "Battery is still disabled after its filter rejected an extraction with simulate " + simulate);
                    }
                    helper.assertValueEqual(channel.extract(1_000, false), 1_000L, "Energy extracted from battery is incorrect");
                    helper.assertValueEqual(battery.getEnergyStored(), 9_000, "Energy in battery is incorrect");
                })
                .thenSucceed();
    }

}
