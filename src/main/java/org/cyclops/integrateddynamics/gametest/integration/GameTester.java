package org.cyclops.integrateddynamics.gametest.integration;

import com.google.common.collect.Lists;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import org.cyclops.integrateddynamics.command.CommandTest;
import org.cyclops.integrateddynamics.core.test.IntegrationTest;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * @author rubensworks
 */
public class GameTester {

    public static GameTestHelper GAME_TEST_HELPER;

    public static void registerCommonTests(String modId, BiConsumer<Identifier, GameTestInstance> registrar, Registry<TestEnvironmentDefinition<?>> testEnvironmentRegistry) {
        registerIntegrationTests(modId, integrationTestClasses(), registrar, testEnvironmentRegistry);
    }

    /**
     * Register all {@link IntegrationTest} methods in the given classes as game tests.
     * @param modId The mod id that owns the tests.
     * @param classes The classes containing integration test methods.
     * @param registrar The game test registrar.
     * @param testEnvironmentRegistry The test environment registry.
     */
    public static void registerIntegrationTests(String modId, Collection<Class<?>> classes, BiConsumer<Identifier, GameTestInstance> registrar, Registry<TestEnvironmentDefinition<?>> testEnvironmentRegistry) {
        for (IntegrationMethodGameTestInstance testInstance : integrationTests(modId, classes, testEnvironmentRegistry)) {
            registrar.accept(testInstance.getId(), testInstance);
        }
    }

    public static Collection<IntegrationMethodGameTestInstance> integrationTests(String modId, Registry<TestEnvironmentDefinition<?>> testEnvironmentRegistry) {
        return integrationTests(modId, integrationTestClasses(), testEnvironmentRegistry);
    }

    public static Collection<IntegrationMethodGameTestInstance> integrationTests(String modId, Collection<Class<?>> classes, Registry<TestEnvironmentDefinition<?>> testEnvironmentRegistry) {
        Holder.Reference<TestEnvironmentDefinition<?>> environment = testEnvironmentRegistry.getOrThrow(ResourceKey.create(
                Registries.TEST_ENVIRONMENT,
                Identifier.parse("default")
        ));
        List<IntegrationMethodGameTestInstance> testsList = Lists.newArrayList();
        for (Class<?> clazz : classes) {
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(IntegrationTest.class)) {
                    testsList.add(new IntegrationMethodGameTestInstance(
                            new TestData<>(environment, Identifier.parse("integrateddynamics:test"), 1, 1, true, Rotation.NONE),
                            modId,
                            clazz.getName(),
                            method.getName()));
                }
            }
        }
        return testsList;
    }

    private static List<Class<?>> integrationTestClasses() {
        List<Class<?>> classes = Lists.newArrayList();
        for (String className : CommandTest.CLASSES) {
            try {
                classes.add(Class.forName(className));
            } catch (ClassNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        return classes;
    }

}
