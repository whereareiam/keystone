package me.whereareiam.keystone.type.part;

import me.whereareiam.keystone.Recipient;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * A kind of part: its name in a display file, how it is read and written, and how it is shown. Keystone's own parts
 * are kinds like any other; a plugin or addon adds its own with {@link me.whereareiam.keystone.Parts#add}.
 * <pre>{@code
 * public final class DialogKind implements PartKind<DialogPart, String> {
 *     public String name() { return "dialog"; }                    // dialog: login
 *     public Class<DialogPart> part() { return DialogPart.class; }
 *     public Class<String> document() { return String.class; }
 *
 *     public Optional<DialogPart> read(String dialog, Message own) {
 *         return Optional.of(DialogPart.of(dialog, own));
 *     }
 *
 *     public String write(DialogPart part) { return part.getDialog(); }
 *
 *     public Function<Viewer, Outcome> show(DialogPart part, Stage stage) {
 *         return viewer -> {
 *             if (!dialogs.supports(viewer.recipient())) return Outcome.unsupported(part.getChat());
 *             if (!dialogs.ready(viewer.recipient())) return Outcome.notYet();
 *
 *             return Outcome.shown(dialogs.open(viewer.recipient(), part.getDialog()));
 *         };
 *     }
 * }
 * }</pre>
 *
 * @param <P> the class of its parts
 * @param <D> the class a part is written as, which Configura binds
 */
public interface PartKind<P extends Part, D> {
	/**
	 * Returns the name a display file writes the part under, such as {@code bossbar}.
	 *
	 * @return the name
	 */
	@NotNull String name();

	/**
	 * Returns the class of its parts.
	 *
	 * @return the class
	 */
	@NotNull Class<P> part();

	/**
	 * Returns the class a part is written as. Configura binds what stands below the name to it; {@code requires} is
	 * read by Keystone, for every kind, and never reaches the document. A plain value, such as a string, a number or
	 * an enum constant, is written as {@code text} beside {@code requires}, and Keystone binds it from there; any other
	 * class binds its own map.
	 *
	 * @return the class
	 */
	@NotNull Class<D> document();

	/**
	 * Returns the part a document describes.
	 *
	 * @param document the document
	 * @param own      the message the part belongs to, whose text it may show, in a display file; {@code null} in a
	 *                 config, where a part has no message of its own
	 * @return the part, or empty when the document says to show none
	 * @throws IllegalArgumentException when the document describes no part; the message says what is wrong
	 */
	@NotNull Optional<P> read(@NotNull D document, @Nullable Message own);

	/**
	 * Returns how a part is written.
	 *
	 * @param part the part
	 * @return its document
	 */
	@NotNull D write(@NotNull P part);

	/**
	 * Returns the texts of a part, which the console gets instead of the part.
	 *
	 * @param part the part
	 * @return the texts in order, none for a part without text
	 */
	default @NotNull List<Content> texts(@NotNull P part) {
		return List.of();
	}

	/**
	 * Returns the part that shows a message no display file lists. The message's kind says where it belongs: a hint
	 * above the hotbar, a heading as a title, any other in the chat.
	 *
	 * @param kind what the message is to its reader, or {@code null} when it does not say
	 * @param text the message's text
	 * @return the part, or empty when such a message is not this kind of part's to show
	 */
	default @NotNull Optional<P> place(@Nullable MessageKind kind, @NotNull Content text) {
		return Optional.empty();
	}

	/**
	 * Returns whether the texts of its parts stand in the frame of their message's kind, with what the message is about.
	 * That is right where lines of many sources follow one another, such as the chat.
	 *
	 * @return {@code true} for framed texts
	 */
	default boolean framed() {
		return false;
	}

	/**
	 * Returns whether a part a recipient cannot see yet is still shown to them after the
	 * {@link me.whereareiam.keystone.Showing} it belongs to was closed. That is right for a kind that leaves a record of
	 * what was said, such as a chat line, and wrong for one that asks for something now, such as a dialog.
	 *
	 * @return {@code true} to show it once they can see it, {@code false} to drop it when the showing is closed
	 */
	default boolean staysWhenClosed() {
		return false;
	}

	/**
	 * Starts to show a part. It is called once for each send; the function it returns is then called for each viewer,
	 * in order, so viewers may share what it creates, such as one boss bar.
	 *
	 * @param part  the part
	 * @param stage where it is shown
	 * @return shows the part to one viewer and tells what became of it
	 */
	@NotNull Function<Viewer, Outcome> show(@NotNull P part, @NotNull Stage stage);

	/**
	 * What a kind may use while its part is shown.
	 */
	interface Stage {
		/**
		 * Runs a task once after a delay, such as hiding a boss bar.
		 *
		 * @param delay how long to wait
		 * @param task  the task
		 */
		void later(@NotNull Duration delay, @NotNull Runnable task);
	}

	/**
	 * One recipient a part is shown to.
	 */
	interface Viewer {
		/**
		 * Returns the recipient.
		 *
		 * @return the recipient
		 */
		@NotNull Recipient recipient();

		/**
		 * Renders a text for the viewer, in their language, with the display's values and the placeholders. Viewers
		 * whose texts are the same get the same component.
		 *
		 * @param content the text
		 * @return the component
		 */
		default @NotNull Component text(@NotNull Content content) {
			return text(content, Map.of());
		}

		/**
		 * Renders a text for the viewer as {@link #text(Content)} does, with values the kind adds to the display's.
		 * The text and the texts it references see them, so an administrator can place them in a language file.
		 * <pre>{@code
		 * // languages/en/dialogs.yml: login: "Welcome back! {error}"
		 * viewer.text(Content.of("{@dialogs.login}"), Map.of("error", Value.nested(messages.wrongPassword())));
		 * }</pre>
		 *
		 * @param content the text
		 * @param values  the values by name; one the display has too is replaced for this text
		 * @return the component
		 */
		@NotNull Component text(@NotNull Content content, @NotNull Map<String, ? extends Value> values);
	}

	/**
	 * What became of a part for one viewer.
	 */
	sealed interface Outcome permits Outcome.Shown, Outcome.NotYet, Outcome.Unsupported {
		/**
		 * The part was shown and goes away by itself, such as a chat line.
		 *
		 * @return the outcome
		 */
		static @NotNull Outcome shown() {
			return new Shown(null);
		}

		/**
		 * The part was shown and stays until it is taken down.
		 *
		 * @param close takes it down when the {@link me.whereareiam.keystone.Showing} is closed; it may run after the
		 *              part went away by itself
		 * @return the outcome
		 */
		static @NotNull Outcome shown(@NotNull Runnable close) {
			return new Shown(close);
		}

		/**
		 * The viewer cannot see the part now but will, such as a dialog while the client changes servers. Keystone
		 * keeps the part and asks its kind again at the next
		 * {@link me.whereareiam.keystone.Messenger#retry(Object) retry}; a recipient without a unique id never gets
		 * it.
		 *
		 * @return the outcome
		 */
		static @NotNull Outcome notYet() {
			return new NotYet();
		}

		/**
		 * The viewer cannot see such a part at all, such as a dialog on an old client.
		 *
		 * @param instead parts shown in its place; one whose kind the display shows the viewer anyway is left out
		 * @return the outcome
		 */
		static @NotNull Outcome unsupported(@NotNull Part... instead) {
			return new Unsupported(List.of(instead));
		}

		/**
		 * The part was shown.
		 *
		 * @param close takes it down, or {@code null} when it goes away by itself
		 */
		record Shown(@Nullable Runnable close) implements Outcome {
		}

		/**
		 * The part waits until the next retry.
		 */
		record NotYet() implements Outcome {
		}

		/**
		 * The part cannot be shown to the viewer.
		 *
		 * @param instead the parts shown in its place
		 */
		record Unsupported(@NotNull List<Part> instead) implements Outcome {
		}
	}
}
