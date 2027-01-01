# Mega Pack

Minecraft **1.21.1**, **NeoForge 21.1.268**. It's a [packwiz](https://packwiz.infra.link/) pack, so your mods update on their own every time you launch.

## Install (Prism Launcher)

1. Download [`instance/Mega-Pack.zip`](https://github.com/Krazyphishify/mega-pack/raw/main/instance/Mega-Pack.zip).
2. In Prism: **Add Instance → Import → choose the zip → OK**.
3. Launch it. The instance is set to use up to 12 GB of RAM (Edit → Settings → Java to change it). The first launch downloads all the mods, which takes a minute or two. After that, each launch only fetches whatever changed.

The pre-launch command (Edit → Settings → Custom commands) is:

```
"$INST_JAVA" -jar packwiz-installer-bootstrap.jar https://raw.githubusercontent.com/Krazyphishify/mega-pack/main/pack.toml
```


## Mega Pack Lite (for slower computers)

The same pack and the same server, without the heavy visual and sound extras: no shaders (Iris), no Distant Horizons, no entity model/texture mods, no Sound Physics or extra ambience, and none of the texture packs. Performance mods like Sodium, ModernFix and Entity Culling stay in.

1. Download [`instance/Mega-Pack-Lite.zip`](https://github.com/Krazyphishify/mega-pack/raw/main/instance/Mega-Pack-Lite.zip).
2. In Prism: **Add Instance → Import → choose the zip → OK**. It's set to use up to 6 GB of RAM.
3. Launch it and join the server as usual.

Already have the normal pack installed? Instead of a new instance, change the pre-launch command (Edit → Settings → Custom commands) to end in `/lite/pack.toml` instead of `/main/pack.toml`. The next launch removes the extras.

Lite is rebuilt automatically from the main pack on every update (the `lite` branch), so it never falls behind. The list of what it leaves out is [`lite/exclude.txt`](lite/exclude.txt).
## Updating the pack (maintainers)

Get the `packwiz` CLI (`go install github.com/packwiz/packwiz@latest`), then:

```
packwiz modrinth add <slug>        # add from Modrinth
packwiz curseforge add <slug>      # add from CurseForge
packwiz update --all               # update everything that has an update source
packwiz remove <name>
packwiz refresh                    # needed after you hand-edit anything in mods/
```

Commit and push to `main`. Players get the change the next time they launch.

Each mod is a `mods/*.pw.toml` file that points at its download (Modrinth, CurseForge, or a GitHub release) and pins a hash. Ported Hex Casting addons come from the
[hex-addon-ports](https://github.com/Krazyphishify/hex-addon-ports) releases. To move to a new release, change the `url` and `hash` in those files, then run `packwiz refresh`.

A few jars aren't on Modrinth or CurseForge, so they're stored here directly (see [THIRD_PARTY.md](THIRD_PARTY.md)).

[Create: Expeditions](https://www.curseforge.com/minecraft/mc-mods/create-expeditions) by Quinn White blocks automatic CurseForge downloads, so its entry downloads the unmodified jar straight from CurseForge's own file server, as its license asks. The jar is never stored in this repo.

Not included yet: configs, resource packs and shader packs. They can be added later under `config/` etc. and will sync the same way.
