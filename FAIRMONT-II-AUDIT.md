# Fairmont Avenue II · What the existing game does

Read-only inspection of `Fairmont-Avenue-II-Prism.zip`, version 2.0.0. The paths below are relative to the ZIP. The function names refer to `.minecraft/saves/Fairmont/datapacks/fairmont/data/j/functions/`. These are static findings. They do not establish how the game feels or performs in play.

## Why the neighborhood feels staged

| What the player sees | How it works in II | Consequence for the rebuild |
| --- | --- | --- |
| A story that starts automatically | `tick.mcfunction` checks birch planks at one coordinate and air at another, then runs for a single player. `Director.run` also requires a scoreboard value of 214, a team name prefix and exactly one player. | Give the campaign an explicit save identity. Ordinary terrain edits should never disable the story or accidentally start it in survival. |
| A cast of people | `Source/script.py` summons named armor stands. `Cast.java` draws a shared humanoid model over them, with accessories, gestures and poses keyed to scene and line numbers. The cast helper removes earlier actors. | Each person needs a lasting identity, body, current task and knowledge. A director can request a performance from that person and then release them back to their routine. |
| Pedestrians | `Source/neighbors.py` defines seven locals. `town/walk.mcfunction` moves Miles and Sol and their labels left and right on a 200-tick loop. Conversation changes by story range and a few flags. | Let work, travel, commitments and interruptions determine where people go. Someone who witnessed an incident should be able to talk about it somewhere else. |
| Dialogue and facial reactions | `Panel.message` parses spacing and a trailing arrow in action-bar text. `Cast.draw` uses the displayed speaker and a short timer to gesture. | Give each spoken line an actor ID, subtitle, timing, performance cue and optional recording. The game should still know who is talking if captions are off. |
| A changing Jeff | `Look.java` reads four scoreboard teams. `JeffLayer.java` attaches hair, wrap and hood pieces. The four skins and detail texture are duplicated identically in the JAR and world resource pack. The hospital mirror in `Source/story.py` is a separate pixel mosaic. | One appearance state should drive the playable body, NPC, first-person arms, portraits and mirror. A damaged sleeve must agree in all views. |
| Combat and interaction | `Director.java` consumes scoreboard jobs, resolves a `Bout` or `Activity` and sets a completion score. `resolve.mcfunction` routes that number back to a scene. `Controls.java` temporarily selects a hotbar slot. | Separate ordinary input from a timed performance. Make contact, misses and recovery part of the encounter. Preserve the player's selected item and restore control after pause, interruption or exit. |
| Postgame | `exit/54` enters scene 999. `ending` and `night/play` provide exploration, statistics and an optional three-round nightmare. `reset` clears inventory, effects and cast, changes game mode and resets progression. | Continue the same town past the last night. Keep chapter replay separate from the ongoing save. Never use the old reset path in a normal world. |
| An apparent edge of town | `Source/city.py` builds a barrier perimeter. `free.mcfunction` can rescue an out-of-bounds player in story mode. `Source/sky.py` also builds a separate skyline. | Treat exits as actual routes with destinations. Reserve room for later districts and keep recovery tied to a particular activity when needed. |

## Reuse boundaries after the creative review

- **Story reset.** Retire the reboot plot, scene numbering, character biographies, relationship beats, dialogue, journals and ending. Earlier suggestions about the rooftop light and headphones have been withdrawn. Keep the idea of remembering specific things the brothers did together. Write those events for the classic story.
- **The place.** Audit the house shells, roads, shops, lake and medical center as construction assets. Rebuild the street around the bus stop, Billy's house, school route and the later witness's address. Retire old household names, story signs and scripted placements. Check doors, stair clearances, sightlines and resident routes before reusing buildings.
- **The sound.** The resource pack has 14 Ogg files, including the porch, video shop, ward and headphone themes, ringing, heartbeat and knife sounds. Keep originals separate from new mixes. Audition them against the new scenes before deciding which to retain.
- **Accessibility and testing.** Keep the ability to reduce camera interference, get directions and bypass a stuck challenge. The supplied `Source/qa/Sim.java` and `Knife.java` illustrate deterministic checks for the old mechanics. Neither exercises the Minecraft client, town navigation or save continuity.

## Verification record

- Archive SHA-256 `3ace9dc2dba59e89baaa0c97a55c836243da58991bb3641f51d6f3774cd556a6`. The outer ZIP, nested mod JAR and world resource ZIP passed archive integrity checks.
- Counted 54 entries in `Source/steps.json` and 363 packaged function files. Inspected source alongside the packaged function paths above.
- The installed Prism copy's JAR, world resource ZIP and load function match the supplied archive byte for byte. The player's save state was not used as a template.
- Java 17, Minecraft 1.20.1 and Fabric development files are present. The instance specifies Loader 0.16.14. The local Gradle cache also contains Loader 0.15.11. Verify the actual release configuration in Prism.
- Blockbench MCP 1.10.1 answered a local connection and reported Blockbench 5.2.4 with rigged model and animation formats. No project was open during that check. Model export, playback and in-game rendering remain untested.

## Checks for the replacement

1. Start a fresh campaign, walk away during an optional conversation and return after the shop closes. The clerk should finish the shift and retain the conversation.
2. Interrupt a scene during navigation, a line, combat wind-up and recovery. Test pause, save and quit, reload, death, chapter retry and leaving the world. No duplicate people, repeated one-off rewards, stuck camera, stray audio or lost inventory.
3. Unload both ends of a route. Advance across midnight, then enter from the destination side. Exactly one resident should be present at a plausible point in their schedule. An unseen event should still be unknown to them.
4. Play through the transition to free roam. Return to a previously visited address and verify a specific consequence from the campaign. Save and reopen. Repeat with a second save to catch leaked state.
5. Enter an ordinary survival world with the same JAR. Verify ordinary controls, sleep, inventory, respawn, travel and terrain. Exercise Jeff's survival behavior without the Fairmont map, functions or scoreboard.
6. Add a new district to a copy of a completed save. Check existing homes, routes, memories, story outcomes and player possessions before and after the update. A missing optional story must not strand a resident or prevent loading.
7. Run the built Prism archive on a fresh profile. Measure the full critical path separately from optional exploration, retries and postgame. Record timing and problems seen in play.
