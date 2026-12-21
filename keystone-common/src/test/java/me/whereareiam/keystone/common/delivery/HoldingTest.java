package me.whereareiam.keystone.common.delivery;

import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Content;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoldingTest {
	private final TestRecipient alice = TestRecipient.player("Alice", Locale.ENGLISH);
	private final Holding holding = new Holding(recipient -> true);

	@Test
	void holdsNothingWhenTheRuleSaysNo() {
		assertFalse(new Holding(recipient -> false).hold(alice, sending("one")));
	}

	@Test
	void holdsInOrderUntilReleased() {
		Sending one = sending("one");
		Sending two = sending("two");

		assertTrue(holding.hold(alice, one));
		assertTrue(holding.hold(alice, two));

		assertEquals(List.of(one, two), holding.release(alice.id()));
		assertTrue(holding.release(alice.id()).isEmpty());
	}

	@Test
	void neverHoldsRecipientsWithoutId() {
		assertFalse(holding.hold(TestRecipient.commandBlock(), sending("one")));
	}

	@Test
	void dropsTheOldestPastTheLimit() {
		for (int index = 0; index <= HeldQueue.LIMIT; index++) holding.hold(alice, sending("text " + index));

		List<Sending> held = holding.release(alice.id());
		assertEquals(HeldQueue.LIMIT, held.size());
		assertEquals(Display.chat(Content.of("text 1")), held.getFirst().display());
	}

	@Test
	void discardDropsWhatWasHeld() {
		holding.hold(alice, sending("one"));
		holding.discard(alice.id());

		assertTrue(holding.release(alice.id()).isEmpty());
		assertTrue(holding.release(UUID.randomUUID()).isEmpty());
	}

	@Test
	void closingASendDropsItAlone() {
		Sending one = sending("same");
		Sending two = sending("same");
		holding.hold(alice, one);
		holding.hold(alice, two);

		one.showing().close();

		assertEquals(List.of(two), holding.release(alice.id()));
	}

	private static Sending sending(String text) {
		return new Sending(Display.chat(Content.of(text)));
	}
}
