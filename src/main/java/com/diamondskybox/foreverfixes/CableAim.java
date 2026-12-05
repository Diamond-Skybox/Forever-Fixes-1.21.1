package com.diamondskybox.foreverfixes;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Map;
import java.util.WeakHashMap;
import net.conczin.mca.Config;
import net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * The view ray Integrated Dynamics casts to find which cable, part or facade a player is aiming at (for the outline, right-click,
 * breaking and pick-block). It re-casts that ray itself, also on the server, so it has to start where the player's crosshair starts
 * and has to be cast in the coordinates the block really lives in:
 * <ul>
 * <li>MCA (with player-height eye scaling on and hitbox scaling off) raises or lowers the camera to the MCA body's height, but only
 * in the game client: a dedicated server keeps the normal eye height, so its ray started somewhere else and right-clicks and breaks
 * missed except from lucky spots. On a dedicated server the eye height is scaled by the same MCA factor the client uses. (In
 * singleplayer MCA's own client code already covers the built-in server.)</li>
 * <li>On a Sable ship, Integrated Dynamics only moved the part's boxes to the ship's position and never rotated them, so on a turned
 * ship it aimed at boxes that are not where the block is drawn. The ray is now taken into the ship's own coordinates with the
 * ship's pose, as Sable's own block targeting does.</li>
 * </ul>
 * Returns {@code null} when neither applies, leaving Integrated Dynamics' own ray untouched.
 */
public final class CableAim
{
	private static final boolean SABLE = ModList.get().isLoaded("sable");
	private static final boolean MCA_EYES = ModList.get().isLoaded("mca") && FMLEnvironment.dist.isDedicatedServer();
	private static volatile boolean sableFailed, mcaFailed;

	private CableAim()
	{
	}

	/** Start and end of the corrected ray, or {@code null} to keep Integrated Dynamics' own. */
	public static Vec3[] ray(BlockPos pos, Entity entity)
	{
		double eyeScale = 1.0;
		if (MCA_EYES && !mcaFailed)
		{
			try
			{
				eyeScale = McaEyes.scale(entity);
			}
			catch (Throwable t)
			{
				mcaFailed = true;
			}
		}
		boolean ship = false;
		if (SABLE && !sableFailed)
		{
			try
			{
				ship = ShipAim.onShip(entity.level(), pos);
			}
			catch (Throwable t)
			{
				sableFailed = true;
			}
		}
		if (!ship && eyeScale == 1.0)
		{
			return null;
		}

		// same reach and look direction as Integrated Dynamics' own ray
		final AttributeInstance reachAttribute = entity instanceof LivingEntity living ? living.getAttribute(Attributes.BLOCK_INTERACTION_RANGE) : null;
		final double reach = reachAttribute == null ? 5.0 : reachAttribute.getValue();
		final Vec3 look = entity.getLookAngle();
		final Vec3 start = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight() * eyeScale, entity.getZ());
		final Vec3 end = start.add(look.x * reach, look.y * reach, look.z * reach);
		if (ship)
		{
			try
			{
				final Vec3[] local = ShipAim.toShip(entity.level(), pos, start, end);
				if (local != null)
				{
					return local;
				}
			}
			catch (Throwable t)
			{
				sableFailed = true;
			}
			if (eyeScale == 1.0)
			{
				return null;
			}
		}
		return new Vec3[] { start, end };
	}

	private static final class ShipAim
	{
		static boolean onShip(Level level, BlockPos pos)
		{
			return SableCompanion.INSTANCE.isInPlotGrid(level, pos);
		}

		static Vec3[] toShip(Level level, BlockPos pos, Vec3 start, Vec3 end)
		{
			final SubLevel ship = Sable.HELPER.getContaining(level, pos);
			if (ship == null)
			{
				return null;
			}
			if (Sable.HELPER.getContaining(level, start) == ship)
			{
				return new Vec3[] { start, end }; // the viewer is already in the ship's coordinates
			}
			final Pose3dc pose = level instanceof LevelPoseProviderExtension provider ? provider.sable$getPose(ship) : ship.logicalPose();
			if (pose == null)
			{
				return null;
			}
			return new Vec3[] { pose.transformPositionInverse(start), pose.transformPositionInverse(end) };
		}
	}

	private static final class McaEyes
	{
		private static final int REFRESH_TICKS = 20;
		private static final Map<ServerPlayer, float[]> CACHE = new WeakHashMap<>(); // scale, tickCount when read

		/** The factor MCA's client applies to this player's eye height (MixinEntity in MCA's client mixins), 1 for none. */
		static double scale(Entity entity)
		{
			if (!(entity instanceof ServerPlayer player) || player.getPose() == Pose.SLEEPING)
			{
				return 1.0;
			}
			if (!Config.getInstance().scaleEyeHeightWithPlayerHeight || Config.getServerConfig().scalePlayerHitboxWithSizeAndWidth)
			{
				return 1.0; // the client does not scale, or the server already scales the whole player
			}
			synchronized (CACHE)
			{
				final float[] known = CACHE.get(player);
				if (known != null && player.tickCount - (int) known[1] >= 0 && player.tickCount - (int) known[1] < REFRESH_TICKS)
				{
					return known[0];
				}
			}
			final PlayerSaveData data = PlayerSaveData.get(player);
			float scale = data.isEntityDataSet() ? data.getDimensionsScale().height() : 1.0F; // vanilla model: 1
			if (!Float.isFinite(scale) || scale <= 0.0F)
			{
				scale = 1.0F;
			}
			synchronized (CACHE)
			{
				CACHE.put(player, new float[] { scale, player.tickCount });
			}
			return scale;
		}
	}
}
