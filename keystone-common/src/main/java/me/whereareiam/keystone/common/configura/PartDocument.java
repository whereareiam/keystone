package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/**
 * A part of any kind as written: what its kind binds, and beside it the {@code requires} every kind may have. A part
 * written as one value has it as {@code text} beside {@code requires}.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class PartDocument {
	private static final String TEXT = "text";
	private static final String REQUIRES = "requires";

	private final JsonNode body;
	private final @Nullable JsonNode requires;

	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	static @NotNull PartDocument read(@NotNull JsonNode written) {
		if (!(written instanceof ObjectNode map) || !map.has(REQUIRES)) return new PartDocument(written, null);

		ObjectNode body = map.deepCopy();
		JsonNode requires = body.remove(REQUIRES);

		return new PartDocument(body, requires.isNull() ? null : requires);
	}

	static @NotNull PartDocument of(@NotNull JsonNode body, @Nullable JsonNode requires) {
		return new PartDocument(body, requires);
	}

	/**
	 * Returns who sees the part, as written.
	 *
	 * @return the list, or {@code null} for everyone
	 */
	@Nullable JsonNode requires() {
		return requires;
	}

	/**
	 * Binds what the part's kind reads.
	 *
	 * @param type  the class the kind writes its parts as
	 * @param codec binds it
	 * @param <D>   the class
	 * @return the document
	 * @throws IOException when it is not written as the class says
	 */
	<D> @NotNull D bind(@NotNull Class<D> type, @NotNull ObjectCodec codec) throws IOException {
		boolean beside = requires != null && isValue(type) && body.has(TEXT);

		return codec.treeToValue(beside ? body.get(TEXT) : body, type);
	}

	@JsonValue
	@NotNull JsonNode written() {
		if (requires == null) return body;

		ObjectNode map = body instanceof ObjectNode object ? object.deepCopy() : JsonNodeFactory.instance.objectNode().set(TEXT, body);
		map.set(REQUIRES, requires);

		return map;
	}

	// A plain value has no map of its own to stand in beside requires.
	private static boolean isValue(Class<?> type) {
		return type == String.class || type == Boolean.class || type.isEnum() || Number.class.isAssignableFrom(type);
	}
}
