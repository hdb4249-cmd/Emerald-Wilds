# IDE Master Prompt: *Emerald Wilds* — Jungle Adventure Board Game (Android)

> **How to use this file:** Drop this Markdown file directly into your AI coding IDE (Android Studio with Gemini, Cursor, Windsurf, or VS Code) along with the **3 generated UI reference snaps** (Main Gameplay Board, Event Card & Combo Modal, and Expedition Lobby). Tell the IDE to execute **Phase 1 through Phase 5** sequentially.

---

## 1. Role & Project Objective

Act as a **Senior Android Game Engineer and Technical Game Designer**. Build a complete, polished, offline-first Android mobile board game inspired by classic mystical jungle board-game adventures (*Jumanji*-style atmosphere, original IP titled **Emerald Wilds**).

- **Platform:** Android (Min SDK 26 / Android 8.0+, Target SDK 35, Portrait `9:16` primary orientation).
- **Recommended Tech Stack:** Kotlin, Jetpack Compose (UI & HUD), Compose `Canvas` / custom 2D board renderer with spring physics animations, Kotlin Coroutines & `StateFlow` (MVI/MVVM game engine), Room or Jetpack DataStore (progression, unlocked themes, high scores), Android `SoundPool` + `Media3 ExoPlayer` (audio), and **Google Mobile Ads SDK (AdMob)** + **Google UMP SDK** (consent).
- **Core Hook:** 3 to 6 players (Pass-and-Play humans + smart AI bots) race along a winding 60-tile carved mahogany jungle spiral toward the glowing **Emerald Temple**. Every turn triggers tactile dice physics, color-coded tile events (**25 Red Hazards**, **25 Green Boons**, **25 Blue Wildcards**), and an **Emergent Combo Engine** where items, character passives, active curses, and global jungle weather combine into unexpected chain reactions.

---

## 2. Core Gameplay Rules & Turn Loop

### 2.1 Match Setup (3 to 6 Players)
- Support **3, 4, 5, or 6 players** in any mix of **Human (Pass-and-Play)** and **AI Bot** (Easy / Tactical).
- Each player picks a unique **Explorer Character** (no duplicates in a match).
- Starting stats for every player:
  - **Board Tile:** `0` (Base Camp)
  - **Health:** `3 Hearts` (Max `4 Hearts`)
  - **Gold:** `100 Coins`
  - **Inventory:** `0 / 3` active gear/relic slots
  - **Status Effects:** Empty list (supports timed buffs/debuffs like `Shielded`, `Poisoned`, `DoubleRoll`, `Rooted`, `Cursed`)

### 2.2 Board Layout (60-Tile Spiral)
- Render a carved wooden spiral path of **60 tiles** converging inward toward Tile `60` (**Heart of the Emerald Temple**).
- Tile distribution (randomized per match with balanced spacing so no 3 identical Red tiles appear consecutively):
  - **20 Red Tiles** (Hazard — Negative)
  - **18 Green Tiles** (Boon — Positive)
  - **16 Blue Tiles** (Wildcard — Positive, Negative, or Player Choice)
  - **5 Neutral Camp/Crate Tiles** (Safe breather / minor gold +20)
  - **1 Center Finish Tile (`#60`)** — *Heart of the Emerald Temple*
- **Win Condition:** First player to reach Tile `60` with at least `1 Heart` wins. (Include a lobby toggle for *"Exact Roll to Enter Temple"* — if overshot, bounce back the excess tiles.)
- **Elimination & Revival:** If a player drops to `0 Hearts`, they lose `50%` of their Gold, respawn `6` tiles behind their current position on their next turn with `2 Hearts`, **OR** may watch an optional **AdMob Rewarded Ad** for an immediate *Emergency Revive* on the spot with `2 Hearts`.

### 2.3 Turn Execution Pipeline
1. **Start of Turn:** Tick down timed status effects (e.g., Poison deals damage unless cured; Rooted skips movement unless Machete is used). Highlight active player in the Top HUD.
2. **Pre-Roll Action (Optional):** Player may activate a usable Inventory Relic or Character Passive.
3. **Dice Roll:** Tap **ROLL DICE** (or shake phone via accelerometer). Animate 2 carved ivory dice (`1–6` each, total `2–12`, or single die when `Slowed`) with bounce physics, dice-rattle SFX, and haptic feedback.
4. **Pawn Movement:** Animate the explorer pawn hopping tile-by-tile (`160ms` per hop) with footstep SFX and dust/leaf particle bursts.
5. **Tile Resolution + Combo Check:**
   - Draw a non-repeating event from the landed tile's color deck (reshuffle only when deck is exhausted).
   - Run the **Combo Engine** (`ComboResolver.evaluate(player, landedEvent, globalWeather, allPlayers)`).
   - Display the **Event Card Modal** (matching UI Snap #2) with illustration, effect description, any triggered **COMBO!** banner, and optional **Watch Ad to Re-Roll** button (1x per player per match on Red/negative Blue tiles).
6. **End of Turn:** Apply state mutations, update HUD, check win condition, advance to next player.

---

## 3. Complete 75-Event Tile Registry

Store all 75 events in a structured JSON/Kotlin data registry (`TileEventRegistry.kt`) so every event has: `id`, `color`, `title`, `description`, `tags` (used by the Combo Engine), `effectType`, `magnitude`, and `sfxKey`.

### 3.1 Red Tiles — 25 Jungle Hazards (Negative)

| ID | Event Name | Gameplay Effect | Tags |
| :--- | :--- | :--- | :--- |
| R01 | **Quicksand Pit** | Sink in! Move back 3 tiles and lose next turn unless holding Rope. | `TRAP`, `TERRAIN` |
| R02 | **Venomous Viper** | Lose 1 Heart and gain `Poisoned` (lose 20 Gold next 2 turns). | `POISON`, `BEAST` |
| R03 | **Carnivorous Vines** | Gain `Rooted` (skip next movement roll). | `PLANT`, `TRAP` |
| R04 | **Monsoon Mudslide** | Slide back 4 tiles; sets Global Weather to `Monsoon` (2 rounds). | `WEATHER`, `TERRAIN` |
| R05 | **Stampeding Rhinos** | Knocked back 5 tiles; any player you pass also moves back 2 tiles. | `BEAST`, `STAMPEDE` |
| R06 | **Cursed Idol** | Gain `Hexed` (next Green tile you land on becomes a Red tile). | `CURSE`, `MAGIC` |
| R07 | **Swarm of Hornets** | Lose 1 Heart and move back 2 tiles. | `BEAST`, `POISON` |
| R08 | **Dart Trap** | Lose 1 Heart unless holding a Shield. | `TRAP`, `POISON` |
| R09 | **Thieving Monkeys** | Lose 1 random Inventory item (or 60 Gold if inventory is empty). | `BEAST`, `THEFT` |
| R10 | **Collapsing Rope Bridge** | Move back 6 tiles. | `TERRAIN`, `FALL` |
| R11 | **Blood-Moon Eclipse** | Sets Global Weather to `Eclipse` (2 rounds: all Red tile penalties +1). | `WEATHER`, `CURSE` |
| R12 | **Spiked Pitfall** | Lose 1 Heart and drop 40 Gold. | `TRAP`, `FALL` |
| R13 | **Hypnotic Spores** | Gain `Confused` (your next dice roll moves you backward). | `PLANT`, `POISON` |
| R14 | **Jaguar Ambush** | Lose 1 Heart; if alone on your tile, move back 3 tiles. | `BEAST`, `AMBUSH` |
| R15 | **Rotting Backpack** | Discard your oldest Inventory item and lose 30 Gold. | `LOSS`, `CURSE` |
| R16 | **Flash Flood** | Move back 3 tiles; all players behind you move back 1 tile. | `WEATHER`, `WATER` |
| R17 | **Bramble Thicket** | Next turn, roll only 1 die instead of 2 (`Slowed`). | `PLANT`, `TERRAIN` |
| R18 | **Ancient Toll Gate** | Pay 80 Gold to pass, or move back 4 tiles. | `LOSS`, `RUINS` |
| R19 | **Fever Mist** | Lose 1 Heart and cannot use Character Passive for 2 turns. | `POISON`, `WEATHER` |
| R20 | **Rolling Boulder** | Move back 5 tiles; leaves debris on this tile. | `TRAP`, `RUINS` |
| R21 | **Leech Bog** | Lose 50 Gold and gain `Slowed` for 1 turn. | `WATER`, `BEAST` |
| R22 | **Shattered Compass** | Next turn, your roll is capped at a maximum of 4. | `LOSS`, `CURSE` |
| R23 | **Quake Fissure** | All players within 3 tiles of you move back 2 tiles; you move back 3. | `TERRAIN`, `QUAKE` |
| R24 | **Shadow Stalker** | Lose 1 Heart unless holding a Torch. | `AMBUSH`, `CURSE` |
| R25 | **Temple Guardian's Wrath** | Move back to the nearest previous Red tile (min -3, max -8). | `RUINS`, `CURSE` |

### 3.2 Green Tiles — 25 Jungle Boons (Positive)

| ID | Event Name | Gameplay Effect | Tags |
| :--- | :--- | :--- | :--- |
| G01 | **Sharp Machete** | Gain Item `Machete` (cuts `PLANT` hazards & grants +2 bonus tiles). | `GEAR`, `BLADE` |
| G02 | **Healing Spring** | Restore +1 Heart (up to max 4) and cure `Poisoned`. | `HEAL`, `WATER` |
| G03 | **Canopy Zip-Line** | Surge forward 5 tiles immediately! | `SHORTCUT`, `SPEED` |
| G04 | **Golden Idol Cache** | Gain +100 Gold. | `FORTUNE`, `RUINS` |
| G05 | **Antidote Herbs** | Gain Item `Antidote` (auto-blocks next `POISON` effect & heals +1). | `GEAR`, `HEAL` |
| G06 | **Swift Boots** | Gain Buff `Swift` (+2 to your next 2 dice rolls). | `SPEED`, `GEAR` |
| G07 | **Explorers' Torch** | Gain Item `Torch` (repels `AMBUSH` & `BEAST` hazards). | `GEAR`, `FIRE` |
| G08 | **Ancient Vine Shield** | Gain Buff `Shielded` (completely blocks the next Red tile). | `SHIELD`, `PLANT` |
| G09 | **Secret Tunnel** | Jump forward 4 tiles and ignore the tile you pass over. | `SHORTCUT`, `RUINS` |
| G10 | **Lucky Totem** | Roll the dice again immediately! | `EXTRA_TURN`, `MAGIC` |
| G11 | **Climbing Rope** | Gain Item `Rope` (negates `FALL` and `TRAP` setbacks). | `GEAR`, `ESCAPE` |
| G12 | **Sunlit Clearing** | Clears negative Global Weather and grants +50 Gold. | `WEATHER`, `FORTUNE` |
| G13 | **Friendly Elephant** | Ride forward 6 tiles! | `BEAST`, `SHORTCUT` |
| G14 | **Emerald Compass** | Next roll, choose either die result × 2 or normal sum. | `GEAR`, `SPEED` |
| G15 | **Merchant's Camp** | Gain +70 Gold and restore +1 Heart. | `FORTUNE`, `HEAL` |
| G16 | **Sacred Amulet** | Gain Item `Amulet` (blocks next `CURSE` and reflects it). | `GEAR`, `MAGIC` |
| G17 | **Tailwind Breeze** | Move forward 3 tiles; gain +30 Gold. | `WEATHER`, `SPEED` |
| G18 | **Treehouse Shelter** | Gain `Shielded` for 1 round and +40 Gold. | `SHIELD`, `FORTUNE` |
| G19 | **Ancient Map Fragment** | Move forward 3 tiles and peek at the next 3 tiles ahead. | `RUINS`, `CHART` |
| G20 | **Firefly Lantern** | Gain +60 Gold and remove all active debuffs. | `HEAL`, `FIRE` |
| G21 | **Double-Gold Blessing** | Gain Buff `Gold x2` for the next 3 turns. | `FORTUNE`, `MAGIC` |
| G22 | **Jungle Guide** | Advance to the next Green tile ahead (max +7 tiles). | `SHORTCUT`, `CHART` |
| G23 | **Loaded Dice Relic** | Gain Buff `DoubleRoll` (next turn, roll twice and pick higher). | `SPEED`, `MAGIC` |
| G24 | **Waterfall Shortcut** | Move forward 4 tiles and cure `Poisoned`/`Slowed`. | `WATER`, `SHORTCUT` |
| G25 | **Temple Blessing** | Restore +1 Heart, gain +50 Gold, and move forward 2 tiles. | `HEAL`, `FORTUNE` |

### 3.3 Blue Tiles — 25 Mystic Wildcards (Positive, Negative, or Interactive Choice)

| ID | Event Name | Gameplay Effect | Tags |
| :--- | :--- | :--- | :--- |
| B01 | **Ancient Totem Swap** | **Choice:** Swap board positions with the current leader OR gain +80 Gold. | `SWAP`, `CHOICE` |
| B02 | **Mysterious Chest** | 50% chance: +150 Gold & random Gear; 50% chance: Mimic (-1 Heart). | `GAMBLE`, `FORTUNE` |
| B03 | **Shifting Ruins** | All players simultaneously move forward 2 tiles OR backward 2 tiles (50/50). | `GLOBAL`, `RUINS` |
| B04 | **Vortex Portal** | Teleport randomly between `-5` and `+7` tiles. | `PORTAL`, `GAMBLE` |
| B05 | **Dice Duel** | Pick a rival; both roll 1 die. Winner moves +3, loser moves -2. | `DUEL`, `CHOICE` |
| B06 | **Bartering Shaman** | **Choice:** Trade 1 Heart for +6 tiles forward, OR pay 60 Gold for +1 Heart. | `CHOICE`, `MAGIC` |
| B07 | **Echoing Drums** | Roll 1 die: Even = move forward that amount; Odd = move backward that amount. | `GAMBLE`, `MAGIC` |
| B08 | **Rival's Burden** | Transfer one of your active debuffs to any other player (if none, +40 Gold). | `SWAP`, `CURSE` |
| B09 | **Jungle Mirage** | Either jump to the nearest Green tile ahead OR fall back to the nearest Red tile (50/50). | `GAMBLE`, `WEATHER` |
| B10 | **Relic Auction** | Pay 70 Gold to steal a random Inventory item from the leader, or skip. | `CHOICE`, `THEFT` |
| B11 | **Time Warp** | Repeat the exact effect of the last tile *any* player landed on. | `MAGIC`, `CHAIN` |
| B12 | **Rope Swing Gamble** | **Choice:** Safe (+2 tiles) OR Risky (roll 4+ for +6 tiles, 1–3 for -3 tiles). | `CHOICE`, `GAMBLE` |
| B13 | **Weather Totem** | **Choice:** Summon `Sunlit` (helps you +2 next roll) OR `Monsoon` (slows rivals). | `WEATHER`, `CHOICE` |
| B14 | **Twin Paths** | Next turn, all Red tiles act as Green and all Green tiles act as Red for you! | `MAGIC`, `INVERT` |
| B15 | **Lost Caravan** | Everyone gains +40 Gold, except the leader who loses 40 Gold. | `GLOBAL`, `FORTUNE` |
| B16 | **Spirit Bargain** | **Choice:** Discard 1 item to take an immediate extra turn, or pass. | `CHOICE`, `EXTRA_TURN` |
| B17 | **Cursed Treasure** | **Choice:** Take +120 Gold and gain `Hexed`, OR walk away safely (+1 tile). | `CHOICE`, `CURSE` |
| B18 | **Wild Stampede** | Every player on the board shuffles positions with the player directly behind them. | `GLOBAL`, `SWAP` |
| B19 | **Mystery Potion** | Drink it: random outcome from `+2 Hearts`, `+5 tiles`, `Poisoned`, or `Confused`. | `GAMBLE`, `POISON` |
| B20 | **Bridge Toll** | All players behind you pay you 30 Gold each; if you are last, move +4 tiles. | `GLOBAL`, `FORTUNE` |
| B21 | **Phantom Dice** | Next turn, roll 3 dice: if any two match, jump +6; if all different, move -2. | `GAMBLE`, `SPEED` |
| B22 | **Ancient Riddle** | Answer a quick 10-second jungle trivia/pattern prompt: Right = +4 tiles, Wrong = -2. | `CHOICE`, `RUINS` |
| B23 | **Magnet Relic** | Pull the leader 3 tiles backward toward you, OR push last place 3 tiles forward. | `CHOICE`, `SWAP` |
| B24 | **Chaos Totem** | Randomly swaps every player's Inventory items clockwise around the table. | `GLOBAL`, `SWAP` |
| B25 | **Temple Whisper** | **Choice:** Peek and pick 1 of 2 hidden cards (1 Green Boon, 1 Red Hazard). | `CHOICE`, `GAMBLE` |

---

## 4. Emergent Combination & Synergy Engine (`ComboResolver`)

To ensure the 75 tile events create **hundreds of exciting combinations**, implement a rule-driven **Combo Engine** that checks every landed tile against the player's **Inventory Items**, **Active Buffs/Debuffs**, **Character Passive**, and **Global Weather**. Whenever a combo triggers, display a glowing **"COMBO TRIGGERED!"** banner with gold particles, play `sfx_combo_trigger.wav`, and apply the upgraded result.

### Mandatory Combo Rules (Implement All 18+ Core Synergies)

1. **Vine Cleaver:** `Item: Machete` + any `PLANT` Red Tile (R03, R13, R17) → Negate hazard, move **+2 tiles forward**, and gain **+40 Gold**.
2. **Venom Immunity:** `Item: Antidote` + any `POISON` Red/Blue Tile (R02, R07, R08, R19, B19) → Negate poison, restore **+1 Heart**, and gain `Shielded`.
3. **Fire Repellent:** `Item: Torch` + any `BEAST` or `AMBUSH` Red Tile (R05, R14, R24) → Repel beast! Negate penalty and send the beast backward, knocking the closest rival back **2 tiles**.
4. **Master Climber:** `Item: Rope` + any `FALL` or `TRAP` Red Tile (R01, R10, R12, R20) → Swing across safely and advance **+2 tiles**.
5. **Hex Reflection:** `Item: Amulet` + any `CURSE` Tile (R06, R11, R25, B17) → Reflect the curse onto the current leader and gain **+50 Gold**.
6. **Canopy Express:** `Buff: Swift` + `SHORTCUT` Green Tile (G03, G09, G13, G22, G24) → Double the shortcut bonus (capped at +8 tiles) and play wind-whoosh SFX.
7. **Treasure Fever:** `Buff: Gold x2` + any `FORTUNE` Tile (G04, G15, B02, B17) → Receive **2x Gold** + bonus **+1 Heart** if total Gold exceeds 300.
8. **Flash Flood Chain:** `Weather: Monsoon` + any `WATER` or `TERRAIN` Red Tile (R04, R16, R21) → Triggers *Mega Flood*: affected player slides -1 extra tile, and all rivals on Red tiles slide back 2 tiles.
9. **Blood-Moon Overdrive:** `Weather: Eclipse` + `CURSE` or `GAMBLE` Blue Tile (B02, B07, B19) → High-stakes mode: positive outcomes are **doubled**, negative outcomes deal **+1 extra tile** knockback.
10. **Sunlit Blessing:** `Weather: Sunlit` + any `HEAL` Green Tile (G02, G15, G25) → Overheal grants temporary **Shielded** buff even if already at max Hearts.
11. **Inverted Chaos:** `Buff: Twin Paths (B14)` + any Red Tile → Converts the Red Hazard into a **+4 tile surge + 60 Gold**!
12. **Double-Down Gamble:** `Buff: DoubleRoll (G23)` + any `GAMBLE` Blue Tile (B02, B04, B07, B12) → Roll twice and automatically take the **favorable** outcome.
13. **Aegis Shatter:** `Buff: Shielded` + `STAMPEDE` or `QUAKE` (R05, R23) → Negate knockback and gain **+1 extra turn**.
14. **Poisoned Greed:** `Debuff: Poisoned` + `FORTUNE` Tile → Half of the Gold gained is spent automatically to purge the poison immediately.
15. **Mapmaker's Shortcut:** `Character: Mapmaker` + `RUINS` Tile (G09, G19, B03, B22) → Gain **+2 bonus tiles** and reveal the next 3 tiles.
16. **Herbalist's Brew:** `Character: Jungle Botanist` + any `PLANT` or `HEAL` Tile → Automatically crafts a free `Antidote` if inventory has space.
17. **Fortune Hunter's Jackpot:** `Character: Relic Hunter` + `GAMBLE` or `FORTUNE` Tile → +35% bonus Gold and +15% favorable odds on coin-flip gambles.
18. **Spirit Resonance:** `Character: Mystic Guide` + any `BLUE` Wildcard Tile → Preview outcome before committing (once every 3 turns) or gain +25 Gold on every Blue tile.

---

## 5. Character Designs (6 Playable Explorers)

Match the visual identities from **UI Snap #3 (Expedition Lobby)**:

| Character | Role Badge | Pawn Color & Icon | Passive Ability | Combo Affinity |
| :--- | :--- | :--- | :--- | :--- |
| **Safari Scout** | `TRAILBLAZER` | Amber / Boot | +1 bonus tile whenever rolling doubles (`1-1` to `6-6`). | `SHORTCUT`, `SPEED` |
| **Jungle Botanist** | `HERBALIST` | Emerald / Leaf | Immune to `Poisoned` Gold drain; crafts free `Antidote` on `PLANT` tiles. | `PLANT`, `HEAL` |
| **Relic Hunter** | `FORTUNE` | Gold / Idol | +35% Gold from all sources; starts match with `50` extra Gold. | `FORTUNE`, `GAMBLE` |
| **Shadow Tracker** | `STEALTH` | Indigo / Paw | 50% chance to dodge `AMBUSH` and `TRAP` Red tiles completely. | `TRAP`, `AMBUSH` |
| **Mapmaker** | `CHARTING` | Teal / Scroll | Always sees tile previews 3 spaces ahead; +2 bonus tiles on `RUINS`. | `RUINS`, `CHART` |
| **Mystic Guide** | `SPIRIT SENSE` | Cyan / Amulet | Gains +25 Gold on every Blue tile; once per 3 turns, may re-draw a Blue card. | `MAGIC`, `BLUE` |

---

## 6. Board Themes / Biomes (4 Visual Worlds)

Implement a themeable `BoardTheme` architecture (colors, board frame texture, ambient particles, and subtle biome twist):

1. **Emerald Canopy (Default — Unlocked):** Deep mahogany board, lush emerald vines, warm torchlight glow, drifting firefly particles. *Twist:* Balanced standard deck.
2. **Sunken Ruins (Unlock: 500 Gold or Watch 1 Rewarded Ad for 1-Match Trial):** Mossy sandstone board, turquoise water ripples, glowing ancient glyphs, floating mist motes. *Twist:* +15% more `RUINS` & `WATER` events.
3. **Volcanic Cavern (Unlock: 1,000 Gold or Rewarded Ad Trial):** Obsidian stone board, molten lava cracks, glowing ember particles. *Twist:* Higher-stakes Red/Blue tiles with +25% Gold payouts.
4. **Mystic Swamp (Unlock: 1,500 Gold or Rewarded Ad Trial):** Cypress wood board, bioluminescent purple/teal spores, eerie fog wisps. *Twist:* Higher frequency of `POISON`, `MAGIC`, and `BLUE` wildcard chains.

---

## 7. UI/UX Architecture (Align with Attached UI Snaps)

Build these 5 Compose screens matching the 3 attached UI reference snaps:

1. **Splash & Title Screen:** Animated jungle drums logo, atmospheric background, `PLAY EXPEDITION`, `THEMES & UNLOCKS`, `HOW TO PLAY`, and `SETTINGS` (Music/SFX/Haptics toggles).
2. **Expedition Lobby Screen (See UI Snap #3):**
   - Player count selector (`3P`, `4P`, `5P`, `6P`) with per-slot `Human` / `AI Bot` toggles.
   - 2×3 Character selection grid with portraits, passive perk badges, and player assignment rings (`P1`–`P6`).
   - Horizontal **Expedition Site (Theme)** selector strip with lock/trial badges.
   - Prominent **START EXPEDITION** CTA button.
3. **Main Gameplay Board Screen (See UI Snap #1):**
   - **Top HUD:** Round counter + compact 3–6 player avatar strip showing active turn glow, Heart icons, and Gold counter.
   - **Center Viewport:** Interactive spiral jungle board with distinct Red (skull/fangs), Green (leaf/compass), and Blue (swirl/question mark) carved tiles, glowing Emerald Temple center, and animated explorer pawns. Support pinch-to-zoom and auto-pan to the active pawn.
   - **Bottom Control Deck:** Wooden dice tray with animated dice, Active Buffs/Inventory tray (3 slots), `MENU` & `CARDS` quick buttons, and tactile emerald-and-gold `ROLL DICE` button.
   - **AdMob Safe Zone:** Dedicated `50dp–60dp` anchored banner container at the very bottom edge, visually separated from the `ROLL DICE` button to prevent accidental clicks.
4. **Event Card & Combo Modal (See UI Snap #2):**
   - Dimmed board backdrop with ornate wooden/gold card, color-coded glowing border (Red/Green/Blue), event artwork, crisp effect text, animated **COMBO READY! / COMBO TRIGGERED!** badge when synergies activate, primary `CONTINUE` (or 2 choice buttons for Blue dilemmas), and optional golden `RE-ROLL (WATCH AD)` button.
5. **Victory / Expedition Summary Screen:** Podium ranking for all 3–6 players, awards (Most Combos, Luckiest Explorer, Survivor), Gold earned, `2x GOLD (WATCH AD)` button, and `PLAY AGAIN` / `LOBBY` buttons.

---

## 8. Music & Sound Effects (SFX) Specification

Use `Media3 ExoPlayer` for seamless looping BGM (with crossfade and volume ducking) and Android `SoundPool` (max 8 concurrent streams) for zero-latency SFX. Place assets in `app/src/main/res/raw/`.

### 8.1 Background Music (BGM — `.ogg` Loops)
| File Name | Scene / Trigger | Mood & Instrumentation |
| :--- | :--- | :--- |
| `bgm_menu_expedition.ogg` | Title & Lobby | Mysterious marimba, soft tribal hand drums, distant rainforest birds. |
| `bgm_jungle_board_calm.ogg` | Early Game (Rounds 1–8) | Rhythmic djembe/conga pulse, wooden flute motifs, light ambient crickets. |
| `bgm_jungle_board_intense.ogg` | Late Game (Any player ≥ Tile 40) | Faster Jumanji-style deep war drums, tense strings, dramatic brass hits. |
| `bgm_victory_fanfare.ogg` | Victory Screen | Triumphant tribal drums + orchestral adventure swell (non-looping stinger). |

### 8.2 Sound Effects (SFX — `.wav` / `.ogg` One-Shots)
| File Name | Trigger Event | Description |
| :--- | :--- | :--- |
| `sfx_ui_wood_tap.wav` | Button press | Crisp carved wooden click. |
| `sfx_dice_shake.wav` | Holding/shaking dice | Hollow wooden cup / bone dice rattle. |
| `sfx_dice_land.wav` | Dice settle on tray | Double wooden clack on felt/wood. |
| `sfx_pawn_hop.wav` | Each tile hop | Light wooden piece tap (pitch scales up slightly per hop). |
| `sfx_tile_red_hazard.wav` | Landing on Red tile | Low tribal gong + ominous rattle. |
| `sfx_tile_green_boon.wav` | Landing on Green tile | Bright emerald chime + harp arpeggio. |
| `sfx_tile_blue_mystery.wav` | Landing on Blue tile | Ethereal mystic shimmer + whoosh. |
| `sfx_combo_trigger.wav` | Combo synergy fires | Energetic layered chord + magical sparkle burst. |
| `sfx_card_flip.wav` | Event Card modal opens | Parchment/card snap with subtle wind. |
| `sfx_gold_collect.wav` | Gaining Gold | Metallic coin clink cascade. |
| `sfx_heart_lose.wav` | Losing 1 Heart | Heavy heartbeat thud + glass crack. |
| `sfx_heart_heal.wav` | Restoring 1 Heart | Warm ascending chime. |
| `sfx_shield_block.wav` | Shield negates hazard | Resonant wooden/crystal deflection clang. |
| `sfx_machete_slash.wav` | Vine Cleaver combo | Crisp blade swish + foliage cut. |
| `sfx_beast_roar.wav` | Jaguar/Rhino/Stampede | Stylized jungle roar + rumble. |
| `sfx_weather_thunder.wav` | Monsoon/Eclipse trigger | Distant rolling thunder + rain swell. |
| `sfx_portal_warp.wav` | Teleport / Position Swap | Swirling mystical teleport sound. |
| `sfx_turn_change.wav` | Next player's turn | Subtle wooden marimba two-note cue. |
| `sfx_temple_win.wav` | Reaching Tile #60 | Glowing crystal resonance + celebratory drum roll. |

---

## 9. Google AdMob Monetization & Compliance Blueprint

Integrate **Google Mobile Ads SDK** cleanly in a dedicated `AdManager.kt` singleton with strict AdMob policy compliance:

### 9.1 SDK & Consent Setup
- Add `com.google.android.gms:play-services-ads` and `com.google.android.ump:user-messaging-platform` in `build.gradle.kts`.
- Initialize `ConsentInformation` (UMP SDK) on app launch before calling `MobileAds.initialize(context)` to comply with GDPR/EEA & US privacy laws.
- Use `BuildConfig.DEBUG` to **always** load official Google Test Ad Unit IDs during development and swap to production IDs via `local.properties` / `BuildConfig` for release builds:
  - Test Banner: `ca-app-pub-3940256099942544/6300978111`
  - Test Interstitial: `ca-app-pub-3940256099942544/1033173712`
  - Test Rewarded: `ca-app-pub-3940256099942544/5224354917`

### 9.2 Ad Placements & Player-Friendly Frequency Caps
1. **Adaptive Anchored Banner (Main Board & Lobby):**
   - Render using `AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(...)` inside a dedicated bottom Compose `AndroidView` box with at least `8dp` padding away from interactive buttons.
2. **Rewarded Video Ads (High-Value, 100% Opt-In):**
   - **Hazard Re-Roll:** On Red or bad Blue Event Cards, show `RE-ROLL (WATCH AD)` (limit: 1 per player per match). Grant reward **only** inside `OnUserEarnedRewardListener`.
   - **Emergency Revive:** When a player hits `0 Hearts`, offer instant revive in place with `2 Hearts`.
   - **Biome Trial / 2x Victory Gold:** Allow unlocking a locked Board Theme for 1 match or doubling end-of-match Gold.
   - Always preload the next Rewarded Ad immediately after dismissal; if offline or unfilled, gracefully hide or disable the ad button with no crash.
3. **Interstitial Ads (Non-Intrusive Pacing):**
   - Show **only** at natural breaks: after clicking `PLAY AGAIN` or returning to `LOBBY` from the Victory Screen.
   - Enforce a **minimum 5-minute cooldown** between interstitials (`lastInterstitialShownAt`). **Never** show an interstitial mid-turn, right before a dice roll, or on app exit.

---

## 10. Phased Build Instructions for the IDE

Execute the build cleanly in these 5 phases, verifying compilation and tests after each phase:

1. **Phase 1 — Architecture & Game Engine Core:** Create package structure (`data`, `domain`, `engine`, `ui`, `audio`, `ads`), implement `GameState`, `Player`, `BoardTile`, `TileEventRegistry` (all 75 events), `ComboResolver` (all 18+ combos), and write JUnit tests verifying dice bounds, exact-roll bounce, all 75 events, and combo triggers.
2. **Phase 2 — Spiral Board Renderer & Dice Physics:** Build the 60-tile spiral coordinate generator, Compose `Canvas` board with theme styling, animated pawn hopping, particle effects, and tactile dice roller with haptics.
3. **Phase 3 — Lobby, Characters, AI Bots & Event Modals:** Implement the Expedition Lobby (3–6 players, 6 characters, 4 themes), AI bot decision heuristics (choosing smart options on Blue Choice cards), Event Card & Combo Modal, and Victory Screen.
4. **Phase 4 — Audio & Polish:** Implement `AudioManager` (`ExoPlayer` BGM with dynamic late-game intensity crossfade + `SoundPool` SFX) with graceful fallback placeholders if raw audio files are not yet added.
5. **Phase 5 — AdMob & Release Readiness:** Implement `AdManager` (UMP consent, Adaptive Banner, frequency-capped Interstitial, Rewarded Ads with callbacks), ProGuard/R8 rules, and verify zero crashes in Airplane/Offline mode.
