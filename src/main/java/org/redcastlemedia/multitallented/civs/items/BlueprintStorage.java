package org.redcastlemedia.multitallented.civs.items;

import java.util.Map;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.redcastlemedia.multitallented.civs.civilians.Civilian;
import org.redcastlemedia.multitallented.civs.civilians.CivilianManager;

/** The player's own store of blueprints, which opens anywhere: the "blueprints" menu shows it. */
public final class BlueprintStorage {

    private BlueprintStorage() {
    }

    /** Whether the item is the blueprint of a region or a town. Spells and other Civs items are not. */
    public static boolean isBlueprint(ItemStack itemStack) {
        return CVItem.isCivsItem(itemStack) && isBlueprint(CivItem.getFromItemStack(itemStack));
    }

    private static boolean isBlueprint(CivItem civItem) {
        return civItem != null && (civItem.getItemType() == CivItem.ItemType.REGION ||
                civItem.getItemType() == CivItem.ItemType.TOWN);
    }

    /** Adds to the store in memory. The caller saves the civilian. */
    public static void add(Civilian civilian, String processedName, int amount) {
        if (amount > 0) {
            civilian.getStashItems().merge(processedName, amount, Integer::sum);
        }
    }

    /** Moves every blueprint the player carries to the store, and tells how many that was. */
    public static int storeAll(Player player) {
        Civilian civilian = CivilianManager.getInstance().getCivilian(player.getUniqueId());
        Map<String, Integer> stash = civilian.getStashItems();
        Inventory inventory = player.getInventory();
        int stored = 0;
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!isBlueprint(itemStack)) {
                continue;
            }
            stash.merge(CivItem.getFromItemStack(itemStack).getProcessedName(), itemStack.getAmount(), Integer::sum);
            stored += itemStack.getAmount();
            inventory.setItem(i, null);
        }
        if (stored > 0) {
            CivilianManager.getInstance().saveCivilian(civilian);
        }
        return stored;
    }
}
