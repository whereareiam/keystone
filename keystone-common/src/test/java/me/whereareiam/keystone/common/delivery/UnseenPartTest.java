package me.whereareiam.keystone.common.delivery;

import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.common.DefaultMessenger;
import me.whereareiam.keystone.common.fixture.Dialog;
import me.whereareiam.keystone.common.fixture.DialogKind;
import me.whereareiam.keystone.common.fixture.TestMessenger;
import me.whereareiam.keystone.common.fixture.TestPlatform;
import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.semantica.Content;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnseenPartTest {
	private final TestPlatform platform = new TestPlatform();
	private final TestRecipient alice = TestRecipient.player("Alice", Locale.ENGLISH);
	private final TestRecipient bob = TestRecipient.player("Bob", Locale.ENGLISH);
	private final AtomicBoolean held = new AtomicBoolean();
	private final DialogKind dialogs = new DialogKind();
	private final DefaultMessenger<TestRecipient, Component> messenger = TestMessenger.create(platform, recipient -> held.get());

	@BeforeEach
	void addDialogs() {
		messenger.parts().add("dialogs", dialogs);
	}

	@Test
	void aPartWaitsWhileTheOthersOfItsTextAreShown() {
		alice.unseen().add("chat");

		messenger.send(alice, Display.of(chat("hi"), dialog("hi")));
		assertEquals(List.of("dialog: login hi"), alice.audience().shown());

		alice.unseen().clear();
		messenger.retry(alice);
		messenger.retry(alice);
		assertEquals(List.of("dialog: login hi", "chat: hi"), alice.audience().shown());
	}

	@Test
	void itWaitsOnlyForWhoCannotSeeIt() {
		alice.unseen().add("chat");

		messenger.send(List.of(alice, bob), Display.of(chat("hi")));

		assertTrue(alice.audience().shown().isEmpty());
		assertEquals(List.of("chat: hi"), bob.audience().shown());
	}

	@Test
	void waitingPartsAreShownInTheOrderTheyWereSent() {
		alice.unseen().add("chat");
		messenger.send(alice, Display.of(chat("first")));
		messenger.send(alice, Display.of(chat("second")));

		messenger.retry(alice);
		assertTrue(alice.audience().shown().isEmpty());

		alice.unseen().clear();
		messenger.retry(alice);
		assertEquals(List.of("chat: first", "chat: second"), alice.audience().shown());
	}

	@Test
	void itsKindStartsOnlyOnceItIsSeen() {
		alice.unseen().add("bossbar");
		messenger.send(alice, Display.of(BossBar.builder().text(Content.of("bar")).duration(Duration.ofSeconds(10)).build()));
		assertTrue(platform.later().isEmpty());

		alice.unseen().clear();
		messenger.retry(alice);
		assertEquals(1, alice.audience().bossBars().size());
		assertEquals(Duration.ofSeconds(10), platform.later().getFirst().getKey());
	}

	@Test
	void aReplacementThatIsNotSeenYetWaitsToo() {
		dialogs.old().add("Alice");
		alice.unseen().add("chat");

		messenger.send(alice, Display.of(dialog("hi")));
		assertTrue(alice.audience().shown().isEmpty());

		alice.unseen().clear();
		messenger.retry(alice);
		assertEquals(List.of("chat: hi"), alice.audience().shown());
	}

	@Test
	void releasingWhatTheRuleHeldKeepsWhatIsNotSeenYet() {
		held.set(true);
		messenger.send(alice, Display.of(chat("hi"), dialog("hi")));
		alice.unseen().add("chat");

		messenger.release(alice);
		assertEquals(List.of("dialog: login hi"), alice.audience().shown());

		alice.unseen().clear();
		messenger.retry(alice);
		assertEquals(List.of("dialog: login hi", "chat: hi"), alice.audience().shown());
	}

	@Test
	void aChatLineThatWaitsIsShownAfterItsTextWasClosed() {
		alice.unseen().add("chat");
		Showing showing = messenger.send(alice, Display.of(chat("wrong password")));

		showing.close();
		messenger.retry(alice);
		assertTrue(alice.audience().shown().isEmpty());

		alice.unseen().clear();
		messenger.retry(alice);
		messenger.retry(alice);
		assertEquals(List.of("chat: wrong password"), alice.audience().shown());
	}

	@Test
	void closingDropsTheOtherPartsThatWait() {
		alice.unseen().addAll(List.of("chat", "bossbar", "dialog"));
		Showing showing = messenger.send(alice, Display.of(chat("hi"), dialog("hi"),
				BossBar.builder().text(Content.of("bar")).build()));

		showing.close();
		alice.unseen().clear();
		messenger.retry(alice);

		assertEquals(List.of("chat: hi"), alice.audience().shown());
		assertTrue(alice.audience().bossBars().isEmpty());
	}

	@Test
	void aChatReplacementThatWaitsIsShownAfterItsTextWasClosed() {
		dialogs.old().add("Alice");
		alice.unseen().add("chat");
		Showing showing = messenger.send(alice, Display.of(dialog("hi")));

		showing.close();
		alice.unseen().clear();
		messenger.retry(alice);

		assertEquals(List.of("chat: hi"), alice.audience().shown());
	}

	@Test
	void discardingDropsWhatWaits() {
		alice.unseen().add("chat");
		messenger.send(alice, Display.of(chat("hi")));

		messenger.discard(alice);
		alice.unseen().clear();
		messenger.retry(alice);

		assertTrue(alice.audience().shown().isEmpty());
	}

	private static Dialog dialog(String text) {
		return Dialog.of("login", Content.of(text));
	}

	private static Chat chat(String text) {
		return Chat.of(Content.of(text));
	}
}
