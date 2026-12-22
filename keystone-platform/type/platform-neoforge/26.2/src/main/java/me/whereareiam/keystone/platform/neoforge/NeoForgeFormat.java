package me.whereareiam.keystone.platform.neoforge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.keystone.common.render.AdventureFormat;
import me.whereareiam.keystone.platform.format.AdventureV5Format;
import org.jetbrains.annotations.NotNull;

/**
 * Semantica's format for the Adventure 5 that adventure-platform-neoforge runs on in this line.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class NeoForgeFormat {
	static @NotNull AdventureFormat create() {
		return new AdventureV5Format();
	}
}
