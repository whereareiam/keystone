package me.whereareiam.keystone;

/**
 * What one send shows, as long as it can be taken back: a boss bar that is still up, a part of an added kind that
 * stays until it is closed, and what a recipient has not been shown yet. A plugin keeps it for a text that ends with
 * something else, such as a prompt that is answered, and otherwise ignores it.
 * <pre>{@code
 * Showing prompt = messenger.send(player, messages.password());
 * prompt.close();                                                 // the player logged in
 * }</pre>
 */
@FunctionalInterface
public interface Showing {
	/**
	 * Takes down what is still shown, and drops the text for those it is still held for and the parts that still wait. A
	 * chat line, a title or a sound that was shown stays as it is, and a chat line that waits until its recipient can see
	 * it is still shown to them, see {@link me.whereareiam.keystone.type.part.PartKind#staysWhenClosed()}. Closing twice
	 * does nothing.
	 */
	void close();
}
