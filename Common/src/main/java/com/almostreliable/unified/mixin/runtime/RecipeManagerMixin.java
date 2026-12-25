package com.almostreliable.unified.mixin.runtime;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;

import com.almostreliable.unified.AlmostUnifiedCommon;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

// inject after most mods but before KubeJS
@Mixin(value = RecipeManager.class, priority = 1_099)
public class RecipeManagerMixin {

    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @WrapOperation(
        method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/world/item/crafting/RecipeMap;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/SimpleJsonResourceReloadListener;scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V")
    )
    private <T> void almostunified$onRecipeReload(
        ResourceManager resourceManager,
        FileToIdConverter lister,
        DynamicOps<JsonElement> ops,
        Codec<T> codec,
        Map<Identifier, T> output,
        Operation<Void> original
    ) {
        // Load the raw JSON. NeoForge's load conditions are still applied by the ops...
        Map<Identifier, JsonElement> recipes = new HashMap<>();
        original.call(resourceManager, lister, ops, ExtraCodecs.JSON, recipes);

        try {
            // noinspection DataFlowIssue
            AlmostUnifiedCommon.onRecipeManagerReload(recipes, registries, (RecipeManager) (Object) this);
        } catch (Exception e) {
            AlmostUnifiedCommon.LOGGER.error(e.getMessage(), e);
        }

        // Decode the modified JSON into the map that vanilla expects
        recipes.forEach((id, json) ->
            codec.parse(ops, json)
                .ifSuccess(recipe -> output.put(id, recipe))
                .ifError(error -> {
                    AlmostUnifiedCommon.LOGGER.error("Couldn't parse recipe '{}': {}", id, error.message());
                    AlmostUnifiedCommon.onRecipeManagerError(id);
                })
        );
    }

    @Inject(method = "apply(Lnet/minecraft/world/item/crafting/RecipeMap;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    private void almostunified$onRecipeReloadEnd(
        RecipeMap recipeMap,
        ResourceManager resourceManager,
        ProfilerFiller profilerFiller,
        CallbackInfo ci
    ) {
        AlmostUnifiedCommon.onRecipeManagerEnd();
    }
}
