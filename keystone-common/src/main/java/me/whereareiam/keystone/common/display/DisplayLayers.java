package me.whereareiam.keystone.common.display;

import me.whereareiam.keystone.Displays;
import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.common.configura.Conditions;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The display files of a messenger by owner, merged into one lookup by message key; the file added last wins a key
 * several files list.
 */
public final class DisplayLayers implements Displays {
	private final Parts parts;
	private final DisplayFile reader;
	private final Map<String, Path> files = new LinkedHashMap<>();
	private final Map<String, Map<String, Display>> layers = new LinkedHashMap<>();
	private volatile Map<String, Display> entries = Map.of();

	/**
	 * Creates the display files of a messenger.
	 *
	 * @param parts      the kinds of parts the entries may have
	 * @param conditions read the {@code requires} of the entries' parts
	 */
	public DisplayLayers(@NotNull Parts parts, @NotNull Conditions conditions) {
		this.parts = Objects.requireNonNull(parts, "parts");
		this.reader = new DisplayFile(parts, Objects.requireNonNull(conditions, "conditions"));
	}

	@Override
	public synchronized void add(@NotNull String owner, @NotNull Path file) {
		Objects.requireNonNull(owner, "owner");
		Map<String, Display> read = reader.read(Objects.requireNonNull(file, "file"));

		files.remove(owner);
		close(layers.remove(owner));
		files.put(owner, file);
		layers.put(owner, read);
		merge();
	}

	@Override
	public synchronized void remove(@NotNull String owner) {
		files.remove(owner);
		close(layers.remove(owner));
		merge();
	}

	@Override
	public synchronized void reload() {
		Map<String, Map<String, Display>> read = new LinkedHashMap<>();
		files.forEach((owner, file) -> read.put(owner, reader.read(file)));

		layers.values().forEach(DisplayLayers::close);
		layers.clear();
		layers.putAll(read);
		merge();
	}

	/**
	 * Returns the display of a translated message, with the message's values.
	 *
	 * @param message the message
	 * @return its entry, or the place its kind belongs in when no file lists it
	 */
	public @NotNull Display of(@NotNull Message message) {
		Display display = entries.get(message.getKey());
		if (display == null) display = place(message);

		return display.framed(message).with(message.getValues());
	}

	private Display place(Message message) {
		Content text = Content.of(Message.of(message.getKey()));

		return Display.of(parts.kinds().stream()
				.flatMap(kind -> kind.place(message.getKind(), text).stream())
				.toList());
	}

	// The conditions a file's parts bound go with the file.
	private static void close(@Nullable Map<String, Display> layer) {
		if (layer != null) layer.values().forEach(Display::close);
	}

	private void merge() {
		Map<String, Display> merged = new HashMap<>();
		layers.values().forEach(merged::putAll);

		entries = Map.copyOf(merged);
	}
}
