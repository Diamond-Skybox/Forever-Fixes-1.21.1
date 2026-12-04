package com.diamondskybox.foreverfixes.mixin.c2meopencl;

import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.ishland.c2me.opts.accel.opencl.common.compiler.emitters.misc.CLBlockStateMappings", remap = false)
public interface AccessorCLBlockStateMappings
{
	@Accessor(value = "idToBlockState", remap = false)
	BlockState[] foreverfixes$getIdToBlockState();
}
