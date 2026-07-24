package com.aibot.command;

import com.aibot.ai.BotCommand;
import com.aibot.ai.GroqClient;
import com.aibot.bot.BotBrain;
import com.aibot.config.AIBotConfig;
import com.aibot.util.ChatFeedback;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;

/**
 * Wires the "who's allowed to command the bot, and what did they say" logic
 * to {@link BotBrain}. Registered once from {@code AIBotMod.onInitializeClient}.
 *
 * Fires for every chat line the client receives (yours included, since the
 * server echoes your own messages back to you) - see
 * ClientReceiveMessageEvents.Chat in fabric-message-api-v1. The sender is a
 * GameProfile (name + UUID), not a full PlayerEntity, so we compare by
 * name/UUID rather than requiring the sender to be a loaded/rendered entity.
 */
public final class ChatCommandListener {

	private ChatCommandListener() {
	}

	public static void register(BotBrain brain, AIBotConfig config, GroqClient groqClient) {
		ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) ->
				handle(brain, config, groqClient, sender, message.getString()));
	}

	private static void handle(BotBrain brain, AIBotConfig config, GroqClient groqClient,
	                            GameProfile sender, String rawText) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || sender == null) {
			return;
		}

		boolean isOwner = config.ownerName == null || config.ownerName.isBlank()
				? sender.getId().equals(mc.player.getUuid())
				: sender.getName().equalsIgnoreCase(config.ownerName);

		if (!isOwner) {
			return;
		}

		String trigger = config.triggerWord == null || config.triggerWord.isBlank() ? "bot" : config.triggerWord.trim();
		String text = rawText.trim();

		String remainder;
		if (text.equalsIgnoreCase(trigger)) {
			remainder = "";
		} else if (text.length() > trigger.length()
				&& text.regionMatches(true, 0, trigger, 0, trigger.length())
				&& Character.isWhitespace(text.charAt(trigger.length()))) {
			remainder = text.substring(trigger.length()).trim();
		} else {
			return; // not addressed to the bot
		}

		if (remainder.isEmpty()) {
			ChatFeedback.tell("Yes? Try \"" + trigger + " kill <name>\", \"" + trigger + " mine <block>\", \""
					+ trigger + " come\", \"" + trigger + " protect\", or \"" + trigger + " stop\".");
			return;
		}

		BotCommand fast = CommandParser.tryParse(remainder);
		if (fast != null) {
			brain.dispatch(fast);
			return;
		}

		if (!groqClient.isConfigured()) {
			ChatFeedback.tell("I don't understand \"" + remainder + "\" and no Groq API key is configured, "
					+ "so I can only follow exact commands (kill/mine/follow/come/protect/stop/equip/enchant/goto/status).");
			return;
		}

		ChatFeedback.tell("Thinking about: \"" + remainder + "\"...");
		groqClient.classify(remainder).thenAccept(cmd ->
				mc.execute(() -> {
					if (cmd.action == BotCommand.Action.UNKNOWN) {
						ChatFeedback.tell("Not sure what to do with that"
								+ (cmd.note != null ? " (" + cmd.note + ")" : "") + ".");
					} else {
						brain.dispatch(cmd);
					}
				}));
	}
}
