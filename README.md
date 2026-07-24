# AIBot Companion

A Fabric mod that turns chat commands into actions, using **Baritone** for
movement/mining/pathfinding and **Groq** (an LLM API) to understand phrasing
that isn't an exact command. It listens for one trusted player's chat and
reacts to things like:

```
bot kill Steve
bot kill zombie
bot mine diamond_ore
bot follow Steve
bot come
bot protect
bot equip
bot enchant
bot goto 100 64 -200
bot stop
bot status
go get some iron and gear up          <- free-form, goes through Groq
```

## Read this first: what "the bot" actually is

**Baritone automates your own client's player character.** It is not a
separate NPC that spawns in the world. So there are two ways to use this:

1. **Single account, command yourself.** You type `bot mine iron_ore` in
   your own chat and your own character starts mining. Simple, but "protect
   me" / "follow me" / "come" don't make much sense here since the bot *is*
   you.
2. **A companion/alt account** (the more "bot in the game" experience most
   people picture). Run this mod on a second Minecraft account/client. Set
   `ownerName` in the config to your main account's name. Now the alt
   character can `follow`/`protect`/`come to`/`kill for` your main character,
   in response to commands typed by your main account in chat.

Set `ownerName` in `config/aibot.json` to whichever player's commands should
be obeyed (leave blank to mean "only obey myself," useful for mode 1).

## What's implemented vs. what's a scaffold

Working, end-to-end:
- **kill** - finds a named player or mob type nearby, paths to melee range with
  Baritone, then attacks until it's dead or lost (`bot/CombatEngine.java`).
- **mine** - wraps Baritone's own mining process directly.
- **follow** / **come** - wraps Baritone's follow process / a one-shot approach.
- **protect** - watches for hostiles near the owner and fights them; patrols
  near the owner when the area's clear.
- **equip** - shift-clicks your best owned armor into place and swaps your
  best sword into your held hotbar slot (real slot-click packets, works in
  multiplayer).
- **goto x y z** - direct Baritone pathing.
- Free-form phrasing via Groq, e.g. "can you go kill that skeleton for me".

Deliberately partial (see the code comments for why):
- **enchant** - walks to the nearest enchanting table and stops; it does not
  pick an enchantment for you. Choosing a "good" enchantment is a judgment
  call, not something worth silently automating.
- **progress ("beat the game")** - a small linear wood → stone → iron
  gathering scaffold, nothing more. A real autonomous full-game playthrough
  (crafting decisions, smelting, Nether, End fight) is genuinely its own
  project - the mature open-source example is
  [AltoClef](https://github.com/AltoClef/AltoClef), built specifically for
  this on top of Baritone with a much larger task/state-machine framework
  than this mod has. `ProgressTask.java` is written so you can add more
  `Stage`s if you want to keep extending it yourself.

## Getting an actual .jar

This zip is source code, not a compiled mod - compiling needs internet access
to pull Minecraft/Fabric/Yarn/Baritone artifacts, and to keep things simple
it also doesn't bundle a Gradle wrapper (`gradlew`), so you need Gradle
itself either way. Two options:

**Option A - let GitHub build it for you (no local install at all).**
Push this folder to a new GitHub repo (or use "Add file → Upload files" in
the GitHub web UI). `.github/workflows/build.yml` is already set up to
install JDK 21 + Gradle, fetch the Baritone jar, build the mod, and attach
the resulting `.jar` to the workflow run as a downloadable artifact -
check the repo's **Actions** tab after pushing.

**Option B - build locally.** Install JDK 21 and Gradle 8.8, then from this
folder run `gradle build` (not `./gradlew`, since there's no wrapper here).
The output lands in `build/libs/`.

### 1. Prerequisites (Option B only)
- JDK 21 (`java -version` should say 21).
- Gradle 8.8 (matches the Loom 1.6 plugin version used here).
- A Minecraft account with a launcher that supports custom profiles
  (the official launcher, Prism, MultiMC, etc).

### 2. Get a matching Minecraft/Fabric project

This is pinned to **Minecraft 1.21.1** because that's the newest release with
an official Baritone Fabric build (v1.11.2) at the time this was written.
There is no official Baritone build for the newer 26.x "game drop" versions
yet (see open GitHub issues on cabaletta/baritone if you want to check
whether that's changed).

The `build.gradle` / `gradle.properties` / `fabric.mod.json` here should work
as-is, but Minecraft modding toolchains move fast. If the build fails
resolving `yarn_mappings` or `fabric_version`, generate a fresh 1.21.1
template at **https://fabricmc.net/develop/template/** and copy the exact
version numbers it produces into `gradle.properties` - that generator is
always more current than any numbers hardcoded here.

### 3. Get Baritone

Download **`baritone-api-fabric-1.11.2.jar`** from the official releases:
https://github.com/cabaletta/baritone/releases/download/v1.11.2/baritone-api-fabric-1.11.2.jar

(If you're using Option A, the workflow fetches a copy into `libs/` for you
automatically - but you still need your own copy in your Minecraft `mods/`
folder, below, since that's a separate machine.)

Put a copy in **two** places:
- `libs/baritone-api-fabric-1.11.2.jar` in this project (so it compiles
  against Baritone's API).
- Your Minecraft `mods/` folder (so Baritone actually runs at game time -
  this mod calls into it, but doesn't bundle it).

You'll also need **Fabric API** in your `mods/` folder (get the build that
matches 1.21.1 from https://modrinth.com/mod/fabric-api or CurseForge).

### 4. Build (Option B)

```
gradle build
```

The output jar lands in `build/libs/aibot-1.0.0.jar`. Copy it into `mods/`
alongside Baritone and Fabric API, then launch the matching Fabric 1.21.1
profile.

### 5. Configure

On first launch it writes `config/aibot.json`:

```json
{
  "ownerName": "",
  "triggerWord": "bot",
  "groqApiKey": "",
  "groqModel": "llama-3.1-8b-instant",
  "protectRadius": 16.0
}
```

- `ownerName`: see "who is the bot" above.
- `triggerWord`: the word that must start a chat line for it to count as a
  command, e.g. `bot kill Steve`.
- `groqApiKey` / `GROQ_API_KEY` env var: get a key at
  https://console.groq.com/keys. **Prefer the environment variable** over
  writing the key into the config file, since that file isn't encrypted.
  Leave both blank to disable the natural-language fallback - the exact
  commands (kill/mine/follow/come/protect/stop/equip/enchant/goto/status)
  work fine without any API key or network access.
- `groqModel`: current model IDs are listed at
  https://console.groq.com/docs/models. `llama-3.1-8b-instant` is fast and
  cheap, which matters here since it's on the critical path of "you typed a
  command and are waiting for your character to move."

## A note on fair play

Auto-approaching and attacking a target (the `kill`/`protect` behavior) is
functionally similar to a "kill aura" assist. Many multiplayer servers
explicitly forbid this kind of automation and run anti-cheat that can detect
Baritone-style movement, even though Baritone and this mod are ordinary,
legal client software. Use this against mobs, or against other players only
on servers/worlds where everyone involved has agreed assist mods are fine.

## Troubleshooting

- **Compile errors mentioning `baritone.api.*`**: Baritone's API is stable
  but not perfectly frozen across every point release. Check
  https://baritone.leijurv.com/ (Javadocs for the release you downloaded) for
  the exact method name/signature and adjust the one call site - the rest of
  the mod doesn't need to change.
- **Nothing happens when you type a command**: check `ownerName` matches
  your (or the commanding player's) exact in-game name, and that the line
  actually starts with your configured `triggerWord` followed by a space.
- **"I don't understand ... and no Groq API key is configured"**: either use
  one of the exact commands, or set `GROQ_API_KEY`.

## Project layout

```
src/main/java/com/aibot/
  AIBotMod.java              entry point, wires everything together
  config/AIBotConfig.java    config/aibot.json load/save
  ai/BotCommand.java         normalized instruction shape
  ai/GroqClient.java         Groq HTTP call + JSON parsing
  command/CommandParser.java exact-phrase fast path (no network)
  command/ChatCommandListener.java   owner check + trigger word + dispatch
  bot/BotBrain.java          owns the one currently-running Task
  bot/CombatEngine.java      approach-then-attack, shared by kill/protect
  bot/TargetFinder.java      find a player/mob entity by name or type
  bot/tasks/*.java           one file per behavior (Kill/Mine/Follow/...)
```
