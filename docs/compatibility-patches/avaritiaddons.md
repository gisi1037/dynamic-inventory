# Avaritiaddons

**Loaded ID:** `avaritiaddons`. **Supported screens:** Compressed Chest, Infinity Chest and Extreme Auto Crafter.

Code owner:
[`AvaritiaddonsCompatibility`](../../src/main/java/dev/gilbe/dynamicinventory/compat/AvaritiaddonsCompatibility.java).
The Compressed Chest's existing adapter ID identifies saved editor layouts.
Keep that ID when reorganizing code. Registration uses the profile's reviewed mod version.

The Infinity Chest retains its native insertion logic and integer-count slot
packets. Opening sends those packets after the vanilla snapshot and before
unlocking input. Shift-click withdrawals route into the expanded player
inventory with ordinary stack limits.
The Extreme Auto Crafter retains its real inputs, ghost recipe and separate output.

Verify attached and detached layouts, both transfer directions, full destinations,
and reopening a populated Infinity Chest with counts above 127.
