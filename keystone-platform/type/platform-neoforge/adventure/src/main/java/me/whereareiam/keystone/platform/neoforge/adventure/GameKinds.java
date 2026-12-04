package me.whereareiam.keystone.platform.neoforge.adventure;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.sound.Sound;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.NotNull;

/** Adventure's kinds of boss bar colour, overlay and sound source as the game's. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class GameKinds {
	/** @return the game's colour of a boss bar */
	static @NotNull BossEvent.BossBarColor colour(@NotNull BossBar.Color colour) {
		return switch (colour) {
			case PINK -> BossEvent.BossBarColor.PINK;
			case BLUE -> BossEvent.BossBarColor.BLUE;
			case RED -> BossEvent.BossBarColor.RED;
			case GREEN -> BossEvent.BossBarColor.GREEN;
			case YELLOW -> BossEvent.BossBarColor.YELLOW;
			case PURPLE -> BossEvent.BossBarColor.PURPLE;
			case WHITE -> BossEvent.BossBarColor.WHITE;
		};
	}

	/** @return the game's overlay of a boss bar */
	static @NotNull BossEvent.BossBarOverlay overlay(@NotNull BossBar.Overlay overlay) {
		return switch (overlay) {
			case PROGRESS -> BossEvent.BossBarOverlay.PROGRESS;
			case NOTCHED_6 -> BossEvent.BossBarOverlay.NOTCHED_6;
			case NOTCHED_10 -> BossEvent.BossBarOverlay.NOTCHED_10;
			case NOTCHED_12 -> BossEvent.BossBarOverlay.NOTCHED_12;
			case NOTCHED_20 -> BossEvent.BossBarOverlay.NOTCHED_20;
		};
	}

	/** @return the game's source of a sound; one Minecraft 1.21.1 lacks plays as the master volume sets it */
	static @NotNull SoundSource source(@NotNull Sound.Source source) {
		return switch (source) {
			case MASTER, UI -> SoundSource.MASTER;
			case MUSIC -> SoundSource.MUSIC;
			case RECORD -> SoundSource.RECORDS;
			case WEATHER -> SoundSource.WEATHER;
			case BLOCK -> SoundSource.BLOCKS;
			case HOSTILE -> SoundSource.HOSTILE;
			case NEUTRAL -> SoundSource.NEUTRAL;
			case PLAYER -> SoundSource.PLAYERS;
			case AMBIENT -> SoundSource.AMBIENT;
			case VOICE -> SoundSource.VOICE;
		};
	}
}
