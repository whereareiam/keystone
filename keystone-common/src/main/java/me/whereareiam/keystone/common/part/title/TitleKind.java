package me.whereareiam.keystone.common.part.title;

import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.Title;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Shows a title with its subtitle.
 */
public final class TitleKind implements PartKind<Title, TitleDocument> {
	@Override
	public @NotNull String name() {
		return "title";
	}

	@Override
	public @NotNull Class<Title> part() {
		return Title.class;
	}

	@Override
	public @NotNull Class<TitleDocument> document() {
		return TitleDocument.class;
	}

	@Override
	public @NotNull Optional<Title> read(@NotNull TitleDocument document, @Nullable Message own) {
		return Optional.ofNullable(document.toPart(own));
	}

	@Override
	public @NotNull TitleDocument write(@NotNull Title part) {
		return TitleDocument.of(part);
	}

	@Override
	public @NotNull List<Content> texts(@NotNull Title part) {
		if (part.getSubtitle().getSource().isEmpty()) return List.of(part.getTitle());

		return List.of(part.getTitle(), part.getSubtitle());
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull Title part, @NotNull Stage stage) {
		net.kyori.adventure.title.Title.Times times = net.kyori.adventure.title.Title.Times.times(part.getFadeIn(), part.getStay(), part.getFadeOut());

		return viewer -> {
			viewer.recipient().audience().showTitle(net.kyori.adventure.title.Title.title(
					viewer.text(part.getTitle()),
					viewer.text(part.getSubtitle()),
					times
			));

			return Outcome.shown();
		};
	}
}
