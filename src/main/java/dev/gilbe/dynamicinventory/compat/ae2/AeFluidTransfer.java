package dev.gilbe.dynamicinventory.compat.ae2;

import net.minecraft.entity.player.EntityPlayerMP;

import appeng.api.config.Actionable;
import appeng.api.config.SecurityPermissions;
import appeng.api.networking.security.ISecurityGrid;
import appeng.api.networking.security.PlayerSource;
import appeng.container.implementations.ContainerMEMonitorable;
import appeng.helpers.WirelessTerminalGuiObject;
import appeng.util.Platform;
import appeng.util.item.AEFluidStack;
import appeng.util.item.AEFluidStackType;
import dev.gilbe.dynamicinventory.inventory.PlayerFluidSlots;
import dev.gilbe.dynamicinventory.mixins.appliedenergistics2.AeFluidMonitorAccess;
import dev.gilbe.dynamicinventory.network.FluidSlotSync.Source;

/** Transfer fluids through the open terminal's own powered storage. */
public final class AeFluidTransfer {

    private AeFluidTransfer() {}

    public static boolean pull(EntityPlayerMP player, int cell, Source request) {
        return transfer(player, cell, request);
    }

    public static boolean push(EntityPlayerMP player, int cell) {
        return transfer(player, cell, null);
    }

    private static boolean transfer(EntityPlayerMP player, int cell, Source request) {
        if (!(player.openContainer instanceof ContainerMEMonitorable terminal)
            || !(terminal.getActionSource() instanceof PlayerSource source)
            || source.player != player
            || source.via == null
            || terminal.getPowerSource() == null
            || terminal.getTarget() instanceof WirelessTerminalGuiObject wireless && !wireless.rangeCheck())
            return false;
        var node = source.via.getActionableNode();
        var grid = node == null ? null : node.getGrid();
        ISecurityGrid security = grid == null ? null : grid.getCache(ISecurityGrid.class);
        if (security == null || !security
            .hasPermission(player, request == null ? SecurityPermissions.INJECT : SecurityPermissions.EXTRACT))
            return false;
        var access = (AeFluidMonitorAccess) terminal;
        // A deposit names a fluid in the player panel, independently of what the terminal displays.
        var monitor = request == null ? access.dynamicinventory$monitor(AEFluidStackType.FLUID_STACK_TYPE)
            : access.dynamicinventory$filteredMonitor(AEFluidStackType.FLUID_STACK_TYPE);
        if (monitor == null) return false;
        if (request == null) return PlayerFluidSlots.push(player, cell, (offered, execute) -> {
            int amount = offered.amount;
            var remaining = Platform.poweredInsert(
                terminal.getPowerSource(),
                monitor,
                AEFluidStack.create(offered),
                source,
                execute ? Actionable.MODULATE : Actionable.SIMULATE);
            return remaining == null ? amount : (int) (amount - remaining.getStackSize());
        });
        var fluid = AEFluidStack.create(request.fluid());
        return PlayerFluidSlots.pull(player, cell, request.fluid(), (amount, execute) -> {
            var extracted = Platform.poweredExtraction(
                terminal.getPowerSource(),
                monitor,
                fluid.copy()
                    .setStackSize(amount),
                source,
                execute ? Actionable.MODULATE : Actionable.SIMULATE);
            return extracted == null ? null : extracted.getFluidStack();
        });
    }
}
