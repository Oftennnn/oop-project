# CLAUDE.md — Kombat Minion

> **Resuming work? Read `status.md` first** — it says where we stopped and what the user still has to decide.

Spring Boot 4 / Java 21 / Maven. KOMBAT hex-board strategy ("coding") game: players upload minion strategies written in the spec's language. **The spec is the source of truth:** `projectSpec/261200 2568-2 project specifications.md` (it has embedded base64 images, so read it with `cut -c1-400` or line ranges, not a plain Read).

## Run / test
- JDK 21: `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` (`JAVA_HOME` and `Path` set for the user).
- Run: `./mvnw.cmd spring-boot:run` -> http://localhost:8080
- Tests: `./mvnw.cmd test` (75 tests).
- Jar: `./mvnw.cmd package` -> `target/Kombat-0.0.1-SNAPSHOT.jar`; `java -jar ... --kombat.config=<file> --kombat.bot-delay-ms=<ms> --server.port=<port>`.
- Properties: `kombat.config` (external config file; default = classpath `config.txt`), `kombat.bot-delay-ms` (default 800).

## Working rules
1. Tell the user the plan and get a go-ahead before large or uncertain changes; ask when unsure.
2. Server is the single source of truth for rules, money, turns, zones and win/lose. The browser only sends intents and renders server state.
3. Rules and numbers come from the spec and the config file, never from hard-coded literals or client payloads.
4. **Do not change the visual design** (CSS, HTML layout, look). Verify UI changes with before/after screenshots.
5. Only `src/main/java` and `src/test/java` hold code. The old IntelliJ console copy (`src/engine`, `src/language`, `src/Main.java`) was deleted on the user's request; never recreate code outside the Maven layout.
6. Keep the existing Thai comment style. Commit only when the user asks (attribution line from the system reminder).

## Layout
- `src/main/java/com/example/kombat/`
  - `engine/` — `GameState` (all rules, phases SETUP -> PLAYING -> OVER), `Board`, `Player` (double budget, globals, spawn/turn counts), `Minion` (HP, locals), `MinionType` (name, integer defense, parsed strategy), `Direction` (6 hex directions with column parity), `GameConfig` (spec config keys + interest formula), `GameRuleException`, `Bot`.
  - `language/` — `lexer` (case-sensitive), `parser` (spec grammar, line numbers in errors), `ast` (`long` values), `evaluator/Evaluator` (variables, special variables, halt).
  - `controller/GameController` (STOMP + bot scheduling), `StrategyController` (`POST /api/validate-strategy`), `ConfigController` (`GET /api/config`).
  - `config/GameConfigLoader` (config bean), `config/WebSocketConfig` (`/ws-game`, SockJS).
  - `model/GameRoom` (mode, shared setup, `GameState`), `model/RoomRequest`, `model/GameResponse`; `dto/` request/response records.
- `src/main/resources/static/` — `index.html` (HTML only), `css/style.css`, `js/game.js` (render-only client).
- `src/main/resources/config.txt` — game config (the user's shorter-game values; the spec sample is in `README.md`).
- `src/test/java/...` — `language/StrategyLanguageTest` (50), `engine/GameRulesTest` (16), `engine/BotTest` (4), `model/GameRoomTest` (4), `controller/GameControllerTest` (1). `src/test/resources/strategies/` — sample strategies (strategy2.txt = 10 invalid cases). `strat1.txt` (project root) — the spec's sample strategy, corrected; fixes listed at its top.

## Spec essentials (implemented)
- 8x8 hex board; spec coordinates are 1-based, code uses 0-based. Even spec columns (2,4,6,8) sit higher; in 0-based code, `col % 2 == 1` is the raised column. Directions: 1 up, 2 upright, 3 downright, 4 down, 5 downleft, 6 upleft.
- Modes: duel (2 humans), solitaire (human P1 vs bot P2), auto (bot vs bot, humans still set kinds).
- Setup: 1–5 kinds (name, integer defense factor, strategy), agreed by both players. Each player then places one free minion (counts toward `max_spawns`). Initial spawn zones: 5 hexes top-left (P1) / bottom-right (P2).
- Turn: (1) `turn_budget`, then interest `m * (b*log10(m)*ln(t)) / 100` (none if m < 1; t = player's turn count), cap at `max_budget`; (2) optionally buy one hex adjacent to own spawn hexes, before spawning; (3) optionally spawn one minion on an empty own spawn hex (`spawn_cost`, HP `init_hp`); (4) that player's minions run oldest -> newest.
- Endgame: a player with no minions loses; after both played `max_turns`: more minions, then more total HP, then more budget, else tie.
- Language: `long` arithmetic, `/` truncates, divide or mod by zero ends evaluation, `^` right-associative power, `while` capped at 10000, `#` comments. Variables persist across turns; lowercase-initial = minion local, uppercase-initial = player global. Read-only specials: `row`, `col` (1-based), `Budget`, `Int`, `MaxBudget`, `SpawnsLeft`, `random` (0–999).
- `opponent`/`ally` = `dist*10 + dir` of the nearest matching minion on the six lines (smallest value wins, 0 if none). `nearby <dir>` = ±(100·digits(HP) + 10·digits(defense) + dist), negative for ally, 0 if none.
- `move` costs 1 even if blocked; without budget, evaluation ends. `shoot <dir> x` costs x+1 (no-op if unaffordable); damage `max(0, h - max(1, x - d))`; HP < 1 dies at once; friendly fire works.

## Decisions made by the user
- Defense factor is a whole number (the spec never says decimal).
- Duel setup is shared: P1 configures kinds, P2 sees them read-only and confirms.
- The free setup spawn counts toward `max_spawns`.
- No action command ends a minion's evaluation by itself; players use `done` (coding game).
- Strategy execution follows the spec: a player's minions run right after THAT player ends their turn (not both sides together at the end of a round). The user considered "run both together" and chose to keep the spec order.
- Game screen has a red Exit button (bottom-left, `#exitGameBtn`, user-requested design addition): `exitGame()` asks "Are you sure…" (native `confirm`), then `backToMainMenu()`. The opponent is not notified.
- The End Turn button is disabled and dimmed (opacity 0.5, like Spawn/Buy Hex) when it isn't your turn, and while an End Turn request is pending.
- Default strategy (in `js/game.js`): with no visible enemy, walk to the middle rows, then wander randomly (it used to always `move up`, which left Player 1's minions stuck on the top edge).
- Refresh keeps you in your game: the page stores `{roomId, player, mode}` in `sessionStorage` (`kombatSession`, per tab) and uploaded strategies (`kombatStrategies`). On load it re-subscribes to the room, then reads `GET /api/rooms/{roomId}` (`RoomController`, `RoomSnapshot`) and returns to the waiting room, setup stage, game or end screen. Main Menu (`backToMainMenu`) and setup Back (`goBackFromSetup`) call `leaveRoom()`, which clears it. Unknown room (e.g. server restarted) -> start screen. Rooms live in the shared `service/RoomRegistry` bean.
- `INVALID_CODE` / `ROOM_FULL` / `START_SETUP` are broadcast to the whole room; only a tab that is currently joining (`joinPending`) reacts, so the real P2 is not told "room full" when a third player tries to join.
- Bot: buy a random adjacent hex only when its spawn hexes are full (and spawns remain); spawn a random kind on a random free spawn hex when affordable (free in setup); then end turn.

## Interpretations (spec is silent; change if the user disagrees)
- `opponent`/`ally` see past minions in between; `nearby` reports the first minion of either side.
- Negative `shoot` expenditure is a no-op.
- A purchasable hex must not already be a spawn hex of either player (an occupied hex may be bought).
- The spec's sample strategy contains deliberate mistakes (`move right`, a missing `then`); the parser rejects them, as it should.

## STOMP protocol (replies go to `/topic/room/{roomId}`)
- `/app/create-room {roomId, mode: duel|solitaire|auto}` -> `ROOM_CREATED`, or `ROOM_TAKEN` if the code exists (the room is never replaced; only the tab with `createPending` reacts and retries with a new code); `/app/join-room {roomId}` -> `START_SETUP` | `INVALID_CODE` | `ROOM_FULL`.
- `/app/setup-kinds {roomId, player:1, kinds:[{name, defense, strategy}]}` -> duel: `KINDS_PROPOSED {kinds}`; solitaire/auto: `START_MATCH`.
- `/app/confirm-setup {roomId, player:2}` (duel) -> `START_MATCH`.
- `/app/spawn-minion {roomId, player, typeName, r, c}`, `/app/buy-hex {roomId, player, r, c}`, `/app/end-turn {roomId, player}` -> `UPDATE_STATE` or `ERROR {player, message}`. `START_MATCH`/`UPDATE_STATE` are `GameStateResponse` (phase, round, currentPlayer, players, minions, spawnable, kinds, gameOver, winner, reason). Coordinates are 0-based.

## Known limitations (not required by the spec)
- No login: player identity is the `player` number the client sends.
- Rooms are kept in memory and never removed; a bot game keeps running if its viewer leaves.
- `pom.xml` warns that `spring-boot-configuration-processor` uses scope `annotationProcessor` (pre-existing, harmless).

## History (branch `refactor/spec-compliance`)
- `af0f4e5` phases 0–4: cleanup, spec config, spec strategy language, server-side rules.
- `6406d87` phases 5–6: DTO protocol, shared duel setup, render-only page (HTML/CSS untouched).
- `11329e3` phase 7: bots for solitaire/auto.
- Phase 8: CSS/JS moved out of `index.html` into `css/style.css` and `js/game.js`; all 7 screens pixel-identical before/after.
- Phase 9: final verification — unit tests, STOMP protocol script, two-tab PvP, PvE and auto in headless Chrome, and a full auto game to the end screen on the packaged jar with an external config. (Test scripts lived in the session scratchpad, not in the repo.)
- The old unit tests deleted in `6405aa6` (last in `a0157dd`) targeted the pre-spec API; their areas are covered by the new tests.

## Safety limits (added after the code review; not game rules)
- `Evaluator.MAX_TOTAL_LOOP_ITERATIONS` = 100000 `while` iterations in total per minion per turn (nested loops share it); exceeding it ends that minion's turn like `done`. A single loop still runs its full 10000.
- `Parser.MAX_NESTING_DEPTH` = 200 levels (blocks/if/while/parentheses/`^`) -> syntax error. A stack overflow while running (e.g. a huge flat `1+1+...`) ends that minion's turn.
- Config values that make the game unplayable are ignored with a warning and the spec value is used: `init_hp`, `max_turns`, `max_spawns` must be >= 1; the rest >= 0.
- A bot turn that fails sends `ERROR` to the room ("the bot has stopped") instead of freezing silently.
