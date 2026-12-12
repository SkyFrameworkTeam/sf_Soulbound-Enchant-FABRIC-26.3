package com.skyframework.soulbound.mixin;

import com.skyframework.soulbound.death.KeptItem;
import com.skyframework.soulbound.death.SoulboundAttachments;
import com.skyframework.soulbound.enchantment.ModEnchantments;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code Inventory#dropAll} is only ever called once death has already been decided and
 * {@code keepInventory} is off (vanilla checks the gamerule before calling it at all), and it drops
 * every slot one at a time. Injecting at its head lets us pull Soulbound stacks out of the
 * inventory (by emptying their slot) before that loop ever sees them, so they are never dropped as
 * an {@code ItemEntity} in the first place — no window where they could be lost, stolen or duped.
 */
@Mixin(Inventory.class)
public abstract class InventoryDropAllMixin {
	@Inject(method = "dropAll", at = @At("HEAD"))
	private void soulbound$keepItems(CallbackInfo ci) {
		Inventory self = (Inventory) (Object) this;
		Player owner = self.player;
		if (!(owner instanceof ServerPlayer player) || player.isSpectator()) {
			return;
		}
		if (player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}

		List<KeptItem> kept = new ArrayList<>();
		for (int slot = 0; slot < self.getContainerSize(); slot++) {
			ItemStack stack = self.getItem(slot);
			if (!stack.isEmpty() && ModEnchantments.getLevel(player.level(), stack) > 0) {
				kept.add(new KeptItem(slot, stack.copy()));
				self.setItem(slot, ItemStack.EMPTY);
			}
		}
		if (kept.isEmpty()) {
			return;
		}

		List<KeptItem> existing = player.getAttachedOrCreate(SoulboundAttachments.KEPT_ITEMS);
		List<KeptItem> merged = new ArrayList<>(existing);
		merged.addAll(kept);
		player.setAttached(SoulboundAttachments.KEPT_ITEMS, merged);
	}
}
