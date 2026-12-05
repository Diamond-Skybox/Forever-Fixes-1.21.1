package com.diamondskybox.foreverfixes;

import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Applies each mixin package only when every mod it patches is in the mod list, so a missing mod never produces mixin errors. */
public final class ForeverFixesMixinPlugin implements IMixinConfigPlugin
{
	private static final Logger LOGGER = LoggerFactory.getLogger("ForeverFixes");
	private static final String PACKAGE = "com.diamondskybox.foreverfixes.mixin.";
	/** mixin sub-package -> mods that must be present */
	private static final Map<String, List<String>> REQUIRED = Map.ofEntries(
			Map.entry("mobends", List.of("mobends")),
			Map.entry("waveycapes", List.of("waveycapes", "mobends")),
			Map.entry("sodium", List.of("sodium")),
			Map.entry("c2meopencl", List.of("c2me_opts_accel_opencl")),
			Map.entry("bettercombat", List.of("bettercombat")),
			Map.entry("travelerstitles", List.of("travelerstitles")),
			Map.entry("cosmonautics", List.of("dimensional_sable", "rocketnautics")),
			Map.entry("aerowarptics", List.of("aerowarptics", "dimensional_sable")),
			Map.entry("chronomancy", List.of("chronomancy", "chromeware")),
			Map.entry("chromewaremobends", List.of("chromeware", "mobends")),
			Map.entry("chromewaregender", List.of("chromeware", "mcabp")),
			Map.entry("chromewaremca", List.of("chromeware", "mca")),
			Map.entry("chromewaredoppel", List.of("chromeware", "darkdoppelganger")),
			Map.entry("chromeware", List.of("chromeware")),
			Map.entry("tombstone", List.of("tombstone")),
			Map.entry("vampirism", List.of("vampirism")),
			Map.entry("printingpress", List.of("printingpress")),
			Map.entry("lootr", List.of("lootr")),
			Map.entry("energyfield", List.of("energyfield")),
			Map.entry("rocketnautics", List.of("rocketnautics")),
			Map.entry("gyro", List.of("gyro")),
			Map.entry("sable", List.of("sable")),
			Map.entry("sableflywheel", List.of("sable", "flywheel")),
			Map.entry("ragdoll", List.of("sable_player_ragdoll", "mca")),
			Map.entry("ragdollmobs", List.of("sable_player_ragdoll")),
			Map.entry("ragdollcape", List.of("sable_player_ragdoll", "waveycapes")),
			Map.entry("ragdollgender", List.of("sable_player_ragdoll", "mca", "mcabp")),
			Map.entry("mcawerewolf", List.of("mca", "werewolves")),
			Map.entry("bscglass", List.of("bettersimpleclouds", "simpleclouds")),
			Map.entry("jmbeam", List.of("journeymap", "bettersimpleclouds", "simpleclouds")),
			Map.entry("immersivepetroleum", List.of("immersivepetroleum")),
			Map.entry("architectury", List.of("architectury")),
			Map.entry("sablerain", List.of("sable")),
			Map.entry("sablebscrain", List.of("sable", "bettersimpleclouds", "simpleclouds")),
			Map.entry("simpleclouds", List.of("simpleclouds")),
			Map.entry("simplecloudswind", List.of("simpleclouds", "livingwind")),
			Map.entry("livingwind", List.of("livingwind")),
			Map.entry("scpetrichor", List.of("simpleclouds", "petrichor")),
			Map.entry("schoarfrost", List.of("simpleclouds", "hoarfrost")),
			Map.entry("hoarfrost", List.of("hoarfrost")),
			Map.entry("petrichor", List.of("petrichor")),
			Map.entry("flan", List.of("flan")),
			Map.entry("cbcclaims", List.of("createbigcannons")),
			Map.entry("cbcatclaims", List.of("createbigcannons", "cbc_at")),
			Map.entry("sabledestructiveclaims", List.of("sabledestructive", "sable")),
			Map.entry("letitwalk", List.of("let_it_walk")),
			Map.entry("vegandelight", List.of("vegandelight")),
			Map.entry("sablepetrichor", List.of("sable", "petrichor")),
			Map.entry("sablehoarfrost", List.of("sable", "hoarfrost")),
			Map.entry("hoarfrostdh", List.of("hoarfrost", "distanthorizons")),
			Map.entry("dhfog", List.of("distanthorizons")),
			Map.entry("simplecloudsdh", List.of("simpleclouds", "distanthorizons")),
			Map.entry("petrichordh", List.of("petrichor", "distanthorizons")),
			Map.entry("petrichorhoarfrost", List.of("petrichor", "hoarfrost")),
			Map.entry("punchy", List.of("punchy", "mca")),
			Map.entry("paraglidermobends", List.of("paraglider", "mobends")),
			Map.entry("punchyarmor", List.of("punchy")),
			Map.entry("punchyperf", List.of("punchy")),
			Map.entry("apprenticecodex", List.of("apprenticecodex")),
			Map.entry("stepup", List.of("roboleg")),
			Map.entry("paragliderpunchy", List.of("paraglider", "punchy")),
			Map.entry("genderarmor", List.of("mcabp", "armor_model_api")),
			Map.entry("traveloptics", List.of("traveloptics")),
			Map.entry("mealmasterystations", List.of("mealmastery", "diegesis")),
			Map.entry("engtoolupmanual", List.of("engtoolup", "immersiveengineering")),
			Map.entry("zombievariants", List.of("zombie_variants")),
			Map.entry("databank", List.of("databank")),
			Map.entry("scalablelux", List.of("scalablelux")),
			Map.entry("astralenchdesc", List.of("astralsorcery", "enchdesc")),
			Map.entry("astralsorcery", List.of("astralsorcery")),
			Map.entry("galosphere", List.of("galosphere")),
			Map.entry("embers", List.of("embers")),
			Map.entry("emberssable", List.of("embers", "sable")),
			Map.entry("integrateddynamics", List.of("integrateddynamics")),
			Map.entry("stockmarketah", List.of("stockmarket", "create_auction_house")),
			Map.entry("waystonesuiplus", List.of("waystonesuiplus", "waystones")),
			Map.entry("technonw", List.of("technonw", "waystones", "numismatics")),
			Map.entry("auctionhouse", List.of("create_auction_house", "numismatics")),
			Map.entry("simulatedcoasters", List.of("simulatedcoasters", "sable")),
			Map.entry("ntgl", List.of("ntgl")),
			Map.entry("hexerei", List.of("hexerei")),
			Map.entry("skeletonsrising", List.of("skeletons_rising")),
			Map.entry("createnuclear", List.of("createnuclear")),
			Map.entry("editenchanting", List.of("editenchanting")),
			Map.entry("waystones", List.of("waystones")),
			Map.entry("nostructureoverlap", List.of("nostructureoverlap")));

	/** mixin (path below the mixin package) -> mod id and the first version of that mod that fixed the problem itself */
	private static final Map<String, Map.Entry<String, String>> FIXED_IN = Map.of(
			"mobends.MixinArmorModelApiCompat", Map.entry("mobends", "6.0.0"),
			// Databank 1.3.2.1 dropped its "Main: {}, Backup: {}" log line
			"databank.MixinPostShaderInstance", Map.entry("databank", "1.3.2.1"),
			// Chromeware 1.2.1: suppressant durations are its own config ([immunosuppressants] *_duration_seconds)
			"chromeware.MixinSuppressionTiming", Map.entry("chromeware", "1.2.1"),
			// Mo' Bends 6.1.1 splits and bends Chromeware's cyber limbs itself (ChromewareCompat, ChromewareLimbLayer)
			"chromewaremobends.MixinCyberLimbRendererCut", Map.entry("mobends", "6.1.1"),
			"chromewaremobends.MixinCyberLimbRendererBends", Map.entry("mobends", "6.1.1"),
			// Simulated Coasters 0.1.6 skips sections whose palette has no bearing itself (CoasterCartPlotScan.skipSection)
			"simulatedcoasters.MixinCoasterCartPlotScanPalette", Map.entry("simulatedcoasters", "0.1.6"));

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName)
	{
		final String rest = mixinClassName.startsWith(PACKAGE) ? mixinClassName.substring(PACKAGE.length()) : "";
		final String group = rest.contains(".") ? rest.substring(0, rest.indexOf('.')) : "";
		final List<String> mods = REQUIRED.getOrDefault(group, List.of());
		for (String mod : mods)
		{
			if (!isModPresent(mod))
			{
				LOGGER.info("Skipping {} ({} is not installed)", mixinClassName, mod);
				return false;
			}
		}
		final Map.Entry<String, String> fixedIn = FIXED_IN.get(rest);
		if (fixedIn != null && !isModOlderThan(fixedIn.getKey(), fixedIn.getValue()))
		{
			LOGGER.info("Skipping {} ({} {} and newer fix this themselves)", mixinClassName, fixedIn.getKey(), fixedIn.getValue());
			return false;
		}
		return true;
	}

	/** true when the mod is installed in a version below {@code version}; unknown versions count as not older */
	private static boolean isModOlderThan(String modId, String version)
	{
		try
		{
			final ModFileInfo file = FMLLoader.getLoadingModList().getModFileById(modId);
			return file != null && file.getMods().get(0).getVersion().compareTo(new DefaultArtifactVersion(version)) < 0;
		}
		catch (Throwable t)
		{
			return false;
		}
	}

	private static boolean isModPresent(String modId)
	{
		try
		{
			final LoadingModList list = FMLLoader.getLoadingModList();
			return list != null && list.getModFileById(modId) != null;
		}
		catch (Throwable t)
		{
			return false;
		}
	}

	@Override
	public void onLoad(String mixinPackage)
	{
	}

	@Override
	public String getRefMapperConfig()
	{
		return null;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets)
	{
	}

	@Override
	public List<String> getMixins()
	{
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo)
	{
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo)
	{
	}
}
