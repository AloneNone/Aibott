package com.aibot.ai;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/**
 * Talks to Groq's OpenAI-compatible chat completions endpoint
 * (https://console.groq.com/docs/text-chat) and asks it to turn a free-form
 * player instruction into one strict JSON object describing a bot action.
 *
 * This is only the *fallback* path. Simple, exact commands are handled by
 * {@link com.aibot.command.CommandParser} without ever calling the network -
 * that keeps common actions (kill/mine/follow/stop) instant and free, and
 * only spends an API call on genuinely open-ended phrasing like
 * "go get me some iron and make a sword".
 */
public class GroqClient {

	private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";

	// Runs the blocking HTTP call off the render/game thread.
	private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(r -> {
		Thread t = new Thread(r, "aibot-groq");
		t.setDaemon(true);
		return t;
	});

	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.build();

	private static final Gson GSON = new Gson();

	private static final String SYSTEM_PROMPT = """
			You translate a Minecraft player's chat instruction into ONE JSON object \
			describing what their bot companion should do. Reply with JSON ONLY, no \
			prose, no markdown fences.

			Schema:
			{
			  "action": "KILL" | "MINE" | "FOLLOW" | "COME" | "PROTECT" | "STOP" | "EQUIP" | "ENCHANT" | "GOTO" | "PROGRESS" | "STATUS" | "UNKNOWN",
			  "target": string or null,
			  "x": integer or null,
			  "y": integer or null,
			  "z": integer or null
			}

			Guidance:
			- KILL target = a player name or a mob type (e.g. "zombie", "any").
			- MINE target = a block/ore id (e.g. "diamond_ore", "iron_ore", "oak_log").
			- FOLLOW target = a player name.
			- COME: bot should path to the owner's current position, no target needed.
			- PROTECT: bot should guard the owner from nearby hostiles until told to stop.
			- STOP: cancel whatever the bot is doing.
			- EQUIP target = "weapon", "armor", or "all".
			- ENCHANT: bot should walk to the nearest enchanting table.
			- GOTO requires x/y/z.
			- PROGRESS: open-ended survival progression (gather resources, craft tools).
			- STATUS: player is asking what the bot is currently doing.
			- If the instruction isn't a bot command at all (e.g. ordinary chat chatter), \
			use UNKNOWN.

			Respond with the JSON object and nothing else.
			""";

	private final String apiKey;
	private final String model;

	public GroqClient(String apiKey, String model) {
		this.apiKey = apiKey;
		this.model = model;
	}

	public boolean isConfigured() {
		return apiKey != null && !apiKey.isBlank();
	}

	/**
	 * Classifies {@code utterance} asynchronously. The returned future always
	 * completes (never throws) - network or parsing failures resolve to
	 * {@link BotCommand#unknown}, so callers don't need their own try/catch.
	 */
	public CompletableFuture<BotCommand> classify(String utterance) {
		if (!isConfigured()) {
			return CompletableFuture.completedFuture(
					BotCommand.unknown("Groq API key not configured"));
		}

		return CompletableFuture.supplyAsync(() -> {
			try {
				return doClassify(utterance);
			} catch (Exception e) {
				e.printStackTrace();
				return BotCommand.unknown("Groq request failed: " + e.getMessage());
			}
		}, EXECUTOR);
	}

	private BotCommand doClassify(String utterance) throws Exception {
		JsonObject userMsg = new JsonObject();
		userMsg.addProperty("role", "user");
		userMsg.addProperty("content", utterance);

		JsonObject systemMsg = new JsonObject();
		systemMsg.addProperty("role", "system");
		systemMsg.addProperty("content", SYSTEM_PROMPT);

		JsonArray messages = new JsonArray();
		messages.add(systemMsg);
		messages.add(userMsg);

		JsonObject responseFormat = new JsonObject();
		responseFormat.addProperty("type", "json_object");

		JsonObject body = new JsonObject();
		body.addProperty("model", model);
		body.add("messages", messages);
		body.add("response_format", responseFormat);
		body.addProperty("temperature", 0.0);
		body.addProperty("max_completion_tokens", 200);

		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(ENDPOINT))
				.timeout(Duration.ofSeconds(15))
				.header("Authorization", "Bearer " + apiKey)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
				.build();

		HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());

		if (response.statusCode() != 200) {
			return BotCommand.unknown("Groq HTTP " + response.statusCode() + ": " + response.body());
		}

		JsonObject top = GSON.fromJson(response.body(), JsonObject.class);
		JsonArray choices = top.getAsJsonArray("choices");
		if (choices == null || choices.isEmpty()) {
			return BotCommand.unknown("Groq returned no choices");
		}
		String content = choices.get(0).getAsJsonObject()
				.getAsJsonObject("message")
				.get("content").getAsString();

		return parseCommandJson(content);
	}

	private BotCommand parseCommandJson(String jsonText) {
		try {
			JsonObject obj = GSON.fromJson(jsonText, JsonObject.class);
			BotCommand cmd = new BotCommand();

			String actionStr = obj.has("action") && !obj.get("action").isJsonNull()
					? obj.get("action").getAsString().trim().toUpperCase()
					: "UNKNOWN";
			try {
				cmd.action = BotCommand.Action.valueOf(actionStr);
			} catch (IllegalArgumentException e) {
				cmd.action = BotCommand.Action.UNKNOWN;
				cmd.note = "Model returned unrecognized action: " + actionStr;
			}

			if (obj.has("target") && !obj.get("target").isJsonNull()) {
				cmd.target = obj.get("target").getAsString();
			}
			if (obj.has("x") && !obj.get("x").isJsonNull()) cmd.x = obj.get("x").getAsInt();
			if (obj.has("y") && !obj.get("y").isJsonNull()) cmd.y = obj.get("y").getAsInt();
			if (obj.has("z") && !obj.get("z").isJsonNull()) cmd.z = obj.get("z").getAsInt();

			return cmd;
		} catch (Exception e) {
			return BotCommand.unknown("Could not parse model output: " + jsonText);
		}
	}
}
