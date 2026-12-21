package org.redcastlemedia.multitallented.civs.commands;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.ConfigManager;
import org.redcastlemedia.multitallented.civs.localization.LocaleManager;
import org.redcastlemedia.multitallented.civs.mobs.CustomMobManager;
import org.redcastlemedia.multitallented.civs.util.Constants;

@CivsCommand(keys = { "mob" })
public class MobCommand extends CivCommand {

    @Override
    public boolean runCommand(CommandSender commandSender, Command command, String label, String[] args) {
        if (!ConfigManager.getInstance().isUseCustomMobs()) {
            commandSender.sendMessage(Civs.getPrefix() + "Custom mobs are disabled.");
            return true;
        }
        if (args.length < 2) {
            sendUsage(commandSender);
            return true;
        }
        String sub = args[1].toLowerCase();
        if ("list".equals(sub)) {
            return handleList(commandSender);
        }
        if ("spawn".equals(sub)) {
            return handleSpawn(commandSender, args);
        }
        sendUsage(commandSender);
        return true;
    }

    private boolean handleList(CommandSender sender) {
        List<String> ids = new ArrayList<>(CustomMobManager.getInstance().getMobIds());
        if (ids.isEmpty()) {
            sender.sendMessage(Civs.getPrefix() + translate(sender, "custom-mob-none"));
            return true;
        }
        sender.sendMessage(Civs.getPrefix() + translate(sender, "custom-mob-list-header"));
        ids.sort(String::compareToIgnoreCase);
        for (String mobId : ids) {
            var definition = CustomMobManager.getInstance().getMob(mobId);
            if (definition == null) {
                continue;
            }
            sender.sendMessage(translate(sender, "custom-mob-list-entry")
                    .replace("$1", mobId)
                    .replace("$2", translate(sender, definition.getDisplay()))
                    .replace("$3", definition.getEntityType().name())
                    .replace("$4", String.valueOf((int) definition.getHealth()))
                    .replace("$5", String.valueOf((int) definition.getDamage())));
        }
        return true;
    }

    /**
     * {@code /cv mob spawn <id>} at the player, or {@code /cv mob spawn <id> <world> <x> <y> <z>}
     * from the console or a player (used by quest tooling and admins).
     */
    private boolean handleSpawn(CommandSender sender, String[] args) {
        if (!canSpawn(sender)) {
            sender.sendMessage(Civs.getPrefix() + translate(sender, "no-permission"));
            return true;
        }
        if (args.length < 3) {
            sendUsage(sender);
            return true;
        }
        String mobId = args[2].toLowerCase();
        Location target = resolveSpawnLocation(sender, args);
        if (target == null || target.getWorld() == null) {
            return true;
        }
        LivingEntity spawned = CustomMobManager.getInstance().spawn(mobId, target);
        if (spawned == null) {
            sender.sendMessage(Civs.getPrefix() + translate(sender, "custom-mob-not-found").replace("$1", mobId));
            return true;
        }
        String display = CustomMobManager.getInstance().getMob(mobId).getDisplay();
        Location loc = spawned.getLocation();
        sender.sendMessage(Civs.getPrefix() + translate(sender, "custom-mob-spawned")
                .replace("$1", translate(sender, display))
                .replace("$2", loc.getWorld().getName())
                .replace("$3", String.valueOf(loc.getBlockX()))
                .replace("$4", String.valueOf(loc.getBlockY()))
                .replace("$5", String.valueOf(loc.getBlockZ())));
        return true;
    }

    private Location resolveSpawnLocation(CommandSender sender, String[] args) {
        if (args.length >= 7) {
            World world = Bukkit.getWorld(args[3]);
            if (world == null) {
                sender.sendMessage(Civs.getPrefix() + "Unknown world: " + args[3]);
                return null;
            }
            try {
                return new Location(world, Double.parseDouble(args[4]), Double.parseDouble(args[5]),
                        Double.parseDouble(args[6]));
            } catch (NumberFormatException e) {
                sender.sendMessage(Civs.getPrefix() + "Invalid coordinates.");
                return null;
            }
        }
        if (sender instanceof Player player) {
            return player.getLocation();
        }
        sender.sendMessage(Civs.getPrefix() + "Usage from console: /cv mob spawn <id> <world> <x> <y> <z>");
        return null;
    }

    private String translate(CommandSender sender, String key) {
        if (sender instanceof Player player) {
            return LocaleManager.getInstance().getTranslation(player, key);
        }
        String text = LocaleManager.getInstance().getTranslation(
                ConfigManager.getInstance().getDefaultLanguage(), key);
        return text == null || text.isEmpty() ? key : text;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(Civs.getPrefix() + translate(sender, "custom-mob-usage"));
    }

    private boolean canSpawn(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        return player.isOp() || (Civs.perm != null && Civs.perm.has(player, Constants.ADMIN_PERMISSION));
    }

    @Override
    public boolean canUseCommand(CommandSender commandSender) {
        return true;
    }

    @Override
    public List<String> getWord(CommandSender commandSender, String[] args) {
        if (args.length == 2) {
            List<String> suggestions = new ArrayList<>();
            String prefix = args[1].toLowerCase();
            for (String sub : List.of("spawn", "list")) {
                if (sub.startsWith(prefix)) {
                    suggestions.add(sub);
                }
            }
            return suggestions;
        }
        if (args.length == 3 && "spawn".equalsIgnoreCase(args[1])) {
            List<String> suggestions = new ArrayList<>();
            String prefix = args[2].toLowerCase();
            for (String mobId : CustomMobManager.getInstance().getMobIds()) {
                if (mobId.startsWith(prefix)) {
                    suggestions.add(mobId);
                }
            }
            return suggestions;
        }
        return super.getWord(commandSender, args);
    }
}
