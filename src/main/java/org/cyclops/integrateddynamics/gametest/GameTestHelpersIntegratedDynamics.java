package org.cyclops.integrateddynamics.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.tuple.Pair;
import org.cyclops.cyclopscore.inventory.SimpleInventory;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.RegistryEntries;
import org.cyclops.integrateddynamics.api.evaluate.EvaluationException;
import org.cyclops.integrateddynamics.api.evaluate.expression.tree.Expression;
import org.cyclops.integrateddynamics.api.evaluate.operator.IOperator;
import org.cyclops.integrateddynamics.api.evaluate.variable.IValue;
import org.cyclops.integrateddynamics.api.evaluate.variable.IValueType;
import org.cyclops.integrateddynamics.api.evaluate.variable.IVariable;
import org.cyclops.integrateddynamics.api.evaluate.variable.ValueDeseralizationContext;
import org.cyclops.integrateddynamics.api.item.IAspectVariableFacade;
import org.cyclops.integrateddynamics.api.item.IVariableFacade;
import org.cyclops.integrateddynamics.api.item.IVariableFacadeHandlerRegistry;
import org.cyclops.integrateddynamics.api.part.IPartState;
import org.cyclops.integrateddynamics.api.part.IPartType;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PartTarget;
import org.cyclops.integrateddynamics.api.part.aspect.IAspect;
import org.cyclops.integrateddynamics.api.part.aspect.IAspectRead;
import org.cyclops.integrateddynamics.api.part.aspect.IAspectVariable;
import org.cyclops.integrateddynamics.api.part.aspect.IAspectWrite;
import org.cyclops.integrateddynamics.api.part.aspect.property.IAspectProperties;
import org.cyclops.integrateddynamics.api.part.aspect.property.IAspectPropertyTypeInstance;
import org.cyclops.integrateddynamics.api.part.read.IPartStateReader;
import org.cyclops.integrateddynamics.api.part.read.IPartTypeReader;
import org.cyclops.integrateddynamics.api.part.write.IPartStateWriter;
import org.cyclops.integrateddynamics.api.part.write.IPartTypeWriter;
import org.cyclops.integrateddynamics.core.evaluate.ExpressionVariableFacadeHandler;
import org.cyclops.integrateddynamics.core.evaluate.operator.Operators;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypeOperator;
import org.cyclops.integrateddynamics.core.evaluate.variable.ValueTypes;
import org.cyclops.integrateddynamics.core.evaluate.variable.Variable;
import org.cyclops.integrateddynamics.core.helper.PartHelpers;
import org.cyclops.integrateddynamics.core.item.AspectVariableFacade;
import org.cyclops.integrateddynamics.core.logicprogrammer.OperatorLPElement;
import org.cyclops.integrateddynamics.core.logicprogrammer.ValueTypeLPElementBase;
import org.cyclops.integrateddynamics.core.part.PartStateAspectVariablesHandler;
import org.cyclops.integrateddynamics.part.PartTypePanelDisplay;
import org.cyclops.integrateddynamics.part.aspect.Aspects;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * @author rubensworks
 */
public class GameTestHelpersIntegratedDynamics {

    public static Player makeMockPlayer(GameTestHelper helper, GameType gameType) {
        Player player = helper.makeMockPlayer(gameType);
        // Living entities spawn with a random yaw, which breaks ray traces from the player
        player.setYRot(0);
        player.setXRot(0);
        return player;
    }

    public static void assertValueEqual(GameTestHelper helper, IValue value1, IValue value2) {
        if (!Objects.equals(value1, value2)) {
            throw new GameTestAssertException(Component.literal(String.format("Value %s does not equal value %s", value1, value2)), (int) helper.getTick());
        }
    }

    public static void assertValueEqual(GameTestHelper helper, @Nullable IVariable value1, IValue value2) {
        if (value1 == null) {
            throw new GameTestAssertException(Component.literal("Variable is null"), (int) helper.getTick());
        }
        try {
            assertValueEqual(helper, value1.getValue(), value2);
        } catch (EvaluationException e) {
            throw new GameTestAssertException(e.getErrorMessage(), (int) helper.getTick());
        }
    }

    public static ItemStack createVariableForValue(Level level, IValueType valueType, IValue value) {
        IVariableFacadeHandlerRegistry registry = IntegratedDynamics._instance.getRegistryManager().getRegistry(IVariableFacadeHandlerRegistry.class);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_VARIABLE);
        return registry.writeVariableFacadeItem(true, itemStack, ValueTypes.REGISTRY,
                new ValueTypeLPElementBase.ValueTypeVariableFacadeFactory(valueType, value), level, null, RegistryEntries.BLOCK_LOGIC_PROGRAMMER.get().defaultBlockState());
    }

    public static ItemStack createVariableForOperator(Level level, IOperator operator, int[] variableIds) {
        IVariableFacadeHandlerRegistry registry = IntegratedDynamics._instance.getRegistryManager().getRegistry(IVariableFacadeHandlerRegistry.class);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_VARIABLE);
        return registry.writeVariableFacadeItem(true, itemStack, Operators.REGISTRY,
                new OperatorLPElement.OperatorVariableFacadeFactory(operator, variableIds), level, null, RegistryEntries.BLOCK_LOGIC_PROGRAMMER.get().defaultBlockState());
    }

    public static ItemStack createVariableForExpression(Level level, Expression expression) {
        return createVariableForExpression(level, expression, Map.of());
    }

    public static ItemStack createVariableForExpression(Level level, Expression expression, Map<Integer, IValueType<?>> referenceTypes) {
        IVariableFacadeHandlerRegistry registry = IntegratedDynamics._instance.getRegistryManager().getRegistry(IVariableFacadeHandlerRegistry.class);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_VARIABLE);
        return registry.writeVariableFacadeItem(true, itemStack, ExpressionVariableFacadeHandler.getInstance(),
                new OperatorLPElement.ExpressionVariableFacadeFactory(expression, referenceTypes, null), level, null, RegistryEntries.BLOCK_LOGIC_PROGRAMMER.get().defaultBlockState());
    }

    public static IVariableFacade getVariableFacade(Level level, ItemStack itemStack) {
        return RegistryEntries.ITEM_VARIABLE.get().getVariableFacade(ValueDeseralizationContext.of(level), itemStack);
    }

    public static ItemStack createVariableFromReader(Level level, PartPos partPos, final IAspect aspect) {
        return createVariableFromReader(level, aspect, PartHelpers.getPart(partPos).getState());
    }

    public static ItemStack createVariableFromReader(Level level, final IAspect aspect, IPartState partState) {
        IVariableFacadeHandlerRegistry registry = IntegratedDynamics._instance.getRegistryManager().getRegistry(IVariableFacadeHandlerRegistry.class);
        ItemStack itemStack = new ItemStack(RegistryEntries.ITEM_VARIABLE);
        return registry.writeVariableFacadeItem(true, itemStack, Aspects.REGISTRY, new IVariableFacadeHandlerRegistry.IVariableFacadeFactory<>() {
            @Override
            public IAspectVariableFacade create(boolean generateId) {
                return new AspectVariableFacade(generateId, partState.getId(), aspect);
            }

            @Override
            public IAspectVariableFacade create(int id) {
                return new AspectVariableFacade(id, partState.getId(), aspect);
            }
        }, level, null, null);
    }

    public static void placeVariableInWriter(GameTestHelper helper, Level level, PartPos partPos, final IAspectWrite<?, ?> aspect, ItemStack variableAspect) {
        placeVariableInWriter(helper, level, partPos, aspect, variableAspect, makeMockPlayer(helper, GameType.SURVIVAL));
    }

    public static void placeVariableInWriter(GameTestHelper helper, Level level, PartPos partPos, final IAspectWrite<?, ?> aspect, ItemStack variableAspect, @Nullable Player player) {
        PartHelpers.PartStateHolder<?, ?> partStateHolder = PartHelpers.getPart(partPos);
        IPartTypeWriter<?, ?> part = (IPartTypeWriter<?, ?>) partStateHolder.getPart();
        IPartStateWriter<?> state = (IPartStateWriter<?>) partStateHolder.getState();

        // Find aspect index
        int aspectIndex = -1;
        for (int i = 0; i < part.getWriteAspects().size(); i++) {
            if (part.getWriteAspects().get(i) == aspect) {
                aspectIndex = i;
            }
        }
        if (aspectIndex < 0) {
            throw new GameTestAssertException(Component.literal("Aspect " + aspect + " not found"), (int) helper.getTick());
        }

        // Insert variable
        state.getInventory().setItem(aspectIndex, variableAspect);

        // Activate aspect
        ((IPartTypeWriter) part).updateActivation(PartTarget.fromCenter(partPos), state, player, false);
    }

    public static Pair<PartTypePanelDisplay, PartTypePanelDisplay.State> placeVariableInDisplayPanel(Level level, PartPos partPos, ItemStack variableAspect) {
        PartHelpers.PartStateHolder<?, ?> partStateHolder = PartHelpers.getPart(partPos);
        PartTypePanelDisplay part = (PartTypePanelDisplay) partStateHolder.getPart();
        PartTypePanelDisplay.State state = (PartTypePanelDisplay.State) partStateHolder.getState();

        // Insert variable
        state.getInventory().setItem(0, variableAspect);

        return Pair.of(part, state);
    }

    public static Supplier<IAspectVariable> testReadAspectSetup(BlockPos pos, GameTestHelper helper, IPartTypeReader<?, ?> partType, IAspectRead<?, ?> aspectRead) {
        // Place cable
        helper.setBlock(pos, RegistryEntries.BLOCK_CABLE.value());

        // Place part
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(pos), Direction.WEST, partType, new ItemStack(partType.getItem()));
        PartPos partPos = PartPos.of(helper.getLevel(), helper.absolutePos(pos), Direction.WEST);
        PartHelpers.PartStateHolder<?, ?> partStateHolder = PartHelpers.getPart(partPos);
        IPartTypeReader partReader = (IPartTypeReader) partStateHolder.getPart();
        IPartStateReader partStateReader = (IPartStateReader) partStateHolder.getState();
        return () -> partReader.getVariable(PartTarget.fromCenter(partPos), partStateReader, aspectRead);
    }

    public static <V extends IValue> void testReadAspectThrows(BlockPos pos, GameTestHelper helper, IPartTypeReader<?, ?> partType, IAspectRead<V, ?> aspectRead) {
        Supplier<IAspectVariable> variableSupplier = testReadAspectSetup(pos, helper, partType, aspectRead);
        helper.succeedWhen(() -> {
            try {
                variableSupplier.get().getValue();
                helper.assertTrue(false, Component.literal("The aspect did not throw"));
            } catch (EvaluationException e) {
                helper.assertTrue(true, Component.literal("The aspect did successfully throw"));
            }
        });
    }

    public static <V extends IValue> void testReadAspect(BlockPos pos, GameTestHelper helper, IPartTypeReader<?, ?> partType, IAspectRead<V, ?> aspectRead, V expectedValue) {
        Supplier<IAspectVariable> variableSupplier = testReadAspectSetup(pos, helper, partType, aspectRead);
        helper.succeedWhen(() -> assertValueEqual(helper, variableSupplier.get(), expectedValue));
    }

    public static <V extends IValue> void testReadAspectPredicate(BlockPos pos, GameTestHelper helper, IPartTypeReader<?, ?> partType, IAspectRead<V, ?> aspectRead, Predicate<V> asserter) {
        Supplier<IAspectVariable> variableSupplier = testReadAspectSetup(pos, helper, partType, aspectRead);
        helper.succeedWhen(() -> {
            try {
                helper.assertTrue(asserter.test((V) variableSupplier.get().getValue()), Component.literal("Value was not asserted correctly"));
            } catch (EvaluationException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static <V extends IValue> void testReadAspectOperator(BlockPos pos, GameTestHelper helper, IPartTypeReader<?, ?> partType, IAspectRead<V, ?> aspectRead, List<IValue> operatorInputs, IValue expectedOperatorOutput) {
        Supplier<IAspectVariable> variableSupplier = testReadAspectSetup(pos, helper, partType, aspectRead);
        helper.succeedWhen(() -> {
            try {
                IValue operatorValue = variableSupplier.get().getValue();
                if (!(operatorValue instanceof ValueTypeOperator.ValueOperator operator)) {
                    throw new GameTestAssertException(Component.literal("Return value is not an operator"), (int) helper.getTick());
                }
                IValue output = operator.getRawValue().evaluate(operatorInputs.stream().map(Variable::new).toArray(Variable[]::new));
                assertValueEqual(helper, output, expectedOperatorOutput);
            } catch (EvaluationException e) {
                throw new GameTestAssertException(e.getErrorMessage(), (int) helper.getTick());
            }
        });
    }

    public static <V extends IValue> void testReadAspectOperatorPredicate(BlockPos pos, GameTestHelper helper, IPartTypeReader<?, ?> partType, IAspectRead<V, ?> aspectRead, List<IValue> operatorInputs, Predicate<IValue> asserter) {
        Supplier<IAspectVariable> variableSupplier = testReadAspectSetup(pos, helper, partType, aspectRead);
        helper.succeedWhen(() -> {
            try {
                IValue operatorValue = variableSupplier.get().getValue();
                if (!(operatorValue instanceof ValueTypeOperator.ValueOperator operator)) {
                    throw new GameTestAssertException(Component.literal("Return value is not an operator"), (int) helper.getTick());
                }
                IValue output = operator.getRawValue().evaluate(operatorInputs.stream().map(Variable::new).toArray(Variable[]::new));
                helper.assertTrue(asserter.test(output), Component.literal("Value was not asserted correctly"));
            } catch (EvaluationException e) {
                throw new GameTestAssertException(e.getErrorMessage(), (int) helper.getTick());
            }
        });
    }

    public static <V extends IValue> void testWriteAspectSetup(BlockPos pos, GameTestHelper helper, IPartTypeWriter<?, ?> partType, IAspectWrite<V, ?> aspectWrite, ItemStack variableAspect) {
        // Place cable
        if (helper.getLevel().isEmptyBlock(helper.absolutePos(pos))) {
            helper.setBlock(pos, RegistryEntries.BLOCK_CABLE.value());
        }

        // Place part
        PartHelpers.addPart(helper.getLevel(), helper.absolutePos(pos), Direction.WEST, partType, new ItemStack(partType.getItem()));
        PartPos partPos = PartPos.of(helper.getLevel(), helper.absolutePos(pos), Direction.WEST);
        placeVariableInWriter(helper, helper.getLevel(), partPos, aspectWrite, variableAspect);
    }

    public static <V extends IValue> void testWriteAspectSetup(BlockPos pos, GameTestHelper helper, IPartTypeWriter<?, ?> partType, IAspectWrite<V, ?> aspectWrite, V value) {
        testWriteAspectSetup(pos, helper, partType, aspectWrite, createVariableForValue(helper.getLevel(), value.getType(), value));
    }

    /**
     * Place a variable in the aspect setting slot of the given aspect property.
     * @param partPos The part position.
     * @param aspect The aspect.
     * @param property The aspect property.
     * @param variable The variable item, or an empty item stack to clear the slot.
     */
    public static void setAspectPropertyVariable(PartPos partPos, IAspect aspect, IAspectPropertyTypeInstance<?, ?> property, ItemStack variable) {
        int index = PartStateAspectVariablesHandler.getPropertyTypes(aspect).indexOf(property);
        if (index < 0) {
            throw new GameTestAssertException(Component.literal(String.format("Could not find property %s in aspect %s", property, aspect)), 0);
        }
        setAspectPropertyVariable(partPos, aspect, index, variable);
    }

    /**
     * Place a variable in the aspect setting slot at the given property index.
     * @param partPos The part position.
     * @param aspect The aspect.
     * @param propertyIndex The index of the aspect property.
     * @param variable The variable item, or an empty item stack to clear the slot.
     */
    public static void setAspectPropertyVariable(PartPos partPos, IAspect aspect, int propertyIndex, ItemStack variable) {
        PartHelpers.PartStateHolder<?, ?> partStateHolder = PartHelpers.getPart(partPos);
        IPartType partType = (IPartType) partStateHolder.getPart();
        IPartState partState = partStateHolder.getState();

        SimpleInventory inventory = PartStateAspectVariablesHandler.getVariablesInventory(partState, aspect);
        inventory.setItem(propertyIndex, variable);
        partState.saveInventoryNamed(PartStateAspectVariablesHandler.getInventoryName(aspect), inventory);
        partType.onAspectVariablesChanged(PartTarget.fromCenter(partPos), partState);
    }

    /**
     * @param partPos The part position.
     * @param aspect The aspect.
     * @param property The aspect property.
     * @return The current error in the aspect setting variable slot, or null if there is no error.
     */
    @Nullable
    public static Component getAspectPropertyVariableError(PartPos partPos, IAspect aspect, IAspectPropertyTypeInstance<?, ?> property) {
        IPartState<?> partState = PartHelpers.getPart(partPos).getState();
        return partState.getAspectVariableError(aspect, PartStateAspectVariablesHandler.getPropertyTypes(aspect).indexOf(property));
    }

    /**
     * @param partPos The part position.
     * @param aspect The aspect.
     * @param property The aspect property.
     * @return The effective value of the given aspect property, after applying any variable-driven values.
     */
    public static <T extends IValueType<V>, V extends IValue> V getEffectiveAspectProperty(PartPos partPos, IAspect aspect, IAspectPropertyTypeInstance<T, V> property) {
        PartHelpers.PartStateHolder<?, ?> partStateHolder = PartHelpers.getPart(partPos);
        return (V) ((IAspect) aspect).getProperties((IPartType) partStateHolder.getPart(), PartTarget.fromCenter(partPos), partStateHolder.getState())
                .getValue(property);
    }

    public static <T extends IValueType<V>, V extends IValue> void setAspectProperty(PartPos partPos, IAspect aspect, IAspectPropertyTypeInstance<T, V> property, V value) {
        PartHelpers.PartStateHolder<?, ?> partStateHolder = PartHelpers.getPart(partPos);
        IPartState<?> state = partStateHolder.getState();

        // Get or create aspect properties
        IAspectProperties properties = state.getAspectProperties(aspect);
        if (properties == null) {
            // Clone, as the default properties are shared between all parts
            properties = aspect.getDefaultProperties().clone();
        }

        // Set the property value
        properties.setValue(property, value);
        state.setAspectProperties(aspect, properties);
    }

}
