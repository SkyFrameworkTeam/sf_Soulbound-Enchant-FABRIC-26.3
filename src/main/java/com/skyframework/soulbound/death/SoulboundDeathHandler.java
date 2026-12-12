package com.skyframework.soulbound.death;

import com.skyframework.soulbound.SoulboundMod;
import com.skyframework.soulbound.config.SoulboundConfig;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;

import java.util.ArrayList;
import java.util.List;

/**
 * Restores Soulbound items the {@link com.skyframework.soulbound.mixin.InventoryDropAllMixin}
 * pulled out of a dying player's inventory.
 *
 * <p>The {@code KEPT_ITEMS} attachment is {@code .copyOnDeath()}, so by the time
 * {@link ServerPlayerEvents#AFTER_RESPAWN} fires, the new player already carries whatever the old
 * one had stored. Being {@code .persistent()} on top of that means it also survives a disconnect
 * on the death screen or a server restart before the player respawns — {@link #onJoin} is the
 * fallback for whatever still didn't fit by the time the player is back in a world.
 */
public final class SoulboundDeathHandler {
	private SoulboundDeathHandler() {
	}

	public static void register() {
		ServerPlayerEvents.AFTER_RESPAWN.register(SoulboundDeathHandler::onRespawn);
		ServerPlayerEvents.JOIN.register(SoulboundDeathHandler::onJoin);
	}

	private static void onRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
		List<KeptItem> kept = newPlayer.getAttachedOrCreate(SoulboundAttachments.KEPT_ITEMS);
		if (kept.isEmpty()) {
			return;
		}
		List<KeptItem> leftovers = restoreIntoInventory(newPlayer, kept, true);
		newPlayer.setAttached(SoulboundAttachments.KEPT_ITEMS, leftovers);
	}

	private static void onJoin(ServerPlayer player) {
		if (!player.isAlive()) {
			return;
		}
		List<KeptItem> kept = player.getAttachedOrCreate(SoulboundAttachments.KEPT_ITEMS);
		if (kept.isEmpty()) {
			return;
		}
		List<KeptItem> leftovers = restoreIntoInventory(player, kept, false);
		player.setAttached(SoulboundAttachments.KEPT_ITEMS, List.of());
		for (KeptItem entry : leftovers) {
			// Inventory was still full: give it anyway, which drops at the player's feet if it doesn't fit.
			player.getInventory().placeItemBackInInventory(entry.stack(), Prediction.SERVER_ONLY);
		}
	}

	/** Puts the stacks back, preferring their original slot. Returns what did not fit. */
	private static List<KeptItem> restoreIntoInventory(ServerPlayer player, List<KeptItem> entries, boolean applyDurabilityLoss) {
		Inventory inventory = player.getInventory();
		List<KeptItem> leftovers = new ArrayList<>();

		for (KeptItem entry : entries) {
			ItemStack stack = entry.stack().copy();
			if (stack.isEmpty()) {
				continue;
			}
			if (applyDurabilityLoss) {
				applyDurabilityLoss(stack);
			}

			int slot = entry.slot();
			if (slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, stack);
				continue;
			}
			inventory.add(stack); // shrinks stack by whatever fit
			if (!stack.isEmpty()) {
				leftovers.add(new KeptItem(-1, stack));
			}
		}
		return leftovers;
	}

	private static void applyDurabilityLoss(ItemStack stack) {
		if (!SoulboundConfig.get().durabilityLossEnabled || !stack.isDamageableItem()) {
			return;
		}
		int maxDamage = stack.getMaxDamage();
		int loss = Mth.ceil(maxDamage * SoulboundConfig.get().durabilityLossPercent / 100.0);
		if (loss > 0) {
			// Never break the item: keep at least 1 durability point.
			stack.setDamageValue(Math.min(stack.getDamageValue() + loss, maxDamage - 1));
		}
	}
}
