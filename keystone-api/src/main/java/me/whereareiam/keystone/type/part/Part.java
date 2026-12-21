package me.whereareiam.keystone.type.part;

import me.whereareiam.keystone.Condition;
import org.jetbrains.annotations.NotNull;

/**
 * One way a text is shown: {@link Chat}, {@link ActionBar}, {@link Title}, {@link BossBar}, {@link Sound}, or a part
 * of a kind a plugin adds. A {@link me.whereareiam.keystone.model.Display} is a list of them; the {@link PartKind} of
 * its class reads, writes and shows a part. A part is immutable and equals another that says the same.
 * <pre>{@code
 * Display display = Display.of(
 *         Chat.of(Content.of("{@chirper.vote}")),
 *         BossBar.builder().text(Content.of("<green>/vote")).color(net.kyori.adventure.bossbar.BossBar.Color.GREEN).build());
 * }</pre>
 */
public interface Part {
	/**
	 * Returns who sees the part.
	 *
	 * @return the condition, {@link Condition#always()} unless the part says otherwise
	 */
	@NotNull Condition getCondition();

	/**
	 * Returns this part shown only to the recipients a condition holds for.
	 *
	 * @param condition the condition
	 * @return a new part
	 */
	@NotNull Part when(@NotNull Condition condition);
}
