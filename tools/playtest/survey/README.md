# Loot surveys

How often the Rings of Power and the relics are found in real structures: `survey.py` places structures, opens every
container that may hold them, refreshes each one a number of times, and records what was found. The dated files
here are the results of past runs, kept to compare against after a change to the loot.

| File | Run |
|---|---|
| `rings-2026-12-14.md`, `.json` | Rings, 10 of each place (trial chambers apart), 1 opening + 10 refreshes |
| `relics-2026-12-14.md`, `.json` | Relics, 10 of each place (trial chambers apart), 1 opening + 10 refreshes |
| `trials-2026-12-14.md`, `.json` | Rings and relics in 10 trial chambers, every vault opened once (`KIND=trials`) |
| `rings-mineshaft-fortress-2026-12-14.md`, `.json` | Mineshafts and fortresses after the raise to 5% (12445c0) |

## Running

The server must run on a throwaway **normal** world: mansions need high ground and mineshafts sit below sea level,
and neither can be placed in the flat test world. `tools/playtest/server` writes a flat world, so for a survey
start it with these two lines in place of `level-type=minecraft\:flat`, and put the script back after it is up:

```
level-type=minecraft\:normal
level-name=survey-world
```

Then, in the playtest shell with the client up (the vaults are opened by the tester with a key):

```
KIND=rings  python3 tools/playtest/survey/survey.py                    # every place
KIND=relics python3 tools/playtest/survey/survey.py igloo shipwreck    # some places, by structure id
```

`N` (structures of each kind, 10), `REFRESH` (refreshes of each container, 10), `BASE` (where in the world, 500000)
and `WORLD` (`survey-world`) may be set. Results go to `results-<KIND>.json` here, written after each structure, and a
rerun skips what is done. Each structure loads about 600 chunks: when done, stop the server and delete
`run-test/survey-world`; the next start is flat again.

- A normal world makes structures of its own, and one may fall in the area loaded around a placed one: the
  containers (and chest carts) there before placing are noted and left out.
- Containers are opened on the server (`execute if items`), which raises the same loot event as a player opening
  them; ominous and plain vaults are opened by the tester with the matching key, once each (they can't be refreshed).
- Unique items (the four unique rings, the Silmaril) are released before every pass, so each pass is a fresh world.
- End cities and mansions are retried at other spots until they fit; a type may end with fewer than `N`.
- Mobs (elder guardians, the Wither, the Ender Dragon) and rivers are not covered.
