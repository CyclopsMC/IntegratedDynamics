package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Lists;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.core.recipe.type.RecipeCapacityCombinationBase;

import java.util.List;

import static org.cyclops.cyclopscore.RegistryEntries.COMPONENT_CAPACITY;
import static org.cyclops.cyclopscore.RegistryEntries.COMPONENT_ENERGY_STORAGE;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsRecipeCapacityCombination {

    public static final String TEMPLATE_EMPTY = "empty10";

    protected static CraftingInput grid(ItemStack... items) {
        List<ItemStack> list = Lists.newArrayList(items);
        while (list.size() < 9) {
            list.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, list);
    }

    protected static ItemStack paper(int capacity) {
        ItemStack itemStack = new ItemStack(Items.PAPER);
        itemStack.set(COMPONENT_CAPACITY, capacity);
        return itemStack;
    }

    protected static void assertNoOutput(GameTestHelper helper, RecipeCapacityCombinationBase recipe, CraftingInput grid) {
        helper.assertTrue(recipe.assemble(grid, helper.getLevel().registryAccess()).isEmpty(), "Recipe has an output");
        helper.assertFalse(recipe.matches(grid, helper.getLevel()), "Recipe matches");
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCapacityCombinationSumsCapacities(GameTestHelper helper) {
        RecipePaper recipe = new RecipePaper(100);
        ItemStack stack = paper(10);
        stack.setCount(5);
        CraftingInput grid = grid(paper(10), ItemStack.EMPTY, paper(5), stack);

        ItemStack output = recipe.assemble(grid, helper.getLevel().registryAccess());
        helper.assertTrue(recipe.matches(grid, helper.getLevel()), "Recipe does not match");
        helper.assertValueEqual(output.getItem(), Items.PAPER, "Output item is incorrect");
        helper.assertValueEqual(output.getCount(), 1, "Output count is incorrect");
        // Each slot counts as a single input
        helper.assertValueEqual(output.get(COMPONENT_CAPACITY), 25, "Output capacity is incorrect");
        helper.assertValueEqual(output.get(COMPONENT_ENERGY_STORAGE), 3, "Contents were not combined from all inputs");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCapacityCombinationSingleInput(GameTestHelper helper) {
        assertNoOutput(helper, new RecipePaper(100), grid(paper(10)));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCapacityCombinationOtherItem(GameTestHelper helper) {
        assertNoOutput(helper, new RecipePaper(100), grid(paper(10), paper(10), new ItemStack(Items.STONE)));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCapacityCombinationMaxCapacity(GameTestHelper helper) {
        RecipePaper recipe = new RecipePaper(20);
        helper.assertValueEqual(recipe.assemble(grid(paper(10), paper(10)), helper.getLevel().registryAccess()).get(COMPONENT_CAPACITY), 20, "Output capacity is incorrect");
        assertNoOutput(helper, recipe, grid(paper(10), paper(11)));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCapacityCombinationDoesNotOverflow(GameTestHelper helper) {
        RecipePaper recipe = new RecipePaper(Long.MAX_VALUE - 1) {
            @Override
            protected long getCapacity(ItemStack input) {
                return Long.MAX_VALUE - 1;
            }
        };
        assertNoOutput(helper, recipe, grid(paper(10), paper(10)));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testCapacityCombinationRefusedContents(GameTestHelper helper) {
        ItemStack named = paper(10);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("refused"));
        assertNoOutput(helper, new RecipePaper(100), grid(paper(10), named));
        helper.succeed();
    }

    /**
     * Combines paper with a capacity, and counts the inputs as contents.
     * Inputs with a custom name refuse the combination.
     */
    public static class RecipePaper extends RecipeCapacityCombinationBase {

        private final long maxCapacity;

        public RecipePaper(long maxCapacity) {
            super(Ingredient.of(Items.PAPER));
            this.maxCapacity = maxCapacity;
        }

        @Override
        public long getMaxCombinedCapacity() {
            return maxCapacity;
        }

        @Override
        protected long getCapacity(ItemStack input) {
            return input.getOrDefault(COMPONENT_CAPACITY, 0);
        }

        @Override
        protected void setCapacity(ItemStack output, long capacity) {
            output.set(COMPONENT_CAPACITY, (int) capacity);
        }

        @Override
        protected boolean combineContents(List<ItemStack> inputs, ItemStack output) {
            if (inputs.stream().anyMatch(input -> input.has(DataComponents.CUSTOM_NAME))) {
                return false;
            }
            output.set(COMPONENT_ENERGY_STORAGE, inputs.size());
            return true;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return null;
        }
    }

}
