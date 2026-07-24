package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import com.aibot.util.ChatFeedback;
import net.minecraft.block.Blocks;

/**
 * Full auto-enchanting (choosing an enchantment, managing XP/lapis, applying
 * it) isn't implemented - picking a "good" enchantment is a judgment call
 * that depends on the item and your goals. This gets the bot to the table so
 * you can take it from there; extend {@link #tick()} if you want to script
 * the GUI interaction too.
 */
public class EnchantTask implements Task {

	@Override
	public void start() {
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		baritone.getGetToBlockProcess().getToBlock(Blocks.ENCHANTING_TABLE);
		ChatFeedback.tell("Heading to the nearest enchanting table.");
	}

	@Override
	public boolean tick() {
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		boolean active = baritone.getGetToBlockProcess().isActive();
		if (!active) {
			ChatFeedback.tell("At the enchanting table (or couldn't find one nearby). "
					+ "Pick the enchantment yourself from here.");
			return false;
		}
		return true;
	}

	@Override
	public void stop() {
		// IGetToBlockProcess's public API only exposes getToBlock(...), not a
		// cancel(), so use the universal "stop whatever Baritone is doing" call.
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	@Override
	public String describe() {
		return "heading to an enchanting table";
	}
}
