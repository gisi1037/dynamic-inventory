package dev.gilbe.dynamicinventory.qualification;

import java.lang.reflect.Field;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;
import dev.gilbe.dynamicinventory.container.ExpandedContainerAccess;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.inventory.ExpandedInventoryAccess;
import dev.gilbe.dynamicinventory.inventory.HotbarBanks;
import dev.gilbe.dynamicinventory.inventory.HotbarPrediction;
import dev.gilbe.dynamicinventory.inventory.InventoryShape;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;
import dev.gilbe.dynamicinventory.network.HotbarSwapReply;

/** Headless tests execute the production reservation/swap logic and canonical merge with fake connected state. */
public final class HotbarBankFixtures {

    private HotbarBankFixtures() {}

    public static final class Player extends EntityPlayerMP {

        private Player() {
            super(null, null, null, null);
        }

    }

    private static final class Inventory extends InventoryPlayer implements ExpandedInventoryAccess {

        private InventoryShape shape;

        private Inventory(Player player, boolean offhand) {
            super(player);
            shape = new InventoryShape(216, offhand, 0);
            mainInventory = new ItemStack[shape.rawMainSlots()];
        }

        @Override
        public InventoryShape dynamicinventory$getShape() {
            return shape;
        }

        @Override
        public void dynamicinventory$setShape(InventoryShape value) {
            shape = value;
        }

        @Override
        public boolean dynamicinventory$hasCapacityOverride() {
            return false;
        }

        @Override
        public void dynamicinventory$setCapacityOverride(boolean value) {}

        @Override
        public NBTTagCompound dynamicinventory$getRecovery() {
            return null;
        }

        @Override
        public void dynamicinventory$setRecovery(NBTTagCompound value) {}
    }

    private static final class Host extends Container implements ExpandedContainerAccess {

        @Override
        public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
            return true;
        }

        @Override
        public void detectAndSendChanges() {}

        @Override
        public void dynamicinventory$removeListener(net.minecraft.inventory.ICrafting listener) {}

        @Override
        public ContainerInventoryRegion dynamicinventory$region() {
            return null;
        }

        @Override
        public void dynamicinventory$region(ContainerInventoryRegion value) {}

        @Override
        public Slot dynamicinventory$append(Slot slot) {
            return addSlotToContainer(slot);
        }
    }

    public static void main(String[] args) throws Exception {
        Field home = cpw.mods.fml.relauncher.FMLInjectionData.class.getDeclaredField("minecraftHome");
        home.setAccessible(true);
        home.set(null, new java.io.File(".setup"));
        Field access = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        access.setAccessible(true);
        sun.misc.Unsafe allocator = (sun.misc.Unsafe) access.get(null);
        Item item = new Item();
        Item subtypes = new Item() {

            {
                setHasSubtypes(true);
            }
        };
        // The headless process has no LaunchClassLoader/active FML mod. Supply vanilla's
        // namespaced registry so the real item packet codec can round-trip fixture NBT.
        Field registry = Item.class.getDeclaredField("itemRegistry");
        allocator.putObject(
            allocator.staticFieldBase(registry),
            allocator.staticFieldOffset(registry),
            new net.minecraft.util.RegistryNamespaced());
        Item.itemRegistry.addObject(32000, "dynamicinventory:hotbar_fixture", item);
        Item.itemRegistry.addObject(32001, "dynamicinventory:slot_filter_fixture", subtypes);
        slotLocks((Player) allocator.allocateInstance(Player.class), item, subtypes);
        int checks = 0;
        for (boolean offhand : new boolean[] { false, true })
            for (int count = 1; count <= HotbarBanks.MAX_BANKS; count++) {
                Player player = (Player) allocator.allocateInstance(Player.class);
                net.minecraft.entity.DataWatcher watcher = new net.minecraft.entity.DataWatcher(player);
                watcher.addObject(6, Float.valueOf(20));
                Field watched = net.minecraft.entity.Entity.class.getDeclaredField("dataWatcher");
                watched.setAccessible(true);
                watched.set(player, watcher);
                Inventory inventory = new Inventory(player, offhand);
                player.inventory = inventory;
                Host container = new Host();
                player.inventoryContainer = player.openContainer = container;
                for (int logical = 0; logical < inventory.shape.mainSlots(); logical++) {
                    ItemStack stack = new ItemStack(item, logical % 64 + 1);
                    NBTTagCompound tag = new NBTTagCompound();
                    tag.setInteger("identity", logical);
                    stack.setTagCompound(tag);
                    inventory.mainInventory[inventory.shape.rawIndex(logical)] = stack;
                    container.dynamicinventory$append(new Slot(inventory, inventory.shape.rawIndex(logical), 0, 0));
                }
                ItemStack[] before = inventory.mainInventory.clone();
                if (offhand) before[36] = inventory.mainInventory[36] = new ItemStack(item, 37);
                HotbarBanks.configure(player, count);
                check(
                    HotbarBanks.count(player) == count && HotbarBanks.reserved(inventory) == count * 9,
                    "reservation count");
                for (int row = 0; row < count; row++) {
                    HotbarBanks.swap(player, row);
                    for (int i = 0; i < 9; i++) check(
                        inventory.mainInventory[i] == before[inventory.shape.rawIndex(9 + row * 9 + i)],
                        "direct row identity");
                    HotbarBanks.swap(player, row);
                    check(
                        java.util.Arrays.equals(before, inventory.mainInventory),
                        "direct swap is lossless and reversible");
                    checks += 10;
                }
                HotbarBanks.configure(player, count);
                for (int step = 0; step < count + 1; step++) {
                    HotbarBanks.swap(player, -1);
                    int bank = step == count ? 0 : 9 + step * 9;
                    for (int i = 0; i < 9; i++) check(
                        inventory.mainInventory[i] == before[inventory.shape.rawIndex(bank + i)],
                        "cycle visits every row then original hotbar");
                    checks += 9;
                }
                if (offhand) check(inventory.mainInventory[36] == before[36], "offhand unaffected");
                ItemStack cursor = new ItemStack(item);
                inventory.setItemStack(cursor);
                ItemStack[] locked = inventory.mainInventory.clone();
                try {
                    HotbarBanks.swap(player, 0);
                    throw new AssertionError("occupied cursor accepted");
                } catch (IllegalStateException expected) {
                    check(java.util.Arrays.equals(locked, inventory.mainInventory), "refusal preserves stacks");
                }
                inventory.setItemStack(null);
                // Normal merges must never fill a reserved hotbar cell, even when it is empty.
                inventory.mainInventory[inventory.shape.rawIndex(9)] = null;
                ItemStack source = new ItemStack(item, 5);
                check(
                    !PlayerInventoryTransfers.merge(container, source, new int[] { 9 }) && source.stackSize == 5,
                    "automatic transfer skips reserved rows");
                HotbarBanks.configure(player, 0);
                check(
                    PlayerInventoryTransfers.merge(container, source, new int[] { 9 }) && source.stackSize == 0,
                    "released row returns to storage");
                // Explicit panel destinations must continue into Main when the hotbar is full.
                for (int i = 0; i < 9; i++) inventory.mainInventory[i] = new ItemStack(item, 64);
                inventory.mainInventory[inventory.shape.rawIndex(9)] = null;
                inventory.mainInventory[inventory.shape.rawIndex(10)] = new ItemStack(item, 61);
                inventory.mainInventory[inventory.shape.rawIndex(11)] = new ItemStack(item, 8);
                int[] targets = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 9 };
                check(
                    PlayerInventoryTransfers.transferTo(container, player, 11, targets) != null,
                    "full hotbar panel transfer");
                check(inventory.mainInventory[inventory.shape.rawIndex(11)] == null, "last subpanel stack removed");
                check(
                    inventory.mainInventory[inventory.shape.rawIndex(10)].stackSize == 64,
                    "merge before empty Main slot");
                check(
                    inventory.mainInventory[inventory.shape.rawIndex(9)].stackSize == 5,
                    "remainder reaches Main storage");
                inventory.mainInventory[inventory.shape.rawIndex(11)] = new ItemStack(item, 8);
                inventory.mainInventory[inventory.shape.rawIndex(9)].stackSize = 64;
                check(PlayerInventoryTransfers.transferTo(container, player, 11, targets) == null, "full Main refusal");
                check(inventory.mainInventory[inventory.shape.rawIndex(11)].stackSize == 8, "full Main retains source");
                HotbarBanks.configure(player, count);
                NBTTagCompound persisted = (NBTTagCompound) player.getEntityData()
                    .getCompoundTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG)
                    .copy();
                player.getEntityData()
                    .removeTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG);
                check(HotbarBanks.count(player) == 0, "new player defaults to no reservation");
                player.getEntityData()
                    .setTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG, persisted);
                check(HotbarBanks.count(player) == count, "Forge persisted player data retains reservation");
                inventory.shape = new InventoryShape(27, offhand, 1);
                check(HotbarBanks.count(player) == Math.min(count, 3), "capacity reduction clamps reservation");
                try {
                    HotbarBanks.configure(player, 4);
                    throw new AssertionError("oversized reservation accepted");
                } catch (IllegalArgumentException expected) {}
                inventory.shape = new InventoryShape(216, offhand, 2);
                if (count == 2) {
                    partialRowShrink(player, inventory);
                    prediction(player, inventory, item);
                }
                HotbarBanks.configure(player, 0);
                dev.gilbe.dynamicinventory.client.PlayerPanelSet panels = dev.gilbe.dynamicinventory.client.PlayerPanelSet.DEFAULT
                    .add();
                String side = panels.entries.get(1).id;
                panels = panels.replace(
                    panels.get(side)
                        .withSlots(java.util.Arrays.asList(0, 2, 27, 100, 215)));
                java.util.List<Integer> main = panels.members("main", 216);
                int[] selected = new int[9];
                for (int i = 0; i < 9; i++) selected[i] = main.get(main.size() - 1 - i);
                ItemStack[] unchanged = inventory.mainInventory.clone();
                HotbarBanks.configure(player, selected);
                check(java.util.Arrays.equals(unchanged, inventory.mainInventory), "reservation never relocates items");
                check(
                    panels.members(side, 216, HotbarBanks.excluded(inventory))
                        .equals(panels.members(side, 216)),
                    "subpanel identities survive Main reservation, including tail slots");
                check(
                    panels.members("main", 216, HotbarBanks.excluded(inventory))
                        .size() == 202,
                    "only Main loses nine cells");
                dev.gilbe.dynamicinventory.client.PlayerPanelSet resized = panels
                    .allocate(new int[] { 202, 5 }, 216, HotbarBanks.excluded(inventory));
                check(
                    resized.get(side).slots.equals(panels.get(side).slots),
                    "saving allocations retains side slots beyond available-count boundary");
                HotbarBanks.swap(player, 0);
                for (int i = 0; i < 9; i++) check(
                    inventory.mainInventory[i] == unchanged[inventory.shape.rawIndex(9 + selected[i])],
                    "explicit noncontiguous bank swap");
                HotbarBanks.swap(player, 0);
                check(
                    java.util.Arrays.equals(unchanged, inventory.mainInventory),
                    "explicit bank roundtrip preserves all items");
                try {
                    HotbarBanks.configure(player, new int[] { 0, 0, 1, 2, 3, 4, 5, 6, 7 });
                    throw new AssertionError("duplicate bank identities accepted");
                } catch (IllegalArgumentException expected) {}
            }
        System.out.println(
            "PASS " + checks
                + " direct/cycle identity checks plus prediction/reconciliation, reservation, full-range offhand safety, cursor refusal and merge exclusion");
    }

    private static void partialRowShrink(Player player, Inventory inventory) {
        InventoryShape original = inventory.shape;
        int[] saved = java.util.stream.IntStream.range(0, 18)
            .map(i -> 71 - i)
            .toArray();
        inventory.shape = original.resized(72);
        HotbarBanks.configure(player, saved);
        inventory.shape = inventory.shape.resized(71);
        int[] usable = java.util.Arrays.copyOfRange(saved, 9, 18);
        check(
            java.util.Arrays.equals(usable, HotbarBanks.slots(player)),
            "An incomplete row cannot borrow other rows' cells");
        inventory.shape = inventory.shape.resized(72);
        check(java.util.Arrays.equals(saved, HotbarBanks.slots(player)), "Growing restores both saved rows in order");
        inventory.shape = inventory.shape.resized(71);
        HotbarBanks.configure(player, new int[0]);
        inventory.shape = original;
        check(
            java.util.Arrays.equals(java.util.Arrays.copyOf(saved, 9), HotbarBanks.slots(player)),
            "Removing an available row preserves the dormant row");
    }

    private static void prediction(Player player, Inventory inventory, Item item) throws Exception {
        long revision = inventory.shape.revision();
        Field access = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        access.setAccessible(true);
        sun.misc.Unsafe allocator = (sun.misc.Unsafe) access.get(null);
        net.minecraft.network.NetHandlerPlayServer connection = (net.minecraft.network.NetHandlerPlayServer) allocator
            .allocateInstance(net.minecraft.network.NetHandlerPlayServer.class);
        connection.playerEntity = player;
        java.lang.reflect.Constructor<cpw.mods.fml.common.network.simpleimpl.MessageContext> create = cpw.mods.fml.common.network.simpleimpl.MessageContext.class
            .getDeclaredConstructor(net.minecraft.network.INetHandler.class, cpw.mods.fml.relauncher.Side.class);
        create.setAccessible(true);
        cpw.mods.fml.common.network.simpleimpl.MessageContext context = create
            .newInstance(connection, cpw.mods.fml.relauncher.Side.SERVER);
        for (int row = 0; row < 2; row++) {
            dev.gilbe.dynamicinventory.network.HotbarRequest request = new dev.gilbe.dynamicinventory.network.HotbarRequest();
            request.fromBytes(
                io.netty.buffer.Unpooled.buffer()
                    .writeInt(1)
                    .writeInt(row)
                    .writeLong(revision)
                    .writeLong(row + 1));
            new dev.gilbe.dynamicinventory.network.HotbarRequest.ServerHandler().onMessage(request, context);
        }
        Field pendingField = dev.gilbe.dynamicinventory.network.HotbarRequest.class.getDeclaredField("PENDING");
        pendingField.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<Player, java.util.Deque<dev.gilbe.dynamicinventory.network.HotbarRequest>> queued = (java.util.Map<Player, java.util.Deque<dev.gilbe.dynamicinventory.network.HotbarRequest>>) pendingField
            .get(null);
        java.util.Deque<dev.gilbe.dynamicinventory.network.HotbarRequest> requests = queued.remove(player);
        check(requests.size() == 2, "Server retains both swaps received in one tick");
        for (int row = 0; row < 2; row++) {
            io.netty.buffer.ByteBuf payload = io.netty.buffer.Unpooled.buffer();
            requests.removeFirst()
                .toBytes(payload);
            payload.readInt();
            check(payload.readInt() == row, "Server request queue preserves input order");
        }
        int[] slots = { 27, 0, 28, 100, 215, 5, 7, 12, 14, 200, 1, 29, 101, 214, 6, 8, 13, 15 };
        HotbarBanks.configure(player, slots);
        // Simulate Forge dispatch of a swap followed immediately by a vanilla action on the current slot.
        dev.gilbe.dynamicinventory.network.HotbarRequest ordered = new dev.gilbe.dynamicinventory.network.HotbarRequest();
        ordered.fromBytes(
            io.netty.buffer.Unpooled.buffer()
                .writeInt(1)
                .writeInt(0)
                .writeLong(revision));
        net.minecraft.network.Packet packet = new cpw.mods.fml.common.network.internal.FMLProxyPacket(
            io.netty.buffer.Unpooled.buffer(),
            dev.gilbe.dynamicinventory.network.HotbarRequest.CHANNEL);
        com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> dispatch = ignored -> {
            new dev.gilbe.dynamicinventory.network.HotbarRequest.ServerHandler().onMessage(ordered, context);
            return null;
        };
        dev.gilbe.dynamicinventory.mixins.minecraft.HotbarPacketOrderMixin hook = new dev.gilbe.dynamicinventory.mixins.minecraft.HotbarPacketOrderMixin() {};
        java.lang.reflect.Method deliver = hook.getClass()
            .getSuperclass()
            .getDeclaredMethod(
                "dynamicinventory$applyHotbarBeforeNextPacket",
                net.minecraft.network.Packet.class,
                net.minecraft.network.INetHandler.class,
                com.llamalad7.mixinextras.injector.wrapoperation.Operation.class);
        deliver.setAccessible(true);
        ItemStack nextHeld = inventory.mainInventory[inventory.shape.rawIndex(9 + slots[0])];
        deliver.invoke(hook, packet, connection, dispatch);
        check(
            inventory.getCurrentItem() == nextHeld && nextHeld != null,
            "Next held-item action sees the committed swap");
        HotbarBanks.swap(player, 0);
        HotbarBanks.next(player, 0);
        HotbarPrediction prediction = new HotbarPrediction();
        check(prediction.predict(player, 0) == null, "Older peers require no speculative inventory change");
        prediction.enable(player, inventory.shape.revision(), 0);
        ItemStack offhand = inventory.shape.hasOffhand() ? inventory.mainInventory[36] : null;
        ItemStack[] before = inventory.mainInventory.clone();
        HotbarPrediction.Swap first = prediction.predict(player, -1);
        check(first != null && first.row == 0, "Cycle selects first bank locally");
        for (int i = 0; i < 9; i++) check(
            inventory.mainInventory[i] == before[inventory.shape.rawIndex(9 + slots[i])],
            "Hotbar changes immediately, before a reply");
        HotbarSwapReply firstReply = HotbarSwapReply.capture(player, first.sequence);
        io.netty.buffer.ByteBuf wire = io.netty.buffer.Unpooled.buffer();
        firstReply.toBytes(wire);
        HotbarSwapReply decoded = new HotbarSwapReply();
        decoded.fromBytes(wire);
        check(decoded.sequence == first.sequence, "Acknowledgement wire retains request identity");
        same(decoded.stacks, firstReply.stacks, "Acknowledgement wire retains counts and item NBT");
        HotbarPrediction.Swap second = prediction.predict(player, -1);
        check(second.row == 1, "A second cycle advances immediately while first is pending");
        ItemStack[] twoSwaps = copy(inventory.mainInventory);
        firstReply.stacks[0] = new ItemStack(item, 57);
        twoSwaps[inventory.shape.rawIndex(9 + slots[9])] = new ItemStack(item, 57);
        prediction.reconcile(player, first.sequence, firstReply.revision, firstReply.next, slots, firstReply.stacks);
        same(inventory.mainInventory, twoSwaps, "Delayed first acknowledgement replays later input");
        check(prediction.pending(player), "Later input remains pending");
        HotbarSwapReply secondReply = HotbarSwapReply.capture(player, second.sequence);
        prediction
            .reconcile(player, second.sequence, secondReply.revision, secondReply.next, slots, secondReply.stacks);
        check(!prediction.pending(player), "Final acknowledgement drains prediction");
        ItemStack[] authoritative = copy(inventory.mainInventory);
        prediction.reconcile(player, first.sequence, firstReply.revision, firstReply.next, slots, firstReply.stacks);
        same(inventory.mainInventory, authoritative, "Stale acknowledgement cannot roll inventory back");
        HotbarSwapReply refusal = HotbarSwapReply.capture(player, 1);
        HotbarPrediction.Swap rejected = prediction.predict(player, 0);
        prediction.reconcile(player, rejected.sequence, refusal.revision, refusal.next, slots, refusal.stacks);
        same(inventory.mainInventory, authoritative, "Rejected request restores authoritative contents");
        HotbarPrediction.Swap last = null;
        for (int i = 0; i < HotbarPrediction.MAX_PENDING; i++) last = prediction.predict(player, -1);
        check(
            last != null && prediction.predict(player, -1) == null,
            "Rapid input is bounded without overwriting requests");
        HotbarSwapReply batch = HotbarSwapReply.capture(player, last.sequence);
        prediction.reconcile(player, last.sequence, batch.revision, batch.next, slots, batch.stacks);
        check(!prediction.pending(player), "One ordered server batch acknowledges all rapid swaps");
        if (inventory.shape.hasOffhand())
            check(inventory.mainInventory[36] == offhand, "Prediction never exchanges offhand");
        inventory.setItemStack(new ItemStack(item));
        ItemStack[] locked = copy(inventory.mainInventory);
        try {
            prediction.predict(player, 0);
            throw new AssertionError("Prediction accepted an occupied cursor");
        } catch (IllegalStateException expected) {
            same(inventory.mainInventory, locked, "Prediction respects native cursor restriction");
        }
        inventory.setItemStack(null);
        prediction.predict(player, 0);
        prediction.refresh(null);
        check(
            !prediction.pending(player) && !prediction.supported(player),
            "Disconnect clears pending input and capability");
        prediction.enable(player, inventory.shape.revision(), 0);
        prediction.predict(player, 0);
        inventory.shape = inventory.shape.resized(207);
        check(!prediction.pending(player), "Capacity revision invalidates pending permutation");
        inventory.shape = new InventoryShape(216, inventory.shape.hasOffhand(), revision);
        prediction.enable(player, revision, 0);
        InventorySlotLocks.receive(player, new int[] { 0 });
        int bankLock = 9 + slots[0];
        HotbarPrediction.Swap lockFirst = prediction.predict(player, 0, true);
        HotbarSwapReply lockFirstState = HotbarSwapReply.capture(player, lockFirst.sequence);
        check(InventorySlotLocks.contains(player, bankLock), "Predicted swap immediately moves the full lock");
        HotbarPrediction.Swap lockSecond = prediction.predict(player, 0, true);
        io.netty.buffer.ByteBuf lockWire = io.netty.buffer.Unpooled.buffer();
        lockFirstState.toBytes(lockWire);
        HotbarSwapReply decodedLockState = new HotbarSwapReply();
        decodedLockState.fromBytes(lockWire);
        check(
            java.util.Arrays.equals(decodedLockState.locks, new int[] { bankLock }),
            "Reply carries the full-lock snapshot");
        prediction.reconcile(
            player,
            decodedLockState.sequence,
            revision,
            decodedLockState.next,
            slots,
            decodedLockState.stacks,
            decodedLockState.locks);
        check(
            InventorySlotLocks.contains(player, 0) && !InventorySlotLocks.contains(player, bankLock),
            "Delayed authority and replay move the lock back with the second exchange");
        prediction.reconcile(
            player,
            lockSecond.sequence,
            revision,
            decodedLockState.next,
            slots,
            decodedLockState.stacks,
            decodedLockState.locks);
        check(
            !prediction.pending(player) && !InventorySlotLocks.contains(player, 0)
                && InventorySlotLocks.contains(player, bankLock),
            "Rejected prediction restores the authoritative lock");
        InventorySlotLocks.receive(player, new int[0]);
        HotbarBanks.configure(player, 0);
    }

    private static ItemStack[] copy(ItemStack[] stacks) {
        ItemStack[] copy = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) copy[i] = ItemStack.copyItemStack(stacks[i]);
        return copy;
    }

    private static void slotLocks(Player player, Item item, Item subtypes) {
        Inventory inventory = new Inventory(player, true);
        player.inventory = inventory;
        int bank = inventory.shape.rawIndex(9);
        HotbarBanks.receive(player, new int[] { 0, 1, 2, 3, 4, 5, 6, 7, 8 });
        ItemStack active = new ItemStack(item), stored = new ItemStack(subtypes, 1, 3);
        inventory.mainInventory[0] = active;
        inventory.mainInventory[bank] = stored;
        InventorySlotLocks.toggle(player, 0);
        HotbarBanks.exchange(player, 0);
        check(inventory.mainInventory[0] == active, "Normal swaps respect full slot locks");
        HotbarBanks.exchange(player, 0, true);
        check(
            inventory.mainInventory[0] == stored && !InventorySlotLocks.contains(player, 0)
                && InventorySlotLocks.contains(player, 9),
            "Opt-in swaps move the full lock with its stack");
        InventorySlotLocks.toggleType(player, 0, stored);
        check(
            !InventorySlotLocks.contains(player, 0) && InventorySlotLocks.accepts(inventory, 0, stored),
            "Type locks allow normal matching insertion and extraction");
        check(
            !InventorySlotLocks.accepts(inventory, 0, new ItemStack(subtypes, 1, 4)),
            "Subtype filters reject different metadata");
        inventory.mainInventory[0] = null;
        check(
            InventorySlotLocks.template(player, 0)
                .getItem() == subtypes,
            "An empty slot retains its filter");
        HotbarBanks.exchange(player, 0, true);
        check(inventory.mainInventory[0] == null, "Ignoring full locks still protects a slot's type restriction");
        InventorySlotLocks.receive(player, new int[0], InventorySlotLocks.typeSnapshot(player));
        check(!InventorySlotLocks.accepts(inventory, 0, active), "Client snapshot preserves the type filter");
        InventorySlotLocks.toggleType(player, 0, null);
        check(InventorySlotLocks.accepts(inventory, 0, active), "Filter can be cleared while empty");

        inventory.mainInventory[bank] = stored;
        InventorySlotLocks.toggle(player, 9);
        InventorySlotLocks.toggleType(player, 0, stored);
        HotbarBanks.exchange(player, 0, true);
        InventorySlotLocks
            .receive(player, InventorySlotLocks.snapshot(player), InventorySlotLocks.typeSnapshot(player));
        check(
            InventorySlotLocks.contains(player, 0) && InventorySlotLocks.template(player, 0) != null,
            "A matching destination keeps its filter when it also receives a full lock");
        HotbarBanks.exchange(player, 0, true);
        check(
            InventorySlotLocks.contains(player, 9) && InventorySlotLocks.template(player, 0) != null,
            "The full lock returns with its item and releases the still-filtered destination");
        InventorySlotLocks.receive(player, new int[0], new int[0]);

        inventory.mainInventory[0] = null;
        inventory.mainInventory[bank] = stored;
        InventorySlotLocks.toggleType(player, 0, stored);
        HotbarBanks.exchange(player, 0, false);
        check(
            inventory.mainInventory[0] == null && inventory.mainInventory[bank] == stored,
            "Respect leaves a compatible empty filter in the active hotbar untouched");
        HotbarBanks.exchange(player, 0, true);
        check(
            inventory.mainInventory[0] == stored && inventory.mainInventory[bank] == null,
            "Ignore allows the same matching stack into the filtered slot");
        InventorySlotLocks.toggleType(player, 0, null);
        InventorySlotLocks.toggleType(player, 9, stored);
        HotbarBanks.exchange(player, 0, false);
        check(
            inventory.mainInventory[0] == stored && inventory.mainInventory[bank] == null,
            "Respect also protects an empty filter in the stored hotbar");
        InventorySlotLocks.toggleType(player, 9, null);
        HotbarBanks.exchange(player, 0, true);

        Host container = new Host();
        for (int logical : new int[] { 0, 1, 9 })
            container.dynamicinventory$append(new Slot(inventory, inventory.shape.rawIndex(logical), 0, 0));
        int filtered = inventory.shape.rawIndex(40);
        container.dynamicinventory$append(new Slot(inventory, filtered, 0, 0) {

            @Override
            public boolean func_111238_b() {
                return false; // Filter targets remain available when their panel is scrolled away.
            }
        });
        ItemStack example = stored.copy();
        example.setStackDisplayName("Saved appearance");
        InventorySlotLocks.toggleType(player, 40, example);
        InventorySlotLocks.receive(
            player,
            new int[0],
            InventorySlotLocks.typeSnapshot(player),
            InventorySlotLocks.displaySnapshot(player));
        check(
            "Saved appearance".equals(
                InventorySlotLocks.displayTemplate(player, 40)
                    .getDisplayName())
                && InventorySlotLocks.accepts(inventory, filtered, stored),
            "Ghost samples retain NBT across lock snapshots without requiring it on matching items");
        inventory.mainInventory[1] = new ItemStack(subtypes, 7, 3);
        ItemStack moved = PlayerInventoryTransfers.transferToFilter(container, player, 1);
        check(
            moved != null && moved.stackSize == 7
                && inventory.mainInventory[filtered].stackSize == 7
                && inventory.mainInventory[1] == null,
            "A player quick move reaches an empty matching filter in a distant panel");
        inventory.mainInventory[filtered] = null;
        ItemStack incoming = new ItemStack(subtypes, 4, 3);
        check(
            PlayerInventoryTransfers.mergeToPlayer(container, incoming, new int[] { 0 })
                && inventory.mainInventory[0] == null
                && inventory.mainInventory[filtered].stackSize == 4,
            "A matching filter is filled before the usual native shift-click range");
        check(
            PlayerInventoryTransfers.mergeToPlayer(container, new ItemStack(subtypes, 3, 3), new int[] { 0 })
                && inventory.mainInventory[0].stackSize == 3
                && inventory.mainInventory[filtered].stackSize == 4,
            "An occupied filter does not override the usual destination");
        inventory.mainInventory[filtered] = null;
        inventory.mainInventory[0] = null;
        check(
            PlayerInventoryTransfers.mergeToPlayer(container, new ItemStack(subtypes, 5, 4), new int[] { 0 })
                && inventory.mainInventory[0].stackSize == 5
                && inventory.mainInventory[filtered] == null,
            "A different subtype follows normal routing");
        inventory.mainInventory[1] = new ItemStack(subtypes, 7, 3);
        check(
            PlayerInventoryTransfers.moveToFilter(container, player, container.getSlot(1), 2) == 2
                && inventory.mainInventory[1].stackSize == 5
                && inventory.mainInventory[filtered].stackSize == 2,
            "A limited transfer refills a filter in an offscreen panel without moving the rest");

        int refillRaw = inventory.shape.rawIndex(41);
        Slot refill = new Slot(inventory, refillRaw, 0, 0);
        container.dynamicinventory$append(refill);
        InventorySlotLocks.toggleType(player, 41, example);
        InventorySlotLocks.toggle(player, 1);
        check(
            PlayerInventoryTransfers.refillTemplate(player, refill) != null,
            "An empty visible filter can be refilled");
        check(
            PlayerInventoryTransfers.refillFromInventory(container, player, refill, 3) == 2
                && inventory.mainInventory[refillRaw].stackSize == 2
                && inventory.mainInventory[filtered] == null
                && inventory.mainInventory[1].stackSize == 5
                && inventory.mainInventory[0].stackSize == 5,
            "Refill finds offscreen matches, preserves locked items and skips other subtypes");
    }

    private static void same(ItemStack[] actual, ItemStack[] expected, String message) {
        for (int i = 0; i < actual.length; i++)
            check(ItemStack.areItemStacksEqual(actual[i], expected[i]), message + " raw=" + i);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
