package com.aibot.bot.tasks;

import com.aibot.bot.CombatEngine;
import com.aibot.bot.TargetFinder;
import com.aibot.util.ChatFeedback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

import java.util.Optional;

public class KillTask implements Task {

	private static final double SEARCH_RADIUS = 48.0;
	private static final int RETRY_TICKS = 20; // re-search once a second if target not yet found

	private final String targetName;
	private final CombatEngine engine = new CombatEngine();

	private LivingEntity target;
	private int ticksSinceSearch = 0;

	public KillTask(String targetName) {
		this.targetName = targetName;
	}

	@Override
	public void start() {
		tryAcquire();
	}

	@Override
	public boolean tick() {
		if (target == null || !target.isAlive()) {
			ticksSinceSearch++;
			if (ticksSinceSearch >= RETRY_TICKS) {
				ticksSinceSearch = 0;
				if (!tryAcquire()) {
					return true; // keep waiting/searching
				}
			} else {
				return true;
			}
		}

		boolean stillValid = engine.tick(target);
		if (!stillValid) {
			ChatFeedback.tell((targetName == null ? "Target" : targetName) + " is down or lost. Standing by.");
			target = null;
			return false;
		}
		return true;
	}

	@Override
	public void stop() {
		engine.stop();
	}

	@Override
	public String describe() {
		return "hunting " + targetName + (target != null ? " (engaged)" : " (searching)");
	}

	private boolean tryAcquire() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return false;

		Optional<LivingEntity> found = TargetFinder.resolveKillTarget(
				targetName, mc.player.getPos(), SEARCH_RADIUS);

		if (found.isPresent()) {
			target = found.get();
			ChatFeedback.tell("Found " + targetName + ", engaging.");
			return true;
		}
		return false;
	}
}
