package me.whereareiam.keystone;

import org.jetbrains.annotations.NotNull;

/**
 * Who sees a part of a display, such as a boss bar only for some players: a part a recipient's condition does not
 * hold for is left out for them. The {@link Conditions} a messenger was built with make one from a part's
 * {@code requires}.
 * <pre>{@code
 * bossbar:
 *   text: "<gold>VIP bonus on vote!"
 *   requires:
 *     - permission: shop.vip
 * }</pre>
 */
public interface Condition {
	/**
	 * Tells whether the part is shown to a recipient.
	 *
	 * @param recipient the recipient
	 * @return {@code true} when it is
	 */
	boolean holds(@NotNull Recipient recipient);

	/**
	 * Releases what the condition holds, such as a place it bound; a display read again closes the conditions of
	 * the one it replaces.
	 */
	default void close() {
	}

	/**
	 * Returns the condition of a part that says nothing about who sees it.
	 *
	 * @return the condition that holds for everyone
	 */
	static @NotNull Condition always() {
		return Always.INSTANCE;
	}

	/**
	 * The condition that holds for everyone.
	 */
	enum Always implements Condition {
		INSTANCE;

		@Override
		public boolean holds(@NotNull Recipient recipient) {
			return true;
		}
	}
}
