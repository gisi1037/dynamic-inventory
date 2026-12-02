package dev.gilbe.dynamicinventory.network;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.INetHandler;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraftforge.fluids.FluidStack;

import com.github.bsideup.jabel.Desugar;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import dev.gilbe.dynamicinventory.DynamicInventory;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.compat.ModularFluidTransfer;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.compat.ae2.AeFluidTransfer;
import dev.gilbe.dynamicinventory.inventory.InventoryLayout;
import dev.gilbe.dynamicinventory.inventory.InventorySlotLocks;
import dev.gilbe.dynamicinventory.inventory.PlayerFluidSlots;
import io.netty.buffer.ByteBuf;

/** Changes are applied in the same ordered play-packet path as ordinary cursor clicks. */
public final class FluidSlotSync implements IMessage {

    public static final String REQUEST = "dinv-fluid-action";
    private static final int PULL = 2, PUSH = 3, MAX_SOURCE_BYTES = 4096;
    private static final int SLOTS_PER_PAGE = 4;
    private static final int MAX_PAGES = (PlayerFluidSlots.MAX_COUNT + SLOTS_PER_PAGE - 1) / SLOTS_PER_PAGE;
    private static final int REQUEST_BYTES = Integer.BYTES + Long.BYTES + Short.BYTES + 2;
    private static final Map<EntityPlayerMP, Integer> CAPACITIES = new WeakHashMap<>();
    private static SimpleNetworkWrapper channel;
    private NBTTagCompound contents;
    private int page;
    private boolean last;

    public FluidSlotSync() {}

    /** Empty keys select the terminal. Tanks use the framework's registered widget identity. */
    @Desugar
    public record Source(String panel, String widget, FluidStack fluid) {}

    public static void initialize() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel("dinv-fluids");
        channel.registerMessage(Handler.class, FluidSlotSync.class, 0, Side.CLIENT);
        FMLCommonHandler.instance()
            .bus()
            .register(new Events());
    }

    public static byte[] request(int window, long revision, int source, int cell, boolean store) {
        return header(REQUEST_BYTES, window, revision, source, cell, store ? 1 : 0).array();
    }

    public static byte[] requestPush(int window, long revision, int cell) {
        return header(REQUEST_BYTES, window, revision, -1, cell, PUSH).array();
    }

    public static byte[] requestPull(int window, long revision, int cell, Source source) {
        FluidStack fluid = source.fluid.copy();
        fluid.amount = 1;
        NBTTagCompound identity = fluid.writeToNBT(new NBTTagCompound());
        identity.setString("panel", source.panel);
        identity.setString("widget", source.widget);
        try {
            byte[] encoded = CompressedStreamTools.compress(identity);
            if (encoded.length <= MAX_SOURCE_BYTES && valid(source.panel, source.widget))
                return header(REQUEST_BYTES + encoded.length, window, revision, -1, cell, PULL).put(encoded)
                    .array();
        } catch (IOException | RuntimeException ignored) {
            // No usable identity to send.
        }
        return null;
    }

    private static ByteBuffer header(int bytes, int window, long revision, int source, int cell, int operation) {
        return ByteBuffer.allocate(bytes)
            .putInt(window)
            .putLong(revision)
            .putShort((short) source)
            .put((byte) cell)
            .put((byte) operation);
    }

    private static boolean valid(String panel, String widget) {
        return panel.length() <= 256 && widget.length() <= 256 && (panel.isEmpty() || !widget.isEmpty());
    }

    private static Source decodeSource(ByteBuffer data) {
        if (!data.hasRemaining()) return null;
        byte[] payload = new byte[data.remaining()];
        data.get(payload);
        try {
            NBTTagCompound tag = CompressedStreamTools.func_152457_a(payload, new NBTSizeTracker(400_000));
            if (!tag.hasKey("panel", 8) || !tag.hasKey("widget", 8)) return null;
            String panel = tag.getString("panel"), widget = tag.getString("widget");
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag);
            return fluid != null && fluid.amount == 1 && valid(panel, widget) ? new Source(panel, widget, fluid) : null;
        } catch (IOException | RuntimeException invalid) {
            return null;
        }
    }

    public static void apply(EntityPlayerMP player, byte[] payload) {
        if (!PlayerFluidSlots.enabled() || payload == null
            || payload.length < REQUEST_BYTES
            || payload.length > REQUEST_BYTES + MAX_SOURCE_BYTES) return;
        ByteBuffer data = ByteBuffer.wrap(payload);
        int window = data.getInt();
        long revision = data.getLong();
        int source = data.getShort();
        int cell = data.get();
        int operation = data.get();
        Container container = player.openContainer;
        if (player.isDead || player.getHealth() <= 0
            || container == null
            || container.windowId != window
            || !container.canInteractWith(player)
            || !InventoryUi.isOpeningReady(player)
            || revision != InventoryLayout.of(player.inventory)
                .revision()
            || cell < -1
            || cell >= PlayerFluidSlots.MAX_COUNT) return;
        if (container != player.inventoryContainer && InventoryUi.getBinding(container) == null
            && !hasPlayerSlots(player, container)) return;
        if (operation == PULL) {
            Source request = source == -1 && player.inventory.getItemStack() == null ? decodeSource(data) : null;
            if (request != null) {
                if (pull(player, cell, request)) container.detectAndSendChanges();
                send(player);
            }
            return;
        }
        if (operation == PUSH) {
            if (!data.hasRemaining() && source == -1 && cell >= 0 && player.inventory.getItemStack() == null) {
                if (push(player, cell)) container.detectAndSendChanges();
                send(player);
            }
            return;
        }
        if (data.hasRemaining() || source < -1
            || source >= container.inventorySlots.size()
            || source == -1 && cell < 0
            || source >= 0 && (cell != -1 || operation != 1)
            || operation < 0
            || operation > 1) return;
        Slot slot = source == -1 ? null : container.getSlot(source);
        if (source >= 0 && slot == null) return;
        if (PlayerFluidSlots.transfer(player, slot, cell, operation == 1)) {
            container.detectAndSendChanges();
            if (slot == null)
                player.playerNetServerHandler.sendPacket(new S2FPacketSetSlot(-1, -1, player.inventory.getItemStack()));
        }
        send(player);
    }

    private static boolean pull(EntityPlayerMP player, int cell, Source source) {
        return source.widget.isEmpty() ? PackCompatibility.aePinnedPanel() && AeFluidTransfer.pull(player, cell, source)
            : ModularFluidTransfer.pull(player, cell, source);
    }

    private static boolean push(EntityPlayerMP player, int cell) {
        return PackCompatibility.aePinnedPanel() && AeFluidTransfer.push(player, cell)
            || ModularFluidTransfer.push(player, cell);
    }

    private static boolean hasPlayerSlots(EntityPlayerMP player, Container container) {
        int limit = InventoryLayout.of(player.inventory)
            .mainSlots();
        for (Slot slot : container.inventorySlots) {
            int index = InventorySlotLocks.index(player.inventory, slot);
            if (index >= 0 && index < limit) return true;
        }
        return false;
    }

    private static void send(EntityPlayerMP player) {
        if (!PlayerFluidSlots.enabled()) return;
        send(player, PlayerFluidSlots.capacity(player));
    }

    private static void send(EntityPlayerMP player, int capacity) {
        CAPACITIES.put(player, capacity);
        NBTTagCompound storage = PlayerFluidSlots.saved(player);
        int count = PlayerFluidSlots.count(player);
        int visible = PlayerFluidSlots.visibleCount(storage, count);
        for (int start = 0; start < visible; start += SLOTS_PER_PAGE) {
            FluidSlotSync snapshot = new FluidSlotSync();
            snapshot.page = start / SLOTS_PER_PAGE;
            snapshot.last = start + SLOTS_PER_PAGE >= visible;
            snapshot.contents = new NBTTagCompound();
            if (start == 0) {
                snapshot.contents.setInteger("capacity", capacity);
                snapshot.contents.setInteger("count", count);
            }
            copySlots(storage, snapshot.contents, snapshot.page);
            channel.sendTo(snapshot, player);
        }
    }

    private static void copySlots(NBTTagCompound source, NBTTagCompound target, int page) {
        int start = page * SLOTS_PER_PAGE;
        for (int cell = start; cell < Math.min(start + SLOTS_PER_PAGE, PlayerFluidSlots.MAX_COUNT); cell++) {
            String key = Integer.toString(cell);
            if (source.hasKey(key)) target.setTag(
                key,
                source.getTag(key)
                    .copy());
        }
    }

    @Override
    public void fromBytes(ByteBuf data) {
        page = data.readUnsignedByte();
        last = data.readBoolean();
        contents = ByteBufUtils.readTag(data);
    }

    @Override
    public void toBytes(ByteBuf data) {
        data.writeByte(page);
        data.writeBoolean(last);
        ByteBufUtils.writeTag(data, contents);
    }

    public static final class Handler implements IMessageHandler<FluidSlotSync, IMessage> {

        private WeakReference<INetHandler> connection = new WeakReference<>(null);
        private NBTTagCompound pending;
        private int nextPage;

        @Override
        public synchronized IMessage onMessage(FluidSlotSync snapshot, MessageContext context) {
            if (snapshot.contents == null || snapshot.page >= MAX_PAGES) return null;
            INetHandler sender = context.getClientHandler();
            if (snapshot.page == 0) {
                connection = new WeakReference<>(sender);
                pending = snapshot.contents;
                nextPage = 1;
            } else {
                if (pending == null || connection.get() != sender || snapshot.page != nextPage) return null;
                copySlots(snapshot.contents, pending, snapshot.page);
                nextPage++;
            }
            if (snapshot.last) {
                DynamicInventory.proxy.receiveFluidSlots(sender, pending);
                pending = null;
            }
            return null;
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void login(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP player) send(player);
        }

        @SubscribeEvent
        public void respawn(PlayerEvent.PlayerRespawnEvent event) {
            if (event.player instanceof EntityPlayerMP player) send(player);
        }

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !PlayerFluidSlots.enabled()
                || !(event.player instanceof EntityPlayerMP player)
                || player.playerNetServerHandler == null
                || player.ticksExisted % 10 != 0) return;
            int capacity = PlayerFluidSlots.capacity(player);
            if (CAPACITIES.getOrDefault(player, 0) != capacity) send(player, capacity);
        }
    }
}
