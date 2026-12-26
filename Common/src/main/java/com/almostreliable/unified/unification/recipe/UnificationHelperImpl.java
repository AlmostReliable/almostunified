package com.almostreliable.unified.unification.recipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import com.almostreliable.unified.api.AlmostUnified;
import com.almostreliable.unified.api.constant.RecipeConstants;
import com.almostreliable.unified.api.unification.UnificationLookup;
import com.almostreliable.unified.api.unification.recipe.CustomIngredientUnifier;
import com.almostreliable.unified.api.unification.recipe.CustomIngredientUnifierRegistry;
import com.almostreliable.unified.api.unification.recipe.RecipeJson;
import com.almostreliable.unified.api.unification.recipe.UnificationHelper;

import com.google.common.base.Preconditions;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public record UnificationHelperImpl(
    CustomIngredientUnifierRegistry ingredientUnifierRegistry,
    UnificationLookup getUnificationLookup
) implements UnificationHelper {

    // An array in these keys is a list of separate ingredients, while any other array is a choice of different
    // items for the same slot, and that can't contain #tag entries.
    private static final Set<String> INGREDIENT_LIST_KEYS = Set.of(
        RecipeConstants.INPUTS,
        RecipeConstants.INGREDIENTS,
        RecipeConstants.INPUT_ITEMS,
        "children"
    );

    @Nullable
    @Override
    public CustomIngredientUnifier getCustomIngredientUnifier(Identifier type) {
        return ingredientUnifierRegistry.getCustomIngredientUnifier(type);
    }

    @Override
    public boolean unifyInputs(RecipeJson recipe, String... keys) {
        Preconditions.checkArgument(keys.length > 0, "at least one key is required");
        boolean changed = false;

        for (String key : keys) {
            JsonElement jsonElement = recipe.getProperty(key);
            if (jsonElement == null) continue;

            changed |= unifyInputChild(key, jsonElement, r -> recipe.setProperty(key, r));
        }

        return changed;
    }

    @Override
    public boolean unifyInputElement(@Nullable JsonElement jsonElement, String... keys) {
        return jsonElement != null && switch (jsonElement) {
            case JsonArray jsonArray -> unifyInputArray(jsonArray, keys);
            case JsonObject jsonObject -> unifyInputObject(jsonObject, keys);
            default -> false;
        };
    }

    @Override
    public boolean unifyInputArray(JsonArray jsonArray, String... keys) {
        boolean changed = false;

        for (int i = 0; i < jsonArray.size(); i++) {
            int index = i;
            changed |= unifyInputChild("", jsonArray.get(i), r -> jsonArray.set(index, r), keys);
        }

        return changed;
    }

    @Override
    public boolean unifyInputObject(JsonObject jsonObject, String... keys) {
        Boolean modified = handleCustomIngredientUnification(jsonObject);
        if (modified != null) return modified;

        boolean changed = false;

        for (String key : keys.length == 0 ? RecipeConstants.DEFAULT_INPUT_INNER_KEYS : keys) {
            var jsonElement = jsonObject.get(key);
            if (jsonElement == null) continue;

            changed |= unifyInputChild(key, jsonElement, r -> jsonObject.add(key, r));
        }

        changed |= unifyInputTag(jsonObject);
        changed |= unifyInputItem(jsonObject);

        return changed;
    }

    /**
     * The setter is needed because Strings can't be modified, so the method needs a way to change them if the element is a String.
     * If the element is a String, it's replaced by whatever getInputReplacement returns (if it's not null)-
     * If it's a list of Strings which is not a list keu, replace the whole list only if every String gives the same result.
     * Otherwise, use unifyInputElement to look inside arrays and objects.
     */
    private boolean unifyInputChild(String key, JsonElement element, Consumer<JsonElement> setter, String... keys) {
        JsonPrimitive replacement;

        if (element instanceof JsonPrimitive primitive && primitive.isString()) {
            replacement = getInputReplacement(primitive.getAsString());

        } else if (element instanceof JsonArray array && !INGREDIENT_LIST_KEYS.contains(key) &&
            !array.isEmpty() && array.asList().stream().allMatch(e -> e instanceof JsonPrimitive p && !p.getAsString().startsWith("#"))) {
            List<JsonPrimitive> replacements = array.asList().stream().map(e -> getInputReplacement(e.getAsString())).distinct().toList();
            replacement = replacements.size() == 1 ? replacements.getFirst() : null;

        } else {
            return unifyInputElement(element, keys);
        }

        if (replacement == null) return false;
        setter.accept(replacement);
        return true;
    }

    /**
     * Returns the new value if it's configured or null if not.
     */
    private @Nullable JsonPrimitive getInputReplacement(String value) {
        if (value.startsWith("#")) {
            Identifier id = Identifier.tryParse(value.substring(1));
            if (id == null) return null;

            TagKey<Item> tag = TagKey.create(Registries.ITEM, id);
            TagKey<Item> substitute = AlmostUnified.INSTANCE.getRuntimeOrThrow().getTagSubstitutions().getSubstituteTag(tag);
            return substitute == null ? null : new JsonPrimitive("#" + substitute.location());
        }

        Identifier item = Identifier.tryParse(value);
        if (item == null) return null;

        TagKey<Item> tag = getUnificationLookup.getRelevantItemTag(item);
        return tag == null ? null : new JsonPrimitive("#" + tag.location());
    }

    @Override
    public boolean unifyInputTag(JsonObject jsonObject) {
        if (!(jsonObject.get(RecipeConstants.TAG) instanceof JsonPrimitive jsonPrimitive)) return false;

        var tag = TagKey.create(Registries.ITEM, Identifier.parse(jsonPrimitive.getAsString()));
        var substituteTag = AlmostUnified.INSTANCE.getRuntimeOrThrow().getTagSubstitutions().getSubstituteTag(tag);
        if (substituteTag == null) return false;

        jsonObject.addProperty(RecipeConstants.TAG, substituteTag.location().toString());
        return true;
    }

    // TODO: add ignore list for recipes that should not have its inputs converted to tags
    @Override
    public boolean unifyInputItem(JsonObject jsonObject) {
        if (!(jsonObject.get(RecipeConstants.ITEM) instanceof JsonPrimitive jsonPrimitive)) return false;

        Identifier item = Identifier.parse(jsonPrimitive.getAsString());
        var tag = getUnificationLookup.getRelevantItemTag(item);
        if (tag != null) {
            jsonObject.remove(RecipeConstants.ITEM);
            jsonObject.addProperty(RecipeConstants.TAG, tag.location().toString());
            return true;
        }

        return false;
    }

    @Override
    public boolean unifyOutputs(RecipeJson recipe, String... keys) {
        return unifyOutputs(recipe, true, keys);
    }

    @Override
    public boolean unifyOutputs(RecipeJson recipe, boolean tagsToItems, String... keys) {
        Preconditions.checkArgument(keys.length > 0, "at least one key is required");
        boolean changed = false;

        for (String key : keys) {
            JsonElement jsonElement = recipe.getProperty(key);
            if (jsonElement == null) continue;

            if (jsonElement instanceof JsonPrimitive jsonPrimitive) {
                var replacement = handleOutputItemReplacement(jsonPrimitive);
                if (replacement == null) continue;
                recipe.setProperty(key, replacement);
                changed = true;
                continue;
            }

            changed |= unifyOutputElement(jsonElement, tagsToItems);
        }

        return changed;
    }

    @Override
    public boolean unifyOutputs(RecipeJson recipe, String key, boolean tagsToItems, String... innerKeys) {
        Preconditions.checkArgument(innerKeys.length > 0, "at least one inner key is required");
        return unifyOutputElement(recipe.getProperty(key), tagsToItems, innerKeys);
    }

    @Override
    public boolean unifyOutputElement(@Nullable JsonElement json, boolean tagsToItems, String... keys) {
        return json != null && switch (json) {
            case JsonArray jsonArray -> unifyOutputArray(jsonArray, tagsToItems, keys);
            case JsonObject jsonObject -> unifyOutputObject(jsonObject, tagsToItems, keys);
            default -> false;
        };
    }

    @Override
    public boolean unifyOutputArray(JsonArray jsonArray, boolean tagsToItems, String... keys) {
        boolean changed = false;

        for (JsonElement jsonElement : jsonArray) {
            changed |= unifyOutputElement(jsonElement, tagsToItems, keys);
        }

        return changed;
    }

    @Override
    public boolean unifyOutputObject(JsonObject jsonObject, boolean tagsToItems, String... keys) {
        Boolean modified = handleCustomIngredientUnification(jsonObject);
        if (modified != null) return modified;

        boolean changed = false;

        for (String key : keys.length == 0 ? RecipeConstants.DEFAULT_OUTPUT_INNER_KEYS : keys) {
            var jsonElement = jsonObject.get(key);
            if (jsonElement == null) continue;

            changed |= unifyOutputElement(jsonElement, tagsToItems, keys);
        }

        changed |= unifyOutputTag(jsonObject, tagsToItems);
        changed |= unifyOutputItem(jsonObject);

        return changed;
    }

    @Override
    public boolean unifyOutputTag(JsonObject jsonObject, boolean tagsToItems) {
        if (!(jsonObject.get(RecipeConstants.TAG) instanceof JsonPrimitive jsonPrimitive)) return false;

        var tag = TagKey.create(Registries.ITEM, Identifier.parse(jsonPrimitive.getAsString()));

        if (tagsToItems) {
            return handleTagToItemReplacement(jsonObject, tag);
        }

        var substituteTag = AlmostUnified.INSTANCE.getRuntimeOrThrow().getTagSubstitutions().getSubstituteTag(tag);
        if (substituteTag == null) return false;

        jsonObject.addProperty(RecipeConstants.TAG, substituteTag.location().toString());
        return true;
    }

    @Override
    public boolean handleTagToItemReplacement(JsonObject jsonObject, TagKey<Item> tag) {
        return handleTagToItemReplacement(jsonObject, RecipeConstants.ITEM, tag);
    }

    @Override
    public boolean handleTagToItemReplacement(JsonObject jsonObject, String key, TagKey<Item> tag) {
        var entry = getUnificationLookup.getTagTargetItem(tag);
        if (entry == null) return false;

        jsonObject.remove(RecipeConstants.TAG);
        jsonObject.addProperty(key, entry.id().toString());
        return true;
    }

    @Override
    public boolean unifyOutputItem(JsonObject jsonObject) {
        boolean changed = unifyOutputItem(jsonObject, RecipeConstants.ITEM);
        changed |= unifyOutputItem(jsonObject, RecipeConstants.ID);
        return changed;
    }

    @Override
    public boolean unifyOutputItem(JsonObject jsonObject, String key) {
        if (!(jsonObject.get(key) instanceof JsonPrimitive jsonPrimitive)) return false;

        JsonPrimitive replacement = handleOutputItemReplacement(jsonPrimitive);
        if (replacement == null) return false;

        jsonObject.addProperty(key, replacement.getAsString());
        return true;
    }

    @Override
    @Nullable
    public JsonPrimitive handleOutputItemReplacement(JsonPrimitive jsonPrimitive) {
        Identifier item = Identifier.parse(jsonPrimitive.getAsString());
        var entry = getUnificationLookup.getVariantItemTarget(item);
        if (entry == null || entry.id().equals(item)) return null;
        return new JsonPrimitive(entry.id().toString());
    }

    /**
     * Handles custom ingredient unification.
     * <p>
     * This method checks if the given {@link JsonObject} has a {@code type} property and if a
     * {@link CustomIngredientUnifier} is associated with that type. If not, it will return null and the default logic
     * should continue. Otherwise, it will return whether the {@link CustomIngredientUnifier} modified the
     * {@link JsonObject}.
     *
     * @param jsonObject the ingredient {@link JsonObject} to unify
     * @return true if the ingredient was changed, false otherwise, or null if no unifier was found
     */
    @Nullable
    private Boolean handleCustomIngredientUnification(JsonObject jsonObject) {
        if (!(jsonObject.get("type") instanceof JsonPrimitive jsonPrimitive)) {
            return null;
        }

        Identifier type = Identifier.tryParse(jsonPrimitive.getAsString());
        if (type == null) return null;

        CustomIngredientUnifier unifier = getCustomIngredientUnifier(type);
        if (unifier == null) return null;

        jsonObject.remove("type"); // avoids looping when calling helper methods within ingredient unifiers
        boolean changed = unifier.unify(this, jsonObject);
        jsonObject.addProperty("type", type.toString());

        return changed;
    }
}
