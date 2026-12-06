package me.whereareiam.keystone.integration.conditia;

import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.common.ConditionsOptions;
import me.whereareiam.conditia.common.DefaultConditions;
import me.whereareiam.conditia.model.Part;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.conditia.result.Reason;
import me.whereareiam.conditia.testing.TestSettings;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.common.configura.KeystoneModule;
import me.whereareiam.keystone.common.fixture.TestMessenger;
import me.whereareiam.keystone.common.fixture.TestPlatform;
import me.whereareiam.keystone.common.fixture.TestRecipient;
import me.whereareiam.keystone.model.Display;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConditiaConditionsTest {
	private static final Part<String> READER = Part.of("reader", String.class);

	private final TestPlatform platform = new TestPlatform();
	private final TestRecipient alice = TestRecipient.player("Alice", Locale.ENGLISH);
	private final TestRecipient bob = TestRecipient.player("Bob", Locale.ENGLISH);
	private final ConditiaConditions<String> conditions = ConditiaConditions.of(conditia(), READER, recipient -> Optional.of(recipient.name()));

	@Test
	void aPartIsShownToTheRecipientsWhoMeetItsRequires() throws Exception {
		Messenger<TestRecipient, Component> messenger = TestMessenger.create(platform);

		messenger.send(List.of(alice, bob), read("""
				display:
				  chat: "all"
				  actionbar: { text: "only Alice", requires: [ { name: Alice } ] }
				"""));

		assertEquals(List.of("chat: all", "actionbar: only Alice"), alice.audience().shown());
		assertEquals(List.of("chat: all"), bob.audience().shown());
	}

	@Test
	void aRecipientWithoutASubjectSeesNoConditionedPart() throws Exception {
		ConditiaConditions<String> noSubjects = ConditiaConditions.of(conditia(), READER, recipient -> Optional.empty());
		Configura configura = Configura.builder().format(Format.YAML).module(new KeystoneModule(noSubjects)).build();

		Display display = configura.mapper().readValue("display: { actionbar: { text: \"x\", requires: [ { name: Alice } ] } }", Holder.class).display;

		assertTrue(!display.getParts().getFirst().getCondition().holds(alice));
	}

	@Test
	void aRequiresListConditiaCannotReadIsRefusedWithItsPath() {
		Exception refused = assertThrows(Exception.class, () -> read("display: { bossbar: { text: \"x\", requires: [ { unknown: 1 } ] } }"));

		assertTrue(refused.getMessage().contains("display.bossbar.requires"), refused.getMessage());
	}

	private Display read(String yaml) throws Exception {
		Configura configura = Configura.builder().format(Format.YAML).module(new KeystoneModule(conditions)).build();
		return configura.mapper().readValue(yaml, Holder.class).display;
	}

	private static Conditions conditia() {
		Conditions conditions = new DefaultConditions(ConditionsOptions.builder()
				.reader(new TestSettings().read(Name.Settings.class, node -> new Name.Settings(TestSettings.text(node, "name"))))
				.build());
		conditions.register(new Name());

		return conditions;
	}

	public static final class Holder {
		public Display display = Display.none();
	}

	// Holds for the reader of the given name.
	static final class Name implements ConditionType.Single<String, Name.Settings> {
		record Settings(String name) {
		}

		record Other() implements Reason {
		}

		public @NotNull String name() {
			return "name";
		}

		public @NotNull Class<String> subject() {
			return String.class;
		}

		public @NotNull Class<Settings> settings() {
			return Settings.class;
		}

		public @NotNull Set<Class<? extends Reason>> reasons() {
			return Set.of(Other.class);
		}

		public @NotNull Outcome holds(@NotNull String reader, @NotNull Settings settings) {
			return reader.equals(settings.name()) ? Outcome.pass() : Outcome.fail(new Other());
		}
	}
}
