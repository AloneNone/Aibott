package com.aibot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Simple JSON-backed settings file at config/aibot.json.
 *
 * Only "ownerName" is security-relevant: the mod will only ever act on chat
 * commands sent by this player (or by yourself, in single player). Everyone
 * else's chat is ignored, so randoms in a public server chat cannot puppet
 * your character.
 */
public class AIBotConfig {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance()
			.getConfigDir()
			.resolve("aibot.json");

	/** Player name whose chat commands the bot obeys. Empty = obey yourself only. */
	public String ownerName = "";

	/** Word that must start a chat line for it to be treated as a bot command, e.g. "bot kill Steve". */
	public String triggerWord = "bot";

	/**
	 * Groq API key. Leave blank to disable the natural-language fallback -
	 * the deterministic fast-path commands (kill/mine/follow/come/stop/
	 * equip/protect/goto) still work fine without any API key.
	 *
	 * Prefer setting the GROQ_API_KEY environment variable instead of
	 * writing your key into this file, since this file is not encrypted.
	 */
	public String groqApiKey = "";

	/** See https://console.groq.com/docs/models for current model IDs. */
	public String groqModel = "llama-3.1-8b-instant";

	/** Radius (blocks) the "protect" task watches around the owner for hostile mobs. */
	public double protectRadius = 16.0;

	public static AIBotConfig load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH)) {
				AIBotConfig cfg = GSON.fromJson(reader, AIBotConfig.class);
				if (cfg != null) {
					return cfg;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		AIBotConfig fresh = new AIBotConfig();
		fresh.save();
		return fresh;
	}

	public void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	/** Resolves the API key from env var first (recommended), config file second. */
	public String resolveGroqApiKey() {
		String env = System.getenv("GROQ_API_KEY");
		if (env != null && !env.isBlank()) {
			return env;
		}
		return groqApiKey;
	}
}
