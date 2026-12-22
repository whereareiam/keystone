package me.whereareiam.keystone.platform.neoforge;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.common.render.PlatformText;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;

/**
 * The text a mod works in. NeoForge has two: the game's own, and Adventure's, which mods bring. A mod names its text
 * where it starts a messenger or a markup.
 *
 * @param <T> the type of the text
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class NeoForgeText<T> {
	/**
	 * The game's text: for a mod that hands its texts to the game, or to another mod's screen, as they are.
	 */
	public static final NeoForgeText<net.minecraft.network.chat.Component> GAME =
			new NeoForgeText<>(new GameText(ServerLifecycleHooks::getCurrentServer, MinecraftServerAudiences::of));

	/**
	 * Adventure's text: for a mod written over several platforms, whose texts are Adventure's on each of them.
	 */
	public static final NeoForgeText<net.kyori.adventure.text.Component> ADVENTURE = new NeoForgeText<>(PlatformText.ADVENTURE);

	private final PlatformText<T> conversion;

	@NotNull PlatformText<T> conversion() {
		return conversion;
	}
}
