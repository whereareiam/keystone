package me.whereareiam.keystone.platform.neoforge;

import com.mojang.authlib.GameProfile;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * A player's profile from Minecraft 1.21.9, a record.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class GameProfiles {
	static @NotNull String name(@NotNull GameProfile profile) {
		return profile.name();
	}

	static @NotNull UUID id(@NotNull GameProfile profile) {
		return profile.id();
	}
}
