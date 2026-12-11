# Docs generator

The [docs site](https://grapeofwrath.github.io/ardan-born/) is a [Hugo](https://gohugo.io) site in `docs/`, with its own templates (no theme) and [Pagefind](https://pagefind.app) for search. Its **Ancestries**, **Classes**, **Sizes** and **Powers** pages are generated from the plugin itself. The other pages in `docs/content/` are edited by hand.

The generator needs only `python3` (3.9 or newer, no packages). Python, Hugo and Pagefind are in the Nix dev shell.

```sh
python3 tools/docs/generate.py   # rewrites docs/content/{ancestries,classes,sizes,powers}.md
hugo server -s docs           # preview at http://localhost:1313/ardan-born/ (search needs a full build, below)
git add docs tools/docs && git commit
```

To try search locally: `hugo -s docs && pagefind --site docs/public`, then serve `docs/public` under `/ardan-born/`.

Pushing to `main` publishes the site (`.github/workflows/docs.yml`). The workflow reruns the generator and fails if the committed pages are out of date, so always commit the regenerated pages along with the code change.

## Writing pages

- Every page starts with front matter giving its title: `---` / `title: "Pearl of Ossë"` / `---`. The title becomes the page's heading, so the body starts at `##`.
- Link to another page by its file, e.g. `[Dwarf](ancestries.md#dwarf)`. The build fails on a link to a missing page and warns about a missing `#heading`.
- A new page must be added to `docs/data/nav.toml`, which sets the sidebar and the order the prev/next arrows walk. The build fails if a page is missing from it.
- Each sidebar category has its own page (`heritage.md`, `race-items.md`, `lore-and-items.md`), set by `page` in `nav.toml`. Information shared by a category goes there; its pages link to it instead of repeating it.
- Templates are in `docs/layouts/`, styling in `docs/assets/css/ardan.css`.

## Where the content comes from

| Content | Source |
|---|---|
| Ancestries, classes and sizes | `src/main/resources/heritages/*.yml` |
| Titles of the powers | the `super("id", "Title", "Description")` (or `super(ID, ...)`) call in each class under `src/main/java/dev/grapeofwrath/ardanborn/heritage/powers/` |
| What each power does, in plain words | `power-effects.tsv` (power id, effect; tab-separated). The in-game descriptions aren't used |
| Extra detail on the Powers page (numbers, triggers, how powers combine) | `power-details.md`, one `## <power id>` section per power |
| Each ancestry's race item | `race-items.tsv` (heritage id, page, item name; tab-separated) |

The script stops with an error if a heritage uses a power that has no effect in `power-effects.tsv`, or an ancestry has no race item. For every new power, add a line to `power-effects.tsv`, and a section to `power-details.md` if the effect doesn't cover every rule.

## Recipe grids and item icons

Recipes are drawn with the `recipe` shortcode, and an icon can be set before a name in text or tables with the
`item` shortcode (both are in `docs/layouts/_shortcodes/`, with usage notes at the top of each file):

```
{{< recipe grid="quartz iron_ingot quartz | gold_ingot diamond gold_ingot | quartz iron_ingot quartz" result="star_of_elendil@Star_of_Elendil" >}}
{{< item redstone "Redstone Dust" >}}
```

The icons are the game's own textures, in `docs/static/icons/`. To add one, copy it out of the client jar:

```sh
tools/docs/icons ~/.local/share/PrismLauncher/libraries/com/mojang/minecraft/26.3/minecraft-26.3-client.jar <name>...
```

The textures are Mojang's; the footer of every page says so.

ArdanBorn's own items are drawn with their textures from the base resource pack (`resourcepack/`), named by item id
(`lembas`, `rune_stone_frost`). These need no jar, and should be made again whenever the pack is repainted:

```sh
tools/docs/icons lembas mathom
```
