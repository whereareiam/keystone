package me.whereareiam.keystone.common.render;

import me.whereareiam.keystone.Placeholders;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.MessengerOptions;
import me.whereareiam.keystone.model.AdventureValue;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.message.ResolvedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Renders a text for recipients: Semantica resolves it along each recipient's languages, the text placeholders of
 * that recipient fill its literal parts, and the platform's Adventure format reads it with the plugin's tag policy.
 * <p>
 * A text is resolved once per language chain and rendered once per distinct filled result, so recipients who share
 * their languages and whose placeholders fill in alike share one component. The result is the same as rendering
 * for each recipient alone: recipients share a component only when everything the format reads is equal.
 */
public final class TextRenderer {
	private final Semantica semantica;
	private final AdventureFormat format;
	private final TagPolicy policy;
	private final LanguageChain languages;
	private final List<Placeholders.Text> texts = new ArrayList<>();
	private final List<Placeholders.Tags> tags = new ArrayList<>();

	/**
	 * Creates the renderer.
	 *
	 * @param options the messenger's options
	 */
	public TextRenderer(@NotNull MessengerOptions options) {
		this.semantica = options.getSemantica();
		this.format = options.getFormat();
		this.policy = options.getPolicy();
		this.languages = new LanguageChain(options.getResolvers(), options.isClientLanguage(), options.getFallback());

		for (Placeholders placeholders : options.getPlaceholders()) {
			switch (placeholders) {
				case Placeholders.Text text -> texts.add(text);
				case Placeholders.Tags tag -> tags.add(tag);
			}
		}
	}

	/**
	 * Renders a text for each recipient.
	 *
	 * @param content    the text, which may reference translated messages
	 * @param values     the values its arguments and references see
	 * @param about      the player whose placeholders fill the text, or {@code null} for each recipient's own
	 * @param recipients the recipients
	 * @return the component of each recipient, in the recipients' order
	 */
	public @NotNull List<Component> render(
			@NotNull Content content,
			@NotNull Map<String, ? extends Value> values,
			@Nullable Recipient about,
			@NotNull List<Recipient> recipients
	) {
		Map<String, Value> exchanged = exchange(values);
		List<TagResolver> resolvers = tags.stream().map(Placeholders.Tags::resolver).toList();
		Map<List<Locale>, ResolvedMessage> resolved = new HashMap<>();
		Map<ResolvedMessage, Component> rendered = new HashMap<>();

		List<Component> components = new ArrayList<>(recipients.size());
		for (Recipient recipient : recipients) {
			ResolvedMessage message = resolved.computeIfAbsent(languages.resolve(recipient), chain -> semantica.resolve(content, exchanged, chain));
			ResolvedMessage filled = fill(message, about != null ? about : recipient);
			components.add(rendered.computeIfAbsent(filled, shown -> format.render(policy, shown, UnaryOperator.identity(), resolvers)));
		}

		return components;
	}

	/**
	 * Renders a text for one recipient.
	 *
	 * @param content   the text, which may reference translated messages
	 * @param values    the values its arguments and references see
	 * @param about     the player whose placeholders fill the text, or {@code null} for the recipient's own
	 * @param recipient the recipient
	 * @return the component
	 */
	public @NotNull Component render(
			@NotNull Content content,
			@NotNull Map<String, ? extends Value> values,
			@Nullable Recipient about,
			@NotNull Recipient recipient
	) {
		return render(content, values, about, List.of(recipient)).getFirst();
	}

	// A component a display carries becomes the value the platform's Adventure renders.
	private Map<String, Value> exchange(Map<String, ? extends Value> values) {
		Map<String, Value> exchanged = new LinkedHashMap<>();
		values.forEach((name, value) -> exchanged.put(name, exchange(value)));

		return exchanged;
	}

	private Value exchange(Value value) {
		return switch (value) {
			case AdventureValue component -> format.component(component.component());
			case Value.Joined joined -> Value.joined(joined.values().stream().map(this::exchange).toList());
			case Value.Linked linked -> Value.linked(exchange(linked.content()), linked.link());
			default -> value;
		};
	}

	private ResolvedMessage fill(ResolvedMessage message, Recipient about) {
		if (texts.isEmpty()) return message;

		return new ResolvedMessage(message.getKey(), message.getLocale(), fill(message.getParts(), about), message.isFound());
	}

	// Literal parts, also those of a linked value's content; never values.
	private List<ResolvedMessage.Part> fill(List<ResolvedMessage.Part> parts, Recipient about) {
		List<ResolvedMessage.Part> filled = new ArrayList<>(parts.size());
		for (ResolvedMessage.Part part : parts) {
			filled.add(switch (part) {
				case ResolvedMessage.Literal literal -> new ResolvedMessage.Literal(fill(literal.text(), about));
				case ResolvedMessage.Linked linked -> new ResolvedMessage.Linked(fill(linked.parts(), about), linked.link());
				case ResolvedMessage.Filled value -> value;
			});
		}

		return filled;
	}

	private String fill(String literal, Recipient about) {
		String text = literal;
		for (Placeholders.Text placeholders : texts) text = placeholders.fill(about, text);

		return text;
	}
}
