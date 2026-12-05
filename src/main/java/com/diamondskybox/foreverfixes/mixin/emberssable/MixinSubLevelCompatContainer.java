package com.diamondskybox.foreverfixes.mixin.emberssable;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import java.util.UUID;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Embers: to find a Sable sub-level (a ship), SubLevelCompat looks up Sable's methods by reflection. Sable's SubLevelContainer has a
 * getContainer overload that takes a ClientLevel, and listing that class's methods (to find getContainer, or getSubLevel, which the
 * server's container inherits from it) makes a dedicated server try to load ClientLevel and fail. Embers treated every ship as
 * missing: the Tinker Hammer could not link an ejector, emitter or relay on a ship, and nothing fired to a target there. The
 * container and the ship are now fetched with direct calls.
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

	@Inject(method = "getSubLevel(Lnet/minecraft/world/level/Level;Ljava/util/UUID;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true,
			remap = false, require = 1)
	private static void foreverfixes$directSubLevel(Level level, UUID id, CallbackInfoReturnable<Object> cir)
	{
		if (level == null || id == null)
		{
			cir.setReturnValue(null);
			return;
		}
		final SubLevelContainer container = SubLevelContainer.getContainer(level);
		cir.setReturnValue(container == null ? null : container.getSubLevel(id));
	}
}
