package me.whereareiam.keystone.platform.bukkit;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.Markup;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.common.Platform;
import me.whereareiam.keystone.common.integration.Integration;
import me.whereareiam.keystone.common.markup.DefaultMarkup;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.common.render.PlatformText;
import me.whereareiam.keystone.platform.MessengerBuilder;
import me.whereareiam.keystone.platform.bukkit.common.BukkitIntegrations;
import me.whereareiam.keystone.platform.bukkit.common.BukkitPresence;
import me.whereareiam.keystone.platform.format.AdventureV4Format;
import me.whereareiam.semantica.Authority;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Keystone on Bukkit and Spigot, which have no Adventure of their own: texts reach senders through the plugin's
 * {@link BukkitAudiences}, which the plugin creates when it enables and closes when it disables. The plugin shades
 * Adventure and relocates it, so it never meets an Adventure the server ships.
 * <pre>{@code
 * audiences = BukkitAudiences.create(plugin);
 * Messenger<CommandSender, Component> messenger = BukkitKeystone.messenger(plugin, audiences)
 *         .semantica(semantica)
 *         .build();
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BukkitKeystone {
	/**
	 * Starts a messenger to Bukkit's command senders.
	 *
	 * @param plugin    the plugin using Keystone
	 * @param audiences the plugin's audiences
	 * @return the builder
	 */
	public static @NotNull Builder<CommandSender> messenger(@NotNull Plugin plugin, @NotNull BukkitAudiences audiences) {
		BukkitAudiencePlatform platform = platform(plugin, audiences);
		return new Builder<>(platform, platform::recipient);
	}

	/**
	 * Starts a messenger to the plugin's own sender type, such as its own player.
	 *
	 * @param plugin     the plugin using Keystone
	 * @param audiences  the plugin's audiences
	 * @param recipients returns the recipient of each of the plugin's senders
	 * @param <S>        the plugin's sender type
	 * @return the builder
	 */
	public static <S> @NotNull Builder<S> messenger(
			@NotNull Plugin plugin,
			@NotNull BukkitAudiences audiences,
			@NotNull Function<? super S, ? extends Recipient> recipients
	) {
		return new Builder<>(platform(plugin, audiences), Objects.requireNonNull(recipients, "recipients"));
	}

	/**
	 * Returns the markup of text players write, with only the tags a policy allows.
	 *
	 * @param policy the tags players may use
	 * @return the markup, reading no legacy codes until {@link Markup#legacyCodes(java.util.function.Predicate)}
	 */
	public static @NotNull Markup<Component> markup(@NotNull TagPolicy policy) {
		return new DefaultMarkup<>(new AdventureV4Format(), PlatformText.ADVENTURE, Objects.requireNonNull(policy, "policy"));
	}

	/**
	 * Returns the authority of the server's Adventure {@code GlobalTranslator}, such as a network's translations plugin,
	 * for the plugin's Semantica: the network's texts then win over the plugin's own, which stay the fallback.
	 * <pre>{@code
	 * Semantica semantica = Semantica.builder()
	 *         .syntax(new IcuSyntax())
	 *         .layer(Layer.of(ClasspathSource.of(MyMessages.class, configura), Layer.DEFAULTS))
	 *         .authority(BukkitKeystone.authority())
	 *         .build();
	 * }</pre>
	 *
	 * @return Semantica's {@code AdventureAuthority} of the platform's Adventure
	 */
	public static @NotNull Authority authority() {
		return new AdventureV4Format().authority();
	}

	private static BukkitAudiencePlatform platform(Plugin plugin, BukkitAudiences audiences) {
		return new BukkitAudiencePlatform(Objects.requireNonNull(plugin, "plugin"), Objects.requireNonNull(audiences, "audiences"));
	}

	/**
	 * The messenger's builder on Bukkit.
	 *
	 * @param <S> the plugin's sender type
	 */
	public static final class Builder<S> extends MessengerBuilder<S, Component, Builder<S>> {
		private final BukkitAudiencePlatform platform;

		private Builder(BukkitAudiencePlatform platform, Function<? super S, ? extends Recipient> recipients) {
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
		protected @NotNull PlatformText<Component> text() {
			return PlatformText.ADVENTURE;
		}

		@Override
		protected @NotNull List<Integration> integrations() {
			return BukkitIntegrations.shared();
		}

		@Override
		protected boolean present(@NotNull String plugin) {
			return BukkitPresence.enabled(platform.plugin(), plugin);
		}

		@Override
		protected @NotNull Builder<S> self() {
			return this;
		}
	}
}
