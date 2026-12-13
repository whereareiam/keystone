package me.whereareiam.keystone.platform.neoforge;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * The game's objects the tests need, as Minecraft 1.21.9 makes them: a player's commands come from a source it hands
 * out, permissions are a set, and a source still names itself.
 */
final class GameFixtures {
	private GameFixtures() {
	}

	static ClientInformation information(String language) {
		return new ClientInformation(language, 8, ChatVisiblity.FULL, true, 0, HumanoidArm.RIGHT, false, true, ParticleStatus.ALL);
	}

	static CommandSourceStack player(MinecraftServer server, ServerPlayer player, String name) {
		return source(server, CommandSource.NULL, player, name);
	}

	static CommandSourceStack console(MinecraftServer server, String name) {
		return source(server, server, null, name);
	}

	static CommandSourceStack nobody(MinecraftServer server, String name) {
		return source(server, CommandSource.NULL, null, name);
	}

	private static CommandSourceStack source(MinecraftServer server, CommandSource sender, Entity entity, String name) {
		return new CommandSourceStack(sender, Vec3.ZERO, Vec2.ZERO, null, PermissionSet.ALL_PERMISSIONS, name, Component.literal(name), server, entity);
	}
}
