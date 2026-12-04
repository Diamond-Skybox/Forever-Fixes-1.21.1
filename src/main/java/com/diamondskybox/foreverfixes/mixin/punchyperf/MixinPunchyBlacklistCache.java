package com.diamondskybox.foreverfixes.mixin.punchyperf;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Punchy checks each item drawn in first person against its item blacklist several times a frame, building and matching the
 * item's id strings against every entry each time: about 5% of the client's render thread. The answer depends only on the item and
 * the blacklist, so it is now remembered per item and recomputed whenever Punchy's settings or blacklist are replaced or change
 * size (loading, the config screen, a reload). With TaCZ installed Punchy also matches per-gun keys from the stack, so nothing is
 * cached then.
 */
@Mixin(targets = "punchy.config.PunchyConfig", remap = false)
public abstract class MixinPunchyBlacklistCache
{
	@Unique
	private static final Object foreverfixes$NO_MATCH = new Object();
	@Unique
	private static final Map<Item, Object> foreverfixes$matches = new IdentityHashMap<>();
	@Unique
	private static Field foreverfixes$data, foreverfixes$blacklist;
	@Unique
	private static Object foreverfixes$cachedData, foreverfixes$cachedList;
	@Unique
	private static int foreverfixes$cachedSize = -1;
	@Unique
	private static int foreverfixes$state; // 0 = not looked up, 1 = caching, 2 = off

	@WrapMethod(method = "findBlacklistMatch(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;", remap = false)
	private static String foreverfixes$cachedMatch(ItemStack stack, Operation<String> original)
	{
		if (stack == null || stack.isEmpty() || !foreverfixes$caching())
		{
			return original.call(stack);
		}
		try
		{
			final Object data = foreverfixes$data.get(null);
			final Object list = data == null ? null : foreverfixes$blacklist.get(data);
			final int size = list instanceof List<?> l ? l.size() : -1;
			synchronized (foreverfixes$matches)
			{
				if (data != foreverfixes$cachedData || list != foreverfixes$cachedList || size != foreverfixes$cachedSize)
				{
					foreverfixes$matches.clear();
					foreverfixes$cachedData = data;
					foreverfixes$cachedList = list;
					foreverfixes$cachedSize = size;
				}
				final Object known = foreverfixes$matches.get(stack.getItem());
				if (known != null)
				{
					return known == foreverfixes$NO_MATCH ? null : (String) known;
				}
			}
			final String match = original.call(stack);
			synchronized (foreverfixes$matches)
			{
				if (foreverfixes$cachedData == data)
				{
					foreverfixes$matches.put(stack.getItem(), match == null ? foreverfixes$NO_MATCH : match);
				}
			}
			return match;
		}
		catch (ReflectiveOperationException | RuntimeException e)
		{
			foreverfixes$state = 2;
			return original.call(stack);
		}
	}

	@Unique
	private static boolean foreverfixes$caching()
	{
		if (foreverfixes$state == 0)
		{
			try
			{
				if (ModList.get().isLoaded("tacz"))
				{
					foreverfixes$state = 2;
				}
				else
				{
					// this code runs inside PunchyConfig itself
					final Class<?> config = java.lang.invoke.MethodHandles.lookup().lookupClass();
					final Field data = config.getDeclaredField("DATA");
					data.setAccessible(true);
					final Field blacklist = data.getType().getField("itemBlacklist");
					foreverfixes$data = data;
					foreverfixes$blacklist = blacklist;
					foreverfixes$state = 1;
				}
			}
			catch (ReflectiveOperationException | RuntimeException e)
			{
				foreverfixes$state = 2;
			}
		}
		return foreverfixes$state == 1;
	}
}
