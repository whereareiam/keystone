package me.whereareiam.keystone.platform.neoforge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.platform.format.AdventureV4Format;
import org.jetbrains.annotations.NotNull;

/**
 * Semantica's format for the Adventure 4 that adventure-platform-neoforge runs on in this line.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class NeoForgeFormat {
	static @NotNull AdventureFormat create() {
		return new AdventureV4Format();
	}
}
