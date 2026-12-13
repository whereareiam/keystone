package me.whereareiam.keystone.platform.neoforge;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import static org.mockito.Mockito.when;

/**
 * The game's objects the tests need, as Minecraft 26.3 makes them: a source with an entity takes its name from the
 * entity, one without is given a name.
 */
final class GameFixtures {
	private GameFixtures() {
	}

	static ClientInformation information(String language) {
		return new ClientInformation(language, 8, ChatVisiblity.FULL, true, 0, HumanoidArm.RIGHT, false, true, ParticleStatus.ALL);
	}

	static CommandSourceStack player(MinecraftServer server, ServerPlayer player, String name) {
		when(player.getPlainTextName()).thenReturn(name);
		return new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, PermissionSet.ALL_PERMISSIONS, server, player);
	}

	static CommandSourceStack console(MinecraftServer server, String name) {
		return named(server, server, name);
	}

	static CommandSourceStack nobody(MinecraftServer server, String name) {
		return named(server, CommandSource.NULL, name);
	}

	private static CommandSourceStack named(MinecraftServer server, CommandSource sender, String name) {
		return new CommandSourceStack(sender, Vec3.ZERO, Vec2.ZERO, null, PermissionSet.ALL_PERMISSIONS, Component.literal(name), server);
	}
}
