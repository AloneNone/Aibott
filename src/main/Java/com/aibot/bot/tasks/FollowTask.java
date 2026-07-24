package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import com.aibot.bot.TargetFinder;
import com.aibot.util.ChatFeedback;
import net.minecraft.entity.player.PlayerEntity;

import java.util.Optional;

public class FollowTask implements Task {

	private final String playerName;
	private boolean gaveUp = false;

	public FollowTask(String playerName) {
		this.playerName = playerName;
	}

	@Override
	public void start() {
		Optional<PlayerEntity> target = TargetFinder.findPlayer(playerName);
		if (target.isEmpty()) {
			gaveUp = true;
			ChatFeedback.tell("Can't see a player named " + playerName + " nearby.");
			return;
		}
		PlayerEntity player = target.get();
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		baritone.getFollowProcess().follow(entity -> entity == player);
		ChatFeedback.tell("Following " + playerName + ".");
	}

	@Override
	public boolean tick() {
		if (gaveUp) return false;
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		return baritone.getFollowProcess().isActive();
	}

	@Override
	public void stop() {
		BaritoneAPI.getProvider().getPrimaryBaritone().getFollowProcess().cancel();
	}

	@Override
	public String describe() {
		return "following " + playerName;
	}
}
