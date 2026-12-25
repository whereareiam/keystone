package me.whereareiam.keystone;

import me.whereareiam.keystone.model.Banner;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

/**
 * Delivers texts to the plugin's senders, each in the sender's own language, with their placeholders, as the parts
 * the admins chose.
 * <p>
 * A platform's {@code *Keystone} class builds the messenger. The plugin chooses who receives a text; the messenger
 * only shows it. A text for several senders is rendered once for each distinct result, so players who share a
 * language and whose placeholders fill in alike share one rendering.
 * <pre>{@code
 * Messenger<CommandSender, Component> messenger = PaperKeystone.messenger(plugin)
 *         .semantica(semantica)
 *         .build();
 * messenger.displays().add("myplugin", dataFolder.resolve("display.yml"));
 *
 * messenger.send(sender, messages.balance(amount));                 // display.yml decides its parts
 * messenger.send(Bukkit.getOnlinePlayers(), messages.restart(30));
 * messenger.send(player, config.getWelcome().with("player", name)); // a Display from a config
 * }</pre>
 *
 * @param <S> the plugin's sender type, such as Paper's {@code CommandSender} or a plugin's own player type
 * @param <T> the type of the text the plugin works in: Adventure's {@code Component} on Paper, Bukkit, Velocity and
 *            BungeeCord; on NeoForge the one the mod names, the game's or Adventure's. A worded text is one, and so is a text the
 *            plugin hands a display as a {@linkplain #value(Object) value}; Keystone converts it where it shows it.
 */
public interface Messenger<S, T> {
	/**
	 * Sends a translated message, shown as its entry in the displays says. Without one its
	 * {@linkplain Message#getKind() kind} picks the place: a hint the action bar, a heading the title, any other the
	 * chat, where the frame of its kind stands around it.
	 *
	 * @param sender  the receiver
	 * @param message the message with its values
	 * @return what it shows, to take down early
	 */
	@NotNull Showing send(@NotNull S sender, @NotNull Message message);

	/**
	 * Sends a translated message to several senders.
	 *
	 * @param senders the receivers
	 * @param message the message with its values
	 * @return what it shows, to take down early
	 * @see #send(Object, Message)
	 */
	@NotNull Showing send(@NotNull Iterable<? extends S> senders, @NotNull Message message);

	/**
	 * Sends a display with its values, such as one read from a config. A text written in a config alone is sent as
	 * {@code Display.chat(content)}.
	 *
	 * @param sender  the receiver
	 * @param display the display
	 * @return what it shows, to take down early
	 */
	@NotNull Showing send(@NotNull S sender, @NotNull Display display);

	/**
	 * Sends a display to several senders.
	 *
	 * @param senders the receivers
	 * @param display the display
	 * @return what it shows, to take down early
	 * @see #send(Object, Display)
	 */
	@NotNull Showing send(@NotNull Iterable<? extends S> senders, @NotNull Display display);

	/**
	 * Words a translated message for a recipient without showing it, for a text the plugin hands to the platform
	 * itself, such as the reason a player is disconnected or refused while logging in. It is resolved in the
	 * recipient's languages, its text placeholders filled and its tags read with the plugin's tag policy, as a chat
	 * part is, inside the frame of its kind; the displays play no part, and nothing is held.
	 * <pre>{@code
	 * Component reason = messenger.word(messenger.recipient(player), messages.maintenance());
	 * }</pre>
	 *
	 * @param recipient who reads it, such as {@link #recipient(Object)} of a sender or a platform's recipient of a
	 *                  player still logging in
	 * @param message   the message with its values
	 * @return the worded message
	 */
	@NotNull T word(@NotNull Recipient recipient, @NotNull Message message);

	/**
	 * Words the chat of a display for a recipient without showing it, for a text the plugin puts together itself,
	 * such as a chat format joined with what a player typed. Its texts are resolved in the recipient's languages,
	 * filled with the placeholders of the player the display is {@linkplain Display#about about}, or the recipient's
	 * own, and read with the plugin's tag policy; nothing is held.
	 * <pre>{@code
	 * Component format = messenger.word(
	 *         messenger.recipient(viewer),
	 *         Display.chat(chat.getFormat()).about(messenger.recipient(speaker)).with("player", speaker.getName())
	 * );
	 * }</pre>
	 *
	 * @param recipient who reads it
	 * @param display   the display with its values; only its chat parts are worded
	 * @return the worded chat parts, one per line, or an empty text when the display has no chat part
	 */
	@NotNull T word(@NotNull Recipient recipient, @NotNull Display display);

	/**
	 * Returns a value a display shows as it is, such as what a player typed, already read with the tags they may use.
	 * It keeps its styles, hover and clicks; the display's tags and placeholders never read into it.
	 * <pre>{@code
	 * messenger.send(viewers, messenger.display(messages.chat()).with("message", messenger.value(markup.read(typed))));
	 * }</pre>
	 *
	 * @param text the platform's text
	 * @return the value, for {@link Display#with(String, Value)}
	 */
	@NotNull Value value(@NotNull T text);

	/**
	 * Returns the display of a translated message, as the display files show it, or its chat alone when they have no
	 * entry for it, so it can be sent {@linkplain Display#about about} a player.
	 * <pre>{@code
	 * messenger.send(mentioned, messenger.display(messages.mentioned()).about(messenger.recipient(speaker)));
	 * }</pre>
	 *
	 * @param message the message with its values
	 * @return its display, with the message's values
	 */
	@NotNull Display display(@NotNull Message message);

	/**
	 * Writes a banner to the plugin's log, between empty lines, in the fallback language.
	 *
	 * @param banner the banner
	 */
	void print(@NotNull Banner banner);

	/**
	 * Shows the texts held for a sender, in the order they were sent, and stops holding them. Texts are held while
	 * the rule the messenger was built with says so, such as before a player logs in.
	 *
	 * @param sender the sender
	 */
	void release(@NotNull S sender);

	/**
	 * Shows again the parts the sender could not see when they were sent, because the recipient did not
	 * {@linkplain Recipient#sees see} their kind, such as chat on the loading screen, or the kind answered
	 * {@link me.whereareiam.keystone.type.part.PartKind.Outcome#notYet() not yet}, such as a dialog while the client
	 * changed servers. A part they still cannot see keeps waiting; texts held by the messenger's rule stay held.
	 *
	 * @param sender the sender
	 */
	void retry(@NotNull S sender);

	/**
	 * Drops the texts held for a sender and the parts waiting for them, such as when they leave without logging in.
	 *
	 * @param sender the sender
	 */
	void discard(@NotNull S sender);

	/**
	 * Returns how the messenger sees a sender: its name, unique id, client language and whether it is the console.
	 * A library that works with the plugin's senders, such as a command framework keeping cooldowns per player, asks
	 * the messenger rather than mapping senders a second time.
	 *
	 * @param sender the sender
	 * @return its recipient
	 */
	@NotNull Recipient recipient(@NotNull S sender);

	/**
	 * Returns the display files the messenger takes translated messages' parts from.
	 *
	 * @return the display files
	 */
	@NotNull Displays displays();

	/**
	 * Returns the kinds of parts the messenger shows, to add one of the plugin's or an addon's own.
	 *
	 * @return the kinds
	 */
	@NotNull Parts parts();
}
