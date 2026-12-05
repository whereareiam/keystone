package me.whereareiam.keystone.model;

import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A component a text shows as it is, such as what a player typed, already read with the tags they may use. Keystone
 * hands it to the Adventure of the platform it runs on, so the component keeps its styles, hover and clicks.
 *
 * @param component the component
 * @see Display#with(String, Component)
 */
public record AdventureValue(@NotNull Component component) implements Value.Rendered {
	/**
	 * Creates the value.
	 *
	 * @param component the component
	 */
	public AdventureValue {
		Objects.requireNonNull(component, "component");
	}

	/**
	 * Returns the text of the component and its children, without styles, for places that show no more than text,
	 * such as the console.
	 *
	 * @return the text
	 */
	@Override
	public @NotNull String plain() {
		StringBuilder text = new StringBuilder();
		append(component, text);

		return text.toString();
	}

	private static void append(Component component, StringBuilder text) {
		if (component instanceof TextComponent written) text.append(written.content());
		component.children().forEach(child -> append(child, text));
	}
}
