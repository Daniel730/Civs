package org.redcastlemedia.multitallented.civs.commands;

import java.util.List;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.redcastlemedia.multitallented.civs.items.CivItem;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.localization.LocaleManager;
import org.redcastlemedia.multitallented.civs.civilians.Civilian;
import org.redcastlemedia.multitallented.civs.civilians.CivilianManager;
import org.redcastlemedia.multitallented.civs.regions.Region;
import org.redcastlemedia.multitallented.civs.regions.RegionManager;
import org.redcastlemedia.multitallented.civs.util.Constants;
import org.redcastlemedia.multitallented.civs.util.Util;

@CivsCommand(keys = { "sell" }) @SuppressWarnings("unused")
public class SellRegionCommand extends CivCommand {
    @Override
    public boolean runCommand(CommandSender commandSender, Command command, String label, String[] args) {
        if (!(commandSender instanceof Player)) {
            return true;
        }
        Player player = (Player) commandSender;
        Location location = player.getLocation();
        Civilian civilian = CivilianManager.getInstance().getCivilian(player.getUniqueId());
        Region region = RegionManager.getInstance().getRegionAt(location);
        if (region == null) {
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    "stand-in-region").replace("$1", player.getDisplayName()));
            return true;
        }
        if (!permissionToSellRegion(player, region)) {
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    "no-permission"));
            return true;
        }

        if (args.length < 2) {
            setRegionForSale(player, region, -1);
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    "region-sale-cancelled").replace("$1", CivItem.displayNameOf(region.getType(), player)));
            return true;
        }

        double salePrice;
        try {
            salePrice = Double.parseDouble(args[1]);
        } catch (NullPointerException | NumberFormatException exception) {
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    "use-sell-command"));
            return true;
        }
        if (salePrice < 0) {
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    "use-sell-command"));
            return true;
        }

        setRegionForSale(player, region, salePrice);
        commandSender.sendMessage(Civs.getPrefix() +
                LocaleManager.getInstance().getTranslation(player, "region-sale-set")
                .replace("$1", CivItem.displayNameOf(region.getType(), player))
                .replace("$2", Util.getNumberFormat(salePrice, civilian.getLocale())));
        return true;
    }

    @Override
    public boolean canUseCommand(CommandSender commandSender) {
        return commandSender instanceof Player;
    }

    private void setRegionForSale(Player player, Region region, double price) {
        region.setForSale(price);
        RegionManager.getInstance().saveRegion(region);
    }

    private boolean permissionToSellRegion(Player player, Region region) {
        // Dont sell allow sale of a region that has multiple members
        int count = 0;
        for (String role : region.getRawPeople().values()) {
            if (role.contains("member") || role.contains(Constants.OWNER)) {
                count++;
            }
        }
        if (!region.getRawPeople().containsKey(player.getUniqueId())
                || count != 1) {
            return false;
        }
        return true;
    }

    @Override
    public List<String> getWord(CommandSender commandSender, String[] args) {
        if (args.length == 2) {
            return getListOfAmounts();
        }
        return super.getWord(commandSender, args);
    }
}
