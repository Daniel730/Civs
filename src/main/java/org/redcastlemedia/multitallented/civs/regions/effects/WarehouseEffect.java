package org.redcastlemedia.multitallented.civs.regions.effects;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.CivsSingleton;
import org.redcastlemedia.multitallented.civs.ConfigManager;
import org.redcastlemedia.multitallented.civs.events.RegionDestroyedEvent;
import org.redcastlemedia.multitallented.civs.events.RegionTickEvent;
import org.redcastlemedia.multitallented.civs.items.CVInventory;
import org.redcastlemedia.multitallented.civs.items.CVItem;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.items.UnloadedInventoryHandler;
import org.redcastlemedia.multitallented.civs.regions.Region;
import org.redcastlemedia.multitallented.civs.regions.RegionManager;
import org.redcastlemedia.multitallented.civs.regions.RegionType;
import org.redcastlemedia.multitallented.civs.regions.RegionUpkeep;
import org.redcastlemedia.multitallented.civs.towns.Town;
import org.redcastlemedia.multitallented.civs.towns.TownManager;
import org.redcastlemedia.multitallented.civs.util.DebugLogger;
import org.redcastlemedia.multitallented.civs.util.Util;

@CivsSingleton
public class WarehouseEffect implements Listener, RegionCreatedListener {
    public static final String KEY = "warehouse";
    public Map<Region, List<CVInventory>> invs = new HashMap<>();
    public Map<Region, HashMap<String, CVInventory>> availableItems = new HashMap<>();
    private Map<Region, Long> cooldowns = new HashMap<>();
    private static WarehouseEffect instance = null;

    public static WarehouseEffect getInstance() {
        if (instance == null) {
            instance = new WarehouseEffect();
            Bukkit.getPluginManager().registerEvents(instance, Civs.getInstance());
        }
        return instance;
    }

    public WarehouseEffect() {
        RegionManager.getInstance().addRegionCreatedListener(KEY, this);
    }

    @EventHandler(ignoreCancelled = true)
    public void onChestPlace(BlockPlaceEvent event) {
        if (event.getBlock().getType() != Material.CHEST) {
            return;
        }

        Location l = Region.idToLocation(Region.blockLocationToString(event.getBlock().getLocation()));
        Region r = RegionManager.getInstance().getRegionAt(l);
        if (r == null) {
            return;
        }

        if (!r.getEffects().containsKey(KEY)) {
            return;
        }


        r.getChests().add(Region.locationToString(l));
        RegionManager.getInstance().saveRegion(r);

        if (!invs.containsKey(r)) {
            invs.put(r, new ArrayList<>());
        }
        CVInventory cvInventory = UnloadedInventoryHandler.getInstance().getChestInventory(event.getBlockPlaced().getLocation());
        invs.get(r).add(cvInventory);
    }


    @Override
    public void regionCreatedHandler(Region r) {
        if (!r.getEffects().containsKey(KEY)) {
            return;
        }

        ArrayList<CVInventory> chests = new ArrayList<>();
        chests.add(UnloadedInventoryHandler.getInstance().getChestInventory(r.getLocation()));

        RegionType rt = (RegionType) ItemManager.getInstance().getItemType(r.getType());
        double lx = Math.floor(r.getLocation().getX()) + 0.4;
        double ly = Math.floor(r.getLocation().getY()) + 0.4;
        double lz = Math.floor(r.getLocation().getZ()) + 0.4;
        double buildRadius = rt.getBuildRadius();

        int x = (int) Math.round(lx - buildRadius);
        int y = (int) Math.round(ly - buildRadius);
        y = Math.max(y, -64);
        int z = (int) Math.round(lz - buildRadius);
        int xMax = (int) Math.round(lx + buildRadius);
        int yMax = (int) Math.round(ly + buildRadius);
        World world = r.getLocation().getWorld();
        if (world != null) {
            yMax = Math.min(yMax, world.getMaxHeight() - 1);
            int zMax = (int) Math.round(lz + buildRadius);

            for (int i = x; i < xMax; i++) {
                for (int j = y; j < yMax; j++) {
                    for (int k = z; k < zMax; k++) {
                        Block block = world.getBlockAt(i, j, k);

                        if (block.getType() == Material.CHEST) {
                            chests.add(UnloadedInventoryHandler.getInstance().getChestInventory(block.getLocation()));
                        }
                    }
                }
            }
        }

        for (CVInventory cvInventory : chests) {
            r.getChests().add(Region.blockLocationToString(cvInventory.getLocation()));
        }
        RegionManager.getInstance().saveRegion(r);
        checkExcessChests(r);
    }

    @EventHandler
    public void onRegionDestroyed(RegionDestroyedEvent event) {
        availableItems.remove(event.getRegion());
        invs.remove(event.getRegion());
        cooldowns.remove(event.getRegion());
    }

    public void refreshChest(Region region, Location location) {
        refreshChest(region, location,
                UnloadedInventoryHandler.getInstance().getChestInventory(location));
    }

    public void refreshChest(Region region, Location location, CVInventory cvInventory) {
        if (Civs.getInstance() == null) {
            return;
        }
        if (cvInventory == null || !cvInventory.isValid()) {
            availableItems.get(region).remove(Region.locationToString(location));
            return;
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(Civs.getInstance(), () -> {
            if (!availableItems.containsKey(region)) {
                return;
            }
            if (Util.isChestEmpty(cvInventory)) {
                availableItems.get(region).remove(Region.locationToString(location));
            } else {
                if (!availableItems.containsKey(region)) {
                    availableItems.put(region, new HashMap<>());
                }
                availableItems.get(region).put(Region.locationToString(location), cvInventory);
            }
        }, 1L);
    }

    @EventHandler
    public void onCustomEvent(RegionTickEvent event) {
        if (!event.getRegion().getEffects().containsKey(KEY)) {
            return;
        }
        //declarations
        Region r            = event.getRegion();
        Location l          = r.getLocation();
        if (cooldowns.containsKey(r) &&
                System.currentTimeMillis() < cooldowns.get(r) + 60000) {
            return;
        }
        cooldowns.put(r, System.currentTimeMillis());

        checkExcessChests(r);

        HashSet<Region> deliverTo = new HashSet<>();
        //Check if any regions nearby need items
        Town town = TownManager.getInstance().getTownAt(r.getLocation());
        if (town == null) {
            return;
        }
        populateRegionsNeedingDelivery(r, deliverTo, town);
        for (Region re : deliverTo) {
            RegionType regionType = (RegionType) ItemManager.getInstance().getItemType(re.getType());
            if (regionType == null) {
                continue;
            }
            List<List<CVItem>> missingItems = getMissingItems(regionType, re.getFailingUpkeeps());

            if (!missingItems.isEmpty()) {
                moveNeededItems(r, re, missingItems, regionType.getPeriod());
            }
        }

        tidyCentralChest(r, UnloadedInventoryHandler.getInstance().getChestInventory(l), l);
    }

    private void populateRegionsNeedingDelivery(Region r, HashSet<Region> deliverTo, Town town) {
        for (Region re : TownManager.getInstance().getContainingRegions(town.getName())) {
            RegionType rt = (RegionType) ItemManager.getInstance().getItemType(re.getType());
            if (re.getFailingUpkeeps().isEmpty() || rt.getUpkeeps().isEmpty() || !re.isWarehouseEnabled()) {
                continue;
            }
            if (!regionOwnerIsMemberOfWarehouse(r, re)) {
                continue;
            }
            deliverTo.add(re);
        }
    }

    private boolean regionOwnerIsMemberOfWarehouse(Region r, Region re) {
        for (UUID uuid : r.getOwners()) {
            if (!re.getOwners().isEmpty() && re.getOwners().contains(uuid)) {
                return true;
            }
        }
        for (UUID uuid : r.getRawPeople().keySet()) {
            if (!re.getOwners().isEmpty() && re.getOwners().contains(uuid)) {
                return true;
            }
        }
        return false;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Region r = RegionManager.getInstance().getRegionAt(event.getBlock().getLocation());
        if (r == null) {
            return;
        }
        boolean deletedSomething = false;

        if (invs.containsKey(r)) {
            CVInventory cvInventory = UnloadedInventoryHandler.getInstance().getChestInventory(event.getBlock().getLocation());
            deletedSomething = invs.get(r).remove(cvInventory);
        }
        if (availableItems.containsKey(r)) {
            deletedSomething = availableItems.get(r).remove(Region.locationToString(event.getBlock().getLocation())) != null ||
                    deletedSomething;
        }

        if (deletedSomething) {
            removeExcessChestFromFiles(r);
        }
    }

    private void removeExcessChestFromFiles(Region r) {
        r.getChests().clear();
        ArrayList<String> locationList = new ArrayList<>();
        for (CVInventory inventoryLocation : invs.get(r)) {
            locationList.add(Region.blockLocationToString(inventoryLocation.getLocation()));
        }
        r.getChests().addAll(locationList);
        RegionManager.getInstance().saveRegion(r);
    }

    private void checkExcessChests(Region r) {
        if ((!invs.containsKey(r) || invs.get(r).isEmpty()) && Civs.getInstance() != null) {
            List<CVInventory> tempLocations = processLocationList(r.getChests());
            for (CVInventory inventoryLocation : tempLocations) {
                if (!availableItems.containsKey(r)) {
                    availableItems.put(r, new HashMap<>());
                }
                availableItems.get(r).put(Region.locationToString(inventoryLocation.getLocation()),
                        inventoryLocation);
            }
            invs.put(r, tempLocations);
        }
    }

    private void tidyCentralChest(Region r, CVInventory inventory, Location l) {
        if (inventory == null) {
            RegionManager.getInstance().addCheckedRegion(r);
            return;
        }
        int firstEmpty = inventory.firstEmpty();
        if (firstEmpty < 9) {
            RegionManager.getInstance().addCheckedRegion(r);
            return;
        }

        for (CVInventory inventoryLocation : invs.get(r)) {
            if (inventoryLocation.getLocation().equals(l)) {
                continue;
            }
            int currentChestFirstEmpty = inventoryLocation.firstEmpty();
            int i = 0;
            while (currentChestFirstEmpty > -1 && i < 40) {
                //Are we done moving things out of the chest?
                ItemStack[] contents = inventory.getContents();
                int slot = contents.length - 1;
                while (slot > -1 && (contents[slot] == null || contents[slot].getType() == Material.AIR)) {
                    slot--;
                }
                if (slot < 0) {
                    return;
                }

                //Move the real stack, so enchantments, wear and contents go along with it
                ItemStack is = contents[slot].clone();
                inventory.setItem(slot, null);
                refreshChest(r, l);
                Map<Integer, ItemStack> remainingItems = inventoryLocation.addItem(is);
                refreshChest(r, inventoryLocation.getLocation());
                if (!remainingItems.isEmpty()) {
                    inventory.setItem(slot, remainingItems.values().iterator().next());
                    break;
                }
                currentChestFirstEmpty = inventoryLocation.firstEmpty();
                i++;
            }
        }
    }

    private List<CVInventory> processLocationList(List<String> input) {
        ArrayList<CVInventory> tempList = new ArrayList<>();
        for (String s : input) {
            Location location = Region.idToLocation(s);
            CVInventory cvInventory = UnloadedInventoryHandler.getInstance().getChestInventory(location);
            tempList.add(cvInventory);
        }
        return tempList;
    }

    /** Brings what is short in the destination, enough to keep it going until the next deliveries. */
    private void moveNeededItems(Region region, Region destination, List<List<CVItem>> neededItems, long period) {
        if (!availableItems.containsKey(region)) {
            return;
        }
        CVInventory destinationInventory = UnloadedInventoryHandler.getInstance().getChestInventory(destination.getLocation());
        if (destinationInventory == null) {
            return;
        }
        int firstEmpty = destinationInventory.firstEmpty();
        if (firstEmpty < 0 || firstEmpty > destinationInventory.getSize() - 4) {
            return;
        }
        availableItems.get(region).values().removeIf(Util::isChestEmpty);

        for (List<CVItem> group : neededItems) {
            CVItem chosen = null;
            int available = 0;
            for (CVItem option : group) {
                int found = 0;
                for (CVInventory shelf : availableItems.get(region).values()) {
                    found += count(shelf, option);
                }
                int missing = option.getQty() - count(destinationInventory, option);
                if (found > 0 && missing <= found) {
                    chosen = option;
                    break;
                }
                if (found > available) {
                    chosen = option;
                    available = found;
                }
            }
            if (chosen != null && !moveItem(region, destination, destinationInventory, chosen,
                    chosen.getQty() * cyclesToStock(period) - count(destinationInventory, chosen))) {
                return;
            }
        }
    }

    /** Two deliveries' worth, as they come once a minute at most, and never less than two cycles. */
    static int cyclesToStock(long period) {
        return period < 1 ? 2 : (int) Math.max(2, Math.ceilDiv(120, period));
    }

    private static int count(CVInventory inventory, CVItem wanted) {
        int count = 0;
        for (ItemStack itemStack : inventory.getContents()) {
            if (matches(itemStack, wanted)) {
                count += itemStack.getAmount();
            }
        }
        return count;
    }

    private static boolean matches(ItemStack itemStack, CVItem wanted) {
        return itemStack != null && itemStack.getType() != Material.AIR &&
                wanted.equivalentItem(itemStack, wanted.getDisplayName() != null);
    }

    /** False when the destination has no room left. */
    private boolean moveItem(Region region, Region destination, CVInventory destinationInventory,
                             CVItem wanted, int amount) {
        for (CVInventory shelf : new ArrayList<>(availableItems.get(region).values())) {
            for (ItemStack itemStack : shelf.getContents()) {
                if (amount < 1) {
                    return true;
                }
                if (!matches(itemStack, wanted)) {
                    continue;
                }
                ItemStack moveMe = itemStack.clone();
                moveMe.setAmount(Math.min(amount, itemStack.getAmount()));
                amount -= moveMe.getAmount();
                if (!moveStack(shelf, destinationInventory, moveMe)) {
                    continue;
                }
                refreshChest(region, shelf.getLocation());
                if (ConfigManager.getInstance().isDebugLog()) {
                    DebugLogger.inventoryModifications++;
                }
                RegionManager.getInstance().removeCheckedRegion(destination);
                for (Integer failingUpkeepIndex : new HashSet<>(destination.getFailingUpkeeps())) {
                    if (destination.hasUpkeepItems(failingUpkeepIndex, true)) {
                        destination.getFailingUpkeeps().remove(failingUpkeepIndex);
                        break;
                    }
                }
                if (destinationInventory.firstEmpty() < 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Adds to the destination only what really left the source, and puts back what didn't fit.
     */
    private boolean moveStack(CVInventory source, CVInventory destination, ItemStack itemStack) {
        if (destination.firstEmpty() < 0 || !source.isValid()) {
            return false;
        }
        int amount = itemStack.getAmount();
        for (ItemStack notFound : source.removeItem(itemStack.clone()).values()) {
            amount -= notFound.getAmount();
        }
        if (amount < 1) {
            return false;
        }
        ItemStack moved = itemStack.clone();
        moved.setAmount(amount);
        for (ItemStack leftover : destination.addItem(moved).values()) {
            source.addItem(leftover);
        }
        return true;
    }

    private List<List<CVItem>> getMissingItems(RegionType rt, HashSet<Integer> failingUpkeeps) {
        List<List<CVItem>> req = new ArrayList<>();

        for (Integer index : failingUpkeeps) {
            RegionUpkeep regionUpkeep = rt.getUpkeeps().get(index);
            req.addAll(regionUpkeep.getInputs());
        }
        return req;
    }

    protected void putInventoryLocation(Region region, CVInventory inventory) {
        if (invs.get(region) != null) {
            invs.get(region).add(inventory);
        } else {
            ArrayList<CVInventory> inventoryLocations = new ArrayList<>();
            inventoryLocations.add(inventory);
            invs.put(region, inventoryLocations);
        }
    }
}
