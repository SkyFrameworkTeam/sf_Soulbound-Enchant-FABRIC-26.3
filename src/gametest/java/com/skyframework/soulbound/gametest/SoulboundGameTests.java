package com.skyframework.soulbound.gametest;

import com.mojang.authlib.GameProfile;
import com.skyframework.soulbound.SoulboundMod;
import com.skyframework.soulbound.config.SoulboundConfig;
import com.skyframework.soulbound.death.SoulboundAttachments;
import com.skyframework.soulbound.enchantment.ModEnchantments;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Automated checks run by {@code ./gradlew runGameTest}. They kill a mock player for real
 * ({@code ServerPlayer#die} -> drops -> {@code PlayerList#respawn}), so the mixin + respawn chain is exercised.
 * Same cases as the NeoForge port.
 */
public final class SoulboundGameTests {
	private static final int CHEST_SLOT = 38; // 36 feet, 37 legs, 38 chest, 39 head
	private static final int OFFHAND_SLOT = 40;

	@GameTest
	public void enchantmentDefinition(GameTestHelper helper) {
		Registry<Enchantment> registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> soulbound = registry.getOrThrow(ModEnchantments.SOULBOUND);
		Holder<Enchantment> vanishing = registry.getOrThrow(Enchantments.VANISHING_CURSE);

		helper.assertTrue(soulbound.value().getMaxLevel() == 1, "max level should be 1");
		helper.assertFalse(Enchantment.areCompatible(soulbound, vanishing), "must be incompatible with Curse of Vanishing");
		helper.assertTrue(soulbound.is(EnchantmentTags.IN_ENCHANTING_TABLE), "missing from #in_enchanting_table");
		helper.assertTrue(soulbound.is(EnchantmentTags.ON_RANDOM_LOOT), "missing from #on_random_loot");
		helper.assertTrue(soulbound.is(EnchantmentTags.TRADEABLE), "missing from #tradeable");
		helper.assertFalse(soulbound.is(EnchantmentTags.TREASURE), "must not be treasure");

		for (Item item : List.of(Items.DIAMOND_SWORD, Items.NETHERITE_AXE, Items.IRON_PICKAXE, Items.DIAMOND_CHESTPLATE,
				Items.TURTLE_HELMET, Items.SHIELD, Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.MACE, Items.ELYTRA,
				Items.FISHING_ROD)) {
			helper.assertTrue(soulbound.value().isSupportedItem(new ItemStack(item)), "should support " + item);
		}
		helper.assertFalse(soulbound.value().isSupportedItem(new ItemStack(Items.DIRT)), "should not support dirt");
		helper.succeed();
	}

	@GameTest
	public void keptInSameSlotAndNotDropped(GameTestHelper helper) {
		withKeepInventory(helper, false, () -> {
			ServerPlayer player = survivalPlayer(helper);
			Inventory inv = player.getInventory();
			inv.setItem(5, soulbound(helper, Items.DIAMOND_SWORD));
			inv.setItem(CHEST_SLOT, soulbound(helper, Items.DIAMOND_CHESTPLATE));
			inv.setItem(OFFHAND_SLOT, soulbound(helper, Items.SHIELD));
			inv.setItem(20, soulbound(helper, Items.ELYTRA));
			inv.setItem(0, new ItemStack(Items.DIRT, 16));

			ServerPlayer respawned = dieAndRespawn(helper, player, ground -> {
				helper.assertTrue(countOnGround(ground, Items.DIRT) == 16, "normal items must still drop");
				helper.assertTrue(countOnGround(ground, Items.DIAMOND_SWORD) + countOnGround(ground, Items.DIAMOND_CHESTPLATE)
						+ countOnGround(ground, Items.SHIELD) + countOnGround(ground, Items.ELYTRA) == 0,
						"Soulbound items must not drop");
			});

			Inventory after = respawned.getInventory();
			assertSoulbound(helper, after.getItem(5), Items.DIAMOND_SWORD, "main slot 5");
			assertSoulbound(helper, after.getItem(CHEST_SLOT), Items.DIAMOND_CHESTPLATE, "chest slot");
			assertSoulbound(helper, after.getItem(OFFHAND_SLOT), Items.SHIELD, "offhand");
			assertSoulbound(helper, after.getItem(20), Items.ELYTRA, "main slot 20");
			helper.assertTrue(after.countItem(Items.DIRT) == 0, "non-Soulbound items must not come back");
			helper.assertTrue(after.countItem(Items.DIAMOND_SWORD) == 1, "sword duplicated");
			helper.assertTrue(respawned.getAttachedOrCreate(SoulboundAttachments.KEPT_ITEMS).isEmpty(), "pending data left behind");
			disconnect(helper, respawned);
		});
	}

	@GameTest
	public void keepInventoryDoesNothingExtra(GameTestHelper helper) {
		withKeepInventory(helper, true, () -> {
			ServerPlayer player = survivalPlayer(helper);
			player.getInventory().setItem(3, soulbound(helper, Items.IRON_SWORD));
			player.getInventory().setItem(4, new ItemStack(Items.DIRT, 8));

			ServerPlayer respawned = dieAndRespawn(helper, player, ground ->
					helper.assertTrue(ground.isEmpty(), "nothing should drop with keepInventory"));

			assertSoulbound(helper, respawned.getInventory().getItem(3), Items.IRON_SWORD, "slot 3");
			helper.assertTrue(respawned.getInventory().countItem(Items.IRON_SWORD) == 1, "sword duplicated with keepInventory");
			helper.assertTrue(respawned.getInventory().countItem(Items.DIRT) == 8, "keepInventory must keep everything");
			disconnect(helper, respawned);
		});
	}

	@GameTest
	public void durabilityLossWhenEnabled(GameTestHelper helper) {
		SoulboundConfig config = SoulboundConfig.get();
		boolean oldEnabled = config.durabilityLossEnabled;
		int oldPercent = config.durabilityLossPercent;
		config.durabilityLossEnabled = true;
		config.durabilityLossPercent = 10;
		try {
			withKeepInventory(helper, false, () -> {
				ServerPlayer player = survivalPlayer(helper);
				ItemStack worn = soulbound(helper, Items.IRON_PICKAXE);
				worn.setDamageValue(worn.getMaxDamage() - 2);
				player.getInventory().setItem(0, soulbound(helper, Items.DIAMOND_SWORD));
				player.getInventory().setItem(1, worn);

				ServerPlayer respawned = dieAndRespawn(helper, player, ground -> { });
				ItemStack swordAfter = respawned.getInventory().getItem(0);
				ItemStack wornAfter = respawned.getInventory().getItem(1);
				int expected = (int) Math.ceil(Items.DIAMOND_SWORD.getDefaultInstance().getMaxDamage() * 0.10);
				helper.assertTrue(swordAfter.getDamageValue() == expected,
						"expected " + expected + " damage, got " + swordAfter.getDamageValue());
				helper.assertTrue(wornAfter.getDamageValue() == wornAfter.getMaxDamage() - 1, "must never break the item");
				disconnect(helper, respawned);
			});
		} finally {
			config.durabilityLossEnabled = oldEnabled;
			config.durabilityLossPercent = oldPercent;
		}
	}

	@GameTest
	public void waystonesWarpStoneOptional(GameTestHelper helper) {
		Identifier warpStoneId = Identifier.fromNamespaceAndPath("waystones", "warp_stone");
		Holder<Enchantment> soulbound = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(ModEnchantments.SOULBOUND);
		if (FabricLoader.getInstance().isModLoaded("waystones")) {
			var warpStone = BuiltInRegistries.ITEM.getOptional(warpStoneId);
			helper.assertTrue(warpStone.isPresent(), "Waystones loaded but " + warpStoneId + " is not registered");
			helper.assertTrue(soulbound.value().isSupportedItem(new ItemStack(warpStone.get())), "Warp Stone should accept Soulbound");
		} else {
			helper.assertFalse(BuiltInRegistries.ITEM.containsKey(warpStoneId), "unexpected warp stone");
			SoulboundMod.LOGGER.info("Waystones absent: optional tag entry skipped, tag loaded fine");
		}
		helper.succeed();
	}

	// --- helpers -------------------------------------------------------------------------------------

	private interface GroundCheck {
		void check(List<ItemEntity> ground);
	}

	/** Like {@code GameTestHelper#makeMockServerPlayerInLevel}, which in 26.3 is locked to creative (cannot die). */
	private static ServerPlayer survivalPlayer(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mock-player"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		// Otherwise a player whose client "is still loading" takes no damage (markClientLoaded is private in vanilla).
		player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
		return player;
	}

	private static ServerPlayer dieAndRespawn(GameTestHelper helper, ServerPlayer player, GroundCheck groundCheck) {
		// Move each mock player into its own test structure so parallel tests don't see each other's drops.
		Vec3 deathPos = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
		player.teleportTo(helper.getLevel(), deathPos.x, deathPos.y, deathPos.z, Set.<Relative>of(), 0, 0, true);
		AABB area = new AABB(deathPos, deathPos).inflate(3);
		player.kill(helper.getLevel());
		helper.assertTrue(player.isDeadOrDying(), "mock player did not die");

		List<ItemEntity> ground = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
		groundCheck.check(ground);
		ground.forEach(Entity::discard);

		return helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
	}

	private static int countOnGround(List<ItemEntity> ground, Item item) {
		return ground.stream().filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
	}

	private static ItemStack soulbound(GameTestHelper helper, Item item) {
		ItemStack stack = new ItemStack(item);
		stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(ModEnchantments.SOULBOUND), 1);
		return stack;
	}

	private static void assertSoulbound(GameTestHelper helper, ItemStack stack, Item item, String where) {
		helper.assertTrue(stack.is(item), where + ": expected " + item + " but found " + stack);
		helper.assertTrue(ModEnchantments.getLevel(helper.getLevel(), stack) == 1, where + ": lost the enchantment");
	}

	private static void withKeepInventory(GameTestHelper helper, boolean value, Runnable body) {
		MinecraftServer server = helper.getLevel().getServer();
		GameRules rules = helper.getLevel().getGameRules();
		boolean old = rules.get(GameRules.KEEP_INVENTORY);
		rules.set(GameRules.KEEP_INVENTORY, value, server);
		try {
			body.run();
			helper.succeed();
		} finally {
			rules.set(GameRules.KEEP_INVENTORY, old, server);
		}
	}

	private static void disconnect(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
