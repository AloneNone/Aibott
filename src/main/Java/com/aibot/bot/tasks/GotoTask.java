package com.aibot.bot.tasks;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.GoalBlock;
import com.aibot.util.ChatFeedback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

public class GotoTask implements Task {

	private static final int ARRIVE_TOLERANCE = 2;

	private final int x, y, z;

	public GotoTask(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	@Override
	public void start() {
		IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
		baritone.getCustomGoalProcess().setGoalAndPath(new GoalBlock(x, y, z));
		ChatFeedback.tell("Heading to " + x + " " + y + " " + z + ".");
	}

	@Override
	public boolean tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return true;
		BlockPos pos = mc.player.getBlockPos();
		boolean arrived = Math.abs(pos.getX() - x) <= ARRIVE_TOLERANCE
				&& Math.abs(pos.getY() - y) <= ARRIVE_TOLERANCE
				&& Math.abs(pos.getZ() - z) <= ARRIVE_TOLERANCE;
		if (arrived) {
			ChatFeedback.tell("Arrived at " + x + " " + y + " " + z + ".");
			return false;
		}
		return true;
	}

	@Override
	public void stop() {
		BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
	}

	@Override
	public String describe() {
		return "heading to " + x + "," + y + "," + z;
	}
}
