package me.whereareiam.keystone.platform.neoforge.adventure;

import lombok.RequiredArgsConstructor;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/** A command source as an audience: chat for any source, and for a player the action bar, titles, boss bars and sounds. */
@RequiredArgsConstructor
final class SourceAudience implements Audience {
	private static final long MILLIS_PER_TICK = 50;

	private final @NotNull CommandSourceStack source;
	private final @NotNull GameBossBars bossBars;

	@Override
	public void sendMessage(@NotNull Component message) {
		source.sendSystemMessage(GameComponents.toGame(message, source.registryAccess()));
	}

	@Override
	public void sendActionBar(@NotNull Component message) {
		ServerPlayer player = source.getPlayer();
		if (player == null) return;

		player.connection.send(new ClientboundSetActionBarTextPacket(GameComponents.toGame(message, player.registryAccess())));
	}

	@Override
	public void showTitle(@NotNull Title title) {
		ServerPlayer player = source.getPlayer();
		if (player == null) return;

		Title.Times times = title.times();
		if (times != null)
			player.connection.send(new ClientboundSetTitlesAnimationPacket(ticks(times.fadeIn()), ticks(times.stay()), ticks(times.fadeOut())));
		player.connection.send(new ClientboundSetSubtitleTextPacket(GameComponents.toGame(title.subtitle(), player.registryAccess())));
		player.connection.send(new ClientboundSetTitleTextPacket(GameComponents.toGame(title.title(), player.registryAccess())));
	}

	@Override
	public void showBossBar(@NotNull BossBar bar) {
		ServerPlayer player = source.getPlayer();
		if (player != null) bossBars.show(bar, player);
	}

	@Override
	public void hideBossBar(@NotNull BossBar bar) {
		ServerPlayer player = source.getPlayer();
		if (player != null) bossBars.hide(bar, player);
	}

	@Override
	public void playSound(@NotNull Sound sound) {
		ServerPlayer player = source.getPlayer();
		if (player == null) return;

		ResourceLocation name = ResourceLocation.fromNamespaceAndPath(sound.name().namespace(), sound.name().value());
		long seed = sound.seed().orElseGet(() -> player.getRandom().nextLong());
		player.connection.send(new ClientboundSoundPacket(Holder.direct(SoundEvent.createVariableRangeEvent(name)), GameKinds.source(sound.source()),
				player.getX(), player.getY(), player.getZ(), sound.volume(), sound.pitch(), seed));
	}

	private static int ticks(Duration duration) {
		return (int) (duration.toMillis() / MILLIS_PER_TICK);
	}
}
