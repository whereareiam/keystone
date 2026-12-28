package me.whereareiam.keystone.common.render;

import me.whereareiam.keystone.Placeholders;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.MessengerOptions;
import me.whereareiam.keystone.common.fixture.TestFormat;
import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.common.fixture.TestSemantica;
import me.whereareiam.semantica.Authority;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.format.adventure.Palette;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.message.ResolvedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextRendererTest {
	private final Recipient german = TestRecipient.player("Alice", Locale.GERMAN);
	private final Recipient english = TestRecipient.player("Bob", Locale.ENGLISH);
	private final CountingFormat format = new CountingFormat();

	@Test
	void rendersInTheRecipientsLanguage() {
		List<Component> rendered = render(renderer().start(Map.of("player", Value.text("all")), null), Content.of("{@greeting}"), List.of(german, english));

		assertEquals(List.of("Hallo, all!", "Hello, all!"), rendered.stream().map(TextRendererTest::plain).toList());
	}

	@Test
	void aNetworksTextWinsAndThePluginsOwnIsTheFallback() {
		Authority network = (message, locale) -> message.getKey().equals("greeting") && locale.equals(Locale.GERMAN)
				? Value.text("Willkommen im Netzwerk") : null;
		TextRenderer renderer = new TextRenderer(MessengerOptions.builder()
				.semantica(TestSemantica.create(network))
				.format(format)
				.policy(TagPolicy.defaults())
				.fallback(Locale.ENGLISH)
				.build());

		List<Component> rendered = render(renderer.start(Map.of("player", Value.text("all")), null), Content.of("[{@greeting}]"), List.of(german, english));

		assertEquals(List.of("[Willkommen im Netzwerk]", "[Hello, all!]"), rendered.stream().map(TextRendererTest::plain).toList());
	}

	@Test
	void fallsBackAlongTheChain() {
		assertEquals("Wait 3 seconds.", plain(renderer().render(Content.of("{@cooldown}"), Map.of("time", Value.number(3)), null, german)));
	}

	@Test
	void readsTheMarkupOfLiteralPartsOnly() {
		Component rendered = renderer().render(Content.of("{@greeting}"), Map.of("player", Value.text("<red>Eve")), null, english);

		assertEquals("Hello, <red>Eve!", plain(rendered));
		assertEquals(NamedTextColor.GOLD, rendered.color());
	}

	@Test
	void textPlaceholdersFillLiteralPartsInOrder() {
		Placeholders.Text server = (recipient, text) -> text.replace("%server%", "Lobby of " + recipient.name());
		Placeholders.Text upper = (recipient, text) -> text.replace("Lobby", "LOBBY");

		Component rendered = renderer(server, upper).render(Content.of("%server% {player}"), Map.of("player", Value.text("%server%")), null, english);

		assertEquals("LOBBY of Bob %server%", plain(rendered));
	}

	@Test
	void textPlaceholdersFillTheLiteralsOfALinkedValuesContent() {
		Placeholders.Text server = (recipient, text) -> text.replace("%server%", "Lobby");
		Value lobby = Value.linked(Value.nested(Message.of("lobby")), Value.Link.runCommand("/lobby"));

		Component rendered = renderer(server).render(Content.of("{lobby}"), Map.of("lobby", lobby), null, english);

		assertEquals("Back to Lobby", plain(rendered));
		assertEquals(List.of(ClickEvent.runCommand("/lobby")), clicks(rendered));
	}

	@Test
	void aComponentKeepsItsStyleAndClickInsideNestedMessages() {
		Component eve = Component.text("Eve", NamedTextColor.RED).clickEvent(ClickEvent.runCommand("/profile Eve"));
		Message greeting = Message.of("greeting").with("player", new AdventureValue(eve));
		Message outer = Message.of("greeting").with("player", greeting);

		Component once = renderer().render(Content.of("{text}"), Map.of("text", Value.nested(greeting)), null, english);
		Component twice = renderer().render(Content.of("{text}"), Map.of("text", Value.nested(outer)), null, english);

		assertEquals("Hello, Eve!", plain(once));
		assertTrue(once.contains(eve, Component.EQUALS));
		assertEquals("Hello, Hello, Eve!!", plain(twice));
		assertTrue(twice.contains(eve, Component.EQUALS));
	}

	@Test
	void tagPlaceholdersAreTagsOfLiteralParts() {
		Placeholders.Tags online = () -> Placeholder.unparsed("online", "12");

		Component rendered = renderer(online).render(Content.of("<online> online, {player}"), Map.of("player", Value.text("<online>")), null, english);

		assertEquals("12 online, <online>", plain(rendered));
	}

	@Test
	void recipientsWithTheSameResultShareOneRendering() {
		Recipient carol = TestRecipient.player("Carol", Locale.ENGLISH);

		List<Component> rendered = render(renderer().start(Map.of("player", Value.text("all")), null), Content.of("{@greeting}"), List.of(english, german, carol));

		assertEquals(2, format.renders);
		assertSame(rendered.get(0), rendered.get(2));
	}

	@Test
	void placeholdersThatFillInDifferentlyRenderApart() {
		Placeholders.Text name = (recipient, text) -> text.replace("%name%", recipient.name());
		Placeholders.Text online = (recipient, text) -> text.replace("%online%", "12");
		Recipient carol = TestRecipient.player("Carol", Locale.ENGLISH);

		List<Component> named = render(renderer(name, online).start(Map.of(), null), Content.of("Hi %name%"), List.of(english, carol));
		List<Component> shared = render(renderer(name, online).start(Map.of(), null), Content.of("%online% online"), List.of(english, carol));

		assertEquals(List.of("Hi Bob", "Hi Carol"), named.stream().map(TextRendererTest::plain).toList());
		assertSame(shared.get(0), shared.get(1));
		assertEquals(3, format.renders);
	}

	@Test
	void aTextAboutAPlayerIsFilledWithThatPlayersPlaceholdersForEveryReader() {
		Placeholders.Text name = (about, text) -> text.replace("%name%", about.name());
		Recipient alice = TestRecipient.player("Alice", Locale.GERMAN);
		Recipient carol = TestRecipient.player("Carol", Locale.ENGLISH);

		List<Component> rendered = render(renderer(name).start(Map.of("player", Value.text("all")), alice), Content.of("%name%: {@greeting}"), List.of(english, german, carol));

		assertEquals(List.of("Alice: Hello, all!", "Alice: Hallo, all!", "Alice: Hello, all!"), rendered.stream().map(TextRendererTest::plain).toList());
		assertSame(rendered.get(0), rendered.get(2));
		assertEquals(2, format.renders);
	}

	private static List<Component> render(TextRenderer.Rendering rendering, Content content, List<Recipient> recipients) {
		return recipients.stream().map(recipient -> rendering.render(content, recipient)).toList();
	}

	private TextRenderer renderer(Placeholders... placeholders) {
		MessengerOptions.MessengerOptionsBuilder options = MessengerOptions.builder()
				.semantica(TestSemantica.create())
				.format(format)
				.policy(TagPolicy.defaults())
				.fallback(Locale.ENGLISH);
		for (Placeholders source : placeholders) options.placeholder(source);

		return new TextRenderer(options.build());
	}

	private static List<ClickEvent> clicks(Component component) {
		List<ClickEvent> clicks = new ArrayList<>();
		if (component.clickEvent() != null) clicks.add(component.clickEvent());
		component.children().forEach(child -> clicks.addAll(clicks(child)));

		return clicks;
	}

	private static String plain(Component component) {
		return PlainTextComponentSerializer.plainText().serialize(component);
	}

	private static final class CountingFormat extends TestFormat {
		private int renders;

		@Override
		public @NotNull Component render(
				@NotNull TagPolicy policy,
				@NotNull Palette palette,
				@NotNull ResolvedMessage message,
				@NotNull UnaryOperator<String> text,
				@NotNull List<TagResolver> tags
		) {
			renders++;
			return super.render(policy, palette, message, text, new ArrayList<>(tags));
		}
	}
}
