package dev.gilbe.dynamicinventory.network;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.compat.ae2.PinnedItemTransfer;
import dev.gilbe.dynamicinventory.compat.mui2.Mui2InventoryTransfers;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.inventory.InventoryLayout;
import dev.gilbe.dynamicinventory.inventory.InventoryShape;
import io.netty.buffer.ByteBuf;

/** Player-inventory layouts choose destinations; an open machine/container always uses its native transfer path. */
public final class PanelTransferRequest implements IMessage {

    private static final int MATCHING_MACHINE = -2;
    private static final int REFILL_FILTER = -3;
    private static final Map<EntityPlayerMP, Deque<PanelTransferRequest>> PENDING = new WeakHashMap<>();
    private static SimpleNetworkWrapper channel;
    private int window, source = -1;
    private int preferred;
    private int special;
    private long revision;
    private int[] destinations = new int[0];

    public PanelTransferRequest() {}

    private PanelTransferRequest(int window, long revision, int source, int[] destinations, int preferred) {
        this.window = window;
        this.revision = revision;
        this.source = source;
        this.destinations = destinations.clone();
        this.preferred = preferred;
    }

    public static void initialize() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel("dinv-panel-move");
        channel.registerMessage(Handler.class, PanelTransferRequest.class, 0, Side.SERVER);
        FMLCommonHandler.instance()
            .bus()
            .register(new Events());
    }

    public static void send(Container container, long revision, int source, int[] destinations) {
        send(container, revision, source, destinations, destinations.length);
    }

    public static void send(Container container, long revision, int source, int[] destinations, int preferred) {
        channel.sendToServer(new PanelTransferRequest(container.windowId, revision, source, destinations, preferred));
    }

    public static void scrollToFilter(Container container, long revision, int source, int amount) {
        if (amount > 0) send(container, revision, source, new int[0], Math.min(64, amount));
    }

    public static void moveMatchingToMachine(Container container, long revision, int source) {
        PanelTransferRequest request = new PanelTransferRequest(container.windowId, revision, source, new int[0], 0);
        request.special = MATCHING_MACHINE;
        channel.sendToServer(request);
    }

    public static void refillFilter(Container container, long revision, int slot, int amount) {
        if (amount <= 0) return;
        var request = new PanelTransferRequest(container.windowId, revision, slot, new int[0], Math.min(64, amount));
        request.special = REFILL_FILTER;
        channel.sendToServer(request);
    }

    @Override
    public void fromBytes(ByteBuf bytes) {
        if (bytes.readableBytes() < 24) return;
        window = bytes.readInt();
        revision = bytes.readLong();
        int candidate = bytes.readInt(), count = bytes.readInt();
        preferred = bytes.readInt();
        if (count == MATCHING_MACHINE && preferred == 0 && !bytes.isReadable()) {
            special = MATCHING_MACHINE;
            source = candidate;
            return;
        }
        if ((count == 0 || count == REFILL_FILTER) && preferred > 0 && preferred <= 64 && !bytes.isReadable()) {
            special = count;
            source = candidate;
            return;
        }
        if (preferred < 0 || preferred > count) return;
        if (count < 1 || count > InventoryShape.MAX_STORAGE + 9 || bytes.readableBytes() != count * 4) return;
        destinations = new int[count];
        for (int i = 0; i < count; i++) destinations[i] = bytes.readInt();
        source = candidate;
    }

    @Override
    public void toBytes(ByteBuf bytes) {
        bytes.writeInt(window)
            .writeLong(revision)
            .writeInt(source)
            .writeInt(special == 0 ? destinations.length : special)
            .writeInt(preferred);
        for (int id : destinations) bytes.writeInt(id);
    }

    public static final class Handler implements IMessageHandler<PanelTransferRequest, IMessage> {

        @Override
        public IMessage onMessage(PanelTransferRequest request, MessageContext context) {
            if (request.source < 0) return null;
            synchronized (PENDING) {
                Deque<PanelTransferRequest> queue = PENDING
                    .computeIfAbsent(context.getServerHandler().playerEntity, ignored -> new ArrayDeque<>());
                if (queue.size() < 32) queue.addLast(request);
            }
            return null;
        }
    }

    private void apply(EntityPlayerMP player) {
        Container container = player.openContainer;
        if (player.isDead || player.getHealth() <= 0
            || container == null
            || container.windowId != window
            || InventoryLayout.of(player.inventory)
                .revision() != revision
            || !InventoryUi.isOpeningReady(player)
            || !container.canInteractWith(player)
            || player.inventory.getItemStack() != null
            || source < 0
            || source >= container.inventorySlots.size()) return;
        if (special == MATCHING_MACHINE) {
            if (PackCompatibility.supports("modularui2") && PackCompatibility.bogo())
                Mui2InventoryTransfers.moveMatchingToMachine(container, player, container.getSlot(source));
            return;
        }
        if (special == REFILL_FILTER) {
            Slot target = container.getSlot(source);
            var template = PlayerInventoryTransfers.refillTemplate(player, target);
            if (template == null) return;
            int moved = PlayerInventoryTransfers.refillFromInventory(container, player, target, preferred);
            if (moved < preferred && PackCompatibility.aePinnedPanel())
                moved += PinnedItemTransfer.refillFilter(player, container, target, template, preferred - moved);
            if (moved > 0) {
                player.inventory.markDirty();
                container.detectAndSendChanges();
            }
            return;
        }
        if (destinations.length == 0) {
            if (PlayerInventoryTransfers.moveToFilter(container, player, container.getSlot(source), preferred) > 0) {
                player.inventory.markDirty();
                container.detectAndSendChanges();
            }
            return;
        }
        if (container != player.inventoryContainer || !ordinary(container, player, source)) return;
        Set<Integer> unique = new HashSet<>();
        for (int id : destinations) if (id == source || !unique.add(id) || !ordinary(container, player, id)) return;
        PlayerInventoryTransfers.transferToFilter(container, player, source);
        if (container.getSlot(source)
            .getHasStack() && PlayerInventoryTransfers.transferToArmor(container, player, source) == null)
            PlayerInventoryTransfers.transferTo(container, player, source, destinations, preferred);
        player.inventory.markDirty();
        container.detectAndSendChanges();
    }

    private static boolean ordinary(Container container, EntityPlayerMP player, int id) {
        if (id < 0 || id >= container.inventorySlots.size()) return false;
        Slot slot = container.getSlot(id);
        return slot.inventory == player.inventory && InventoryLayout.of(player.inventory)
            .ordinaryIndex(slot.getSlotIndex()) >= 0;
    }

    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP player)) return;
            Deque<PanelTransferRequest> queue;
            synchronized (PENDING) {
                queue = PENDING.remove(player);
            }
            if (queue != null) for (PanelTransferRequest request : queue) request.apply(player);
        }
    }
}
