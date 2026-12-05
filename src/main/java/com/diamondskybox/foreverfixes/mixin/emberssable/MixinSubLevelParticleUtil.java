package com.diamondskybox.foreverfixes.mixin.emberssable;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Embers on a Sable ship: block particles (ember glow, sparks, smoke) were turned into world positions by Embers before spawning,
 * so Sable no longer knew they belonged to the ship. They stayed where they appeared while the block sailed on. A particle that
 * appears at the block's own (ship-local) position is placed in the world and carried along with the ship by Sable itself, and Sable
 * also sends server particles from ship positions to nearby players, so blocks on a ship now hand their local position straight on.
 * Blocks elsewhere (and on Create contraptions) keep Embers' own handling.
 */
@Mixin(targets = "com.rekindled.embers.util.SubLevelParticleUtil", remap = false)
public abstract class MixinSubLevelParticleUtil
{
	@Inject(method = "add(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",
			at = @At("HEAD"), cancellable = true, remap = false, require = 1)
	private static void foreverfixes$addOnShip(BlockEntity source, ParticleOptions particle, double x, double y, double z, double velocityX,
			double velocityY, double velocityZ, CallbackInfo ci)
	{
		final Level level = source == null ? null : source.getLevel();
		if (level != null && Sable.HELPER.getContaining(source) != null)
		{
			level.addParticle(particle, x, y, z, velocityX, velocityY, velocityZ);
			ci.cancel();
		}
	}

	@Inject(method = "send(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)V",
			at = @At("HEAD"), cancellable = true, remap = false, require = 1)
	private static void foreverfixes$sendOnShip(BlockEntity source, ParticleOptions particle, double x, double y, double z, int count,
			double spreadX, double spreadY, double spreadZ, double speed, CallbackInfo ci)
	{
		if (source != null && source.getLevel() instanceof ServerLevel level && Sable.HELPER.getContaining(source) != null)
		{
			level.sendParticles(particle, x, y, z, count, spreadX, spreadY, spreadZ, speed);
			ci.cancel();
		}
	}
}
