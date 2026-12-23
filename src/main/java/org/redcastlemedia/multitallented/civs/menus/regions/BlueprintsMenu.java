package org.redcastlemedia.multitallented.civs.menus.regions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.civilians.Civilian;
import org.redcastlemedia.multitallented.civs.civilians.CivilianManager;
import org.redcastlemedia.multitallented.civs.items.BlueprintStorage;
import org.redcastlemedia.multitallented.civs.items.CVItem;
import org.redcastlemedia.multitallented.civs.items.CivItem;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.localization.LocaleManager;
import org.redcastlemedia.multitallented.civs.menus.CivsMenu;
import org.redcastlemedia.multitallented.civs.menus.CustomMenu;
import org.redcastlemedia.multitallented.civs.menus.MenuIcon;
import org.redcastlemedia.multitallented.civs.menus.MenuManager;
import org.redcastlemedia.multitallented.civs.util.Constants;

@CivsMenu(name = "blueprints") @SuppressWarnings("unused")
public class BlueprintsMenu extends CustomMenu {
    private static final String STORE_ALL = "store-all";

    @Override
    public Map<String, Object> createData(Civilian civilian, Map<String, String> params) {
        Map<String, Object> data = new HashMap<>();

        if (params.containsKey(Constants.PAGE)) {
            data.put(Constants.PAGE, Integer.parseInt(params.get(Constants.PAGE)));
        } else {
            data.put(Constants.PAGE, 0);
        }

        Map<String, Integer> stashItems = civilian.getStashItems();
        stashItems.entrySet().removeIf(entry -> {
            CivItem civItem = ItemManager.getInstance().getItemType(entry.getKey());
            return civItem == null || (civItem.getItemType() != CivItem.ItemType.REGION
                    && civItem.getItemType() != CivItem.ItemType.TOWN);
        });
        Map<String, Integer> newItems = ItemManager.getInstance().getNewItems(civilian);
        for (Map.Entry<String, Integer> entry : newItems.entrySet()) {
            String itemName = entry.getKey();
            stashItems.put(itemName, newItems.get(itemName));
        }
        ItemManager.getInstance().enforceMaxItemLimits(civilian);
        CivilianManager.getInstance().saveCivilian(civilian);
        data.put(Constants.ITEMS_IN_VIEW, new HashMap<String, Integer>());
        Map<String, Integer> modifiedStashMap = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : stashItems.entrySet()) {
            CivItem civItem = ItemManager.getInstance().getItemType(entry.getKey());
            if (civItem != null && (civItem.getItemType() == CivItem.ItemType.REGION
                    || civItem.getItemType() == CivItem.ItemType.TOWN)) {
                modifiedStashMap.put(entry.getKey(), entry.getValue());
            }
        }

        data.put("stashItems", modifiedStashMap);
        int maxPage = (int) Math.ceil((double) modifiedStashMap.size() / (double) itemsPerPage.get("blueprints"));
        maxPage = maxPage > 0 ? maxPage - 1 : 0;
        data.put(Constants.MAX_PAGE, maxPage);

        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            if (key.equals(Constants.PAGE) || key.equals(Constants.MAX_PAGE)) {
                continue;
            }
            data.put(key, params.get(key));
        }
        return data;
    }

    @Override @SuppressWarnings("unchecked")
    public void onCloseMenu(Civilian civilian, Inventory inventory) {
        Map<String, Integer> stashItems = civilian.getStashItems();
        Map<String, Integer> itemsInView = (Map<String, Integer>) MenuManager.getData(civilian.getUuid(), Constants.ITEMS_IN_VIEW);
        if (itemsInView == null) {
            Civs.logger.log(Level.SEVERE, "Unable to get data for blueprints! Possible Civ item duplication!");
            return;
        }
        addItemsToStash(inventory, itemsInView, stashItems);
        for (Map.Entry<String, Integer> entry : itemsInView.entrySet()) {
            String name = entry.getKey();
            if (!stashItems.containsKey(name)) {
                stashItems.put(name, itemsInView.get(name));
                continue;
            }
            if (stashItems.get(name) <= itemsInView.get(name)) {
                stashItems.remove(name);
            } else {
                int amount = stashItems.get(name) - itemsInView.get(name);
                stashItems.put(name, amount);
            }
        }
        civilian.setStashItems(stashItems);
        CivilianManager.getInstance().saveCivilian(civilian);
        itemsInView.clear();
    }
    private void addItemsToStash(Inventory inventory,
                                 Map<String, Integer> itemsInView,
                                 Map<String, Integer> stashItems) {
        for (ItemStack is : inventory) {
            if (!CVItem.isCivsItem(is)) {
                continue;
            }
            CivItem civItem = CivItem.getFromItemStack(is);
            if (civItem == null) {
                continue;
            }
            String name = civItem.getProcessedName();
            if (itemsInView.containsKey(name)) {
                addItemFromItemsInView(itemsInView, name, is, stashItems);
            } else {
                if (stashItems.containsKey(name)) {
                    stashItems.put(name, is.getAmount() + stashItems.get(name));
                } else {
                    stashItems.put(name, is.getAmount());
                }
            }
        }
    }

    private void addItemFromItemsInView(Map<String, Integer> itemsInView,
                                        String name,
                                        ItemStack is,
                                        Map<String, Integer> stashItems) {
        if (itemsInView.get(name) >= is.getAmount()) {
            itemsInView.put(name, itemsInView.get(name) - is.getAmount());
        } else {
            if (itemsInView.get(name) < is.getAmount()) {
                int amount = is.getAmount() - itemsInView.get(name);
                if (stashItems.containsKey(name)) {
                    stashItems.put(name, amount + stashItems.get(name));
                } else {
                    stashItems.put(name, amount);
                }
            }
            itemsInView.remove(name);
        }
    }

    @Override @SuppressWarnings("unchecked")
    public ItemStack createItemStack(Civilian civilian, MenuIcon menuIcon, int count) {
        Player player = Bukkit.getPlayer(civilian.getUuid());
        if (player == null) {
            return new ItemStack(Material.AIR);
        }
        if (menuIcon.getKey().equals("blueprints")) {
            Map<String, Integer> stashItems = (Map<String, Integer>) MenuManager.getData(civilian.getUuid(), "stashItems");
            if (stashItems == null || stashItems.isEmpty()) {
                return new ItemStack(Material.AIR);
            }
            int page = (int) MenuManager.getData(civilian.getUuid(), Constants.PAGE);
            int startIndex = page * menuIcon.getIndex().size();
            String[] stashArray = new String[stashItems.size()];
            stashArray = stashItems.keySet().toArray(stashArray);
            if (stashArray.length <= startIndex + count) {
                return new ItemStack(Material.AIR);
            }
            String currentStashItemName = stashArray[startIndex + count];
            CivItem civItem = ItemManager.getInstance().getItemType(currentStashItemName);
            if (civItem == null) {
                civilian.getStashItems().remove(currentStashItemName);
                CivilianManager.getInstance().saveCivilian(civilian);
                return new ItemStack(Material.AIR);
            }
            ItemStack itemStack = civItem.createItemStack(player);
            // what does not fit in one slot stays in the store and shows up as the player takes these out
            int amount = Math.min(civilian.getStashItems().get(currentStashItemName), itemStack.getMaxStackSize());
            itemStack.setAmount(amount);
            Map<String, Integer> itemsInView = (Map<String, Integer>) MenuManager.getData(civilian.getUuid(), Constants.ITEMS_IN_VIEW);
            if (itemsInView == null) {
                return new ItemStack(Material.AIR);
            }
            itemsInView.put(currentStashItemName, amount);
            putActions(civilian, menuIcon, itemStack, count);
            return itemStack;
        }
        return super.createItemStack(civilian, menuIcon, count);
    }

    @Override
    public boolean doActionAndCancel(Civilian civilian, String actionString, ItemStack clickedItem) {
        if ("delete".equals(actionString)) {
            CivItem civItem = CivItem.getFromItemStack(clickedItem);
            if (civItem == null && clickedItem != null && CVItem.isCivsItem(clickedItem)) {
                List<String> lore = CVItem.legacyLore(clickedItem.getItemMeta());
                if (lore != null && lore.size() > 1) {
                    civItem = ItemManager.getInstance().getItemType(
                            org.bukkit.ChatColor.stripColor(lore.get(1)).toLowerCase());
                }
            }
            if (civItem != null) {
                String name = civItem.getProcessedName();
                civilian.getStashItems().remove(name);
                @SuppressWarnings("unchecked")
                Map<String, Integer> itemsInView = (Map<String, Integer>) MenuManager.getData(
                        civilian.getUuid(), Constants.ITEMS_IN_VIEW);
                if (itemsInView != null) {
                    itemsInView.remove(name);
                }
                CivilianManager.getInstance().saveCivilian(civilian);
                MenuManager.getInstance().refreshMenu(civilian);
            }
            return true;
        }
        return super.doActionAndCancel(civilian, actionString, clickedItem);
    }

    @Override
    public void onInventoryClick(InventoryClickEvent event) {
        ItemStack clicked = event.getCurrentItem();
        // these bring an item in without clicking on it, and only blueprints survive in the store
        boolean swap = event.getClick() == ClickType.NUMBER_KEY || event.getClick() == ClickType.SWAP_OFFHAND;
        if (!event.isCancelled() && (swap || clicked != null && clicked.getType() != Material.AIR
                && !BlueprintStorage.isBlueprint(clicked))) {
            event.setCancelled(true);
        }
        if (swap || clicked == null || clicked.getType() == Material.AIR || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Civilian civilian = CivilianManager.getInstance().getCivilian(player.getUniqueId());
        if (event.getClickedInventory() == event.getView().getTopInventory()
                && getActions(civilian, clicked).contains(STORE_ALL)) {
            storeAll(player);
            MenuManager.getInstance().refreshMenu(civilian);
        }
    }

    /** Puts every blueprint the player carries in the store and tells them how many. */
    public static void storeAll(Player player) {
        int stored = BlueprintStorage.storeAll(player);
        player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                stored > 0 ? "blueprints-stored" : "blueprints-none-carried").replace("$1", stored + ""));
    }
}
