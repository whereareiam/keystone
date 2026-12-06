package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.databind.JsonNode;
import me.whereareiam.keystone.Condition;
import org.jetbrains.annotations.NotNull;

/**
 * Makes the {@link Condition} of a part from the {@code requires} it is written with, such as through Conditia's
 * integration. Keystone knows no conditions of its own: a messenger or {@link KeystoneModule} built without conditions
 * refuses a part that has {@code requires}.
 * <pre>{@code
 * PaperKeystone.messenger(plugin)
 *         .semantica(semantica)
 *         .conditions(ConditiaConditions.of(conditions, part, recipient -> player(recipient)))
 *         .build();
 * }</pre>
 */
@FunctionalInterface
public interface Conditions {
	/**
	 * Reads a part's {@code requires}.
	 *
	 * @param path     where it is written, such as {@code announcements[0].display.bossbar.requires}, to name in a
	 *                 failure
	 * @param requires the list as written
	 * @return the condition
	 * @throws IllegalArgumentException when the list cannot be read; the message names what is wrong
	 */
	@NotNull Condition read(@NotNull String path, @NotNull JsonNode requires);

	/**
	 * The conditions of a messenger or module built without any: a part with {@code requires} is refused.
	 */
	Conditions NONE = (path, requires) -> {
		throw new IllegalArgumentException(path + ": a part says who sees it, but no conditions are installed to read it");
	};
}
