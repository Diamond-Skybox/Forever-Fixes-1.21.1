package com.diamondskybox.foreverfixes;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

/**
 * MCA's head, for mods that draw the player's head themselves (Chromeware's optic preview and eye editor). MCA paints a player who
 * uses its villager renderer with four layers it adds to PlayerRenderer (skin, face, clothing, hair), each with its own model,
 * texture and tint; the face layer also builds the eye textures and blinks. This runs each of those layers' own
 * {@code renderFinal} with only the head and hat showing and the head at the origin, so the look always matches MCA's. Any lookup
 * failure means "not drawn", so the caller falls back to the Minecraft skin.
 */
public final class McaHead
{
	private static boolean lookedUp;
	private static Method useVillagerRenderer;
	private static Class<?> villagerLayer;
	private static Field layerModel;
	private static Method renderFinal;
	private static Field layers;

	private McaHead()
	{
	}

	private static synchronized void lookUp()
	{
		if (lookedUp)
		{
			return;
		}
		lookedUp = true;
		try
		{
			useVillagerRenderer = Class.forName("net.conczin.mca.MCAClient").getMethod("useVillagerRenderer", UUID.class);
			villagerLayer = Class.forName("net.conczin.mca.client.render.layer.VillagerLayer");
			layerModel = villagerLayer.getField("model");
			renderFinal = villagerLayer.getMethod("renderFinal", PoseStack.class, MultiBufferSource.class, int.class, LivingEntity.class,
					float.class, boolean.class, boolean.class);
			layers = LivingEntityRenderer.class.getDeclaredField("layers");
			layers.setAccessible(true);
		}
		catch (ReflectiveOperationException | RuntimeException e)
		{
			ForeverFixes.LOGGER.warn("MCA heads for other mods' previews are not available ({}); they keep the Minecraft skin", e.toString());
			useVillagerRenderer = null;
		}
	}

	/** Whether MCA draws this player with its villager look (the same check its layers make for players). */
	public static boolean active(AbstractClientPlayer player)
	{
		lookUp();
		if (useVillagerRenderer == null || player == null)
		{
			return false;
		}
		try
		{
			return (boolean) useVillagerRenderer.invoke(null, player.getUUID());
		}
		catch (ReflectiveOperationException | RuntimeException e)
		{
			return false;
		}
	}

	/**
	 * Draws MCA's head layers for this player at the current pose, with the head part at the origin (as an unposed player model's
	 * head is). Returns false if nothing was drawn, so the caller draws its own head.
	 */
	public static boolean draw(AbstractClientPlayer player, PoseStack pose, MultiBufferSource buffers, int light)
	{
		if (!active(player))
		{
			return false;
		}
		final EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
		if (!(renderer instanceof PlayerRenderer playerRenderer))
		{
			return false;
		}
		boolean drawn = false;
		try
		{
			final float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
			for (Object layer : (List<?>) layers.get(playerRenderer))
			{
				if (!villagerLayer.isInstance(layer) || !(layerModel.get(layer) instanceof HumanoidModel<?> model))
				{
					continue;
				}
				final ModelPart[] parts = { model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg };
				final boolean[] shown = new boolean[parts.length];
				for (int i = 0; i < parts.length; i++)
				{
					shown[i] = parts[i].visible;
				}
				model.setAllVisible(false);
				model.head.visible = true;
				model.hat.visible = true;
				atOrigin(model.head);
				atOrigin(model.hat);
				try
				{
					renderFinal.invoke(layer, pose, buffers, light, player, partialTick, true, false);
					drawn = true;
				}
				finally
				{
					// MCA copies the parent model's visibility and pose into its layers before every world render; this only
					// keeps the frame's other draws of the same models as they were.
					for (int i = 0; i < parts.length; i++)
					{
						parts[i].visible = shown[i];
					}
				}
			}
		}
		catch (ReflectiveOperationException | RuntimeException e)
		{
			ForeverFixes.LOGGER.warn("MCA head for a preview failed: {}", e.toString());
			return drawn;
		}
		return drawn;
	}

	/**
	 * MCA's face as a flat picture filling the box (x, y, w, h), in place of a blit of the skin's 8x8 face and hat. The head is drawn
	 * facing the screen and only the faces looking at the screen are kept, pressed onto the GUI plane at the depth a blit would use,
	 * so the caller's grid lines and outlines still draw over it. Faces up to a third larger than the box (hat, clothing and hair
	 * are inflated copies of the head) are shrunk onto it, as the hat area of a skin blit is. Returns false if nothing was drawn.
	 */
	public static boolean drawFlatFace(AbstractClientPlayer player, GuiGraphics graphics, int x, int y, int w, int h)
	{
		if (!active(player))
		{
			return false;
		}
		final PoseStack pose = graphics.pose();
		final float guiZ = pose.last().pose().m32();
		final float cx = x + w / 2F, cy = y + h / 2F;
		final MultiBufferSource.BufferSource source = graphics.bufferSource();
		final MultiBufferSource flat = type -> new FrontFaces(source.getBuffer(type), cx, cy, w, h, guiZ);
		graphics.flush();
		graphics.enableScissor(x, y, x + w, y + h);
		pose.pushPose();
		pose.translate(cx, cy, 0F);
		// a head is 8 model pixels (half a block) wide: half a block has to span w screen pixels
		pose.scale(w * 2F, h * 2F, -w * 2F);
		pose.translate(0F, 0.25F, 0F);
		Lighting.setupForFlatItems();
		final boolean drawn;
		try
		{
			drawn = draw(player, pose, flat, 15728880);
			graphics.flush();
		}
		finally
		{
			Lighting.setupFor3DItems();
			pose.popPose();
			graphics.disableScissor();
		}
		return drawn;
	}

	/** Keeps the quads that face the screen, flattened to one depth, the head-sized ones fitted onto the box. */
	private static final class FrontFaces implements VertexConsumer
	{
		private final VertexConsumer out;
		private final float cx, cy, w, h, z;
		// per vertex: x, y, z, r, g, b, a, u, v, overlayU, overlayV, lightU, lightV, nx, ny, nz
		private final float[][] quad = new float[4][16];
		private int count;
		private float[] current;

		FrontFaces(VertexConsumer out, float cx, float cy, float w, float h, float z)
		{
			this.out = out;
			this.cx = cx;
			this.cy = cy;
			this.w = w;
			this.h = h;
			this.z = z;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z)
		{
			current = quad[count];
			current[0] = x;
			current[1] = y;
			current[2] = z;
			current[3] = current[4] = current[5] = current[6] = 255;
			current[7] = current[8] = 0;
			current[9] = 0;
			current[10] = 10;
			current[11] = current[12] = 240;
			current[13] = 0;
			current[14] = 0;
			current[15] = 1;
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a)
		{
			current[3] = r;
			current[4] = g;
			current[5] = b;
			current[6] = a;
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v)
		{
			current[7] = u;
			current[8] = v;
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v)
		{
			current[9] = u;
			current[10] = v;
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v)
		{
			current[11] = u;
			current[12] = v;
			return this;
		}

		/** The last call for each vertex (also in VertexConsumer's all-in-one addVertex, which ModelPart uses). */
		@Override
		public VertexConsumer setNormal(float x, float y, float z)
		{
			current[13] = x;
			current[14] = y;
			current[15] = z;
			if (++count == 4)
			{
				count = 0;
				emit();
			}
			return this;
		}

		private void emit()
		{
			float nz = 0F, minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
			for (float[] v : quad)
			{
				nz += v[15];
				minX = Math.min(minX, v[0]);
				maxX = Math.max(maxX, v[0]);
				minY = Math.min(minY, v[1]);
				maxY = Math.max(maxY, v[1]);
			}
			if (nz / 4F < 0.5F)
			{
				return;
			}
			final float qw = maxX - minX, qh = maxY - minY;
			final boolean fit = qw > w && qw < w * 1.35F && qh > h && qh < h * 1.35F;
			final float qcx = (minX + maxX) / 2F, qcy = (minY + maxY) / 2F;
			for (float[] v : quad)
			{
				final float vx = fit ? cx + (v[0] - qcx) * w / qw : v[0];
				final float vy = fit ? cy + (v[1] - qcy) * h / qh : v[1];
				out.addVertex(vx, vy, z)
						.setColor((int) v[3], (int) v[4], (int) v[5], (int) v[6])
						.setUv(v[7], v[8])
						.setUv1((int) v[9], (int) v[10])
						.setUv2((int) v[11], (int) v[12])
						.setNormal(v[13], v[14], v[15]);
			}
		}
	}

	private static void atOrigin(ModelPart part)
	{
		part.x = 0F;
		part.y = 0F;
		part.z = 0F;
		part.xRot = 0F;
		part.yRot = 0F;
		part.zRot = 0F;
		part.xScale = 1F;
		part.yScale = 1F;
		part.zScale = 1F;
	}
}
