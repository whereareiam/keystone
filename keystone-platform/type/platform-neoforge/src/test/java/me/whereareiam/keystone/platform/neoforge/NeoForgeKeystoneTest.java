package me.whereareiam.keystone.platform.neoforge;

import com.mojang.authlib.GameProfile;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.integration.intercept.InterceptIntegration;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.modcommon.AdventureCommandSourceStack;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NeoForgeKeystoneTest {
	private final MinecraftServer server = mock(MinecraftServer.class);
	private final MinecraftServerAudiences audiences = mock(MinecraftServerAudiences.class);
	private final Logger logger = mock(Logger.class);
	private final NeoForgePlatform platform = new NeoForgePlatform(() -> server, running -> audiences, logger);

	@Test
	void aPlayerHasTheirIdTheirClientsLanguageAndTheirAudience() {
		UUID id = UUID.randomUUID();
		ServerPlayer player = mock(ServerPlayer.class);
		when(player.getUUID()).thenReturn(id);
		when(player.clientInformation()).thenReturn(GameFixtures.information("de_de"));
		CommandSourceStack source = GameFixtures.player(server, player, "Alice");
		AdventureCommandSourceStack audience = mock(AdventureCommandSourceStack.class);
		when(audiences.audience(source)).thenReturn(audience);

		Recipient recipient = platform.recipient(source);

		assertEquals("Alice", recipient.name());
		assertEquals(Optional.of(id), recipient.uniqueId());
		assertEquals(Optional.of(Locale.GERMANY), recipient.clientLanguage());
		assertSame(audience, recipient.audience());
		assertFalse(recipient.isConsole());
	}

	@Test
	void aLanguageThatIsNoLocaleIsNone() {
		ServerPlayer player = mock(ServerPlayer.class);
		when(player.clientInformation()).thenReturn(GameFixtures.information("??"));
		CommandSourceStack source = GameFixtures.player(server, player, "Alice");

		assertTrue(platform.recipient(source).clientLanguage().isEmpty());
	}

	@Test
	void theServerItselfIsTheConsole() {
		when(server.createCommandSourceStack()).thenReturn(GameFixtures.console(server, "Server"));

		Recipient console = platform.console();

		assertTrue(console.isConsole());
		assertEquals("Server", console.name());
		assertTrue(console.uniqueId().isEmpty());
		assertTrue(console.clientLanguage().isEmpty());
	}

	@Test
	void aSourceThatIsNoPlayerHasNoIdAndIsNoConsole() {
		Recipient recipient = platform.recipient(GameFixtures.nobody(server, "@"));

		assertFalse(recipient.isConsole());
		assertTrue(recipient.uniqueId().isEmpty());
		assertTrue(recipient.clientLanguage().isEmpty());
	}

	@Test
	void hasNoConsoleAndRunsNothingLaterWhileNoServerRuns() {
		NeoForgePlatform stopped = new NeoForgePlatform(() -> null, running -> audiences, logger);

		assertThrows(IllegalStateException.class, stopped::console);
		assertThrows(IllegalStateException.class, () -> stopped.later(Duration.ZERO, () -> {
		}));
	}

	@Test
	void logsToTheModsLogger() {
		platform.log("hello");

		verify(logger).info("hello");
	}

	@Test
	void runsALaterTaskOnTheServersThreadOnceItsDelayHasPassed() {
		Runnable task = () -> {
		};

		platform.later(Duration.ofMillis(200), task);

		verify(server, never()).execute(any());
		verify(server, timeout(2000)).execute(task);
	}

	@Test
	void neoForgeOffersIntercept() {
		NeoForgeKeystone.Builder<CommandSourceStack, Component> builder = NeoForgeKeystone.messenger(NeoForgeText.GAME, logger);

		assertEquals(List.of(InterceptIntegration.class), builder.integrations().stream().map(Object::getClass).toList());
	}

	@Test
	void aMessengerSpeaksTheTextTheModNames() {
		assertInstanceOf(GameText.class, NeoForgeKeystone.messenger(NeoForgeText.GAME, logger).text());
		assertSame(PlatformText.ADVENTURE, NeoForgeKeystone.messenger(NeoForgeText.ADVENTURE, logger, platform::recipient).text());
	}

	// The format's class is always there, in platform-common; Semantica's module for its Adventure comes with the line.
	// Looked up, not loaded: NeoForge 1.21.1's tests have a second Adventure in a layer of its own.
	@Test
	void theLineBringsTheSemanticaModuleOfItsFormat() {
		Class<?> format = NeoForgeFormat.create().getClass();
		String adventure = format.getSimpleName().replaceAll("\\D", "");

		assertNotNull(format.getClassLoader().getResource(
				"me/whereareiam/semantica/format/adventure/v" + adventure + "/AdventureRenderer.class"));
	}

	@Test
	void aPlayerLoggingInHasTheirIdTheirClientsLanguageAndNoAudience() {
		UUID id = UUID.randomUUID();

		Recipient recipient = NeoForgeKeystone.recipient(new GameProfile(id, "Alice"), GameFixtures.information("de_de"));

		assertEquals("Alice", recipient.name());
		assertEquals(Optional.of(id), recipient.uniqueId());
		assertEquals(Optional.of(Locale.GERMANY), recipient.clientLanguage());
		assertSame(Audience.empty(), recipient.audience());
		assertFalse(recipient.isConsole());
	}

	@Test
	void theConsoleWordsTextsAsTheServersAudiencesDo() {
		ComponentFlattener flattener = ComponentFlattener.textOnly();
		when(audiences.flattener()).thenReturn(flattener);

		assertSame(flattener, platform.flattener());
	}
}
