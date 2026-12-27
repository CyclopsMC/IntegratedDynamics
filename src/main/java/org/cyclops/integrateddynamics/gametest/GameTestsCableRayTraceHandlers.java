package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.function.TriFunction;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.cyclopscore.gametest.GameTestHelpers;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.block.cable.ICableRayTraceHandler;
import org.cyclops.integrateddynamics.api.evaluate.EvaluationException;
import org.cyclops.integrateddynamics.api.evaluate.variable.IValue;
import org.cyclops.integrateddynamics.api.evaluate.variable.IVariable;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.core.block.BlockRayTraceResultComponent;
import org.cyclops.integrateddynamics.core.block.cable.CableRayTraceHandlers;
import org.cyclops.integrateddynamics.core.evaluate.operator.Operators;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueObjectTypeBlock;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypeBoolean;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypes;
import org.cyclops.integrateddynamics.core.evaluate.variable.Variable;
import org.cyclops.integrateddynamics.core.helper.PartHelpers;
import org.cyclops.integrateddynamics.core.part.PartTypes;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.UnaryOperator;

public class GameTestsCableRayTraceHandlers {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";
    public static final BlockPos POS = BlockPos.ZERO.offset(2, 1, 2);

    // Handlers are global, so they only apply to the absolute positions registered by each test
    private static final Map<BlockPos, UnaryOperator<Vec3>> TRANSFORMS = Maps.newConcurrentMap();
    private static final Map<BlockPos, Vec3> TRANSLATIONS = Maps.newConcurrentMap();
    private static boolean registeredHandlers = false;

    private static synchronized void registerHandlers() {
        if (!registeredHandlers) {
            registeredHandlers = true;
            CableRayTraceHandlers.REGISTRY.register(new ICableRayTraceHandler() {
                @Override
                public boolean canHandle(BlockPos pos, @Nullable Entity entity) {
                    return TRANSFORMS.containsKey(pos);
                }

                @Override
                public Vec3 transformToBlockSpace(BlockPos pos, Entity entity, Vec3 position) {
                    return TRANSFORMS.get(pos).apply(position);
                }
            });
            CableRayTraceHandlers.REGISTRY.register(new ICableRayTraceHandler() {
                @Override
                public boolean canHandle(BlockPos pos, @Nullable Entity entity) {
                    return TRANSLATIONS.containsKey(pos);
                }

                @SuppressWarnings("deprecation")
                @Override
                public BlockRayTraceResultComponent rayTrace(BlockPos pos, @Nullable Entity entity, TriFunction<BlockPos, Entity, Vec3, BlockRayTraceResultComponent> parentRayTracer) {
                    return parentRayTracer.apply(pos, entity, TRANSLATIONS.get(pos));
                }
            });
        }
    }

    private static void placeCableWithParts(GameTestHelper helper) {
        helper.setBlock(POS, RegistryEntries.BLOCK_CABLE.value());
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.NORTH, PartTypes.DISPLAY_PANEL, new ItemStack(PartTypes.DISPLAY_PANEL.getItem()));
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(POS), Direction.EAST, PartTypes.ENTITY_READER, new ItemStack(PartTypes.ENTITY_READER.getItem()));
    }

    private static void breakLookingSouthFrom(GameTestHelper helper, Vec3 eyePos) {
        BlockPos pos = helper.absolutePos(POS);
        Player player = GameTestHelpers.makeMockPlayer(helper, GameType.SURVIVAL);
        ItemStack toolStack = new ItemStack(Items.DIAMOND_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        player.setPos(eyePos.x, eyePos.y - player.getEyeHeight(), eyePos.z);
        helper.getBlockState(POS).onDestroyedByPlayer(helper.getLevel(), pos, player, toolStack, true, helper.getLevel().getFluidState(pos));
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCableRayTraceHandlerTransformRotated(GameTestHelper helper) {
        registerHandlers();
        placeCableWithParts(helper);
        BlockPos pos = helper.absolutePos(POS);

        // Rotate the block around its center, so that its east side is seen from the north
        Vec3 center = Vec3.atCenterOf(pos);
        TRANSFORMS.put(pos, position -> {
            Vec3 offset = position.subtract(center);
            return center.add(-offset.z, offset.y, offset.x);
        });
        breakLookingSouthFrom(helper, center.add(0, 0, -1.5));
        TRANSFORMS.remove(pos);

        helper.succeedWhen(() -> {
            helper.assertTrue(PartHelpers.getPart(PartPos.of(helper.getLevel(), pos, Direction.EAST)) == null, Component.literal("Entity reader was not removed"));
            helper.assertTrue(PartHelpers.getPart(PartPos.of(helper.getLevel(), pos, Direction.NORTH)) != null, Component.literal("Display panel was removed"));
            helper.assertItemEntityPresent(PartTypes.ENTITY_READER.getItem());
            helper.assertBlockPresent(RegistryEntries.BLOCK_CABLE.value(), POS);
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCableRayTraceHandlerLegacyTranslated(GameTestHelper helper) {
        registerHandlers();
        placeCableWithParts(helper);
        BlockPos pos = helper.absolutePos(POS);

        // Let the block appear 3 blocks south of its actual position
        TRANSLATIONS.put(pos, Vec3.atLowerCornerOf(pos).add(0, 0, 3));
        breakLookingSouthFrom(helper, Vec3.atCenterOf(pos).add(0, 0, 3 - 1.5));
        TRANSLATIONS.remove(pos);

        helper.succeedWhen(() -> {
            helper.assertTrue(PartHelpers.getPart(PartPos.of(helper.getLevel(), pos, Direction.NORTH)) == null, Component.literal("Display panel was not removed"));
            helper.assertTrue(PartHelpers.getPart(PartPos.of(helper.getLevel(), pos, Direction.EAST)) != null, Component.literal("Entity reader was removed"));
            helper.assertItemEntityPresent(PartTypes.DISPLAY_PANEL.getItem());
            helper.assertBlockPresent(RegistryEntries.BLOCK_CABLE.value(), POS);
        });
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCableRayTraceHandlerOpaqueOperator(GameTestHelper helper) throws EvaluationException {
        registerHandlers();
        IVariable<?> cable = new Variable<>(ValueTypes.OBJECT_BLOCK, ValueObjectTypeBlock.ValueBlock.of(RegistryEntries.BLOCK_CABLE.value().defaultBlockState()));
        IValue result = Operators.OBJECT_BLOCK_OPAQUE.evaluate(cable);
        helper.assertValueEqual(((ValueTypeBoolean.ValueBoolean) result).getRawValue(), false, "isOpaque(cable)");
        helper.succeed();
    }
}
