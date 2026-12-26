package org.redcastlemedia.multitallented.civs.regions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.Before;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.ItemStackImpl;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.items.CVItem;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.util.Constants;
import org.redcastlemedia.multitallented.civs.util.FallbackConfigUtil;
import org.redcastlemedia.multitallented.civs.util.Util;

public class FarmUpkeepFalsePositiveTests extends TestUtil {

    @Before
    public void setup() {
        // Other classes leave the shared world unloaded
        TestUtil.world.setChunkLoaded(true);
        RegionManager.getInstance().reload();
    }

    @Test
    public void summarizeMissingUpkeepMaterialsUsesCustomDisplayName() {
        FileConfiguration config = new YamlConfiguration();
        config.set("groups", new ArrayList<>(List.of("tradeshop")));
        config.set("build-radius", 2);
        config.set("period", "daily");
        config.set("upkeep.0.input", new ArrayList<>(List.of("EMERALD.jade*16")));
        config.set("upkeep.0.payout", 1000);
        ItemManager.getInstance().loadRegionType(config, "fp_jade_shop");
        RegionType type = (RegionType) ItemManager.getInstance().getItemType("fp_jade_shop");
        // Simulate a colored translated custom display name.
        CVItem req = type.getUpkeeps().get(0).getInputs().get(0).get(0);
        req.setDisplayName(ChatColor.GREEN + "Jade");

        Location center = new Location(world, 7000, 64, 7000);
        world.putBlock(7000, 64, 7000, createBlock(Material.CHEST, center));
        Region region = createRegion("fp_jade_shop", center);
        region.getFailingUpkeeps().add(0);

        Chest chest = (Chest) center.getBlock().getState();
        chest.getBlockInventory().clear();
        chest.getBlockInventory().setItem(0, new ItemStackImpl(Material.EMERALD, 64));

        List<String> missing = RegionChestUtil.summarizeMissingUpkeepMaterials(region, type);
        assertEquals(List.of("Jade"), missing);
        assertTrue("Vanilla emerald must not satisfy Jade shop",
                RegionChestUtil.isEffectivelyStopped(region, type));

        ItemStack jade = req.createItemStack();
        jade.setAmount(16);
        chest.getBlockInventory().setItem(0, jade);
        assertFalse("Restocking with 16 Jade must immediately clear stopped state",
                RegionChestUtil.isEffectivelyStopped(region, type));
    }

    @Test
    public void lowestToolDurabilityUsesBestTierAndOrGroup() {
        FileConfiguration config = new YamlConfiguration();
        config.set("groups", new ArrayList<>(List.of("farm")));
        config.set("build-radius", 3);
        config.set("period", 60);
        config.set("upkeep.0.tools", new ArrayList<>(List.of("STONE_AXE")));
        config.set("upkeep.1.tools", new ArrayList<>(List.of("IRON_AXE")));
        config.set("upkeep.2.tools", new ArrayList<>(List.of("DIAMOND_AXE")));
        config.set("upkeep.3.tools", new ArrayList<>(List.of("NETHERITE_AXE")));
        ItemManager.getInstance().loadRegionType(config, "fp_lumberyard");

        Location center = new Location(world, 7020, 64, 7020);
        world.putBlock(7020, 64, 7020, createBlock(Material.CHEST, center));
        Region region = createRegion("fp_lumberyard", center);

        Chest chest = (Chest) center.getBlock().getState();
        chest.getBlockInventory().clear();
        chest.getBlockInventory().setItem(0, new ItemStackImpl(Material.DIAMOND_AXE, 1));
        assertEquals(100, RegionChestUtil.getLowestToolDurabilityPercent(region));

        // OR group: one broken/missing alternative should not mask a half-used tool.
        FileConfiguration orConfig = new YamlConfiguration();
        orConfig.set("groups", new ArrayList<>(List.of("farm")));
        orConfig.set("build-radius", 3);
        orConfig.set("period", 60);
        orConfig.set("upkeep.0.tools", new ArrayList<>(List.of("STONE_HOE,IRON_HOE")));
        ItemManager.getInstance().loadRegionType(orConfig, "fp_or_farm");

        Location orCenter = new Location(world, 7030, 64, 7030);
        world.putBlock(7030, 64, 7030, createBlock(Material.CHEST, orCenter));
        Region orRegion = createRegion("fp_or_farm", orCenter);
        ItemStack halfIronHoe = new ItemStackImpl(Material.IRON_HOE, 1);
        Damageable meta = (Damageable) halfIronHoe.getItemMeta();
        meta.setDamage(Material.IRON_HOE.getMaxDurability() / 2);
        halfIronHoe.setItemMeta(meta);
        Chest orChest = (Chest) orCenter.getBlock().getState();
        orChest.getBlockInventory().clear();
        orChest.getBlockInventory().setItem(0, halfIronHoe);
        assertEquals(50, RegionChestUtil.getLowestToolDurabilityPercent(orRegion));
    }

    @Test
    public void fallbackConfigReplacesUpkeepSectionWithoutLeakingBundledReagents() throws Exception {
        File sandOverride = File.createTempFile("sand_pit", ".yml");
        sandOverride.deleteOnExit();
        Files.writeString(sandOverride.toPath(), """
                upkeep:
                  0:
                    tools:
                      - STONE_SHOVEL
                    output:
                      - SAND*4
                """);
        FileConfiguration merged = FallbackConfigUtil.getConfigFullPath(
                sandOverride, "/resources/hybrid/item-types/quarries/sand_pit.yml");
        merged.set("name", "fp_sand_pit");
        ItemManager.getInstance().loadRegionType(merged, "fp_sand_pit");
        RegionType type = (RegionType) ItemManager.getInstance().getItemType("fp_sand_pit");

        assertEquals(1, type.getUpkeeps().size());
        assertTrue("Bundled reagents must not leak into server upkeep",
                type.getUpkeeps().get(0).getReagents().isEmpty());

        Location center = new Location(world, 7040, 64, 7040);
        world.putBlock(7040, 64, 7040, createBlock(Material.CHEST, center));
        Region region = createRegion("fp_sand_pit", center);
        Chest chest = (Chest) center.getBlock().getState();
        chest.getBlockInventory().clear();
        chest.getBlockInventory().setItem(0, new ItemStackImpl(Material.STONE_SHOVEL, 1));

        assertTrue(region.runUpkeep(false));
        ItemStack shovel = chest.getBlockInventory().getItem(0);
        assertEquals(1, ((Damageable) shovel.getItemMeta()).getDamage());
    }

    @Test
    public void mergeToolRequirementsDeduplicatesReagentsAndTools() {
        List<List<CVItem>> reagents = List.of(List.of(CVItem.createCVItemFromString("STONE_SHOVEL")));
        List<List<CVItem>> tools = List.of(List.of(CVItem.createCVItemFromString("STONE_SHOVEL")));
        List<List<CVItem>> merged = Util.mergeToolRequirements(reagents, tools);
        assertEquals(1, merged.size());
    }

    @Test
    public void dailySecondsTillNextTickReturnsSecondsNotDividedByFifty() {
        FileConfiguration config = new YamlConfiguration();
        config.set("groups", new ArrayList<>(List.of("tradeshop")));
        config.set("build-radius", 2);
        config.set("period", "daily");
        config.set("upkeep.0.payout", 10);
        ItemManager.getInstance().loadRegionType(config, "fp_daily");

        Location center = new Location(world, 7050, 64, 7050);
        Region region = createRegion("fp_daily", center);
        long seconds = region.getSecondsTillNextTick();
        assertTrue("Expected seconds > 0 and <= 86400, got " + seconds,
                seconds >= 0 && seconds <= 86400);
        long expectedApprox = (86400000L + startOfTodayMillis() - System.currentTimeMillis()) / 1000L;
        assertTrue("Expected within 5s of " + expectedApprox + ", got " + seconds,
                Math.abs(seconds - expectedApprox) <= 5);
    }

    @Test
    public void runUpkeepWithoutInputChestMarksAllFourRecipesFailing() {
        FileConfiguration config = new YamlConfiguration();
        config.set("groups", new ArrayList<>(List.of("farm")));
        config.set("build-radius", 3);
        config.set("period", 60);
        config.set("upkeep.0.tools", new ArrayList<>(List.of("STONE_AXE")));
        config.set("upkeep.1.tools", new ArrayList<>(List.of("IRON_AXE")));
        config.set("upkeep.2.tools", new ArrayList<>(List.of("DIAMOND_AXE")));
        config.set("upkeep.3.tools", new ArrayList<>(List.of("NETHERITE_AXE")));
        ItemManager.getInstance().loadRegionType(config, "fp_missing_chest");

        Location center = new Location(world, 7060, 64, 7060);
        Block airBlock = createBlock(Material.AIR, center);
        world.putBlock(7060, 64, 7060, airBlock);
        Region region = createRegion("fp_missing_chest", center);

        assertFalse(region.runUpkeep(false));
        assertEquals(4, region.getFailingUpkeeps().size());
        assertTrue(region.getFailingUpkeeps().containsAll(List.of(0, 1, 2, 3)));
    }

    private static long startOfTodayMillis() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        return calendar.getTimeInMillis();
    }

    private static Region createRegion(String type, Location center) {
        HashMap<UUID, String> owners = new HashMap<>();
        owners.put(new UUID(1, 4), Constants.OWNER);
        Region region = new Region(type, owners, center, new int[] {5, 5, 5, 5, 5, 5}, new HashMap<>(), 0);
        RegionManager.getInstance().addRegion(region);
        return region;
    }
}
