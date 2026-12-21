package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.node.TextNode;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.common.part.ChatKind;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A display as written: a string for the chat alone, or a map of its parts by the name of their kind, such as chat,
 * action bar, title, boss bar and sound. {@link DisplayFormat} turns it into a display.
 */
@NoArgsConstructor
public final class DisplayDocument {
	private final Map<String, PartDocument> parts = new LinkedHashMap<>();

	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	static @NotNull DisplayDocument written(@NotNull String chat) {
		DisplayDocument document = new DisplayDocument();
		document.put(ChatKind.NAME, PartDocument.read(TextNode.valueOf(chat)));

		return document;
	}

	/**
	 * Returns the parts as written, by the name of their kind.
	 *
	 * @return the parts
	 */
	@JsonAnyGetter
	@NotNull Map<String, PartDocument> parts() {
		return parts;
	}

	// A name without a value is a part not written.
	@JsonAnySetter
	void put(@NotNull String name, @Nullable PartDocument part) {
		if (part != null) parts.put(name, part);
	}
}
