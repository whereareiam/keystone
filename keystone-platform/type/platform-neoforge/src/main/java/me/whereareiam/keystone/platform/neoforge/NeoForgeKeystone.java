package me.whereareiam.keystone.platform.neoforge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.Markup;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.integration.Integration;
import me.whereareiam.keystone.common.markup.DefaultMarkup;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.integration.intercept.InterceptIntegration;
import me.whereareiam.keystone.platform.MessengerBuilder;
import me.whereareiam.keystone.platform.format.AdventureV4Format;
import me.whereareiam.semantica.Authority;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.kyori.adventure.text.Component;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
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
 * adventure-platform-neoforge, which the mod ships as a nested jar together with the Adventure this module brings;
 * a player's client language is the one their client reports, and the console's lines go to the mod's logger.
 * When Intercept is loaded, the language a player chose in it comes first.
 * <p>
 * A messenger lives as long as the mod, like Cloud's command manager: the mod builds it when it is constructed, and
 * it sends while a server runs, to that server's command sources and console.
 * <pre>{@code
 * public MyMod(IEventBus bus) {
 *     messenger = NeoForgeKeystone.messenger(LOGGER)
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
	 * @param logger the mod's logger
	 * @return the builder
	 */
	public static @NotNull Builder<CommandSourceStack> messenger(@NotNull Logger logger) {
		NeoForgePlatform platform = platform(logger);
		return new Builder<>(platform, platform::recipient);
	}

	/**
	 * Starts a messenger to the mod's own sender type, such as its own player.
	 *
	 * @param logger     the mod's logger
	 * @param recipients returns the recipient of each of the mod's senders
	 * @param <S>        the mod's sender type
	 * @return the builder
	 */
	public static <S> @NotNull Builder<S> messenger(
			@NotNull Logger logger,
			@NotNull Function<? super S, ? extends Recipient> recipients
	) {
		return new Builder<>(platform(logger), Objects.requireNonNull(recipients, "recipients"));
	}

	/**
	 * Returns the markup of text players write, with only the tags a policy allows.
	 *
	 * @param policy the tags players may use
	 * @return the markup, reading no legacy codes until {@link Markup#legacyCodes(java.util.function.Predicate)}
	 */
	public static @NotNull Markup markup(@NotNull TagPolicy policy) {
		return new DefaultMarkup(new AdventureV4Format(), Objects.requireNonNull(policy, "policy"));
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
		return new AdventureV4Format().authority();
	}

	/**
	 * Returns the recipient of a player who is still logging in and has no command source yet, to word a text for
	 * them with {@link me.whereareiam.keystone.Messenger#word}, such as the reason they are refused. It has their id,
	 * name and client language, and no audience: a text is only worded for it, never shown.
	 * <pre>{@code
	 * Component reason = messenger.word(NeoForgeKeystone.recipient(profile, information), messages.refused());
	 * }</pre>
	 *
	 * @param profile     the player's profile
	 * @param information what the player's client told of itself, such as its language
	 * @return the recipient
	 */
	public static @NotNull Recipient recipient(@NotNull GameProfile profile, @NotNull ClientInformation information) {
		return new ConnectingRecipient(Objects.requireNonNull(profile, "profile"), Objects.requireNonNull(information, "information"));
	}

	/**
	 * Returns the game's own component of a text, for what takes the game's text rather than a message, such as a
	 * reason a player is refused or the name of something another mod shows. A text worded by
	 * {@link me.whereareiam.keystone.Messenger#word} is in the reader's language already: it is converted as it is, and
	 * not translated again when the game sends it.
	 * <pre>{@code
	 * Component reason = messenger.word(NeoForgeKeystone.recipient(profile, information), messages.refused());
	 * connection.disconnect(NeoForgeKeystone.toGame(reason, server));
	 * }</pre>
	 *
	 * @param text   the text
	 * @param server the server, whose registries the text's items and entities are read with
	 * @return the game's component
	 */
	public static net.minecraft.network.chat.@NotNull Component toGame(
			@NotNull Component text,
			@NotNull MinecraftServer server
	) {
		return toGame(text, MinecraftServerAudiences.of(Objects.requireNonNull(server, "server")));
	}

	static net.minecraft.network.chat.@NotNull Component toGame(
			@NotNull Component text,
			@NotNull MinecraftServerAudiences audiences
	) {
		return audiences.nonWrappingSerializer().serialize(Objects.requireNonNull(text, "text"));
	}

	private static NeoForgePlatform platform(Logger logger) {
		return new NeoForgePlatform(ServerLifecycleHooks::getCurrentServer, MinecraftServerAudiences::of, Objects.requireNonNull(logger, "logger"));
	}

	/**
	 * The messenger's builder on NeoForge.
	 *
	 * @param <S> the mod's sender type
	 */
	public static final class Builder<S> extends MessengerBuilder<S, Builder<S>> {
		private final NeoForgePlatform platform;

		Builder(NeoForgePlatform platform, Function<? super S, ? extends Recipient> recipients) {
			super(recipients);
			this.platform = platform;
		}

		@Override
		protected @NotNull Platform platform() {
			return platform;
		}

		@Override
		protected @NotNull AdventureFormat format() {
			return new AdventureV4Format();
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
		protected @NotNull Builder<S> self() {
			return this;
		}
	}
}
