package me.whereareiam.keystone.platform.neoforge.adventure;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.text.serializer.json.JSONOptions;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.ComponentSerialization;
import org.jetbrains.annotations.NotNull;

/**
 * Turns Adventure components into the game's and back, through the JSON both read. Adventure writes the JSON of
 * Minecraft 1.21.1, and the game's own codec reads it.
 * <pre>{@code
 * net.minecraft.network.chat.Component shown = GameComponents.toGame(component, server.registryAccess());
 * }</pre>
 * Translatable components are converted as they are: render them first, such as with Adventure's
 * {@code GlobalTranslator}, to show a player their translation.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GameComponents {
	/**
	 * Minecraft 1.21.1's data version: Adventure leaves out what later versions added to the JSON, such as shadow colours
	 * and the newer forms of click and hover events.
	 */
	private static final int DATA_VERSION = 3955;
	private static final GsonComponentSerializer JSON = GsonComponentSerializer.builder()
			.options(JSONOptions.byDataVersion().at(DATA_VERSION))
			.build();

	/**
	 * Converts an Adventure component into the game's.
	 *
	 * @param component  the Adventure component
	 * @param registries the server's registries, which the game's codec needs for items and entities in hover events
	 * @return the game's component
	 * @throws IllegalArgumentException when the game cannot read the component
	 */
	public static net.minecraft.network.chat.@NotNull Component toGame(@NotNull Component component, @NotNull HolderLookup.Provider registries) {
		JsonElement json = JSON.serializeToTree(component);

		return ComponentSerialization.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json)
				.getOrThrow(problem -> new IllegalArgumentException("The game cannot read the component " + json + ": " + problem));
	}

	/**
	 * Converts the game's component into an Adventure one, such as a player's chat message.
	 *
	 * @param component  the game's component
	 * @param registries the server's registries
	 * @return the Adventure component
	 * @throws IllegalArgumentException when the game cannot write the component
	 */
	public static @NotNull Component fromGame(net.minecraft.network.chat.@NotNull Component component, @NotNull HolderLookup.Provider registries) {
		JsonElement json = ComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), component)
				.getOrThrow(problem -> new IllegalArgumentException("The game cannot write the component: " + problem));

		return JSON.deserializeFromTree(json);
	}
}
