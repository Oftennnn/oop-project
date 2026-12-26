# KOMBAT Minion

A two-player, turn-based strategy game on an 8x8 hex board, built for the
*261200 2568-2* project specification (*Kickstart Offense with Minion's Best in an
Amicable Territory*). Players do not control their minions directly: each minion
kind runs a **strategy program** written in the game's own small language, and the
minions act on their own at the end of their owner's turn.

The specification is in `projectSpec/261200 2568-2 project specifications.md`
and is the source of truth for every rule.

## Requirements

- JDK 21
- No separate Maven install is needed (the Maven wrapper `mvnw` / `mvnw.cmd` is included)
- A modern browser (the page loads SockJS and STOMP from a CDN, so it needs internet access)

## Run

```bash
./mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run            # macOS / Linux
```

Open <http://localhost:8080>.

### Build a jar

```bash
./mvnw.cmd package
java -jar target/Kombat-0.0.1-SNAPSHOT.jar
```

Options:

| Option | Meaning | Default |
|---|---|---|
| `--kombat.config=<file>` | Game config file to use | `src/main/resources/config.txt` |
| `--kombat.bot-delay-ms=<ms>` | Pause before each bot turn, so you can watch | `800` |
| `--server.port=<port>` | Web port | `8080` |

### Run the tests

```bash
./mvnw.cmd test        # 75 tests
```

## How to play

1. **Start Game** → choose a mode:
   - **Player vs Player**: one player clicks *Create New Room* and shares the room code;
     the other types the code and clicks *Join Room* (another tab or another computer).
   - **Player vs Bot**: you are Player 1 (green), the bot is Player 2 (red).
   - **Bot vs Bot**: you set up the minion kinds, then watch two bots play.
2. **Setup**: choose 1–5 minion kinds. Each kind has a name, a whole-number defense
   factor and a strategy (upload a `.txt` file, or keep the default strategy).
   In Player vs Player, Player 1 sets the kinds and Player 2 checks and confirms them.
3. **Free minion**: each player places one free minion in their own spawn zone
   (green = top-left, red = bottom-right).
4. **Each turn**:
   1. You receive the turn budget plus interest.
   2. Optionally **Buy Hex**: buy one hex next to your zone to grow it (only before spawning).
   3. Optionally **Spawn**: pick a kind, click an empty hex in your zone, then click *Spawn*.
   4. **End Turn**: all your minions run their strategies, oldest first.
5. **End of the game**: a player with no minions left loses. If both players reach
   `max_turns`, the winner has more minions, then more total HP, then more budget;
   otherwise it is a tie.

The red **Exit** button (bottom-left of the game screen) asks for confirmation and
returns to the main menu. Refreshing the page keeps you in your game.

## Strategy language (short reference)

```text
# comment
t = t + 1                         # variables start at 0 and keep their value between turns
if (opponent) then shoot up 10 else move down
while (3 - m) { move upright  m = m + 1 }
done
```

- **Numbers**: whole numbers only. `+ - * / % ^`; `/` drops the remainder; dividing
  or taking `%` by zero ends the minion's turn.
- **Conditions**: a value greater than 0 is true; 0 and negative values are false.
  `if` always needs both `then` and `else`.
- **Variables**: a name starting with a lowercase letter belongs to that one minion;
  an uppercase name (e.g. `Target`) is shared by all of a player's minions.
- **Read-only values**: `row`, `col`, `Budget`, `Int`, `MaxBudget`, `SpawnsLeft`,
  `random` (0–999).
- **Directions**: `up` (1), `upright` (2), `downright` (3), `down` (4),
  `downleft` (5), `upleft` (6).
- **Looking around**:
  - `opponent` / `ally` give `distance*10 + direction` of the nearest one, or 0 if none.
  - `nearby <dir>` gives `100*(HP digits) + 10*(defense digits) + distance`, negative
    for an ally, 0 if nothing is there.
- **Actions**:
  - `move <dir>` costs 1, even if blocked.
  - `shoot <dir> <x>` costs `x + 1` and deals `max(1, x - defense)` damage.
  - `done` ends the minion's turn.
- **Loops**: a `while` loop stops after 10000 rounds.

`strat1.txt` in the project root is the specification's *Sample minion strategy*,
corrected so that it parses and plays properly. You can upload it on the setup screen.
The fixes are listed at the top of that file.

## Configuration

`src/main/resources/config.txt` (or the file given with `--kombat.config`) has one
`name=value` per line. The specification's sample config is:

```text
spawn_cost=100
hex_purchase_cost=1000
init_budget=10000
init_hp=100
turn_budget=90
max_budget=23456
interest_pct=5
max_turns=69
max_spawns=47
```

You can change any of these values; the current `config.txt` uses a shorter game
(`init_budget=500`, `hex_purchase_cost=100`, `max_turns=100`, `max_spawns=5`).
A missing key uses the sample value.
A value that would make the game unplayable is ignored with a warning: `init_hp`,
`max_turns` and `max_spawns` must be at least 1, and the others must not be negative.

## Project layout

```text
src/main/java/com/example/kombat/
  engine/      game rules: GameState, Board, Player, Minion, MinionType, Direction, GameConfig, Bot
  language/    strategy language: lexer, parser, ast, evaluator
  controller/  GameController (WebSocket/STOMP), StrategyController, ConfigController, RoomController
  config/      GameConfigLoader, WebSocketConfig
  model/, dto/, service/   rooms and messages between page and server
src/main/resources/
  config.txt             game config
  static/index.html      page (HTML)
  static/css/style.css   look
  static/js/game.js      page logic: only sends requests and draws what the server says
src/test/java/           unit tests (language, rules, bot, rooms, controller)
src/test/resources/strategies/   sample strategies used by the tests
strat1.txt               corrected sample strategy from the specification
projectSpec/             the project specification
```

The server decides everything: rules, money, turns, spawn zones, and who wins.
The browser only sends what the player wants to do and shows the state the server sends back.
