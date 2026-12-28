package dev.gilbe.dynamicinventory.compat;

/** Read before Minecraft and Forge classes are loaded. */
public final class InventoryDebug {

    public static final boolean ORIGINAL_INTERFACES = Boolean.getBoolean("dynamicinventory.debug.originalInterfaces");

    private InventoryDebug() {}
}
