package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import com.aibot.util.ChatFeedback;

/**
 * "Beat the game" is an enormous scope - full autonomous Minecraft
 * progression (smelting, crafting decisions, portals, the End fight) is
 * effectively its own project; the mature open-source example is AltoClef
 * (https://github.com/AltoClef/AltoClef), built specifically for this on top
 * of Baritone with a much larger task/state-machine framework than this mod.
 *
 * What's here is a genuinely working but small slice: a linear tool
 * progression (wood -> stone -> iron) using Baritone's own mine process for
 * each stage, meant as a scaffold you can extend with more States and, e.g.,
 * crafting-table/furnace steps once you decide how much you want to script
 * versus do yourself.
 */
public class ProgressTask implements Task {

	private enum Stage { GATHER_WOOD, GATHER_STONE, GATHER_IRON, DONE }

	private Stage stage = Stage.GATHER_WOOD;

	@Override
	public void start() {
		ChatFeedback.tell("Starting basic tool progression (wood -> stone -> iron). "
				+ "This is a small scaffold, not a full 'beat the game' bot - see README.md.");
		beginStage();
	}

	@Override
	public boolean tick() {
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		if (baritone.getMineProcess().isActive()) {
			return true;
		}
		advance();
		return stage != Stage.DONE;
	}

	private void advance() {
		switch (stage) {
			case GATHER_WOOD -> stage = Stage.GATHER_STONE;
			case GATHER_STONE -> stage = Stage.GATHER_IRON;
			case GATHER_IRON -> stage = Stage.DONE;
			default -> stage = Stage.DONE;
		}
		if (stage == Stage.DONE) {
			ChatFeedback.tell("Progression scaffold finished (wood/stone/iron gathered as available). "
					+ "Crafting, smelting, and anything past iron aren't automated here.");
		} else {
			beginStage();
		}
	}

	private void beginStage() {
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		switch (stage) {
			case GATHER_WOOD -> {
				ChatFeedback.tell("Gathering wood.");
				baritone.getMineProcess().mineByName(16,
						"oak_log", "spruce_log", "birch_log", "jungle_log",
						"acacia_log", "dark_oak_log", "mangrove_log", "cherry_log");
			}
			case GATHER_STONE -> {
				ChatFeedback.tell("Gathering stone.");
				baritone.getMineProcess().mineByName(32, "stone", "cobblestone", "deepslate");
			}
			case GATHER_IRON -> {
				ChatFeedback.tell("Gathering iron ore.");
				baritone.getMineProcess().mineByName(8, "iron_ore", "deepslate_iron_ore");
			}
			default -> {
			}
		}
	}

	@Override
	public void stop() {
		// IMineProcess's cancel() isn't confirmed across API versions - use the
		// universal "stop whatever Baritone is doing" call instead.
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	@Override
	public String describe() {
		return "progressing (" + stage.name().toLowerCase() + ")";
	}
}
