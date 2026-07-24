package com.aibot.command;

import com.aibot.ai.BotCommand;
import com.aibot.ai.BotCommand.Action;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles the exact, common phrasings directly (no LLM round-trip needed):
 *
 *   kill <name>          attack <name>
 *   mine <block>          get <block>
 *   follow <name>
 *   come / come here
 *   protect / protect me / guard me
 *   stop / cancel / halt
 *   equip / equip weapon / equip armor
 *   enchant
 *   goto <x> <y> <z>
 *   status / what are you doing
 *
 * Returns null when the text doesn't match any known shape, so the caller
 * can fall back to {@link com.aibot.ai.GroqClient} for open-ended phrasing.
 */
public final class CommandParser {

	private static final Pattern KILL = Pattern.compile(
			"^(?:kill|attack|fight)\\s+(.+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern MINE = Pattern.compile(
			"^(?:mine|get|gather|dig)\\s+(?:me\\s+)?(?:some\\s+)?(\\d+\\s+)?(.+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern FOLLOW = Pattern.compile(
			"^follow\\s+(.+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern GOTO = Pattern.compile(
			"^(?:goto|go to)\\s+(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)$", Pattern.CASE_INSENSITIVE);

	private CommandParser() {
	}

	public static BotCommand tryParse(String text) {
		String t = text.trim();
		String lower = t.toLowerCase();

		if (lower.equals("come") || lower.equals("come here") || lower.equals("come to me")) {
			return BotCommand.of(Action.COME, null);
		}
		if (lower.equals("stop") || lower.equals("cancel") || lower.equals("halt") || lower.equals("stay")) {
			return BotCommand.of(Action.STOP, null);
		}
		if (lower.equals("protect") || lower.equals("protect me") || lower.equals("guard me") || lower.equals("guard")) {
			return BotCommand.of(Action.PROTECT, null);
		}
		if (lower.equals("enchant") || lower.equals("go enchant")) {
			return BotCommand.of(Action.ENCHANT, null);
		}
		if (lower.equals("status") || lower.equals("what are you doing") || lower.equals("report")) {
			return BotCommand.of(Action.STATUS, null);
		}
		if (lower.equals("equip") || lower.equals("gear up")) {
			return BotCommand.of(Action.EQUIP, "all");
		}
		if (lower.equals("equip weapon") || lower.equals("equip sword")) {
			return BotCommand.of(Action.EQUIP, "weapon");
		}
		if (lower.equals("equip armor") || lower.equals("equip armour")) {
			return BotCommand.of(Action.EQUIP, "armor");
		}
		if (lower.equals("progress") || lower.equals("beat the game") || lower.equals("play the game")) {
			return BotCommand.of(Action.PROGRESS, null);
		}

		Matcher m;

		m = KILL.matcher(t);
		if (m.matches()) {
			return BotCommand.of(Action.KILL, m.group(1).trim());
		}

		m = FOLLOW.matcher(t);
		if (m.matches()) {
			return BotCommand.of(Action.FOLLOW, m.group(1).trim());
		}

		m = GOTO.matcher(t);
		if (m.matches()) {
			BotCommand cmd = BotCommand.of(Action.GOTO, null);
			cmd.x = Integer.parseInt(m.group(1));
			cmd.y = Integer.parseInt(m.group(2));
			cmd.z = Integer.parseInt(m.group(3));
			return cmd;
		}

		m = MINE.matcher(t);
		if (m.matches()) {
			return BotCommand.of(Action.MINE, m.group(2).trim());
		}

		return null;
	}
}
