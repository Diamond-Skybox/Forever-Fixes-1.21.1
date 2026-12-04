package com.diamondskybox.foreverfixes.mixin.chromewaremca;

import com.diamondskybox.foreverfixes.McaHead;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Chromeware's optic customisation: the turning head preview is drawn with the Minecraft skin (head, then hat). With an MCA body it
 * shows MCA's head instead (skin, face, clothing and hair layers, see {@link McaHead}); the optic overlay still goes on top.
 */
@Mixin(targets = "com.chromeware.client.cyberware.ImplantPreview", remap = false)
public abstract class MixinImplantPreviewMcaHead
{
	@Unique
	private static boolean foreverfixes$mcaHeadDrawn;

	@WrapOperation(method = "head", remap = false, require = 1,
			at = @At(value = "INVOKE", ordinal = 0,
					target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"))
	private static void foreverfixes$mcaHead(ModelPart head, PoseStack pose, VertexConsumer buffer, int light, int overlay, Operation<Void> original,
			@Local(argsOnly = true) GuiGraphics graphics)
	{
		foreverfixes$mcaHeadDrawn = McaHead.draw(Minecraft.getInstance().player, pose, graphics.bufferSource(), light);
		if (!foreverfixes$mcaHeadDrawn)
		{
			original.call(head, pose, buffer, light, overlay);
		}
	}

	@WrapOperation(method = "head", remap = false, require = 1,
			at = @At(value = "INVOKE", ordinal = 1,
					target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"))
	private static void foreverfixes$mcaHat(ModelPart hat, PoseStack pose, VertexConsumer buffer, int light, int overlay, Operation<Void> original)
	{
		if (!foreverfixes$mcaHeadDrawn)
		{
			original.call(hat, pose, buffer, light, overlay);
		}
	}
}
