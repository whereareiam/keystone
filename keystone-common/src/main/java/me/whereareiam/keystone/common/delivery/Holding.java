package me.whereareiam.keystone.common.delivery;

import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Recipient;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Keeps what a player is not shown yet: the sends a rule says to hold, such as before they log in, until they are
 * released, and the parts they cannot see yet, as they or the part's kind say, until they are tried again. Recipients without a
 * unique id, such as the console, are never held.
 */
@RequiredArgsConstructor
public final class Holding {
	private final HeldQueue<Sending> held = new HeldQueue<>();
	private final HeldQueue<Waiting> waiting = new HeldQueue<>();
	private final Predicate<Recipient> rule;

	/**
	 * Holds a send for a recipient when the rule says so, until it is released or taken down.
	 *
	 * @param recipient the recipient
	 * @param sending   the send
	 * @return whether it is held, and so not shown now
	 */
	boolean hold(@NotNull Recipient recipient, @NotNull Sending sending) {
		Optional<UUID> uniqueId = recipient.uniqueId();
		if (uniqueId.isEmpty() || !rule.test(recipient)) return false;

		held.add(uniqueId.get(), sending);
		sending.showing().add(() -> held.drop(uniqueId.get(), sending));

		return true;
	}

	/**
	 * Keeps a part a recipient cannot see yet, until it is tried again or, unless it stays, its send is closed.
	 *
	 * @param recipient the recipient
	 * @param part      the part and the send it belongs to
	 */
	void await(@NotNull Recipient recipient, @NotNull Waiting part) {
		recipient.uniqueId().ifPresent(uniqueId -> {
			waiting.add(uniqueId, part);
			if (!part.stays()) part.sending().showing().add(() -> waiting.drop(uniqueId, part));
		});
	}

	/**
	 * Stops holding a player's sends.
	 *
	 * @param uniqueId the player's unique id
	 * @return the sends held, oldest first
	 */
	@NotNull List<Sending> release(@NotNull UUID uniqueId) {
		return held.take(uniqueId);
	}

	/**
	 * Takes the parts waiting for a player.
	 *
	 * @param uniqueId the player's unique id
	 * @return the parts, oldest first
	 */
	@NotNull List<Waiting> retry(@NotNull UUID uniqueId) {
		return waiting.take(uniqueId);
	}

	/**
	 * Drops everything kept for a player.
	 *
	 * @param uniqueId the player's unique id
	 */
	void discard(@NotNull UUID uniqueId) {
		held.take(uniqueId);
		waiting.take(uniqueId);
	}
}
