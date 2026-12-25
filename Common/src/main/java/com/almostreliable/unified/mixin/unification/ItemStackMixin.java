package com.almostreliable.unified.mixin.unification;

import com.almostreliable.unified.api.AlmostUnified;
import com.almostreliable.unified.api.AlmostUnifiedRuntime;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Repairable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin {

    @Inject(method = "isValidRepairItem", at = @At("HEAD"), cancellable = true)
    private void almostunified$onRepair(ItemStack item, CallbackInfoReturnable<Boolean> cir) {
        AlmostUnifiedRuntime runtime = AlmostUnified.INSTANCE.getRuntime();
        if (runtime == null) return;

        ItemStack itemStack = (ItemStack) (Object) this;
        Repairable repairable = itemStack.get(DataComponents.REPAIRABLE);
        if (repairable == null || repairable.items().size() == 0) return;

        Ingredient repairIngredient = Ingredient.of(repairable.items());
        if (runtime.getUnificationLookup().isUnifiedIngredientItem(repairIngredient, item)) {
            cir.setReturnValue(true);
        }
    }
}