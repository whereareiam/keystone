# AGENTS.md

Keystone delivers the texts of a Minecraft plugin; Semantica resolves and renders them. A plugin sends a
Semantica `Message` or a `Display` to its senders through a `Messenger`; Keystone resolves it in each recipient's
languages, fills the recipient's placeholders into the literal parts, renders it with the plugin's `TagPolicy`
(once per distinct result) and shows each part (chat, action bar, title, boss bar, sound). Beside the messenger
stand tools a plugin uses on their own: `Markup` for player text, the Configura module for `Content` and `Display`
fields. Keystone keeps no settings file; plugins configure it through a platform's entry class.

## Modules

```text
keystone-api/                 contracts and models                         :keystone-api
keystone-common/              messenger, delivery, display files,          :keystone-common
                              languages, holding, markup and legacy
                              codes, console, Configura
keystone-platform/
  common/                     MessengerBuilder, the Adventure 4 and 5      :platform-common
                              formats of Semantica
  type/
    platform-bukkit/
      common/                 shared by Bukkit and Paper                   :platform-bukkit-common
      bukkit/                 adventure-platform-bukkit, Adventure 4        :platform-bukkit-bukkit
      paper/                  Paper's own Adventure, Adventure 5 format     :platform-bukkit-paper
    platform-proxy/
      velocity/               Velocity's own Adventure, Adventure 5 format  :platform-proxy-velocity
      bungeecord/             adventure-platform-bungeecord, Adventure 4    :platform-proxy-bungeecord
    platform-neoforge/        adventure-platform-neoforge, built per        :platform-neoforge-1-21-1
                              Minecraft version, 1.21.1/ to 26.3/          ... :platform-neoforge-26-3
                              (ModDevGradle)
keystone-integration/
  integration-placeholderapi/   text placeholders, Bukkit and Paper        :integration-placeholderapi
  integration-papiproxybridge/  text placeholders, proxies                 :integration-papiproxybridge
  integration-miniplaceholders/ tag placeholders, Paper and Velocity       :integration-miniplaceholders
  integration-conditia/         who sees a part, through the plugin's Conditia :integration-conditia
  integration-intercept/        language resolver, Paper, Velocity, NeoForge     :integration-intercept
```

- `keystone-api` is what plugins compile against: `Messenger`, `Recipient`, `Displays`, `Markup`, `Placeholders`,
  `LanguageResolver`, `model/` (`Display`, `Banner`), `type/` (`LegacyCode`, and in `type/part/` the `Part`s and the
  `PartKind` contract) and `exception/`. Public API: every change is compatibility-sensitive and needs complete Javadocs.
- A platform's entry class (`PaperKeystone`, `BukkitKeystone`, `VelocityKeystone`, `BungeeKeystone`,
  `NeoForgeKeystone`) starts a messenger over the platform's senders or, given a function that returns a
  `Recipient`, over the plugin's own sender type, and hands out `markup(policy)`. Keystone never picks recipients:
  the plugin passes them; `Messenger#recipient(sender)` tells libraries, such as Commandant, how it sees one.
- What a player is not shown now is kept in one of two ways: the builder's `hold` rule keeps whole texts until
  `release`, and a part waits until `retry` when its recipient does not see its kind (`Recipient#sees`) or the kind
  answers `notYet`. Closing a `Showing` drops both, except waiting parts of a kind that `staysWhenClosed`, as chat does.
- `keystone-common` holds the logic; a platform only adapts it through `Platform` (console, log,
  the flattener that words translatable components for the console, later tasks) and its `Recipient`s, picks Semantica's Adventure format through `render/AdventureFormat`, and names its own text type
  through `render/PlatformText`: a messenger is `Messenger<S, T>` and a markup `Markup<T>`, so what Keystone hands a
  plugin, and takes from it, is the text it works in (Adventure's `Component`; on NeoForge the one the mod names,
  `NeoForgeText`), never a conversion the plugin makes. A display is read through classes Jackson binds (`configura/DisplayDocument` and the
  document of each kind), never by walking nodes by hand. Its test fixtures (`testFixtures`) give every module's tests a platform,
  recipients that record what they are shown, and a Semantica with English and German texts.
- Every part, Keystone's own too, is read, written, worded for the console and shown by its `PartKind`
  (`keystone-common`'s `part/`). Delivery, the console and display files ask `Parts` for the kind and never name a
  part: no `switch` or `instanceof` over parts there. `Messenger#word(recipient, display)` alone is about `Chat`.
  `verifyParts`, part of `check`, fails one that does.
- What a message is (`MessageKind`) and what it is about (its topic) come with the message. `render/Frames` puts the
  frame of the kind, a text of `FrameMessages` (`frame.*`), around the rendered text of the parts whose kind is
  `framed()`, which is the chat alone, and `DisplayLayers` puts a kind where it belongs when no display file lists the
  key. The frame travels on the `Display`, so values added to it later still reach the text. Frames use named styles
  only; colours are the palette's.
- Keystone's own classes use only Adventure API that versions 4 and 5 share, so one jar serves both; the platform
  module brings `format-adventure-v4` or `-v5`. Only a platform passes Adventure on, the one it runs on; every other
  module keeps its own (`compileOnly`, never `api` or `compileOnlyApi`), so a plugin compiles against its platform's
  Adventure. `verifyAdventure`, part of `check`, fails a module that breaks this.
- An integration is an `Integration`: the plugin it needs by name and what it installs. Its class names none of the
  other plugin's types; the class it installs does. The builder installs it only when the platform reports the
  plugin. No reflection: presence comes from the platform's plugin manager.
- A new platform joins the group it shares code with; a group gets its `common/` once two members share something.
- The NeoForge platform compiles against Minecraft through ModDevGradle, whose settings plugin puts the repositories
  of Minecraft and NeoForge in `settings.gradle.kts`. It is built once per Minecraft version, since each needs its own
  adventure-platform-neoforge: a folder named after the version, such as `platform-neoforge/26.1/`, is a project
  (`:platform-neoforge-26-1`, published as `keystone-platform-neoforge-26.1`) whose build file calls
  `neoForgeLine(...)` (`neoforge-line` convention, `NeoForgeLine.kt`) with the line's Java and Adventure. Code every
  line shares goes in `platform-neoforge/src/`; a version folder's own `src/` holds only what changed in that version,
  and each file serves the later versions until one of them holds a file of the same name. So `GameProfiles` is in
  `1.21.1/` and `1.21.11/`, `NeoForgeFormat` (Semantica's format) in `1.21.1/` for Adventure 4 and `26.2/` for
  Adventure 5, the tests' `GameFixtures` in `1.21.1/`, `1.21.11/` and `26.3/`, and `26.1/` holds a build file alone.
  NeoForge and adventure-platform-neoforge come from the catalog under the line's version (`neoforge-26-1`,
  `adventure-platform-neoforge-26-1`); Dependabot updates them only within their line. A new Minecraft version is a
  new folder and its two catalog versions, with sources only for what the game changed.
- NeoForge loads a jar that names no type of its own as a library, which reads neither Minecraft nor the mods; so
  every jar a line brings whose classes refer to them, the line's own and `integration-intercept`, is a game library
  (`FMLModType: GAMELIBRARY`) through the `neoforge-game-library` convention. `verifyGameLibraries`, part of each
  line's `check`, fails a jar that refers to them without it. Its tests run inside NeoForge (`unitTest`), as the test
  mod `keystone_test`, so that Minecraft's types initialise, and mock adventure-platform's audiences. A line on
  Adventure 4 (up to 26.1) brings Adventure 4.26.1 (`adventure-neoforge`): Semantica's format for Adventure 4 needs
  4.25, above the Adventure adventure-platform-neoforge nests. The test mod nests the line's Adventure too, since
  NeoForge would otherwise load the older one adventure-platform-neoforge nests; `AdventurePlatformTest` checks that,
  and that adventure-platform-neoforge knows every sound source and boss bar of it. From 26.2 the lines run on Keystone's Adventure 5.
- Artifacts are published as `me.whereareiam:keystone-<project>`, such as `keystone-api` or
  `keystone-platform-bukkit-paper`.

## Build and test

- `./gradlew test build` builds everything and runs the tests; Java 21, whichever Java runs Gradle, and Java 25 for
  NeoForge's lines from 26.1.
- `VERSION=<version> ./gradlew publishToMavenLocal` lets a plugin build against a local version.
- Semantica comes from the registry, as a release or a development build (such as `0.0.1-dev.61+e30438f`); `gradle/libs.versions.toml`
  names it.
- Intercept's API (`me.whereareiam.intercept:api`) comes from the registry, as a release or a development build;
  `gradle/libs.versions.toml` names it.
- Paper's tests run on the Adventure of the Paper API they compile against (`adventure-paper`), since its types are
  built on it.

## Pull requests and releases

Build each change in its own `feature/...` branch and merge it into `dev` through a pull request.
Every pull request is checked for its title and label and runs the tests. Publishing a release draft
tags `dev` (tags are the bare version, such as `2.0.0`), publishes the Maven artifacts and attaches
the jars. A manual run of `Development build` publishes the selected branch as the next
release with the commits since the last one and its commit (`3.0.0-dev.17+a92e014`, devops' `release/version/resolve`): to Maven, and as a GitHub pre-release of that name with the jars and the
changes since the previous pre-release (the release categories of `.github/release-drafter.yml` under a
development heading; the steps are devops' `release/notes/compose`, `release/prerelease/create` and
`release/files/attach`, the last one shared with the release). The workflow token makes it, so it starts
no release workflow and the release draft keeps counting from the last release. Shared steps come from
`whereareiam/devops`.

### Release notes

A merged pull request lands in the release draft as `* <title> ([#<number>](<url>))`, under the
category of its label. Readers are plugin developers.

- Titles use `Area: Description`, with a past-tense description of what changed for a plugin:
  `Introduced`, `Changed`, `Fixed`, `Removed`.
- Areas: `Recipients` (sending, holding, the console), `Displays` (parts and display files), `Languages`,
  `Placeholders`, `Markup` (player text and legacy codes), `Configuration` (the Configura module), `Platforms`.
  Add an area only for something plugins recognise by that name, such as a new platform or integration, and add it
  to this list in the same pull request.
- Never use module or class names such as `Common` or `API` as an area.

| Label | Use for |
| --- | --- |
| `feature` | something new for plugins |
| `change` | changed behavior or API |
| `bug` | a fix for a bug that shipped in a release |
| `dependencies` | a library update |
| `skip-changelog` | refactors, build, CI, tests and documentation, and fixes of bugs that never shipped |

Add `major` next to the category when plugins must change their code on upgrade.

Text written by hand, the subtitle, the summary and upgrade notes, lives in `.github/release-notes.md`;
it replaces the draft's placeholders while its `version` matches the drafted version. The release
workflow stops while a placeholder is left.
