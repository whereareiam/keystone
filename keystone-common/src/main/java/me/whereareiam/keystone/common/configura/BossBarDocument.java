package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import me.whereareiam.keystone.type.part.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Map;

/**
 * A boss bar as written: its text alone, or a map with {@code text}, {@code color}, {@code overlay},
 * {@code progress}, {@code seconds} and {@code requires}. Settings left out keep a boss bar's defaults. Its
 * {@code progress} is a number it stays at, or {@code {from, to}} it moves between while it is shown.
 * <pre>{@code
 * bossbar: { text: "<green>/vote", color: green, seconds: 10, progress: { from: 1, to: 0 } }
 * }</pre>
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"text", "color", "overlay", "progress", "seconds", "requires"})
@Builder(access = AccessLevel.PRIVATE)
public final class BossBarDocument {
	private static final BossBar DEFAULTS = BossBar.of(me.whereareiam.semantica.Content.of(""));

	private final @Nullable PartText text;
	@JsonIgnore
	private final @Nullable Color color;
	@JsonIgnore
	private final @Nullable Overlay overlay;
	private final @Nullable Progress progress;
	private final @Nullable Double seconds;
	private final @Nullable JsonNode requires;

	@JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
	static @NotNull BossBarDocument read(
			@JsonProperty("text") @Nullable PartText text,
			@JsonProperty("color") @Nullable String color,
			@JsonProperty("overlay") @Nullable String overlay,
			@JsonProperty("progress") @Nullable Progress progress,
			@JsonProperty("seconds") @Nullable Double seconds,
			@JsonProperty("requires") @Nullable JsonNode requires
	) {
		return builder()
				.text(text)
				.color(color == null ? null : Names.of(color, Color.NAMES))
				.overlay(overlay == null ? null : Names.of(overlay, Overlay.NAMES))
				.progress(progress)
				.seconds(seconds)
				.requires(requires)
				.build();
	}

	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	static @NotNull BossBarDocument written(@NotNull String text) {
		return builder().text(PartText.written(text)).build();
	}

	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	static @NotNull BossBarDocument shown(boolean shown) {
		return builder().text(PartText.shown(shown)).build();
	}

	static @NotNull BossBarDocument of(@NotNull BossBar bar) {
		return builder()
				.text(PartText.of(bar.getText()))
				.color(bar.getColor() == DEFAULTS.getColor() ? null : bar.getColor())
				.overlay(bar.getOverlay() == DEFAULTS.getOverlay() ? null : bar.getOverlay())
				.progress(Progress.of(bar))
				.seconds(bar.getDuration().equals(DEFAULTS.getDuration()) ? null : bar.getDuration().toMillis() / 1000D)
				.requires(WrittenCondition.of(bar.getCondition()))
				.build();
	}

	@JsonProperty("color")
	@Nullable String colorName() {
		return color == null ? null : Color.NAMES.key(color);
	}

	@JsonProperty("overlay")
	@Nullable String overlayName() {
		return overlay == null ? null : Overlay.NAMES.key(overlay);
	}

	@JsonAnySetter
	void unknown(String name, JsonNode value) {
		throw new IllegalArgumentException("unknown field " + name + "; a boss bar has text, color, overlay, progress, seconds and requires");
	}

	@Nullable BossBar toPart(@Nullable String key) {
		if (text != null && !text.isShown()) return null;

		BossBar.BossBarBuilder bar = BossBar.builder().text(PartText.content(text, key, "a boss bar"));
		if (color != null) bar.color(color);
		if (overlay != null) bar.overlay(overlay);
		if (progress != null) bar.progress(progress.from()).progressTo(progress.to());
		if (seconds != null) bar.duration(Duration.ofMillis(Math.round(seconds * 1000D)));

		return bar.build();
	}

	/**
	 * How full a boss bar is: a number it stays at, or {@code {from, to}} it moves between while it is shown.
	 *
	 * @param from how full it is when it shows
	 * @param to   how full it is when it hides, or {@code null} to stay
	 */
	record Progress(float from, @Nullable Float to) {
		static @NotNull Progress fixed(float progress) {
			return new Progress(progress, null);
		}

		/**
		 * Reads a number, or a map of {@code from} and {@code to}.
		 */
		@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
		static @NotNull Progress read(@NotNull JsonNode written) {
			if (written.isNumber()) return fixed(written.floatValue());
			if (written.isObject() && written.path("from").isNumber() && written.path("to").isNumber() && written.size() == 2)
				return new Progress(written.get("from").floatValue(), written.get("to").floatValue());

			throw new IllegalArgumentException("a boss bar's progress is a number, or from and to: " + written);
		}

		static @Nullable Progress of(@NotNull BossBar bar) {
			if (bar.getProgressTo() != null) return new Progress(bar.getProgress(), bar.getProgressTo());

			return bar.getProgress() == DEFAULTS.getProgress() ? null : fixed(bar.getProgress());
		}

		@JsonValue
		Object written() {
			return to == null ? (Object) from : Map.of("from", from, "to", to);
		}
	}
}
