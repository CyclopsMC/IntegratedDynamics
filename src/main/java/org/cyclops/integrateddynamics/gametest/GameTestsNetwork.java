package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.cyclops.cyclopscore.client.particle.ParticleBlurData;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.cyclopscore.datastructure.Wrapper;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.cyclopscore.gametest.GameTestHelpers;
import org.cyclops.cyclopscore.helper.IModHelpers;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.network.INetwork;
import org.cyclops.integrateddynamics.api.network.INetworkElement;
import org.cyclops.integrateddynamics.api.network.IPositionedNetworkElement;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.path.ISidedPathElement;
import org.cyclops.integrateddynamics.api.path.SidedPathElementParams;
import org.cyclops.integrateddynamics.capability.path.PathElementPosition;
import org.cyclops.integrateddynamics.capability.path.SidedPathElement;
import org.cyclops.integrateddynamics.core.blockentity.BlockEntityMultipartTicking;
import org.cyclops.integrateddynamics.core.helper.CableHelpers;
import org.cyclops.integrateddynamics.core.helper.NetworkHelpers;
import org.cyclops.integrateddynamics.core.helper.PartHelpers;
import org.cyclops.integrateddynamics.core.network.Network;
import org.cyclops.integrateddynamics.core.network.NetworkParams;
import org.cyclops.integrateddynamics.core.network.PartNetworkElement;
import org.cyclops.integrateddynamics.core.part.PartTypes;
import org.cyclops.integrateddynamics.core.persist.world.NetworkWorldStorage;
import org.cyclops.integrateddynamics.core.test.TestHelpers;
import org.cyclops.integrateddynamics.part.PartTypeConnector;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public class GameTestsNetwork {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(1, 1, 1);

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkSingle(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.south().east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south().east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.EAST, Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south().east())),
                    Sets.newHashSet(Direction.WEST, Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkSingleByPlayer(GameTestHelper helper) {
        // Place cables as player
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.BLOCK_CABLE.value(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);

        helper.placeAt(player, itemStack, POS.south(), Direction.NORTH);
        helper.placeAt(player, itemStack, POS.south().south(), Direction.NORTH);
        helper.placeAt(player, itemStack, POS.south().east(), Direction.NORTH);
        helper.placeAt(player, itemStack, POS.south().south().east(), Direction.NORTH);

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south().east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.EAST, Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south().east())),
                    Sets.newHashSet(Direction.WEST, Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwo(GameTestHelper helper) {
        // Player two networks with empty space inbetween
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(4, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(4, 0, 0)), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of disconnected cables are equal"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(4, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoDisconnectedByWrench(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))).add(0.25, -1.5, -0.5));
        helper.getBlockState(POS.offset(1, 0, 0)).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))),
                        Direction.NORTH,
                        helper.absolutePos(POS.offset(1, 0, 0)),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of wrench-disconnected cables are equal"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0))),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoDisconnectedByWrenchOffhand(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.OFF_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))).add(0.25, -1.5, -0.5));
        helper.getBlockState(POS.offset(1, 0, 0)).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.OFF_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))),
                        Direction.NORTH,
                        helper.absolutePos(POS.offset(1, 0, 0)),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of wrench-disconnected cables are equal"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0))),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoDisconnectedAndReconnectedByWrench(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))).add(0.25, -1.5, -0.5));
        helper.getBlockState(POS.offset(1, 0, 0)).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))),
                        Direction.NORTH,
                        helper.absolutePos(POS.offset(1, 0, 0)),
                        false)
        );

        // And reconnect them using the wrench
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))).add(0.25, -1.5, 0));
        player.setYRot(90);
        helper.getLevel().sendParticles(new ParticleBlurData(1, 1, 1, 1, 100), player.position().x, player.position().y + player.getEyeHeight(), player.position().z, 10, 0, 0, 0, 0); // TODO: for debugging
        helper.getBlockState(POS.offset(1, 0, 0)).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))),
                        Direction.EAST,
                        helper.absolutePos(POS.offset(1, 0, 0)),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of wrench-reconnected cables are equal"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(Direction.WEST, Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0))),
                    Sets.newHashSet(Direction.WEST, Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoRemoved(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And remove one cable
        helper.destroyBlock(POS.offset(1, 0, 0));

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            Optional<INetwork> network2 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 != network3, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2.isEmpty(), Component.literal("Network of removed cable is not empty"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0))),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityNotPresent(RegistryEntries.ITEM_CABLE.get());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoRemovedWithoutBlockEntity(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And remove one cable the way contraption mods such as Create do:
        // the block entity is removed before the block is set to air.
        BlockPos removedPos = helper.absolutePos(POS.offset(1, 0, 0));
        helper.getLevel().removeBlockEntity(removedPos);
        helper.getLevel().setBlock(removedPos, Blocks.AIR.defaultBlockState(),
                Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE
                        | Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 != network3, "Networks of disconnected cables are equal");
            helper.assertTrue(network3 == network4, "Networks of connected cables are not equal");

            // The removed position must not be left behind in any network
            ISidedPathElement removedPathElement = SidedPathElement
                    .of(new PathElementPosition(DimPos.of(helper.getLevel(), removedPos)), null);
            for (INetwork network : NetworkWorldStorage.Access.getInstance(IntegratedDynamics._instance).get().getNetworks()) {
                helper.assertFalse(network.containsSidedPathElement(removedPathElement),
                        "Removed cable is still present in a network");
            }
        });
    }

    /**
     * Remove a block the way contraption mods such as Create do:
     * the block entity is removed before the block is set to air.
     */
    private static void removeBlockEntityAndBlock(GameTestHelper helper, BlockPos pos) {
        BlockPos absolutePos = helper.absolutePos(pos);
        helper.getLevel().removeBlockEntity(absolutePos);
        helper.getLevel().setBlock(absolutePos, Blocks.AIR.defaultBlockState(),
                Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE
                        | Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
    }

    private static void placeCableWithPart(GameTestHelper helper, BlockPos pos, int priority) {
        helper.setBlock(pos, RegistryEntries.BLOCK_CABLE.value());
        BlockPos absolutePos = helper.absolutePos(pos);
        PartHelpers.addPart(helper.getLevel(), absolutePos, Direction.NORTH, PartTypes.REDSTONE_WRITER,
                new ItemStack(PartTypes.REDSTONE_WRITER.getItem()));
        PartNetworkElement<?, ?> element = new PartNetworkElement<>(PartTypes.REDSTONE_WRITER,
                PartPos.of(helper.getLevel(), absolutePos, Direction.NORTH));
        NetworkHelpers.getNetworkChecked(helper.getLevel(), absolutePos, null).setPriorityAndChannel(element, priority, 0);
    }

    private static void assertNoElementsAt(GameTestHelper helper, INetwork network, BlockPos pos) {
        DimPos dimPos = DimPos.of(helper.getLevel(), helper.absolutePos(pos));
        for (INetworkElement element : network.getElements()) {
            helper.assertFalse(element instanceof IPositionedNetworkElement positioned && positioned.getPosition().equals(dimPos),
                    "Element of removed cable is still present in its network");
        }
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkPartsRemovedWithoutBlockEntity(GameTestHelper helper) {
        placeCableWithPart(helper, POS, 0);
        placeCableWithPart(helper, POS.east(), 5);
        INetwork network = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);

        removeBlockEntityAndBlock(helper, POS.east());
        removeBlockEntityAndBlock(helper, POS);

        // Wait a few ticks, because the emptied network is killed in the next tick
        helper.runAfterDelay(5, () -> {
            assertNoElementsAt(helper, network, POS);
            assertNoElementsAt(helper, network, POS.east());
            // This throws if the part network still refers to a removed part
            helper.assertFalse(NetworkHelpers.getPartNetworkChecked(network).hasVariableFacade(0), "Network still has variables");
            helper.assertTrue(network.isKilled(), "Network was not killed");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkPartWithPriorityRemoved(GameTestHelper helper) {
        placeCableWithPart(helper, POS, 0);
        placeCableWithPart(helper, POS.east(), 5);
        INetwork network = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);

        helper.getLevel().destroyBlock(helper.absolutePos(POS.east()), false);

        // Wait a few ticks, because the emptied network is killed in the next tick
        helper.runAfterDelay(5, () -> {
            assertNoElementsAt(helper, network, POS.east());
            helper.assertTrue(network.isKilled(), "Network was not killed");
            helper.assertValueEqual(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null).getElements().size(),
                    1, "Remaining network has an invalid amount of elements");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoRemovedByWrench(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And remove one cable using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove cable!
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))).add(0.25, -1.5, -0.5));
        helper.getBlockState(POS.offset(1, 0, 0)).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))),
                        Direction.NORTH,
                        helper.absolutePos(POS.offset(1, 0, 0)),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            Optional<INetwork> network2 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 != network3, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2.isEmpty(), Component.literal("Network of removed cable is not empty"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0))),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.ITEM_CABLE.get());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkTwoRemovedByWrenchOffand(GameTestHelper helper) {
        // Place two networks directly next to each other
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(1, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(2, 0, 0), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.offset(3, 0, 0), RegistryEntries.BLOCK_CABLE.value());

        // And remove one cable using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove cable!
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.OFF_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))).add(0.25, -1.5, -0.5));
        helper.getBlockState(POS.offset(1, 0, 0)).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.OFF_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.offset(1, 0, 0))),
                        Direction.NORTH,
                        helper.absolutePos(POS.offset(1, 0, 0)),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            Optional<INetwork> network2 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0)), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0)), null);
            INetwork network4 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0)), null);
            helper.assertTrue(network1 != network3, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2.isEmpty(), Component.literal("Network of removed cable is not empty"));
            helper.assertTrue(network3 == network4, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(1, 0, 0))),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(2, 0, 0))),
                    Sets.newHashSet(Direction.EAST),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.offset(3, 0, 0))),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.ITEM_CABLE.get());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCableWithLever(GameTestHelper helper) {
        // Place cable
        helper.setBlock(POS.offset(1, 0, 1), RegistryEntries.BLOCK_CABLE.value());

        // Attempt to place lever as player
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(Items.LEVER);
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        helper.placeAt(player, itemStack, POS.offset(1, 0, 1).south(), Direction.NORTH);

        helper.succeedWhen(() -> {
            helper.assertValueEqual(player.getItemInHand(InteractionHand.MAIN_HAND).getItem(), Items.LEVER, Component.literal("Item hand is incorrect"));
            helper.assertBlockNotPresent(Blocks.LEVER, POS.offset(1, 0, 1).north());
        });
    }

    /* ----- Variable store ----- */

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkVariableStoreSingle(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_VARIABLE_STORE.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkVariableStoreSingleAfterwards(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Place variable store afterwards
        helper.setBlock(POS, RegistryEntries.BLOCK_VARIABLE_STORE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkVariableStoreDisconnectByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_VARIABLE_STORE.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.east())).add(-0.25, -1.5, -0.5));
        helper.getBlockState(POS.east()).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.east())),
                        Direction.NORTH,
                        helper.absolutePos(POS.east()),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkVariableStoreBreakByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_VARIABLE_STORE.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove store!
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RegistryEntries.ITEM_WRENCH.value()));
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).useItemOn(player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS)),
                        Direction.SOUTH,
                        helper.absolutePos(POS),
                        false)
        );

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_VARIABLE_STORE.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkVariableStoreBreakByPickaxe(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_VARIABLE_STORE.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(POS), player, toolStack, true, helper.getLevel().getFluidState(helper.absolutePos(POS)));

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkVariableStoreBreakByTnt(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_VARIABLE_STORE.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Destroy with TNT
        helper.setBlock(POS.above(), Blocks.TNT);
        helper.setBlock(POS.above().above(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_VARIABLE_STORE.get().asItem());
        });
    }

    /* ----- Coal Generator ----- */

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCoalGeneratorSingle(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_COAL_GENERATOR.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCoalGeneratorSingleAfterwards(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Place variable store afterwards
        helper.setBlock(POS, RegistryEntries.BLOCK_COAL_GENERATOR.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCoalGeneratorDisconnectByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_COAL_GENERATOR.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.east())).add(-0.25, -1.5, -0.5));
        helper.getBlockState(POS.east()).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.east())),
                        Direction.NORTH,
                        helper.absolutePos(POS.east()),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCoalGeneratorBreakByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_COAL_GENERATOR.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove store!
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RegistryEntries.ITEM_WRENCH.value()));
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).useItemOn(player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS)),
                        Direction.SOUTH,
                        helper.absolutePos(POS),
                        false)
        );

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_COAL_GENERATOR.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCoalGeneratorBreakByPickaxe(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_COAL_GENERATOR.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(POS), player, toolStack, true, helper.getLevel().getFluidState(helper.absolutePos(POS)));

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkCoalGeneratorBreakByTnt(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_COAL_GENERATOR.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Destroy with TNT
        helper.setBlock(POS.above(), Blocks.TNT);
        helper.setBlock(POS.above().above(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_COAL_GENERATOR.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_COAL_GENERATOR.get().asItem());
        });
    }

    /* ----- Energy Battery ----- */

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkEnergyBatterySingle(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkEnergyBatterySingleAfterwards(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Place variable store afterwards
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkEnergyBatteryDisconnectByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.east())).add(-0.25, -1.5, -0.5));
        helper.getBlockState(POS.east()).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.east())),
                        Direction.NORTH,
                        helper.absolutePos(POS.east()),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkEnergyBatteryBreakByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove store!
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RegistryEntries.ITEM_WRENCH.value()));
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).useItemOn(new ItemStack(RegistryEntries.ITEM_WRENCH.value()), helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS)),
                        Direction.SOUTH,
                        helper.absolutePos(POS),
                        false)
        );

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_ENERGY_BATTERY.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_ENERGY_BATTERY.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkEnergyBatteryBreakByPickaxe(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(POS), player, toolStack, true, helper.getLevel().getFluidState(helper.absolutePos(POS)));

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkEnergyBatteryBreakByTnt(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_ENERGY_BATTERY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Destroy with TNT
        helper.setBlock(POS.above(), Blocks.TNT);
        helper.setBlock(POS.above().above(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_ENERGY_BATTERY.get().asItem());
        });
    }

    /* ----- Delayer ----- */

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkDelayerSingle(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_DELAY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkDelayerSingleAfterwards(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Place variable store afterwards
        helper.setBlock(POS, RegistryEntries.BLOCK_DELAY.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkDelayerDisconnectByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_DELAY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.east())).add(-0.25, -1.5, -0.5));
        helper.getBlockState(POS.east()).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.east())),
                        Direction.NORTH,
                        helper.absolutePos(POS.east()),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkDelayerBreakByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_DELAY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove store!
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RegistryEntries.ITEM_WRENCH.value()));
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).useItemOn(player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS)),
                        Direction.SOUTH,
                        helper.absolutePos(POS),
                        false)
        );

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_DELAY.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_DELAY.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkDelayerBreakByPickaxe(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_DELAY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(POS), player, toolStack, true, helper.getLevel().getFluidState(helper.absolutePos(POS)));

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_DELAY.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkDelayerBreakByTnt(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_DELAY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Destroy with TNT
        helper.setBlock(POS.above(), Blocks.TNT);
        helper.setBlock(POS.above().above(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_VARIABLE_STORE.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_DELAY.get().asItem());
        });
    }

    /* ----- Materializer ----- */

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMaterializerSingle(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_MATERIALIZER.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMaterializerSingleAfterwards(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Place variable store afterwards
        helper.setBlock(POS, RegistryEntries.BLOCK_MATERIALIZER.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMaterializerDisconnectByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_MATERIALIZER.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.east())).add(-0.25, -1.5, -0.5));
        helper.getBlockState(POS.east()).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.east())),
                        Direction.NORTH,
                        helper.absolutePos(POS.east()),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMaterializerBreakByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_MATERIALIZER.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove store!
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RegistryEntries.ITEM_WRENCH.value()));
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).useItemOn(player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS)),
                        Direction.SOUTH,
                        helper.absolutePos(POS),
                        false)
        );

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_MATERIALIZER.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_MATERIALIZER.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMaterializerBreakByPickaxe(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_MATERIALIZER.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(POS), player, toolStack, true, helper.getLevel().getFluidState(helper.absolutePos(POS)));

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_MATERIALIZER.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMaterializerBreakByTnt(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_MATERIALIZER.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Destroy with TNT
        helper.setBlock(POS.above(), Blocks.TNT);
        helper.setBlock(POS.above().above(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_MATERIALIZER.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_MATERIALIZER.get().asItem());
        });
    }

    /* ----- Proxy ----- */

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkProxySingle(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_PROXY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkProxySingleAfterwards(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Place variable store afterwards
        helper.setBlock(POS, RegistryEntries.BLOCK_PROXY.value());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 == network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.EAST, Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(Direction.WEST),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkProxyDisconnectByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_PROXY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // And disconnect them using the wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_WRENCH.value());
        player.setItemInHand(InteractionHand.MAIN_HAND, itemStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.east())).add(-0.25, -1.5, -0.5));
        helper.getBlockState(POS.east()).useItemOn(itemStack, helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS.east())),
                        Direction.NORTH,
                        helper.absolutePos(POS.east()),
                        false)
        );

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(Direction.SOUTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(Direction.NORTH),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkProxyBreakByWrench(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_PROXY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        player.setShiftKeyDown(true); // To remove store!
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RegistryEntries.ITEM_WRENCH.value()));
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).useItemOn(player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel(), player,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(
                        Vec3.atCenterOf(helper.absolutePos(POS)),
                        Direction.SOUTH,
                        helper.absolutePos(POS),
                        false)
        );

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_PROXY.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_PROXY.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkProxyBreakByPickaxe(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_PROXY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Break variable store with wrench
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(POS)));
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), helper.absolutePos(POS), player, toolStack, true, helper.getLevel().getFluidState(helper.absolutePos(POS)));

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_PROXY.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south()), null);
            INetwork network3 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));
            helper.assertTrue(network2 != network3, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.east())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkProxyBreakByTnt(GameTestHelper helper) {
        // Place variable store and cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_PROXY.value());
        helper.setBlock(POS.south(), RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        // Destroy with TNT
        helper.setBlock(POS.above(), Blocks.TNT);
        helper.setBlock(POS.above().above(), Blocks.REDSTONE_BLOCK);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(RegistryEntries.BLOCK_PROXY.value(), POS);

            Optional<INetwork> network1 = NetworkHelpers.getNetwork(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(network1.isEmpty(), Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );

            helper.assertItemEntityPresent(RegistryEntries.BLOCK_PROXY.get().asItem());
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMonodirectional(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.south().south().south(), RegistryEntries.BLOCK_CABLE.value());

        // Place monodirectional connectors
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.SOUTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS.south().south().south()), Direction.NORTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south().south().south()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south().south().south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMonodirectionalUnconnected(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.south().south().south().east(), RegistryEntries.BLOCK_CABLE.value());

        // Place monodirectional connectors
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.SOUTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS.south().south().south().east()), Direction.NORTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south().south().south().east()), null);
            helper.assertFalse(network1 == network2, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south().south().south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 200)
    public void testNetworkMonodirectionalUnboundNotSearchingOnNetworkChange(GameTestHelper helper) {
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.WEST, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));

        // Outside of the test area, within the range of the connector
        BlockPos farPos = helper.absolutePos(POS).relative(Direction.WEST, 500);
        int farChunkX = SectionPos.blockToSectionCoord(farPos.getX());
        int farChunkZ = SectionPos.blockToSectionCoord(farPos.getZ());
        helper.assertTrue(helper.getLevel().getChunkSource().hasChunk(farChunkX, farChunkZ), Component.literal("Placing the connector did not look for a target"));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(helper.getLevel().getChunkSource().hasChunk(farChunkX, farChunkZ), Component.literal("Chunk in front of the connector is still loaded")))
                .thenExecute(() -> {
                    helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());
                    helper.assertTrue(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null) == NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.east()), null), Component.literal("Cables are not in the same network"));
                    helper.assertFalse(helper.getLevel().getChunkSource().hasChunk(farChunkX, farChunkZ), Component.literal("Changing the network looked for a target again"));
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkMonodirectionalReconnectsAfterTargetRemoved(GameTestHelper helper) {
        BlockPos posMiddle = POS.south().south().south();
        BlockPos posFar = posMiddle.south().south().south();
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(posMiddle, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(posFar, RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.SOUTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(posMiddle), Direction.NORTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(posFar), Direction.NORTH, PartTypes.CONNECTOR_MONO, new ItemStack(PartTypes.CONNECTOR_MONO.getItem()));
        helper.assertTrue(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null) == NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(posMiddle), null), Component.literal("Nearest connectors are not connected"));
        helper.assertFalse(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null) == NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(posFar), null), Component.literal("Far connector is connected while the nearest one is present"));

        PartHelpers.removePart(helper.getLevel(), helper.absolutePos(posMiddle), Direction.NORTH, null, false, false, false);

        helper.succeedWhen(() -> helper.assertTrue(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null) == NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(posFar), null), Component.literal("Connector did not connect to the next one after its target was removed")));
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkOmnidirectional(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.south().south().south().east(), RegistryEntries.BLOCK_CABLE.value());

        // Place omnidirectional connectors
        ItemStack omniDirectionalConnector = new ItemStack(PartTypes.CONNECTOR_OMNI.getItem());
        omniDirectionalConnector.set(RegistryEntries.DATACOMPONENT_OMNIDIRECTIONAL_GROUP, 1);
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.SOUTH, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector.copy());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS.south().south().south().east()), Direction.NORTH, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector.copy());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south().south().south().east()), null);
            helper.assertTrue(network1 == network2, Component.literal("Networks of connected cables are not equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south().south().south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkOmnidirectionalUnconnected(GameTestHelper helper) {
        // Place cables directly
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.south().south().south().east(), RegistryEntries.BLOCK_CABLE.value());

        // Place omnidirectional connectors
        ItemStack omniDirectionalConnector1 = new ItemStack(PartTypes.CONNECTOR_OMNI.getItem());
        omniDirectionalConnector1.set(RegistryEntries.DATACOMPONENT_OMNIDIRECTIONAL_GROUP, 1);
        ItemStack omniDirectionalConnector2 = new ItemStack(PartTypes.CONNECTOR_OMNI.getItem());
        omniDirectionalConnector2.set(RegistryEntries.DATACOMPONENT_OMNIDIRECTIONAL_GROUP, 2);
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.SOUTH, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector1.copy());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS.south().south().south().east()), Direction.NORTH, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector2.copy());

        helper.succeedWhen(() -> {
            INetwork network1 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            INetwork network2 = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS.south().south().south().east()), null);
            helper.assertFalse(network1 == network2, Component.literal("Networks of connected cables are equal"));

            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS)),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
            helper.assertValueEqual(
                    CableHelpers.getExternallyConnectedCables(helper.getLevel(), helper.absolutePos(POS.south().south().south())),
                    Sets.newHashSet(),
                    Component.literal("Connected cables are invalid")
            );
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkChangedWithUnlinkedPosition(GameTestHelper helper) {
        // Place a row of cables, with a part on the last one
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS.east()), Direction.UP, PartTypes.REDSTONE_WRITER, new ItemStack(PartTypes.REDSTONE_WRITER.getItem()));

        helper.runAfterDelay(20, () -> {
            INetwork networkOld = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);

            // Simulate loading the last cable from disk, where the network is not yet attached
            BlockEntityMultipartTicking blockEntity = IModHelpers.get().getBlockEntityHelpers().get(helper.getLevel(), helper.absolutePos(POS.east()), BlockEntityMultipartTicking.class).orElseThrow();
            blockEntity.getNetworkCarrier().setNetwork(null);

            // Change the network before the last cable was revalidated
            helper.setBlock(POS.west(), RegistryEntries.BLOCK_CABLE.value());

            INetwork networkNew = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            helper.assertTrue(networkNew != networkOld, Component.literal("Network was not recreated"));
            helper.assertTrue(blockEntity.getNetwork() == networkNew, Component.literal("Unlinked cable is not in the new network"));
            assertInSingleNetwork(helper, helper.getLevel(), helper.absolutePos(POS.east()));
            helper.assertValueEqual(networkOld.getCablesCount(), 0, Component.literal("Old network still has cables"));
            helper.assertTrue(networkOld.getElements().isEmpty(), Component.literal("Old network still has elements"));

            // The emptied network is removed in its next tick
            helper.runAfterDelay(1, () -> {
                assertNetworkRemoved(helper, networkOld);
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 400)
    public void testNetworkOmnidirectionalChangedWhileChunkUnloaded(GameTestHelper helper) {
        testNetworkOmnidirectionalChangedWhileChunkUnloaded(helper, helper.getLevel(), 10001);
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 400)
    public void testNetworkOmnidirectionalChangedWhileChunkUnloadedOtherDimension(GameTestHelper helper) {
        testNetworkOmnidirectionalChangedWhileChunkUnloaded(helper, helper.getLevel().getServer().getLevel(Level.END), 10002);
    }

    protected void testNetworkOmnidirectionalChangedWhileChunkUnloaded(GameTestHelper helper, ServerLevel levelFar, int group) {
        // A position in a chunk that is only loaded when we force it
        BlockPos posFar = helper.absolutePos(POS).offset(10000, 100, 0);
        ChunkPos chunkFar = ChunkPos.containing(posFar);
        levelFar.setChunkForced(chunkFar.x(), chunkFar.z(), true);

        // Connect a cable here with a cable in the far chunk using omnidirectional connectors
        ItemStack omniDirectionalConnector = new ItemStack(PartTypes.CONNECTOR_OMNI.getItem());
        omniDirectionalConnector.set(RegistryEntries.DATACOMPONENT_OMNIDIRECTIONAL_GROUP, group);
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.UP, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector.copy());
        levelFar.setBlock(posFar, RegistryEntries.BLOCK_CABLE.value().defaultBlockState(), 3);
        PartHelpers.addPart(levelFar, posFar, Direction.UP, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector.copy());
        PartHelpers.addPart(levelFar, posFar, Direction.WEST, PartTypes.REDSTONE_WRITER, new ItemStack(PartTypes.REDSTONE_WRITER.getItem()));

        Wrapper<BlockEntityMultipartTicking> blockEntityFar = new Wrapper<>();
        Wrapper<INetwork> networkOld = new Wrapper<>();
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    networkOld.set(NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null));
                    blockEntityFar.set(IModHelpers.get().getBlockEntityHelpers().get(levelFar, posFar, BlockEntityMultipartTicking.class).orElseThrow());
                    helper.assertTrue(blockEntityFar.get().getNetwork() == NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null), Component.literal("Far cable is not connected"));

                    // Unload the far chunk
                    levelFar.setChunkForced(chunkFar.x(), chunkFar.z(), false);
                })
                .thenWaitUntil(() -> {
                    driveChunkUnloads(levelFar);
                    helper.assertTrue(blockEntityFar.get().isRemoved(), Component.literal("Far chunk was not unloaded"));
                })
                .thenExecute(() -> {
                    // Change the network while the far chunk is unloaded, which briefly loads that chunk to look for the far cable
                    helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());
                    blockEntityFar.set(IModHelpers.get().getBlockEntityHelpers().get(levelFar, posFar, BlockEntityMultipartTicking.class).orElseThrow());
                })
                .thenWaitUntil(() -> {
                    driveChunkUnloads(levelFar);
                    helper.assertTrue(blockEntityFar.get().isRemoved(), Component.literal("Far chunk was not unloaded again"));
                })
                .thenExecute(() -> levelFar.setChunkForced(chunkFar.x(), chunkFar.z(), true))
                .thenIdle(5)
                .thenExecute(() -> {
                    INetwork network = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
                    helper.assertTrue(NetworkHelpers.getNetworkChecked(levelFar, posFar, null) == network, Component.literal("Far cable is not connected after its chunk was loaded again"));
                    assertInSingleNetwork(helper, levelFar, posFar);
                    assertNetworkRemoved(helper, networkOld.get());

                    // Clean up the far chunk
                    levelFar.setBlock(posFar, Blocks.AIR.defaultBlockState(), 3);
                    levelFar.setChunkForced(chunkFar.x(), chunkFar.z(), false);
                })
                .thenSucceed();
    }

    /**
     * Vanilla only processes queued chunk unloads while the server tick has time left,
     * so on an overloaded server chunks may never unload within the test timeout.
     */
    protected static void driveChunkUnloads(ServerLevel level) {
        level.getChunkSource().tick(() -> true, false);
    }

    /**
     * Assert that the cable and all parts at the given position are only in the network that the cable refers to,
     * and that the parts are valid in it.
     */
    protected static void assertInSingleNetwork(GameTestHelper helper, Level level, BlockPos pos) {
        INetwork network = NetworkHelpers.getNetworkChecked(level, pos, null);
        ISidedPathElement pathElement = SidedPathElement.of(new PathElementPosition(DimPos.of(level, pos)), null);
        Collection<INetworkElement> elements = NetworkHelpers.getNetworkElementProvider(level, pos, null).orElseThrow().createNetworkElements(level, pos);
        for (INetwork networkOther : NetworkWorldStorage.Access.getInstance(IntegratedDynamics._instance).get().getNetworks()) {
            if (networkOther != network) {
                helper.assertFalse(networkOther.containsSidedPathElement(pathElement), Component.literal("Cable is in another network"));
                for (INetworkElement element : elements) {
                    helper.assertFalse(networkOther.getElements().stream().anyMatch(element::equals), Component.literal("Part is in another network"));
                }
            }
        }
        helper.assertTrue(network.containsSidedPathElement(pathElement), Component.literal("Cable is not in its network"));
        for (INetworkElement element : elements) {
            helper.assertTrue(network.getElements().contains(element), Component.literal("Part is not in its network"));
            helper.assertTrue(network.isValid(element), Component.literal("Part is not valid in its network"));
        }
    }

    /**
     * Assert that the given network is not stored anymore.
     */
    protected static void assertNetworkRemoved(GameTestHelper helper, INetwork network) {
        helper.assertTrue(NetworkWorldStorage.Access.getInstance(IntegratedDynamics._instance).get().getNetworks().stream().noneMatch(other -> other == network), Component.literal("Emptied network was not removed"));
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkRevalidateAllPartsAtPosition(GameTestHelper helper) {
        // Place a cable with two parts
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        ItemStack omniDirectionalConnector = new ItemStack(PartTypes.CONNECTOR_OMNI.getItem());
        omniDirectionalConnector.set(RegistryEntries.DATACOMPONENT_OMNIDIRECTIONAL_GROUP, 1);
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.DOWN, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector.copy());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.UP, PartTypes.CONNECTOR_OMNI, omniDirectionalConnector.copy());
        PartPos posDown = PartPos.of(helper.getLevel(), helper.absolutePos(POS), Direction.DOWN);
        PartPos posUp = PartPos.of(helper.getLevel(), helper.absolutePos(POS), Direction.UP);

        helper.runAfterDelay(20, () -> {
            INetwork network = NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);

            // Simulate loading the cable from disk, which creates new part states that are not attached to the network yet
            BlockEntityMultipartTicking blockEntity = IModHelpers.get().getBlockEntityHelpers().get(helper.getLevel(), helper.absolutePos(POS), BlockEntityMultipartTicking.class).orElseThrow();
            HolderLookup.Provider provider = helper.getLevel().registryAccess();
            CompoundTag tag = TestHelpers.serialize(blockEntity.getPartContainer()::toValueOutput, provider);
            TestHelpers.deserialize(tag, valueInput -> {
                blockEntity.getPartContainer().fromValueInput(valueInput);
                return null;
            }, provider);
            blockEntity.getNetworkCarrier().setNetwork(null);
            helper.assertTrue(((PartTypeConnector.State<?>) PartHelpers.getPart(posUp).getState()).getPosition() == null, "Part state was not recreated");

            // The network lazily revalidates the first updatable part at this position, which links the cable to the network
            new PartNetworkElement<>(PartTypes.CONNECTOR_OMNI, posDown).revalidate(network);
            helper.assertTrue(blockEntity.getNetwork() == network, "Network was not revalidated");

            // The other part at this position must also be attached to the network again
            helper.assertTrue(((PartTypeConnector.State<?>) PartHelpers.getPart(posDown).getState()).getPosition() != null, "First part was not attached to the network");
            helper.assertTrue(((PartTypeConnector.State<?>) PartHelpers.getPart(posUp).getState()).getPosition() != null, "Second part was not attached to the network");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkStorageLoadRemovesDuplicateSnapshots(GameTestHelper helper) {
        NetworkParams paramsA = new NetworkParams(List.of(), false);
        NetworkParams paramsB = new NetworkParams(List.of(), true);
        NetworkWorldStorage storage = new NetworkWorldStorage(List.of(paramsA, paramsB, paramsA, paramsA));
        helper.assertValueEqual(storage.getNetworkParams(), List.of(paramsA, paramsB), Component.literal("Duplicate network snapshots were loaded"));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkStorageSaveReplacesSnapshot(GameTestHelper helper) {
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        helper.setBlock(POS.east(), RegistryEntries.BLOCK_CABLE.value());

        helper.runAfterDelay(20, () -> {
            Network network = (Network) NetworkHelpers.getNetworkChecked(helper.getLevel(), helper.absolutePos(POS), null);
            NetworkParams params = network.toParams();
            helper.assertValueEqual(params.pathElements().size(), 2, Component.literal("Network snapshot has an invalid size"));

            // Simulate a world that saved an older snapshot of this network when it only had one cable
            NetworkParams staleParams = new NetworkParams(params.pathElements().subList(0, 1), false);
            NetworkWorldStorage storage = new NetworkWorldStorage(List.of(staleParams));
            storage.addNewNetwork(network);

            // Repeated saves must keep a single up-to-date snapshot
            storage.beforeSave();
            storage.beforeSave();
            helper.assertValueEqual(storage.getNetworkParams(), List.of(params), Component.literal("Saved network snapshots are invalid"));

            // Removed networks must not be saved anymore
            storage.removeInvalidatedNetwork(network);
            storage.beforeSave();
            helper.assertValueEqual(storage.getNetworkParams(), List.of(), Component.literal("Removed network was saved"));
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testNetworkStorageSavePreservesNetworkPendingLoad(GameTestHelper helper) {
        SidedPathElementParams pathElement = new SidedPathElementParams(helper.getLevel().dimension().identifier().toString(), helper.absolutePos(POS), Optional.empty());
        NetworkParams params = new NetworkParams(List.of(pathElement), true);
        NetworkWorldStorage storage = new NetworkWorldStorage(List.of(params));

        // A loaded network that did not tick yet, as with a server stopping right after starting
        Network network = new Network();
        network.fromParams(params);
        storage.addNewNetwork(network);

        storage.beforeSave();
        helper.assertValueEqual(storage.getNetworkParams(), List.of(params), Component.literal("Snapshot of a network pending load was lost"));
        helper.succeed();
    }

}
