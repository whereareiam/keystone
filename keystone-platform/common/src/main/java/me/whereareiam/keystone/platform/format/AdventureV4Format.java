package me.whereareiam.keystone.platform.format;

import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.semantica.Authority;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.format.adventure.Palette;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import me.whereareiam.semantica.format.adventure.v4.AdventureAuthority;
import me.whereareiam.semantica.format.adventure.v4.AdventureRenderer;
import me.whereareiam.semantica.format.adventure.v4.AdventureTags;
import me.whereareiam.semantica.format.adventure.v4.ComponentValue;
import me.whereareiam.semantica.format.adventure.v4.Rendering;
import me.whereareiam.semantica.message.ResolvedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

/**
 * Semantica's format for Adventure 4, {@code format-adventure-v4}. It keeps one renderer per tag policy and
 * palette, and one reader per tag policy.
 */
public final class AdventureV4Format implements AdventureFormat {
	private final Map<Looks, AdventureRenderer> renderers = new ConcurrentHashMap<>();
	private final Map<TagPolicy, MiniMessage> readers = new ConcurrentHashMap<>();

	@Override
	public @NotNull Component render(
			@NotNull TagPolicy policy,
			@NotNull Palette palette,
			@NotNull ResolvedMessage message,
			@NotNull UnaryOperator<String> text,
			@NotNull List<TagResolver> tags
	) {
		Rendering rendering = Rendering.builder()
				.text(text)
				.tags(tags.toArray(TagResolver[]::new))
				.build();

		return renderers.computeIfAbsent(new Looks(policy, palette), Looks::renderer).render(message, rendering);
	}

	@Override
	public @NotNull Authority authority() {
		return AdventureAuthority.global();
	}

	@Override
	public @NotNull Value component(@NotNull Component component) {
		return ComponentValue.of(component);
	}

	@Override
	public @NotNull Component read(@NotNull TagPolicy policy, @NotNull String text) {
		return readers.computeIfAbsent(policy, AdventureV4Format::reader).deserialize(text);
	}

	private static MiniMessage reader(TagPolicy policy) {
		return MiniMessage.builder()
				.tags(AdventureTags.INSTANCE.resolver(policy))
				.build();
	}

	private record Looks(TagPolicy policy, Palette palette) {
		private AdventureRenderer renderer() {
			return AdventureRenderer.following(policy, palette);
		}
	}
}
