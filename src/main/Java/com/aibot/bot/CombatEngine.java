package com.aibot.bot;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.GoalNear;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Approaches a target using Baritone's pathfinder, then switches to manual
 * aim + attack once in melee range. Baritone itself has no combat features -
 * it only gets you close - so the swing/attack loop here is hand-rolled.
 *
 * NOTE: automating combat like this is functionally similar to a "kill aura"
 * assist. Many multiplayer servers explicitly forbid this kind of automation
 * (and run anti-cheat that can detect Baritone-style movement) even though
 * the underlying mods are legal software. Use this against mobs, or against
 * players only on servers/worlds where you and everyone involved have agreed
 * assist mods are fine.
 */
public final class CombatEngine {

	private static final double ATTACK_RANGE = 3.2;
	private static final double REPATH_THRESHOLD = 2.0;

	private Vec3d lastGoalPos;

	/**
	 * @return false once the target is dead, unloaded, or otherwise no longer valid
	 */
	public boolean tick(LivingEntity target) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientPlayerEntity player = mc.player;
		if (player == null || target == null || !target.isAlive() || target.isRemoved()) {
			return false;
		}

		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		double dist = player.getPos().distanceTo(target.getPos());

		if (dist > ATTACK_RANGE) {
			Vec3d targetPos = target.getPos();
			if (lastGoalPos == null || lastGoalPos.distanceTo(targetPos) > REPATH_THRESHOLD) {
				baritone.getCustomGoalProcess().setGoalAndPath(
						new GoalNear(target.getBlockPos(), 1));
				lastGoalPos = targetPos;
			}
		} else {
			// Close enough: stop walking, square up, and swing.
			baritone.getPathingBehavior().cancelEverything();
			lastGoalPos = null;
			lookAt(player, target);

			if (mc.interactionManager != null && player.getAttackCooldownProgress(0.5f) >= 1.0f) {
				mc.interactionManager.attackEntity(player, target);
				player.swingHand(Hand.MAIN_HAND);
			}
		}

		return true;
	}

	public void stop() {
		lastGoalPos = null;
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		baritone.getPathingBehavior().cancelEverything();
	}

	private static void lookAt(ClientPlayerEntity player, LivingEntity target) {
		Vec3d delta = target.getEyePos().subtract(player.getEyePos());
		double distXZ = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
		float yaw = (float) (MathHelper.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0f;
		float pitch = (float) -(MathHelper.atan2(delta.y, distXZ) * (180.0 / Math.PI));
		player.setYaw(yaw);
		player.setPitch(pitch);
	}
}
