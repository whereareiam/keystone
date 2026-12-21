package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.databind.module.SimpleModule;
import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.common.part.DefaultParts;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Content;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Keystone's Jackson module for Configura: reads and writes a {@link Content} as one string and a {@link Display}
 * as a map of parts, or as one string for the chat alone, so a plugin's config models hold them as fields.
 * <pre>{@code
 * Configura configura = Configura.builder()
 *         .format(Format.YAML)
 *         .module(new KeystoneModule())
 *         .build();
 *
 * public class Announcement {
 *     public Display welcome = Display.chat(Content.of("<gold>Welcome to the server!"));
 *     public Display vote = Display.chat(Content.of("{@chirper.vote}"));
 * }
 * }</pre>
 * <pre>{@code
 * welcome: "<gold>Welcome to the server!"
 * vote:
 *   chat: "{@chirper.vote}"
 *   actionbar: "<green>/vote"
 *   title: { title: "<gold>Vote", subtitle: "<gray>for rewards", times: { in: 10, stay: 60, out: 10 } }
 *   bossbar: { text: "<green>/vote", color: green, overlay: progress, progress: 1.0, seconds: 10 }
 *   sound: { name: block.note_block.pling, source: master, volume: 1, pitch: 1.2 }
 * }</pre>
 * A field says only the parts it shows. Times of a title are in ticks, a boss bar's duration in seconds. A text
 * may reference translated messages with {@code {@key}}; check it with {@code semantica.check(content)} after
 * loading.
 */
public final class KeystoneModule extends SimpleModule {
	/**
	 * Creates the module.
	 */
	public KeystoneModule() {
		this(Conditions.NONE);
	}

	/**
	 * Creates the module, reading the {@code requires} of a display's parts with conditions, such as Conditia's.
	 *
	 * @param conditions read the {@code requires} of a display's parts
	 */
	public KeystoneModule(@NotNull Conditions conditions) {
		this(conditions, new DefaultParts());
	}

	/**
	 * Creates the module for displays that may have parts of added kinds, such as a dialog.
	 *
	 * @param conditions read the {@code requires} of a display's parts
	 * @param parts      the kinds of parts, such as those of the plugin's messenger: {@code messenger.parts()}
	 */
	public KeystoneModule(@NotNull Conditions conditions, @NotNull Parts parts) {
		super("Keystone");

		DisplayFormat format = new DisplayFormat(Objects.requireNonNull(parts, "parts"), Objects.requireNonNull(conditions, "conditions"));

		addSerializer(Content.class, new ContentSerializer());
		addDeserializer(Content.class, new ContentDeserializer());
		addSerializer(Display.class, new DisplaySerializer(format));
		addDeserializer(Display.class, new DisplayDeserializer(format));
	}
}
