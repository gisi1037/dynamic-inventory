# Binnie's Mods

**Loaded IDs:** `BinnieCore` and `Genetics`. The Acclimatiser supports the
expanded inventory in attached and detached mode.

Binnie builds its slots from client widgets and registers them on the server.
`AcclimatiserContainer` creates the same native slot IDs before the opening
handshake. The machine uses Binnie's insertion rules. Extractions use Dynamic
Inventory's player-slot routing.

Audit other Binnie machines and storage independently, including
attached-inventory discovery and custom slot widgets. Record the actual module
IDs required by a patch rather than treating `BinnieCore` as proof of every add-on.

Reuse common chest or MUI inventory services where applicable. Preserve native
storage capacities and transfer/filter policies; fix a proven shared layout issue
once in the common layer rather than cloning it into each Binnie screen.

Verify small/large attached inventories, priority when multiple neighbors exist,
final slots, scrolling, both transfer directions, typed NBT and native callbacks.
