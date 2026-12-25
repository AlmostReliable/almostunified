package testmod.tests;

import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import com.almostreliable.unified.api.unification.ModPriorities;
import com.almostreliable.unified.api.unification.UnificationLookup;
import com.almostreliable.unified.unification.ModPrioritiesImpl;
import com.almostreliable.unified.unification.UnificationLookupImpl;

import testmod.TestUtils;
import testmod.gametest_core.SimpleGameTest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class UnificationHandlerTests {

    private UnificationLookup createHandler(ModPriorities modPriorities) {
        return new UnificationLookupImpl.Builder()
            .put(
                TestUtils.itemTag("testmod:ingots/osmium"),
                Identifier.parse("minecraft:osmium_ingot"),
                Identifier.parse("mekanism:osmium_ingot"),
                Identifier.parse("thermal:osmium_ingot")
            )
            .put(
                TestUtils.itemTag("testmod:ingots/cobalt"),
                Identifier.parse("minecraft:cobalt_ingot"),
                Identifier.parse("thermal:cobalt_ingot")
            )
            .put(
                TestUtils.itemTag("testmod:ingots/electrum"),
                Identifier.parse("mekanism:electrum_ingot"),
                Identifier.parse("create:electrum_ingot"),
                Identifier.parse("thermal:electrum_ingot")
            )
            .build(modPriorities, TestUtils.EMPTY_STONE_VARIANTS, TestUtils.EMPTY_TAG_SUBSTITUTIONS);
    }

    @SimpleGameTest
    public void testTagTargetItem() {
        ArrayList<String> modList = new ArrayList<>(List.of("ae2", "mekanism", "thermal", "create"));
        ModPrioritiesImpl modPriorities = new ModPrioritiesImpl(
            modList,
            new HashMap<>()
        );

        var rm = createHandler(modPriorities);

        assertEquals(
            Identifier.parse("mekanism:osmium_ingot"),
            rm.getTagTargetItem(TestUtils.itemTag("testmod:ingots/osmium")).id(),
            "Osmium ingot from mekanism should be target"
        );

        assertNull(
            rm.getTagTargetItem(TestUtils.itemTag("testmod:not_exist/osmium")),
            "Tag not found should return null"
        );

        assertEquals(
            Identifier.parse("thermal:cobalt_ingot"),
            rm.getTagTargetItem(TestUtils.itemTag("testmod:ingots/cobalt")).id(),
            "Cobalt ingot from mekanism should be target"
        );

        assertNull(
            rm.getTagTargetItem(TestUtils.itemTag("testmod:not_exist/cobalt")),
            "Tag not found should return null"
        );

        // Now we remove mekanism from modList.
        // After that `getTagTargetItem` should return the thermal ingot, as AE2 still does not have one.
        modList.remove("mekanism");
        assertEquals(
            Identifier.parse("thermal:osmium_ingot"),
            rm.getTagTargetItem(TestUtils.itemTag("testmod:ingots/osmium")).id(),
            "Osmium ingot from thermal should now be target"
        );
        assertEquals(
            Identifier.parse("thermal:cobalt_ingot"),
            rm.getTagTargetItem(TestUtils.itemTag("testmod:ingots/cobalt")).id(),
            "Cobalt ingot from thermal should be target"
        );
    }

    @SimpleGameTest
    public void testTagTargetItemWithOverride() {
        ModPrioritiesImpl modPriorities = new ModPrioritiesImpl(
            List.of("ae2", "mekanism", "thermal", "create"),
            Util.make(
                new HashMap<>(),
                m -> m.put(TestUtils.itemTag("testmod:ingots/electrum"), "create")
            )
        );

        var rm = createHandler(modPriorities);

        assertEquals(
            Identifier.parse("create:electrum_ingot"),
            rm.getTagTargetItem(TestUtils.itemTag("testmod:ingots/electrum")).id(),
            "Electrum ingot from create should be target as it is overridden by priorities"
        );

        // but for osmium it's the default behavior
        assertEquals(
            Identifier.parse("mekanism:osmium_ingot"),
            rm.getTagTargetItem(TestUtils.itemTag("testmod:ingots/osmium")).id(),
            "Osmium ingot from mekanism should be target"
        );
    }

    @SimpleGameTest
    public void testRelevantItemTag() {
        ModPrioritiesImpl modPriorities = new ModPrioritiesImpl(
            List.of("ae2", "mekanism", "thermal", "create"),
            new HashMap<>()
        );

        var rm = createHandler(modPriorities);

        assertEquals(
            TestUtils.itemTag("testmod:ingots/osmium"),
            rm.getRelevantItemTag(Identifier.parse("mekanism:osmium_ingot"))
        );
        assertEquals(
            TestUtils.itemTag("testmod:ingots/cobalt"),
            rm.getRelevantItemTag(Identifier.parse("thermal:cobalt_ingot"))
        );
        assertEquals(
            TestUtils.itemTag("testmod:ingots/electrum"),
            rm.getRelevantItemTag(Identifier.parse("create:electrum_ingot"))
        );

        assertNull(rm.getRelevantItemTag(Identifier.parse("not_existing_mod:osmium_ingot")));
    }

    @SimpleGameTest
    public void testReplacementForItem() {
        ModPrioritiesImpl modPriorities = new ModPrioritiesImpl(
            List.of("ae2", "mekanism", "thermal", "create"),
            new HashMap<>()
        );

        var rm = createHandler(modPriorities);

        assertEquals(
            Identifier.parse("mekanism:osmium_ingot"),
            rm.getVariantItemTarget(Identifier.parse("mekanism:osmium_ingot")).id()
        );
        assertEquals(
            Identifier.parse("mekanism:osmium_ingot"),
            rm.getVariantItemTarget(Identifier.parse("minecraft:osmium_ingot")).id()
        );
        assertEquals(
            Identifier.parse("mekanism:osmium_ingot"),
            rm.getVariantItemTarget(Identifier.parse("thermal:osmium_ingot")).id()
        );

        assertEquals(
            Identifier.parse("thermal:cobalt_ingot"),
            rm.getVariantItemTarget(Identifier.parse("thermal:cobalt_ingot")).id()
        );
        assertEquals(
            Identifier.parse("thermal:cobalt_ingot"),
            rm.getVariantItemTarget(Identifier.parse("minecraft:cobalt_ingot")).id()
        );

        assertEquals(
            Identifier.parse("mekanism:electrum_ingot"),
            rm.getVariantItemTarget(Identifier.parse("create:electrum_ingot")).id()
        );
        assertEquals(
            Identifier.parse("mekanism:electrum_ingot"),
            rm.getVariantItemTarget(Identifier.parse("mekanism:electrum_ingot")).id()
        );
        assertEquals(
            Identifier.parse("mekanism:electrum_ingot"),
            rm.getVariantItemTarget(Identifier.parse("thermal:electrum_ingot")).id()
        );
    }

    @SimpleGameTest
    public void testItemInUnifiedIngredient() {
        var rm = new UnificationLookupImpl.Builder()
            .put(TestUtils.itemTag("c:tools"), Items.IRON_SWORD, Items.IRON_PICKAXE, Items.IRON_SHOVEL)
            .build(
                TestUtils.EMPTY_MOD_PRIORITIES,
                TestUtils.EMPTY_STONE_VARIANTS,
                TestUtils.EMPTY_TAG_SUBSTITUTIONS
            );

        Ingredient ingredient = Ingredient.of(Items.IRON_SWORD);

        // Shovel is part of `minecraft:tools` and part of our created tag map
        assertTrue(
            rm.isUnifiedIngredientItem(ingredient, Items.IRON_SHOVEL.getDefaultInstance()),
            "SHOVEL is in our created tag map"
        );

        assertFalse(
            rm.isUnifiedIngredientItem(ingredient, Items.CARROT.getDefaultInstance()),
            "CARROT is not part of `minecraft:tools`"
        );
    }
}
