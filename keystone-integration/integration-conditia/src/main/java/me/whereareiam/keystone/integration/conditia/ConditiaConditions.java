package me.whereareiam.keystone.integration.conditia;

import com.fasterxml.jackson.databind.JsonNode;
import me.whereareiam.conditia.Place;
import me.whereareiam.conditia.adapter.configura.ConditiaFeature;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.model.Part;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.keystone.Condition;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.configura.Conditions;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Reads the {@code requires} of a display's parts with the plugin's Conditia: a part is shown to a recipient whose
 * subject meets the list, and to no recipient that has none, such as the console.
 * <pre>{@code
 * Conditions requires = ConditiaConditions.of(conditions, RECIPIENT, recipient -> recipient.uniqueId().flatMap(players::find));
 *
 * PaperKeystone.messenger(plugin).semantica(semantica).conditions(requires).build();
 * Configura configura = Configura.builder().module(new KeystoneModule(requires)).build();
 * }</pre>
 * A part's conditions see the recipient alone; conditions about two players, such as {@code nearby}, belong to the
 * plugin's own lists.
 *
 * @param <P> the type of the plugin's subject, such as its player
 */
public final class ConditiaConditions<P> implements Conditions {
	private final me.whereareiam.conditia.Conditions conditions;
	private final Part<P> part;
	private final Function<Recipient, Optional<? extends P>> subject;

	private ConditiaConditions(
			me.whereareiam.conditia.Conditions conditions,
			Part<P> part,
			Function<Recipient, Optional<? extends P>> subject
	) {
		this.conditions = conditions;
		this.part = part;
		this.subject = subject;
	}

	/**
	 * Reads the {@code requires} of parts with Conditia.
	 *
	 * @param conditions the plugin's Conditia, which knows its condition types
	 * @param part       the part a recipient is to the lists, such as the plugin's {@code recipient}
	 * @param subject    who a recipient is in the plugin's conditions, empty for a recipient that is none, such as
	 *                   the console
	 * @param <P>        the type of the plugin's subject
	 * @return the conditions
	 */
	public static <P> @NotNull ConditiaConditions<P> of(
			@NotNull me.whereareiam.conditia.Conditions conditions,
			@NotNull Part<P> part,
			@NotNull Function<Recipient, Optional<? extends P>> subject
	) {
		return new ConditiaConditions<>(
				Objects.requireNonNull(conditions, "conditions"),
				Objects.requireNonNull(part, "part"),
				Objects.requireNonNull(subject, "subject")
		);
	}

	@Override
	public @NotNull Condition read(@NotNull String path, @NotNull JsonNode requires) {
		Place place;
		try {
			place = conditions.place(path, ConditiaFeature.requirements(requires), part);
		} catch (ConditionException exception) {
			throw new IllegalArgumentException(exception.getMessage(), exception);
		}

		return new Condition() {
			@Override
			public boolean holds(@NotNull Recipient recipient) {
				return subject.apply(recipient)
						.map(found -> place.check(Situation.of(part, (P) found)).passed())
						.orElse(false);
			}

			@Override
			public void close() {
				place.close();
			}
		};
	}
}
