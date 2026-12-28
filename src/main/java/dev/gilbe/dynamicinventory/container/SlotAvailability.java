package dev.gilbe.dynamicinventory.container;

import net.minecraft.inventory.Slot;

import com.gtnewhorizons.modularui.common.internal.wrapper.BaseSlot;

import appeng.container.slot.AppEngSlot;
import cpw.mods.fml.common.Loader;
import dev.gilbe.dynamicinventory.compat.PackCompatibility;

/** Checks native slot enablement without calling Minecraft's client-only visibility method. */
public interface SlotAvailability {

    boolean dynamicinventory$isEnabled();

    static boolean enabled(Slot slot) {
        if (slot instanceof SlotAvailability nativeSlot) return nativeSlot.dynamicinventory$isEnabled();
        return (!PackCompatibility.supports("modularui") || Mui1.enabled(slot))
            && (!Loader.isModLoaded("appliedenergistics2") || Ae2.enabled(slot));
    }

    final class Mui1 {

        private Mui1() {}

        static boolean enabled(Slot slot) {
            return !(slot instanceof BaseSlot modular) || modular.isEnabled();
        }
    }

    final class Ae2 {

        private Ae2() {}

        static boolean enabled(Slot slot) {
            return !(slot instanceof AppEngSlot ae) || ae.isEnabled();
        }
    }
}
