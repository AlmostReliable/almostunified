package com.almostreliable.unified.compat.unification;

import com.almostreliable.unified.api.constant.RecipeConstants;
import com.almostreliable.unified.api.unification.recipe.RecipeJson;
import com.almostreliable.unified.api.unification.recipe.RecipeUnifier;
import com.almostreliable.unified.api.unification.recipe.UnificationHelper;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

public class EnvironmentalTechRecipeUnifier implements RecipeUnifier {

    private static final String RAW_ITEM = "raw:item";
    private static final String RAW_ITEM_TAG = "raw:item_tag";
    private static final String SELECTOR = "selector";

    @Override
    public void unify(UnificationHelper helper, RecipeJson recipe) {
        if (!(recipe.getProperty(RecipeConstants.ITEM) instanceof JsonObject drop)) return;

        if (drop.has(RAW_ITEM)) {
            helper.unifyOutputItem(drop, RAW_ITEM);
            return;
        }

        if (!(drop.get(RAW_ITEM_TAG) instanceof JsonPrimitive tagPrimitive)) return;

        var tagId = ResourceLocation.parse(tagPrimitive.getAsString());
        var tag = TagKey.create(Registries.ITEM, tagId);
        if (!helper.handleTagToItemReplacement(drop, RAW_ITEM, tag)) return;

        drop.remove(RAW_ITEM_TAG);
        drop.remove(SELECTOR);
    }
}
