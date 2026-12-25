package me.whereareiam.keystone.common.part;

import me.whereareiam.keystone.type.part.ActionBar;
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
 * Shows a text in the action bar.
 */
public final class ActionBarKind implements PartKind<ActionBar, PartText> {
	@Override
	public @NotNull String name() {
		return "actionbar";
	}

	@Override
	public @NotNull Class<ActionBar> part() {
		return ActionBar.class;
	}

	@Override
	public @NotNull Class<PartText> document() {
		return PartText.class;
	}

	@Override
	public @NotNull Optional<ActionBar> read(@NotNull PartText document, @Nullable Message own) {
		return document.isShown() ? Optional.of(ActionBar.of(document.content(own))) : Optional.empty();
	}

	@Override
	public @NotNull PartText write(@NotNull ActionBar part) {
		return PartText.of(part.getText());
	}

	@Override
	public @NotNull List<Content> texts(@NotNull ActionBar part) {
		return List.of(part.getText());
	}

	@Override
	public @NotNull Optional<ActionBar> place(@Nullable MessageKind kind, @NotNull Content text) {
		return kind == MessageKind.HINT ? Optional.of(ActionBar.of(text)) : Optional.empty();
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull ActionBar part, @NotNull Stage stage) {
		return viewer -> {
			Component text = viewer.text(part.getText());
			if (!text.equals(Component.empty())) viewer.recipient().audience().sendActionBar(text);

			return Outcome.shown();
		};
	}
}
