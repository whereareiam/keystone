package me.whereareiam.keystone.common.fixture;

import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.type.part.PartKind;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A recipient that records what it is shown.
 *
 * @param name      its name
 * @param id        a player's id, or {@code null}
 * @param language  the client's language, or {@code null}
 * @param audience  what it is shown
 * @param isConsole whether it is the console
 * @param unseen    the names of the kinds it cannot see now, which a test may change
 */
public record TestRecipient(
		@NotNull String name,
		UUID id,
		Locale language,
		@NotNull RecordingAudience audience,
		boolean isConsole,
		@NotNull Set<String> unseen
) implements Recipient {
	public static @NotNull TestRecipient player(@NotNull String name, @NotNull Locale language) {
		return new TestRecipient(name, UUID.nameUUIDFromBytes(name.getBytes()), language, new RecordingAudience(), false, new HashSet<>());
	}

	public static @NotNull TestRecipient console() {
		return new TestRecipient("CONSOLE", null, null, new RecordingAudience(), true, new HashSet<>());
	}

	public static @NotNull TestRecipient commandBlock() {
		return new TestRecipient("@", null, null, new RecordingAudience(), false, new HashSet<>());
	}

	@Override
	public @NotNull Optional<UUID> uniqueId() {
		return Optional.ofNullable(id);
	}

	@Override
	public @NotNull Optional<Locale> clientLanguage() {
		return Optional.ofNullable(language);
	}

	@Override
	public boolean sees(@NotNull PartKind<?, ?> kind) {
		return !unseen.contains(kind.name());
	}
}
