package dev.gilbe.dynamicinventory.mixins.modularui2;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.SyncHandler;

@Mixin(value = PanelSyncManager.class, remap = false)
public interface Mui2FluidTargetAccess {

    @Accessor("syncHandlers")
    Map<String, SyncHandler<?>> dynamicinventory$syncHandlers();
}
