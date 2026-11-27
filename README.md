# Tsurugi (Muramasa-style power armor) – Forge 1.20.1 + NeoForge 1.21.1

Two sibling projects with identical gameplay:

- `tsurugi-forge-1.20.1/` – Forge 47.3.0, Java 17, ForgeGradle 6
- `tsurugi-neoforge-1.21.1/` – NeoForge 21.1.172, Java 21, ModDevGradle

## Build

```
cd tsurugi-forge-1.20.1      # or tsurugi-neoforge-1.21.1
gradle wrapper --gradle-version 8.8   # once, if you have no wrapper
./gradlew build               # jar ends up in build/libs/
./gradlew runClient           # to test
```

**Not compiled yet.** I had no network access, so neither project has been built or run.
Expect to fix a few API mismatches. The plugin versions (`net.neoforged.moddev` 1.0.21,
NeoForge 21.1.172) may also need bumping to current ones.

## Gameplay

**Craft the Tsurugi Core**: 4 netherite ingots (corners), 4 diamonds (edges), nether star (center).

**Carrying the core** (anywhere in the inventory) turns on the sensors, range 40 blocks (64 when piloting).
Flagged entities get a see-through outline box, plus an action-bar summary and a chime for new threats:

| Colour | Meaning |
|---|---|
| Orange | Hostile (`Enemy` or MONSTER category, so modded mobs are included) |
| Red | Any mob targeting a player, or aggressive |
| Yellow | Acting: swinging its arm (mining/attacking, including other players and modded miners), a player who just broke a block, an Enderman carrying a block |
| Magenta | Danger: fusing creeper, lit TNT |

Your own pets, team members and player-made iron golems are ignored.

**Boarding**: right-click the core, or press `V`. You get the four armor pieces and the Type-00 blade.
Displaced armor goes back to your inventory. Disengage the same way. Suit pieces cannot be dropped, and the
suit dissolves if you lose the core.

**Armor**: 24 armor points, 4 toughness, 0.2 knockback resistance, unbreakable. Fall damage is cut heavily
(first 20 blocks free, then 25%). Elytra-style wall crashes do 25% damage. The chest frame is an elytra, so
jump in the air to glide.

**Thruster**: hold `R`. While gliding you get a firework-style speed-up. On the ground you launch.
In the air you get a steered jet with partial lift. Flame and sound effects play.

**Blade, left click**: a long slash that follows your flick. Flick the mouse horizontally, vertically or
diagonally just before clicking and the cut takes that orientation (snapped to 0/45/90/135 degrees; with no flick
it's the diagonal downward cut).
- Cuts a line about 9 blocks long, 2 blocks deep, following the surface.
- Breaks only soft blocks (hardness 2.5 or less: dirt, sand, gravel, logs, leaves, stone, cobble). Ores,
  deepslate and block entities are untouched.
- Breaks go through `destroyBlock`, so claim and protection mods can veto them.
- Hits every living thing in the blade's plane within about 7 blocks, 34 damage (17 hearts).
- 0.6 s cooldown.

**Power**: runs on your hunger bar.
- Wearing the suit: 0.002 exhaustion per tick, which is about 0.6 hunger per minute.
- Gliding: 0.15 exhaustion per second.
- Slash: 0.6 exhaustion, plus 0.03 per block cut.
- Thruster: 0.02 exhaustion per tick (about 6 hunger per minute of continuous boosting).
- Below 5 hunger points, the thruster, slash and flight shut down. This protects you from starving.
  Armor stays on, and the blade behaves as a normal heavy sword.
- Creative mode is free.

Balance constants are at the top of `TsurugiSuit` and `SlashHandler`.

## Known limitations

- Textures are generated placeholders: pixel-art icons and a procedural armor skin.
- Wings: the vanilla elytra wings show while the suit is powered, because the chest frame counts as an elytra.
- Stone cut by the slash drops nothing, because the blade isn't a pickaxe.
- Armor you were wearing is returned to the inventory on boarding, but is not re-equipped on disengage.
- Slash direction comes from client mouse movement and is trusted by the server.
- Config uses constants, not config files.
