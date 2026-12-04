package com.diamondskybox.foreverfixes.mixin.chromewaremca;

import com.diamondskybox.foreverfixes.McaHead;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Chromeware's optic customisation: the eye-placement grid sits on the Minecraft skin's face (blit of the 8x8 face, then the hat).
 * With an MCA body it sits on MCA's face instead, drawn flat into the same box (see {@link McaHead#drawFlatFace}).
 */
@Mixin(targets = "com.chromeware.client.cyberware.EyeEditor", remap = false)
public abstract class MixinEyeEditorMcaFace
{
	@Unique
	private static boolean foreverfixes$mcaFaceDrawn;

	@WrapOperation(method = "draw", remap = false, require = 1,
			at = @At(value = "INVOKE", ordinal = 0,
					target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"))
	private void foreverfixes$mcaFace(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h, float u, float v, int uw, int vh,
			int tw, int th, Operation<Void> original)
	{
		foreverfixes$mcaFaceDrawn = McaHead.drawFlatFace(Minecraft.getInstance().player, graphics, x, y, w, h);
		if (!foreverfixes$mcaFaceDrawn)
		{
			original.call(graphics, texture, x, y, w, h, u, v, uw, vh, tw, th);
		}
	}

	@WrapOperation(method = "draw", remap = false, require = 1,
			at = @At(value = "INVOKE", ordinal = 1,
					target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"))
	private void foreverfixes$mcaFaceHat(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h, float u, float v, int uw, int vh,
			int tw, int th, Operation<Void> original)
	{
		if (!foreverfixes$mcaFaceDrawn)
		{
			original.call(graphics, texture, x, y, w, h, u, v, uw, vh, tw, th);
		}
	}
}
