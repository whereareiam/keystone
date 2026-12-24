package me.whereareiam.keystone.common.delivery;

import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.common.DefaultMessenger;
import me.whereareiam.keystone.common.fixture.Dialog;
import me.whereareiam.keystone.common.fixture.DialogKind;
import me.whereareiam.keystone.common.fixture.TestMessenger;
import me.whereareiam.keystone.common.fixture.TestPlatform;
import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.ActionBar;
import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddedPartTest {
	@TempDir
	Path folder;

	private final TestPlatform platform = new TestPlatform();
	private final TestRecipient alice = TestRecipient.player("Alice", Locale.GERMAN);
	private final TestRecipient bob = TestRecipient.player("Bob", Locale.ENGLISH);
	private final AtomicBoolean held = new AtomicBoolean();
	private final DialogKind dialogs = new DialogKind();
	private final DefaultMessenger<TestRecipient, Component> messenger = TestMessenger.create(platform, recipient -> held.get());

	@BeforeEach
	void addDialogs() {
		messenger.parts().add("dialogs", dialogs);
	}

	@Test
	void aDisplayFileShowsAMessageAsAnAddedPart() throws IOException {
		Path file = folder.resolve("display.yml");
		Files.writeString(file, "greeting:\n  chat: false\n  dialog: login\n");
		messenger.displays().add("dialogs", file);

		messenger.send(List.of(alice, platform.console()), Message.of("greeting").with("player", "Alice"));

		assertEquals(List.of("dialog: login Hallo, Alice!"), alice.audience().shown());
		assertTrue(platform.log().getFirst().contains("Hello, Alice!"));
	}

	@Test
	void aKindAddsValuesTheTextAndItsReferencesSee() {
		messenger.send(alice, Display.of(dialog("{layout}, {player}: {@greeting player=layout}")).with("player", "Alice").with("layout", "chat"));

		assertEquals(List.of("dialog: login login, Alice: Hallo, login!"), alice.audience().shown());
	}

	@Test
	void closingTakesDownWhatStays() {
		Showing showing = messenger.send(alice, Display.of(chat("hi"), dialog("hi"), BossBar.of(Content.of("bar"))));

		showing.close();
		showing.close();

		assertEquals(List.of("chat: hi", "dialog: login hi", "bossbar: bar WHITE 1.0", "close dialog: login hi", "hide bossbar: bar"), alice.audience().shown());
	}

	@Test
	void anUnsupportedPartIsReplacedForThatRecipientAlone() {
		dialogs.old().add("Bob");

		messenger.send(List.of(alice, bob), Display.of(dialog("{@greeting}")).with("player", "all"));

		assertEquals(List.of("dialog: login Hallo, all!"), alice.audience().shown());
		assertEquals(List.of("chat: Hello, all!"), bob.audience().shown());
	}

	@Test
	void aReplacementTheDisplayShowsAnywayIsLeftOut() {
		dialogs.old().add("Bob");

		messenger.send(bob, Display.of(chat("hi"), dialog("hi")));

		assertEquals(List.of("chat: hi"), bob.audience().shown());
	}

	@Test
	void aReplacementTheDisplayShowsOnlyToOthersIsShown() {
		dialogs.old().add("Bob");

		messenger.send(bob, Display.of(chat("other").when(recipient -> recipient.name().equals("Alice")), dialog("hi")));

		assertEquals(List.of("chat: hi"), bob.audience().shown());
	}

	@Test
	void aPartNotSeenYetWaitsUntilTheKindShowsIt() {
		dialogs.loading().add("Alice");
		messenger.send(alice, Display.of(ActionBar.of(Content.of("bar")), dialog("hi")));

		messenger.retry(alice);
		assertEquals(List.of("actionbar: bar"), alice.audience().shown());

		dialogs.loading().clear();
		messenger.retry(alice);
		messenger.retry(alice);
		assertEquals(List.of("actionbar: bar", "dialog: login hi"), alice.audience().shown());
	}

	@Test
	void aWaitingPartThatTurnsOutUnsupportedDoesNotRepeatTheChat() {
		dialogs.loading().add("Alice");
		messenger.send(alice, Display.of(chat("hi"), dialog("hi")));

		dialogs.loading().clear();
		dialogs.old().add("Alice");
		messenger.retry(alice);

		assertEquals(List.of("chat: hi"), alice.audience().shown());
	}

	@Test
	void retryingLeavesWhatTheRuleHolds() {
		held.set(true);
		messenger.send(alice, Display.of(dialog("hi")));

		messenger.retry(alice);
		assertTrue(alice.audience().shown().isEmpty());

		messenger.release(alice);
		assertEquals(List.of("dialog: login hi"), alice.audience().shown());
	}

	@Test
	void closingDropsWhatIsHeldOrWaits() {
		held.set(true);
		Showing first = messenger.send(alice, Display.of(chat("held")));
		held.set(false);
		dialogs.loading().add("Alice");
		Showing second = messenger.send(alice, Display.of(dialog("waits")));

		first.close();
		second.close();
		dialogs.loading().clear();
		messenger.release(alice);
		messenger.retry(alice);

		assertTrue(alice.audience().shown().isEmpty());
	}

	@Test
	void discardDropsWaitingParts() {
		dialogs.loading().add("Alice");
		messenger.send(alice, Display.of(dialog("hi")));

		messenger.discard(alice);
		dialogs.loading().clear();
		messenger.retry(alice);

		assertTrue(alice.audience().shown().isEmpty());
	}

	@Test
	void aPartWhoseKindIsGoneIsRefusedAndDroppedWhenHeld() {
		held.set(true);
		messenger.send(alice, Display.of(chat("hi"), dialog("hi")));
		held.set(false);

		messenger.parts().remove("dialogs");

		assertThrows(IllegalArgumentException.class, () -> messenger.send(bob, Display.of(chat("hi"), dialog("hi"))));
		assertTrue(bob.audience().shown().isEmpty());
		messenger.release(alice);
		assertEquals(List.of("chat: hi"), alice.audience().shown());
	}

	private static Dialog dialog(String text) {
		return Dialog.of("login", Content.of(text));
	}

	private static Chat chat(String text) {
		return Chat.of(Content.of(text));
	}
}
