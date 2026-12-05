package com.diamondskybox.foreverfixes.mixin.sable;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Breaking blocks off a Sable ship can split off an empty (0x0x0) sub-level whose pose is garbage, and items dropped there come
 * out of Sable's ship collision with an infinite or enormous position or movement. Vanilla collision (with Lithium's block sweep)
 * then walks every block between the item's start and end, billions of positions, and the server hangs inside that one tick
 * for good. Before collision runs, an entity whose position is not a real number is now removed (players are only held in
 * place), and a movement that is not a real number, or that would sweep more blocks than Sable itself allows for a ship
 * (500x500x500), is cancelled and the entity's velocity cleared. Normal movement, however fast, is untouched.
 */
@Mixin(value = Entity.class, remap = false)
public abstract class MixinEntityRunawayCollide
{
	@Unique
	private static final double foreverfixes$MAX_SWEEP_VOLUME = 1.25E8; // Sable's own limit for a ship collision sweep
	@Unique
	private static final Logger foreverfixes$LOGGER = LoggerFactory.getLogger("ForeverFixes");
	@Unique
	private static final AtomicInteger foreverfixes$reports = new AtomicInteger();

	@Inject(method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true,
			remap = false, require = 1)
	private void foreverfixes$stopRunawaySweep(Vec3 movement, CallbackInfoReturnable<Vec3> cir)
	{
		final Entity self = (Entity) (Object) this;
		final AABB box = self.getBoundingBox();
		final boolean badPosition = !foreverfixes$finite(box.minX, box.minY, box.minZ) || !foreverfixes$finite(box.maxX, box.maxY, box.maxZ)
				|| !foreverfixes$finite(self.getX(), self.getY(), self.getZ());
		if (!badPosition && movement != null && foreverfixes$finite(movement.x, movement.y, movement.z)
				&& (box.getXsize() + Math.abs(movement.x)) * (box.getYsize() + Math.abs(movement.y)) * (box.getZsize() + Math.abs(movement.z))
						<= foreverfixes$MAX_SWEEP_VOLUME)
		{
			return;
		}

		final boolean remove = badPosition && !(self instanceof Player) && !self.level().isClientSide();
		foreverfixes$report(self, movement, remove);
		self.setDeltaMovement(Vec3.ZERO);
		if (remove)
		{
			self.discard();
		}
		cir.setReturnValue(Vec3.ZERO);
	}

	@Unique
	private static boolean foreverfixes$finite(double x, double y, double z)
	{
		return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
	}

	@Unique
	private static void foreverfixes$report(Entity entity, Vec3 movement, boolean removed)
	{
		final int n = foreverfixes$reports.incrementAndGet();
		if (n <= 20 || n % 1000 == 0)
		{
			foreverfixes$LOGGER.warn("Runaway entity movement stopped ({}): {} {} in {} at ({}, {}, {}), movement {}{}", n,
					BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), entity.getUUID(), entity.level().dimension().location(),
					entity.getX(), entity.getY(), entity.getZ(), movement, removed ? ", entity removed (position is not a number)" : "");
		}
	}
}
