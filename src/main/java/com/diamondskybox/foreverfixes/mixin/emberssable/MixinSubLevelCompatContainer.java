package com.diamondskybox.foreverfixes.mixin.emberssable;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Embers: to find a Sable sub-level (a ship), SubLevelCompat lists every public method of Sable's SubLevelContainer by reflection to
 * pick out getContainer. One overload takes a ClientLevel, which a dedicated server cannot load, so the lookup failed and Embers
 * treated every ship as missing: the Tinker Hammer could not link an ejector, emitter or relay on a ship, and nothing fired to a
 * target there. The container now comes from Sable's getContainer(Level) directly.
 */
@Mixin(targets = "com.rekindled.embers.compat.sublevel.SubLevelCompat", remap = false)
public abstract class MixinSubLevelCompatContainer
{
	@Inject(method = "getContainer(Lnet/minecraft/world/level/Level;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, remap = false,
			require = 1)
	private static void foreverfixes$directContainer(Level level, CallbackInfoReturnable<Object> cir)
	{
		cir.setReturnValue(level == null ? null : SubLevelContainer.getContainer(level));
	}
}
