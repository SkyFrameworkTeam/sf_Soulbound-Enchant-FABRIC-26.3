package com.skyframework.soulbound.death;

import com.skyframework.soulbound.SoulboundMod;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.resources.Identifier;

import java.util.List;

public final class SoulboundAttachments {
	/**
	 * Soulbound stacks pulled from a dying player's inventory, pending restoration. Persistent (survives a
	 * disconnect on the death screen or a server restart before respawning) and copied automatically from the
	 * old player entity to the new one on respawn.
	 */
	public static final AttachmentType<List<KeptItem>> KEPT_ITEMS = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(SoulboundMod.MOD_ID, "kept_items"),
			builder -> builder
					.persistent(KeptItem.CODEC.listOf())
					.copyOnDeath()
					.initializer(List::of));

	private SoulboundAttachments() {
	}

	/** No-op call that forces this class (and its static {@code KEPT_ITEMS} registration) to load. */
	public static void touch() {
	}
}
