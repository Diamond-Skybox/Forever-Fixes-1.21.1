package com.diamondskybox.foreverfixes.mixin.embers;

import com.diamondskybox.foreverfixes.ForeverFixesCommonConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Embers: to find an item's Ember storage, CapabilityCompat looks up "initCapabilities" / "getCapability" on the item's class by
 * reflection, for every inventory slot and curio slot. Class.getMethod resolves the types of every public method of the class and
 * its supertypes, and on a dedicated server a client-only type there (Iron's spellbooks' ILecternPlaceable takes a PoseStack,
 * OpenComputers items, Create's Worldshaper...) throws a RuntimeException that Embers does not catch: the Blazing Ray, Cinder Staff
 * and every jar-powered tool failed silently on the server for anyone wearing or carrying such an item. That class is now treated
 * as having no such method (Embers' own "not found" path), and remembered so it is not retried.
 */
@Mixin(targets = "com.rekindled.embers.util.CapabilityCompat", remap = false)
public abstract class MixinCapabilityCompatServerSafe
{
	@Unique
	private static final Set<Class<?>> foreverfixes$unresolvable = ConcurrentHashMap.newKeySet();

	@WrapOperation(method = "getCapability(Ljava/lang/Object;Lcom/rekindled/embers/compat/legacy/capabilities/Capability;Lnet/minecraft/core/Direction;)Lcom/rekindled/embers/compat/legacy/LazyOptional;",
			remap = false, require = 2, allow = 2,
			at = @At(value = "INVOKE", remap = false, target = "Ljava/lang/Class;getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;"))
	private static Method foreverfixes$serverSafeLookup(Class<?> owner, String name, Class<?>[] parameters, Operation<Method> original)
			throws NoSuchMethodException
	{
		if (!ForeverFixesCommonConfig.enabled(ForeverFixesCommonConfig.EMBERS_SERVER_SAFE_CAPABILITIES))
		{
			return original.call(owner, name, parameters);
		}
		if (foreverfixes$unresolvable.contains(owner))
		{
			throw new NoSuchMethodException(owner.getName() + "." + name);
		}
		try
		{
			return original.call(owner, name, parameters);
		}
		catch (RuntimeException | LinkageError unloadable)
		{
			foreverfixes$unresolvable.add(owner);
			throw new NoSuchMethodException(owner.getName() + "." + name);
		}
	}
}
