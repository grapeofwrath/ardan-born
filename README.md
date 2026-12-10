# ArdanBorn

> [!WARNING]
> **Use at your own risk.** ArdanBorn was vibe coded with Claude. It's published here on GitHub only, and I have no plans to release it on any other platform.

Paper 26.3 plugin for a Tolkien-themed server:

- **Heritage**: each player chooses an ancestry, a class and a size, each with its own powers. Merged from [origins-arda](https://github.com/grapeofwrath/origins-arda).
- **Custom armor sets** made at a smithing table, starting with the **Arkenstone**.

📖 **[Docs](https://grapeofwrath.github.io/ardan-born/)**: every ancestry, class and power, the armor, commands, and full install notes.

## Install

1. Put `ArdanBorn-*.jar` in `plugins/` and start the server. No other plugin is needed.

See [Installation](https://grapeofwrath.github.io/ardan-born/installation/) in the docs for editing the heritage files.

## Development

Requires Nix with flakes and direnv (`direnv allow`), or JDK 25.

```
./gradlew build      # build/libs/ardan-born-<version>.jar
./gradlew runServer  # local test server in ./run
```

The docs site lives in `docs/` (Hugo); its ancestry, class, size and power pages are generated from the code. See [`tools/docs`](tools/docs/README.md).

To paint armor on a player in 3D, run `python3 tools/blockbench/armor_preview.py` and open a model from `build/blockbench/` in Blockbench (in the dev shell). Each armor texture is linked to its file in `resourcepack/`, so saving it in Blockbench updates the pack. `tools/blockbench/kit` zips the script with a guide (`build/ardanborn-blockbench-kit.zip`, and the copy published at [pack/ardanborn-blockbench-kit.zip](https://grapeofwrath.github.io/ardan-born/pack/ardanborn-blockbench-kit.zip)) for anyone painting from the unzipped base pack.
