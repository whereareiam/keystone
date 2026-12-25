package me.whereareiam.keystone.common.console;

import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.render.TextRenderer;
import me.whereareiam.keystone.model.Banner;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * Writes texts for the console to the plugin's log, with ANSI colours: the texts of each part, a title with its
 * subtitle, and nothing for an empty text or a part without one, such as a sound.
 */
@RequiredArgsConstructor
public final class ConsoleWriter {
	private final TextRenderer renderer;
	private final Parts parts;
	private final Platform platform;
	private final AnsiSerializer ansi = new AnsiSerializer();

	/**
	 * Writes a display.
	 *
	 * @param console the console the display was sent to
	 * @param display the display with its values
	 */
	public void write(@NotNull Recipient console, @NotNull Display display) {
		TextRenderer.Rendering rendering = renderer.start(display.getValues(), display.about().orElse(null));
		for (Part part : display.getParts()) {
			if (!part.getCondition().holds(console)) continue;

			PartKind<?, ?> kind = parts.of(part);
			Display.Frame frame = kind.framed() ? display.frame().orElse(null) : null;
			for (Content text : texts(kind, part)) {
				String line = ansi.serialize(rendering.render(text, Map.of(), frame, console));
				if (!line.isEmpty()) log(line);
			}
		}
	}

	/**
	 * Writes a banner between empty lines.
	 *
	 * @param banner the banner
	 */
	public void print(@NotNull Banner banner) {
		Recipient console = platform.console();

		platform.log("");
		for (Content line : banner.getLines()) log(ansi.serialize(renderer.render(line, banner.getValues(), null, console)));
		platform.log("");
	}

	private void log(String text) {
		for (String line : text.split("\n", -1)) platform.log(line);
	}

	private static <P extends Part> List<Content> texts(PartKind<P, ?> kind, Part part) {
		return kind.texts(kind.part().cast(part));
	}
}
