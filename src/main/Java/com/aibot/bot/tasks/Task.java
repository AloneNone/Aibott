package com.aibot.bot.tasks;

/**
 * One running behavior of the bot (mining, following, fighting, ...).
 * {@link com.aibot.bot.BotBrain} owns at most one active Task at a time -
 * starting a new one always stops whatever was running before.
 */
public interface Task {

	void start();

	/** Called once per client tick. Return false when the task has finished on its own. */
	boolean tick();

	/** Called when the task is interrupted (new command) or explicitly stopped. */
	void stop();

	/** Short present-tense description for chat feedback / the "status" command. */
	String describe();
}
