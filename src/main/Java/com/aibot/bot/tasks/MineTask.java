package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import com.aibot.util.ChatFeedback;

/**
 * Mining is one thing Baritone already does end-to-end (locate + path +
 * break), so this task is little more than start/stop plumbing around
 * {@code IMineProcess}.
 */
public class MineTask implements Task {

	private final String blockName;
	private boolean started = false;

	public MineTask(String blockName) {
		// Baritone's block-name lookup wants underscores, not spaces, e.g. "iron ore" -> "iron_ore".
		this.blockName = blockName.trim().toLowerCase().replace(' ', '_');
	}

	@Override
	public void start() {
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		// quantity 0 = unlimited (keep mining until stopped or none left in range)
		baritone.getMineProcess().mineByName(0, blockName);
		started = true;
		ChatFeedback.tell("Mining " + blockName + ".");
	}

	@Override
	public boolean tick() {
		if (!started) return false;
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		boolean active = baritone.getMineProcess().isActive();
		if (!active) {
			ChatFeedback.tell("Done mining (or couldn't find any more " + blockName + ").");
			return false;
		}
		return true;
	}

	@Override
	public void stop() {
		// IMineProcess doesn't reliably expose its own cancel() across versions in
		// the public API docs, so we use the universal "stop whatever Baritone is
		// doing" call instead.
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	@Override
	public String describe() {
		return "mining " + blockName;
	}
}
