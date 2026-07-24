package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.GoalNear;
import com.aibot.bot.CombatEngine;
import com.aibot.bot.TargetFinder;
import com.aibot.util.ChatFeedback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/**
 * Watches for hostile mobs near the owner and fights them off. When the area
 * is clear it loosely follows the owner so it doesn't get left behind.
 *
 * This is meant to run on a companion/alt client whose bot character stands
 * apart from the owner's own character - see README.md.
 */
public class ProtectTask implements Task {

	private static final int SCAN_PERIOD_TICKS = 10;
	private static final double FOLLOW_TRIGGER_DISTANCE = 8.0;

	private final String ownerName;
	private final double radius;
	private final CombatEngine engine = new CombatEngine();

	private LivingEntity currentThreat;
	private int scanTimer = 0;
	private Vec3d lastFollowGoal;

	public ProtectTask(String ownerName, double radius) {
		this.ownerName = ownerName;
		this.radius = radius;
	}

	@Override
	public void start() {
		ChatFeedback.tell("On guard duty" + (ownerName.isBlank() ? "." : " for " + ownerName + "."));
	}

	@Override
	public boolean tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return true;

		if (currentThreat != null) {
			boolean stillFighting = engine.tick(currentThreat);
			if (!stillFighting) {
				currentThreat = null;
			}
			return true; // protect runs until explicitly stopped
		}

		scanTimer++;
		if (scanTimer < SCAN_PERIOD_TICKS) {
			return true;
		}
		scanTimer = 0;

		Optional<PlayerEntity> owner = ownerName.isBlank() ? Optional.empty() : TargetFinder.findPlayer(ownerName);
		Vec3d referencePoint = owner.map(PlayerEntity::getPos).orElse(mc.player.getPos());

		Optional<LivingEntity> threat = TargetFinder.findMob("any", referencePoint, radius);
		if (threat.isPresent()) {
			currentThreat = threat.get();
			ChatFeedback.tell("Threat spotted, engaging!");
			return true;
		}

		// Nothing to fight - stay near the owner instead of standing still forever.
		owner.ifPresent(o -> {
			double dist = mc.player.getPos().distanceTo(o.getPos());
			if (dist > FOLLOW_TRIGGER_DISTANCE) {
				Vec3d ownerPos = o.getPos();
				if (lastFollowGoal == null || lastFollowGoal.distanceTo(ownerPos) > 3.0) {
					IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
					baritone.getCustomGoalProcess().setGoalAndPath(new GoalNear(o.getBlockPos(), 3));
					lastFollowGoal = ownerPos;
				}
			}
		});

		return true;
	}

	@Override
	public void stop() {
		engine.stop();
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	@Override
	public String describe() {
		return currentThreat != null ? "protecting (fighting a threat)" : "protecting (patrolling)";
	}
}
