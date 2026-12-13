package me.whereareiam.keystone.platform.neoforge;

import com.mojang.authlib.GameProfile;
import lombok.RequiredArgsConstructor;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.semantica.format.adventure.MinecraftLocales;
import net.kyori.adventure.audience.Audience;
import net.minecraft.server.level.ClientInformation;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * A player still logging in: known by their profile and what their client told, not yet able to be shown anything.
 */
@RequiredArgsConstructor
final class ConnectingRecipient implements Recipient {
	private final GameProfile profile;
	private final ClientInformation information;

	@Override
	public @NotNull String name() {
		return GameProfiles.name(profile);
	}

	@Override
	public @NotNull Optional<UUID> uniqueId() {
		return Optional.of(GameProfiles.id(profile));
	}

	@Override
	public @NotNull Optional<Locale> clientLanguage() {
		return Optional.of(MinecraftLocales.toLocale(information.language())).filter(locale -> !locale.equals(Locale.ROOT));
	}

	@Override
	public @NotNull Audience audience() {
		return Audience.empty();
	}
}
