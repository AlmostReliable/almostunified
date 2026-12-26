package testmod.gametest_core;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;

import testmod.gametest_core.mixin.GameTestHelperAccessor;

import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GameTestLoader {

    public static final String ENABLED_NAMESPACES = "almostunified.gametest.testPackages";

    @Nullable
    private static List<Pattern> ENABLED_MODS;

    private static final List<Test> TESTS = new ArrayList<>();

    private GameTestLoader() {}

    public static void registerProviders(Class<?>... providerClasses) {
        for (Class<?> providerClass : providerClasses) {
            if (!isAllowedModIdToRun(providerClass)) continue;

            Object instance;
            try {
                instance = providerClass.getConstructor().newInstance();
            } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                NoSuchMethodException e) {
                throw new RuntimeException(e);
            }

            for (Method method : providerClass.getDeclaredMethods()) {
                SimpleGameTest gametest = method.getAnnotation(SimpleGameTest.class);
                if (gametest == null) continue;

                String template = gametest.template().isEmpty()
                    ? "testmod:empty_test_structure"
                    : gametest.template();

                TESTS.add(new Test(
                    Identifier.fromNamespaceAndPath("testmod", createTestName(method)),
                    Identifier.parse(template),
                    gametest.attempts(),
                    TestMethodConsumer.of(instance, method)::acceptAutoSucceed
                ));
            }
        }
    }

    /**
     * Registers the test bodies into the built-in TEST_FUNCTION registry.
     * Call after all providers were added.
     */
    public static void registerFunctions(BiConsumer<Identifier, Consumer<GameTestHelper>> registrar) {
        TESTS.forEach(test -> registrar.accept(test.id(), test.function()));
    }

    /**
     * Creates the test instances which point to the registered functions.
     */
    public static void createTests(Holder<TestEnvironmentDefinition> environment,
                                   BiConsumer<Identifier, GameTestInstance> registrar) {
        for (Test test : TESTS) {
            TestData<Holder<TestEnvironmentDefinition>> data = new TestData<>(
                environment,
                test.structure(),
                100,
                0,
                true,
                Rotation.NONE,
                false,
                test.attempts(),
                1,
                false
            );

            ResourceKey<Consumer<GameTestHelper>> key = ResourceKey.create(Registries.TEST_FUNCTION, test.id());
            registrar.accept(test.id(), new FunctionGameTestInstance(key, data));
        }
    }

    private static String createTestName(Method method) {
        String className = method.getDeclaringClass().getSimpleName().toLowerCase();
        String methodName = method.getName().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
        return className + "." + methodName;
    }

    private static boolean isAllowedModIdToRun(Class<?> provider) {
        if (ENABLED_MODS == null) {
            String enabledNamespaces = System.getProperty(ENABLED_NAMESPACES);
            if (enabledNamespaces == null) {
                ENABLED_MODS = Collections.emptyList();
            } else {
                ENABLED_MODS = Arrays.stream(enabledNamespaces.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Pattern::compile)
                    .toList();
                //                AlmostLib.LOGGER.info("Enabled gametests for mods: " + ENABLED_MODS);
            }
        }

        String name = provider.getName();
        return ENABLED_MODS.stream().map(p -> p.matcher(name)).anyMatch(Matcher::matches);
    }

    private record Test(Identifier id, Identifier structure, int attempts, Consumer<GameTestHelper> function) {}

    private record TestMethodConsumer(Object instance, Method method) {

        static TestMethodConsumer of(Object instance, Method method) {
            if (Modifier.isStatic(method.getModifiers())) {
                throw new RuntimeException("static methods are not supported");
            }

            return new TestMethodConsumer(instance, method);
        }

        private String describeError(Throwable throwable) {
            if (throwable.getCause() != null) {
                return describeError(throwable.getCause());
            }

            if (throwable.getMessage() == null) {
                return throwable.toString();
            }

            return throwable.getClass().getName() + ": " + throwable.getMessage();
        }

        public void acceptAutoSucceed(GameTestHelper testHelper) {
            accept(testHelper);
            testHelper.succeed();
        }

        public void accept(GameTestHelper testHelper) {
            try {
                unsafeAccept(testHelper);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            } catch (InvocationTargetException e) {
                if (e.getTargetException() instanceof AssertionError ae) {
                    throw testHelper.assertionException(Component.literal(String.valueOf(ae.getMessage())));
                }

                throw new RuntimeException(describeError(e.getTargetException()));
            }
        }

        public void unsafeAccept(GameTestHelper testHelper) throws IllegalAccessException, InvocationTargetException {
            Class<?>[] parameterTypes = method.getParameterTypes();
            if (parameterTypes.length == 0) {
                method.invoke(instance);
                return;
            }

            if (parameterTypes.length == 1) {
                if (!GameTestHelper.class.isAssignableFrom(parameterTypes[0])) {
                    throw new RuntimeException(
                        "unsupported parameter type, parameter must extend " + GameTestHelper.class.getName());
                }

                // noinspection CastToIncompatibleInterface
                AlmostGameTestHelper almostHelper = new AlmostGameTestHelper(((GameTestHelperAccessor) testHelper).getTestInfo());
                method.invoke(instance, almostHelper);
                return;
            }

            throw new RuntimeException("unsupported number of parameters, must be 0 or 1");
        }
    }
}
