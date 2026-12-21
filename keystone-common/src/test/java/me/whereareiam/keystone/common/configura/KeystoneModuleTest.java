package me.whereareiam.keystone.common.configura;

import com.fasterxml.jackson.databind.JsonMappingException;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.keystone.Condition;
import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.common.part.DefaultParts;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.ActionBar;
import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.Sound;
import me.whereareiam.keystone.type.part.Title;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeystoneModuleTest {
	private final Configura configura = Configura.builder().format(Format.YAML).module(new KeystoneModule()).build();

	@Test
	void readsAndWritesAContentAsItsSource() throws Exception {
		Announcement read = read("text: \"<gold>{@chirper.vote} {player}\"\n", Announcement.class);

		assertEquals(Content.of("<gold>{@chirper.vote} {player}"), read.text);
		assertTrue(write(read).contains("<gold>{@chirper.vote} {player}"));
	}

	@Test
	void readsEveryPart() throws Exception {
		Announcement read = read("""
				display:
				  chat: "{@chirper.vote}"
				  actionbar: "<green>/vote"
				  title: { title: "<gold>Vote", subtitle: "<gray>now", times: { in: 0, stay: 40, out: 20 } }
				  bossbar: { text: "<green>/vote", color: green, overlay: notched_10, progress: 0.25, seconds: 2.5 }
				  sound: { name: "minecraft:block.note_block.pling", source: player, volume: 0.5, pitch: 1.2 }
				""", Announcement.class);

		assertEquals(Display.of(
				Chat.of(Content.of("{@chirper.vote}")),
				ActionBar.of(Content.of("<green>/vote")),
				Title.builder().title(Content.of("<gold>Vote")).subtitle(Content.of("<gray>now"))
						.fadeIn(Duration.ZERO).stay(Duration.ofSeconds(2)).fadeOut(Duration.ofSeconds(1)).build(),
				BossBar.builder().text(Content.of("<green>/vote")).color(net.kyori.adventure.bossbar.BossBar.Color.GREEN)
						.overlay(net.kyori.adventure.bossbar.BossBar.Overlay.NOTCHED_10).progress(0.25F)
						.duration(Duration.ofMillis(2500)).build(),
				Sound.builder().name(Key.key("block.note_block.pling")).source(net.kyori.adventure.sound.Sound.Source.PLAYER)
						.volume(0.5F).pitch(1.2F).build()
		), read.display);
	}

	@Test
	void readsTheShortForms() throws Exception {
		Announcement read = read("""
				display:
				  title: "<gold>Vote"
				  bossbar: "<green>/vote"
				  sound: block.note_block.pling
				""", Announcement.class);

		assertEquals(Display.of(
				Title.of(Content.of("<gold>Vote")),
				BossBar.of(Content.of("<green>/vote")),
				Sound.of(Key.key("block.note_block.pling"))
		), read.display);
	}

	@Test
	void aStringIsTheChatAlone() throws Exception {
		assertEquals(Display.chat(Content.of("<gold>Welcome")), read("display: \"<gold>Welcome\"\n", Announcement.class).display);
	}

	@Test
	void writesWhatItReadsLeavingOutDefaults() throws Exception {
		Announcement announcement = new Announcement();
		announcement.display = Display.of(
				Chat.of(Content.of("{@chirper.vote}")),
				Title.of(Content.of("<gold>Vote")),
				BossBar.builder().text(Content.of("/vote")).color(net.kyori.adventure.bossbar.BossBar.Color.GREEN).build(),
				Sound.of(Key.key("block.note_block.pling"))
		);

		String written = write(announcement);

		assertEquals(announcement.display, read(written, Announcement.class).display);
		assertTrue(written.contains("color: \"green\"") || written.contains("color: green"), written);
		assertTrue(!written.contains("times") && !written.contains("subtitle") && !written.contains("seconds"), written);
		assertTrue(!written.contains("volume") && written.contains("block.note_block.pling"), written);
	}

	@Test
	void writesChangedTimesInTicks() throws Exception {
		Announcement announcement = new Announcement();
		announcement.display = Display.of(Title.builder().title(Content.of("T")).stay(Duration.ofSeconds(3)).build());

		String written = write(announcement);

		assertTrue(written.contains("stay: 60"), written);
		assertEquals(announcement.display, read(written, Announcement.class).display);
	}

	@Test
	void refusesWhatIsNoDisplay() {
		assertThrows(JsonMappingException.class, () -> read("display: { hologram: x }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { bossbar: { text: x, color: teal } }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { title: { subtitle: x } }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { title: { title: x, times: { in: -1 } } }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { bossbar: { text: x, progress: 2 } }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { sound: { name: \"Not A Key\" } }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: [chat]\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("text: [a]\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { actionbar: true }\n", Announcement.class));
		assertThrows(JsonMappingException.class, () -> read("display: { sound: { volume: 1 } }\n", Announcement.class));
	}

	@Test
	void readsAMovingProgress_AndWritesItBack() throws Exception {
		Announcement read = read("display: { bossbar: { text: \"/vote\", progress: { from: 1, to: 0 } } }", Announcement.class);

		BossBar bar = (BossBar) read.display.getParts().getFirst();
		assertEquals(1F, bar.getProgress());
		assertEquals(0F, bar.getProgressTo());
		assertTrue(write(read).contains("from"), write(read));
		assertEquals(read.display, read(write(read), Announcement.class).display);
	}

	@Test
	void refusesAPartWithRequires_WhenNoConditionsAreInstalled() {
		Exception refused = assertThrows(Exception.class, () -> read("display: { actionbar: { text: \"/vote\", requires: [vip] } }", Announcement.class));

		assertTrue(refused.getMessage().contains("display.actionbar.requires"), refused.getMessage());
	}

	@Test
	void readsRequiresThroughTheConditions_AndWritesThemBack() throws Exception {
		List<String> paths = new ArrayList<>();
		Conditions vip = (path, requires) -> {
			paths.add(path);
			return recipient -> recipient.name().equals(requires.get(0).asText());
		};
		Configura withConditions = Configura.builder().format(Format.YAML).module(new KeystoneModule(vip)).build();

		Announcement read = withConditions.mapper().readValue("""
				display:
				  chat: "{@chirper.vote}"
				  bossbar: { text: "<gold>VIP bonus", requires: [Alice] }
				""", Announcement.class);

		Part bossbar = read.display.getParts().get(1);
		assertEquals(List.of("display.bossbar.requires"), paths);
		assertTrue(bossbar.getCondition().holds(TestRecipient.player("Alice", Locale.ENGLISH)));
		assertFalse(bossbar.getCondition().holds(TestRecipient.player("Bob", Locale.ENGLISH)));
		assertTrue(new String(withConditions.mapper().writeValueAsBytes(read), StandardCharsets.UTF_8).contains("requires"));
	}

	@Test
	void readsAnAddedKind_AndWritesItBackBesideRequires() throws Exception {
		DefaultParts parts = new DefaultParts();
		parts.add("notes", new NoteKind());
		Conditions vip = (path, requires) -> recipient -> recipient.name().equals(requires.get(0).asText());
		Configura withNotes = Configura.builder().format(Format.YAML).module(new KeystoneModule(vip, parts)).build();

		Announcement plain = withNotes.mapper().readValue("display: { chat: hi, note: 3 }", Announcement.class);
		Announcement kept = withNotes.mapper().readValue("display: { note: { text: 4, requires: [Alice] } }", Announcement.class);

		assertEquals(Display.of(Chat.of(Content.of("hi")), new Note(3, Condition.always())), plain.display);
		assertEquals(4, ((Note) kept.display.getParts().getFirst()).number());
		String written = withNotes.mapper().writeValueAsString(kept);
		assertTrue(written.contains("text: 4") && written.contains("requires"), written);
		assertEquals(4, ((Note) withNotes.mapper().readValue(written, Announcement.class).display.getParts().getFirst()).number());
	}

	private <T> T read(String yaml, Class<T> type) throws Exception {
		return configura.mapper().readValue(yaml, type);
	}

	private String write(Object value) throws Exception {
		return new String(configura.mapper().writeValueAsBytes(value), StandardCharsets.UTF_8);
	}

	public static final class Announcement {
		public Content text = Content.of("");
		public Display display = Display.none();
	}

	private record Note(int number, Condition condition) implements Part {
		@Override
		public @NotNull Condition getCondition() {
			return condition;
		}

		@Override
		public @NotNull Part when(@NotNull Condition condition) {
			return new Note(number, condition);
		}
	}

	private static final class NoteKind implements PartKind<Note, Integer> {
		@Override
		public @NotNull String name() {
			return "note";
		}

		@Override
		public @NotNull Class<Note> part() {
			return Note.class;
		}

		@Override
		public @NotNull Class<Integer> document() {
			return Integer.class;
		}

		@Override
		public @NotNull Optional<Note> read(@NotNull Integer document, @Nullable Message own) {
			return Optional.of(new Note(document, Condition.always()));
		}

		@Override
		public @NotNull Integer write(@NotNull Note part) {
			return part.number();
		}

		@Override
		public @NotNull Function<Viewer, Outcome> show(@NotNull Note part, @NotNull Stage stage) {
			return viewer -> Outcome.shown();
		}
	}
}
