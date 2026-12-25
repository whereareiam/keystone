package me.whereareiam.keystone.common.part.title;

import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.Title;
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
	public @NotNull Optional<Title> place(@Nullable MessageKind kind, @NotNull Content text) {
		return kind == MessageKind.HEADING ? Optional.of(Title.of(text)) : Optional.empty();
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull Title part, @NotNull Stage stage) {
		net.kyori.adventure.title.Title.Times times = net.kyori.adventure.title.Title.Times.times(part.getFadeIn(), part.getStay(), part.getFadeOut());

		return viewer -> {
			Component title = viewer.text(part.getTitle());
			Component subtitle = viewer.text(part.getSubtitle());
			if (title.equals(Component.empty()) && subtitle.equals(Component.empty())) return Outcome.shown();

			viewer.recipient().audience().showTitle(net.kyori.adventure.title.Title.title(title, subtitle, times));

			return Outcome.shown();
		};
	}
}
