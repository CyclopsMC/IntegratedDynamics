package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.cyclopscore.gametest.GameTestHelpers;
import org.cyclops.integrateddynamics.RegistryEntries;

public class GameTestsMenrilLogs {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(2, 1, 2);

    protected void testSmeltsToCharcoal(GameTestHelper helper, Block log) {
        helper.setBlock(POS, Blocks.FURNACE);
        FurnaceBlockEntity furnace = helper.getBlockEntity(POS, FurnaceBlockEntity.class);
        furnace.setItem(0, new ItemStack(log));
        furnace.setItem(1, new ItemStack(Items.COAL));

        helper.succeedWhen(() -> helper.assertValueEqual(furnace.getItem(2).getItem(), Items.CHARCOAL, "Furnace did not produce charcoal"));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 300)
    public void testMenrilLogSmeltsToCharcoal(GameTestHelper helper) {
        testSmeltsToCharcoal(helper, RegistryEntries.BLOCK_MENRIL_LOG.get());
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 300)
    public void testMenrilLogFilledSmeltsToCharcoal(GameTestHelper helper) {
        testSmeltsToCharcoal(helper, RegistryEntries.BLOCK_MENRIL_LOG_FILLED.get());
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 300)
    public void testMenrilLogStrippedSmeltsToCharcoal(GameTestHelper helper) {
        testSmeltsToCharcoal(helper, RegistryEntries.BLOCK_MENRIL_LOG_STRIPPED.get());
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 300)
    public void testMenrilWoodSmeltsToCharcoal(GameTestHelper helper) {
        testSmeltsToCharcoal(helper, RegistryEntries.BLOCK_MENRIL_WOOD.get());
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 300)
    public void testMenrilWoodStrippedSmeltsToCharcoal(GameTestHelper helper) {
        testSmeltsToCharcoal(helper, RegistryEntries.BLOCK_MENRIL_WOOD_STRIPPED.get());
    }

    protected void testStripsTo(GameTestHelper helper, Block log, Block stripped) {
        helper.setBlock(POS, log);
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));

        helper.useBlock(POS, player);

        helper.assertBlockPresent(stripped, POS);
        helper.assertValueEqual(player.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue(), 1, "Axe damage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testMenrilLogStripping(GameTestHelper helper) {
        testStripsTo(helper, RegistryEntries.BLOCK_MENRIL_LOG.get(), RegistryEntries.BLOCK_MENRIL_LOG_STRIPPED.get());
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testMenrilWoodStripping(GameTestHelper helper) {
        testStripsTo(helper, RegistryEntries.BLOCK_MENRIL_WOOD.get(), RegistryEntries.BLOCK_MENRIL_WOOD_STRIPPED.get());
    }

}
