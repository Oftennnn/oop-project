# Status — where we stopped (2026-12-26)

Read this first when the user comes back, together with `CLAUDE.md` (architecture, rules, decisions, protocol)
and `fixed.md` (every change and where it is).

## Where the code is
- Branch: **`refactor/spec-compliance`**, committed and pushed to `origin`.
- `main` is still the **old** version; the user has not decided about merging. Ask first.
- Checked on 2026-12-26: clean build, 75 tests pass, and the packaged jar played duel, solitaire and auto
  games to the end over WebSocket. The browser screens were not re-checked that day.

## Open decisions for the user
- Merge into `main` (a pull request is suggested).
- `config.txt` was committed with the user's own values (`hex_purchase_cost=100`, `init_budget=500`,
  `max_turns=100`, `max_spawns=5`), not the spec sample.
- Review finding not fixed: the lexer accepts Thai digits/letters (`Lexer.java`, `Character.isDigit/isLetter`).
- Exit button: a styled in-game confirm instead of the browser `confirm`, and telling the PvP opponent when someone leaves.
- Remove `ngrok.exe`, `git-log-*.txt` and `.idea/` from the repo.
- Phase 4 project report (not asked for).

## Notes
- The user declined running visible-Chrome scripts that play the game (twice). A headless screenshot check was fine.
- Start: `./mvnw.cmd spring-boot:run` → http://localhost:8080. Rules: ask before big changes, don't change the design unless asked, commit only when asked.
