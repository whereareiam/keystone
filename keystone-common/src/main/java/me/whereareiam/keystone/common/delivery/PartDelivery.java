package me.whereareiam.keystone.common.delivery;

import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Parts;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.render.TextRenderer;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.PartKind.Outcome;
import me.whereareiam.keystone.type.part.PartKind.Viewer;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Shows the parts of one send through their kinds and follows what became of each: it collects what can be taken
 * down, keeps what a recipient cannot see yet, and shows other parts in place of one a recipient cannot see at all.
 */
@RequiredArgsConstructor
final class PartDelivery {
	private final Parts parts;
	private final Holding holding;
	private final Platform platform;
	private final Sending sending;
	private final TextRenderer.Rendering rendering;

	/**
	 * Shows a part to the recipients its condition holds for.
	 *
	 * @param part       the part
	 * @param recipients the recipients
	 */
	void show(@NotNull Part part, @NotNull List<Recipient> recipients) {
		show(part, recipients, Set.of());
	}

	// The kinds tried before are those the part stands in for, so two kinds never stand in for each other in turn.
	private void show(Part part, List<Recipient> recipients, Set<PartKind<?, ?>> tried) {
		List<Recipient> addressed = recipients.stream().filter(recipient -> part.getCondition().holds(recipient)).toList();
		if (addressed.isEmpty()) return;

		PartKind<?, ?> kind = parts.of(part);
		if (sending.showing().isClosed() && !kind.staysWhenClosed()) return;

		Set<PartKind<?, ?>> trying = new HashSet<>(tried);
		trying.add(kind);

		List<Recipient> viewers = keepUnseen(kind, part, addressed);
		if (viewers.isEmpty()) return;

		Map<Part, List<Recipient>> instead = new LinkedHashMap<>();
		Function<Viewer, Outcome> show = start(kind, part);
		for (Recipient recipient : viewers) {
			switch (show.apply(viewer(kind, recipient))) {
				case Outcome.Shown shown -> {
					if (shown.close() != null) sending.showing().add(shown.close());
				}
				case Outcome.NotYet ignored -> await(kind, part, recipient);
				case Outcome.Unsupported unsupported -> {
					for (Part other : unsupported.instead())
						if (!isCovered(other, recipient, trying)) instead.computeIfAbsent(other, first -> new ArrayList<>()).add(recipient);
				}
			}
		}

		instead.forEach((other, others) -> show(other, others, trying));
	}

	// Keeps the part for those who cannot see its kind now and returns the others. The kind is not started for the
	// first, so nothing it does for a part, such as hiding a boss bar later, begins before they see it.
	private List<Recipient> keepUnseen(PartKind<?, ?> kind, Part part, List<Recipient> recipients) {
		List<Recipient> seeing = new ArrayList<>(recipients.size());
		for (Recipient recipient : recipients) {
			if (recipient.sees(kind)) seeing.add(recipient);
			else await(kind, part, recipient);
		}

		return seeing;
	}

	private void await(PartKind<?, ?> kind, Part part, Recipient recipient) {
		holding.await(recipient, new Waiting(sending, part, kind.staysWhenClosed()));
	}

	private boolean isCovered(Part other, Recipient recipient, Set<PartKind<?, ?>> tried) {
		PartKind<?, ?> kind = parts.of(other);
		if (tried.contains(kind)) return true;

		return sending.display().getParts().stream()
				.anyMatch(part -> kind.part().isInstance(part) && part.getCondition().holds(recipient));
	}

	private <P extends Part> Function<Viewer, Outcome> start(PartKind<P, ?> kind, Part part) {
		return kind.show(kind.part().cast(part), platform::later);
	}

	private Viewer viewer(PartKind<?, ?> kind, Recipient recipient) {
		return new RenderedViewer(recipient, rendering, kind.framed() ? sending.display().frame().orElse(null) : null);
	}

	private record RenderedViewer(
			@NotNull Recipient recipient,
			@NotNull TextRenderer.Rendering rendering,
			@Nullable Display.Frame frame
	) implements Viewer {
		@Override
		public @NotNull Component text(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
			return rendering.render(content, values, frame, recipient);
		}
	}
}
