package me.whereareiam.keystone.common.delivery;

import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.console.ConsoleWriter;
import me.whereareiam.keystone.common.render.TextRenderer;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows a display to recipients: the console gets it in the plugin's log, held players get it later, and everyone
 * else is shown each part by its kind.
 */
@RequiredArgsConstructor
public final class Delivery {
	private final TextRenderer renderer;
	private final Parts parts;
	private final Holding holding;
	private final ConsoleWriter console;
	private final Platform platform;

	/**
	 * Sends a display to recipients, holding it for those the rule holds.
	 *
	 * @param recipients the recipients
	 * @param display    the display with its values
	 * @return what it shows
	 * @throws IllegalArgumentException when no kind shows one of its parts; nobody is shown anything then
	 */
	public @NotNull Showing send(@NotNull List<Recipient> recipients, @NotNull Display display) {
		display.getParts().forEach(parts::of);

		Sending sending = new Sending(display);
		if (display.isEmpty()) return sending.showing();

		List<Recipient> shown = new ArrayList<>(recipients.size());
		for (Recipient recipient : recipients) {
			if (recipient.isConsole()) {
				console.write(recipient, display);
				continue;
			}

			if (!holding.hold(recipient, sending)) shown.add(recipient);
		}

		show(shown, sending, display.getParts());

		return sending.showing();
	}

	/**
	 * Shows a recipient what the rule held for them, without asking it again. A send closed meanwhile is not shown.
	 *
	 * @param recipient the recipient
	 */
	public void release(@NotNull Recipient recipient) {
		recipient.uniqueId().map(holding::release).orElse(List.of()).stream()
				.filter(sending -> !sending.showing().isClosed())
				.forEach(sending -> show(List.of(recipient), sending, present(sending.display().getParts())));
	}

	/**
	 * Shows a recipient the parts they could not see before; those they still cannot see keep waiting. A part
	 * that stays is shown although its send was closed meanwhile.
	 *
	 * @param recipient the recipient
	 */
	public void retry(@NotNull Recipient recipient) {
		recipient.uniqueId().map(holding::retry).orElse(List.of())
				.forEach(waiting -> show(List.of(recipient), waiting.sending(), present(List.of(waiting.part()))));
	}

	/**
	 * Drops what is kept for a recipient.
	 *
	 * @param recipient the recipient
	 */
	public void discard(@NotNull Recipient recipient) {
		recipient.uniqueId().ifPresent(holding::discard);
	}

	private void show(List<Recipient> recipients, Sending sending, List<Part> shown) {
		if (recipients.isEmpty()) return;

		Display display = sending.display();
		TextRenderer.Rendering rendering = renderer.start(display.getValues(), display.about().orElse(null));
		PartDelivery delivery = new PartDelivery(parts, holding, platform, sending, rendering);
		for (Part part : shown) delivery.show(part, recipients);
	}

	// A kind taken away while a part of it was kept has nobody left to show the part.
	private List<Part> present(List<Part> kept) {
		List<PartKind<?, ?>> kinds = parts.kinds();

		return kept.stream().filter(part -> kinds.stream().anyMatch(kind -> kind.part().isInstance(part))).toList();
	}
}
