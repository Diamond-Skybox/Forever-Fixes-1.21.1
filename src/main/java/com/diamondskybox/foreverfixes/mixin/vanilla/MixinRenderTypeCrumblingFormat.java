package com.diamondskybox.foreverfixes.mixin.vanilla;

import com.diamondskybox.foreverfixes.ForeverFixesConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The block-breaking crack overlay is drawn by mirroring a block entity's vertices into the crumbling buffer, which needs a normal
 * (to place the crack texture) and a lightmap value on every vertex. A render type whose format has neither but is flagged to
 * affect crumbling (Embers' Crystal Cell crystal: position, texture, colour) crashed the client with "Missing elements in vertex:
 * UV0, UV2, Normal" as soon as someone started breaking the block. Such render types no longer take the overlay; the block's own
 * model still shows the cracks.
 */
@Mixin(value = RenderType.class, remap = false)
public abstract class MixinRenderTypeCrumblingFormat
{
	@Shadow(remap = false)
	public abstract VertexFormat format();

	@ModifyReturnValue(method = "affectsCrumbling()Z", remap = false, require = 1, at = @At("RETURN"))
	private boolean foreverfixes$onlyFormatsTheOverlayCanUse(boolean affects)
	{
		if (affects && ForeverFixesConfig.enabled(ForeverFixesConfig.CRUMBLING_FORMAT_GUARD))
		{
			VertexFormat format = this.format();
			return format.contains(VertexFormatElement.NORMAL) && format.contains(VertexFormatElement.UV2);
		}
		return affects;
	}
}
