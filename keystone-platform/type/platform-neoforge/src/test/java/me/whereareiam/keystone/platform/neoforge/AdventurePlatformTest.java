package me.whereareiam.keystone.platform.neoforge;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.platform.modcommon.impl.AdventureCommon;
import net.kyori.adventure.platform.modcommon.impl.GameEnums;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.minecraft.sounds.SoundSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The adventure-platform-neoforge of the line works with the Adventure the line brings, which may be newer than the one
 * it was built for: it knows every source a sound may name and every look of a boss bar,
 * and its flattener, which the console uses, words the game's texts.
 */
class AdventurePlatformTest {
	@Test
	void runsOnTheAdventureKeystoneBrings() {
		String jar = Sound.class.getProtectionDomain().getCodeSource().getLocation().toString();
		assertTrue(jar.contains("adventure-api-" + System.getProperty("keystone.adventure") + ".jar"), jar);
	}

	@ParameterizedTest
	@EnumSource(Sound.Source.class)
	void playsASoundOfEverySource(Sound.Source source) {
		assertNotNull(GameEnums.SOUND_SOURCE.toMinecraft(source));
	}

	@ParameterizedTest
	@EnumSource(SoundSource.class)
	void namesEverySourceOfTheGame(SoundSource source) {
		assertEquals(source.getName(), Sound.Source.NAMES.key(GameEnums.SOUND_SOURCE.asAdventure(source)));
	}

	@ParameterizedTest
	@EnumSource(BossBar.Color.class)
	void showsABossBarOfEveryColour(BossBar.Color colour) {
		assertNotNull(GameEnums.BOSS_BAR_COLOR.toMinecraft(colour));
	}

	@Test
	void wordsTheGamesTextsWithTheirArguments() {
		assertEquals("Stone", word(Component.translatable("block.minecraft.stone")));
		assertEquals("Alice was slain by Zombie", word(Component.translatable("death.attack.mob",
				Component.text("Alice"), Component.translatable("entity.minecraft.zombie"))));
	}

	@Test
	void wordsATextTheGameDoesNotKnowByItsFallback() {
		assertEquals("Alice flew", word(Component.translatable("keystone.unknown", "%s flew", Component.text("Alice"))));
		assertEquals("keystone.unknown", word(Component.translatable("keystone.unknown")));
	}

	private static String word(Component component) {
		StringBuilder text = new StringBuilder();
		AdventureCommon.FLATTENER.flatten(component, text::append);

		return text.toString();
	}
}
