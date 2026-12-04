package com.diamondskybox.foreverfixes.mixin.apprenticecodex;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apprentice Codex asks whether an item is an overcharged Spellcharged Greatsword every time Better Combat looks up an item's weapon
 * attributes, which happens hundreds of times a frame for every held and worn item. When no integrated server is running (a client on
 * a dedicated server), that check copied the item's whole custom-data tag before testing whether it is a greatsword at all: about 4%
 * of the client's render thread. Anything that is not a greatsword now answers "not overcharged" straight away, as it did before,
 * without the copy.
 */
@Mixin(targets = "jp.aquafactory.apprenticecodex.item.spellchargedgreatsword.SpellchargedGreatsword", remap = false)
public abstract class MixinSpellchargedGreatswordCheck
{
	@Unique
	private static Class<?> foreverfixes$greatsword;

	@Unique
	private static boolean foreverfixes$notGreatsword(ItemStack stack)
	{
		if (stack == null || stack.isEmpty())
		{
			return true;
		}
		Class<?> type = foreverfixes$greatsword;
		if (type == null)
		{
			// this code runs inside the greatsword class itself
			type = foreverfixes$greatsword = java.lang.invoke.MethodHandles.lookup().lookupClass();
		}
		return !type.isInstance(stack.getItem());
	}

	@Inject(method = "isOverchargeActive(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
	private static void foreverfixes$skipOtherItems(ItemStack stack, CallbackInfoReturnable<Boolean> cir)
	{
		if (foreverfixes$notGreatsword(stack))
		{
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "hasOverchargeState(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
	private static void foreverfixes$skipOtherItemsState(ItemStack stack, CallbackInfoReturnable<Boolean> cir)
	{
		if (foreverfixes$notGreatsword(stack))
		{
			cir.setReturnValue(false);
		}
	}
}
