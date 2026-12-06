package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.databind.JsonNode;
import me.whereareiam.keystone.Condition;
import me.whereareiam.keystone.Recipient;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A part's condition read from its {@code requires}, which keeps the list as written so a display is written back as
 * it was read.
 *
 * @param requires the list as written
 * @param bound    the condition the {@link Conditions} made of it
 */
record WrittenCondition(@NotNull JsonNode requires, @NotNull Condition bound) implements Condition {
	@Override
	public boolean holds(@NotNull Recipient recipient) {
		return bound.holds(recipient);
	}

	@Override
	public void close() {
		bound.close();
	}

	/**
	 * Returns the list a part's condition was read from.
	 *
	 * @param condition the condition
	 * @return the list, or {@code null} for a condition no {@code requires} was written for
	 */
	static @Nullable JsonNode of(@NotNull Condition condition) {
		return condition instanceof WrittenCondition written ? written.requires() : null;
	}
}
