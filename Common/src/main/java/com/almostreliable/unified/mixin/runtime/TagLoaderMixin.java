package com.almostreliable.unified.mixin.runtime;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import com.almostreliable.unified.core.TagReloadHandler;
import com.almostreliable.unified.utils.Utils;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mixin(TagLoader.class)
public class TagLoaderMixin {

    @Unique
    private static final Map<String, Map<?, ?>> almostunified$PREPARED = new HashMap<>();

    @Shadow
    @Final
    private String directory;

    /**
     * Since 1.21.2, every registry is built and then copied before the same thing happens for the next registry.
     * However, the mod needs item and block tags at the same time, so both are built and modified before vanilla starts.
     */
    @Inject(method = "loadTagsForExistingRegistries", at = @At("HEAD"))
    private static void almostunified$prepareTags(
        ResourceManager resourceManager,
        RegistryAccess registryAccess,
        CallbackInfoReturnable<List<Registry.PendingTags<?>>> cir
    ) {
        almostunified$PREPARED.clear();

        Optional<Registry<Item>> itemRegistry = registryAccess.lookup(Registries.ITEM);
        Optional<Registry<Block>> blockRegistry = registryAccess.lookup(Registries.BLOCK);
        if (itemRegistry.isEmpty() || blockRegistry.isEmpty()) return;

        String itemDirectory = Registries.tagsDirPath(Registries.ITEM);
        TagLoader<?> itemLoader = new TagLoader<>(TagLoader.ElementLookup.fromFrozenRegistry(itemRegistry.get()), itemDirectory);
        Map<Identifier, Collection<Holder<Item>>> itemTags = Utils.cast(itemLoader.build(itemLoader.load(resourceManager)));

        String blockDirectory = Registries.tagsDirPath(Registries.BLOCK);
        TagLoader<?> blockLoader = new TagLoader<>(TagLoader.ElementLookup.fromFrozenRegistry(blockRegistry.get()), blockDirectory);
        Map<Identifier, Collection<Holder<Block>>> blockTags = Utils.cast(blockLoader.build(blockLoader.load(resourceManager)));

        TagReloadHandler.initItemTags(itemTags);
        TagReloadHandler.initBlockTags(blockTags);
        TagReloadHandler.run();

        almostunified$PREPARED.put(itemDirectory, itemTags);
        almostunified$PREPARED.put(blockDirectory, blockTags);
    }

    /**
     * Set the modified tags in vanilla instead of the ones it built.
     */
    @Inject(method = "build(Ljava/util/Map;)Ljava/util/Map;", at = @At("RETURN"), cancellable = true)
    private void almostunified$useModifiedTags(
        Map<Identifier, List<TagLoader.EntryWithSource>> builders,
        CallbackInfoReturnable<Map<?, ?>> cir
    ) {
        Map<?, ?> prepared = almostunified$PREPARED.remove(directory);
        if (prepared != null) {
            cir.setReturnValue(prepared);
        }
    }
}
