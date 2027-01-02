# Repaved

Repaved is a free, open-source car launcher for Android head units. It
needs no account and no Google. The map is the home screen, and cards
for music, weather and turns float on top of it.

**Status, Jan. 1, 2027: in design.** The app only draws a map so far.
Nothing here has run on a head unit.

These rules are for every agent and every person who works here. You
are not the only one. Assume someone else is in this repo right now.

## Read in this order

1. This file.
2. The `AGENTS.md` in the folder you will change. Some tools load only
   this one, so open the other yourself.
3. [DECISIONS.md](DECISIONS.md): what is settled, and why.
4. [ROADMAP.md](ROADMAP.md): your milestone, and what "done" means.
5. `.scratch/README.md`, if your clone has it. It holds the drawings,
   the build briefs and private notes. Git ignores it, so a fresh clone
   has none. If your task needs a screen that you have no drawing of,
   stop and ask for it. Do not invent one.

Do not add a `CLAUDE.md` or `CLAUDE.local.md`. Claude Code reads
`AGENTS.md` by itself, and it stops doing that when either file exists.

## Where things go

| Path | What it holds |
| --- | --- |
| `app/` | The Android app, `app.repaved.launcher` |
| `roadbase/` | The offline map engine, `app.repaved.roadbase`. Starts at 0.7. |
| `signs/` | One file per country: colors, shapes, units, time zones |
| `scenarios/` | Searches, drives and bad-signal cases the app must pass |
| `docs/` | Pages for drivers. GitHub shows them, and the site is built from them. |
| `site/` | The tooling behind repaved.app. It holds no page text. |
| [CREDITS.md](CREDITS.md) | Other people's code, data and fonts |

A fact lives in one place. Link to it. Never keep a second copy.

## Working beside other agents

Git and GitHub are the only shared record. There is no other board.

**Look before you start.** Run `git fetch --prune`, then check the open
pull requests, `git branch --all` and `git worktree list`. If someone
has the work, pick something else.

**Claim it in public.** Push your branch and open a draft pull request
after your first commit. The draft is the claim. With no GitHub access,
the local branch is the claim, and you say so when you finish.

**One task, one branch, one worktree.** Name the branch for the folder
and the job, such as `app/map` or `site/v1`. A clone of your own works
too. Never work in a folder where another agent has changes.

```bash
git worktree add ../repaved-worktrees/app-map -b app/map origin/main
```

**One folder per branch.** `docs/` and `site/` count as one. If you need
a change in another folder, make it a small pull request of its own and
land it first.

**Shared files are everyone's.** These are `signs/*.json`, `scenarios/`,
the root Markdown files, every `AGENTS.md`, and the app's Gradle files,
manifest and string files. Change one in its own commit, keep it small,
and merge it soon.

**Leave what is not yours.** That means branches, uncommitted changes,
worktrees and running programs.

- Never use `git stash`. All worktrees share one stash list.
- Never run `git clean` with `-x`. It deletes `.scratch/` for good.
- Never rewrite or force-push a branch that has been pushed. To catch
  up, merge `main` into it.
- Add and commit by name: `git add path/to/file`, then
  `git commit -- path/to/file`. Never `git add -A`.
- Stop a program by its process ID, and only one that you started.
  `pkill`, `adb kill-server` and `./gradlew --stop` hit everyone.
- If a port is taken, use another one.

**One emulator each.** Name it after your branch and pass its serial to
every command: `adb -s emulator-5556 ...`. The head unit is one device
in one car. Nothing is installed on it unless Niko says so.

**Leave work that someone else can finish.** Before you stop, commit,
push and update the pull request: what is done, what is left, what you
tried that failed, and what you could not check. The next agent knows
only what you wrote there.

## What needs Niko

Niko Lowry owns this repo. He decides these, and only in his own words:

- merging to `main`, releases, signing keys and repo settings;
- a new screen, a new feature, or a change to anything that
  [DECISIONS.md](DECISIONS.md) marks as his;
- a new permission, or a new service that the app would contact;
- the wording of `README.md`;
- posting anywhere but your own pull request: issues, discussions, other
  projects, email;
- the package ID, the domain, DNS and the `CNAME` file;
- anything installed on the head unit or changed on it.

Ask with two to four choices, your pick first, one question for each
decision. Ask before you build, at the top of your message. Never bury
an open question in a closing note.

**Stay on your milestone.** An idea or a gap outside your job gets one
line in ROADMAP.md, not code.

You decide how the code is built, as long as it follows the rules here.
If the next agent would wonder why, add it to DECISIONS.md and mark it
as an agent's pick. If your change reopens an older decision, say so.

## Rules for every version

- **Reachable without touch.** Every control shows a clear focus ring.
  Arrow keys move in a sensible order, Enter selects and Back goes
  back. Focus never gets stuck or lost. No special code for one car's
  knob.
- **Works anywhere.** No rule, unit, sign or source assumes the United
  States. If data covers only some countries, the feature hides in the
  rest. Check Berlin, London, Sydney and Tokyo as well as Naples,
  Florida.
- **Ready to translate.** Every word on screen is in a string file.
- **Fits the screen.** 1280x480 first, then 1920x720, with the driver on
  the left and on the right.
- **Runs on Android 10** (API 29) without Google Play services.
- **No chores.** Nobody needs a computer, root, a key or an account. Any
  download happens inside the app, after it asks and shows the size.
- **Nothing empty.** No card for hardware that is not there, and no
  pop-up over the map to say that the internet or GPS is missing.
- **Reads the car, never commands it.** Do not send commands, change
  factory settings or switch off any `com.wits` app.
- **Calm.** No neon, spinning cars, animated gauges or theme packs.
- **Honest.** No page or screen says the app can do something it cannot
  do yet. Never promise privacy. Say what is sent, and to whom.
- **A miss becomes a test.** Every search or drive that goes wrong is
  added to `scenarios/`.

## Code from other projects

| Project | License | What you may take |
| --- | --- | --- |
| [Vela](https://github.com/PimpinPumpkin/Vela) | GPL-3.0 | Code, except anything that talks to Google |
| [Femto Car Launcher](https://github.com/seijikohara/femto-car-launcher) | Apache-2.0 | Code |
| LiteDash, JMC Car, Crux, SiphonDSP_J, KSW-ToolKit-Service, GeoShare | GPL-3.0 | Code |
| ksw-headunit-guide | MIT | Code |
| Car Launcher by wpfyorg, AutoLink | AGPL-3.0 | Ideas only |
| Carside | None | Nothing |
| Dashwheel | Bars competing apps | Nothing |

When you copy code, keep its notice. Name the project, file and commit
in a comment at the top, and add a line to CREDITS.md in the same
commit. For any other project, check the license first.

## Code style

- 80 columns, everywhere. Blank space beats packed lines.
- One condition per line. Guard clauses that return early, not `else if`
  chains.
- Constants at the top. Functions in the order they are called.
- Names of files that we choose use dots or hyphens, never underscores.
  Android resources must use underscores, so they do.
- Comments say why, in full sentences. The code says what.
- No new dependency without a reason in the commit message. Name what it
  pulls in.

## Writing

Use AP style at a ninth-grade reading level, in docs, screens, comments
and commits. Short sentences. Speak to the driver as "you." No emoji and
no exclamation points.

## Commits and pull requests

- Conventional commits with the folder as the scope, such as
  `feat(app): follow the car on the map`. The body says why.
- One file per commit. Files that only work together share one. No
  commit leaves the tree broken.
- Use the git identity that is already set up. Do not change git config.
  End each message with a `Co-authored-by:` line that names you.
- Run the checks for your folder. In the pull request, say what you ran,
  what you saw, and what you could not run. "It compiles" is not "it
  works."
