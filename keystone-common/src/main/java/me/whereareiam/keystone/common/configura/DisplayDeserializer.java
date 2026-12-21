package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonStreamContext;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import me.whereareiam.keystone.model.Display;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads a {@link Display} as its {@link DisplayDocument}.
 */
final class DisplayDeserializer extends StdDeserializer<Display> {
	private final DisplayFormat format;

	DisplayDeserializer(DisplayFormat format) {
		super(Display.class);
		this.format = format;
	}

	@Override
	public Display deserialize(JsonParser parser, DeserializationContext context) throws IOException {
		String path = path(parser.getParsingContext());
		DisplayDocument document = context.readValue(parser, DisplayDocument.class);

		try {
			return format.read(document, path, parser.getCodec());
		} catch (IllegalArgumentException exception) {
			return context.reportInputMismatch(Display.class, exception.getMessage());
		}
	}

	// Where the display is written, such as announcements[0].display, to name in a failure.
	private static String path(JsonStreamContext context) {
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
