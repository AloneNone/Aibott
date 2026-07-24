package com.aibot.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class ChatFeedback {

	private ChatFeedback() {
	}

	/** Prints a local-only line in your own chat (never sent to the server/other players). */
	public static void tell(String message) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null) {
			mc.player.sendMessage(Text.literal("[AIBot] " + message), false);
		}
	}
}
