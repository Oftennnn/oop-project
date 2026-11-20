# CLAUDE.md — Kombat Minion

Spring Boot 4 / Java 21 / Maven. KOMBAT hex-board strategy game. **The spec is the source of truth:** `projectSpec/261200 2568-2 project specifications.md` (read it before changing rules; it has embedded base64 images, so use `cut -c1-400` or line ranges, not a plain Read).

## Run
- JDK 21 is at `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` (`JAVA_HOME` and `Path` set for the user).
- `./mvnw.cmd spring-boot:run` -> http://localhost:8080

## Layout (what is real)
- `src/main/java/com/example/kombat/` — the real app
  - `controller/GameController.java` — STOMP handlers (`/app/create-room`, `join-room`, `setup-step`, `spawn-minion`, `buy-hex`, `end-turn`, `move-player`)
  - `controller/StrategyController.java` — `POST /api/validate-strategy`
  - `engine/` — `GameState`, `Board`, `Player`, `Minion`, `MinionType`, `Direction`, `GameConfig`
  - `language/` — `lexer`, `parser`, `ast`, `evaluator`
- `src/main/resources/static/index.html` — whole frontend (~1500 lines: CSS + HTML + JS)
- `src/main/resources/config.txt` — game config (spec keys). Loaded by `config/GameConfigLoader`; override with `kombat.config=<path>`. Served to the page by `GET /api/config`.
- `src/test/resources/strategies/strategy1.txt`, `strategy2.txt` — sample strategies kept as test data.
- **Only `src/main/java` is real code.** The old IntelliJ console copy (`src/engine`, `src/language`, `src/Main.java`, `src/config.txt`) was deleted on the user's request (nothing referenced it); it is in git history before branch `refactor/spec-compliance`. Never recreate code outside `src/main/java` / `src/test/java`.
- Old unit tests (`BoardTest`, `GameConfigTest`, `GameStateTest`, `MinionTest`, `MinionTypeTest`, `ParserTest`, `PlayerTest`) were deleted in commit `6405aa6`; the last version is in `a0157dd`. Restore them into `src/test/java` (with `com.example.kombat` packages) as a starting point for phase 9.

## Task: refactor to 100% (not a rewrite)
Make the project fully match the spec. Frontend currently holds game logic that belongs on the server; the engine and strategy language also deviate from the spec. Fix and move; do NOT redesign from scratch, do NOT change UI look or STOMP endpoint names unless a phase says so.

### Working rules
1. Tell the user the plan and get a go-ahead before editing code. One phase at a time; report after each.
2. Server is the single source of truth for rules, money, turns, zones, win/lose. The browser only sends intents (spawn here, buy this hex, end turn) and renders the state the server sends back.
3. Rules and numbers come from the spec and the config file, never from hard-coded literals or client payloads.
4. Keep changes minimal and local; keep the existing Thai comment style where code is kept.
5. After each phase: `./mvnw.cmd -q compile`, run the app and exercise the change. Report failures honestly.
6. Commit per phase only when the user asks.

## Spec essentials (what the code must do)
- 8x8 hex board, coordinates (row, col); adjacent columns skew vertically. Modes: **duel** (2 humans), **solitaire** (human vs bot), **auto** (bot vs bot, humans still choose strategies/defense factors). All three are in the spec.
- Setup: 1–5 minion kinds, each with a name, **defense factor**, and strategy; agreed by both players, immutable once the game starts. Each player then spawns one minion free. Both get `init_budget`; player 1 starts.
- Turn order: (1) current player gets `turn_budget`, then interest, then cap at `max_budget` (excess lost); (2) may buy one hex adjacent to own spawnable hexes (`hex_purchase_cost`); (3) may spawn one minion on an empty spawnable hex (`spawn_cost`, HP = `init_hp`, up to `max_spawns` per player); (4) that player's minions run their strategies oldest -> newest; then the other player's turn.
- Spawnable areas at start: 5 hexes top-left (P1), 5 hexes bottom-right (P2).
- Budget is a **double**; strategy queries see integers. Interest: `r = b * log10(m) * ln(t)` (b = `interest_pct`, m = budget, t = that player's turn count), interest = `m*r/100`; none if `m < 1`.
- Endgame: a player has no minions -> other wins; or each player has played `max_turns` turns -> more minions, then greater total HP, then more budget, else tie.
- Config file `name=value` keys: `spawn_cost, hex_purchase_cost, init_budget, init_hp, turn_budget, max_budget, interest_pct, max_turns, max_spawns` (any order, long values).
- Strategy language: grammar in spec. Numbers/arithmetic are Java `long`; `/` truncates; divide by zero ends evaluation like `done`; `^` is power; `if`/`while` true when > 0; `while` capped at 10000 iterations; `#` comments.
- Variables start at 0 and **persist across turns**. Lowercase-initial = local to that minion; uppercase-initial = global for that player. Special read-only (assignment is a no-op): `row`, `col`, `Budget`, `Int`, `MaxBudget`, `SpawnsLeft`, `random` (0–999).
- `opponent` / `ally`: nearest minion along one of the six straight hex directions; value = `distance*10 + direction` (dir 1–6); ties -> smaller value; 0 if none. `nearby <dir>`: `100x+10y+z` (x = digits of HP, y = digits of defense factor, z = distance), negative for ally, 0 if none.
- `move`: costs 1 budget even if blocked (no-op when blocked/outside); not enough budget ends evaluation. `shoot <dir> x`: costs x+1; not enough budget -> no-op; empty target still pays; target HP becomes `max(0, h - max(1, x - d))`; HP < 1 -> dies at once; shooting your own minion works the same.

## Deviations found in the current code
Engine / language (backend):
- `Lexer` lowercases all input -> can't tell local (`x`) from global (`X`) variables; identifiers can't contain digits; special variables `row`, `col`, `Int`, `MaxBudget`, `SpawnsLeft` don't exist; only `budget` (any case) is recognised; `random` returns 0–5 instead of 0–999; assignment to special variables isn't a no-op.
- `GameState.executePlayerMinions` builds a new `Evaluator` every turn -> variables reset each turn; no per-minion locals / per-player globals. Evaluator uses `int` (spec: `long`); `POW` goes through `Math.pow` cast to int.
- `opponent` / `ally` (`getOpponentDist`, `getAllyDist`) use Manhattan distance to any minion, not the nearest minion along the six directions, and `calculateDirectionTo` is a guess. `nearby` returns -1/0/1/2 instead of `100x+10y+z`, and `GameState.nearby(String)` uses the current player's first minion instead of the executing one.
- `MoveNode` / `moveMinion`: no budget cost, no "insufficient budget ends evaluation". `ShootNode` / `executeShoot` / `shoot`: no `x+1` cost, no budget check, defense factor ignored (`takeDamage(power)`), dies at `hp <= 0` only. `MinionType.damage` is not in the spec. Defense factor does not exist in `MinionType` at all.
- Turn flow in `/end-turn`: P1 ending only switches turn; when P2 ends, **both** players' minions run. Spec: each player's minions run at the end of their own turn. Income is given to both players when the round wraps; spec gives it to the current player at the start of each of their turns.
- `GameState.applyIncome`: fixed 5% interest + int budget; ignores `calculateAdvancedInterest` (which also uses `turnCount` wrongly and returns 0 on turn 1), ignores the `max_budget` cap. Budget is `int`, should be `double`.
- `GameConfig("default")` reads a non-existent file -> always defaults; its parser keys (`boardSize`, `initialBudget`, `turnIncome`) don't match the spec keys, and most parameters are `static final` literals (`SPAWN_COST`, `HEX_COST`=50, `MAX_TURNS`=15, `MAX_SPAWNS`=32...) that disagree with the sample config (1000, 69, 47). `init_hp` is hard-coded 100 in `createRoom`.
- No hex ownership / spawnable-area model on the server; no endgame logic; `max_turns` and `max_spawns` never enforced; actions from the non-current player aren't rejected; `/spawn-minion` trusts client `cost`, `hp`, `damage`; spawn budget check is commented out in the JS.
- `GameState` is created only in `createRoom` -> solitaire and auto modes (`local_room`) have no server state and no bot.
- Raw `Map<String,Object>` payloads with unchecked `(int)` casts; DTOs `MoveDTO`, `GameStateResponse` unused.
- `Parser.parseDir` accepts any token as a direction (invalid directions only fail at run time).

Frontend (`index.html`):
- Rule constants duplicated in JS (`spawnCost`, `hexCost`=50, `maxTurnsConfig`=15, `maxSpawnsConfig`=32, `turnBudgetConfig`, `baseInterestPct`, `maxBudgetConfig`, `budgets = 1000`) and disagree with the spec's config.
- Spawn/hex rules enforced only in JS (one spawn/turn, zone, occupied, adjacency, max spawns, "free first spawn", "no hex purchase on turn 1" which the spec doesn't say). Territory exists only as CSS classes `green-zone`/`red-zone`; hex purchase deducts budget in JS and a hard-coded 50 on the server.
- Endgame logic (`checkEndgameConditions`, `triggerEndgame`, `getPlayerStats`) scrapes the DOM (`.hex.p1`, `.hp-val`).
- `endTurn()` flips `currentPlayer`/`turn++` locally and subscribes to the room topic again on every click (duplicate handlers); JS turn counter != server turn counter.
- `spawnMinion()` draws optimistically, then the server broadcast redraws -> desync on rejection.
- Setup: each client sets up its own kinds/strategies/defense locally (P1 sends empty `data`; P2 never receives P1's); spec says both players agree on one set. Defense factor is stored only in `localStorage` and never reaches the server (user decision: the spec never says it is a decimal, so it becomes a **whole number** (`int`/`long`); UI defaults 0.5/1.5/2.5 change to whole numbers, input `step=1`, `min=0`). `startGame()` sends `p2Inventory: p1MinionsGlobal`; `finalP1/P2Inventory` unused.
- Dead/duplicate code: `handleSetupTransition` vs `handleP1FinishedUI`, `showScreen` vs `refreshSetupUI`, `onStateUpdate`, `placeMinionOnBoard`, `updateBoardAndHP`, `updateBudgetDisplay`, large commented blocks, debug `console.log`s. One 1500-line file mixing CSS/HTML/JS.

## Plan (phases)
0. Safety: create a branch, confirm a clean baseline run.
1. Cleanup, no behaviour change: remove dead/commented/duplicate JS only inside `index.html` and `src/main`. Leave the old IntelliJ tree alone.
2. Config: real config file with the spec keys (default path configurable, falls back to the spec sample values); `GameConfig` becomes the single source of every number; frontend reads values from the server.
3. Strategy language to spec: case-sensitive lexer (identifiers with digits), special variables, `long` arithmetic, persistent local/global variables, `random` 0–999, `opponent`/`ally`/`nearby` per spec, `move`/`shoot` costs and defense formula, direction validation in the parser.
4. Engine to spec: `double` budget, interest formula, income at the current player's turn start, per-player spawnable hex sets (initial 5 hexes, purchase adjacency), spawn/hex validation, turn order (run the current player's minions at the end of their turn), `max_spawns`, `max_turns`, endgame and tie-breaks, defense factor on `MinionType`, reject out-of-turn actions.
5. Server protocol: DTOs instead of raw maps; one full-state message (budgets, turn, current player, spawnable hexes + owners, minions with HP/defense, game-over info).
6. Thin frontend: single `state` from server, render-only, one subscription per room, remove local rule checks (keep UI hints), fix setup/`START_MATCH` inventory flow.
7. Modes: solitaire and auto (server-side `GameState` for local rooms and bot turns).
8. Split `index.html` into `static/css/style.css` and `static/js/*.js` (no build tooling).
9. Verify: compile, unit tests for lexer/parser/evaluator against spec examples (incl. the sample strategy), then a full duel in two tabs, a solitaire game and an auto game through endgame.

## Decisions made by the user
- Old IntelliJ tree (`src/engine`, `src/language`, `src/Main.java`): deleted; only `src/main/java` is maintained.
- Bot (solitaire/auto): simple rules — each turn spawn a random kind on a random free spawnable hex if affordable; buy a hex only when no spawnable hex is free.
- Defense factor: whole number (the spec does not say decimal). Digits in `nearby` and `max(0, h - max(1, x - d))` are then plain integer arithmetic; HP is an integer.
- Duel setup: one shared setup. Player 1 configures kinds/defense/strategies, player 2 sees and confirms; both use the same kinds.
- The free setup spawn counts toward `max_spawns` (it is spawn #1).

## Progress
- Phase 0 done: branch `refactor/spec-compliance`.
- Phase 1 done: dead JS removed from `index.html`; old IntelliJ tree deleted.
- Phase 2 done: `GameConfig` with spec keys, `config.txt`, `GameConfigLoader`, `GET /api/config`; JS constants removed.
- Phase 3 done: language matches the spec (case-sensitive lexer, `long` arithmetic, persistent local/global vars, special vars, hex `Direction` with column parity, `opponent`/`ally`/`nearby`, `move`/`shoot` costs and defense formula, `while` cap, divide-by-zero = done, line numbers in syntax errors). `MinionType` = name + integer defense; `Minion` caches the parsed program and holds locals; `Player` budget is `double` with globals, spawn count, turn count. Tests: `src/test/java/com/example/kombat/language/StrategyLanguageTest.java` (41 tests, `./mvnw.cmd test`).
- Phase 4 done: `GameState` owns the rules. Phases SETUP (free spawn each, P1 then P2) -> PLAYING -> OVER. Turn start: turn count +1, `turn_budget`, interest, cap at `max_budget`. One hex purchase (before spawning, adjacent to own spawn hexes, not already owned) and one spawn per turn; spawn checks own empty spawn hex, budget, `max_spawns`, strategy parses. End of turn runs only that player's minions, then endgame check (no minions; or both played `max_turns` -> minions, HP, budget, tie). Rule breaks throw `GameRuleException`; the controller sends `{status:"ERROR", player, message}` and the page alerts that player. `GameState.placeMinion` places without rules (tests only). Broadcast now also carries `phase`, `round`, `spawnable`, `gameOver`/`winner`/`reason`, spawns left, per-turn flags. Tests: `engine/GameRulesTest` (15). End-to-end STOMP script: scratchpad `stomp-e2e.mjs` (not in repo).
- Phase 5 done: DTO records in `dto/` (`ActionRequest`, `SetupRequest`, `KindDTO`, `GameStateResponse` with nested `PlayerInfo`/`MinionInfo`/`HexInfo`, `ErrorResponse`, `KindsProposedResponse`); `model/GameRoom` holds mode (DUEL/SOLITAIRE/AUTO), setup and the `GameState`; kinds carry defense + strategy (`MinionType(name, defense, strategy)`, parsed once). Removed `MoveDTO`, `/move-player`, `/setup-step`. Tests: `model/GameRoomTest` (4).
- Phase 6 done: only the `<script>` of `index.html` was replaced (lines 1-377, HTML+CSS, are byte-identical; checksum b6f44e22ac3a74051ddb9d3eb5e8b74e). The page renders everything from server state (zones, minions, HUD, buttons, endgame stats), subscribes once per room, sends intents only, escapes user text. Verified with a two-tab headless Chrome game (scratchpad `browser-e2e.mjs`) and a STOMP script (`stomp-e2e.mjs`).
- Phase 7 done: `engine/Bot.playTurn` (simple rules: buy a random adjacent hex only when own spawn hexes are full and spawns remain; spawn a random kind on a random free spawn hex if affordable or free; end turn). It calls the same `GameState` methods as humans. `GameController` schedules bot turns on a single daemon thread with `kombat.bot-delay-ms` (default 800) after the match starts and after every human action; humans can't send actions for bot players. Solitaire: human = P1, bot = P2. Auto: both bots, page is a spectator. Tests: `engine/BotTest` (4, incl. 30 seeded bot-vs-bot games to the end). Browser check: scratchpad `browser-modes.mjs`.
- Next: phase 8 (split `index.html` into css/js files, no visual change) and phase 9 (final verification), waiting for the user's OK.

## STOMP protocol (all replies go to `/topic/room/{roomId}`)
- `/app/create-room {roomId, mode: duel|solitaire|auto}`; `/app/join-room {roomId}` -> `START_SETUP` | `INVALID_CODE` | `ROOM_FULL`.
- `/app/setup-kinds {roomId, player:1, kinds:[{name, defense, strategy}]}` -> duel: `KINDS_PROPOSED {kinds}`; solitaire/auto: `START_MATCH`.
- `/app/confirm-setup {roomId, player:2}` (duel) -> `START_MATCH` (a `GameStateResponse`).
- `/app/spawn-minion {roomId, player, typeName, r, c}`, `/app/buy-hex {roomId, player, r, c}`, `/app/end-turn {roomId, player}` -> `UPDATE_STATE` (`GameStateResponse`) or `ERROR {player, message}`. Coordinates are 0-based.

## Interpretations made in phase 3 (spec is silent; change if the user disagrees)
- `row`/`col` return 1-based numbers, like the spec's figures.
- `opponent`/`ally` look along each of the six lines past other minions (a minion in between does not block the view); the nearest matching minion on each line counts. `nearby` reports the first minion of either side.
- `shoot` with a negative expenditure is a no-op. `%` by zero ends evaluation like `/` by zero.
- `Int` uses the player's own turn count; it is 0 before the player's first turn (ln 1 = 0 anyway).
- No action command ends the evaluation by itself (only `done`, divide by zero, or `move` without budget). User confirmed: keep it, players control the flow with `done` (coding game).
- Phase 4: a purchasable hex must not already be a spawn hex of either player (an occupied hex may be bought). Player identity comes from the `player` field the client sends (no login), as before.

## Open questions
None right now.
