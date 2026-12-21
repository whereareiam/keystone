package me.whereareiam.keystone.common.part;

import me.whereareiam.keystone.common.fixture.Dialog;
import me.whereareiam.keystone.common.fixture.DialogKind;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.Title;
import me.whereareiam.semantica.Content;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultPartsTest {
	private final DefaultParts parts = new DefaultParts();

	@Test
	void hasKeystonesOwnKinds() {
		assertEquals(List.of("chat", "actionbar", "title", "bossbar", "sound"), names());
		assertEquals("title", parts.of(Title.of(Content.of("x"))).name());
	}

	@Test
	void anOwnersKindsComeAfterKeystonesAndGoWithTheOwner() {
		DialogKind dialogs = new DialogKind();
		parts.add("dialogs", dialogs);

		assertEquals("dialog", names().getLast());
		assertSame(dialogs, parts.of(Dialog.of("login", Content.of("x"))));

		parts.remove("dialogs");
		assertEquals(5, names().size());
		assertThrows(IllegalArgumentException.class, () -> parts.of(Dialog.of("login", Content.of("x"))));
	}

	@Test
	void refusesASecondKindOfTheSameNameOrParts() {
		parts.add("dialogs", new DialogKind());

		assertThrows(IllegalArgumentException.class, () -> parts.add("other", new DialogKind()));
		assertThrows(IllegalArgumentException.class, () -> parts.add("other", new ChatKind()));
	}

	private List<String> names() {
		return parts.kinds().stream().map(PartKind::name).toList();
	}
}
