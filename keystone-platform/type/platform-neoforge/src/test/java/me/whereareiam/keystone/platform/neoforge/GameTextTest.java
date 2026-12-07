package me.whereareiam.keystone.platform.neoforge;

import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameTextTest {
	private final MinecraftServer server = mock(MinecraftServer.class);
	private final MinecraftServerAudiences audiences = mock(MinecraftServerAudiences.class);
	@SuppressWarnings("unchecked")
	private final ComponentSerializer<Component, Component, net.minecraft.network.chat.Component> serializer = mock(ComponentSerializer.class);
	private final GameText text = new GameText(() -> server, running -> running == server ? audiences : null);

	@Test
	void aWordedTextBecomesTheGamesComponentAsItIsWithoutBeingTranslatedAgain() {
		Component worded = Component.text("Langsamer Bereich");
		net.minecraft.network.chat.Component game = net.minecraft.network.chat.Component.literal("Langsamer Bereich");
		when(audiences.nonWrappingSerializer()).thenReturn(serializer);
		when(serializer.serialize(worded)).thenReturn(game);

		assertSame(game, text.toPlatform(worded));
		verify(audiences, never()).asNative(any());
	}

	@Test
	void theGamesComponentBecomesTheComponentADisplayShows() {
		net.minecraft.network.chat.Component typed = net.minecraft.network.chat.Component.literal("hi");
		Component component = Component.text("hi");
		when(audiences.nonWrappingSerializer()).thenReturn(serializer);
		when(serializer.deserialize(typed)).thenReturn(component);

		assertSame(component, text.toAdventure(typed));
	}

	@Test
	void convertsNothingWhileNoServerRuns() {
		GameText stopped = new GameText(() -> null, running -> audiences);

		assertThrows(IllegalStateException.class, () -> stopped.toPlatform(Component.text("hi")));
	}
}
