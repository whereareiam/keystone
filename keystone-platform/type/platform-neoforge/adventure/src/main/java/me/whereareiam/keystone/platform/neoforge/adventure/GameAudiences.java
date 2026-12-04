package me.whereareiam.keystone.platform.neoforge.adventure;

import net.kyori.adventure.audience.Audience;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Command sources and players as Adventure audiences on a NeoForge server, without adventure-platform: what they are
 * shown is converted into the game's components ({@link GameComponents}) and sent as the game sends it. One lives as
 * long as the mod that makes it, and keeps the boss bars it shows.
 * <pre>{@code
 * GameAudiences audiences = new GameAudiences();
 * audiences.source(context.getSource()).sendMessage(Component.text("Reloaded"));
 * audiences.player(player).showTitle(Title.title(Component.text("Welcome"), Component.empty()));
 * }</pre>
 * A player is shown chat, the action bar, titles, boss bars and sounds; the console and command blocks are shown chat.
 */
public final class GameAudiences {
	private final GameBossBars bossBars = new GameBossBars();

	/**
	 * Returns a command source's audience: a player, the console or a command block.
	 *
	 * @param source the source
	 * @return its audience
	 */
	public @NotNull Audience source(@NotNull CommandSourceStack source) {
		return new SourceAudience(source, bossBars);
	}

	/**
	 * Returns a player's audience.
	 *
	 * @param player the player
	 * @return their audience
	 */
	public @NotNull Audience player(@NotNull ServerPlayer player) {
		return source(player.createCommandSourceStack());
	}
}
