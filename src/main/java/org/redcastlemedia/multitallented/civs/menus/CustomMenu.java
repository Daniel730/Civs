package org.redcastlemedia.multitallented.civs.menus;

import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.redcastlemedia.multitallented.civs.items.CVItem;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.civclass.CivClass;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.localization.LocaleManager;
import org.redcastlemedia.multitallented.civs.alliances.Alliance;
import org.redcastlemedia.multitallented.civs.civilians.Civilian;
import org.redcastlemedia.multitallented.civs.civilians.CivilianManager;
import org.redcastlemedia.multitallented.civs.regions.Region;
import org.redcastlemedia.multitallented.civs.regions.RegionType;
import org.redcastlemedia.multitallented.civs.towns.Town;
import org.redcastlemedia.multitallented.civs.towns.TownType;
import org.redcastlemedia.multitallented.civs.tutorials.TutorialManager;
import org.redcastlemedia.multitallented.civs.util.CommandUtil;
import org.redcastlemedia.multitallented.civs.util.PermissionUtil;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class CustomMenu {
    // LinkedHashSet (not HashSet): MenuIcon has no equals()/hashCode() override, so a
    // plain HashSet's iteration order depends on Object's identity hash code, which is
    // not stable across JVM runs. That made menu item layout (and therefore which item
    // wins duplicate-index collisions) non-deterministic between runs. LinkedHashSet
    // preserves insertion order (i.e. the order items appear in the menu's yml config),
    // which is both deterministic and the intuitively "correct" rendering order.
    protected LinkedHashSet<MenuIcon> itemIndexes;
    protected HashMap<String, Integer> itemsPerPage = new HashMap<>();
    protected HashMap<UUID, HashMap<String, List<String>>> actions = new HashMap<>();
    protected HashMap<UUID, CycleGUI> cycleItems = new HashMap<>();
    protected int size;
    private String name;
    private HashMap<UUID, HashMap<String, List<String>>> rightClickActions = new HashMap<>();

    public Map<String, Object> createData(Civilian civilian, Map<String, String> params) {
        Map<String, Object> data = new HashMap<>();
        for (Map.Entry<String, String> param : params.entrySet()) {
            data.put(param.getKey(), param.getValue());
        }
        return data;
    }

    public String beforeOpenMenu(Civilian civilian) {
        // optional override
        return null;
    }

    public Inventory createMenu(Civilian civilian, Map<String, String> params) {
        Map<String, Object> newData;
        if (!params.containsKey("preserveData") || !"true".equals(params.get("preserveData"))) {
            MenuManager.clearData(civilian.getUuid());
            newData = new HashMap<>();
        } else {
            newData = MenuManager.getAllData(civilian.getUuid());
        }
        newData.putAll(createData(civilian, params));
        MenuManager.setNewData(civilian.getUuid(), newData);
        MenuManager.putData(civilian.getUuid(), "menuName", name);
        return createMenu(civilian);
    }
    public Inventory createMenuFromHistory(Civilian civilian, Map<String, Object> data) {
        MenuManager.setNewData(civilian.getUuid(), data);
        MenuManager.putData(civilian.getUuid(), "menuName", name);
        return createMenu(civilian);
    }
    public Inventory createMenu(Civilian civilian) {
        actions.put(civilian.getUuid(), new HashMap<>());
        rightClickActions.put(civilian.getUuid(), new HashMap<>());
        Inventory inventory = Bukkit.createInventory(null, this.size, getMenuTitle(civilian));
        HashMap<String, Integer> duplicateCount = new HashMap<>();
        for (MenuIcon menuIcon : itemIndexes) {
            for (Integer i : menuIcon.getIndex()) {
                if (duplicateCount.containsKey(menuIcon.getKey())) {
                    duplicateCount.put(menuIcon.getKey(), duplicateCount.get(menuIcon.getKey()) + 1);
                } else {
                    duplicateCount.put(menuIcon.getKey(), 0);
                }
                if (menuIcon.getPreReqs().isEmpty() ||
                        ItemManager.getInstance().getAllUnmetRequirements(menuIcon.getPreReqs(), civilian, true).isEmpty()) {

                    ItemStack itemStack = createItemStack(civilian, menuIcon, duplicateCount.get(menuIcon.getKey()));
                    if (itemStack.getType() != Material.AIR) {
                        inventory.setItem(i, itemStack);
                    }
                }
            }
        }
        return inventory;
    }
    protected ItemStack createItemStack(Civilian civilian, MenuIcon menuIcon, int count) {
        Player player = Bukkit.getPlayer(civilian.getUuid());
        if (player == null) {
            return new ItemStack(Material.AIR);
        }
        if (!menuIcon.getPerm().isEmpty()) {
            if (!player.isOp() && !player.hasPermission(menuIcon.getPerm())) {
                return new ItemStack(Material.AIR);
            }
        }
        if (menuIcon.getKey().equals("prev")) {
            int page = (int) MenuManager.getData(civilian.getUuid(), "page");

            if (page < 1) {
                return new ItemStack(Material.AIR);
            }
        }
        if (menuIcon.getKey().equals("next")) {
            int page = (int) MenuManager.getData(civilian.getUuid(), "page");
            int maxPage = (int) MenuManager.getData(civilian.getUuid(), "maxPage");

            if (page + 1 > maxPage) {
                return new ItemStack(Material.AIR);
            }
        }

        ItemStack itemStack = menuIcon.createCVItem(player, count).createItemStack();
        putActions(civilian, menuIcon, itemStack, count);
        return itemStack;
    }
    protected void putActions(Civilian civilian, MenuIcon menuIcon, ItemStack itemStack, int count) {
        List<String> currentActions = new ArrayList<>();
        if (menuIcon.getActions().isEmpty()) {
            currentActions.add(menuIcon.getKey());
        } else {
            for (String action : menuIcon.getActions()) {
                String newAction = action.replace("$count$", "" + count);
                newAction = newAction.replace("$itemName$", getItemDisplayName(itemStack));
                newAction = replaceVariables(civilian, itemStack, newAction);
                currentActions.add(newAction);
            }
        }
        String iconDisplayName = CVItem.legacyDisplayName(itemStack);
        if (iconDisplayName == null) {
            iconDisplayName = menuIcon.getIcon();
        }
        actions.get(civilian.getUuid()).put(getActionKey(itemStack, iconDisplayName), currentActions);
        List<String> currentRightClickActions = new ArrayList<>();
        if (menuIcon.getRightClickActions().isEmpty()) {
            currentRightClickActions.add(menuIcon.getKey());
        } else {
            for (String action : menuIcon.getRightClickActions()) {
                String newAction = action.replace("$count$", "" + count);
                newAction = newAction.replace("$itemName$", getItemDisplayName(itemStack));
                newAction = replaceVariables(civilian, itemStack, newAction);
                currentRightClickActions.add(newAction);
            }
        }
        rightClickActions.get(civilian.getUuid()).put(getActionKey(itemStack, iconDisplayName), currentRightClickActions);
    }

    protected static String getActionKey(ItemStack itemStack) {
        return getActionKey(itemStack, CVItem.legacyDisplayName(itemStack));
    }

    private static String getActionKey(ItemStack itemStack, String displayName) {
        return itemStack.getType().name() + ":" + (displayName != null ? displayName : "");
    }

    protected void putActionList(Civilian civilian, ItemStack itemStack, List<String> actionList) {
        actions.get(civilian.getUuid()).put(getActionKey(itemStack), actionList);
    }

    protected List<String> getActions(Civilian civilian, ItemStack itemStack) {
        if (actions.containsKey(civilian.getUuid())) {
            List<String> actionList = actions.get(civilian.getUuid()).get(getActionKey(itemStack));
            if (actionList != null) {
                return actionList;
            }
        }
        return new ArrayList<>();
    }

    public void addCycleItem(UUID uuid, int index, ItemStack is) {
        if (cycleItems.containsKey(uuid)) {
            cycleItems.get(uuid).addCycleItem(index, is);
        } else {
            CycleGUI currentGUI = new CycleGUI(uuid);
            currentGUI.addCycleItem(index, is);
            cycleItems.put(uuid, currentGUI);
        }
    }

    public void loadConfig(LinkedHashSet<MenuIcon> itemIndexes,
                    int size, String name) {
        this.itemIndexes = itemIndexes;
        this.size = size;
        this.name = name;
        for (MenuIcon menuIcon : itemIndexes) {
            if (menuIcon.getIndex().size() > 1) {
                itemsPerPage.put(menuIcon.getKey(), menuIcon.getIndex().size());
            }
        }
    }
    public String getName() {
        return this.name;
    }

    /**
     * Title shown at the top of the inventory GUI. Uses the translation of the menu
     * name ({@code menu-title-<name>}) when the player's language has one, otherwise the
     * {@link #getName() name} from the menu file; subclasses may override to show a human-friendly,
     * context-specific title (e.g. the region type's display name). This value is
     * only the visible title and is NOT used to route clicks (see
     * {@code MenuManager.openMenus}), so overriding it is safe.
     */
    protected String getMenuTitle(Civilian civilian) {
        if (getName() == null) {
            return null;
        }
        LocaleManager localeManager = LocaleManager.getInstance();
        String key = "menu-title-" + getName().toLowerCase(Locale.ROOT).replace(' ', '-');
        if (localeManager.hasTranslation(civilian.getLocale(), key)) {
            return localeManager.getTranslation(civilian.getLocale(), key);
        }
        return getName();
    }

    public void onInventoryDrag(InventoryDragEvent event) {
        // optional override
    }

    public void onInventoryClick(InventoryClickEvent event) {
        Civilian civilian = CivilianManager.getInstance().getCivilian(event.getWhoClicked().getUniqueId());
        ItemStack clickedItem = event.getCurrentItem();
        if (event.getClick().isLeftClick() && !actions.containsKey(civilian.getUuid())) {
            return;
        }
        if (event.getClick().isRightClick() && !rightClickActions.containsKey(civilian.getUuid())) {
            return;
        }
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            if (!event.isCancelled()) {
                event.setCancelled(true);
            }
            return;
        }
        List<String> actionStrings;
        if (event.getClick().isRightClick()) {
            actionStrings = rightClickActions.get(civilian.getUuid()).get(getActionKey(clickedItem));
        } else {
            actionStrings = actions.get(civilian.getUuid()).get(getActionKey(clickedItem));
        }
        if (actionStrings == null || actionStrings.isEmpty()) {
            if (!event.isCancelled()) {
                event.setCancelled(true);
            }
            return;
        }
        boolean shouldCancel = false;
        for (String actionString : actionStrings) {
            TutorialManager.getInstance().completeStep(civilian, TutorialManager.TutorialType.MENU_ACTION,
                    actionString);
            shouldCancel = doActionAndCancel(civilian, actionString, clickedItem) || shouldCancel;
        }
        if (!event.isCancelled()) {
            event.setCancelled(true);
        }
    }

    public boolean doActionAndCancel(Civilian civilian, String actionString, ItemStack itemStack) {
        Player player = Bukkit.getPlayer(civilian.getUuid());
        if (player == null) {
            return true;
        }
        if (actionString.equals("print-tutorial")) {
            TutorialManager.getInstance().printTutorial(player, civilian);
        } else if (actionString.equals("close")) {
            MenuManager.clearHistory(civilian.getUuid());
            player.closeInventory();
        } else if ("clear-history".equals(actionString)) {
            MenuManager.clearHistory(civilian.getUuid());
        } else if (actionString.startsWith("message:")) {
            String messageKey = actionString.split(":")[1];
            player.sendMessage(Civs.getPrefix() + LocaleManager.getInstance().getTranslation(player,
                    messageKey));
        } else if ("refresh".equals(actionString)) {
            MenuManager.getInstance().refreshMenu(civilian);
        } else if ("back".equals(actionString)) {
            MenuManager.getInstance().goBack(civilian.getUuid());
        } else if (actionString.startsWith("menu:")) {
            actionString = replaceVariables(civilian, itemStack, actionString);
            String menuString = actionString.replace("menu:", "");
            MenuManager.openMenuFromString(civilian, menuString);
        } else if (actionString.startsWith("command:")) {
            actionString = replaceVariables(civilian, itemStack, actionString);
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(civilian.getUuid());
            CommandUtil.performCommand(offlinePlayer, actionString
                    .replace("command:", ""));
        } else if (actionString.startsWith("permission:")) {
            if (Civs.perm != null) {
                actionString = replaceVariables(civilian, itemStack, actionString);
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(civilian.getUuid());
                PermissionUtil.applyPermission(offlinePlayer, actionString
                        .replace("permission:", ""));
            }
        } else if (actionString.startsWith("typing:")) {
            actionString = replaceVariables(civilian, itemStack, actionString);
            actionString = actionString.replace("typing:", "");
            String[] actionStringSplit = actionString.split(":");
            String linkText = LocaleManager.getInstance().getTranslation(player, actionStringSplit[0]);
            String typingText = LocaleManager.getInstance().getTranslation(player, actionStringSplit[1]);
            Component textComponent = LegacyComponentSerializer.legacySection().deserialize(linkText)
                    .clickEvent(ClickEvent.suggestCommand(typingText));
            player.sendMessage(textComponent);
        }
        return true;
    }

    public static String stringifyData(String key, Object data) {
        if (data == null) {
            return "";
        }
        if (key.equals("town")) {
            if (data instanceof Town) {
                return ((Town) data).getName();
            }
            return data.toString();
        } else if (key.equals("alliance")) {
            if (data instanceof Alliance) {
                return ((Alliance) data).getName();
            }
            return data.toString();
        } else if (key.equals("region")) {
            if (data instanceof Region) {
                return ((Region) data).getId();
            }
            return data.toString();
        } else if (key.equals("regionType")) {
            if (data instanceof RegionType) {
                return ((RegionType) data).getProcessedName();
            }
            return data.toString();
        } else if (key.equals("townType")) {
            if (data instanceof TownType) {
                return ((TownType) data).getProcessedName();
            }
            return data.toString();
        } else if (key.equals("uuid")) {
            if (data instanceof UUID) {
                return data.toString();
            }
            return (String) data;
        } else if (data instanceof String) {
            return (String) data;
        } else if (data instanceof CivClass) {
            return "" + ((CivClass) data).getId().toString();
        } else {
            return "" + data;
        }
    }

    public static String replaceVariables(Civilian civilian, ItemStack clickedItem, String actionString) {
        if (clickedItem != null) {
            actionString = replacePlaceholder(actionString, "itemName", getItemDisplayName(clickedItem));
        }
        return replaceVariables(civilian, actionString);
    }

    public static String replaceVariables(Civilian civilian, String actionString) {
        Map<String, Object> data = MenuManager.getAllData(civilian.getUuid());
        for (String key : data.keySet()) {
            if (!actionString.contains("$" + key + "$")) {
                continue;
            }
            String replaceString = stringifyData(key, data.get(key));
            actionString = replacePlaceholder(actionString, key, replaceString);
        }
        if (actionString.contains("$uuid$")) {
            actionString = replacePlaceholder(actionString, "uuid", civilian.getUuid().toString());
        }
        if (actionString.contains("$class$")) {
            String classId = civilian.getCurrentClass() != null
                    ? civilian.getCurrentClass().getId().toString()
                    : "";
            actionString = replacePlaceholder(actionString, "class", classId);
        }
        return actionString;
    }

    private static String replacePlaceholder(String actionString, String key, String replaceString) {
        if (replaceString == null) {
            replaceString = "";
        }
        return actionString.replaceAll("\\$" + Pattern.quote(key) + "\\$",
                Matcher.quoteReplacement(replaceString));
    }

    private static String getItemDisplayName(ItemStack itemStack) {
        if (itemStack == null) {
            return "";
        }
        String displayName = CVItem.legacyDisplayName(itemStack);
        if (displayName == null) {
            return "";
        }
        return ChatColor.stripColor(displayName);
    }

    public void onCloseMenu(Civilian civilian, Inventory inventory) {
        // Do nothing normally
    }
}
