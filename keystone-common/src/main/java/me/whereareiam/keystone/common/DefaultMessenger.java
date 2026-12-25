package me.whereareiam.keystone.common;

import lombok.Getter;
import lombok.experimental.Accessors;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.common.console.ConsoleWriter;
import me.whereareiam.keystone.common.delivery.Delivery;
import me.whereareiam.keystone.common.delivery.Holding;
import me.whereareiam.keystone.common.display.DisplayLayers;
import me.whereareiam.keystone.common.render.AdventureValue;
import me.whereareiam.keystone.common.part.DefaultParts;
import me.whereareiam.keystone.common.render.Frames;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.common.render.TextRenderer;
import me.whereareiam.keystone.model.Banner;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * The messenger: turns the plugin's senders into recipients and hands each text to the delivery. Texts it words leave
 * as the platform's own text, and the platform's texts a display carries come in through it.
 *
 * @param <S> the plugin's sender type
 * @param <T> the platform's text type
 */
@Accessors(fluent = true)
public final class DefaultMessenger<S, T> implements Messenger<S, T> {
	private final Function<? super S, ? extends Recipient> recipients;
	private final PlatformText<T> text;
	private final TextRenderer renderer;
	private final ConsoleWriter console;
	private final Delivery delivery;

	@Getter
	private final DefaultParts parts;
	@Getter
	private final DisplayLayers displays;

	/**
	 * Creates the messenger.
	 *
	 * @param platform   the platform it runs on
	 * @param text       the platform's own text type
	 * @param recipients returns the recipient of each of the plugin's senders
	 * @param options    the plugin's choices
	 */
	public DefaultMessenger(
			@NotNull Platform platform,
			@NotNull PlatformText<T> text,
			@NotNull Function<? super S, ? extends Recipient> recipients,
			@NotNull MessengerOptions options
	) {
		Frames.install(options.getSemantica());
		TextRenderer renderer = new TextRenderer(options);

		this.recipients = Objects.requireNonNull(recipients, "recipients");
		this.text = Objects.requireNonNull(text, "text");
		this.parts = new DefaultParts();
		this.displays = new DisplayLayers(parts, options.getConditions());
		this.renderer = renderer;
		this.console = new ConsoleWriter(renderer, parts, platform);
		this.delivery = new Delivery(renderer, parts, new Holding(options.getHold()), console, platform);
	}

	@Override
	public @NotNull Showing send(@NotNull S sender, @NotNull Message message) {
		return delivery.send(List.of(recipient(sender)), displays.of(message));
	}

	@Override
	public @NotNull Showing send(@NotNull Iterable<? extends S> senders, @NotNull Message message) {
		return delivery.send(recipients(senders), displays.of(message));
	}

	@Override
	public @NotNull Showing send(@NotNull S sender, @NotNull Display display) {
		return delivery.send(List.of(recipient(sender)), display);
	}

	@Override
	public @NotNull Showing send(@NotNull Iterable<? extends S> senders, @NotNull Display display) {
		return delivery.send(recipients(senders), display);
	}

	@Override
	public @NotNull T word(@NotNull Recipient recipient, @NotNull Message message) {
		Objects.requireNonNull(recipient, "recipient");

		Display.Frame frame = Display.none().framed(message).frame().orElse(null);
		return text.toPlatform(renderer.start(message.getValues(), null)
				.render(Content.of(Message.of(message.getKey())), Map.of(), frame, recipient));
	}

	@Override
	public @NotNull T word(@NotNull Recipient recipient, @NotNull Display display) {
		Objects.requireNonNull(recipient, "recipient");

		TextRenderer.Rendering rendering = renderer.start(display.getValues(), display.about().orElse(null));
		Display.Frame frame = display.frame().orElse(null);
		List<Component> chats = new ArrayList<>();
		for (Part part : display.getParts())
			if (part instanceof Chat chat && chat.getCondition().holds(recipient)) chats.add(rendering.render(chat.getText(), Map.of(), frame, recipient));

		return text.toPlatform(Component.join(JoinConfiguration.newlines(), chats));
	}

	@Override
	public @NotNull Value value(@NotNull T text) {
		return new AdventureValue(this.text.toAdventure(Objects.requireNonNull(text, "text")));
	}

	@Override
	public @NotNull Display display(@NotNull Message message) {
		return displays.of(message);
	}

	@Override
	public void print(@NotNull Banner banner) {
		console.print(banner);
	}

	@Override
	public void release(@NotNull S sender) {
		delivery.release(recipient(sender));
	}

	@Override
	public void retry(@NotNull S sender) {
		delivery.retry(recipient(sender));
	}

	@Override
	public void discard(@NotNull S sender) {
		delivery.discard(recipient(sender));
	}

	@Override
	public @NotNull Recipient recipient(@NotNull S sender) {
		return Objects.requireNonNull(recipients.apply(Objects.requireNonNull(sender, "sender")), "recipient");
	}

	private List<Recipient> recipients(Iterable<? extends S> senders) {
		List<Recipient> list = new ArrayList<>();
		for (S sender : senders) list.add(recipient(sender));

		return list;
	}
}
