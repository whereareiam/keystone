package me.whereareiam.keystone.model;

import java.time.temporal.TemporalAccessor;
import java.util.Date;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The parts one text is shown as: chat, action bar, title, boss bar, sound and those of added kinds, with the
 * values its texts see. It is immutable: {@code with} returns a new display.
 * <p>
 * The display file, {@code display.yml}, holds one for each translated message shown as more than chat; a config
 * holds one wherever an admin decides how a text is shown, such as an announcement. Both are written the same way,
 * through Keystone's Configura module:
 * <pre>{@code
 * announcements:
 *   vote:
 *     chat: "{@chirper.vote}"
 *     bossbar:
 *       text: "<green>/vote"
 *       color: green
 *       seconds: 10
 * }</pre>
 * <pre>{@code
 * messenger.send(player, announcement.getVote().with("player", name));
 * }</pre>
 * A display may be about a player other than its reader, such as a chat format about the player who spoke: the
 * placeholders of its texts are then that player's, in every reader's language.
 * <pre>{@code
 * messenger.send(viewers, chat.getFormat().about(messenger.recipient(speaker)).with("message", typed));
 * }</pre>
 */
@Getter
@ToString
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Display {
	private static final Display NONE = new Display(List.of(), Map.of(), null, null);

	private final List<Part> parts;
	private final Map<String, Value> values;
	@Getter(AccessLevel.NONE)
	private final @Nullable Recipient about;
	@Getter(AccessLevel.NONE)
	private final @Nullable Frame frame;

	/**
	 * Returns a display that shows nothing.
	 *
	 * @return the empty display
	 */
	public static @NotNull Display none() {
		return NONE;
	}

	/**
	 * Returns a display of parts, shown in the order given.
	 *
	 * @param parts the parts
	 * @return the display
	 */
	public static @NotNull Display of(@NotNull Part... parts) {
		return of(List.of(parts));
	}

	/**
	 * Returns a display of parts, shown in the order given.
	 *
	 * @param parts the parts
	 * @return the display
	 */
	public static @NotNull Display of(@NotNull List<? extends Part> parts) {
		return new Display(List.copyOf(parts), Map.of(), null, null);
	}

	/**
	 * Returns a display of the chat alone.
	 *
	 * @param text the chat's text
	 * @return the display
	 */
	public static @NotNull Display chat(@NotNull Content text) {
		return of(Chat.of(text));
	}

	/**
	 * Returns this display with one more text its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the text, never read as markup
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull String value) {
		return with(name, Value.text(value));
	}

	/**
	 * Returns this display with one more number its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the number
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull Number value) {
		return with(name, Value.number(value));
	}

	/**
	 * Returns this display with one more date or time its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value an instant, a zoned, offset or local date-time, a local date or a local time
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull TemporalAccessor value) {
		return with(name, Value.time(value));
	}

	/**
	 * Returns this display with one more date or time its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the date, read as an instant
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull Date value) {
		return with(name, Value.time(value));
	}

	/**
	 * Returns this display with one more boolean its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the boolean
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, boolean value) {
		return with(name, Value.flag(value));
	}

	/**
	 * Returns this display with one more enum constant its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the constant
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull Enum<?> value) {
		return with(name, Value.choice(value));
	}

	/**
	 * Returns this display with one more message its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the message, resolved in the reader's language
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull Message value) {
		return with(name, Value.nested(value));
	}

	/**
	 * Returns this display with one more value its texts see, replacing a value of the same name.
	 *
	 * @param name  the value's name, as the texts write it: {@code {player}}
	 * @param value the value
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull String name, @NotNull Value value) {
		return with(Map.of(Objects.requireNonNull(name, "name"), Objects.requireNonNull(value, "value")));
	}

	/**
	 * Returns this display with more values its texts see, replacing values of the same names.
	 *
	 * @param values the values by name
	 * @return a new display
	 */
	public @NotNull Display with(@NotNull Map<String, ? extends Value> values) {
		Map<String, Value> copy = new LinkedHashMap<>(this.values);
		values.forEach((name, value) -> copy.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(value, name)));

		return new Display(parts, Collections.unmodifiableMap(copy), about, frame);
	}

	/**
	 * Returns this display about a player, whose placeholders its texts are filled with for every reader, such as
	 * the player who spoke in a chat format. The language stays each reader's.
	 *
	 * @param about the player the texts are about
	 * @return a new display
	 */
	public @NotNull Display about(@NotNull Recipient about) {
		return new Display(parts, values, Objects.requireNonNull(about, "about"), frame);
	}

	/**
	 * Returns this display in the frame of a message's kind, which stands around the parts that have one, such as the
	 * chat. A message without a kind has no frame.
	 *
	 * @param message the message
	 * @return a new display
	 */
	public @NotNull Display framed(@NotNull Message message) {
		Frame of = message.getKind() == null ? null : new Frame(message.getKind(), message.getTopic());
		return new Display(parts, values, about, of);
	}

	/**
	 * Returns the frame around its parts.
	 *
	 * @return the frame, or empty when its texts are shown as they are
	 */
	public @NotNull Optional<Frame> frame() {
		return Optional.ofNullable(frame);
	}

	/**
	 * Returns the player the display is about, whose placeholders fill its texts.
	 *
	 * @return the player, or empty when the placeholders are each reader's own
	 */
	public @NotNull Optional<Recipient> about() {
		return Optional.ofNullable(about);
	}

	/**
	 * Releases the conditions of its parts, such as the places a display read from a config bound for them. The
	 * owner of a display read with conditions closes it when it reads the display again or stops.
	 */
	public void close() {
		for (Part part : parts) part.getCondition().close();
	}

	/**
	 * Tells whether the display shows nothing.
	 *
	 * @return {@code true} when it has no part
	 */
	public boolean isEmpty() {
		return parts.isEmpty();
	}

	/**
	 * What the frame around a text says.
	 *
	 * @param kind  what the message is to its reader
	 * @param topic the key of the text that says what it is about, or {@code null} for a kind that names no topic
	 */
	public record Frame(@NotNull MessageKind kind, @Nullable String topic) {
	}
}
