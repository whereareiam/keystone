package me.whereareiam.keystone.common.fixture;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.keystone.Condition;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.semantica.Content;
import org.jetbrains.annotations.NotNull;

/**
 * A part an addon could bring: a text in a dialog that stays open until it is closed.
 */
@Getter
@ToString
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Dialog implements Part {
	private final String layout;
	private final Content text;
	private final Condition condition;

	public static @NotNull Dialog of(@NotNull String layout, @NotNull Content text) {
		return new Dialog(layout, text, Condition.always());
	}

	@Override
	public @NotNull Dialog when(@NotNull Condition condition) {
		return new Dialog(layout, text, condition);
	}
}
