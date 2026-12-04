package me.whereareiam.keystone.platform.neoforge.adventure;

import net.kyori.adventure.bossbar.BossBar;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The game's boss bars behind the Adventure boss bars shown: one each, made as it is first shown with its name,
 * progress, colour and overlay of that moment, and dropped once no player sees it.
 */
final class GameBossBars {
	private final Map<BossBar, ServerBossEvent> shown = new IdentityHashMap<>();

	/** Shows a boss bar to a player. */
	synchronized void show(@NotNull BossBar bar, @NotNull ServerPlayer player) {
		shown.computeIfAbsent(bar, ignored -> game(bar, player)).addPlayer(player);
	}

	/** Hides a boss bar from a player. */
	synchronized void hide(@NotNull BossBar bar, @NotNull ServerPlayer player) {
		ServerBossEvent game = shown.get(bar);
		if (game == null) return;

		game.removePlayer(player);
		if (game.getPlayers().isEmpty()) shown.remove(bar);
	}

	private static ServerBossEvent game(BossBar bar, ServerPlayer player) {
		ServerBossEvent game = new ServerBossEvent(GameComponents.toGame(bar.name(), player.registryAccess()), GameKinds.colour(bar.color()),
				GameKinds.overlay(bar.overlay()));
		game.setProgress(bar.progress());

		return game;
	}
}
