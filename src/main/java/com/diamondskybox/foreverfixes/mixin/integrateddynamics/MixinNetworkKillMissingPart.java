package com.diamondskybox.foreverfixes.mixin.integrateddynamics;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.atomic.AtomicInteger;
import org.cyclops.integrateddynamics.api.PartStateException;
import org.cyclops.integrateddynamics.api.network.INetwork;
import org.cyclops.integrateddynamics.api.network.INetworkElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Integrated Dynamics: when a network loses its last cable it shuts down and tells every part on it, reading each part's state from
 * its block. If the block went away without telling Integrated Dynamics (TNT splitting a Sable ship moves blocks into a new ship
 * without the usual removal hook), that part has no state left and the read threw, crashing the server. Such a part is now skipped;
 * the rest of the network shuts down normally.
 */
@Mixin(targets = "org.cyclops.integrateddynamics.core.network.Network", remap = false)
public abstract class MixinNetworkKillMissingPart
{
	@Unique
	private static final Logger foreverfixes$LOGGER = LoggerFactory.getLogger("ForeverFixes");
	@Unique
	private static final AtomicInteger foreverfixes$skipped = new AtomicInteger();

	@WrapOperation(method = "kill()V", at = @At(value = "INVOKE",
			target = "Lorg/cyclops/integrateddynamics/api/network/INetworkElement;beforeNetworkKill(Lorg/cyclops/integrateddynamics/api/network/INetwork;)V"),
			remap = false, require = 1)
	private void foreverfixes$skipVanishedPart(INetworkElement element, INetwork network, Operation<Void> original)
	{
		try
		{
			original.call(element, network);
		}
		catch (PartStateException e)
		{
			final int n = foreverfixes$skipped.incrementAndGet();
			if (n <= 20 || n % 1000 == 0)
			{
				foreverfixes$LOGGER.warn("Integrated Dynamics network shut down past a part whose block is gone ({}): {}", n, e.getMessage());
			}
		}
	}
}
