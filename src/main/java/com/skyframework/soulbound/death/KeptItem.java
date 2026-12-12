package com.skyframework.soulbound.death;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.ItemStack;

/** A Soulbound stack pulled out of a dying player's inventory, with the slot it came from. */
public record KeptItem(int slot, ItemStack stack) {
	public static final Codec<KeptItem> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("slot").forGetter(KeptItem::slot),
			ItemStack.CODEC.fieldOf("item").forGetter(KeptItem::stack)
	).apply(instance, KeptItem::new));
}
