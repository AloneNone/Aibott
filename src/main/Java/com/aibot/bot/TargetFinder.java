package com.aibot.bot;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.Optional;

/** Looks up an entity in the loaded world by player name or mob type name. */
public final class TargetFinder {

	private TargetFinder() {
	}

	/** Case-insensitive player name match among currently-loaded (rendered) players. */
	public static Optional<PlayerEntity> findPlayer(String name) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return Optional.empty();

		String needle = name.trim();
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			if (p.getGameProfile().getName().equalsIgnoreCase(needle)) {
				return Optional.of(p);
			}
		}
		return Optional.empty();
	}

	/**
	 * Finds the nearest matching hostile/living entity to {@code origin}.
	 * {@code typeOrAny} may be a vanilla entity id like "zombie", "skeleton",
	 * "spider", or the special values "any"/"mob"/"monster" for the nearest
	 * hostile of any kind.
	 */
	public static Optional<LivingEntity> findMob(String typeOrAny, Vec3d origin, double radius) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return Optional.empty();

		String needle = typeOrAny == null ? "any" : typeOrAny.trim().toLowerCase();
		boolean any = needle.isEmpty() || needle.equals("any") || needle.equals("mob") || needle.equals("monster")
				|| needle.equals("enemy") || needle.equals("enemies") || needle.equals("hostile") || needle.equals("hostiles");

		Identifier wantedId = any ? null : Identifier.of("minecraft", needle.replace(' ', '_'));

		return mc.world.getEntitiesByClass(LivingEntity.class,
						net.minecraft.util.math.Box.of(origin, radius * 2, radius * 2, radius * 2),
						e -> e.isAlive() && !(e instanceof PlayerEntity))
				.stream()
				.filter(e -> any ? e instanceof HostileEntity : matchesType(e, wantedId))
				.min(Comparator.comparingDouble(e -> e.getPos().squaredDistanceTo(origin)));
	}

	private static boolean matchesType(Entity e, Identifier wantedId) {
		Identifier actual = Registries.ENTITY_TYPE.getId(e.getType());
		return actual.equals(wantedId);
	}

	/** Resolves a KILL command target: try a player name first, then a mob type. */
	public static Optional<LivingEntity> resolveKillTarget(String name, Vec3d origin, double radius) {
		Optional<PlayerEntity> player = findPlayer(name);
		if (player.isPresent()) {
			return Optional.of(player.get());
		}
		return findMob(name, origin, radius);
	}
}
