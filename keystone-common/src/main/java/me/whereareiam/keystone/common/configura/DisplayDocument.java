package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.ActionBar;
import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.Sound;
import me.whereareiam.keystone.type.part.Title;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A display as written: a string for the chat alone, or a map of its parts, shown as chat, action bar, title, boss
 * bar and sound.
 * <p>
 * In a display file's entry, a part may say {@code true} for the message's own text, a title or boss bar may leave
 * its text out for the same, and the chat shows the message's own text unless it says {@code false}.
 */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"chat", "actionbar", "title", "bossbar", "sound"})
@Builder(access = AccessLevel.PRIVATE)
public final class DisplayDocument {
	private final @Nullable PartText chat;
	private final @Nullable PartText actionbar;
	private final @Nullable TitleDocument title;
	private final @Nullable BossBarDocument bossbar;
	private final @Nullable SoundDocument sound;

	@JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
	static @NotNull DisplayDocument read(
			@JsonProperty("chat") @Nullable PartText chat,
			@JsonProperty("actionbar") @Nullable PartText actionbar,
			@JsonProperty("title") @Nullable TitleDocument title,
			@JsonProperty("bossbar") @Nullable BossBarDocument bossbar,
			@JsonProperty("sound") @Nullable SoundDocument sound
	) {
		return builder().chat(chat).actionbar(actionbar).title(title).bossbar(bossbar).sound(sound).build();
	}

	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	static @NotNull DisplayDocument written(@NotNull String chat) {
		return builder().chat(PartText.written(chat)).build();
	}

	/**
	 * Returns how a display is written.
	 *
	 * @param display the display
	 * @return the document, leaving out what equals a part's default
	 */
	public static @NotNull DisplayDocument of(@NotNull Display display) {
		DisplayDocumentBuilder document = builder();
		for (Part part : display.getParts()) {
			switch (part) {
				case Chat chat -> document.chat(PartText.of(chat.getText(), WrittenCondition.of(chat.getCondition())));
				case ActionBar bar -> document.actionbar(PartText.of(bar.getText(), WrittenCondition.of(bar.getCondition())));
				case Title title -> document.title(TitleDocument.of(title));
				case BossBar bar -> document.bossbar(BossBarDocument.of(bar));
				case Sound sound -> document.sound(SoundDocument.of(sound));
			}
		}

		return document.build();
	}

	@JsonAnySetter
	void unknown(String name, JsonNode value) {
		throw new IllegalArgumentException("no such part " + name + "; a display has chat, actionbar, title, bossbar and sound");
	}

	/**
	 * Returns the display a config's field holds.
	 *
	 * @param conditions read the {@code requires} of its parts
	 * @param path       where the display is written, such as {@code announcements[0].display}
	 * @return the display
	 * @throws IllegalArgumentException when a part says {@code true}, leaves its text out or has {@code requires}
	 *                                  the conditions cannot read
	 */
	public @NotNull Display toDisplay(@NotNull Conditions conditions, @NotNull String path) {
		return Display.of(parts(null, conditions, path));
	}

	/**
	 * Returns the display of a display file's entry.
	 *
	 * @param key        the message's key
	 * @param conditions read the {@code requires} of its parts
	 * @return the display
	 */
	public @NotNull Display toEntry(@NotNull String key, @NotNull Conditions conditions) {
		List<Part> parts = parts(key, conditions, key);
		if (chat == null) parts.addFirst(Chat.of(Content.of(Message.of(key))));

		return Display.of(parts);
	}

	private List<Part> parts(@Nullable String key, Conditions conditions, String path) {
		List<Part> parts = new ArrayList<>(5);
		if (chat != null && chat.isShown()) add(parts, Chat.of(chat.content(key)), chat.requires(), conditions, path + ".chat");
		if (actionbar != null && actionbar.isShown())
			add(parts, ActionBar.of(actionbar.content(key)), actionbar.requires(), conditions, path + ".actionbar");
		if (title != null) add(parts, title.toPart(key), title.getRequires(), conditions, path + ".title");
		if (bossbar != null) add(parts, bossbar.toPart(key), bossbar.getRequires(), conditions, path + ".bossbar");
		if (sound != null) add(parts, sound.toPart(), sound.getRequires(), conditions, path + ".sound");

		return parts;
	}

	private static void add(List<Part> parts, @Nullable Part part, @Nullable JsonNode requires, Conditions conditions, String path) {
		if (part == null) return;
		if (requires == null) {
			parts.add(part);
			return;
		}

		String at = path + ".requires";
		parts.add(part.when(new WrittenCondition(requires, conditions.read(at, requires))));
	}
}
