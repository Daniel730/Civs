package org.redcastlemedia.multitallented.civs.commands;

import java.util.HashMap;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.localization.LocaleConstants;
import org.redcastlemedia.multitallented.civs.localization.LocaleManager;
import org.redcastlemedia.multitallented.civs.menus.MenuManager;
import org.redcastlemedia.multitallented.civs.menus.regions.BlueprintsMenu;
import org.redcastlemedia.multitallented.civs.util.Constants;

/** Opens the player's store of blueprints, or puts in it all the ones they carry. */
@CivsCommand(keys = { "blueprints", "plantas" })
public class BlueprintsCommand extends CivCommand {

    @Override
    public boolean runCommand(CommandSender commandSender, Command command, String label, String[] args) {
        if (!(commandSender instanceof Player player)) {
            commandSender.sendMessage(Civs.getPrefix() + "Unable to open menu for non-players");
            return true;
        }
        if (Civs.perm != null && !Civs.perm.has(player, Constants.MENU_PERMISSION)) {
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    LocaleConstants.PERMISSION_DENIED));
            return true;
        }
        if (args.length > 1 && ("store".equalsIgnoreCase(args[1]) || "guardar".equalsIgnoreCase(args[1]))) {
            BlueprintsMenu.storeAll(player);
            return true;
        }
        MenuManager.clearHistory(player.getUniqueId());
        MenuManager.getInstance().openMenu(player, "blueprints", new HashMap<>());
        return true;
    }

    @Override
    public boolean canUseCommand(CommandSender commandSender) {
        return commandSender instanceof Player;
    }
}
