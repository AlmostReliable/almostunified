package com.almostreliable.unified.compat.viewer;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class CRTLookup {
    // Minecraft made a weird decision and since 1.21.2 recipes are no longer synced with the client,
    // so they have to be manually synced (https://neoforged.net/news/21.2release/)
    private static final Map<String, ClientRecipeTracker> TRACKERS = new HashMap<>();

    private CRTLookup() {}

    @Nullable
    public static ClientRecipeTracker.ClientRecipeLink getLink(Identifier recipeId) {
        ClientRecipeTracker tracker = TRACKERS.get(recipeId.getNamespace());
        return tracker == null ? null : tracker.getLink(recipeId);
    }

    public static void update(Iterable<RecipeHolder<ClientRecipeTracker>> holders) {
        TRACKERS.clear();
        for (var holder : holders) {
            ClientRecipeTracker tracker = holder.value();
            TRACKERS.put(tracker.namespace(), tracker);
        }
    }

    public static void clear() {
        TRACKERS.clear();
    }
}
