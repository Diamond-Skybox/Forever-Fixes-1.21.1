package com.diamondskybox.foreverfixes.mixin.c2meopencl;

import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * C2ME OpenCL 0.4.0-alpha.0.124: dimensions whose default block is already in its fixed block table (air, water, lava, granite,
 * tuff, ...) froze the server on their first chunk. defaultMappings only fills slot 2 ("the dimension's default block") when
 * that block is not in the table yet, so for Stargate Journey's Destiny (sgjourney:void, default_block air) slot 2 stayed null.
 * zFastNoise reads slot 2 as the default block for every chunk it copies (FastCopyBufferDataIntoChunks.copyDataIntoChunk) and
 * the heightmap pass called Heightmap.isAir on null: the chunk future failed, nothing retries it on the CPU, and the main thread
 * waited on that chunk forever. Slot 2 now always holds the default block. The block-to-id map is left alone, so the ids the
 * GPU code is given (toId) do not change.
 */
@Mixin(targets = "com.ishland.c2me.opts.accel.opencl.common.compiler.emitters.misc.CLBlockStateMappings", remap = false)
public abstract class MixinCLBlockStateMappingsDefaultBlock
{
	@Inject(method = "defaultMappings(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)Lcom/ishland/c2me/opts/accel/opencl/common/compiler/emitters/misc/CLBlockStateMappings;",
			remap = false, require = 1, at = @At("RETURN"))
	private static void foreverfixes$fillDefaultBlockSlot(BlockState defaultBlock, BlockState defaultFluid, CallbackInfoReturnable<Object> cir)
	{
		final Object mappings = cir.getReturnValue();
		if (defaultBlock == null || !(mappings instanceof AccessorCLBlockStateMappings accessor))
		{
			return;
		}
		final BlockState[] states = accessor.foreverfixes$getIdToBlockState();
		if (states.length > 2 && states[2] == null)
		{
			states[2] = defaultBlock;
		}
	}
}
