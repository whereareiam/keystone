package me.whereareiam.keystone.common.part;

import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.MessageKind;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Shows a text in the chat.
 */
public final class ChatKind implements PartKind<Chat, PartText> {
	/**
	 * The name of the chat, which an entry of a display file shows unless it says otherwise.
	 */
	public static final String NAME = "chat";

	@Override
	public @NotNull String name() {
		return NAME;
	}

	@Override
	public @NotNull Class<Chat> part() {
		return Chat.class;
	}

	@Override
	public @NotNull Class<PartText> document() {
		return PartText.class;
	}

	@Override
	public @NotNull Optional<Chat> read(@NotNull PartText document, @Nullable Message own) {
		return document.isShown() ? Optional.of(Chat.of(document.content(own))) : Optional.empty();
	}

	@Override
	public @NotNull PartText write(@NotNull Chat part) {
		return PartText.of(part.getText());
	}

	@Override
	public @NotNull List<Content> texts(@NotNull Chat part) {
		return List.of(part.getText());
	}

	@Override
	public @NotNull Optional<Chat> place(@Nullable MessageKind kind, @NotNull Content text) {
		boolean elsewhere = kind == MessageKind.HINT || kind == MessageKind.HEADING;
		return elsewhere ? Optional.empty() : Optional.of(Chat.of(text));
	}

	@Override
	public boolean framed() {
		return true;
	}

	@Override
	public boolean staysWhenClosed() {
		return true;
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull Chat part, @NotNull Stage stage) {
		return viewer -> {
			Component text = viewer.text(part.getText());
			if (!text.equals(Component.empty())) viewer.recipient().audience().sendMessage(text);

			return Outcome.shown();
		};
	}
}
