# Inventory panels

**Slot locks.** Alt+Shift+left-click a player inventory slot to lock or unlock it.
A gold padlock marks the slot. Locks follow the slot across layouts and game sessions
and block transfers, sorting, and manual drops. Empty slots can also be
locked to reserve them. Equipped items still work normally, including durability,
consumable use, and the world's death rules. When the game forces a full inventory
drop, a full lock is released if its stack was dropped. Reserved empty slots and
item-type filters stay in place. To use a different mouse button with
Alt+Shift, set `slotLock.mouseButton` in `config/dynamicinventory-client.cfg`
(`0` for left, `1` for right, or `2` for middle).

**Item-type locks.** Alt+Shift+right-click with an item in the slot or on the
cursor to restrict that slot to the same item and subtype. An empty filtered
slot shows a ghost of the item. The same shortcut removes the filter, and
matching items can be placed or taken normally. If right-click is assigned to
full locks, use Alt+Shift+left-click for item-type locks instead.
Sorting a player panel returns matching stacks to empty filtered slots in any player panel.
Shift-click, bulk moves, and push-scrolling also fill matching empty filtered slots before
the usual destinations. Ghosts preserve the sample item's custom appearance when it is saved.

**Swappable hotbars → Swap locks: Ignore** is the default for new configurations.
Full locks travel with successful swaps, including reserved empty slots. Item-type
filters stay on their assigned slots and accept only matching stacks. In **Respect**
mode, a slot pair stays in place if either slot has a full lock or an item-type filter.

**Experimental fluid storage (GTNH 2.9.1).** Set `B:enabled=true` in the
`experimental` section of the server's `config/dynamicinventory-fluid-slots.cfg`
and restart. In single-player, use the instance's config. The **Fluids** button in
the player inventory toggles a separate panel with four slots, each holding
16,000 mB of one fluid. Drag the panel by its header to move it. It remembers its
position when reopened, and crafting stays available. With the panel open,
Shift-click one filled container to store its fluid
in a matching slot or an empty one. You can also left-click a specific fluid
slot with a container, or drag the container there and release. Right-click a
fluid slot with a compatible container to fill it.

The experiment supports reversible Forge containers and portable tanks. It
leaves the original stack untouched if a transformed container has nowhere to
go. Fluid storage survives death and disabling the experiment.

Attached inventory stays the default. Separate panels are enabled for the main
player inventory and all eleven vanilla container families: chests, crafting,
furnaces, dispensers/droppers, hoppers, brewing, enchanting, beacons, anvils,
merchants and horses. Double/trapped/ender chests, chest/hopper minecarts and
chested donkey/mule inventories share their native family. The pack's Et Futurum
brewing, enchanting and anvil replacements are admitted explicitly too. The next
storage batch adds all eleven Iron Chests tiers, Baby Chest and Compressed Chest.
HarvestCraft's reviewed processing machines also support separate panels; the
nightly lab includes its seven enabled machines (the Grinder is pack-disabled).
AE2's 27 exact reviewed machine, terminal and standalone tool families support separate panels,
including their native upgrade, view-cell and network-tool side frames.

With a container open and an empty cursor, Ctrl+Space+left-click a pin in **AE2 Pins**
to move as much of that item as the open container can accept from the linked
wireless network. The shortcut fills compatible container slots only.

Sorting a detached player-storage panel affects only that panel's members,
including offscreen rows. The Main header's sort button sorts Main; native pins
and locked-slot rules still apply. In the player inventory screen, Shift-clicking
Main first fills the hotbar. Any remainder goes to the opposite half of Main,
divided at a row boundary; it never uses satellite panels. Open container screens
continue to use their native Shift-click transfer behavior, with automatic player
destinations restricted to Main and its active hotbar while detached. Ground pickups use the same
Main-only rule; subpanels and reserved hotbar rows are skipped for both existing
stack merges and empty slots. Main includes its offscreen rows. If it is full,
items remain on the ground or in the source container. Manual placement into a
subpanel remains available. The server stores the player's Main membership for
pickups before the next login's layout synchronization, and an open supported
interface uses its own Main membership. This routing requires the updated mod on
both client and server. Attached mode uses the normal full-inventory routes again;
saved subpanel allocations remain available when detaching later.
Other modded machine GUIs keep their attached layout. No storage capacity is granted
by panels. See the [vanilla UI lab](vanilla-ui-lab.md) and
[storage panel lab](storage-panel-batches.md) for the test worlds.

MUI2 detached panels inherit their machine's native background artwork, tint and
label color, including steam and machine-specific themes. Native slot artwork
continues to be drawn by the existing widgets. Explicit frame-style overrides
still use the selected unified inventory style; hotbar-bank frames follow the
native MUI2 theme as well.
Attached inventory bands use the same compact side padding as the player
inventory. Extra scrollbar space is reserved only when storage rows overflow;
an inventory that fits in full no longer widens the surrounding frame for an
unused scrollbar. Native machine controls still retain their required width.

Click the small panel icon to detach/reattach; right-click it for settings.
For interfaces using the global default, this saves a shared attach/detach toggle
and keeps the blue global outline. Reopening this or another inheriting interface
uses the same mode. A mode-only change in the panel menu has the same behavior.
Saving geometry, allocation or style edits creates an override; custom layouts
continue to save their own breakout mode independently.
Automatic fitting places inventory panels below or beside their machine, including
when reopening MUI2 screens. Space above the machine is used only when the saved
layout explicitly placed that panel there; valid authored above/beside positions
remain intact. If no permitted space fits a usable panel, the interface stays
attached. Fitting never rewrites the saved layout or creates an override.
Drag a
title to move a panel and a corner to resize. The frame follows the pointer while
whole rows/columns fit inside it; overflow scrolls. Main keeps all nine hotbar
slots and wraps them into additional rows when its storage grid is narrower than nine columns.
Dragging and corner resizing follow the current cursor each rendered frame;
clicks and the saved layout are still committed through the normal input events.
Wide and Compact use the same vertical anchor for the character/crafting section.
NEI's per-frame potion-offset recentering is bypassed only for this owned player
screen, so it preserves both that shared anchor and the saved dragged position.
With the inventory detached, drag the small four-arrow handle beside its layout
button to move the character, armor, crafting and Baubles section together.
It follows the cursor each frame, uses weak alignment and snaps clear of inventory
panels on release. Escape cancels the drag; right-clicking the handle resets its
position. The saved position is a separate client presentation preference, so
moving this section does not create a custom inventory-panel override or translate
the inventory panels. Reattaching returns the combined inventory to a fitting
default position; detaching restores the saved character-section position.
Hold **Alt** during a corner resize to snap to the nearest complete rows and
columns, including the space for Main's wrapped hotbar. The opposite corner
stays fixed, and neighboring frames and screen edges still limit the size.
Release Alt to return to smooth resizing. You can toggle it during the gesture.
An incomplete final storage row in Main is centered beneath the full rows,
including when scrolled into view. Side-panel grids keep their row alignment.
In the player inventory's top-right grid-icon menu, **Last row: Centered / Left** changes this
client preference for attached and detached main inventories. It saves immediately
and defaults to centered. The detached crafting/equipment section has eight extra
pixels of bottom padding, included in its collision bounds.

In **Panels & layout**, add or select a named panel and edit slot counts directly
in the list. The selected panel's name, width, height, X/Y position and visibility
are editable alongside that list. Switching panels loads that panel's own values;
sizes and positions are independent. Editing a side panel's count automatically
takes slots from Main or returns them to Main. Main shows the remainder; requests
larger than its available capacity are rejected. Each side panel has an **X** in
the list to remove it directly and return its slots to Main.
Zero-slot draft panels are listed but do not create empty floating windows.
All detached panels can be one slot wide when there is enough height; a narrow
Main reserves the height required for its wrapped hotbar. Title drags can pass
through inventory panels and machine/equipment sections while held. On release,
the panel settles at the nearest unobstructed position, with a one-pixel gap;
it never shrinks or returns to its previous edge. Nearby edges and centers align
within three GUI pixels, with faint guides while dragging. Resizing stops at
neighboring frames, while an already-touching edge can resize away or parallel
to its neighbor.
Hidden panels retain their slots and items; hiding Main
leaves a settings icon available to restore it.

The menu edits this interface's layout, including names, panel list, allocations,
geometry and appearance. The combined overview and the separate Style page affect the selected panel. The
**Main: Attached/Detached** control switches the complete inventory presentation.
**Make global default** copies the complete current draft into the global default
and makes this interface inherit it. **Reset to global default** clears every panel's override for this interface, including
panel list, slot allocations, breakout mode, geometry and visibility. Other interfaces keep their overrides. Player settings
also provide resets for the global layout, all machine overrides and mod groups.
Inherited panel groups retain their offset from the machine's bottom center,
adapting to different machine sizes and screen dimensions. Custom overrides
keep their own positions. A subtle **blue** outline around the split button means
Global; an **orange** outline means Custom. Hover the button for an explanation.
Applying an unchanged layout
does not create a custom override.
Schema 7 stores the reference machine and viewport for global and custom layouts.
Panel offsets and gaps use authored GUI pixels, so changing GUI scale does not
spread the group apart. Global layouts follow the machine's bottom center;
custom layouts retain their own offset from its origin. Screen edges and fixed
controls can still require fitting when the group cannot fit at a larger scale.
Older layouts learn their reference on first opening, retaining names, allocations
and styling. Their exact original configuration is backed up before migration.

In **Profiles**, type a name and choose **Save profile** to keep the current
panel draft as a reusable layout. The same name offers **Update profile**.
Click **Load: name** to make a saved layout the global default and inherit it
on the current interface; other custom overrides are preserved. **X** removes
the saved profile without changing the active layout. Profiles include all
panel names, slot reservations, geometry, visibility, styling and the reference
machine; they exclude ordinary player preferences such as AE2 rows and centering.
Up to 32 profiles are saved in `config/dynamicinventory/panel-layout-presets.json`.
Schema 5 migrates older shared lists into complete layouts for their known
interfaces. An attached global default starts with Main only. The original file
is retained as an exact schema-version backup on the first save.

Hold **Alt** to reveal the compact **W −/+** and **H −/+** toolbar beside a
side panel. Hover to preview the storage slots borrowed from or returned to Main.
The raised buttons use the active resource pack's native Minecraft widget texture.
Adding a column preserves each existing row; growth fills a partial final row as
needed. The hotbar and other side panels keep their identities. Controls disable
when Main lacks slots, a minimum dimension is reached, or another frame/screen
edge blocks expansion. Only ordinary player-storage presentation changes; no
server item-stack transaction is needed.

Resize and movement never reorder item stacks or change server slots. Membership
uses stable storage indices, so editing another panel does not shift unchanged
panels. Added capacity goes to Main; a temporarily unavailable reservation returns
when capacity grows. Native sorting is limited to the selected detached panel;
these are not item-type filters. Armor, offhand, crafting and Baubles remain
in their native sections. A separate Baubles pane stays in place and is included in the fitter and NEI exclusions. If floating panels cannot fit, the complete attached
inventory is displayed without overwriting the saved preferences.
With detached player panels, Baubles grows horizontally within the crafting
section's height; it scrolls within that height if the screen cannot fit all columns.
Opening it keeps the player inventory anchored and expands to the right, subject
to the screen edge. Floating panels refit around the live crafting/equipment
panes, inventory tabs and sidebar controls rather than covering them. Fitting
does not overwrite their saved preferred positions.
In the player inventory, Shift-clicking a detached subpanel, including Mouse Tweaks' held-Shift sweep, targets Main's hotbar and assigned storage
slots, including when the hotbar is full. The server validates the current window,
capacity revision and ownership of every destination before moving any items.
The source and other subpanels are excluded. Shift-clicking Main storage targets
its hotbar first, then the opposite half of Main if items remain. Transfers
toward the bottom start with the lowest row, including a partial or hidden row.
Transfers toward the top start with the first row. Shift-clicking the hotbar
targets only Main's assigned storage.
A full destination leaves the source in place instead of spilling into satellites.
When a container or machine is open, all panels bypass these rules and use that
host's native Shift-click transfers, including filters, outputs and network actions.
NEI spawning prefers Main's storage and then its hotbar, including its normal
merge and infinite-stack paths. Full Main panels do not spill spawned items into
other panels or machine slots. NEI's own server permissions still authorize every
slot spawn; normal world pickup and machine output routing are unaffected.

For texture packs, choose **Style > Frame: Original** to use the active inventory
texture for edges, corners and fill. Slot artwork always uses the active atlas,
including its outer grid edges for packs that draw a joined outline rather than
a complete bevel around each slot. Single rows, narrow columns and partial rows
retain their bottom and right edges without blending transparent pixels twice.
HD textures and transparency are supported. Unified bevel/flat styles also remain
available and inherit basic colors from the active texture, with an optional
explicit theme. See [resource packs](glass-ui-integration.md).
Each panel also has **Style > Minimum bevel margin** (4–18 pixels). This controls
the minimum space reserved around its grid; the painted bevel width and crop
remain separate, and sufficient room for that frame and scrollbar is retained.

NEI search results exclude the panel rectangles. Bookmarks keep one native grid
with its recipe groups and input mapping: it uses a narrower or shorter free area
when covered. This is conservative rectangular fitting, not full bookmark wrapping.

**Player settings > Swappable hotbars** reserves nine existing storage slots per
extra row from Main. Subpanel slot identities and allocations are retained;
adding a row is refused if Main has fewer than nine available slots. Reservations
store explicit storage identities, so cells are not renumbered when a row is added
or removed. Existing saved hotbar rows retain their stored contents.
The rows are hidden from the native player/chest inventory by default;
**Hotbar panel: Shown** reveals a draggable editor using the existing container's
real slots. Items can be rearranged there normally. Normal pickup and shared
automatic transfers skip reserved cells. Releasing a row returns those cells and
their contents to ordinary storage.
BogoSorter also excludes these cells from its native sort buttons and hotkeys,
including MUI1 and MUI2 player slots. Panel sort scopes cannot include a reserved
row; Bogo's existing pins and access restrictions still apply.

Bind **Cycle reserved hotbars**, **Swap reserved hotbar 1**, and subsequent row
keys in Minecraft Controls under **Dynamic Inventory Hotbars**. The player settings
screen also lets you bind the cycle key and select a row to bind directly. Keys
start unbound to avoid pack conflicts. Cycling exchanges the main hotbar with
stored rows in sequence; a row key exchanges it with that particular stored row.
**Show/hide reserved hotbars** opens the inventory with the editor visible or
hidden. These gameplay keys operate while no other screen is open. With an updated
server, swaps appear immediately on the client. The server confirms the actual
contents; rapid cycles retain their order, and a refused swap restores the server's
contents. Older servers keep the existing response-based behavior. Swaps require
an empty cursor, no item in use and the player's own
container. Reservations persist in Forge's persisted player data. The initial
editor integration covers the player inventory and supported native container
screens; other UI frameworks retain their existing presentation.

The player settings menu contains Wide/Compact presets, column and visible-row
controls, last-row centering and AE2 row reservations. The old Tall preset,
machine Vertical/Scroll toggle, container Full box/Compact toggle, experimental
Native/MUI2 renderer switch and duplicate Panel layouts button have been removed.
Machines expand automatically and scroll when needed. The shared MUI integration
APIs and per-panel styling remain available. Panel settings are accessed by
right-clicking the detach widget. Retired configuration keys are removed on load.
Clicking outside the panel settings menu closes it like Cancel or Escape,
discarding unapplied edits. The modal consumes the click and release so the
inventory beneath it is not activated.

## Validation

The earlier October 26 base passed builds for isolated, RC-2 Backhand, RC-2 integration
and the October 19 nightly profiles, plus RC-2/nightly source fixtures. Installed
nightly checks covered named panels on the player inventory and single chest,
real cross-panel transfers, sort/config controls, bookmark fitting, Baubles-pane
relayout and native resource frames. The broader installed run passed 116 native
container checks, 16 transfer checks, 13 GT MUI2 API checks, 196 frame checks,
24 machine-mode checks, 230 attached-chest checks, 115 MUI2 presentation checks
and NEI recipe fill/crafting on all three supported crafting hosts. Tiered belts
and the UHV controller also passed safe-shrink, save/reload and death checks.

This records focused nightly coverage. Other modded hosts retain their existing
attached inventory; arbitrary resource packs and multiplayer combinations still
need their own qualification.

The subsequent hotbar/menu changes passed nightly compilation and Checkstyle,
11,832 direct/cycle identity checks with Backhand offhand coverage, bounded packet
fixtures, and geometry/registry regressions. Focused installed checks covered
full-hotbar subpanel-to-Main transfers in both the player inventory and a chest,
cycle and direct row bindings, native slot rearrangement, pickup exclusion,
full-capacity reservation, wrapped editor hit mapping in a small window, and
save/reload across a complete client restart. Raw left/right outside clicks
cancelled the settings draft on both hosts without changing items or containers.
The October 27 regressions additionally exercise Mouse Tweaks' actual controller
transfer path over nine subpanel stacks with a full hotbar, stable subpanel
membership when reserving rows from Main, saved allocation edits with reserved
cells, fixed Baubles anchoring, and live header movement/collision refitting.

The vanilla extension passed compilation/Checkstyle, 82 bounded packet cases,
thirteen transformed original-vanilla screen variants (including double chest
and chested horse), and nineteen actual nightly block/entity openings with named
panel allocation, dragging, persistence and slot identity checks. The nightly
openings exercised Et Futurum brewing/enchanting and Railcraft's chest cart using
the native chest GUI. Optional Et Futurum anvil, multiplayer and full machine
gameplay actions still need separate qualification.

MUI2 screens using the standard player inventory binding also expose the same panel
controls. The attached inventory remains the default. Detaching projects the existing
synced widgets into the shared layout without replacing slots, item handlers, slot
IDs or native machine transfer groups. Native MUI2 slot artwork is retained. Layouts
are keyed by screen owner/name and tile or held-item type; GregTech machine IDs
separate different machine types sharing the same framework wrapper. Closing or
rebuilding a screen restores its native widget geometry. Machine-only screens and
unrecognized manually constructed player slot groups are left untouched.

MUI2 places the attached split button outside the machine frame, avoiding native
control strips. Inventory-row siblings such as multiblock controller buttons lose
the added responsive padding when detached; their original geometry is restored
when reattached. Native machine slots and callbacks remain intact.
