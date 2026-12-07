package me.whereareiam.keystone.platform.neoforge;

import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.common.render.PlatformText;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The game's own component as NeoForge's text, converted through the non-wrapping serializer of the running server's
 * adventure-platform audiences: as it is, so a text worded in a reader's language is not translated again when the game
 * sends it, and with the server's registries for the items and entities a hover shows.
 */
@RequiredArgsConstructor
final class GameText implements PlatformText<net.minecraft.network.chat.Component> {
	private final Supplier<@Nullable MinecraftServer> server;
	private final Function<MinecraftServer, MinecraftServerAudiences> audiences;

	@Override
	public net.minecraft.network.chat.@NotNull Component toPlatform(@NotNull Component component) {
		return serializer().serialize(Objects.requireNonNull(component, "component"));
	}

	@Override
	public @NotNull Component toAdventure(net.minecraft.network.chat.@NotNull Component text) {
		return serializer().deserialize(Objects.requireNonNull(text, "text"));
	}

	private ComponentSerializer<Component, Component, net.minecraft.network.chat.Component> serializer() {
		MinecraftServer running = server.get();
		if (running == null) throw new IllegalStateException("No server is running");

		return audiences.apply(running).nonWrappingSerializer();
	}
}
