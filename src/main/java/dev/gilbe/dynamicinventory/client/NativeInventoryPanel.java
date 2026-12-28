package dev.gilbe.dynamicinventory.client;

import java.awt.Point;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.api.InventoryUi;
import dev.gilbe.dynamicinventory.api.NativeUiLayout;
import dev.gilbe.dynamicinventory.api.client.NativeUiAnchors;
import dev.gilbe.dynamicinventory.client.InventoryPanelLayout.Rect;
import dev.gilbe.dynamicinventory.client.editor.NativeLayoutPatch;
import dev.gilbe.dynamicinventory.client.editor.NativeLayoutPatches;
import dev.gilbe.dynamicinventory.compat.InventoryTabsCompatibility;
import dev.gilbe.dynamicinventory.compat.PackClientCompatibility;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;
import dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsBackground;
import dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsMovingButtons;
import dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsSidePanels;
import dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsWidgets;
import dev.gilbe.dynamicinventory.compat.ae2.PatternTargetPopup;
import dev.gilbe.dynamicinventory.compat.draconic.ReactorFuelSlots;
import dev.gilbe.dynamicinventory.compat.enderio.ConduitLayout;
import dev.gilbe.dynamicinventory.compat.mui2.Mui2OverlayPopups;
import dev.gilbe.dynamicinventory.container.ContainerInventoryRegion;

/** Decorates the native GUI in place: its class, container, packets and header rendering survive. */
public final class NativeInventoryPanel extends Gui {

    public static int wheelSteps(int wheel) {
        return Loader.isModLoaded("lwjgl3ify") ? wheel : Integer.signum(wheel) * (1 + (Math.abs(wheel) - 1) / 120);
    }

    /** One visible storage row, the hotbar and their surrounding padding. */
    public static int minimumPanelHeight() {
        return 18 + 42;
    }

    static boolean popupCovers(GuiScreen screen, int x, int y) {
        return screen instanceof PatternTargetPopup popup && popup.dynamicinventory$patternTargetCovers(x, y)
            || PackCompatibility.supports("modularui2") && Mui2OverlayPopups.covers(screen, x, y);
    }

    public static boolean handleWheel(GuiScreen screen) {
        if (!(screen instanceof ContainerPanelAccess) || org.lwjgl.input.Mouse.getEventDWheel() == 0) return false;
        Minecraft client = Minecraft.getMinecraft();
        int px = org.lwjgl.input.Mouse.getEventX() * screen.width / client.displayWidth;
        int py = screen.height - org.lwjgl.input.Mouse.getEventY() * screen.height / client.displayHeight - 1;
        if (popupCovers(screen, px, py)) return false;
        if (SlotLockControls.refillOnWheel(screen, px, py, org.lwjgl.input.Mouse.getEventDWheel())) return true;
        int direction = org.lwjgl.input.Mouse.getEventDWheel() < 0 ? 1 : -1;
        if (FluidSlotsView.wheel(screen, px, py, direction)) return true;
        if (screen instanceof GuiContainer gui && HotbarBankPanel.wheel(gui)) return true;
        DetachedChestPanel floating = DetachedChestPanel.of(screen);
        NativeInventoryPanel panel = ((ContainerPanelAccess) screen).dynamicinventory$panel();
        if (panel != null && panel.scrollAeToolbox(px, py, direction)) return true;
        if (floating != null && floating.detached()) {
            if (PackCompatibility.enabled() && PackClientCompatibility.usesItemWheelTransfer((GuiContainer) screen)
                && floating.hasItemAt(px, py)) return false;
            return floating.scrollAt(px, py, org.lwjgl.input.Mouse.getEventDWheel() < 0 ? 1 : -1);
        }
        if (panel == null || panel.maxScroll() == 0) return false;
        if (!panel.inPanel(px, py)) return false;
        // NEI transfers items from the hovered slot in its own input dispatcher. Cancelling here
        // would swallow that transfer. Empty cells and the scrollbar still scroll our viewport.
        if (PackCompatibility.enabled() && PackClientCompatibility.usesItemWheelTransfer(panel.gui)
            && panel.hasItemAt(px, py)) return false;
        panel.scroll(direction);
        return true;
    }

    /** Before NEI/native dispatch, consume only this panel's own chrome gesture. */
    public static boolean handlePointer(GuiScreen screen) {
        if (!(screen instanceof ContainerPanelAccess)) return false;
        DetachedChestPanel panel = DetachedChestPanel.of(screen);
        Minecraft client = Minecraft.getMinecraft();
        int x = org.lwjgl.input.Mouse.getEventX() * screen.width / client.displayWidth;
        int y = screen.height - org.lwjgl.input.Mouse.getEventY() * screen.height / client.displayHeight - 1;
        int button = org.lwjgl.input.Mouse.getEventButton();
        boolean down = org.lwjgl.input.Mouse.getEventButtonState();
        if (FluidSlotsView.pointer(screen, x, y, button, down)) return true;
        if (popupCovers(screen, x, y)) {
            // Finish any gesture that began outside the popup without consuming the native release.
            if (button == 0 && !down) {
                if (PackCompatibility.aePinnedPanel()) AePinnedPanel.mouse(screen, x, y, button, false);
                if (screen instanceof GuiContainer gui) HotbarBankPanel.pointer(gui, x, y, button, false);
                if (panel != null) panel.pointer(x, y, button, false);
            }
            return false;
        }
        NativeInventoryPanel nativePanel = ((ContainerPanelAccess) screen).dynamicinventory$panel();
        if (nativePanel != null && nativePanel.pointerAePanels(x, y, button, down)) return true;
        if (PackCompatibility.aePinnedPanel() && AePinnedPanel.mouse(screen, x, y, button, down)) return true;
        if (screen instanceof PlayerInventoryScreen player && player.playerSectionPointer(x, y, button, down))
            return true;
        if (screen instanceof GuiContainer gui && HotbarBankPanel.pointer(gui, x, y, button, down)) return true;
        return panel != null && panel.pointer(x, y, button, down);
    }

    private boolean hasItemAt(int x, int y) {
        int localX = x - access.dynamicinventory$left();
        int localY = y - access.dynamicinventory$top();
        for (Slot slot : playerSlots) {
            // Match vanilla's one-pixel hover margin. Hidden rows are positioned off-screen.
            if (slot.func_111238_b() && slot.getHasStack()
                && localX >= slot.xDisplayPosition - 1
                && localX < slot.xDisplayPosition + 17
                && localY >= slot.yDisplayPosition - 1
                && localY < slot.yDisplayPosition + 17) return true;
        }
        return false;
    }

    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/gui/container/inventory.png");
    private static NativeInventoryPanel drawingBackground;
    private static NativeInventoryPanel drawingForeground;
    private final GuiContainer gui;
    private final ContainerPanelAccess access;
    private final ContainerInventoryRegion region;
    private final List<Slot> playerSlots = new ArrayList<>();
    private final NativeUiLayout layout;
    private final Map<Slot, int[]> nativePositions = new IdentityHashMap<>();
    private final List<Slot> machineSlots = new ArrayList<>();
    private final List<Slot> chestSlots = new ArrayList<>();
    private final Map<GuiButton, int[]> buttons = new IdentityHashMap<>();
    private final List<GuiButton> movingButtons;
    private final Map<GuiButton, Point> buttonOffsets = new IdentityHashMap<>();
    private final int nativeWidth;
    private final int nativeHeight;
    private final AppliedEnergisticsSidePanels aeSidePanels;
    private final AeNativePanelControls aeNativeControls;
    private final int mainFrameWidth;
    private final int viewportWidth, viewportHeight;
    private int panelTop;
    private final int nativeStorageTop;
    private int headerX;
    private int headerY;
    private final int tabPadding;
    private final int columns;
    private final int rows;
    private int gridX;
    private final int playerX, playerY, shiftX, shiftY;
    private final int nativeClipLeft, nativeClipRight, nativeClipTop, nativeClipBottom;
    private final int nativeContentBottom;
    private final StoragePanelGeometry storageGeometry;
    private final int measuredHeaderBoundary;
    private final int sectionGap;
    private final boolean nativeSectionMoved;
    private final int frameStyle;
    private final int borderWidth;
    private final int playerBackgroundInset;
    private final int frameCrop, cornerCrop;
    private final int[] widgetOffsets;
    private final int panelHeight;
    private final int panelWidth;
    private final int attachedTop, attachedHeight, topMargin, bottomMargin, verticalOffset;
    private final int[] headerOrigins;
    private final AttachedChestAccess attachedChest;
    private final AttachedChestLayout chestLayout;
    private int chestOffsetX, chestOffsetY;
    private int scroll;
    private int frameLeft, frameTop;
    private DetachedChestPanel floating;
    private boolean detachedOrigin;
    private int originShift;

    public DetachedChestPanel floating() {
        return floating;
    }

    /** Native drawing temporarily substitutes the crafting bounds; retain the actual outer panel bounds. */
    public void drawAttachedChestFrame() {
        if (frameStyle != 0) NativePanelFrame.draw(
            frameLeft + shiftX,
            frameTop + shiftY,
            chestLayout.width,
            attachedChest.dynamicinventory$chestHeight(),
            frameStyle,
            borderWidth,
            frameCrop,
            cornerCrop,
            null);
        else attachedChest.dynamicinventory$drawFrame(
            frameLeft + shiftX,
            frameTop + shiftY,
            chestLayout.width,
            attachedChest.dynamicinventory$chestHeight());
    }

    public NativeInventoryPanel(GuiContainer gui) {
        this.gui = gui;
        String screenClass = gui.getClass()
            .getName();
        aeNativeControls = AppliedEnergisticsBackground.isAeGui(screenClass) ? new AeNativePanelControls(gui) : null;
        movingButtons = gui instanceof AppliedEnergisticsMovingButtons moving
            ? java.util.Arrays.asList(moving.dynamicinventory$movingButtons())
            : java.util.Collections.emptyList();
        viewportWidth = gui.width;
        viewportHeight = gui.height;
        access = (ContainerPanelAccess) gui;
        region = ContainerInventoryRegion.of(gui.inventorySlots);
        if (InventoryUi.findLayout(gui.inventorySlots, gui.getClass()) == null)
            throw new IllegalArgumentException("No registered native presentation for " + gui.getClass());
        NativeLayoutPatch patch = NativeLayoutPatches.resolve(gui);
        frameStyle = patch.value(12);
        borderWidth = patch.value(16);
        playerBackgroundInset = patch.value(17);
        frameCrop = patch.value(18);
        cornerCrop = patch.value(19);
        widgetOffsets = new int[] { patch.value(20), patch.value(21), patch.value(22), patch.value(23), patch.value(24),
            patch.value(25) };
        nativeSectionMoved = patch.value(9) != 0 || patch.value(10) != 0;
        layout = patch.hints();
        boolean aeBrowser = gui instanceof dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsBrowserAccess;
        boolean aeTerminal = AppliedEnergisticsBackground.isTerminal(
            gui.getClass()
                .getName());
        topMargin = aeTerminal ? Math.max(8, patch.value(14)) : patch.value(14);
        bottomMargin = aeTerminal ? Math.max(28, patch.value(15)) : patch.value(15);
        int availableHeight = NativeScreenMargins.availableHeight(gui.height, topMargin, bottomMargin);
        if (gui instanceof AttachedChestAccess chest && chest.dynamicinventory$splitChest()) {
            // Recompute the native chest too: shrinking only the player grid left a tall chest
            // pinned to its old height and made live margin controls appear ineffective.
            chest.dynamicinventory$refreshChestLayout();
        }
        for (int logical = 0; logical < region.getOrdinarySlotCount(); logical++)
            playerSlots.add(gui.inventorySlots.getSlot(region.id(logical)));
        nativeWidth = access.dynamicinventory$width();
        nativeHeight = access.dynamicinventory$height();
        aeSidePanels = AppliedEnergisticsSidePanels.create(gui, region);
        int oldLeft = access.dynamicinventory$left(), oldTop = access.dynamicinventory$top();
        headerOrigins = gui instanceof NativeUiAnchors ? ((NativeUiAnchors) gui).captureHeaderOrigins() : null;
        if (headerOrigins != null && headerOrigins.length % 2 != 0)
            throw new IllegalArgumentException("NativeUiAnchors must return x/y pairs");
        if (headerOrigins != null)
            for (int i = 0; i < headerOrigins.length; i++) headerOrigins[i] -= i % 2 == 0 ? oldLeft : oldTop;
        attachedChest = gui instanceof AttachedChestAccess && ((AttachedChestAccess) gui).dynamicinventory$splitChest()
            ? (AttachedChestAccess) gui
            : null;
        int storageY = Integer.MAX_VALUE;
        int machineBottom = 0;
        boolean conduit = gui instanceof ConduitLayout;
        boolean enderIo = gui.getClass()
            .getName()
            .startsWith("crazypants.enderio.");
        // Reactor containers reserve both fuel slot IDs even when the controls are parked offscreen.
        boolean parksNativeSlots = enderIo || gui.inventorySlots instanceof ReactorFuelSlots
            || screenClass.equals("forestry.core.gui.GuiNaturalistInventory")
            || gui.getClass()
                .getName()
                .equals("com.darkona.adventurebackpack.client.gui.GuiAdvBackpack");
        int nativeLeft = 0, nativeRight = AppliedEnergisticsBackground.mainSheetWidth(
            gui.getClass()
                .getName(),
            nativeWidth), nativeTop = 0;
        for (Slot slot : gui.inventorySlots.inventorySlots) {
            if (slot.slotNumber >= region.nativeSlotCount) continue;
            int[] origin = captureNativePosition(slot);
            nativePositions.put(slot, origin);
            int logical = region.logical(slot.slotNumber);
            if (logical < 0) machineSlots.add(slot);
            if (gui instanceof AttachedChestAccess && ((AttachedChestAccess) gui).dynamicinventory$isChestSlot(slot))
                chestSlots.add(slot);
            if (logical >= 9) storageY = Math.min(storageY, slot.yDisplayPosition);
            else if (logical < 0 && slot.func_111238_b() && !isParkedAeSlot(slot, origin)) {
                // These hosts park disabled slots thousands of pixels outside the viewport.
                if (parksNativeSlots && (Math.abs(origin[0]) >= 2400 || Math.abs(origin[1]) >= 2400)) continue;
                if (gui.getClass()
                    .getName()
                    .equals("com.rwtema.extrautils.gui.GuiFilingCabinet")
                    && (slot.xDisplayPosition < 0 || slot.xDisplayPosition >= 170 || slot.yDisplayPosition < 0))
                    continue;
                // Side inventories have their own frames and must not stretch the main header/player section.
                if (aeSidePanels != null && aeSidePanels.contains(slot)) continue;
                machineBottom = Math.max(machineBottom, slot.yDisplayPosition + 16);
                nativeLeft = Math.min(nativeLeft, origin[0] - 8);
                nativeRight = Math.max(nativeRight, origin[0] + 24);
                // A slot at y=8 already fits inside the native frame. Reserving 18px here invented
                // a negative top edge and left Galacticraft's header/tab ten pixels below our frame.
                nativeTop = Math.min(nativeTop, slot.yDisplayPosition - 8);
            }
        }
        machineBottom = Math.max(
            machineBottom,
            AppliedEnergisticsBackground.minimumContentBottom(
                gui.getClass()
                    .getName()));
        if (gui instanceof ConduitLayout conduitLayout) {
            machineBottom = Math.max(machineBottom, conduitLayout.dynamicinventory$ghostSlotBottom());
            for (GuiButton button : access.dynamicinventory$buttons()) {
                if (button.visible && isNativeButton(button))
                    machineBottom = Math.max(machineBottom, button.yPosition - oldTop + button.height);
            }
        }
        // The conduit texture includes unused space above its original inventory. Keep its live controls.
        nativeStorageTop = conduit ? Math.max(96, machineBottom + 4) : storageY - 4;
        storageGeometry = StoragePanelGeometry.of(
            gui.getClass()
                .getName(),
            nativeWidth,
            nativeStorageTop,
            machineBottom,
            machineSlots.size());
        if (storageGeometry != null) {
            nativeLeft = storageGeometry.left;
            nativeRight = storageGeometry.right;
        }
        String guiClass = gui.getClass()
            .getName();
        int terminalBoundary = AppliedEnergisticsBackground.isInterfaceTerminal(guiClass)
            ? AppliedEnergisticsBackground.detachedHeaderHeight(guiClass, nativeHeight, nativeStorageTop)
            : guiClass.equals("appeng.client.gui.implementations.GuiCraftingDiagnosticTerminal")
                ? AppliedEnergisticsBackground.headerBottom(guiClass, nativeHeight, nativeStorageTop)
                : nativeStorageTop;
        if (AppliedEnergisticsBackground.isTerminal(
            gui.getClass()
                .getName()))
            machineBottom = Math.max(machineBottom, terminalBoundary - (aeBrowser ? 14 : 2));
        // AE2 has spare label padding below the browser/crafting section. Trim six pixels,
        // while measured real slots and the virtual-content minimum still prevent overlap.
        int playerBoundary = enderIo && storageGeometry != null ? storageGeometry.bottom
            : terminalBoundary - (aeBrowser ? 6 : 0);
        measuredHeaderBoundary = NativeSectionGeometry
            .playerBoundary(playerBoundary, 0, machineBottom, patch.value(11));
        sectionGap = patch.value(11) >= 0 ? patch.value(11)
            : attachedChest != null ? AttachedChestLayout.GAP
                : Math.min(128, Math.max(0, measuredHeaderBoundary - machineBottom - 2));
        tabPadding = layout.getTopPadding();
        chestLayout = attachedChest == null ? null
            : new AttachedChestLayout(
                gui.width,
                gui.height,
                storageCount(),
                patch.value(0),
                NativeLayoutPatches.requestedRows(gui, patch, 1),
                attachedChest.dynamicinventory$hasDescription(),
                attachedChest.dynamicinventory$chestWidth(),
                attachedChest.dynamicinventory$chestHeight(),
                chestSlots.size(),
                sectionGap,
                patch.value(13),
                patch.value(14),
                patch.value(15));
        int totalWidth, totalHeight;
        if (chestLayout != null) {
            columns = chestLayout.columns;
            rows = chestLayout.rows;
            panelWidth = chestLayout.playerWidth;
            panelHeight = chestLayout.playerHeight;
            totalWidth = chestLayout.width;
            totalHeight = chestLayout.height;
            headerX = chestLayout.craftingX - headerOrigins[0];
            headerY = chestLayout.craftingY - headerOrigins[1];
            // Crafting is centered inside the shared lower panel; player rows keep their independent top anchor.
            panelTop = chestLayout.playerY - headerY;
            chestOffsetX = chestLayout.chestX - headerOrigins[2];
            chestOffsetY = -headerOrigins[3];
            gridX = chestLayout.playerX + (panelWidth - columns * 18 - (maxScroll() > 0 ? 10 : 0)) / 2;
        } else {
            panelTop = NativeSectionGeometry
                .playerBoundary(playerBoundary, layout.getMinimumHeaderHeight(), machineBottom, patch.value(11));
            headerY = tabPadding - nativeTop;
            int fixedColumns = InventoryUi.findLayout(gui.inventorySlots, gui.getClass())
                .getFixedPlayerColumns();
            columns = fixedColumns > 0 ? fixedColumns
                : Math.max(3, Math.min(patch.value(0), Math.min(18, (gui.width - 32) / 18)));
            rows = Math.max(
                1,
                Math.min(
                    Math.min(
                        NativeLayoutPatches.requestedRows(gui, patch, columns),
                        (storageCount() + columns - 1) / columns),
                    (availableHeight - headerY - panelTop - 50) / 18));
            panelWidth = InventoryViewLayout.panelWidth(columns, maxScroll() > 0);
            panelHeight = rows * 18 + 42;
            totalWidth = Math.max(nativeRight - nativeLeft, panelWidth);
            totalHeight = headerY + panelTop + panelHeight;
            headerX = (totalWidth - (nativeRight - nativeLeft)) / 2 - nativeLeft;
            chestOffsetX = headerX;
            chestOffsetY = headerY;
            gridX = (totalWidth - columns * 18 - (maxScroll() > 0 ? 10 : 0)) / 2;
        }
        // At tiny scales a fixed native description may need more than the requested usable
        // height. Retain that minimum rather than squeezing independently positioned sections together.
        int sectionHeight = Math.max(availableHeight, totalHeight);
        NativeSectionGeometry sections = new NativeSectionGeometry(
            totalWidth,
            chestLayout == null ? 0 : totalHeight,
            headerX,
            headerY,
            chestLayout == null ? nativeLeft : -headerX,
            chestLayout == null ? nativeRight : totalWidth - headerX,
            chestLayout == null ? nativeTop : -headerY,
            chestLayout == null ? (storageGeometry == null ? nativeStorageTop : storageGeometry.bottom)
                : totalHeight - headerY,
            chestLayout == null ? (totalWidth - panelWidth) / 2 : chestLayout.playerX,
            headerY + panelTop,
            panelWidth,
            panelHeight,
            chestLayout == null ? patch.value(9) : 0,
            chestLayout == null
                ? fittedOffset(headerY + nativeTop, headerY + nativeStorageTop, patch.value(10), sectionHeight)
                : 0,
            patch.value(7),
            fittedOffset(headerY + panelTop, headerY + panelTop + panelHeight, patch.value(8), sectionHeight));
        headerX = sections.headerX;
        headerY = sections.headerY;
        playerX = sections.playerX;
        playerY = sections.playerY;
        shiftX = sections.shiftX;
        shiftY = sections.shiftY;
        chestOffsetX += shiftX;
        chestOffsetY += shiftY;
        panelTop = playerY - headerY;
        gridX = playerX + (panelWidth - columns * 18 - (maxScroll() > 0 ? 10 : 0)) / 2;
        totalWidth = sections.width;
        totalHeight = sections.height;
        mainFrameWidth = totalWidth;
        if (aeSidePanels != null) {
            totalHeight = Math.max(totalHeight, aeSidePanels.position(mainFrameWidth, headerY + nativeTop));
            totalWidth = aeSidePanels.width(mainFrameWidth);
        }
        nativeClipLeft = nativeLeft;
        nativeClipRight = nativeRight;
        nativeClipTop = nativeTop;
        // Never crop a live native slot. Blank artwork below it may be removed when the player band moves up.
        nativeContentBottom = machineBottom + 2;
        nativeClipBottom = storageGeometry == null
            ? Math.max(nativeContentBottom, Math.min(nativeStorageTop, playerY - headerY))
            : storageGeometry.cropBottom;
        // Center the browser or workbench independently of its toolbox and optional upgrade columns.
        // The full width still limits the position so those columns have room when a cell is inserted.
        int centeredWidth = screenClass.equals("appeng.client.gui.implementations.GuiCellWorkbench")
            || AppliedEnergisticsBackground.isInterfaceTerminal(screenClass) ? mainFrameWidth : totalWidth;
        // Offsets are preferences relative to the centered layout. Keep the fitted panel on screen.
        int left = Math
            .max(0, Math.min(Math.max(0, gui.width - totalWidth), (gui.width - centeredWidth) / 2 + patch.value(2)));
        attachedHeight = totalHeight;
        verticalOffset = patch.value(3);
        attachedTop = NativeScreenMargins.top(gui.height, attachedHeight, verticalOffset, topMargin, bottomMargin);
        for (Object entry : access.dynamicinventory$buttons()) {
            GuiButton button = (GuiButton) entry;
            if (!isNativeButton(button)) continue;
            buttons.put(button, new int[] { button.xPosition - oldLeft, button.yPosition - oldTop });
        }
        access.dynamicinventory$bounds(totalWidth, totalHeight, left, attachedTop);
        position();
        if (dev.gilbe.dynamicinventory.compat.NativePanelHosts.supports(gui.inventorySlots, gui.getClass())) {
            Rect machine = defaultMachine(left, attachedTop);
            List<Rect> auxiliary = new ArrayList<>();
            if (aeSidePanels != null) auxiliary.addAll(aeSidePanels.bounds(left, attachedTop));
            if (gui instanceof ConduitLayout conduitLayout) auxiliary
                .add(conduitLayout.dynamicinventory$tabBounds(left + headerX, attachedTop + headerY, nativeWidth));
            if (tabPadding > 0) auxiliary.add(
                new Rect(
                    machine.x,
                    machine.y - InventoryTabsCompatibility.TAB_HEIGHT,
                    machine.width,
                    InventoryTabsCompatibility.TAB_HEIGHT));
            floating = new DetachedChestPanel(
                gui,
                machine,
                new InventoryPanelLayout.Rect(left + playerX, attachedTop + playerY, panelWidth, panelHeight),
                frameStyle,
                borderWidth,
                frameCrop,
                cornerCrop,
                auxiliary);
            if (!updateModeOrigin()) position();
        }
    }

    /** Fit the group once per mode change, before vanilla captures its drawing and hit-test origin. */
    public boolean updateModeOrigin() {
        if (floating == null || detachedOrigin == floating.detached()) return false;
        detachedOrigin = floating.detached();
        int shift = 0;
        if (detachedOrigin) {
            Rect viewport = InventoryPanelLayout.panelViewport(gui.width, gui.height);
            Rect base = defaultMachine(access.dynamicinventory$left(), attachedTop);
            int saved = PlayerPanelProfiles.savedVerticalOffset(floating.key(), base, viewport);
            // An explicitly placed panel can change the group's height. Re-centering it on every
            // open slides the terminal and all inventory panels away from their saved positions.
            shift = saved < 0
                ? floating.detachedVerticalOffset(attachedTop, attachedHeight, verticalOffset, topMargin, bottomMargin)
                : Math.min(saved, Math.max(0, viewport.bottom() - base.bottom()));
        }
        if (shift == originShift) return false;
        floating.translateVertically(shift - originShift);
        originShift = shift;
        access.dynamicinventory$bounds(
            access.dynamicinventory$width(),
            attachedHeight,
            access.dynamicinventory$left(),
            attachedTop + shift);
        position();
        return true;
    }

    /** Section offsets remain editable preferences, but cannot push a fitting section outside the viewport. */
    private static int fittedOffset(int top, int bottom, int requested, int availableHeight) {
        if (bottom - top >= availableHeight) return -top;
        return Math.max(-top, Math.min(availableHeight - bottom, requested));
    }

    public int visibleColumns() {
        return floating != null && floating.detached() ? floating.columns() : columns;
    }

    public int visibleRows() {
        return floating != null && floating.detached() ? floating.rows() : rows;
    }

    /** Absolute origin shared by native controls which draw or handle clicks outside the normal layers. */
    public int nativeHeaderLeft() {
        if (drawingBackground == this || drawingForeground == this) return access.dynamicinventory$left();
        if (floating != null && floating.detached()) return floating.machineBounds().x - nativeClipLeft;
        return access.dynamicinventory$left() + headerX;
    }

    public int nativeHeaderTop() {
        if (drawingBackground == this || drawingForeground == this) return access.dynamicinventory$top();
        if (floating != null && floating.detached()) return floating.machineBounds().y;
        return access.dynamicinventory$top() + headerY;
    }

    public int nativeUiWidth() {
        return nativeWidth;
    }

    public int nativeUiHeight() {
        return nativeHeight;
    }

    /** Use the real viewport, even while background drawing temporarily substitutes native screen dimensions. */
    public int nativeViewportOffsetX() {
        return nativeHeaderLeft() - (viewportWidth - nativeWidth) / 2;
    }

    public int nativeViewportOffsetY() {
        return nativeHeaderTop() - (viewportHeight - nativeHeight) / 2;
    }

    private static boolean isNativeButton(GuiButton button) {
        String name = button.getClass()
            .getName();
        return !name.equals("com.cleanroommc.bogosorter.common.sort.ButtonHandler$SortButton")
            && !name.equals("net.blay09.mods.craftingtweaks.client.GuiTweakButton")
            // NEE computes this live from the currently visible substitution/mode buttons.
            // Restoring an init-time coordinate moved the icon away from its post-draw click target.
            && !name.equals("com.github.vfyjxf.nee.client.gui.widgets.GuiImgButtonEnableCombination");
    }

    /** Some vanilla screens add buttons after initGui; retain each new object's native offset exactly once. */
    public void captureNewNativeButtons() {
        for (GuiButton button : access.dynamicinventory$buttons()) {
            if (isNativeButton(button) && !buttons.containsKey(button)) buttons.put(
                button,
                new int[] { button.xPosition - access.dynamicinventory$left(),
                    button.yPosition - access.dynamicinventory$top() });
        }
        position();
    }

    /** Re-measure native widgets added by a live update, before the next frame captures its origin. */
    public void refreshNativeControls() {
        int left = nativeHeaderLeft(), top = nativeHeaderTop();
        for (GuiButton button : access.dynamicinventory$buttons()) {
            if (isNativeButton(button) && !buttons.containsKey(button))
                buttons.put(button, new int[] { button.xPosition - left, button.yPosition - top });
        }
        access.dynamicinventory$panel(null);
        restore();
        NativeInventoryPanel updated = new NativeInventoryPanel(gui);
        access.dynamicinventory$panel(updated);
        updated.scroll = Math.min(scroll, updated.maxScroll());
        updated.position();
    }

    public boolean hasAttachedChest() {
        return attachedChest != null;
    }

    public boolean hasSeparateSidePanels() {
        return aeSidePanels != null;
    }

    public boolean hasEditableWidgets(int field) {
        for (GuiButton button : buttons.keySet()) if (widgetField(button) == (field & ~1)) return true;
        return false;
    }

    private int widgetField(GuiButton button) {
        if (gui instanceof dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsBrowserAccess browser
            && browser.dynamicinventory$isPinWidget(button)) return 24;
        return AppliedEnergisticsWidgets.offsetField(
            gui.getClass()
                .getName(),
            button.getClass()
                .getName());
    }

    public void positionMovingButtons(GuiButton[] moving) {
        for (GuiButton button : moving) if (button != null) {
            int field = widgetField(button);
            if (field >= 20) {
                button.xPosition += widgetOffsets[field - 20];
                button.yPosition += widgetOffsets[field - 19];
            }
        }
    }

    /** Crop only the player's background. Native sections and real slot rendering remain outside this scope. */
    private void playerBackground(Runnable draw, int left, int top, int width, int height) {
        if (playerBackgroundInset == 0) {
            draw.run();
            return;
        }
        int x1 = Math.max(left, left + playerX), x2 = Math.min(left + width, left + playerX + panelWidth);
        int y1 = Math.max(top, top + playerY), y2 = Math.min(top + height, top + playerY + panelHeight);
        int crop = playerBackgroundInset;
        // Disjoint rectangles preserve transparency: no pixel is filled twice. Keep everything
        // outside the player section, then draw only the inset interior of that section.
        int[][] rectangles = { { left, top, left + width, y1 }, { left, y2, left + width, top + height },
            { left, y1, x1, y2 }, { x2, y1, left + width, y2 }, { x1 + crop, y1 + crop, x2 - crop, y2 - crop } };
        drawClipped(draw, rectangles);
    }

    private static void drawClipped(Runnable draw, int[][] rectangles) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();
        java.nio.IntBuffer previous = org.lwjgl.BufferUtils.createIntBuffer(16);
        boolean clipped = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, previous);
        GL11.glPushAttrib(GL11.GL_SCISSOR_BIT);
        try {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            for (int[] rectangle : rectangles) {
                int x = rectangle[0] * scale, y = mc.displayHeight - rectangle[3] * scale;
                int right = rectangle[2] * scale, upper = mc.displayHeight - rectangle[1] * scale;
                if (clipped) {
                    x = Math.max(x, previous.get(0));
                    y = Math.max(y, previous.get(1));
                    right = Math.min(right, previous.get(0) + previous.get(2));
                    upper = Math.min(upper, previous.get(1) + previous.get(3));
                }
                if (right <= x || upper <= y) continue;
                GL11.glScissor(x, y, right - x, upper - y);
                draw.run();
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    /** The header control is a floor, not an offset; expose the measured floor to explain small no-op changes. */
    public int nativeHeaderBoundary() {
        return measuredHeaderBoundary;
    }

    public int sectionGap() {
        return sectionGap;
    }

    public int[] editorSectionBounds(int target) {
        int x = access.dynamicinventory$left(), y = access.dynamicinventory$top();
        if (target == 1) return new int[] { x + playerX, y + playerY, panelWidth, panelHeight };
        if (target == 2) return new int[] { x + headerX + nativeClipLeft, y + headerY + nativeClipTop,
            nativeClipRight - nativeClipLeft, nativeClipBottom - nativeClipTop };
        return new int[] { x, y, access.dynamicinventory$width(), access.dynamicinventory$height() };
    }

    /** Drag coordinates use the same source preferences as the +/- controls. */
    public boolean isPlayerSection(int x, int y) {
        if (floating != null && floating.detached()) return floating.inPlayer(x, y);
        int localX = x - access.dynamicinventory$left(), localY = y - access.dynamicinventory$top();
        return localX >= playerX && localX < playerX + panelWidth
            && localY >= playerY
            && localY < playerY + panelHeight;
    }

    public void restore() {
        if (aeNativeControls != null) aeNativeControls.clear();
        if (floating != null) floating.cancel();
        for (Map.Entry<Slot, int[]> entry : nativePositions.entrySet())
            placeNativeSlot(entry.getKey(), entry.getValue(), 0, 0);
        access.dynamicinventory$bounds(
            nativeWidth,
            nativeHeight,
            (gui.width - nativeWidth) / 2,
            (gui.height - nativeHeight) / 2);
        if (headerOrigins != null) {
            int[] restored = headerOrigins.clone();
            for (int i = 0; i < restored.length; i++)
                restored[i] += i % 2 == 0 ? access.dynamicinventory$left() : access.dynamicinventory$top();
            ((NativeUiAnchors) gui).positionHeaderOrigins(restored);
            if (attachedChest != null) attachedChest.dynamicinventory$positionText(access.dynamicinventory$left());
        }
        for (Map.Entry<GuiButton, int[]> entry : buttons.entrySet()) {
            entry.getKey().xPosition = access.dynamicinventory$left() + entry.getValue()[0];
            entry.getKey().yPosition = access.dynamicinventory$top() + entry.getValue()[1];
        }
        for (Map.Entry<GuiButton, Point> entry : buttonOffsets.entrySet()) {
            ((NativeButtonOffset) entry.getKey()).dynamicinventory$buttonOffset()
                .setLocation(entry.getValue());
            entry.getKey().xPosition = access.dynamicinventory$left() + entry.getValue().x;
            entry.getKey().yPosition = access.dynamicinventory$top() + entry.getValue().y;
        }
        buttonOffsets.clear();
    }

    public int headerOffsetX() {
        return floating != null && floating.detached() ? nativeHeaderLeft() - access.dynamicinventory$left() : headerX;
    }

    public int headerOffsetY() {
        return floating != null && floating.detached() ? nativeHeaderTop() - access.dynamicinventory$top() : headerY;
    }

    public int craftingOffsetX() {
        return chestLayout == null ? headerOffsetX() : gui.inventorySlots.getSlot(1).xDisplayPosition - 30;
    }

    public int craftingOffsetY() {
        return chestLayout == null ? headerOffsetY() : gui.inventorySlots.getSlot(1).yDisplayPosition - 17;
    }

    /** A tall adjacent chest must not reveal the crafting station's obsolete player-slot artwork. */
    public int legacyBackgroundHeight(int height) {
        return Math.min(height, nativeStorageTop);
    }

    /** Crop only the native background sheet; live slots and native widgets retain their own draws. */
    public static int[] clipBackground(int x, int y, int u, int v, int width, int height) {
        NativeInventoryPanel panel = drawingBackground;
        if (panel == null) return null;
        int[] aeSheet = AppliedEnergisticsBackground.clip(
            panel.gui.getClass()
                .getName(),
            panel.access.dynamicinventory$left(),
            panel.access.dynamicinventory$top(),
            panel.nativeWidth,
            panel.nativeHeight,
            panel.nativeStorageTop,
            panel.frameStyle != 0 ? Math.max(4, panel.layout.getBackgroundInset()) : panel.layout.getBackgroundInset(),
            x,
            y,
            u,
            v,
            width,
            height);
        if (aeSheet != null) return aeSheet;
        String screen = panel.gui.getClass()
            .getName();
        int originLeft = panel.access.dynamicinventory$left(), originTop = panel.access.dynamicinventory$top();
        if (y == originTop && u == 0 && v == 0) {
            // The capacitor equipment strip and the Inventory Panel's fuel gauge are separate draws.
            // Keep them and crop only the large sheet that contains the old player grid.
            if (screen.equals("crazypants.enderio.machine.capbank.GuiCapBank") && x == originLeft && width == 197)
                return height > 83 ? new int[] { x, y, u, v, width, 83 } : null;
            if (screen.equals("crazypants.enderio.machine.invpanel.GuiInventoryPanel") && x == originLeft + 24
                && width == 232) return height > 120 ? new int[] { x, y, u, v, width, 120 } : null;
        }
        if (x != panel.access.dynamicinventory$left() || width != panel.nativeWidth) return null;
        if (y < originTop) return null;
        // The attached layout always has one shared lower frame. Remove the native crafting sheet's
        // outer bevel while retaining its slot artwork.
        int inset = panel.frameStyle != 0 ? Math.max(4, panel.layout.getBackgroundInset())
            : panel.layout.getBackgroundInset();
        int topInset = y == originTop ? inset : 0;
        if (y == originTop && u == 0
            && v == 0
            && screen.equals("com.brandon3055.draconicevolution.client.gui.GUIWeatherController")) {
            // Some packs draw the native top bevel at y=9 rather than the top of the sheet.
            topInset = Math.max(topInset, 13);
        }
        int backgroundBottom = panel.storageGeometry == null ? panel.nativeStorageTop
            : panel.storageGeometry.cropBottom;
        int clippedHeight = Math.min(height, Math.max(0, originTop + backgroundBottom - y));
        if (inset == 0 && clippedHeight == height) return null;
        return new int[] { x + inset, y + topInset, u + inset, v + topInset, width - inset * 2,
            clippedHeight - topInset };
    }

    private int storageCount() {
        return region.getOrdinarySlotCount() - 9
            - dev.gilbe.dynamicinventory.inventory.HotbarBanks.reserved(region.inventory);
    }

    public int maxScroll() {
        if (floating != null && floating.detached()) return floating.maxScroll();
        return Math.max(0, (storageCount() + columns - 1) / columns - rows);
    }

    public void scroll(int delta) {
        if (Minecraft.getMinecraft().thePlayer.inventory.getItemStack() != null) return;
        if (floating != null && floating.detached()) {
            floating.scroll(delta);
            return;
        }
        scroll = Math.max(0, Math.min(maxScroll(), scroll + delta));
        position();
    }

    public boolean inPanel(int x, int y) {
        return isPlayerSection(x, y);
    }

    public boolean scrollbar(int x, int y) {
        if (floating != null && floating.detached()) return false;
        int left = access.dynamicinventory$left();
        int top = access.dynamicinventory$top() + headerY + panelTop + 14;
        int barX = left + gridX + columns * 18 + 2;
        if (maxScroll() == 0 || x < barX || x >= barX + 8 || y < top || y >= top + rows * 18) return false;
        if (Minecraft.getMinecraft().thePlayer.inventory.getItemStack() == null) {
            scroll = Math.max(0, Math.min(maxScroll(), (y - top) * (maxScroll() + 1) / (rows * 18)));
            position();
        }
        return true;
    }

    private Rect defaultMachine(int left, int top) {
        int height = storageGeometry == null ? AppliedEnergisticsBackground.detachedHeaderHeight(
            gui.getClass()
                .getName(),
            nativeHeight,
            nativeStorageTop) : storageGeometry.bottom;
        return new Rect(left + headerX + nativeClipLeft, top + headerY, nativeClipRight - nativeClipLeft, height);
    }

    private boolean detachedAe() {
        return aeNativeControls != null && floating != null && floating.detached();
    }

    private void layoutAePanels() {
        if (aeSidePanels != null) aeSidePanels.position(mainFrameWidth, headerY + nativeClipTop);
        if (aeNativeControls == null) return;
        int left = access.dynamicinventory$left(), top = access.dynamicinventory$top();
        Rect anchor = defaultMachine(left, top);
        List<Rect> sideBounds = aeSidePanels == null ? java.util.Collections.emptyList()
            : aeSidePanels.bounds(left, top);
        if (!detachedAe()) {
            aeNativeControls.clear();
            if (floating != null) floating.nativeBounds(anchor, anchor, sideBounds, false);
            return;
        }
        List<Rect> fixed = floating.bounds();
        Rect hotbars = HotbarBankPanel.bounds(gui);
        if (hotbars != null) fixed.add(hotbars);
        List<AeNativePanelControls.Frame> frames = new ArrayList<>();
        frames.add(new AeNativePanelControls.Frame(AeNativePanelControls.MAIN, anchor));
        if (aeSidePanels != null) aeSidePanels.detachedFrames(frames, left, top);
        aeNativeControls.layout(
            InventoryPanelLayout.panelViewport(gui.width, gui.height),
            frames,
            fixed,
            floating.seamless() ? 0 : 1);
        if (aeSidePanels != null) {
            aeSidePanels.placeDetached(aeNativeControls);
            sideBounds = aeSidePanels.bounds(left, top);
        }
        floating.nativeBounds(
            anchor,
            aeNativeControls.placement(AeNativePanelControls.MAIN)
                .bounds(),
            sideBounds,
            aeNativeControls.dragging());
    }

    public void updateAeDragFrame(int x, int y) {
        if (!detachedAe() || !aeNativeControls.dragging()) return;
        aeNativeControls.updateDragFrame(x, y);
        position();
    }

    public boolean pointerAePanels(int x, int y, int button, boolean down) {
        if (!detachedAe() || !aeNativeControls.pointer(x, y, button, down)) return false;
        position();
        return true;
    }

    private boolean scrollAeToolbox(int x, int y, int direction) {
        if (!detachedAe() || !aeNativeControls.wheel(x, y, direction)) return false;
        position();
        return true;
    }

    public boolean cancelAeDrag() {
        if (!detachedAe() || !aeNativeControls.cancel()) return false;
        position();
        return true;
    }

    public void position() {
        layoutAePanels();
        int offsetX = headerOffsetX(), offsetY = headerOffsetY();
        int originX = access.dynamicinventory$left() + offsetX, originY = access.dynamicinventory$top() + offsetY;
        if (headerOrigins != null) {
            int[] translated = headerOrigins.clone();
            for (int i = 0; i < translated.length; i++) translated[i] += i % 2 == 0 ? originX : originY;
            if (chestLayout != null) {
                // Crafting/description use the normal header translation. Chest, border and slider
                // share the independent top-pane translation, retaining their native relative offsets.
                for (int index : new int[] { 2, 6, 8 }) {
                    translated[index] += chestOffsetX - headerX;
                    translated[index + 1] += chestOffsetY - headerY;
                }
                translated[4] = access.dynamicinventory$left() + chestLayout.descriptionX + shiftX;
                translated[5] = access.dynamicinventory$top() + chestLayout.descriptionY + shiftY;
            }
            ((NativeUiAnchors) gui).positionHeaderOrigins(translated);
            if (attachedChest != null)
                attachedChest.dynamicinventory$positionText(access.dynamicinventory$left() + headerX);
        }
        positionMachineSlots();
        if (floating != null && floating.detached()) floating.position();
        else {
            int storageCell = 0;
            for (int logical = 0; logical < region.getOrdinarySlotCount(); logical++) {
                Slot slot = gui.inventorySlots.getSlot(region.id(logical));
                if (logical < 9) {
                    slot.xDisplayPosition = playerX + (panelWidth - 162) / 2 + logical * 18;
                    slot.yDisplayPosition = headerY + panelTop + 18 + rows * 18;
                } else {
                    if (dev.gilbe.dynamicinventory.inventory.HotbarBanks
                        .isReserved(region.inventory, slot.getSlotIndex())) {
                        slot.xDisplayPosition = slot.yDisplayPosition = -10000;
                        continue;
                    }
                    int cell = storageCell++;
                    int row = cell / columns - scroll;
                    int inset = InventoryViewSettings.centerLastRow
                        ? InventoryPanelLayout.rowOffset(cell, storageCount(), columns)
                        : 0;
                    slot.xDisplayPosition = row >= 0 && row < rows ? gridX + inset + cell % columns * 18 : -10000;
                    slot.yDisplayPosition = row >= 0 && row < rows ? headerY + panelTop + 14 + row * 18 : -10000;
                }
            }
        }
        for (Map.Entry<GuiButton, int[]> entry : buttons.entrySet()) {
            if (movingButtons.contains(entry.getKey())) continue;
            entry.getKey().xPosition = originX + entry.getValue()[0];
            entry.getKey().yPosition = originY + entry.getValue()[1];
            int field = widgetField(entry.getKey());
            if (field >= 20) {
                // Always start from the captured native origin. Previews and repeated draws cannot
                // accumulate offsets; the same GuiButton owns drawing, clicks and AE2 tooltips.
                entry.getKey().xPosition += widgetOffsets[field - 20];
                entry.getKey().yPosition += widgetOffsets[field - 19];
            }
        }
        // Tabs belong to the visible frame, not the old 176px header centered inside a wider frame.
        dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsWirelessWidgets.position(
            gui,
            originX,
            originY,
            originY + AppliedEnergisticsBackground.headerBottom(
                gui.getClass()
                    .getName(),
                nativeHeight,
                nativeStorageTop));
        boolean detachedTabs = tabPadding > 0 && floating != null && floating.detached();
        InventoryTabsCompatibility.positionTabs(
            access.dynamicinventory$buttons(),
            detachedTabs ? floating.machineBounds().x : access.dynamicinventory$left(),
            detachedTabs ? floating.machineBounds().y : access.dynamicinventory$top() + tabPadding);
        int tweak = 0;
        int[] craftingOrigin = null;
        for (Slot slot : machineSlots) if (slot.getClass()
            .getName()
            .equals("appeng.container.slot.SlotCraftingMatrix") && slot.getSlotIndex() == 0) {
                craftingOrigin = new int[] { slot.xDisplayPosition, slot.yDisplayPosition };
                break;
            }
        if (craftingOrigin == null
            && gui instanceof dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsBrowserAccess browser) {
            int[] origin = browser.dynamicinventory$virtualCraftingOrigin();
            if (origin != null) craftingOrigin = new int[] { offsetX + origin[0], offsetY + origin[1] };
        }
        if (craftingOrigin == null) craftingOrigin = new int[] { gui.inventorySlots.getSlot(1).xDisplayPosition,
            gui.inventorySlots.getSlot(1).yDisplayPosition };
        for (GuiButton button : access.dynamicinventory$buttons()) {
            if (!button.getClass()
                .getName()
                .equals("net.blay09.mods.craftingtweaks.client.GuiTweakButton")) continue;
            // Anchor to the actual grid, not the old GUI edge. This also follows editor section movement.
            button.xPosition = access.dynamicinventory$left() + craftingOrigin[0] - 22;
            button.yPosition = access.dynamicinventory$top() + craftingOrigin[1] - 1 + tweak++ * 18;
            if (button instanceof NativeButtonOffset) {
                Point offset = ((NativeButtonOffset) button).dynamicinventory$buttonOffset();
                // CT may add buttons after panel construction, then recomputes x/y from this Point every draw.
                if (!buttonOffsets.containsKey(button)) buttonOffsets.put(button, new Point(offset));
                offset.setLocation(
                    button.xPosition - access.dynamicinventory$left(),
                    button.yPosition - access.dynamicinventory$top());
            }
        }
    }

    public void background(Runnable nativeDraw) {
        boolean autoCrafter = dev.gilbe.dynamicinventory.compat.AvaritiaddonsCompatibility.AUTO_CRAFTER_GUI.equals(
            gui.getClass()
                .getName());
        Runnable draw = autoCrafter ? () -> drawAutoCrafterBackground(nativeDraw) : nativeDraw;
        if (floating != null && floating.detached()) {
            boolean aeGui = AppliedEnergisticsBackground.isAeGui(
                gui.getClass()
                    .getName());
            floating.background(
                aeGui || nativeSlotArtwork() ? () -> drawDetachedAeBackground(draw) : draw,
                nativeWidth,
                nativeHeight,
                nativeClipLeft,
                storageGeometry == null ? AppliedEnergisticsBackground.headerBottom(
                    gui.getClass()
                        .getName(),
                    nativeHeight,
                    nativeStorageTop) : storageGeometry.cropBottom,
                !aeGui);
            position();
            if (aeSidePanels != null) aeSidePanels.draw(
                access.dynamicinventory$left(),
                access.dynamicinventory$top(),
                floating.seamless() ? NativePanelFrame.SEAMLESS : frameStyle,
                borderWidth,
                frameCrop,
                cornerCrop);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        int outerWidth = access.dynamicinventory$width(), fullHeight = access.dynamicinventory$height();
        int fullWidth = aeSidePanels == null ? outerWidth : mainFrameWidth;
        int left = access.dynamicinventory$left(), top = access.dynamicinventory$top();
        frameLeft = left;
        frameTop = top;
        position();
        // Native textures frequently calculate their origin directly from screen dimensions.
        // Give them their original dimensions and an equivalent virtual viewport for this draw only.
        int screenWidth = gui.width, screenHeight = gui.height;
        ScaledResolution scaled = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int factor = scaled.getScaleFactor();
        // Scissor cropping also works for Tessellator/custom-drawn frames such as Avaritiaddons.
        // The old drawTexturedModalRect hook alone could never affect those frames.
        int inset = chestLayout == null
            ? (frameStyle == 0 ? layout.getBackgroundInset() : Math.max(4, layout.getBackgroundInset()))
            : 0;
        int clipLeft = chestLayout == null && inset > 0 ? left + headerX + nativeClipLeft + inset : left;
        int clipTop = chestLayout == null ? top + headerY + nativeClipTop + inset : top;
        int clipRight = chestLayout == null && (inset > 0 || aeSidePanels != null) ? left + headerX
            + (aeSidePanels == null ? nativeClipRight - inset
                : AppliedEnergisticsBackground.mainContentRight(
                    gui.getClass()
                        .getName(),
                    inset))
            : left + fullWidth;
        int clipBottom = chestLayout == null
            ? top + headerY
                + (storageGeometry == null ? Math.max(nativeContentBottom, nativeClipBottom - inset) : nativeClipBottom)
            : top + fullHeight;
        // The native sheet stops at the old player-grid boundary. Do not leave an unfilled
        // extra pixel beneath it when slot-margin measurements extend beyond that texture.
        if (aeSidePanels != null) clipBottom = Math.min(clipBottom, top + headerY + nativeStorageTop);
        int reviewedBottom = AppliedEnergisticsBackground.headerBottom(
            gui.getClass()
                .getName(),
            nativeHeight,
            nativeStorageTop);
        if (reviewedBottom != nativeStorageTop) clipBottom = Math.min(clipBottom, top + headerY + reviewedBottom);
        final int nativeBottom = clipBottom;
        playerBackground(() -> {
            if (chestLayout != null) {
                int lowerTop = Math.min(chestLayout.lowerY + shiftY, playerY);
                if (frameStyle == 0)
                    attachedChest.dynamicinventory$drawFrame(left, top + lowerTop, fullWidth, fullHeight - lowerTop);
                else NativePanelFrame.draw(
                    left,
                    top + lowerTop,
                    fullWidth,
                    fullHeight - lowerTop,
                    frameStyle,
                    borderWidth,
                    frameCrop,
                    cornerCrop,
                    null);
            } else if (frameStyle != 0 || aeSidePanels != null) {
                NativePanelFrame.draw(
                    left,
                    top + tabPadding,
                    fullWidth,
                    fullHeight - tabPadding,
                    frameStyle == 0 ? 2 : frameStyle,
                    borderWidth,
                    frameCrop,
                    cornerCrop,
                    storageGeometry != null && storageGeometry.fillBackground ? null
                        : new int[] { clipLeft,
                            storageGeometry == null ? clipTop
                                : Math.max(clipTop, top + headerY + storageGeometry.backgroundTop),
                            clipRight, nativeBottom });
            } else NativePanelFrame.draw(left, top + tabPadding, fullWidth, fullHeight - tabPadding, 1, null);
            int browserBottom = gui instanceof dev.gilbe.dynamicinventory.compat.ae2.AppliedEnergisticsBrowserAccess browser
                ? browser.dynamicinventory$browserBottom()
                : Integer.MAX_VALUE;
            if (nativeBottom > (long) top + headerY + browserBottom) drawRect(
                left + headerX + 170,
                top + headerY + browserBottom,
                clipRight,
                nativeBottom,
                InventoryGuiTheme.get().panelFill);
        }, left, top, fullWidth, fullHeight);
        GL11.glPushAttrib(GL11.GL_SCISSOR_BIT);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(
            clipLeft * factor,
            Math.max(0, mc.displayHeight - clipBottom * factor),
            Math.max(0, clipRight - clipLeft) * factor,
            Math.max(0, clipBottom - clipTop) * factor);
        NativeInventoryPanel previousBackground = drawingBackground;
        try {
            access.dynamicinventory$bounds(nativeWidth, nativeHeight, left + headerX, top + headerY);
            boolean aeGui = AppliedEnergisticsBackground.isAeGui(
                gui.getClass()
                    .getName());
            if (!aeGui) {
                gui.width = 2 * (left + headerX) + nativeWidth;
                gui.height = 2 * (top + headerY) + nativeHeight;
            }
            // Tinkers recomputes chest slots only while scrolling. Give its draw native coordinates
            // even for a complete chest, so the translated positions cannot accumulate each frame.
            int extraChestX = chestOffsetX - headerX, extraChestY = chestOffsetY - headerY;
            for (Slot slot : chestSlots) {
                int[] origin = nativePositions.get(slot);
                slot.xDisplayPosition = origin[0] + extraChestX;
                slot.yDisplayPosition = origin[1] + extraChestY;
            }
            drawingBackground = this;
            if (aeGui || nativeSlotArtwork()) {
                // AE2 draws optional/ghost-slot artwork from the actual Slot coordinates. During
                // its native draw the origin already includes headerX/Y; avoid applying them twice.
                // position() restores all real slots before items and click handling are processed.
                for (Slot slot : machineSlots) placeNativeSlot(slot, nativePositions.get(slot), 0, 0);
            }
            draw.run();
            captureEnderIoDrawChanges();
            // Tinkers updates its attached-chest viewport during drawing. Preserve those native coordinates.
            for (Slot slot : chestSlots) {
                int[] origin = nativePositions.get(slot);
                origin[0] = slot.xDisplayPosition - extraChestX;
                origin[1] = slot.yDisplayPosition - extraChestY;
            }
        } finally {
            drawingBackground = previousBackground;
            gui.width = screenWidth;
            gui.height = screenHeight;
            access.dynamicinventory$bounds(outerWidth, fullHeight, left, top);
            GL11.glPopAttrib();
        }
        position();
        if (aeSidePanels != null) aeSidePanels.draw(left, top, frameStyle, borderWidth, frameCrop, cornerCrop);
        if (PackCompatibility.enabled()) PackClientCompatibility.positionSortButtons(
            access.dynamicinventory$buttons(),
            left,
            top,
            playerX + panelWidth - 46,
            headerY + panelTop + 2,
            true);
        if (PackCompatibility.enabled() && chestLayout != null) PackClientCompatibility.positionChestSortButtons(
            access.dynamicinventory$buttons(),
            left,
            top,
            chestLayout.chestX + attachedChest.dynamicinventory$chestWidth() - 28,
            2);
        if (PackCompatibility.enabled() && chestLayout == null && nativeSectionMoved)
            PackClientCompatibility.positionMovedNativeSortButtons(access.dynamicinventory$buttons(), left, top);
        int panelY = top + headerY + panelTop;
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(TEXTURE);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            ResourceSlotGrid.draw(playerSlots, left, top);
        } finally {
            GL11.glPopAttrib();
        }
        if (maxScroll() > 0) {
            int x = left + gridX + columns * 18 + 2, y = panelY + 14;
            int track = rows * 18, thumb = Math.max(10, track * rows / ((storageCount() + columns - 1) / columns));
            int offset = (track - thumb) * scroll / maxScroll();
            drawRect(x, y, x + 8, y + track, InventoryGuiTheme.get().scrollTrack);
            drawRect(x + 1, y + offset, x + 7, y + offset + thumb, InventoryGuiTheme.get().scrollThumb);
        }
    }

    private void drawAutoCrafterBackground(Runnable draw) {
        int left = access.dynamicinventory$left(), top = access.dynamicinventory$top();
        // The crafting output protrudes below the right of the recipe grid. The lower left is the old player grid.
        drawClipped(
            draw,
            new int[][] { { left, top, left + nativeWidth, top + 183 },
                { left + 176, top + 183, left + nativeWidth, top + 215 } });
    }

    private void positionMachineSlots() {
        int offsetX = headerOffsetX(), offsetY = headerOffsetY();
        for (Slot slot : machineSlots) {
            boolean chest = chestLayout != null && attachedChest.dynamicinventory$isChestSlot(slot);
            placeNativeSlot(
                slot,
                nativePositions.get(slot),
                chest ? chestOffsetX : offsetX,
                chest ? chestOffsetY : offsetY);
        }
        if (aeSidePanels != null)
            aeSidePanels.positionSlots(access.dynamicinventory$left(), access.dynamicinventory$top());
    }

    private static boolean isAePatternResult(Slot slot) {
        return slot.getClass()
            .getName()
            .equals("appeng.container.slot.SlotPatternTerm");
    }

    private static boolean isParkedAeSlot(Slot slot, int[] origin) {
        if (!slot.getClass()
            .getName()
            .equals("appeng.container.slot.SlotInaccessible")) return false;
        // AE2 parks the return-tab icon at y=-9000. Standalone WCT starts its placeholders at
        // (-1000, -1000) and shifts their Y with the terminal rows, so use their fixed coordinates.
        var nativeSlot = (appeng.container.slot.AppEngSlot) slot;
        return origin[1] <= -9000 || nativeSlot.getX() <= -1000 && nativeSlot.getY() <= -1000;
    }

    private static int[] captureNativePosition(Slot slot) {
        // Recipe import can switch modes after initGui. AE2's offscreen X is a visibility flag,
        // while the slot's fixed X and the GUI's current row-dependent Y describe its geometry.
        int x = isAePatternResult(slot) ? ((appeng.container.slot.AppEngSlot) slot).getX() : slot.xDisplayPosition;
        return new int[] { x, slot.yDisplayPosition };
    }

    private static void placeNativeSlot(Slot slot, int[] origin, int dx, int dy) {
        if (isParkedAeSlot(slot, origin)) {
            slot.xDisplayPosition = origin[0];
            slot.yDisplayPosition = origin[1];
            return;
        }
        slot.xDisplayPosition = isAePatternResult(slot) && !slot.func_111238_b() ? -9000 : origin[0] + dx;
        slot.yDisplayPosition = origin[1] + dy;
    }

    private boolean nativeSlotArtwork() {
        String name = gui.getClass()
            .getName();
        return name.equals("com.rwtema.extrautils.dynamicgui.DynamicGui")
            || name.equals("com.rwtema.extrautils.tileentity.enderconstructor.DynamicGuiEnderConstructor")
            || name.startsWith("crazypants.enderio.");
    }

    /** Accept fresh native viewport coordinates after the owning UI scrolls its machine slots. */
    public void refreshNativeMachinePositions() {
        refreshNativeMachinePositions(0, region.nativeSlotCount);
    }

    public void refreshNativeMachinePositions(int start, int end) {
        for (Slot slot : machineSlots) if (slot.slotNumber >= start && slot.slotNumber < end)
            nativePositions.put(slot, captureNativePosition(slot));
        positionMachineSlots();
    }

    /**
     * AE2's optional-slot artwork reads slot coordinates during native drawing. Keep the native
     * origin and clipping hooks active, then restore real displayed coordinates before item rendering.
     */
    private void drawDetachedAeBackground(Runnable nativeDraw) {
        NativeInventoryPanel previous = drawingBackground;
        for (Slot slot : machineSlots) placeNativeSlot(slot, nativePositions.get(slot), 0, 0);
        drawingBackground = this;
        try {
            nativeDraw.run();
        } finally {
            captureEnderIoDrawChanges();
            drawingBackground = previous;
            positionMachineSlots();
        }
    }

    private void captureEnderIoDrawChanges() {
        if (gui.getClass()
            .getName()
            .equals("crazypants.enderio.machine.spawner.GuiPoweredSpawner"))
            for (Slot slot : machineSlots) nativePositions.put(slot, captureNativePosition(slot));
    }

    public void foreground(Runnable nativeDraw, int mouseX, int mouseY) {
        int w = access.dynamicinventory$width(), h = access.dynamicinventory$height();
        int x = access.dynamicinventory$left(), y = access.dynamicinventory$top();
        GL11.glPushMatrix();
        NativeInventoryPanel previousForeground = drawingForeground;
        int hx = headerOffsetX(), hy = headerOffsetY();
        try {
            drawingForeground = this;
            GL11.glTranslatef(hx, hy, 0);
            access.dynamicinventory$bounds(nativeWidth, nativeHeight, x + hx, y + hy);
            nativeDraw.run();
        } finally {
            drawingForeground = previousForeground;
            access.dynamicinventory$bounds(w, h, x, y);
            GL11.glPopMatrix();
        }
        if (chestLayout != null
            || (hasBackpackCaption() || hasEnderIoBackgroundCaption()) && (floating == null || !floating.detached()))
            Minecraft.getMinecraft().fontRenderer.drawString(
                net.minecraft.client.resources.I18n.format("container.inventory"),
                playerX + (chestLayout != null || floating == null ? 8 : 24),
                playerY + 4,
                InventoryGuiTheme.get().label);
        if (floating != null) {
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(-x, -y, 0);
                floating.drawControl();
                if (detachedAe()) aeNativeControls.draw(mouseX, mouseY);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private boolean hasBackpackCaption() {
        String screen = gui.getClass()
            .getName();
        return screen.equals("de.eydamos.backpack.gui.GuiBackpack")
            || screen.equals("de.eydamos.backpack.gui.GuiWorkbenchBackpack");
    }

    public static int nativeTitleColor(int x, int y, int color) {
        NativeInventoryPanel panel = drawingForeground;
        if (panel != null && x == 8
            && y == 6
            && panel.gui.getClass()
                .getName()
                .equals("ganymedes01.etfuturum.client.gui.inventory.GuiBarrel"))
            return InventoryGuiTheme.get().label;
        return color;
    }

    /** Move only the native player-inventory caption, leaving all machine/chest text in its native section. */
    public static int[] playerLabel(String text, int x, int y) {
        if (drawingBackground != null && drawingBackground.hasEnderIoBackgroundCaption()
            && net.minecraft.client.resources.I18n.format("container.inventory")
                .equals(text))
            return x == -10000 && y == -10000 ? null : new int[] { -10000, -10000 };
        NativeInventoryPanel panel = drawingForeground;
        if (panel != null && panel.floating != null
            && panel.floating.detached()
            && net.minecraft.client.resources.I18n.format("container.inventory")
                .equals(text)) {
            return x == -10000 && y == -10000 ? null : new int[] { -10000, -10000 };
        }
        if (panel == null || panel.chestLayout != null
            || y < panel.nativeStorageTop - 16
            || y > panel.nativeStorageTop + 14
            || !net.minecraft.client.resources.I18n.format("container.inventory")
                .equals(text))
            return null;
        int labelInset = panel.floating == null ? 8 : 24;
        // Attached captions need the same clearance for the Pins control as detached headings.
        if (panel.floating != null && PackCompatibility.aePinnedPanel()) labelInset += 13;
        int targetX = panel.playerX + labelInset - panel.headerX;
        int targetY = panel.playerY + 4 - panel.headerY;
        return targetX == x && targetY == y ? null : new int[] { targetX, targetY };
    }

    private boolean hasEnderIoBackgroundCaption() {
        String name = gui.getClass()
            .getName();
        return name.equals("crazypants.enderio.machine.vacuum.GuiVacuumChest")
            || name.equals("crazypants.enderio.machine.invpanel.GuiInventoryPanel");
    }

}
