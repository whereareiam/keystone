package me.whereareiam.keystone.platform.velocity;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.translation.GlobalTranslator;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Words translatable components on Velocity, which offers plugins no flattener of its own. The proxy knows the texts
 * registered with Adventure's {@code GlobalTranslator}, its own and those of plugins, but none of the game's: a key it
 * does not know becomes the component's fallback, whose {@code %s} and {@code %1$s} are its arguments as in the game.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class VelocityTranslations {
	static final ComponentFlattener FLATTENER = ComponentFlattener.builder()
			.complexMapper(TranslatableComponent.class, VelocityTranslations::word)
			.unknownMapper(VelocityTranslations::text)
			.build();

	private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(?:(\\d+)\\$)?s|%)");

	// Every other component reads as Adventure's basic flattener has it. That one can't be extended here: its toBuilder()
	// returns another type in Adventure 5 than in the 4 of an older Velocity.
	private static String text(Component component) {
		StringBuilder text = new StringBuilder();
		ComponentFlattener.basic().flatten(component.children(List.of()), text::append);

		return text.toString();
	}

	private static void word(TranslatableComponent component, Consumer<Component> words) {
		Locale language = Locale.getDefault();
		if (GlobalTranslator.translator().canTranslate(component.key(), language)) {
			words.accept(GlobalTranslator.render(component, language));
			return;
		}

		fill(Objects.requireNonNullElse(component.fallback(), component.key()), component.arguments(), words);
	}

	private static void fill(String text, List<TranslationArgument> arguments, Consumer<Component> words) {
		Matcher placeholder = PLACEHOLDER.matcher(text);
		int end = 0;
		int next = 0;
		while (placeholder.find()) {
			words.accept(Component.text(text.substring(end, placeholder.start())));
			end = placeholder.end();
			if (placeholder.group().equals("%%")) {
				words.accept(Component.text("%"));
				continue;
			}

			int index = placeholder.group(1) == null ? next++ : Integer.parseInt(placeholder.group(1)) - 1;
			if (index >= 0 && index < arguments.size()) words.accept(arguments.get(index).asComponent());
		}

		words.accept(Component.text(text.substring(end)));
	}
}
