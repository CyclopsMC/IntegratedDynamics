package org.cyclops.integrateddynamics.core.network;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.cyclops.commoncapabilities.api.ingredient.IIngredientMatcher;
import org.cyclops.commoncapabilities.api.ingredient.IIngredientSerializer;
import org.cyclops.commoncapabilities.api.ingredient.IngredientComponent;
import org.cyclops.commoncapabilities.api.ingredient.IngredientComponentCategoryType;
import org.cyclops.cyclopscore.ingredient.collection.IIngredientCollection;

import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A minimal ingredient component that does not depend on Minecraft's registries,
 * with instances that behave like item stacks: a type and a quantity that is limited to the int range.
 * @author rubensworks
 */
public class TestStacks {

    public static final int NAME = 1;
    public static final int QUANTITY = 2;

    public static final IngredientComponent<TestStack, Integer> COMPONENT = new IngredientComponent<>(
            Identifier.parse("integrateddynamics:test_stack"), new Matcher(), new Serializer(), Lists.newArrayList(
            new IngredientComponentCategoryType<>(Identifier.parse("integrateddynamics:test_stack/name"),
                    String.class, false, TestStack::name, NAME, false),
            new IngredientComponentCategoryType<>(Identifier.parse("integrateddynamics:test_stack/quantity"),
                    Long.class, false, TestStack::count, QUANTITY, true)
    ));

    public static TestStack stone(long count) {
        return new TestStack("stone", count);
    }

    public static TestStack dirt(long count) {
        return new TestStack("dirt", count);
    }

    public static TestStack cobblestone(long count) {
        return new TestStack("cobblestone", count);
    }

    public static void assertInstances(IIngredientCollection<TestStack, Integer> actual, TestStack... expected) {
        List<TestStack> remaining = actual == null ? Lists.newArrayList() : Lists.newArrayList(actual);
        assertEquals(expected.length, remaining.size(), "Unexpected instances " + remaining);
        for (TestStack expectedStack : expected) {
            int index = Iterables.indexOf(remaining, expectedStack::equals);
            assertTrue(index >= 0, "Missing " + expectedStack + " in " + remaining);
            remaining.remove(index);
        }
    }

    public static record TestStack(String name, long count) {}

    public static class Matcher implements IIngredientMatcher<TestStack, Integer> {

        private static final TestStack EMPTY = new TestStack("", 0);

        @Override
        public boolean isInstance(Object object) {
            return object instanceof TestStack;
        }

        @Override
        public Integer getAnyMatchCondition() {
            return 0;
        }

        @Override
        public Integer getExactMatchCondition() {
            return NAME | QUANTITY;
        }

        @Override
        public Integer getQuantityMatchCondition() {
            return QUANTITY;
        }

        @Override
        public Integer getExactMatchNoQuantityCondition() {
            return NAME;
        }

        @Override
        public Integer withCondition(Integer matchCondition, Integer with) {
            return matchCondition | with;
        }

        @Override
        public Integer withoutCondition(Integer matchCondition, Integer without) {
            return matchCondition & ~without;
        }

        @Override
        public boolean hasCondition(Integer matchCondition, Integer searchCondition) {
            return (matchCondition & searchCondition) == searchCondition;
        }

        @Override
        public boolean matches(TestStack a, TestStack b, Integer matchCondition) {
            return ((matchCondition & NAME) == 0 || a.name().equals(b.name()))
                    && ((matchCondition & QUANTITY) == 0 || a.count() == b.count());
        }

        @Override
        public TestStack getEmptyInstance() {
            return EMPTY;
        }

        @Override
        public TestStack getNonEmptyInstance() {
            return stone(1);
        }

        @Override
        public boolean isEmpty(TestStack instance) {
            return instance.count() <= 0 || instance.name().isEmpty();
        }

        @Override
        public int hash(TestStack instance) {
            return Objects.hash(instance.name(), instance.count());
        }

        @Override
        public TestStack copy(TestStack instance) {
            return instance;
        }

        @Override
        public long getQuantity(TestStack instance) {
            return instance.count();
        }

        @Override
        public TestStack withQuantity(TestStack instance, long quantity) {
            return new TestStack(instance.name(), quantity);
        }

        @Override
        public long getMaximumQuantity() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int compare(TestStack a, TestStack b) {
            int nameCompare = a.name().compareTo(b.name());
            return nameCompare != 0 ? nameCompare : Long.compare(a.count(), b.count());
        }

        @Override
        public int conditionCompare(Integer a, Integer b) {
            return Integer.compare(a, b);
        }

        @Override
        public String localize(TestStack instance) {
            return toString(instance);
        }

        @Override
        public MutableComponent getDisplayName(TestStack instance) {
            return null;
        }

        @Override
        public String toString(TestStack instance) {
            return instance.toString();
        }
    }

    public static class Serializer implements IIngredientSerializer<TestStack, Integer> {

        @Override
        public void serializeInstance(ValueOutput valueOutput, TestStack instance) {
            throw new UnsupportedOperationException();
        }

        @Override
        public TestStack deserializeInstance(ValueInput valueInput) throws IllegalArgumentException {
            throw new UnsupportedOperationException();
        }

        @Override
        public Tag serializeCondition(Integer matchCondition) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Integer deserializeCondition(Tag tag) throws IllegalArgumentException {
            throw new UnsupportedOperationException();
        }
    }

}
