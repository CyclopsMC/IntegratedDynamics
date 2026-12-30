package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.RegistryEntries;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsMenrilLeaves {

    public static final String TEMPLATE_EMPTY = "empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(2, 1, 2);

    protected BlockState leaves() {
        return RegistryEntries.BLOCK_MENRIL_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 100)
    public void testMenrilLeavesDoNotSuffocate(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(POS.offset(-1, -1, -1), POS.offset(1, 2, 1))) {
            helper.setBlock(pos, leaves());
        }
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, POS);

        helper.runAfterDelay(40, () -> {
            helper.assertFalse(pig.isInWall(), "Pig is in a wall of menril leaves");
            helper.assertValueEqual(pig.getHealth(), pig.getMaxHealth(), "Pig health inside menril leaves");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 100)
    public void testMenrilLeavesDoNotConductRedstone(GameTestHelper helper) {
        helper.setBlock(POS.east(), leaves());
        helper.setBlock(POS.east(2), Blocks.REDSTONE_LAMP);
        helper.setBlock(POS.below(), Blocks.STONE);
        helper.setBlock(POS, Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.WEST));
        helper.setBlock(POS.west(), Blocks.REDSTONE_BLOCK);

        helper.runAfterDelay(20, () -> {
            helper.assertBlockProperty(POS, RepeaterBlock.POWERED, true);
            helper.assertBlockProperty(POS.east(2), RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 100)
    public void testMenrilLeavesDestroyedByPiston(GameTestHelper helper) {
        helper.setBlock(POS.east(), leaves());
        helper.setBlock(POS, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        helper.setBlock(POS.west(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.PISTON_HEAD, POS.east());
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_MENRIL_LEAVES.get(), POS.east(2));
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 100)
    public void testMenrilLeavesNotReplacedByPlacedBlock(GameTestHelper helper) {
        helper.setBlock(POS, leaves());

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(Items.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        helper.placeAt(player, itemStack, POS.below(), Direction.UP);

        helper.assertBlockPresent(RegistryEntries.BLOCK_MENRIL_LEAVES.get(), POS);
        helper.assertBlockPresent(Blocks.STONE, POS.above());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 100)
    public void testMenrilLeavesSpawnRules(GameTestHelper helper) {
        helper.setBlock(POS, leaves());
        BlockPos spawnPos = helper.absolutePos(POS.above());

        helper.assertFalse(SpawnPlacements.isSpawnPositionOk(EntityType.ZOMBIE, helper.getLevel(), spawnPos), "Zombies can spawn on menril leaves");
        helper.assertTrue(SpawnPlacements.isSpawnPositionOk(EntityType.PARROT, helper.getLevel(), spawnPos), "Parrots can not spawn on menril leaves");
        helper.succeed();
    }

}
