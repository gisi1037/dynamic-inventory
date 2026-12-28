package dev.gilbe.dynamicinventory.client;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.inventory.Slot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.INetHandler;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import dev.gilbe.dynamicinventory.client.InventoryPanelLayout.Rect;
import dev.gilbe.dynamicinventory.compat.PackClientCompatibility;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.compat.ae2.AeFluidInput;
import dev.gilbe.dynamicinventory.container.PlayerInventoryTransfers;
import dev.gilbe.dynamicinventory.inventory.InventoryLayout;
import dev.gilbe.dynamicinventory.inventory.PlayerFluidSlots;
import dev.gilbe.dynamicinventory.network.FluidSlotSync;
import dev.gilbe.dynamicinventory.network.FluidSlotSync.Source;

public final class FluidSlotsView extends Gui {

    private static final int CELL = 18;
    private static final int COLUMNS = PlayerFluidSlots.BASE_COUNT, SCROLL_GUTTER = 5;
    private static final String TITLE = "Fluids";
    private static volatile State state;
    private NBTTagCompound requested;
    private long requestedAt;
    private Rect bounds, gestureStart;
    private int columns, startColumns, grip, startX, startY;
    private int count, rows, scroll, startRows, startScroll;
    private int viewportWidth, viewportHeight;
    private int padding = 7;
    private int pressButton = -1;
    private boolean pickingUp;
    private Source externalDrag;

    private static final class State {

        final WeakReference<INetHandler> connection;
        final NBTTagCompound contents;

        State(INetHandler connection, NBTTagCompound contents) {
            this.connection = new WeakReference<>(connection);
            this.contents = contents;
        }
    }

    static void receive(INetHandler connection, NBTTagCompound contents) {
        state = new State(connection, contents);
    }

    private static NBTTagCompound contents() {
        State current = state;
        INetHandler connection = Minecraft.getMinecraft()
            .getNetHandler();
        return current != null && connection != null && connection == current.connection.get() ? current.contents
            : null;
    }

    static boolean available() {
        return contents() != null;
    }

    Rect bounds() {
        return available() ? bounds : null;
    }

    public static Rect bounds(GuiScreen screen) {
        DetachedChestPanel host = DetachedChestPanel.resourceHost(screen);
        return host == null || !host.fluidsVisible() ? null
            : host.fluidSlots()
                .bounds();
    }

    boolean cancelDrag() {
        if (externalDrag != null) {
            externalDrag = null;
            return true;
        }
        if (gestureStart == null) return false;
        bounds = gestureStart;
        columns = startColumns;
        rows = startRows;
        scroll = startScroll;
        gestureStart = null;
        return true;
    }

    private int gridX() {
        return bounds.x + (bounds.width - columns * CELL - (maxScroll() > 0 ? SCROLL_GUTTER : 0)) / 2;
    }

    private int cellAt(int x, int y) {
        if (bounds == null) return -1;
        x -= gridX();
        y -= bounds.y + header();
        if (x < 0 || x >= columns * CELL || y < 0 || y >= bounds.height - header() - padding) return -1;
        int cell = (scroll + y / CELL) * columns + x / CELL;
        return cell < count ? cell : -1;
    }

    private List<Rect> obstacles(GuiContainer screen, DetachedChestPanel host) {
        List<Rect> occupied = new ArrayList<>(host.occupiedBounds());
        occupied.removeIf(rect -> rect == bounds);
        if (!host.detached()) occupied.add(host.playerBounds());
        Rect hotbars = HotbarBankPanel.bounds(screen);
        Rect pins = PackCompatibility.aePinnedPanel() ? AePinnedPanel.occupied(screen) : null;
        if (hotbars != null) occupied.add(hotbars);
        if (pins != null) occupied.add(pins);
        return occupied;
    }

    private int width(int columns, int rows) {
        int title = Minecraft.getMinecraft().fontRenderer.getStringWidth(TITLE);
        int grid = CELL * columns + (rows < rowCount(columns) ? SCROLL_GUTTER : 0);
        return Math.max(title + 13, grid) + padding * 2;
    }

    private int header() {
        return padding + 10;
    }

    private int height(int rows) {
        return header() + CELL * rows + padding;
    }

    private int rowCount(int columns) {
        return (count + columns - 1) / columns;
    }

    private int maxScroll() {
        return rowCount(columns) - rows;
    }

    private static Rect viewport(GuiContainer screen) {
        return InventoryPanelLayout.panelViewport(screen.width, screen.height);
    }

    private static boolean fits(Rect candidate, Rect viewport, List<Rect> occupied) {
        if (!viewport.contains(candidate.x, candidate.y)
            || !viewport.contains(candidate.right() - 1, candidate.bottom() - 1)) return false;
        for (Rect other : occupied) if (candidate.intersects(other)) return false;
        return true;
    }

    private void position(GuiContainer screen, DetachedChestPanel host, int visible) {
        if (gestureStart != null) return;
        Rect viewport = viewport(screen);
        List<Rect> occupied = obstacles(screen, host);
        if (bounds != null && count == visible
            && viewportWidth == viewport.width
            && viewportHeight == viewport.height
            && bounds.width == width(columns, rows)
            && bounds.height == height(rows)
            && fits(bounds, viewport, occupied)) return;
        count = visible;
        viewportWidth = viewport.width;
        viewportHeight = viewport.height;
        Rect main = host.playerBounds();
        int x = InventoryViewSettings.fluidPanelX < 0 ? main.right() + 3 : InventoryViewSettings.fluidPanelX;
        int y = InventoryViewSettings.fluidPanelY < 0 ? main.y : InventoryViewSettings.fluidPanelY;
        int preferred = InventoryViewSettings.fluidPanelColumns;
        // Try the entire grid before shrinking to a scrollable window.
        for (boolean full : new boolean[] { true, false }) {
            for (int offset = 0; offset < COLUMNS; offset++) {
                int candidate = offset < preferred ? preferred - offset : offset + 1;
                int needed = rowCount(candidate);
                for (int shown = full ? needed : needed - 1; shown >= (full ? needed : 1); shown--) {
                    Rect fitted = InventoryPanelLayout.snapDrag(
                        new Rect(x, y, width(candidate, shown), height(shown)),
                        viewport,
                        occupied,
                        host.seamless() ? 0 : 1);
                    if (fitted != null) {
                        bounds = fitted;
                        columns = candidate;
                        rows = shown;
                        scroll = Math.min(scroll, maxScroll());
                        return;
                    }
                }
            }
        }
        bounds = null;
    }

    private Rect dragGrip() {
        return new Rect(bounds.right() - padding - 10, bounds.y + padding - 1, 10, 8);
    }

    private void updateGesture(GuiContainer screen, DetachedChestPanel host, int x, int y, boolean release) {
        Rect viewport = viewport(screen);
        List<Rect> occupied = obstacles(screen, host);
        int dx = x - startX, dy = y - startY;
        int gap = host.seamless() ? 0 : 1;
        if (grip == 0) {
            Rect requested = new Rect(
                gestureStart.x + dx,
                gestureStart.y + dy,
                gestureStart.width,
                gestureStart.height);
            Rect aligned = InventoryPanelLayout.alignDrag(requested, viewport, occupied, 3, gap).bounds;
            Rect settled = release ? InventoryPanelLayout.snapDrag(aligned, viewport, occupied, gap) : aligned;
            bounds = settled == null ? gestureStart : settled;
            return;
        }
        boolean left = (grip & 1) != 0, top = (grip & 4) != 0;
        int wantedWidth = gestureStart.width + (left ? -dx : dx);
        int wantedHeight = gestureStart.height + (top ? -dy : dy);
        int best = Integer.MAX_VALUE;
        int edgeRoom = top ? gestureStart.bottom() - viewport.y : viewport.bottom() - gestureStart.y;
        int rowLimit = Math.max(1, (edgeRoom - header() - padding) / CELL);
        for (int offset = 0; offset < COLUMNS; offset++) {
            int candidate = (startColumns - 1 + offset) % COLUMNS + 1;
            int shown = Math.min(rowCount(candidate), rowLimit);
            if (startRows < rowCount(startColumns)) {
                shown = Math.min(shown, Math.max(1, (wantedHeight - header() - padding + CELL / 2) / CELL));
            }
            int w = width(candidate, shown), h = height(shown);
            int distance = Math.abs(w - wantedWidth) + Math.abs(h - wantedHeight);
            if (distance >= best) continue;
            Rect resized = new Rect(
                left ? gestureStart.right() - w : gestureStart.x,
                top ? gestureStart.bottom() - h : gestureStart.y,
                w,
                h);
            if (!fits(resized, viewport, occupied)) continue;
            best = distance;
            bounds = resized;
            columns = candidate;
            rows = shown;
            scroll = Math.min(startScroll, maxScroll());
        }
    }

    private static DetachedChestPanel displayedHost(GuiScreen screen) {
        if (!available() || !(screen instanceof GuiContainer gui)
            || Minecraft.getMinecraft().thePlayer == null
            || Minecraft.getMinecraft().thePlayer.openContainer != gui.inventorySlots
            || gui instanceof PlayerInventoryScreen player && player.layoutSettingsOpen()) return null;
        DetachedChestPanel host = DetachedChestPanel.resourceHost(screen);
        return host != null && host.fluidsVisible() ? host : null;
    }

    static boolean wheel(GuiScreen screen, int x, int y, int direction) {
        DetachedChestPanel host = displayedHost(screen);
        if (host == null || PanelSettingsOverlay.isOpen(screen) || ClientInputGuard.isPending(screen)) return false;
        FluidSlotsView panel = host.fluidSlots();
        if (panel.bounds == null || !panel.bounds.contains(x, y) || panel.maxScroll() == 0) return false;
        panel.scroll = Math.max(0, Math.min(panel.maxScroll(), panel.scroll + direction));
        return true;
    }

    public static boolean pointer(GuiScreen screen, int x, int y, int button, boolean down) {
        DetachedChestPanel host = displayedHost(screen);
        if (host == null || PanelSettingsOverlay.isOpen(screen) || ClientInputGuard.isPending(screen)) return false;
        FluidSlotsView panel = host.fluidSlots();
        if (NativeInventoryPanel.popupCovers(screen, x, y)) {
            if (button == 0 && !down) {
                panel.cancelDrag();
                panel.pickingUp = false;
                if (panel.pressButton == 0) panel.pressButton = -1;
            }
            return false;
        }
        return panel.input((GuiContainer) screen, host, x, y, button, down);
    }

    private boolean input(GuiContainer screen, DetachedChestPanel host, int x, int y, int button, boolean down) {
        if (bounds == null) return false;
        var inventory = Minecraft.getMinecraft().thePlayer.inventory;
        if (button == pressButton && button >= 0 && !down) {
            pressButton = -1;
            if (gestureStart != null) {
                updateGesture(screen, host, x, y, true);
                if (bounds.x != gestureStart.x || bounds.y != gestureStart.y || columns != startColumns)
                    InventoryViewSettings.setFluidPanelLayout(bounds.x, bounds.y, columns);
                gestureStart = null;
            }
            return true;
        }
        if (gestureStart != null) {
            if (button < 0) updateGesture(screen, host, x, y, false);
            return true;
        }
        if (button == 0 && !down) {
            int cell = cellAt(x, y);
            if (externalDrag != null) {
                if (cell >= 0 && inventory.getItemStack() == null) pull(screen, cell, externalDrag);
                externalDrag = null;
            } else if (pickingUp && inventory.getItemStack() != null && cell >= 0) {
                send(screen, -1, cell, true);
            }
            pickingUp = false;
            return false;
        }
        if (!down || button < 0) return false;
        if (button == 0) {
            externalDrag = null;
            pickingUp = !bounds.contains(x, y) && inventory.getItemStack() == null && !GuiScreen.isShiftKeyDown();
            if (!bounds.contains(x, y) && inventory.getItemStack() == null
                && PackCompatibility.aePinnedPanel()
                && AeFluidInput.press(screen, x, y)) return true;
        }
        if (!bounds.contains(x, y)) return false;
        int cell = cellAt(x, y);
        boolean header = y < bounds.y + header();
        if (button == 1 && header && inventory.getItemStack() == null && PanelSettingsOverlay.openFluids(screen, host))
            return true;
        pressButton = button;
        int corner = PanelChrome.corner(bounds, x, y);
        if (button == 0 && cell >= 0 && GuiScreen.isShiftKeyDown() && inventory.getItemStack() == null) {
            NBTTagCompound storage = contents();
            if (storage != null && PlayerFluidSlots.fluid(storage, cell) != null) send(
                screen,
                FluidSlotSync.requestPush(
                    screen.inventorySlots.windowId,
                    InventoryLayout.of(inventory)
                        .revision(),
                    cell));
        } else if (button == 0 && (corner != 0 || header)
            && inventory.getItemStack() == null
            && (!PackCompatibility.enabled() || !PackClientCompatibility.neiDragging())) {
                gestureStart = bounds;
                startColumns = columns;
                startRows = rows;
                startScroll = scroll;
                grip = corner;
                startX = x;
                startY = y;
            } else if ((button == 0 || button == 1) && inventory.getItemStack() != null) {
                if (cell >= 0) send(screen, -1, cell, button == 0);
            }
        return true;
    }

    public static boolean beginExternal(int button, Source source) {
        if (button != 0 || source.fluid() == null
            || source.fluid().amount <= 0
            || GuiScreen.isCtrlKeyDown()
            || Keyboard.isKeyDown(Keyboard.KEY_SPACE)
            || Keyboard.isKeyDown(Keyboard.KEY_LMENU)
            || Keyboard.isKeyDown(Keyboard.KEY_RMENU)) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (!(mc.currentScreen instanceof GuiContainer screen)) return false;
        DetachedChestPanel host = displayedHost(screen);
        if (host == null || PanelSettingsOverlay.isOpen(screen)
            || ClientInputGuard.isPending(screen)
            || mc.thePlayer.inventory.getItemStack() != null
            || PackCompatibility.enabled() && PackClientCompatibility.neiDragging()) return false;
        FluidSlotsView panel = host.fluidSlots();
        NBTTagCompound storage = contents();
        if (panel.bounds() == null || storage == null || !PlayerFluidSlots.canPull(storage, source.fluid(), -1))
            return false;
        panel.pickingUp = false;
        if (GuiScreen.isShiftKeyDown()) panel.pull(screen, -1, source);
        else panel.externalDrag = new Source(
            source.panel(),
            source.widget(),
            source.fluid()
                .copy());
        return true;
    }

    public static void drawPanel(GuiContainer screen, int mouseX, int mouseY) {
        DetachedChestPanel host = displayedHost(screen);
        if (host == null) return;
        boolean hover = !NativeInventoryPanel.popupCovers(screen, mouseX, mouseY)
            && !PanelSettingsOverlay.isOpen(screen);
        host.fluidSlots()
            .paint(screen, host, mouseX, mouseY, hover);
    }

    private void paint(GuiContainer screen, DetachedChestPanel host, int mouseX, int mouseY, boolean hover) {
        NBTTagCompound storage = contents();
        if (storage == null) return;
        PlayerPanelProfile appearance = InventoryViewSettings.fluidAppearance;
        int style = host.seamless() ? NativePanelFrame.SEAMLESS
            : appearance.frameStyle < 0 ? host.inheritedFrameStyle() : appearance.frameStyle;
        int bevel = style == NativePanelFrame.SEAMLESS ? 0 : style == 0 ? 4 : appearance.borderWidth;
        int crop = style == NativePanelFrame.SEAMLESS ? 0 : appearance.frameCrop;
        if (gestureStart == null) padding = Math.max(appearance.minimumMargin, bevel + crop + 2);
        position(screen, host, PlayerFluidSlots.visibleCount(storage, PlayerFluidSlots.snapshotCount(storage)));
        if (bounds == null) return;
        if (gestureStart != null && hover && Mouse.isButtonDown(0)) updateGesture(screen, host, mouseX, mouseY, false);
        NativePanelFrame
            .draw(bounds.x, bounds.y, bounds.width, bounds.height, style, bevel, crop, appearance.cornerCrop, null);
        Minecraft.getMinecraft().fontRenderer
            .drawString(TITLE, bounds.x + padding, bounds.y + padding - 2, InventoryGuiTheme.get().label);
        Rect handle = dragGrip();
        PanelChrome
            .insetDragGrip(handle, gestureStart != null && grip == 0 || hover && handle.contains(mouseX, mouseY));
        PanelChrome.grips(bounds, gestureStart != null ? grip : hover ? PanelChrome.corner(bounds, mouseX, mouseY) : 0);
        draw(storage, gridX(), bounds.y + header(), hover ? cellAt(mouseX, mouseY) : -1);
    }

    public static boolean shiftClick(GuiScreen screen, Slot slot, int button) {
        if (button != 0 && button != 1) return false;
        DetachedChestPanel host = displayedHost(screen);
        return host != null && host.fluidSlots()
            .bounds() != null
            && host.fluidSlots()
                .shift((GuiContainer) screen, slot);
    }

    private boolean shift(GuiContainer screen, Slot slot) {
        NBTTagCompound storage = contents();
        var player = Minecraft.getMinecraft().thePlayer;
        if (PanelSettingsOverlay.isOpen(screen) || storage == null
            || slot == null
            || player.inventory.getItemStack() != null
            || slot.slotNumber < 0
            || slot.slotNumber >= screen.inventorySlots.inventorySlots.size()
            || screen.inventorySlots.getSlot(slot.slotNumber) != slot
            || !PlayerInventoryTransfers.ordinarySource(player, slot)
            || !slot.canTakeStack(player)
            || !slot.getHasStack()
            || !PlayerFluidSlots.canStore(slot.getStack(), storage)) return false;
        // A filled container can still be shift-inserted normally into a machine or chest that accepts it.
        if (OpenInventoryTransfers.canDeposit(player, screen.inventorySlots, slot, slot.getStack(), true, null, null))
            return false;
        send(screen, slot.slotNumber, -1, true);
        return true;
    }

    private void send(GuiContainer screen, int source, int cell, boolean store) {
        NBTTagCompound storage = contents();
        if (storage == null || store && cell >= PlayerFluidSlots.snapshotCount(storage)) return;
        Minecraft mc = Minecraft.getMinecraft();
        send(
            screen,
            FluidSlotSync.request(
                screen.inventorySlots.windowId,
                InventoryLayout.of(mc.thePlayer.inventory)
                    .revision(),
                source,
                cell,
                store));
    }

    private void pull(GuiContainer screen, int cell, Source source) {
        NBTTagCompound storage = contents();
        if (storage != null && PlayerFluidSlots.canPull(storage, source.fluid(), cell)) {
            send(
                screen,
                FluidSlotSync.requestPull(
                    screen.inventorySlots.windowId,
                    InventoryLayout.of(Minecraft.getMinecraft().thePlayer.inventory)
                        .revision(),
                    cell,
                    source));
        }
    }

    private void send(GuiContainer screen, byte[] payload) {
        Minecraft mc = Minecraft.getMinecraft();
        NBTTagCompound storage = contents();
        if (payload == null || storage == null
            || ClientInputGuard.isPending(screen)
            || mc.thePlayer.openContainer != screen.inventorySlots
            || storage == requested && Minecraft.getSystemTime() - requestedAt < 1500) return;
        mc.getNetHandler()
            .addToSendQueue(new C17PacketCustomPayload(FluidSlotSync.REQUEST, payload));
        requested = storage;
        requestedAt = Minecraft.getSystemTime();
    }

    private void draw(NBTTagCompound storage, int x, int y, int hovered) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            int capacity = PlayerFluidSlots.snapshotCapacity(storage);
            int unlocked = PlayerFluidSlots.snapshotCount(storage);
            InventoryGuiTheme theme = InventoryGuiTheme.get();
            for (int i = 0; i < rows * columns && scroll * columns + i < count; i++) {
                int cell = scroll * columns + i;
                int left = x + i % columns * CELL, top = y + i / columns * CELL;
                drawRect(left, top, left + CELL, top + CELL, theme.panelHighlight);
                drawRect(left, top, left + 17, top + 17, theme.panelShadow);
                drawRect(left + 1, top + 1, left + 17, top + 17, theme.playerFill);
                FluidStack stack = PlayerFluidSlots.fluid(storage, cell);
                if (stack != null) {
                    int level = (int) Math.min(16, Math.max(2, stack.amount * 16L / capacity));
                    drawFluidIcon(left + 1, top + 17 - level, stack, level);
                }
                if (cell >= unlocked) drawRect(left + 1, top + 1, left + 17, top + 17, 0x66000000);
                if (cell == hovered) drawRect(left + 1, top + 1, left + 17, top + 17, 0x55FFFFFF);
            }
            if (maxScroll() > 0) {
                int left = x + columns * CELL + 1;
                int height = rows * CELL;
                int thumb = Math.max(4, height * rows / rowCount(columns));
                int offset = (height - thumb) * scroll / maxScroll();
                drawRect(left, y, left + 3, y + height, theme.scrollTrack);
                drawRect(left, y + offset, left + 3, y + offset + thumb, theme.scrollThumb);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void drawFluidIcon(int x, int y, FluidStack stack, int height) {
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (PackCompatibility.supports("modularui2") && stack.getFluid()
            .getSpriteNumber() != 1) {
            NativeFluidIcon.draw(stack, x, y, height);
            return;
        }
        IIcon icon = stack.getFluid()
            .getIcon(stack);
        int color = stack.getFluid()
            .getColor(stack);
        if (icon != null) {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(
                    stack.getFluid()
                        .getSpriteNumber() == 1 ? TextureMap.locationItemsTexture : TextureMap.locationBlocksTexture);
            int alpha = color >>> 24;
            GL11.glColor4f(
                (color >> 16 & 255) / 255f,
                (color >> 8 & 255) / 255f,
                (color & 255) / 255f,
                alpha == 0 ? 1 : alpha / 255f);
            Tessellator quad = Tessellator.instance;
            double u0 = icon.getMinU(), u1 = icon.getMaxU(), v0 = icon.getMinV(), v1 = icon.getInterpolatedV(height);
            quad.startDrawingQuads();
            quad.addVertexWithUV(x, y + height, zLevel, u0, v1);
            quad.addVertexWithUV(x + 16, y + height, zLevel, u1, v1);
            quad.addVertexWithUV(x + 16, y, zLevel, u1, v0);
            quad.addVertexWithUV(x, y, zLevel, u0, v0);
            quad.draw();
        }
    }

    private static final class NativeFluidIcon {

        static void draw(FluidStack stack, int x, int y, int height) {
            com.cleanroommc.modularui.drawable.GuiDraw.drawFluidTexture(stack, x, y, 16, height, 0);
        }
    }

    @SubscribeEvent
    public void afterScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        drawTooltip(event.gui, event.mouseX, event.mouseY);
    }

    public static void drawTooltip(GuiScreen screen, int x, int y) {
        DetachedChestPanel host = displayedHost(screen);
        if (host == null || PanelSettingsOverlay.isOpen(screen) || NativeInventoryPanel.popupCovers(screen, x, y))
            return;
        FluidSlotsView panel = host.fluidSlots();
        if (panel.gestureStart != null) return;
        if (panel.externalDrag != null) {
            GL11.glPushAttrib(
                GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
            try {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDisable(GL11.GL_LIGHTING);
                panel.drawFluidIcon(x - 8, y - 8, panel.externalDrag.fluid(), 16);
            } finally {
                GL11.glPopAttrib();
            }
            return;
        }
        int cell = panel.cellAt(x, y);
        if (cell >= 0) ((ContainerPanelAccess) screen).dynamicinventory$textTooltip(panel.tooltip(cell), x, y);
    }

    private List<String> tooltip(int cell) {
        NBTTagCompound storage = contents();
        if (storage == null) return Collections.emptyList();
        FluidStack stack = PlayerFluidSlots.fluid(storage, cell);
        if (cell >= PlayerFluidSlots.snapshotCount(storage)) return Arrays.asList(
            stack == null ? "Belt slot" : stack.getLocalizedName(),
            stack == null ? "Equip a higher-tier belt to use this slot"
                : String.format("%,d mB | Withdraw only without a higher-tier belt", stack.amount));
        return Arrays.asList(
            stack == null ? "Empty fluid slot" : stack.getLocalizedName(),
            String.format("%,d / %,d mB", stack == null ? 0 : stack.amount, PlayerFluidSlots.snapshotCapacity(storage)),
            "Left-click or drag to store fluid",
            "Right-click to fill a held container",
            "Shift-click to send fluid to the open interface");
    }
}
