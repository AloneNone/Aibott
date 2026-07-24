package com.aibot.bot.tasks;

import com.aibot.util.ChatFeedback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Equip is a one-tick action, not an ongoing process, so this task always
 * finishes on the tick after it starts. It swaps items using the same
 * client<->server slot-click packets the vanilla inventory screen sends, so
 * it works correctly in multiplayer (no direct inventory mutation).
 *
 * Ranking is a simple material-tier heuristic (netherite > diamond > iron >
 * stone/golden > wood/leather), not full attribute-modifier math - good
 * enough to "gear up" sensibly, not a min-maxing optimizer.
 */
public class EquipTask implements Task {

	private final String what; // "weapon" | "armor" | "all"

	public EquipTask(String what) {
		this.what = what == null ? "all" : what.toLowerCase();
	}

	@Override
	public void start() {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientPlayerEntity player = mc.player;
		if (player == null) return;

		int changes = 0;
		if (what.equals("armor") || what.equals("all")) {
			changes += equipBestArmor(mc, player);
		}
		if (what.equals("weapon") || what.equals("all")) {
			changes += equipBestWeapon(mc, player);
		}
		ChatFeedback.tell(changes > 0 ? "Geared up." : "Already using my best gear.");
	}

	@Override
	public boolean tick() {
		return false; // one-shot
	}

	@Override
	public void stop() {
	}

	@Override
	public String describe() {
		return "equipping " + what;
	}

	private static int tier(ItemStack stack) {
		if (stack.isEmpty()) return -1;
		String id = Registries.ITEM.getId(stack.getItem()).getPath();
		if (id.contains("netherite")) return 5;
		if (id.contains("diamond")) return 4;
		if (id.contains("iron") || id.contains("chainmail")) return 3;
		if (id.contains("golden") || id.contains("gold") || id.contains("stone")) return 2;
		if (id.contains("wood") || id.contains("leather")) return 1;
		return 0;
	}

	/** Screen-handler slot number for a PlayerInventory.main index (0-35 covers hotbar+storage). */
	private static int toScreenSlot(int mainIndex) {
		return mainIndex < 9 ? 36 + mainIndex : mainIndex;
	}

	private int equipBestArmor(MinecraftClient mc, ClientPlayerEntity player) {
		PlayerInventory inv = player.getInventory();
		List<ItemStack> armor = inv.armor; // 4 slots; game/vanilla handles which piece goes where
		int changed = 0;

		for (int mainIndex = 0; mainIndex < inv.main.size(); mainIndex++) {
			ItemStack candidate = inv.main.get(mainIndex);
			if (candidate.isEmpty() || !isArmorPiece(candidate.getItem())) continue;

			Identifier candId = Registries.ITEM.getId(candidate.getItem());
			String slotSuffix = armorSlotSuffix(candId.getPath());
			if (slotSuffix == null) continue;

			ItemStack currentlyWorn = findWornMatching(armor, slotSuffix);
			if (tier(candidate) > tier(currentlyWorn)) {
				int screenSlot = toScreenSlot(mainIndex);
				mc.interactionManager.clickSlot(player.playerScreenHandler.syncId, screenSlot, 0,
						SlotActionType.QUICK_MOVE, player);
				changed++;
			}
		}
		return changed;
	}

	private int equipBestWeapon(MinecraftClient mc, ClientPlayerEntity player) {
		PlayerInventory inv = player.getInventory();
		int bestIndex = -1;
		int bestScore = -1;

		for (int i = 0; i < inv.main.size(); i++) {
			ItemStack stack = inv.main.get(i);
			if (stack.isEmpty()) continue;
			String id = Registries.ITEM.getId(stack.getItem()).getPath();
			boolean isSword = id.endsWith("_sword");
			boolean isAxe = id.endsWith("_axe");
			if (!isSword && !isAxe) continue;

			int score = tier(stack) * 10 + (isSword ? 1 : 0); // prefer swords at equal tier
			if (score > bestScore) {
				bestScore = score;
				bestIndex = i;
			}
		}

		if (bestIndex < 0) return 0;

		int selected = inv.selectedSlot;
		ItemStack currentlyHeld = inv.main.get(selected);
		int currentScore = -1;
		if (!currentlyHeld.isEmpty()) {
			String id = Registries.ITEM.getId(currentlyHeld.getItem()).getPath();
			if (id.endsWith("_sword") || id.endsWith("_axe")) {
				currentScore = tier(currentlyHeld) * 10 + (id.endsWith("_sword") ? 1 : 0);
			}
		}

		if (bestScore <= currentScore) {
			return 0; // already holding something at least as good
		}
		if (bestIndex == selected) {
			return 0;
		}

		int sourceScreenSlot = toScreenSlot(bestIndex);
		// SlotActionType.SWAP with button = hotbar index swaps that inventory slot's
		// contents with the given hotbar slot - the same thing pressing "1".."9"
		// does while hovering an item in the vanilla inventory screen.
		mc.interactionManager.clickSlot(player.playerScreenHandler.syncId, sourceScreenSlot, selected,
				SlotActionType.SWAP, player);
		return 1;
	}

	private static boolean isArmorPiece(Item item) {
		String id = Registries.ITEM.getId(item).getPath();
		return armorSlotSuffix(id) != null;
	}

	private static String armorSlotSuffix(String path) {
		if (path.endsWith("_helmet") || path.equals("turtle_helmet")) return "helmet";
		if (path.endsWith("_chestplate")) return "chestplate";
		if (path.endsWith("_leggings")) return "leggings";
		if (path.endsWith("_boots")) return "boots";
		return null;
	}

	private static ItemStack findWornMatching(List<ItemStack> armor, String slotSuffix) {
		for (ItemStack worn : armor) {
			if (worn.isEmpty()) continue;
			String id = Registries.ITEM.getId(worn.getItem()).getPath();
			if (slotSuffix.equals(armorSlotSuffix(id))) {
				return worn;
			}
		}
		return ItemStack.EMPTY;
	}
}
