package me.whereareiam.keystone.common.part.bossbar;

import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Shows a boss bar and hides it after its duration, or earlier when it is taken down. Viewers whose texts are the
 * same share one bar.
 */
public final class BossBarKind implements PartKind<BossBar, BossBarDocument> {
	/**
	 * How often a boss bar whose progress moves is updated.
	 */
	private static final Duration PROGRESS_STEP = Duration.ofMillis(250);

	@Override
	public @NotNull String name() {
		return "bossbar";
	}

	@Override
	public @NotNull Class<BossBar> part() {
		return BossBar.class;
	}

	@Override
	public @NotNull Class<BossBarDocument> document() {
		return BossBarDocument.class;
	}

	@Override
	public @NotNull Optional<BossBar> read(@NotNull BossBarDocument document, @Nullable Message own) {
		return Optional.ofNullable(document.toPart(own));
	}

	@Override
	public @NotNull BossBarDocument write(@NotNull BossBar part) {
		return BossBarDocument.of(part);
	}

	@Override
	public @NotNull List<Content> texts(@NotNull BossBar part) {
		return List.of(part.getText());
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull BossBar part, @NotNull Stage stage) {
		Map<Component, net.kyori.adventure.bossbar.BossBar> bars = new HashMap<>();

		return viewer -> {
			Component worded = viewer.text(part.getText());
			if (worded.equals(Component.empty())) return Outcome.shown();

			Audience audience = viewer.recipient().audience();
			net.kyori.adventure.bossbar.BossBar bar = bars.computeIfAbsent(worded, text -> create(text, part, stage));

			Runnable hide = () -> audience.hideBossBar(bar);
			audience.showBossBar(bar);
			stage.later(part.getDuration(), hide);

			return Outcome.shown(hide);
		};
	}

	private static net.kyori.adventure.bossbar.BossBar create(Component text, BossBar part, Stage stage) {
		net.kyori.adventure.bossbar.BossBar bar = net.kyori.adventure.bossbar.BossBar.bossBar(
				text,
				part.getProgress(),
				part.getColor(),
				part.getOverlay()
		);
		move(bar, part, stage);

		return bar;
	}

	// A bar whose progress moves goes from where it shows to where it hides, in steps over its duration.
	private static void move(net.kyori.adventure.bossbar.BossBar bar, BossBar part, Stage stage) {
		Float to = part.getProgressTo();
		if (to == null || to == part.getProgress()) return;

		long steps = Math.max(1, part.getDuration().toMillis() / PROGRESS_STEP.toMillis());
		for (long step = 1; step <= steps; step++) {
			float progress = part.getProgress() + (to - part.getProgress()) * step / steps;
			stage.later(PROGRESS_STEP.multipliedBy(step), () -> bar.progress(progress));
		}
	}
}
