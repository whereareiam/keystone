package me.whereareiam.keystone.common.part;

import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.common.part.bossbar.BossBarKind;
import me.whereareiam.keystone.common.part.sound.SoundKind;
import me.whereareiam.keystone.common.part.title.TitleKind;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * The kinds of parts of a messenger: Keystone's own, which are always there, and those its plugin and addons add.
 */
public final class DefaultParts implements Parts {
	private static final List<PartKind<?, ?>> OWN = List.of(
			new ChatKind(),
			new ActionBarKind(),
			new TitleKind(),
			new BossBarKind(),
			new SoundKind()
	);

	private final Map<String, List<PartKind<?, ?>>> added = new LinkedHashMap<>();
	private volatile List<PartKind<?, ?>> kinds = OWN;

	@Override
	public synchronized void add(@NotNull String owner, @NotNull PartKind<?, ?> kind) {
		Objects.requireNonNull(owner, "owner");
		for (PartKind<?, ?> present : kinds) {
			if (present.name().equals(kind.name())) throw new IllegalArgumentException("There is a kind of part named " + kind.name() + " already");
			if (overlap(present.part(), kind.part()))
				throw new IllegalArgumentException("The kind " + present.name() + " shows parts of " + kind.part().getName() + " already");
		}

		added.computeIfAbsent(owner, ignored -> new ArrayList<>()).add(kind);
		merge();
	}

	@Override
	public synchronized void remove(@NotNull String owner) {
		added.remove(owner);
		merge();
	}

	@Override
	public @NotNull List<PartKind<?, ?>> kinds() {
		return kinds;
	}

	@Override
	public @NotNull PartKind<?, ?> of(@NotNull Part part) {
		for (PartKind<?, ?> kind : kinds)
			if (kind.part().isInstance(part)) return kind;

		throw new IllegalArgumentException("No kind of part shows " + part.getClass().getName() + "; add it to the messenger's parts first");
	}

	private void merge() {
		kinds = Stream.concat(OWN.stream(), added.values().stream().flatMap(List::stream)).toList();
	}

	private static boolean overlap(Class<?> one, Class<?> other) {
		return one.isAssignableFrom(other) || other.isAssignableFrom(one);
	}
}
