package com.diamondskybox.foreverfixes.mixin.integrateddynamics;

import com.diamondskybox.foreverfixes.CableAim;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.cyclops.integrateddynamics.core.block.BlockRayTraceResultComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Integrated Dynamics: cables, parts (interfaces, readers, writers...) and facades could only be right-clicked or broken from
 * particular spots, because the view ray Integrated Dynamics re-casts to find the aimed-at part did not start or point where the
 * crosshair does: MCA's player-height camera only exists in the client, and on a Sable ship the ray ignored the ship's rotation. See
 * {@link CableAim}; when neither applies Integrated Dynamics' own ray is used unchanged.
 */
@Mixin(targets = "org.cyclops.integrateddynamics.core.block.VoxelShapeComponents", remap = false)
public abstract class MixinVoxelShapeComponentsAim
{
	@Shadow(remap = false)
	public abstract BlockRayTraceResultComponent clip(Vec3 startVec, Vec3 endVec, BlockPos pos);

	@Inject(method = "rayTrace(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Lorg/cyclops/integrateddynamics/core/block/BlockRayTraceResultComponent;",
			at = @At("HEAD"), cancellable = true, remap = false, require = 1)
	private void foreverfixes$aimLikeTheCrosshair(BlockPos pos, Entity entity, CallbackInfoReturnable<BlockRayTraceResultComponent> cir)
	{
		if (pos == null || entity == null)
		{
			return;
		}
		final Vec3[] ray = CableAim.ray(pos, entity);
		if (ray != null)
		{
			cir.setReturnValue(this.clip(ray[0], ray[1], pos));
		}
	}
}
