package me.whereareiam.keystone.common.part.sound;

import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.Sound;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;

/**
 * Plays a sound.
 */
public final class SoundKind implements PartKind<Sound, SoundDocument> {
	@Override
	public @NotNull String name() {
		return "sound";
	}

	@Override
	public @NotNull Class<Sound> part() {
		return Sound.class;
	}

	@Override
	public @NotNull Class<SoundDocument> document() {
		return SoundDocument.class;
	}

	@Override
	public @NotNull Optional<Sound> read(@NotNull SoundDocument document, @Nullable Message own) {
		return Optional.of(document.toPart());
	}

	@Override
	public @NotNull SoundDocument write(@NotNull Sound part) {
		return SoundDocument.of(part);
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull Sound part, @NotNull Stage stage) {
		net.kyori.adventure.sound.Sound played = net.kyori.adventure.sound.Sound.sound(
				part.getName(),
				part.getSource(),
				part.getVolume(),
				part.getPitch()
		);

		return viewer -> {
			viewer.recipient().audience().playSound(played);

			return Outcome.shown();
		};
	}
}
