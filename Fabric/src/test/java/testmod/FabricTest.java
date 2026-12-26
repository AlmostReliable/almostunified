package testmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import testmod.gametest_core.GameTestLoader;
import testmod.tests.AmethystImbuementRecipeUnifierTests;

import java.util.List;
import java.util.Optional;

public class FabricTest implements ModInitializer {

    @Override
    public void onInitialize() {
        if (Boolean.getBoolean("fabric-api.gametest")) {
            TestItems.registerStuff(
                (id, item) -> Registry.register(BuiltInRegistries.ITEM, Identifier.parse(id), item),
                (id, block) -> Registry.register(BuiltInRegistries.BLOCK, Identifier.parse(id), block));
        }

        CommonTest.init(Boolean.getBoolean("fabric-api.gametest"));
        GameTestLoader.registerProviders(AmethystImbuementRecipeUnifierTests.class);

        GameTestLoader.registerFunctions(
            (id, function) -> Registry.register(BuiltInRegistries.TEST_FUNCTION, id, function));

        DynamicRegistrySetupCallback.EVENT.register(view -> {
            Optional<Registry<TestEnvironmentDefinition>> environments = view.getOptional(Registries.TEST_ENVIRONMENT);
            Optional<Registry<GameTestInstance>> tests = view.getOptional(Registries.TEST_INSTANCE);
            if (environments.isEmpty() || tests.isEmpty()) return;

            TestEnvironmentDefinition definition = new TestEnvironmentDefinition.AllOf(List.of());
            Holder.Reference<TestEnvironmentDefinition> environment = Registry.registerForHolder(
                environments.get(),
                Identifier.parse("testmod:default"),
                definition);
            GameTestLoader.createTests(environment, (id, test) -> Registry.register(tests.get(), id, test));
        });
    }
}
