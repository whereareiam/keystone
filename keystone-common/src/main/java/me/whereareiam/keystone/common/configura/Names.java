package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.core.JsonStreamContext;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.kyori.adventure.util.Index;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads the name of one of Adventure's enums as written in a config, such as {@code red} or {@code master}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Names {
	static <E extends Enum<E>> @NotNull E of(@NotNull String written, @NotNull Index<String, E> names) {
		E value = names.value(written.toLowerCase(Locale.ROOT));
		if (value == null) throw new IllegalArgumentException(written + " is none of " + names.keys());

		return value;
	}

	/**
	 * Returns where a value is written, such as {@code announcements[0].display}, to name in a failure.
	 *
	 * @param context the parser's context at the value
	 * @return the path, empty at the root
	 */
	static @NotNull String path(@NotNull JsonStreamContext context) {
		StringBuilder path = new StringBuilder();
		List<JsonStreamContext> chain = new ArrayList<>();
		for (JsonStreamContext at = context; at != null && !at.inRoot(); at = at.getParent()) chain.addFirst(at);

		for (JsonStreamContext at : chain) {
			if (at.inArray()) path.append('[').append(Math.max(0, at.getCurrentIndex())).append(']');
			else if (at.getCurrentName() != null) path.append(path.isEmpty() ? "" : ".").append(at.getCurrentName());
		}

		return path.toString();
	}
}
