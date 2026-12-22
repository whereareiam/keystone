package me.whereareiam.keystone.platform.neoforge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.Markup;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.integration.Integration;
import me.whereareiam.keystone.common.markup.DefaultMarkup;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.integration.intercept.InterceptIntegration;
import me.whereareiam.keystone.platform.MessengerBuilder;
import me.whereareiam.semantica.Authority;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ClientInformation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Keystone on a NeoForge server, the dedicated one or the one inside a client. Texts reach command sources through
 * the adventure-platform-neoforge of the server's Minecraft version, which this line brings with its Adventure;
 * a player's client language is the one their client reports, and the console's lines go to the mod's logger.
 * When Intercept is loaded, the language a player chose in it comes first.
 * <p>
 * A messenger lives as long as the mod, like Cloud's command manager: the mod builds it when it is constructed, and
 * it sends while a server runs, to that server's command sources and console. The mod names the text it works in,
 * {@link NeoForgeText#GAME} or {@link NeoForgeText#ADVENTURE}: what a messenger words and a markup reads is that text,
 * and one a display carries is a {@linkplain Messenger#value(Object) value}.
 * <pre>{@code
 * public MyMod(IEventBus bus) {
 *     messenger = NeoForgeKeystone.messenger(NeoForgeText.GAME, LOGGER)
 *             .semantica(semantica)
 *             .build();
 * }
 *
 * messenger.send(context.getSource(), messages.reloaded());
 * messenger.send(player.createCommandSourceStack(), messages.welcome(player.getScoreboardName()));
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NeoForgeKeystone {
	/**
	 * Starts a messenger to command sources: players, the console and other senders of commands. A player is reached
	 * through {@code player.createCommandSourceStack()}.
	 *
	 * @param text   the text the mod works in
	 * @param logger the mod's logger
	 * @param <T>    the type of that text
	 * @return the builder
	 */
	public static <T> @NotNull Builder<CommandSourceStack, T> messenger(@NotNull NeoForgeText<T> text, @NotNull Logger logger) {
		NeoForgePlatform platform = platform(logger);
		return new Builder<>(platform, text.conversion(), platform::recipient);
	}

	/**
	 * Starts a messenger to the mod's own sender type, such as its own player.
	 *
	 * @param text       the text the mod works in
	 * @param logger     the mod's logger
	 * @param recipients returns the recipient of each of the mod's senders
	 * @param <S>        the mod's sender type
	 * @param <T>        the type of that text
	 * @return the builder
	 */
	public static <S, T> @NotNull Builder<S, T> messenger(
			@NotNull NeoForgeText<T> text,
			@NotNull Logger logger,
			@NotNull Function<? super S, ? extends Recipient> recipients
	) {
		return new Builder<>(platform(logger), text.conversion(), Objects.requireNonNull(recipients, "recipients"));
	}

	/**
	 * Returns the markup of text players write, with only the tags a policy allows.
	 *
	 * @param text   the text the mod works in
	 * @param policy the tags players may use
	 * @param <T>    the type of that text
	 * @return the markup, reading no legacy codes until {@link Markup#legacyCodes(java.util.function.Predicate)}
	 */
	public static <T> @NotNull Markup<T> markup(@NotNull NeoForgeText<T> text, @NotNull TagPolicy policy) {
		return new DefaultMarkup<>(NeoForgeFormat.create(), text.conversion(), Objects.requireNonNull(policy, "policy"));
	}

	/**
	 * Returns the authority of the server's Adventure {@code GlobalTranslator}, such as a network's translations plugin,
	 * for the plugin's Semantica: the network's texts then win over the plugin's own, which stay the fallback.
	 * <pre>{@code
	 * Semantica semantica = Semantica.builder()
	 *         .syntax(new IcuSyntax())
	 *         .layer(Layer.of(ClasspathSource.of(MyMessages.class, configura), Layer.DEFAULTS))
	 *         .authority(NeoForgeKeystone.authority())
	 *         .build();
	 * }</pre>
	 *
	 * @return Semantica's {@code AdventureAuthority} of the platform's Adventure
	 */
	public static @NotNull Authority authority() {
		return NeoForgeFormat.create().authority();
	}

	/**
	 * Returns the recipient of a player who is still logging in and has no command source yet, to word a text for
	 * them with {@link me.whereareiam.keystone.Messenger#word}, such as the reason they are refused. It has their id,
	 * name and client language, and no audience: a text is only worded for it, never shown.
	 * <pre>{@code
	 * Component reason = messenger.word(NeoForgeKeystone.recipient(profile, information), messages.refused());
	 * connection.disconnect(reason);
	 * }</pre>
	 *
	 * @param profile     the player's profile
	 * @param information what the player's client told of itself, such as its language
	 * @return the recipient
	 */
	public static @NotNull Recipient recipient(@NotNull GameProfile profile, @NotNull ClientInformation information) {
		return new ConnectingRecipient(Objects.requireNonNull(profile, "profile"), Objects.requireNonNull(information, "information"));
	}

	private static NeoForgePlatform platform(Logger logger) {
		return new NeoForgePlatform(ServerLifecycleHooks::getCurrentServer, MinecraftServerAudiences::of, Objects.requireNonNull(logger, "logger"));
	}

	/**
	 * The messenger's builder on NeoForge.
	 *
	 * @param <S> the mod's sender type
	 * @param <T> the type of the text the mod works in
	 */
	public static final class Builder<S, T> extends MessengerBuilder<S, T, Builder<S, T>> {
		private final NeoForgePlatform platform;
		private final PlatformText<T> text;

		Builder(NeoForgePlatform platform, PlatformText<T> text, Function<? super S, ? extends Recipient> recipients) {
			super(recipients);
			this.platform = platform;
			this.text = text;
		}

		@Override
		protected @NotNull Platform platform() {
			return platform;
		}

		@Override
		protected @NotNull AdventureFormat format() {
			return NeoForgeFormat.create();
		}

		@Override
		protected @NotNull PlatformText<T> text() {
			return text;
		}

		@Override
		protected @NotNull List<Integration> integrations() {
			return List.of(new InterceptIntegration());
		}

		// A mod's id is lowercase, while an integration names its plugin as a server does, such as Intercept.
		@Override
		protected boolean present(@NotNull String plugin) {
			return ModList.get().getMods().stream().anyMatch(mod -> mod.getModId().equalsIgnoreCase(plugin));
		}

		@Override
		protected @NotNull Builder<S, T> self() {
			return this;
		}
	}
}
