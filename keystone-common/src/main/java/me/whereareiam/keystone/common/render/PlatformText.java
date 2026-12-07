package me.whereareiam.keystone.common.render;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * The platform's own text type and the way between it and the components Keystone renders with. A messenger hands out
 * its worded texts and a markup what it read as the platform's text, and takes the platform's text back as a value a
 * display shows. Where the platform's text is Adventure's component, as on Paper, Bukkit, Velocity and BungeeCord,
 * nothing is converted: {@link #ADVENTURE}.
 *
 * @param <T> the platform's text type
 */
public interface PlatformText<T> {
	/** Adventure's component as the platform's text, unchanged both ways. */
	PlatformText<Component> ADVENTURE = new PlatformText<>() {
		@Override
		public @NotNull Component toPlatform(@NotNull Component component) {
			return component;
		}

		@Override
		public @NotNull Component toAdventure(@NotNull Component text) {
			return text;
		}
	};

	/**
	 * Returns the platform's text of a rendered component, as it is: a text worded in a reader's language is not
	 * translated again.
	 *
	 * @param component the rendered component
	 * @return the platform's text
	 */
	@NotNull T toPlatform(@NotNull Component component);

	/**
	 * Returns the component of a platform's text, keeping its styles, hover and clicks.
	 *
	 * @param text the platform's text
	 * @return the component
	 */
	@NotNull Component toAdventure(@NotNull T text);
}
