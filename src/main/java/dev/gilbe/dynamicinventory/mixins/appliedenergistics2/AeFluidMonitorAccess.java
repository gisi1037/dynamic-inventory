package dev.gilbe.dynamicinventory.mixins.appliedenergistics2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import appeng.container.implementations.ContainerMEMonitorable;

@Mixin(value = ContainerMEMonitorable.class, remap = false)
public interface AeFluidMonitorAccess {

    @Invoker("getMonitor")
    <T extends IAEStack<T>> IMEMonitor<T> dynamicinventory$monitor(IAEStackType<T> type);

    @Invoker("getMonitorWithFilter")
    <T extends IAEStack<T>> IMEMonitor<T> dynamicinventory$filteredMonitor(IAEStackType<T> type);
}
