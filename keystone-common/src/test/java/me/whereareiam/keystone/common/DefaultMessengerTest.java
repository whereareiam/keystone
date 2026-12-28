package me.whereareiam.keystone.common;

import me.whereareiam.keystone.Condition;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Placeholders;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.fixture.RecordingAudience;
import me.whereareiam.keystone.common.fixture.TestMessenger;
import me.whereareiam.keystone.common.fixture.TestPlatform;
import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.model.Banner;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.ActionBar;
import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultMessengerTest {
	@TempDir
	Path folder;

	private final TestPlatform platform = new TestPlatform();
	private final TestRecipient alice = TestRecipient.player("Alice", Locale.GERMAN);
	private final TestRecipient bob = TestRecipient.player("Bob", Locale.ENGLISH);

	@Test
	void aMessageFollowsItsDisplayFile() throws IOException {
		Path file = folder.resolve("display.yml");
		Files.writeString(file, "cooldown:\n  chat: false\n  actionbar: true\n");
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);
		messenger.displays().add("plugin", file);

		messenger.send(alice, Message.of("cooldown").with("time", 3));
		messenger.send(alice, Message.of("greeting").with("player", "Alice"));

		assertEquals(List.of("actionbar: Wait 3 seconds.", "chat: Hallo, Alice!"), alice.audience().shown());
	}

	@Test
	void aKindPutsItsFrameAroundTheTextInEachLanguage() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);
		Message refusal = Message.of("greeting").with("player", "all").as(MessageKind.REFUSAL, "plugin.topic.guild");

		messenger.send(List.of(alice, bob, platform.console()), refusal);
		messenger.send(bob, messenger.display(refusal).with("player", "you"));

		assertEquals(List.of("chat: Gilde | Hallo, all!"), alice.audience().shown());
		assertEquals(List.of("chat: Guild | Hello, all!", "chat: Guild | Hello, you!"), bob.audience().shown());
		assertTrue(platform.log().getFirst().contains("Guild"), platform.log()::toString);
		assertEquals("Guild | Hello, all!", PlainTextComponentSerializer.plainText().serialize(messenger.word(bob, refusal)));
	}

	@Test
	void aHintAndAHeadingHaveTheirPlaceAndNoFrame() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);

		messenger.send(bob, Message.of("prefix").as(MessageKind.HINT));
		messenger.send(alice, Message.of("prefix").as(MessageKind.HEADING));

		assertEquals(List.of("actionbar: [S]"), bob.audience().shown());
		assertEquals(1, alice.audience().shown().size());
		assertTrue(alice.audience().shown().getFirst().startsWith("title: [S]"), alice.audience().shown()::toString);
	}

	@Test
	void aSheetStandsBetweenEmptyLines() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);

		messenger.send(bob, Message.of("greeting").with("player", "all").as(MessageKind.SHEET));

		assertEquals(List.of("chat:  \nHello, all!\n "), bob.audience().shown());
	}

	@Test
	void theFrameStaysOutOfTheActionBarOfADisplayFile() throws IOException {
		Path file = folder.resolve("display.yml");
		Files.writeString(file, "cooldown:\n  actionbar: true\n");
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);
		messenger.displays().add("plugin", file);

		messenger.send(bob, Message.of("cooldown").with("time", 3).as(MessageKind.REFUSAL, "plugin.topic.guild"));

		assertEquals(List.of("actionbar: Wait 3 seconds.", "chat: Guild | Wait 3 seconds."), bob.audience().shown().stream().sorted().toList());
	}

	@Test
	void showsNothingForAnEmptyText() throws IOException {
		Path file = folder.resolve("display.yml");
		Files.writeString(file, "greeting:\n  chat: ''\n  actionbar: ''\n  title: ''\n  bossbar: ''\n");
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);
		messenger.displays().add("plugin", file);

		messenger.send(List.of(alice, platform.console()), Message.of("greeting").with("player", "Alice"));

		assertEquals(List.of(), alice.audience().shown());
		assertEquals(List.of(), platform.log());
	}

	@Test
	void theConsoleReadsTheWordsThePlatformHasForAText() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);

		messenger.send(platform.console(), Display.chat(Content.of("Broke {block}")).with("block", messenger.value(Component.translatable("block.stone"))));

		assertEquals(List.of("Broke Stone"), platform.log());
	}

	@Test
	void sendsToSeveralSendersEachInTheirLanguage() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);

		messenger.send(List.of(alice, bob, platform.console()), Message.of("greeting").with("player", "all"));
		messenger.send(List.of(alice, bob), Display.chat(Content.of("{@prefix} {n}")).with("n", 1));

		assertEquals(List.of("chat: Hallo, all!", "chat: [S] 1"), alice.audience().shown());
		assertEquals(List.of("chat: Hello, all!", "chat: [S] 1"), bob.audience().shown());
		assertTrue(platform.log().getFirst().contains("Hello, all!"));
	}

	@Test
	void takesThePluginsOwnSenderType() {
		Messenger<Player, Component> messenger = new DefaultMessenger<>(platform, PlatformText.ADVENTURE, Player::recipient, TestMessenger.options());
		Player player = new Player("Carol", new RecordingAudience());

		messenger.send(player, Message.of("greeting").with("player", "Carol"));

		assertEquals(List.of("chat: Hello, Carol!"), player.audience().shown());
	}

	@Test
	void handsOutTheRecipientOfASender() {
		Messenger<Player, Component> messenger = new DefaultMessenger<>(platform, PlatformText.ADVENTURE, Player::recipient, TestMessenger.options());
		Player player = new Player("Carol", new RecordingAudience());

		Recipient recipient = messenger.recipient(player);

		assertEquals("Carol", recipient.name());
		assertSame(player.audience(), recipient.audience());
	}

	@Test
	void wordsAMessageForARecipientWithoutShowingIt() throws IOException {
		Path file = folder.resolve("display.yml");
		Files.writeString(file, "greeting:\n  chat: false\n  actionbar: true\n");
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform, recipient -> true);
		messenger.displays().add("plugin", file);

		Component worded = messenger.word(alice, Message.of("greeting").with("player", "Alice"));

		assertEquals("Hallo, Alice!", PlainTextComponentSerializer.plainText().serialize(worded));
		assertEquals(List.of(), alice.audience().shown());
		messenger.release(alice);
		assertEquals(List.of(), alice.audience().shown());
	}

	@Test
	void wordsTheChatOfADisplayAboutAPlayerWithoutShowingIt() {
		Placeholders.Text name = (about, text) -> text.replace("%name%", about.name());
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform, name);

		Display format = Display.of(Chat.of(Content.of("%name% » {message}")), ActionBar.of(Content.of("ignored")))
				.about(alice)
				.with("message", "hi");

		assertEquals("Alice » hi", PlainTextComponentSerializer.plainText().serialize(messenger.word(bob, format)));
		assertEquals("", PlainTextComponentSerializer.plainText().serialize(messenger.word(bob, Display.none())));
		assertEquals(List.of(), bob.audience().shown());
	}

	@Test
	void aComponentValueIsShownAsItIs() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);
		Component typed = Component.text("<red>hi", NamedTextColor.GREEN).clickEvent(ClickEvent.suggestCommand("/msg Alice"));

		Component worded = messenger.word(bob, Display.chat(Content.of("<gray>Alice: {message}")).with("message", messenger.value(typed)));

		assertEquals("Alice: <red>hi", PlainTextComponentSerializer.plainText().serialize(worded));
		assertEquals(typed, worded.children().getFirst());
	}

	@Test
	void wordsInAndTakesThePlatformsOwnText() {
		PlatformText<String> plain = new PlatformText<>() {
			@Override
			public @NotNull String toPlatform(@NotNull Component component) {
				return PlainTextComponentSerializer.plainText().serialize(component);
			}

			@Override
			public @NotNull Component toAdventure(@NotNull String text) {
				return Component.text(text);
			}
		};
		Messenger<TestRecipient, String> messenger = new DefaultMessenger<>(platform, plain, Function.identity(), TestMessenger.options());

		String greeting = messenger.word(alice, Message.of("greeting").with("player", "Alice"));
		String chat = messenger.word(alice, Display.chat(Content.of("Bob: {message}")).with("message", messenger.value("<b>hi")));

		assertEquals("Hallo, Alice!", greeting);
		assertEquals("Bob: <b>hi", chat);
	}

	@Test
	void sendsAMessageAboutAPlayerAsItsDisplayFileShowsIt() throws IOException {
		Path file = folder.resolve("display.yml");
		Files.writeString(file, "greeting:\n  chat: false\n  actionbar: \"%name%: {@greeting}\"\n");
		Placeholders.Text name = (about, text) -> text.replace("%name%", about.name());
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform, name);
		messenger.displays().add("plugin", file);

		messenger.send(bob, messenger.display(Message.of("greeting").with("player", "Bob")).about(alice));

		assertEquals(List.of("actionbar: Alice: Hello, Bob!"), bob.audience().shown());
	}

	@Test
	void aPartIsShownOnlyToTheRecipientsItsConditionHoldsFor() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);
		Condition onlyAlice = recipient -> recipient.name().equals("Alice");

		messenger.send(List.of(alice, bob), Display.of(Chat.of(Content.of("all")), ActionBar.of(Content.of("vip")).when(onlyAlice)));

		assertEquals(List.of("chat: all", "actionbar: vip"), alice.audience().shown());
		assertEquals(List.of("chat: all"), bob.audience().shown());
	}

	@Test
	void aBossBarWhoseProgressMovesStepsTowardsWhereItEnds() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);

		messenger.send(alice, Display.of(BossBar.builder().text(Content.of("drain")).progress(1F).progressTo(0F).duration(Duration.ofSeconds(1)).build()));

		net.kyori.adventure.bossbar.BossBar shown = alice.audience().bossBars().getFirst();
		platform.later().stream().filter(task -> task.getKey().compareTo(Duration.ofSeconds(1)) < 0).forEach(task -> task.getValue().run());
		// The steps before it hides, every 250 ms of the second.
		assertEquals(0.25F, shown.progress(), 0.01F);
	}

	@Test
	void holdsUntilReleaseInTheLanguageOfThen() {
		AtomicBoolean loggedIn = new AtomicBoolean();
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform, recipient -> !loggedIn.get());

		messenger.send(alice, Message.of("greeting").with("player", "one"));
		messenger.send(alice, Message.of("greeting").with("player", "two"));
		messenger.send(platform.console(), Message.of("prefix"));

		assertTrue(alice.audience().shown().isEmpty());
		assertEquals(List.of("[S]"), platform.log());

		loggedIn.set(true);
		messenger.release(alice);
		assertEquals(List.of("chat: Hallo, one!", "chat: Hallo, two!"), alice.audience().shown());
	}

	@Test
	void discardDropsWhatWasHeld() {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform, recipient -> true);

		messenger.send(alice, Message.of("prefix"));
		messenger.discard(alice);
		messenger.release(alice);

		assertTrue(alice.audience().shown().isEmpty());
	}

	@Test
	void printsABanner() {
		TestMessenger.create(platform).print(Banner.of(Content.of("v{version}")).with("version", "2.0.0"));

		assertEquals(List.of("", "v2.0.0", ""), platform.log());
	}

	private record Player(String name, RecordingAudience audience) {
		private Recipient recipient() {
			Player player = this;
			return new Recipient() {
				@Override
				public @NotNull String name() {
					return player.name;
				}

				@Override
				public @NotNull Optional<UUID> uniqueId() {
					return Optional.empty();
				}

				@Override
				public @NotNull Optional<Locale> clientLanguage() {
					return Optional.empty();
				}

				@Override
				public @NotNull Audience audience() {
					return player.audience;
				}
			};
		}
	}
}
