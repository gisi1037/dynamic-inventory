package dev.gilbe.dynamicinventory.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.screen.ModularContainer;
import com.cleanroommc.modularui.value.sync.FluidSlotSyncHandler;
import com.github.bsideup.jabel.Desugar;
import com.gtnewhorizons.modularui.common.internal.wrapper.ModularUIContainer;
import com.gtnewhorizons.modularui.common.widget.FluidSlotWidget;

import dev.gilbe.dynamicinventory.compat.mui1.Mui1FluidTankAccess;
import dev.gilbe.dynamicinventory.inventory.PlayerFluidSlots;
import dev.gilbe.dynamicinventory.inventory.PlayerFluidSlots.Fill;
import dev.gilbe.dynamicinventory.mixins.modularui2.Mui2FluidTargetAccess;
import dev.gilbe.dynamicinventory.network.FluidSlotSync.Source;

/** Resolve native widget identities against the live server window. */
public final class ModularFluidTransfer {

    private ModularFluidTransfer() {}

    public static boolean pull(EntityPlayerMP player, int cell, Source request) {
        return request.panel()
            .isEmpty() ? PackCompatibility.supports("modularui") && Mui1.pull(player, cell, request)
                : PackCompatibility.supports("modularui2") && Mui2.pull(player, cell, request);
    }

    public static boolean push(EntityPlayerMP player, int cell) {
        FluidStack fluid = PlayerFluidSlots.fluid(PlayerFluidSlots.saved(player), cell);
        if (fluid == null) return false;
        List<Tank> tanks = new ArrayList<>();
        if (PackCompatibility.supports("modularui2")) Mui2.findTargets(player, tanks);
        if (PackCompatibility.supports("modularui")) Mui1.findTargets(player, tanks);
        for (boolean empty : new boolean[] { false, true }) {
            for (Tank tank : tanks) {
                boolean vacant = tank.stored == null || tank.stored.amount <= 0;
                if (empty == vacant && (vacant || fluid.isFluidEqual(tank.stored))
                    && PlayerFluidSlots.push(player, cell, tank.fill)) return true;
            }
        }
        return false;
    }

    @Desugar
    private record Tank(FluidStack stored, Fill fill) {}

    private static final class Mui1 {

        static void findTargets(EntityPlayerMP player, List<Tank> tanks) {
            if (!(player.openContainer instanceof ModularUIContainer container)) return;
            for (var widget : container.getContext()
                .getMainWindow().syncedWidgets.values()) {
                if (widget instanceof FluidSlotWidget slot && slot.isInitialised()
                    && slot.isEnabled()
                    && slot.canFillSlot()
                    && !slot.isPhantom()) {
                    tanks.add(new Tank(slot.getContent(), ((Mui1FluidTankAccess) slot)::dynamicinventory$fillTank));
                }
            }
        }

        static boolean pull(EntityPlayerMP player, int cell, Source request) {
            if (!(player.openContainer instanceof ModularUIContainer container) || !request.widget()
                .matches("[0-9]{1,9}")) return false;
            try {
                var widget = container.getContext()
                    .getMainWindow()
                    .getSyncedWidget(Integer.parseInt(request.widget()));
                return widget instanceof FluidSlotWidget slot && slot.isInitialised()
                    && slot.isEnabled()
                    && slot.canDrainSlot()
                    && !slot.isPhantom()
                    && PlayerFluidSlots
                        .pull(player, cell, request.fluid(), ((Mui1FluidTankAccess) slot)::dynamicinventory$drainTank);
            } catch (NoSuchElementException missingWidget) {
                return false;
            }
        }
    }

    private static final class Mui2 {

        static void findTargets(EntityPlayerMP player, List<Tank> tanks) {
            if (!(player.openContainer instanceof ModularContainer container) || container.getSyncManager() == null
                || !(container.getSyncManager()
                    .getMainPSM() instanceof Mui2FluidTargetAccess main))
                return;
            main.dynamicinventory$syncHandlers()
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    if (entry.getValue() instanceof FluidSlotSyncHandler handler && handler.isValid()
                        && handler.canFillSlot()
                        && !handler.isPhantom()) {
                        var tank = handler.getFluidTank();
                        tanks.add(
                            new Tank(
                                tank.getFluid(),
                                (fluid, execute) -> handler.getFilter()
                                    .test(fluid) ? tank.fill(fluid, execute) : 0));
                    }
                });
        }

        static boolean pull(EntityPlayerMP player, int cell, Source request) {
            if (!(player.openContainer instanceof ModularContainer container)) return false;
            var manager = container.getSyncManager();
            if (manager == null || !manager.isOpen(request.panel())
                || !(manager.getSyncHandler(request.panel(), request.widget()) instanceof FluidSlotSyncHandler handler)
                || !handler.canDrainSlot()
                || handler.isPhantom()) return false;
            return PlayerFluidSlots.pull(player, cell, request.fluid(), handler.getFluidTank()::drain);
        }
    }
}
