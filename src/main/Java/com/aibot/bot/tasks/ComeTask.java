package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.GoalNear;
import com.aibot.bot.TargetFinder;
import com.aibot.util.ChatFeedback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/** Unlike FollowTask, this finishes once the bot arrives - it doesn't keep tailing the owner forever. */
public class ComeTask implements Task {

	private static final double ARRIVED_DISTANCE = 3.0;
	private static final double REPATH_THRESHOLD = 2.0;

	private final String ownerName;
	private Vec3d lastGoal;
	private boolean gaveUp = false;

	public ComeTask(String ownerName) {
		this.ownerName = ownerName;
	}

	@Override
	public void start() {
		if (ownerName == null || ownerName.isBlank()) {
			gaveUp = true;
			ChatFeedback.tell("No owner configured to come to - set ownerName in config/aibot.json.");
			return;
		}
		ChatFeedback.tell("On my way.");
	}

	@Override
	public boolean tick() {
		if (gaveUp) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return true;

		Optional<PlayerEntity> owner = TargetFinder.findPlayer(ownerName);
		if (owner.isEmpty()) {
			return true; // owner temporarily out of render distance; keep waiting rather than give up
		}

		Vec3d ownerPos = owner.get().getPos();
		double dist = mc.player.getPos().distanceTo(ownerPos);
		if (dist <= ARRIVED_DISTANCE) {
			BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
			ChatFeedback.tell("Arrived.");
			return false;
		}

		if (lastGoal == null || lastGoal.distanceTo(ownerPos) > REPATH_THRESHOLD) {
			IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
			baritone.getCustomGoalProcess().setGoalAndPath(new GoalNear(owner.get().getBlockPos(), 2));
			lastGoal = ownerPos;
		}
		return true;
	}

	@Override
	public void stop() {
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	@Override
	public String describe() {
		return "coming to " + ownerName;
	}
}
