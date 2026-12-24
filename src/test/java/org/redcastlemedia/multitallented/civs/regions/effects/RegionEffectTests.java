package org.redcastlemedia.multitallented.civs.regions.effects;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.*;
import org.redcastlemedia.multitallented.civs.ItemStackImpl;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.WorldImpl;
import org.redcastlemedia.multitallented.civs.WorldImpl;
import org.redcastlemedia.multitallented.civs.events.PlayerInRegionEvent;
import org.redcastlemedia.multitallented.civs.events.RegionTickEvent;
import org.redcastlemedia.multitallented.civs.items.CVInventory;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.items.UnloadedInventoryHandler;
import org.redcastlemedia.multitallented.civs.regions.Region;
import org.redcastlemedia.multitallented.civs.regions.RegionManager;
import org.redcastlemedia.multitallented.civs.regions.RegionType;
import org.redcastlemedia.multitallented.civs.regions.RegionsTests;
import org.redcastlemedia.multitallented.civs.scheduler.CommonScheduler;
import org.redcastlemedia.multitallented.civs.towns.Town;
import org.redcastlemedia.multitallented.civs.towns.TownManager;
import org.redcastlemedia.multitallented.civs.towns.TownTests;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class RegionEffectTests extends TestUtil {

    private Town town;
    private Location townLocation;

    @Before
    public void setup() {
        RegionManager.getInstance().reload();
        TownManager.getInstance().reload();
        // Each new WarehouseEffect stays registered, and it can't scan the test world for chests
        RegionManager.getInstance().addRegionCreatedListener(WarehouseEffect.KEY, region -> { });
        TownTests.loadTownTypeHamlet2();
        this.townLocation = new Location(Bukkit.getWorld("world"), 0, 0, 0);
        this.town = new Town("Hamlet1", "hamlet2", townLocation, new HashMap<>(),
                300, 300, 2, 0, -1);
        TownManager.getInstance().addTown(town);
    }

    @After
    public void after() {
        TestUtil.world.setChunkLoaded(true);
    }

    @Test
    @Ignore
    public void villagerEffectShouldBumpPopulation() {
        VillagerEffect villagerEffect = new VillagerEffect();
        Player player = mock(Player.class);
        RegionsTests.loadRegionTypeCobble();
        RegionType regionType = (RegionType) ItemManager.getInstance().getItemType("cobble");
//        assertTrue(villagerEffect.createRegionHandler(TestUtil.block, player, regionType));
        Region region = new Region("cobble", new HashMap<>(), townLocation, RegionsTests.getRadii(), new HashMap<>(), 0);
        villagerEffect.regionCreatedHandler(region);
        assertEquals(2, town.getPopulation());
    }

    @Test
    public void villagerEffectShouldDecrementPower() {
        VillagerEffect villagerEffect = new VillagerEffect();
        Villager villager = mock(Villager.class);
        when(villager.getLocation()).thenReturn(this.townLocation);
        EntityDeathEvent entityDeathEvent = mock(EntityDeathEvent.class);
        when(entityDeathEvent.getEntity()).thenReturn(villager);
        villagerEffect.onVillagerDeath(entityDeathEvent);
        assertEquals(295, this.town.getPower());
    }

    @Test
    @Ignore // TODO fix this
    public void villagerShouldSpawnNewVillager() {
        CommonScheduler.getLastTown().put(TestUtil.player.getUniqueId(), this.town);
        RegionsTests.loadRegionTypeCobble();
        Region region = RegionsTests.createNewRegion("cobble");
        HashMap<String, String> effectMap = new HashMap<>();
        effectMap.put("villager","");
        region.setEffects(effectMap);
        VillagerEffect villagerEffect = new VillagerEffect();
        villagerEffect.regionCreatedHandler(region);
        Villager villager = VillagerEffect.spawnVillager(region);
        assertNotNull(villager);
    }

    @Test
    public void aNewHouseComesWithItsVillagers() {
        RegionsTests.loadRegionTypeCobble();
        HashSet<Entity> nearby = ((WorldImpl) townLocation.getWorld()).nearbyEntities;
        nearby.clear();
        Region shack = house("1");
        VillagerEffect.moveIn(shack, null);
        assertEquals(1, nearby.size());
        VillagerEffect.moveIn(shack, null);
        assertEquals("one is already home", 1, nearby.size());

        nearby.clear();
        VillagerEffect.moveIn(house("2"), shack);
        assertEquals("a bigger house brings only the extra one", 1, nearby.size());
        nearby.clear();
        VillagerEffect.moveIn(shack, shack);
        assertEquals(0, nearby.size());
    }

    private Region house(String villagers) {
        HashMap<String, String> effects = new HashMap<>();
        effects.put(VillagerEffect.KEY, villagers);
        return new Region("cobble", new HashMap<>(), townLocation, RegionsTests.getRadii(), effects, 0);
    }

    @Test
    public void villagerShouldNotSpawnIfOnCooldown() {
        RegionsTests.loadRegionTypeCobble();
        Region region = RegionsTests.createNewRegion("cobble");
        VillagerEffect.spawnVillager(region);
        Villager villager = VillagerEffect.spawnVillager(region);
        assertNull(villager);
    }

    @Test
    @Ignore // TODO fix this
    public void villagerShouldNotSpawnIfAtMaxVillagers() {
        RegionsTests.loadRegionTypeCobble();
        Region region = RegionsTests.createNewRegion("cobble");
        HashMap<String, String> effectMap = new HashMap<>();
        effectMap.put("villager","");
        region.setEffects(effectMap);
        VillagerEffect villagerEffect = new VillagerEffect();
//        Block block = TestUtil.createBlock(Material.CHEST, townLocation);
//        doReturn(TestUtil.createBlock(Material.AIR, townLocation.add(0, 1,0))).when(block).getRelative(any(), anyInt());
//        when(block.getWorld()).thenReturn(mock(World.class));
        CommonScheduler.getLastTown().put(TestUtil.player.getUniqueId(), this.town);

        villagerEffect.regionCreatedHandler(region);
        Villager villager = VillagerEffect.spawnVillager(region);
        assertNotNull(villager);
        VillagerEffect.townCooldowns.clear();
        villager = VillagerEffect.spawnVillager(region);
        assertNull(villager);
    }

    @Test
    public void warehouseShouldFindNeededItems() {
        TestUtil.world.setChunkLoaded(false);
        RegionsTests.loadRegionTypeCobble3();
        RegionType warehouseType = (RegionType) ItemManager.getInstance().getItemType("warehouse");
        Location location = new Location(Bukkit.getWorld("world"), 2,50,0);
        Region cobbleRegion = RegionsTests.createNewRegion("cobble", location);
        cobbleRegion.getFailingUpkeeps().add(0);
        Location location2 = new Location(Bukkit.getWorld("world"), 3,90,0);
        Region warehouse = RegionsTests.createNewRegion("warehouse", location2);

        WarehouseEffect warehouseEffect = new WarehouseEffect();
        CVInventory warehouseCVInventory = UnloadedInventoryHandler.getInstance().getChestInventory(TestUtil.blockUnique3.getLocation());
        warehouseCVInventory.addItem(new ItemStack(Material.IRON_PICKAXE));
        warehouseEffect.putInventoryLocation(warehouse, warehouseCVInventory);
        HashMap<String, CVInventory> chestMap = new HashMap<>();
        chestMap.put(Region.locationToString(TestUtil.blockUnique3.getLocation()), warehouseCVInventory);
        warehouseEffect.availableItems.put(warehouse, chestMap);

        Location townLocation = new Location(Bukkit.getWorld("world"), 2, 75, 0);
        TownTests.loadTown("test", "metropolis", townLocation);
        CVInventory regionInventory = UnloadedInventoryHandler.getInstance().getChestInventory(cobbleRegion.getLocation());

        RegionTickEvent regionTickEvent = new RegionTickEvent(warehouse, warehouseType, false, false);
        warehouseEffect.onCustomEvent(regionTickEvent);
        assertEquals(Material.IRON_PICKAXE, regionInventory.getItem(0).getType());
    }

    @Test
    public void warehouseShouldDeliverTheRealItem() {
        TestUtil.world.setChunkLoaded(false);
        RegionsTests.loadRegionTypeCobble3();
        RegionType warehouseType = (RegionType) ItemManager.getInstance().getItemType("warehouse");
        Region cobbleRegion = RegionsTests.createNewRegion("cobble",
                new Location(Bukkit.getWorld("world"), 2, 50, 0));
        cobbleRegion.getFailingUpkeeps().add(0);
        Region warehouse = RegionsTests.createNewRegion("warehouse",
                new Location(Bukkit.getWorld("world"), 3, 90, 0));

        WarehouseEffect warehouseEffect = new WarehouseEffect();
        CVInventory shelf = UnloadedInventoryHandler.getInstance().getChestInventory(TestUtil.blockUnique3.getLocation());
        clear(shelf);
        shelf.setItem(0, new WornItem(100));
        warehouseEffect.putInventoryLocation(warehouse, shelf);
        HashMap<String, CVInventory> chestMap = new HashMap<>();
        chestMap.put(Region.locationToString(TestUtil.blockUnique3.getLocation()), shelf);
        warehouseEffect.availableItems.put(warehouse, chestMap);
        TownTests.loadTown("test", "metropolis", new Location(Bukkit.getWorld("world"), 2, 75, 0));
        CVInventory destination = UnloadedInventoryHandler.getInstance().getChestInventory(cobbleRegion.getLocation());
        clear(destination);

        warehouseEffect.onCustomEvent(new RegionTickEvent(warehouse, warehouseType, false, false));

        assertEquals("only one pickaxe may exist", 1, countPickaxes(shelf) + countPickaxes(destination));
        assertEquals(100, destination.getItem(0).getDurability());
    }

    @Test
    public void warehouseShouldDeliverWhatIsMissingFromEverySlot() {
        TestUtil.world.setChunkLoaded(false);
        FileConfiguration config = new YamlConfiguration();
        config.set("period", 60);
        config.set("upkeep.0.input", List.of("IRON_INGOT*8", "OAK_LOG,BIRCH_LOG"));
        config.set("upkeep.0.output", List.of("IRON_PICKAXE"));
        ItemManager.getInstance().loadRegionType(config, "delivery_works");
        RegionType warehouseType = (RegionType) ItemManager.getInstance().getItemType("warehouse");
        Region works = RegionsTests.createNewRegion("delivery_works",
                new Location(Bukkit.getWorld("world"), 2, 50, 0));
        works.getFailingUpkeeps().add(0);
        Region warehouse = RegionsTests.createNewRegion("warehouse",
                new Location(Bukkit.getWorld("world"), 3, 90, 0));
        WarehouseEffect warehouseEffect = new WarehouseEffect();
        CVInventory shelf = UnloadedInventoryHandler.getInstance().getChestInventory(TestUtil.blockUnique3.getLocation());
        clear(shelf);
        shelf.setItem(0, new ItemStackImpl(Material.COBBLESTONE, 64));
        shelf.setItem(1, new ItemStackImpl(Material.IRON_INGOT, 5));
        shelf.setItem(2, new ItemStackImpl(Material.BIRCH_LOG, 64));
        shelf.setItem(3, new ItemStackImpl(Material.IRON_INGOT, 60));
        warehouseEffect.putInventoryLocation(warehouse, shelf);
        HashMap<String, CVInventory> chestMap = new HashMap<>();
        chestMap.put(Region.locationToString(TestUtil.blockUnique3.getLocation()), shelf);
        warehouseEffect.availableItems.put(warehouse, chestMap);
        TownTests.loadTown("test", "metropolis", new Location(Bukkit.getWorld("world"), 2, 75, 0));
        CVInventory destination = UnloadedInventoryHandler.getInstance().getChestInventory(works.getLocation());
        clear(destination);
        destination.setItem(0, new ItemStackImpl(Material.IRON_INGOT, 3));

        warehouseEffect.onCustomEvent(new RegionTickEvent(warehouse, warehouseType, false, false));

        assertEquals("two cycles", 16, countItems(destination, Material.IRON_INGOT));
        assertEquals(2, countItems(destination, Material.BIRCH_LOG));
        assertEquals(52, countItems(shelf, Material.IRON_INGOT));
        assertEquals(62, countItems(shelf, Material.BIRCH_LOG));
        assertEquals(64, countItems(shelf, Material.COBBLESTONE));
        assertTrue(works.getFailingUpkeeps().isEmpty());
        clear(shelf);
        clear(destination);
    }

    @Test
    public void warehouseShouldTidyTheRealItems() {
        TestUtil.world.setChunkLoaded(false);
        RegionType warehouseType = (RegionType) ItemManager.getInstance().getItemType("warehouse");
        Region warehouse = RegionsTests.createNewRegion("warehouse", TestUtil.blockUnique2.getLocation());
        CVInventory central = UnloadedInventoryHandler.getInstance().getChestInventory(warehouse.getLocation());
        clear(central);
        for (int i = 0; i < 10; i++) {
            central.setItem(i, new WornItem(i + 1));
        }
        CVInventory shelf = UnloadedInventoryHandler.getInstance().getChestInventory(TestUtil.blockUnique3.getLocation());
        clear(shelf);
        // Only four free slots, so six pickaxes have to stay behind
        for (int i = 4; i < shelf.getSize(); i++) {
            shelf.setItem(i, new ItemStackImpl(Material.COBBLESTONE, 64));
        }
        WarehouseEffect warehouseEffect = new WarehouseEffect();
        warehouseEffect.putInventoryLocation(warehouse, central);
        warehouseEffect.putInventoryLocation(warehouse, shelf);
        warehouseEffect.availableItems.put(warehouse, new HashMap<>());
        TownTests.loadTown("test", "metropolis", new Location(Bukkit.getWorld("world"), 2, 75, 0));

        warehouseEffect.onCustomEvent(new RegionTickEvent(warehouse, warehouseType, false, false));

        assertEquals(6, countPickaxes(central));
        assertEquals(4, countPickaxes(shelf));
        int wear = 0;
        for (CVInventory inventory : new CVInventory[] {central, shelf}) {
            for (ItemStack itemStack : inventory.getContents()) {
                if (itemStack != null && itemStack.getType() == Material.IRON_PICKAXE) {
                    wear += itemStack.getDurability();
                }
            }
        }
        assertEquals("every pickaxe keeps its own wear", 55, wear);
    }

    private static void clear(CVInventory inventory) {
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, null);
        }
    }

    private static int countPickaxes(CVInventory inventory) {
        return countItems(inventory, Material.IRON_PICKAXE);
    }

    private static int countItems(CVInventory inventory, Material material) {
        int count = 0;
        for (ItemStack itemStack : inventory.getContents()) {
            if (itemStack != null && itemStack.getType() == material) {
                count += itemStack.getAmount();
            }
        }
        return count;
    }

    /** The shared ItemMetaImpl ignores damage, so this stack remembers it by itself. */
    private static class WornItem extends ItemStackImpl {
        private final short wear;

        WornItem(int wear) {
            super(Material.IRON_PICKAXE, 1);
            this.wear = (short) wear;
        }

        @Override
        public short getDurability() {
            return wear;
        }

        @Override
        public ItemStackImpl clone() {
            WornItem copy = new WornItem(wear);
            copy.setAmount(getAmount());
            return copy;
        }
    }

    @Test
    public void activeEffectShouldProperlyDetectLastActive() {
        RegionsTests.loadRegionTypeActive();
        Region region = RegionsTests.createNewRegion("active");
        RegionType regionType = (RegionType) ItemManager.getInstance().getItemType(region.getType());
        ActiveEffect activeEffect = new ActiveEffect();
        RegionTickEvent event = new RegionTickEvent(region, regionType, true, true);
        activeEffect.onRegionTick(event);
        assertEquals(3, region.getEffects().size());
    }

    @Test
    public void activeEffectShouldProperlySetLastActive() {
        RegionsTests.loadRegionTypeActive();
        Region region = RegionsTests.createNewRegion("active", TestUtil.player.getUniqueId());
        RegionType regionType = (RegionType) ItemManager.getInstance().getItemType(region.getType());
        ActiveEffect activeEffect = new ActiveEffect();
        PlayerInRegionEvent event = new PlayerInRegionEvent(TestUtil.player.getUniqueId(), region, regionType);
        activeEffect.onPlayerInRegion(event);
        assertTrue(region.getLastActive() > 0);
    }

    @Test
    public void repairEffectShouldGetCorrectAmount() {
        RepairEffect repairEffect = new RepairEffect();
        int repairCost = repairEffect.getRepairCost(Material.DIAMOND_PICKAXE, 1);
        assertEquals(1, repairCost);
    }

    @Test
    public void maxRepairEffectShouldGetCorrectAmount() {
        RepairEffect repairEffect = new RepairEffect();
        int repairCost = repairEffect.getRepairCost(Material.DIAMOND_PICKAXE, Material.DIAMOND_PICKAXE.getMaxDurability() - 1);
        assertEquals(3, repairCost);
    }

    @After
    public void cleanUp() {
        ((WorldImpl) Bukkit.getWorld("world")).nearbyEntities.clear();
        VillagerEffect.townCooldowns.clear();
    }
}
