package me.whereareiam.keystone.platform.neoforge.adventure;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.sound.Sound;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameKindsTest {
	@Test
	void everyBossBarColourAndOverlayIsTheGamesOfTheSameName() {
		for (BossBar.Color colour : BossBar.Color.values()) assertEquals(colour.name(), GameKinds.colour(colour).name());
		for (BossBar.Overlay overlay : BossBar.Overlay.values()) assertEquals(overlay.name(), GameKinds.overlay(overlay).name());
	}

	@Test
	void everySoundSourceIsTheGamesAndOneTheGameLacksIsTheMasterVolume() {
		assertEquals(SoundSource.RECORDS, GameKinds.source(Sound.Source.RECORD));
		assertEquals(SoundSource.BLOCKS, GameKinds.source(Sound.Source.BLOCK));
		assertEquals(SoundSource.PLAYERS, GameKinds.source(Sound.Source.PLAYER));
		assertEquals(SoundSource.MASTER, GameKinds.source(Sound.Source.UI));
		assertEquals(BossEvent.BossBarColor.PINK, GameKinds.colour(BossBar.Color.PINK));
	}
}
