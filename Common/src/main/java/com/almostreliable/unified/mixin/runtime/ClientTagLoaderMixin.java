package com.almostreliable.unified.mixin.runtime;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = TagLoader.class, priority = 900)
public class ClientTagLoaderMixin {

    @Inject(method = "loadTagsForExistingRegistries", at = @At("HEAD"), cancellable = true)
    private static void almostunified$keepServerTags(
        ResourceManager resourceManager,
        RegistryAccess registryAccess,
        CallbackInfoReturnable<List<Registry.PendingTags<?>>> cir
    ) {
        Minecraft mc = Minecraft.getInstance();
        boolean isRei = StackWalker.getInstance().walk(frames -> frames.anyMatch(f -> f.getClassName().startsWith("me.shedaniel.rei.")));

        if (isRei && mc.getConnection() != null && mc.getSingleplayerServer() == null) {
            cir.setReturnValue(List.of());
        }
    }
}