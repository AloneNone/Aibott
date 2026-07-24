package com.aibot;

import com.aibot.ai.GroqClient;
import com.aibot.bot.BotBrain;
import com.aibot.command.ChatCommandListener;
import com.aibot.config.AIBotConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * Client-only entry point. This mod is client-side because it works by
 * driving Baritone, which itself only ever controls YOUR OWN client's
 * player - see README.md for the "who is the bot" explanation.
 */
public class AIBotMod implements ClientModInitializer {

	private static BotBrain brain;

	@Override
	public void onInitializeClient() {
		AIBotConfig config = AIBotConfig.load();
		GroqClient groqClient = new GroqClient(config.resolveGroqApiKey(), config.groqModel);
		brain = new BotBrain(config);

		ChatCommandListener.register(brain, config, groqClient);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player != null && client.world != null) {
				brain.tick();
			}
		});
	}

	public static BotBrain getBrain() {
		return brain;
	}
}
