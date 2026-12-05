package com.diamondskybox.foreverfixes.mixin.stepup;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/**
 * While a player sits at a Create: Step Up mech controller, the controller sends them a status update every 4 ticks, and that
 * update reads its "no ship" id from PilotView, a client-only class (it uses Minecraft.player). A dedicated server cannot load it,
 * so the first update crashed the server. The same id (all zeros, as PilotView defines it) now comes from here.
 */
@Mixin(targets = "dev.moddew.roboleg.SynchronizerEntity", remap = false)
public abstract class MixinSynchronizerServerTick
{
	@Unique
	private static final UUID foreverfixes$NONE = new UUID(0L, 0L);

	@Redirect(method = "serverTick()V", at = @At(value = "FIELD", target = "Ldev/moddew/roboleg/PilotView;NONE:Ljava/util/UUID;",
			opcode = Opcodes.GETSTATIC), remap = false, require = 2, allow = 2)
	private UUID foreverfixes$noneId()
	{
		return foreverfixes$NONE;
	}
}
