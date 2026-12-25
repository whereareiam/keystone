package me.whereareiam.keystone.common.render;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Puts the frame of a message's kind around its text.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Frames {
	private static final String OWNER = "keystone";
	private static final FrameMessages MESSAGES = new GeneratedFrameMessages();

	/**
	 * Gives a Semantica Keystone's own frames, below every other text.
	 *
	 * @param semantica the plugin's Semantica
	 */
	public static void install(@NotNull Semantica semantica) {
		Configura configura = Configura.builder().format(Format.JSON).build();
		semantica.replace(OWNER, Layer.owned(OWNER, ClasspathSource.of(FrameMessages.class, configura), Layer.DEFAULTS));
	}

	/**
	 * Returns a text in its frame.
	 *
	 * @param frame the kind and topic of the message
	 * @param text  its rendered text
	 * @return the framed message, or {@code null} for a kind that has no frame, since its place says enough
	 */
	static @Nullable Message around(@NotNull Display.Frame frame, @NotNull Value text) {
		return switch (frame.kind()) {
			case ANSWER -> MESSAGES.answer(topic(frame), text);
			case NOTICE -> MESSAGES.notice(topic(frame), text);
			case WARNING -> MESSAGES.warning(topic(frame), text);
			case REFUSAL -> MESSAGES.refusal(topic(frame), text);
			case SHEET -> MESSAGES.sheet(text);
			case FAREWELL -> MESSAGES.farewell(text);
			case HINT, HEADING -> null;
		};
	}

	private static Message topic(Display.Frame frame) {
		return Message.of(Objects.requireNonNull(frame.topic(), "topic"));
	}
}
