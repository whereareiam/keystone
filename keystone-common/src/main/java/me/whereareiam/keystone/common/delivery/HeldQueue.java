package me.whereareiam.keystone.common.delivery;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What is kept for players until later, in order. At most {@value #LIMIT} are kept per player; past that the oldest
 * is dropped.
 *
 * @param <E> what is kept
 */
final class HeldQueue<E> {
	static final int LIMIT = 256;

	private final Map<UUID, Deque<E>> held = new ConcurrentHashMap<>();

	void add(@NotNull UUID uniqueId, @NotNull E element) {
		held.compute(uniqueId, (ignored, present) -> {
			Deque<E> queue = present == null ? new ArrayDeque<>() : present;
			if (queue.size() >= LIMIT) queue.removeFirst();
			queue.addLast(element);

			return queue;
		});
	}

	/**
	 * Takes everything kept for a player.
	 *
	 * @param uniqueId the player's unique id
	 * @return what was kept, oldest first
	 */
	@NotNull List<E> take(@NotNull UUID uniqueId) {
		Deque<E> queue = held.remove(uniqueId);

		return queue == null ? List.of() : List.copyOf(queue);
	}

	/**
	 * Drops one element, compared by identity, since equal texts may be kept twice.
	 *
	 * @param uniqueId the player's unique id
	 * @param element  the element
	 */
	void drop(@NotNull UUID uniqueId, @NotNull E element) {
		held.computeIfPresent(uniqueId, (ignored, queue) -> {
			queue.removeIf(kept -> kept == element);

			return queue.isEmpty() ? null : queue;
		});
	}
}
