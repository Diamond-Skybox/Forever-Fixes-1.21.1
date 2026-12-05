package com.diamondskybox.foreverfixes.mixin.simpleclouds;

import dev.nonamecrackers2.simpleclouds.client.mesh.chunk.MeshChunk;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Simple Clouds rebuilds its grid of cloud mesh chunks around the camera every few frames, but only the chunks in view; the others
 * keep whatever they last held. Those old meshes were still drawn: the cloud shadow map draws every chunk regardless of view, so
 * chunks behind the player kept casting shadows from clouds that had long drifted on (also while standing still), and after
 * moving 32+ blocks the grid shifts while skipped chunks keep geometry at their old place, leaving patches of frozen cloud that
 * show whenever they are on screen. A skipped chunk is now emptied once its mesh is for an old grid position, or once it has not
 * been rebuilt for 10 seconds (past Simple Clouds' 6 s staleness limit, so a rebuilt chunk fades back in, and past the longest
 * Better Simple Clouds holds a distant chunk in view, 5 s x jitter <= 1.25). Chunks in view are rebuilt as before; emptying a
 * chunk is only a count reset.
 */
@Mixin(targets = "dev.nonamecrackers2.simpleclouds.client.mesh.generator.CloudMeshGenerator", remap = false)
public abstract class MixinCloudMeshGeneratorStaleChunks
{
	@Unique
	private static final int foreverfixes$STALE_TICKS = 200; // > TICKS_UNTIL_FADE_RESET (120) and > BSC's max far-ring hold (125)

	@Inject(method = "queueChunkMeshGenTaskOrClear(Ldev/nonamecrackers2/simpleclouds/client/mesh/chunk/MeshChunk;IFFLnet/minecraft/client/renderer/culling/Frustum;)Z",
			at = @At("RETURN"), remap = false, require = 1)
	private void foreverfixes$clearStaleChunk(MeshChunk chunk, int chunkIndex, float meshGenOffsetX, float meshGenOffsetZ, Frustum frustum,
			CallbackInfoReturnable<Boolean> cir)
	{
		if (cir.getReturnValueZ() || chunk == null)
		{
			return; // queued for a rebuild this round
		}
		final boolean hasMesh = chunk.getOpaqueBuffers().getElementCount() > 0
				|| chunk.getTransparentBuffers().map(buffers -> buffers.getElementCount() > 0).orElse(false);
		if (!hasMesh)
		{
			return;
		}
		// a rebuilt chunk's bounds are its prepared bounds plus the grid offset it was built at (same float arithmetic as Simple Clouds)
		final AABB bounds = chunk.getChunkInfo().bounds();
		final boolean oldGrid = chunk.getBoundsMinX() != (float) bounds.minX + meshGenOffsetX
				|| chunk.getBoundsMinZ() != (float) bounds.minZ + meshGenOffsetZ;
		if (oldGrid || chunk.getTicksSinceLastGen() > foreverfixes$STALE_TICKS)
		{
			chunk.clearChunk();
		}
	}
}
