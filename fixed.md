# What was changed, and where

The work is on branch `refactor/spec-compliance`. `main` still has the old version.

- **Part A** is the work after `48802fc`: review fixes, `strat1.txt`, the Exit button and docs.
- **Part B** is a short summary of the earlier, committed refactor.

All paths are relative to the project root. Run `./mvnw.cmd test`: all 75 tests pass.

---

## Part A — After `48802fc`

### A1. Code review fixes

#### 1. A running game could be wiped out by "create room" with the same code

- **Problem:** creating a room with a code that already existed replaced that room,
  even in the middle of a match. A repeated random code, or someone sending the code
  on purpose, erased the game.
- **Fix:** the server refuses a code that is already in use and never replaces a room.
  It replies `ROOM_CREATED` or `ROOM_TAKEN`. Only the tab that is creating the room
  reacts to `ROOM_TAKEN`, and it picks a new code. Players already in that room see nothing.
- **Where:**
  - `src/main/java/com/example/kombat/service/RoomRegistry.java` — new `putIfAbsent(...)`
  - `src/main/java/com/example/kombat/controller/GameController.java` — `createRoom(...)`
  - `src/main/resources/static/js/game.js` — `createPending` flag; `hostGame()`,
    `selectMode()` and `leaveRoom()` set or clear it; new `ROOM_CREATED` and
    `ROOM_TAKEN` cases in `onRoomMessage()`
- **Test:** `src/test/java/com/example/kombat/controller/GameControllerTest.java` (new file)

#### 2. Nested `while` loops could freeze the server

- **Problem:** the limit of 10000 counted each loop separately, so nested loops
  multiplied: `while (1) while (1) while (1) ...` is about 10¹² steps. This locked the
  room, and in bot games it also stopped every other room's bots.
- **Fix:** all `while` loops of one minion in one turn share a total of 100,000 rounds.
  When the total is used up, that minion's turn ends as if it ran `done`. A single loop
  still runs its full 10000 rounds, as the spec says.
- **Where:**
  - `src/main/java/com/example/kombat/language/evaluator/Evaluator.java` —
    `MAX_TOTAL_LOOP_ITERATIONS`, `countLoopIteration()`
  - `src/main/java/com/example/kombat/language/ast/WhileNode.java` — calls
    `countLoopIteration()` every round
- **Tests:** `StrategyLanguageTest` — `nestedWhileLoopsShareOneTotalIterationLimit`,
  `singleWhileLoopStillRunsTenThousandTimes`

#### 3. A very deeply nested strategy crashed setup instead of showing an error

- **Problem:** for example, 20000 `(` in a row overflowed the parser's stack. That
  error was not caught: `/api/validate-strategy` returned HTTP 500, and the setup
  screen waited forever.
- **Fix:**
  - Nesting deeper than 200 levels (blocks, if, while, brackets, `^`) is now a normal
    syntax error: "nested too deeply".
  - A stack overflow while a strategy runs (for example a huge flat `1+1+1+...`)
    ends that minion's turn instead of crashing.
- **Where:**
  - `src/main/java/com/example/kombat/language/parser/Parser.java` —
    `MAX_NESTING_DEPTH`, `enter()`, depth counting in `parseStatement()`,
    `parseExpression()` and `parseFactor()`; safety catch in `parseStrategy()`
  - `src/main/java/com/example/kombat/language/evaluator/Evaluator.java` — `run(...)`
    catches `StackOverflowError`
- **Tests:** `StrategyLanguageTest` — `deeplyNestedStrategyIsASyntaxErrorNotACrash`,
  `veryLongFlatExpressionEndsTheTurnInsteadOfCrashing`

#### 4. A bad config value could freeze the game, and a failed bot turn was silent

- **Problem:**
  - With `max_spawns=0`, nobody could place the free setup minion, and End Turn
    requires it, so the game never started.
  - If a bot turn failed, the error was only printed on the server, and the game
    stopped with no message on the page.
- **Fix:**
  - Config values that make the game unplayable are ignored with a warning, and the
    spec's value is used instead. `init_hp`, `max_turns` and `max_spawns` must be at
    least 1; the others must not be negative.
  - A failed bot turn now sends an `ERROR` message to the page ("the bot has stopped").
- **Where:**
  - `src/main/java/com/example/kombat/engine/GameConfig.java` — `parse(...)` and new
    `minimumOf(...)`
  - `src/main/java/com/example/kombat/controller/GameController.java` — `runBotTurn(...)`
- **Test:** `GameRulesTest` — `configIgnoresValuesThatMakeTheGameUnplayable`

#### 5. An empty hex kept showing the old minion's tooltip

- **Problem:** after a minion moved or died, hovering its old hex still showed
  "HP 100 DEF 1".
- **Fix:** the tooltip is cleared each time the board is redrawn.
- **Where:** `src/main/resources/static/js/game.js` — `redrawBoard(...)`
  (`hex.title = ''`)

### A2. Corrected sample strategy: `strat1.txt`

- **Where:** `strat1.txt` (project root). Every fix is listed at the top of the file
  and marked `# FIX` on the line it changes.
- **What was wrong in the spec's *Sample minion strategy*:**
  1. **Syntax:** `move right`. There is no `right` direction on the hex board.
     It is now `move downright`.
  2. **Syntax:** `else if (...) move up` was missing `then`.
  3. **Logic:** when the opponent was far away, every move went one direction off
     (an opponent up-left made it move down-left). It now uses the same direction
     order as the shooting part.
  4. **Logic:** the shot cost `10 ^ (nearby % 100 + 1)` was about 10¹², so the minion
     never shot. It is now `10^(HP digits) + 10^(defense digits)`, which always kills
     in one shot.
  5. **Logic:** only random moves counted toward the limit of 3 moves, so chasing an
     opponent, or a blocked move (which still costs 1), could use up almost the whole
     budget in one turn. Every action now counts (at most 3 per turn), and the minion
     stops if it cannot afford a shot.
- **Tests:** `StrategyLanguageTest` — `strat1KillsAnAdjacentOpponentWithOneShot`,
  `strat1WalksTowardsAFarOpponentThenShoots`, `strat1DoesAtMostThreeActionsWhenBlocked`

### A3. Red Exit button on the game screen

- **What:** a red **Exit** button in the bottom-left corner of the game screen. It asks
  *"Are you sure you want to exit to the main menu? You will leave this game."*
  - **Cancel** keeps you in the game.
  - **OK** goes to the main menu and forgets the room.
- **Where:**
  - `src/main/resources/static/index.html` — `<button id="exitGameBtn">` inside `#gameScreen`
  - `src/main/resources/static/css/style.css` — `#exitGameBtn` (position, red gradient)
  - `src/main/resources/static/js/game.js` — new `exitGame()`
- **Note:** in Player vs Player, the other player is not told that you left.

### A4. Documentation

- `README.md` (new) — what the game is, how to run and play it, the language, the config,
  and the project layout.
- `fixed.md` (this file).
- `CLAUDE.md` — new protocol messages (`ROOM_CREATED`, `ROOM_TAKEN`), the new
  "Safety limits" section, the Exit button, test counts, and where `strat1.txt` is.
- `status.md` — notes on where the work stopped.

### Not changed by me

- `src/main/resources/config.txt` has the project owner's own values, which were not part of this work:
  `hex_purchase_cost=100`, `init_budget=500`, `max_turns=100`, `max_spawns=5`.
  The spec's sample values are `1000`, `10000`, `69` and `47`.

---

## Part B — Earlier refactor (already committed on `refactor/spec-compliance`)

| Commit | What changed | Main places |
|---|---|---|
| `af0f4e5` | Cleanup. The config file follows the spec. The strategy language follows the spec grammar (`long` math, `^`, `#` comments, variables, special variables, `opponent`/`ally`/`nearby`, `move`/`shoot` costs, while limit). All game rules moved to the server. | `engine/`, `language/`, `config/GameConfigLoader.java`, `src/main/resources/config.txt` |
| `6406d87` | Typed messages between page and server. Shared setup in Player vs Player (P1 proposes, P2 confirms). The page only draws server state; the look is unchanged. | `dto/`, `model/`, `controller/GameController.java`, `static/` |
| `11329e3` | Bots for Player vs Bot and Bot vs Bot. | `engine/Bot.java`, `controller/GameController.java` |
| `fa1204c` | CSS and JS moved out of `index.html` into `css/style.css` and `js/game.js` (pixel-identical). Final checks. | `static/` |
| `9f28440` | The default strategy no longer leaves Player 1's minions stuck on the top edge. End Turn is disabled when it is not your turn. | `static/js/game.js` |
| `48802fc` | Refreshing the page keeps you in your room or game. | `controller/RoomController.java`, `service/RoomRegistry.java`, `static/js/game.js` |
