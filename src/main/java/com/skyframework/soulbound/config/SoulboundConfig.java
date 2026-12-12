package com.skyframework.soulbound.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.skyframework.soulbound.SoulboundMod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Plain JSON config at config/soulbound.json, loaded once and cached (see BetterMiningConfig for the pattern). */
public final class SoulboundConfig {
	public boolean durabilityLossEnabled = false;
	/** Percentage of MAXIMUM durability lost when a kept item is returned on respawn. Never breaks the item. */
	public int durabilityLossPercent = 10;

	private static SoulboundConfig instance;

	private SoulboundConfig() {
	}

	public static SoulboundConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static SoulboundConfig load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("soulbound.json");
		Gson gson = new GsonBuilder().setPrettyPrinting().create();

		SoulboundConfig config = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				config = gson.fromJson(reader, SoulboundConfig.class);
			} catch (IOException e) {
				SoulboundMod.LOGGER.warn("No se pudo leer config/soulbound.json, usando valores por defecto.", e);
			}
		}
		if (config == null) {
			config = new SoulboundConfig();
		}

		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				gson.toJson(config, writer);
			}
		} catch (IOException e) {
			SoulboundMod.LOGGER.warn("No se pudo escribir config/soulbound.json.", e);
		}

		return config;
	}
}
