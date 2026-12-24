package me.whereareiam.keystone.common.fixture;

import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Shows {@link Dialog}s, written as the name of their layout: {@code dialog: login}. It records them in the
 * recipient's audience; a recipient may be too old for dialogs or still be loading. A dialog's text sees the name of its
 * layout as {@code {layout}}.
 */
public final class DialogKind implements PartKind<Dialog, String> {
	private final Set<String> old = new HashSet<>();
	private final Set<String> loading = new HashSet<>();

	/**
	 * Returns the names of the recipients who cannot see dialogs at all, to change.
	 *
	 * @return the names
	 */
	public @NotNull Set<String> old() {
		return old;
	}

	/**
	 * Returns the names of the recipients who cannot see dialogs yet, to change.
	 *
	 * @return the names
	 */
	public @NotNull Set<String> loading() {
		return loading;
	}

	@Override
	public @NotNull String name() {
		return "dialog";
	}

	@Override
	public @NotNull Class<Dialog> part() {
		return Dialog.class;
	}

	@Override
	public @NotNull Class<String> document() {
		return String.class;
	}

	@Override
	public @NotNull Optional<Dialog> read(@NotNull String document, @Nullable Message own) {
		if (own == null) throw new IllegalArgumentException("a dialog shows a message");

		return Optional.of(Dialog.of(document, Content.of(own)));
	}

	@Override
	public @NotNull String write(@NotNull Dialog part) {
		return part.getLayout();
	}

	@Override
	public @NotNull List<Content> texts(@NotNull Dialog part) {
		return List.of(part.getText());
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull Dialog part, @NotNull Stage stage) {
		Part chat = Chat.of(part.getText());

		return viewer -> {
			TestRecipient recipient = (TestRecipient) viewer.recipient();
			if (old.contains(recipient.name())) return Outcome.unsupported(chat);
			if (loading.contains(recipient.name())) return Outcome.notYet();

			String shown = part.getLayout() + " " + PlainTextComponentSerializer.plainText().serialize(viewer.text(part.getText(), Map.of("layout", Value.text(part.getLayout()))));
			recipient.audience().shown().add("dialog: " + shown);

			return Outcome.shown(() -> recipient.audience().shown().add("close dialog: " + shown));
		};
	}
}
