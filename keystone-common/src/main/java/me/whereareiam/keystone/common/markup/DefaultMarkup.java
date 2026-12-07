package me.whereareiam.keystone.common.markup;

import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Markup;
import me.whereareiam.keystone.common.markup.legacy.LegacyCodeConverter;
import me.whereareiam.keystone.common.markup.legacy.LegacyInput;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.type.LegacyCode;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Reads player text with a tag policy, after turning the legacy codes a filter accepts into tags, as the platform's
 * own text.
 *
 * @param <T> the platform's text type
 */
@RequiredArgsConstructor
public final class DefaultMarkup<T> implements Markup<T> {
	private static final LegacyCodeConverter CONVERTER = new LegacyCodeConverter();
	private static final Predicate<LegacyCode> NONE = code -> false;

	private final AdventureFormat format;
	private final PlatformText<T> text;
	private final TagPolicy policy;
	private final Predicate<? super LegacyCode> legacyCodes;

	/**
	 * Creates a markup that reads no legacy codes.
	 *
	 * @param format the platform's Adventure format
	 * @param text   the platform's own text type
	 * @param policy the tags players may use
	 */
	public DefaultMarkup(@NotNull AdventureFormat format, @NotNull PlatformText<T> text, @NotNull TagPolicy policy) {
		this(format, text, policy, NONE);
	}

	@Override
	public @NotNull T read(@NotNull String typed) {
		String read = legacyCodes == NONE ? typed : CONVERTER.toMiniMessage(typed, LegacyInput.MINIMESSAGE, legacyCodes);
		return text.toPlatform(format.read(policy, read));
	}

	@Override
	public @NotNull Markup<T> legacyCodes(@NotNull Predicate<? super LegacyCode> allowed) {
		return new DefaultMarkup<>(format, text, policy, Objects.requireNonNull(allowed, "allowed"));
	}
}
