# AGENTS.md — Civs

Civs is a Bukkit/Paper RPG plugin (land management via Towns & Regions), built as a single Maven module producing `target/civs-1.11.7.jar`.

## Current Runtime & Branch Truth
- **Target runtime:** **Paper 26.3 / Java 25** (compiled against `paper-api 26.2.build.121-stable`).
- **Active base branch:** **`chore/paper-26.2-audit`** (do **not** branch off `master` — it is far behind).
- **Large repository notice:** `scripts/qa/.venv/` exists in git history (~4 GB). When creating local worktrees, use sparse-checkout excluding it:
  ```bash
  git worktree add --no-checkout -b feat/<name> <dir> origin/chore/paper-26.2-audit
  git -C <dir> sparse-checkout init --no-cone
  git -C <dir> sparse-checkout set '/*' '!scripts/qa/.venv/'
  git -C <dir> checkout
  ```

## Build & Package
- Build jar: `mvn -B -Dmaven.test.skip=true package` → `target/civs-1.11.7.jar` (legacy Bukkit-mock unit tests do not compile cleanly against Paper 26.2+).
- Do **not** run heavy builds/clones on the production host (`nuvem`, sensitive boot SSD and shared 7.4 GB RAM). Build locally or in CI.
- **NoCheatPlus 1.5 dependency:** if `~/.m2` does not have `com.github.Updated-NoCheatPlus.NoCheatPlus:nocheatplus:1.5`, install the upstream GitHub release jar with a stripped pom (jitpack returns 404).

## Integration Contract with RPGServer (`Daniel730/civs-quests`)
- When `external-class-management: true` is set in `config.yml` (default in `hybrid/config.yml`):
  - Player identity/path is owned by `RPGServer` (`warrior`, `merchant`, `builder`, or `default` = Adventurer).
  - `ClassManager.syncExternalClass(Player, String)` updates the player's current `CivClass` **in-place** (preserving `id`, `level`, `selectedSpells`, `spellSlotOrder`, mana) without touching `Attribute.MAX_HEALTH` / `healthScale` (layered hearts belong to `RPGServer`).
  - Manual class switching/creation/deletion in `ClassMenu`, `ClassListMenu`, `ClassTypeListMenu`, and `ConfirmationMenu` is disabled.
- Keep `GuideNpcInteractEvent` and `TutorialChooseCompleteEvent` signatures stable; `RPGServer` depends on them.

## Rules
- Workflow: branch → PR against `chore/paper-26.2-audit` → verify build → merge → deploy when server is empty.
- Never commit secrets, `.env`, tokens, or Python `.venv/` / `__pycache__/`.
- Keep changes minimal and avoid altering unrelated legacy code or tests.
- Language: reply to Daniel in Brazilian Portuguese; commits and PR titles in conventional English.
