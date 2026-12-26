package testmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

import java.util.function.BiConsumer;

public class TestItems {

    public static void registerStuff(BiConsumer<String, Item> registerItem, BiConsumer<String, Block> registerBlock) {

        Block testmod$osmium_ingot = ore("testmod:osmium_ore");
        registerBlock.accept("testmod:osmium_ore", testmod$osmium_ingot);
        registerItem.accept("testmod:osmium_ore", new BlockItem(testmod$osmium_ingot, itemProps("testmod:osmium_ore").useBlockDescriptionPrefix()));
        Block meka_fake$osmium_ingot = ore("meka_fake:osmium_ore");
        registerBlock.accept("meka_fake:osmium_ore", meka_fake$osmium_ingot);
        registerItem.accept("meka_fake:osmium_ore", new BlockItem(meka_fake$osmium_ingot, itemProps("meka_fake:osmium_ore").useBlockDescriptionPrefix()));
        Block ie_fake$osmium_ingot = ore("ie_fake:osmium_ore");
        registerBlock.accept("ie_fake:osmium_ore", ie_fake$osmium_ingot);
        registerItem.accept("ie_fake:osmium_ore", new BlockItem(ie_fake$osmium_ingot, itemProps("ie_fake:osmium_ore").useBlockDescriptionPrefix()));
        Block thermal_fake$osmium_ingot = ore("thermal_fake:osmium_ore");
        registerBlock.accept("thermal_fake:osmium_ore", thermal_fake$osmium_ingot);
        registerItem.accept("thermal_fake:osmium_ore", new BlockItem(thermal_fake$osmium_ingot, itemProps("thermal_fake:osmium_ore").useBlockDescriptionPrefix()));

        registerItem.accept("testmod:osmium_ingot", new Item(itemProps("testmod:osmium_ingot")));
        registerItem.accept("meka_fake:osmium_ingot", new Item(itemProps("meka_fake:osmium_ingot")));
        registerItem.accept("ie_fake:osmium_ingot", new Item(itemProps("ie_fake:osmium_ingot")));
        registerItem.accept("thermal_fake:osmium_ingot", new Item(itemProps("thermal_fake:osmium_ingot")));

        registerItem.accept("mod_a:silver_ore", new Item(itemProps("mod_a:silver_ore")));
        registerItem.accept("mod_b:silver_ore", new Item(itemProps("mod_b:silver_ore")));
        registerItem.accept("mod_c:silver_ore", new Item(itemProps("mod_c:silver_ore")));
    }

    private static Item.Properties itemProps(String id) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.parse(id)));
    }

    private static Block ore(String id) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties
            .of()
            .setId(ResourceKey.create(Registries.BLOCK, Identifier.parse(id)))
            .mapColor(MapColor.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .requiresCorrectToolForDrops()
            .strength(3.0F, 3.0F);
        return new DropExperienceBlock(ConstantInt.of(0), props);
    }
}
