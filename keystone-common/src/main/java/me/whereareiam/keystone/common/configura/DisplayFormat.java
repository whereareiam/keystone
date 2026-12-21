package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.util.TokenBuffer;
import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.common.part.ChatKind;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Turns a display as written into a display and back, each part through its kind.
 * <p>
 * In a display file's entry, a part may say {@code true} for the message's own text, a title or boss bar may leave
 * its text out for the same, and the chat shows the message's own text unless it says {@code false}.
 */
@RequiredArgsConstructor
public final class DisplayFormat {
	private final Parts parts;
	private final Conditions conditions;

	/**
	 * Returns the display a config's field holds.
	 *
	 * @param document the display as written
	 * @param path     where it is written, such as {@code announcements[0].display}
	 * @param codec    binds the documents of its parts
	 * @return the display
	 * @throws IOException              when a part is not written as its kind says
	 * @throws IllegalArgumentException when there is no such part, or a part says {@code true}, leaves its text out or
	 *                                  has {@code requires} the conditions cannot read
	 */
	public @NotNull Display read(@NotNull DisplayDocument document, @NotNull String path, @NotNull ObjectCodec codec) throws IOException {
		return Display.of(parts(document, null, path, codec));
	}

	/**
	 * Returns the display of a display file's entry.
	 *
	 * @param document the entry as written
	 * @param key      the message's key
	 * @param codec    binds the documents of its parts
	 * @return the display
	 * @throws IOException              when a part is not written as its kind says
	 * @throws IllegalArgumentException when there is no such part or a part cannot be read
	 */
	public @NotNull Display readEntry(@NotNull DisplayDocument document, @NotNull String key, @NotNull ObjectCodec codec) throws IOException {
		Message own = Message.of(key);
		List<Part> read = parts(document, own, key, codec);
		if (!document.parts().containsKey(ChatKind.NAME)) read.addFirst(Chat.of(Content.of(own)));

		return Display.of(read);
	}

	/**
	 * Returns how a display is written.
	 *
	 * @param display  the display
	 * @param codec    the codec of the config it is written to
	 * @param provider writes the documents of its parts
	 * @return the document, leaving out what equals a part's default
	 * @throws IOException when a part's document cannot be written
	 */
	@NotNull DisplayDocument write(@NotNull Display display, @NotNull ObjectCodec codec, @NotNull SerializerProvider provider) throws IOException {
		DisplayDocument document = new DisplayDocument();
		for (Part part : display.getParts()) {
			PartKind<?, ?> kind = parts.of(part);
			JsonNode body = body(kind, part, codec, provider);
			document.put(kind.name(), PartDocument.of(body, WrittenCondition.of(part.getCondition())));
		}

		return document;
	}

	private List<Part> parts(DisplayDocument document, @Nullable Message own, String path, ObjectCodec codec) throws IOException {
		refuseUnknown(document);

		List<Part> read = new ArrayList<>();
		for (PartKind<?, ?> kind : parts.kinds()) {
			PartDocument written = document.parts().get(kind.name());
			if (written != null) part(kind, written, own, codec).ifPresent(part -> read.add(when(part, written, path + "." + kind.name())));
		}

		return read;
	}

	private void refuseUnknown(DisplayDocument document) {
		List<String> names = parts.kinds().stream().map(PartKind::name).collect(Collectors.toList());
		for (String name : document.parts().keySet())
			if (!names.contains(name)) throw new IllegalArgumentException("no such part " + name + "; a display has " + String.join(", ", names));
	}

	private Part when(Part part, PartDocument written, String path) {
		JsonNode requires = written.requires();
		if (requires == null) return part;

		return part.when(new WrittenCondition(requires, conditions.read(path + ".requires", requires)));
	}

	private static <P extends Part, D> Optional<P> part(PartKind<P, D> kind, PartDocument written, @Nullable Message own, ObjectCodec codec) throws IOException {
		try {
			return kind.read(written.bind(kind.document(), codec), own);
		} catch (JsonProcessingException exception) {
			throw new IllegalArgumentException(kind.name() + ": " + exception.getOriginalMessage(), exception);
		}
	}

	private static <P extends Part, D> JsonNode body(PartKind<P, D> kind, Part part, ObjectCodec codec, SerializerProvider provider) throws IOException {
		try (TokenBuffer buffer = new TokenBuffer(codec, false)) {
			provider.defaultSerializeValue(kind.write(kind.part().cast(part)), buffer);

			return codec.readTree(buffer.asParser(codec));
		}
	}
}
