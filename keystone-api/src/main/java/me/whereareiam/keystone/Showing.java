package me.whereareiam.keystone;

/**
 * What one send shows, as long as it can be taken back: a boss bar that is still up, a part of an added kind that
 * stays until it is closed, and what is still held for or waits for a recipient. A plugin keeps it for a text that ends with
 * something else, such as a prompt that is answered, and otherwise ignores it.
 * <pre>{@code
 * Showing prompt = messenger.send(player, messages.password());
 * prompt.close();                                                 // the player logged in
 * }</pre>
 */
@FunctionalInterface
public interface Showing {
	/**
	 * Takes down what is still shown and drops what is still held or waits. A chat line, a title or a sound stays as it is.
	 * Closing twice does nothing.
	 */
	void close();
}
