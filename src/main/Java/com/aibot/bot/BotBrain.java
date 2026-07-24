package com.aibot.bot;

import baritone.api.BaritoneAPI;
import com.aibot.ai.BotCommand;
import com.aibot.bot.tasks.*;
import com.aibot.config.AIBotConfig;
import com.aibot.util.ChatFeedback;

/**
 * The one place that owns "what is the bot doing right now". Exactly one
 * {@link Task} runs at a time; issuing a new command always stops the
 * previous task first, so commands interrupt cleanly instead of stacking.
 */
public class BotBrain {

	private final AIBotConfig config;
	private Task currentTask;

	public BotBrain(AIBotConfig config) {
		this.config = config;
	}

	public void dispatch(BotCommand cmd) {
		switch (cmd.action) {
			case KILL -> {
				if (cmd.target == null || cmd.target.isBlank()) {
					ChatFeedback.tell("Kill who? e.g. \"" + trigger() + " kill Steve\" or \"" + trigger() + " kill zombie\".");
					return;
				}
				setTask(new KillTask(cmd.target));
			}
			case MINE -> {
				if (cmd.target == null || cmd.target.isBlank()) {
					ChatFeedback.tell("Mine what? e.g. \"" + trigger() + " mine diamond_ore\".");
					return;
				}
				setTask(new MineTask(cmd.target));
			}
			case FOLLOW -> {
				if (cmd.target == null || cmd.target.isBlank()) {
					ChatFeedback.tell("Follow who?");
					return;
				}
				setTask(new FollowTask(cmd.target));
			}
			case COME -> setTask(new ComeTask(config.ownerName));
			case PROTECT -> setTask(new ProtectTask(config.ownerName, config.protectRadius));
			case EQUIP -> setTask(new EquipTask(cmd.target));
			case ENCHANT -> setTask(new EnchantTask());
			case PROGRESS -> setTask(new ProgressTask());
			case GOTO -> {
				if (cmd.x == null || cmd.y == null || cmd.z == null) {
					ChatFeedback.tell("Need x, y, and z to go somewhere specific.");
					return;
				}
				setTask(new GotoTask(cmd.x, cmd.y, cmd.z));
			}
			case STOP -> {
				stop();
				ChatFeedback.tell("Stopped.");
			}
			case STATUS -> ChatFeedback.tell(currentTask == null ? "Idle." : "Currently " + currentTask.describe() + ".");
			case UNKNOWN -> ChatFeedback.tell("Didn't understand that" + (cmd.note != null ? " (" + cmd.note + ")" : "") + ".");
		}
	}

	/** Call once per client tick (e.g. from ClientTickEvents.END_CLIENT_TICK). */
	public void tick() {
		if (currentTask == null) return;
		boolean keepGoing = currentTask.tick();
		if (!keepGoing) {
			currentTask = null;
		}
	}

	public void stop() {
		if (currentTask != null) {
			currentTask.stop();
			currentTask = null;
		}
		// Belt-and-suspenders: make sure nothing Baritone-side is still moving us.
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	private void setTask(Task next) {
		if (currentTask != null) {
			currentTask.stop();
		}
		currentTask = next;
		currentTask.start();
	}

	private String trigger() {
		return config.triggerWord == null || config.triggerWord.isBlank() ? "bot" : config.triggerWord;
	}
}
