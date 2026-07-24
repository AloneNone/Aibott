package com.aibot.ai;

/**
 * A normalized instruction the rest of the mod acts on, regardless of whether
 * it came from the deterministic regex parser or from Groq.
 */
public class BotCommand {

	public enum Action {
		KILL, MINE, FOLLOW, COME, PROTECT, STOP,
		EQUIP, ENCHANT, GOTO, PROGRESS, STATUS, UNKNOWN
	}

	public Action action = Action.UNKNOWN;

	/** Player name, mob type ("zombie", "any"), or block name ("diamond_ore"), depending on action. */
	public String target;

	public Integer x;
	public Integer y;
	public Integer z;

	/** Short human-readable reason, only used for logging / chat feedback when action is UNKNOWN. */
	public String note;

	public static BotCommand of(Action action, String target) {
		BotCommand c = new BotCommand();
		c.action = action;
		c.target = target;
		return c;
	}

	public static BotCommand unknown(String note) {
		BotCommand c = new BotCommand();
		c.action = Action.UNKNOWN;
		c.note = note;
		return c;
	}

	@Override
	public String toString() {
		return "BotCommand{action=" + action + ", target=" + target
				+ (x != null ? ", pos=" + x + "," + y + "," + z : "") + "}";
	}
}
