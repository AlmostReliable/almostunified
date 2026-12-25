package com.almostreliable.unified;

import com.almostreliable.unified.compat.viewer.CRTLookup;
import com.almostreliable.unified.compat.viewer.ClientRecipeTracker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;

public class AlmostUnifiedFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Runs on the client: syncs the recipes
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> CRTLookup.update(recipes.getAllOfType(ClientRecipeTracker.TYPE)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CRTLookup.clear());
    }
}
