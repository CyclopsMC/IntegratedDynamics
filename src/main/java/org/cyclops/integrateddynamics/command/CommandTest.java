package org.cyclops.integrateddynamics.command;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.cyclops.integrateddynamics.core.test.IntegrationBefore;
import org.cyclops.integrateddynamics.core.test.IntegrationTest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/**
 * Command for initiating the integration tests.
 * @author rubensworks
 *
 */
public class CommandTest implements Command<CommandSourceStack> {

    public static final String P = "org.cyclops.integrateddynamics.gametest.integration.";
    public static final List<String> CLASSES = Lists.newArrayList(
            P + "TestVariables",
            P + "TestBlockOperators",
            P + "TestItemStackOperators",
            P + "TestEntityOperators",
            P + "TestFluidStackOperators",
            P + "TestIngredientsOperators",
            P + "TestRecipeOperators",
            P + "TestExpressionValueLiterals"
    );

    @Override
    public int run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        context.getSource().getPlayerOrException().sendSystemMessage(Component.literal("Running tests..."));
        try {
            if(!test()) {
                context.getSource().getPlayerOrException().sendSystemMessage(Component.literal("There were failing tests, see results in console."));
            } else {
                context.getSource().getPlayerOrException().sendSystemMessage(Component.literal("All tests succeeded!"));
            }
            return 0;
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            e.printStackTrace();
            return 1;
        }
    }

    protected boolean test() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        int ok = 0;
        int total = 0;
        for(String className : CLASSES) {
            try {
                Class<?> clazz = Class.forName(className);
                Object testInstance = clazz.newInstance();

                // Collect test methods
                List<Method> befores = Lists.newLinkedList();
                Map<Method, Boolean> tests = Maps.newHashMap();
                for (Method method : clazz.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(IntegrationBefore.class)) {
                        befores.add(method);
                    }
                    if (method.isAnnotationPresent(IntegrationTest.class)) {
                        tests.put(method, false);
                    }
                }

                // Run tests
                for (Method test : tests.keySet()) {
                    String testName = className.replace(P, "") + "#" + test.getName();
                    for (Method before : befores) {
                        before.invoke(testInstance);
                    }
                    boolean testOk;
                    try {
                        test.invoke(testInstance);
                        testOk = true;
                    } catch (InvocationTargetException e) {
                        Class<?> excepted = test.getAnnotation(IntegrationTest.class).expected();
                        if (!excepted.isInstance(e.getTargetException())) {
                            testOk = false;
                            if (e.getTargetException() instanceof IllegalStateException || e.getTargetException() instanceof AssertionError) {
                                System.err.println("Test " + testName + " failed!");
                                e.getTargetException().printStackTrace();
                            } else {
                                System.err.println(String.format("Expected at %s exception %s, but found:", testName, e));
                                e.getTargetException().printStackTrace();
                            }
                        } else {
                            testOk = true;
                        }
                    }
                    tests.put(test, testOk);
                }

                // Count results
                for (Boolean result : tests.values()) {
                    if (result) {
                        ok++;
                    }
                }
                total += tests.size();
            } catch (ClassNotFoundException e) {
                System.err.println("Skipped test class: " + className);
            }
        }
        System.err.println(String.format("Tests succeeded: %s/%s", ok, total));
        return ok == total;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> make() {
        return Commands.literal("test")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(new CommandTest());
    }

}
