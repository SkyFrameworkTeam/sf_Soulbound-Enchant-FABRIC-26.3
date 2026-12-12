package com.skyframework.soulbound.enchantment;

import com.skyframework.soulbound.SoulboundMod;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

/**
 * Soulbound is pure data (data/soulbound/enchantment/soulbound.json): no effect components. The
 * keep-on-death behaviour lives in {@link com.skyframework.soulbound.death.SoulboundDeathHandler}
 * and the inventory-drop mixin.
 */
public final class ModEnchantments {
	public static final ResourceKey<Enchantment> SOULBOUND =
			ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(SoulboundMod.MOD_ID, "soulbound"));

	private ModEnchantments() {
	}

	/** Level of Soulbound on {@code stack} in {@code world}. 0 if absent or the stack is empty. */
	public static int getLevel(Level world, ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		return world.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.get(SOULBOUND)
				.map(entry -> EnchantmentHelper.getItemEnchantmentLevel(entry, stack))
				.orElse(0);
	}
}
