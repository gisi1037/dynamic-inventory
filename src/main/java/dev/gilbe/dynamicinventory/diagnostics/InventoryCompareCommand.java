package dev.gilbe.dynamicinventory.diagnostics;

import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

import dev.gilbe.dynamicinventory.network.ServerInventoryGate;

/** Selects the native or experimental opening path for this connection's next machine window. */
public final class InventoryCompareCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "dinvcompare";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/dinvcompare <original|custom>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        ServerInventoryGate gate = ServerInventoryGate.of(player);
        if (args.length == 0) {
            sendMode(player, gate.usesOriginalExperimentalWindows());
            return;
        }
        if (args.length != 1 || !("original".equals(args[0]) || "custom".equals(args[0])))
            throw new WrongUsageException(getCommandUsage(sender));
        if (player.openContainer != player.inventoryContainer)
            throw new CommandException("Close the current interface before switching inventory paths.");
        if (!gate.allowsInput(player, player.inventoryContainer.windowId))
            throw new CommandException("Wait for inventory synchronization before switching inventory paths.");
        boolean original = "original".equals(args[0]);
        gate.useOriginalExperimentalWindows(original);
        sendMode(player, original);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "original", "custom") : null;
    }

    private static void sendMode(EntityPlayerMP player, boolean original) {
        player.addChatMessage(
            new ChatComponentText(
                "Dynamic Inventory: experimental interfaces will open in " + (original ? "original" : "custom")
                    + " mode for this connection."));
    }
}
