# Mega Test Pack (branch `test`)

Same as the Mega Pack (`main`), plus things being tried out before they go to everyone:

- **Immersive Portals - CE** 6.1.3.1 (CurseForge): see-through Nether/End portals.
- **C2ME removed**: its chunk-system rewrite crashes Immersive Portals when a world loads.
- The Aether has its own Immersive Portals support built in (see-through Aether portal, water-bucket lighting).
- `moonlight-global-datapacks/immersive_modded_portals`: converts **The Sift**'s portal into a
  see-through portal (`imm_ptl:convert_conventional_portal`, triggered when a player first uses it).

The Prism instance in `instance/Mega-Test-Pack.zip` updates from this branch, not `main`.
To keep it in step with the real pack: `git checkout test && git merge main`.
