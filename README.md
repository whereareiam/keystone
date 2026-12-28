# Keystone

Keystone delivers the texts of a Minecraft plugin. A plugin declares its texts with
[Semantica](https://github.com/whereareiam/semantica); Keystone sends each one to a player, the console or a
group, in that recipient's language, with the placeholders of that recipient, as the chat line, action bar, title,
boss bar or sound the server's admins chose.

It runs on Paper, Bukkit and Spigot, Velocity and BungeeCord, with Java 21, and on NeoForge servers of Minecraft
1.21.1, 1.21.11, 26.1, 26.2 and 26.3.

## Installation

```kotlin
repositories {
    maven("https://registry.whereareiam.me/maven/packages")
}

dependencies {
    // one platform:
    implementation("me.whereareiam:keystone-platform-bukkit-paper:<version>")
    // implementation("me.whereareiam:keystone-platform-bukkit-bukkit:<version>")
    // implementation("me.whereareiam:keystone-platform-proxy-velocity:<version>")
    // implementation("me.whereareiam:keystone-platform-proxy-bungeecord:<version>")
    // implementation("me.whereareiam:keystone-platform-neoforge-1.21.1:<version>"), one per Minecraft version:
    //     1.21.1, 1.21.11, 26.1, 26.2, 26.3
}
```

Shade Keystone into the plugin and relocate it. On Bukkit and BungeeCord, shade and relocate Adventure as well:
those platforms reach players through adventure-platform, and a relocated Adventure never meets one another plugin
or the server ships.

On NeoForge, a mod uses the line of Keystone's NeoForge platform built for its Minecraft version, and leaves Keystone,
adventure-platform-neoforge (a mod of its own), Adventure and Semantica unrelocated: Attache's NeoForge locator or
NeoForge's jars in jar bring them. Each line depends on the adventure-platform-neoforge made for its version, and on an
Adventure at least as new as the one it nests: 4.26.1 up to 26.1, since Semantica's format for Adventure 4 needs 4.25
or later, and Adventure 5 from 26.2. NeoForge loads the highest version any mod brings, so adventure-platform-neoforge
runs on the Adventure Keystone brings. For 1.21.1 that takes 6.0.1.1 of
[a fork](https://github.com/whereareiam/adventure-platform-mod): Kyori's 6.0.1 cannot play a sound or show a boss bar
on Adventure 4.22 or later. Keystone's NeoForge jar and its Intercept integration are game libraries
(`FMLModType: GAMELIBRARY`), loaded where they see Minecraft and Intercept. Minecraft ships an older ICU4J than
Semantica's, so the mod brings Semantica's ICU4J too.

## Send a text

Declare the texts with Semantica's `@Messages`, build Semantica, then a messenger:

```java
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.platform.paper.PaperKeystone;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.bukkit.command.CommandSender;

@Messages("economy")
public interface EconomyMessages {
	@Default("Your balance is <number>{amount, number} coins</number>.")
	Message balance(double amount);
}

Messenger<CommandSender, Component> messenger = PaperKeystone.messenger(plugin)
		.semantica(semantica)
		.build();

EconomyMessages messages = new GeneratedEconomyMessages();
messenger.send(sender, messages.balance(250));
```

The player sees the text in their language: the language their client reports, then the fallback, which is
Semantica's default locale unless `languages(l -> l.fallback(...))` sets another. A text missing in one language is
taken from the next. Values, such as a player's name, are never read as markup.

### A network's texts first

On a server whose network keeps its own translations, such as Intercept's (registered as Semantica's authority in
Adventure's `GlobalTranslator`), give the plugin's Semantica the platform's authority. Every text, reference and
nested text the network has is then the network's, in the player's language, and the plugin's own texts are the
fallback for the rest:

```java
Semantica semantica = Semantica.builder()
		.syntax(new IcuSyntax())
		.layer(Layer.of(ClasspathSource.of(EconomyMessages.class, configura), Layer.DEFAULTS))
		.authority(PaperKeystone.authority())
		.build();
```

Each platform's entry class has one for its Adventure (`PaperKeystone`, `BukkitKeystone`, `VelocityKeystone`,
`BungeeKeystone`, `NeoForgeKeystone`). A text the network answers keeps the player's text placeholders in the
plugin's own words around it; the network's words are its own.

The plugin chooses who receives a text; the messenger shows it to each of them:

```java
messenger.send(Bukkit.getOnlinePlayers(), messages.restart(30));
messenger.send(Bukkit.getConsoleSender(), messages.reloaded(version, millis));
```

A text sent to many players is rendered once for each distinct result: players who share a language and whose
placeholders fill in alike share one rendering.

Each platform has its own entry class:

| Platform | Messenger | Sender | Text |
| --- | --- | --- | --- |
| Paper | `PaperKeystone.messenger(plugin)` | `CommandSender` | Adventure's `Component` |
| Bukkit, Spigot | `BukkitKeystone.messenger(plugin, audiences)` with the plugin's `BukkitAudiences` | `CommandSender` | Adventure's `Component` |
| Velocity | `VelocityKeystone.messenger(server, plugin, logger)` | `CommandSource` | Adventure's `Component` |
| BungeeCord | `BungeeKeystone.messenger(plugin, audiences)` with the plugin's `BungeeAudiences` | `CommandSender` | Adventure's `Component` |
| NeoForge | `NeoForgeKeystone.messenger(text, logger)` | `CommandSourceStack` | the one the mod names: `NeoForgeText.GAME` or `NeoForgeText.ADVENTURE` |

A messenger is `Messenger<S, T>`: `S` the senders it reaches, `T` the type of the text the plugin works in. A text it words
and a text a markup reads are of that type, and so is one a display carries; Keystone converts it where it shows it. On
NeoForge the mod names its text where it starts a messenger or a markup: `NeoForgeText.GAME`, the game's
`net.minecraft.network.chat.Component`, whose worded texts go to the game or to another mod's screen as they are, or
`NeoForgeText.ADVENTURE`, for a mod written over several platforms, whose texts are Adventure's on each of them.

On Bukkit and BungeeCord the plugin creates its audiences when it enables and closes them when it disables.

On NeoForge a messenger lives as long as the mod, like Cloud's command manager: the mod builds it when it is
constructed, and it sends while a server runs, to that server's command sources and console. A player is reached
through their command source:

```java
public MyMod(IEventBus bus) {
	messenger = NeoForgeKeystone.messenger(NeoForgeText.GAME, LOGGER)
			.semantica(semantica)
			.build();
}

messenger.send(context.getSource(), messages.reloaded());
messenger.send(player.createCommandSourceStack(), messages.welcome(player.getScoreboardName()));
```

A text the mod hands to the game itself, such as the reason a player is disconnected, is worded without being shown:
`messenger.word(recipient, message)` returns the text in the recipient's languages, with their placeholders and
the plugin's tag policy; display files play no part. A player still logging in has no command source yet;
`NeoForgeKeystone.recipient(profile, clientInformation)` stands for them:

```java
Component reason = messenger.word(NeoForgeKeystone.recipient(profile, information), messages.refused());
connection.disconnect(reason);   // the game's own component
```

A library that works with the plugin's senders, such as a command framework that keeps cooldowns per player, asks the
messenger how it sees one: `messenger.recipient(sender)` returns the sender's name, unique id, client language and
whether it is the console.

### A plugin's own player type

A plugin that keeps its own player type, the same on every platform, builds the messenger over that type and says
once how Keystone sees one of its players:

```java
Messenger<GamePlayer, Component> messenger = PaperKeystone.messenger(plugin, player -> new Recipient() {
			public String name() { return player.getName(); }
			public Optional<UUID> uniqueId() { return Optional.of(player.getUniqueId()); }
			public Optional<Locale> clientLanguage() { return Optional.ofNullable(player.getLocale()); }
			public Audience audience() { return player.getAudience(); }
		})
		.semantica(semantica)
		.build();

messenger.send(game.getPlayers(), messages.roundStarted(round));
```

## Say what a text is, not how it looks

A message says what it is with Semantica's `@Kind` and what it is about with `@Topic`; Keystone puts the frame of that
kind around it and shows it where that kind belongs. No text holds a prefix or a colour of its own:

```java
@Topic("economy.topic.money")
@Kind(MessageKind.ANSWER)
@Messages("economy")
public interface EconomyMessages {
	TopicMessages topic();                    // topic().money() is "Money"

	@Default("You sent <number>{amount, number} coins</number> to <player>{player}</player>.")
	Message sent(double amount, String player);          // Money | You sent 250 coins to Alice.

	@Kind(MessageKind.REFUSAL)
	@Default("You <bad>do not have</bad> <number>{amount, number} coins</number>.")
	Message tooPoor(double amount);
}
```

| Kind | Shown | Frame |
| --- | --- | --- |
| `ANSWER`, `NOTICE`, `WARNING`, `REFUSAL` | in the chat | `frame.answer` and so on: the topic, a bar, the text |
| `SHEET` | in the chat | `frame.sheet`: an empty line above and below |
| `HINT` | above the hotbar | none |
| `HEADING` | as a title | none |
| `FAREWELL` | as the reason of a disconnect, through `word` | `frame.farewell` |

- The frames are messages, so a plugin's language files, or a network for every plugin at once, may write them
  otherwise.
- The colours of the styles, `<topic>`, `<number>` or `<bad>`, come from Semantica's palette: the network's when there
  is one, else what the plugin gives its messenger with `palette(...)`, else Minecraft's own colours. See [Named styles](https://github.com/whereareiam/semantica/tree/dev/docs/content/developers/adventure/index.md#named-styles).
- `Messenger#word` puts a text in its frame too, so a kick reason is written like every other.
- A message without a kind is shown as it is.
- A library's message, which cannot know what your plugin is about, gets both from you:
  `message.as(MessageKind.REFUSAL, "economy.topic.money")`.

## Let admins choose how a text is shown

Every message goes where its kind belongs, to the chat when it has none. A display file, such as `display.yml`, lists the messages shown as more than that,
by key; `true` stands for the message's own text, and chat stays on unless it says `false`. Only the chat has a frame:

```yaml
economy.balance:
  chat: false
  actionbar: true

chirper.restart:
  title:
    subtitle: "<gray>in {seconds} seconds"   # the title is the message itself
    times: { in: 10, stay: 60, out: 10 }      # ticks
  bossbar: { color: red, seconds: 10 }
  sound: { name: block.note_block.pling, volume: 1, pitch: 1.2 }
```

The plugin, and each of its modules, adds its own file under an owner's name:

```java
messenger.displays().add("myplugin", dataFolder.resolve("display.yml"));
messenger.displays().add("mymodule", moduleFolder.resolve("display.yml"));   // when the module enables
messenger.displays().remove("mymodule");                                     // when it disables
messenger.displays().reload();
```

A text that is empty, such as one an admin emptied in a language file, is not shown at all, in the chat, as a title or in
the console.

A missing file has no entries, and the file added last wins a key that several files list. When a file cannot be
read, a `DisplayFileException` names the file and the entry; `add` then changes nothing, and after a failed
`reload` the displays read before stay in use.

## Text written in a config

A config field of type `Content` holds one string: the admin's own text, a translated message pulled in with
`{@key}`, or both. A field of type `Display` holds the parts, as in a display file, or one string for the chat alone.
Register Keystone's Jackson module with Configura to read and write both:

```java
import me.whereareiam.keystone.common.configura.KeystoneModule;

Configura configura = Configura.builder()
		.format(Format.YAML)
		.module(new KeystoneModule())
		.build();

public class Announcements {
	public Display welcome = Display.chat(Content.of("<gold>Welcome, {player}!"));
	public Display vote = Display.chat(Content.of("{@chirper.vote}"));
}
```

```yaml
welcome: "<gold>Welcome, {player}!"
vote:
  chat: "<gold>{@chirper.vote} <gray>(ends Sunday)"
  bossbar: { text: "<green>/vote", color: green, seconds: 10 }
```

```java
messenger.send(player, announcements.welcome.with("player", name));
```

Check each content after loading with `semantica.check(content)` and skip an entry with issues, naming its file and
key, so a mistyped reference doesn't reach players.

## Placeholders

Keystone fills the placeholders of other plugins when they are present: PlaceholderAPI on Paper and Bukkit,
PAPIProxyBridge on Velocity and BungeeCord, and MiniPlaceholders' global placeholders on Paper and Velocity.
Placeholders apply to what translators and admins wrote, never to values: a player who types `%player_name%` into a
chat message sees it as typed.

A plugin adds its own, as text filled in for each recipient (or the player a text is about) or as MiniMessage tags that are the same for everyone:

```java
PaperKeystone.messenger(plugin)
		.semantica(semantica)
		.placeholders(placeholders -> placeholders
				.add((Placeholders.Text) (about, text) -> text.replace("{server}", serverName))
				.disable(MiniPlaceholdersIntegration.class))
		.build();
```

### A text about another player

A display can be about a player other than the one reading it, such as a chat format about the player who spoke or a
notice that someone mentioned you. Its placeholders are then that player's, for every reader, while each reader still
gets their own language; readers who see the same text share one rendering. A translated message is sent about a
player through its display:

```java
Recipient speaker = messenger.recipient(alice);

messenger.send(bob, messenger.display(messages.mentioned()).about(speaker));   // %player_name% is Alice

Component format = messenger.word(                                              // a chat format, not shown
		messenger.recipient(bob),
		chat.format.about(speaker).with("player", alice.getName())
);
```

`messenger.word(recipient, display)` words the chat parts of a display without showing them, for a text the plugin
puts together itself.

A display carries the platform's text, such as what a player typed, as a value made by `messenger.value(text)`; it is
shown as it is, with its styles, hover and clicks, and the display's tags and placeholders never read into it:

```java
Display line = chat.format.about(speaker).with("message", messenger.value(typed));
```

An integration is installed when its plugin is enabled before the messenger is built, so list it under `softdepend`.
PAPIProxyBridge answers over the network; a text waits for it at most 100 ms and is otherwise shown with its
placeholders as written.

## Who sees a part

A part of a display may be kept to some recipients with `requires`, such as a boss bar only for VIPs. Keystone knows
no conditions of its own: install them on the messenger and on the plugin's `KeystoneModule`, such as Conditia's
through `keystone-integration-conditia`, which reads the list with the plugin's Conditia and shows the part to the
recipients whose subject meets it:

```yaml
vote:
  chat: "{@chirper.vote}"
  bossbar:
    text: "<gold>VIP bonus on vote!"
    seconds: 10
    progress: { from: 1, to: 0 }       # drains while it is shown
    requires:
      - permission: shop.vip
```

```java
Conditions requires = ConditiaConditions.of(conditions, RECIPIENT, recipient -> recipient.uniqueId().flatMap(players::find));

PaperKeystone.messenger(plugin).semantica(semantica).conditions(requires).build();
Configura configura = Configura.builder().module(new KeystoneModule(requires)).build();
```

Without conditions, a part with `requires` is refused when its file is read, naming its path. A display read with
conditions holds them until it is closed: `display.close()` when the plugin reads it again; Keystone closes those of
display files itself. A boss bar's `progress` is a number it stays at, or `{from, to}` it moves between.

## Take a text down

`send` returns a `Showing`. Closing it takes down what is still up, such as a boss bar, and drops what is still held for
the player. A chat line stays, also one that waits until the player's client can show it: chat is a record of what was
said. A dialog or a title that waits is dropped. Keep the `Showing` for a text that ends with something else, and ignore
it otherwise:

```java
Showing prompt = messenger.send(player, messages.password());

prompt.close();   // the player logged in
```

## Add a kind of part

Chat, action bar, title, boss bar and sound are kinds of parts, and a plugin or addon adds its own. A `PartKind` says
the name a display file writes, how the part is read and written, and how it is shown; its part implements `Part`:

```java
public final class DialogKind implements PartKind<DialogPart, String> {
	public String name() { return "dialog"; }
	public Class<DialogPart> part() { return DialogPart.class; }
	public Class<String> document() { return String.class; }                          // dialog: login

	public Optional<DialogPart> read(String layout, Message own) {
		return Optional.of(DialogPart.of(layout, Content.of(own)));
	}

	public String write(DialogPart part) { return part.getLayout(); }
	public List<Content> texts(DialogPart part) { return List.of(part.getText()); }   // for the console

	public Function<Viewer, Outcome> show(DialogPart part, Stage stage) {
		return viewer -> {
			if (!dialogs.supports(viewer.recipient())) return Outcome.unsupported(Chat.of(part.getText()));
			if (!dialogs.ready(viewer.recipient())) return Outcome.notYet();

			return Outcome.shown(dialogs.open(viewer.recipient(), part.getLayout(), viewer.text(part.getText())));
		};
	}
}
```

`own` is the message of the display file's entry, and `null` in a config, where a part has no message of its own. The
kind answers for each viewer what became of the part:

| Outcome | What Keystone does |
| --- | --- |
| `shown()` | nothing more: the part goes away by itself |
| `shown(close)` | runs `close` when the `Showing` is closed |
| `notYet()` | keeps the part and asks the kind again at `messenger.retry(player)`, such as when the client has changed servers |
| `unsupported(parts)` | shows the other parts in its place, except those of a kind the display shows the player anyway |

`viewer.text(content)` renders with the display's values. A kind that knows something the sender does not, such as which
of a dialog's own texts explains a refused answer, adds it with `viewer.text(content, values)`: the text and the texts
it references see the values, so an administrator places `{error}` where it belongs in a language file.

A part that still waits is dropped when its `Showing` is closed. A kind that leaves a record, as chat does, returns
`true` from `staysWhenClosed()` and is still shown at the next `retry`.

An addon adds the kind before the display file that names it, and takes both away in the opposite order:

```java
messenger.parts().add("dialogs", new DialogKind(dialogs));
messenger.displays().add("dialogs", folder.resolve("display.yml"));

messenger.displays().remove("dialogs");
messenger.parts().remove("dialogs");
```

```yaml
credential.password:
  chat: false
  dialog: login
```

`requires` works on every kind; a part written as one value then has it as `text`:
`dialog: { text: login, requires: [...] }`. For `Display` fields of a config, give the module the messenger's kinds:
`new KeystoneModule(conditions, messenger.parts())`. Sending a part whose kind was not added is refused.

## Languages

A recipient's languages are, in order: the language the player chose in Intercept, when Intercept runs on Paper,
Velocity or NeoForge, those of the plugin's own resolvers, the client's language, and the fallback. On Paper, list
Intercept under `softdepend`, and never relocate `me.whereareiam.intercept`: its API is loaded from Intercept. A plugin that
stores a player's choice itself adds a resolver:

```java
.languages(languages -> languages
		.fallback(Locale.ENGLISH)
		.resolver(recipient -> recipient.uniqueId().flatMap(storedLanguages::get)))
```

A server that speaks one language whatever its players' clients are set to leaves the client's language out with
`.clientLanguage(false)`: players then read the language of a resolver, or the fallback.

## Hold texts until a player is ready

A rule given to the builder holds the texts sent to a player, such as before they log in; the plugin releases them
in order when the player is ready:

```java
PaperKeystone.messenger(plugin)
		.semantica(semantica)
		.hold(recipient -> !loggedIn(recipient))
		.build();

messenger.release(player);   // after login
messenger.discard(player);   // when they leave; also drops parts waiting for a retry
```

The console is never held. At most 256 texts are held per player; past that the oldest is dropped.

## Show a part once the client can

The rule holds a whole text. When a client can show some parts of it and not others, such as a dialog but no chat on
the loading screen, the plugin's own `Recipient` says which kinds it sees now. The other parts wait, and `retry` shows
them:

```java
public final class GameRecipient implements Recipient {
	// name(), uniqueId(), clientLanguage() and audience() as above

	@Override
	public boolean sees(PartKind<?, ?> kind) {
		return player.isInWorld() || kind.part() == DialogPart.class;
	}
}

messenger.retry(player);     // the player joined a world
messenger.discard(player);   // the player left
```

A recipient sees every kind unless it says otherwise. The console is never asked. At most 256 parts wait per player;
past that the oldest is dropped, and a recipient without a unique id never gets a part it could not see.

## What players write

`Markup` reads a chat message with only the tags a policy allows, and the legacy codes a filter accepts:

```java
Markup<Component> markup = PaperKeystone.markup(TagPolicy.of(TagPolicy.Group.COLOR, TagPolicy.Group.DECORATION))
		.legacyCodes(code -> !(code instanceof LegacyCode.Reset));

Component text = markup.read(typed);
```

A legacy code counts at the start, after whitespace, after another code or after a tag, so `R&D` stays as typed.
A colour ends the colours and decorations before it, as in the vanilla client.

## The console and the start banner

Texts sent to the console are written to the plugin's log with ANSI colours, in the fallback language. A
translatable component, such as a block's name, is written in the words the server has for it, else its fallback, else
its key. Velocity knows few of the game's texts, and on Bukkit and BungeeCord an unknown text is written as its key even
when it has a fallback, since adventure-platform leaves the fallback out. A banner prints its lines between empty lines:

```java
messenger.print(Banner.of(
				Content.of("<gold>  █▀ █▀▀   <white>MyPlugin v<gray>{version}"),
				Content.of("<gold>  ▄█ █▄▄   <white>Platform: <gray>{platform}"))
		.with("version", version)
		.with("platform", "Paper"));
```

## Building

```sh
./gradlew test build
```

`VERSION=<version> ./gradlew publishToMavenLocal` lets a plugin build against a local version.
