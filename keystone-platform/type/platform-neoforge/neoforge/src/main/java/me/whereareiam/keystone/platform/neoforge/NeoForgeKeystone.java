package me.whereareiam.keystone.platform.neoforge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.Markup;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.integration.Integration;
import me.whereareiam.keystone.common.markup.DefaultMarkup;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.platform.MessengerBuilder;
import me.whereareiam.keystone.platform.format.AdventureV5Format;
import me.whereareiam.keystone.platform.neoforge.adventure.GameAudiences;
import me.whereareiam.semantica.Authority;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Keystone on a NeoForge server, the dedicated one or the one inside a client. Texts reach command sources through
 * Keystone's own audiences ({@link GameAudiences}), which convert Adventure 5's components into the game's, so no
 * adventure-platform is needed and Adventure 5 runs on Minecraft 1.21.1;
 * a player's client language is the one their client reports, and the console's lines go to the mod's logger.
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
		return new DefaultMarkup(new AdventureV5Format(), Objects.requireNonNull(policy, "policy"));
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
		return new AdventureV5Format().authority();
	}

	private static NeoForgePlatform platform(Logger logger) {
		return new NeoForgePlatform(ServerLifecycleHooks::getCurrentServer, new GameAudiences(), Objects.requireNonNull(logger, "logger"));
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
			return new AdventureV5Format();
		}

		@Override
		protected @NotNull List<Integration> integrations() {
			return List.of();
		}

		@Override
		protected boolean present(@NotNull String plugin) {
			return ModList.get().isLoaded(plugin);
		}

		@Override
		protected @NotNull Builder<S> self() {
			return this;
		}
	}
}
