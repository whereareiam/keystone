package me.whereareiam.keystone.platform.velocity;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.TranslationStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.text.MessageFormat;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VelocityTranslationsTest {
	private final TranslationStore.StringBased<MessageFormat> texts = TranslationStore.messageFormat(Key.key("keystone", "test"));

	@BeforeEach
	void register() {
		texts.register("keystone.moved", Locale.getDefault(), new MessageFormat("{0} moved to {1}"));
		texts.register("keystone.lobby", Locale.getDefault(), new MessageFormat("the lobby"));
		GlobalTranslator.translator().addSource(texts);
	}

	@AfterEach
	void unregister() {
		GlobalTranslator.translator().removeSource(texts);
	}

	@Test
	void wordsARegisteredTextWithItsArguments() {
		assertEquals("Alice moved to the lobby", word(Component.translatable("keystone.moved", "%s left",
				Component.text("Alice"), Component.translatable("keystone.lobby"))));
	}

	@Test
	void wordsAnUnknownTextByItsFallbackWithItsArguments() {
		assertEquals("Bob hit Alice", word(Component.translatable("keystone.unknown", "%2$s hit %1$s",
				Component.text("Alice"), Component.text("Bob"))));
		assertEquals("50% of Stone", word(Component.translatable("keystone.unknown", "%s%% of %s%s",
				Component.text("50"), Component.translatable("block.minecraft.stone", "Stone"))));
	}

	@Test
	void anUnknownTextWithoutAFallbackStaysItsKey() {
		assertEquals("block.minecraft.stone", word(Component.translatable("block.minecraft.stone")));
	}

	private static String word(Component component) {
		StringBuilder text = new StringBuilder();
		VelocityTranslations.FLATTENER.flatten(component, text::append);

		return text.toString();
	}
}
