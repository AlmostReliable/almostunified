package testmod.neoforge;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.registries.RegisterEvent;

import testmod.CommonTest;
import testmod.TestItems;
import testmod.gametest_core.GameTestLoader;
import testmod.neoforge.tests.ArsNouveauRecipeTests;
import testmod.neoforge.tests.IntegratedDynamicsRecipeUnifierTests;
import testmod.neoforge.tests.MekanismRecipeUnifierTests;

@Mod("testmod")
public class NeoForgeTest {

    public NeoForgeTest(IEventBus bus) {
        CommonTest.init(GameTestHooks.isGametestEnabled());
        GameTestLoader.registerProviders(
            ArsNouveauRecipeTests.class,
            MekanismRecipeUnifierTests.class,
            IntegratedDynamicsRecipeUnifierTests.class
        );

        bus.addListener(this::onRegistry);
        bus.addListener(this::onRegisterGameTests);
    }

    private static void registerItem(String str, Item item) {
        Registry.register(BuiltInRegistries.ITEM, Identifier.parse(str), item);
    }

    private static void registerBlock(String str, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, Identifier.parse(str), block);
    }

    public void onRegistry(RegisterEvent event) {
        if (event.getRegistry() == BuiltInRegistries.BLOCK) {
            TestItems.registerStuff(NeoForgeTest::registerItem, NeoForgeTest::registerBlock);
        }

        event.register(Registries.TEST_FUNCTION, helper -> GameTestLoader.registerFunctions(helper::register));
    }

    private void onRegisterGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition> environment = event.registerEnvironment(Identifier.parse("testmod:default"));
        GameTestLoader.createTests(environment, event::registerTest);
    }
}
