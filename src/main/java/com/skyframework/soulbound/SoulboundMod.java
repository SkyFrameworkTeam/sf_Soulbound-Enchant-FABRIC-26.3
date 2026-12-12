package com.skyframework.soulbound;

import com.skyframework.soulbound.config.SoulboundConfig;
import com.skyframework.soulbound.death.SoulboundAttachments;
import com.skyframework.soulbound.death.SoulboundDeathHandler;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Soulbound enchantment itself is pure data (data/soulbound/enchantment/soulbound.json); the
 * keep-on-death behaviour lives in {@link com.skyframework.soulbound.mixin.InventoryDropAllMixin}
 * (pulls Soulbound stacks out of the dying player's inventory before they can drop) and
 * {@link SoulboundDeathHandler} (restores them on respawn).
 */
public class SoulboundMod implements ModInitializer {
	public static final String MOD_ID = "soulbound";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SoulboundConfig.get();
		// Touches the class so its AttachmentType registers at a predictable point, before anything
		// could reference SoulboundAttachments.KEPT_ITEMS.
		SoulboundAttachments.touch();
		SoulboundDeathHandler.register();

		LOGGER.info("Soulbound initialized.");
	}
}
