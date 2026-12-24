package org.redcastlemedia.multitallented.civs.regions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.Before;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.ItemStackImpl;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.util.Constants;

/** What a building keeps, uses up and makes on each cycle. */
public class ProductionCycleTests extends TestUtil {

    private Region region;
    private Inventory chest;

    @Before
    public void setup() {
        RegionManager.getInstance().reload();
    }

    @Test
    public void reagentsStayAndInputsAreUsedUp() {
        build("cycle_reagents", 17000, List.of("REDSTONE*64"), List.of(), List.of("GOLD_INGOT"), List.of("CLOCK"));
        chest.setItem(0, new ItemStackImpl(Material.REDSTONE, 64));
        chest.setItem(1, new ItemStackImpl(Material.GOLD_INGOT, 3));

        assertTrue(region.runUpkeep(false));
        assertTrue(region.runUpkeep(false));

        assertEquals(64, count(Material.REDSTONE));
        assertEquals(1, count(Material.GOLD_INGOT));
        assertEquals(2, count(Material.CLOCK));
    }

    @Test
    public void nothingIsLostWhenAStackFillsUp() {
        build("cycle_overflow", 17100, List.of(), List.of("STONE_AXE"), List.of(), List.of("OAK_LOG*14"));
        chest.setItem(0, new ItemStackImpl(Material.STONE_AXE, 1));

        for (int i = 0; i < 10; i++) {
            assertTrue(region.runUpkeep(false));
        }

        assertEquals(140, count(Material.OAK_LOG));
    }

    @Test
    public void outputThatFitsExactlyIsNotAFullChest() {
        build("cycle_exact", 17200, List.of(), List.of("STONE_AXE"), List.of(), List.of("OAK_LOG*4"));
        chest.setItem(0, new ItemStackImpl(Material.STONE_AXE, 1));
        chest.setItem(1, new ItemStackImpl(Material.OAK_LOG, 60));
        for (int i = 2; i < chest.getSize(); i++) {
            chest.setItem(i, new ItemStackImpl(Material.COBBLESTONE, 64));
        }

        assertTrue(region.runUpkeep(false));
        assertEquals(64, count(Material.OAK_LOG));
        assertFalse(region.runUpkeep(false));
        assertEquals(64, count(Material.OAK_LOG));
    }

    @Test
    public void betterToolRunsAFarmThatAsksForAStoneOne() {
        build("cycle_better", 17300, List.of("STONE_HOE"), List.of("STONE_HOE"), List.of(), List.of("WHEAT*8"));
        chest.setItem(0, new ItemStackImpl(Material.DIAMOND_HOE, 1));

        assertTrue(RegionInputChestFilter.isAllowedInInput(region, new ItemStackImpl(Material.DIAMOND_HOE, 1)));
        assertFalse(RegionInputChestFilter.isAllowedInInput(region, new ItemStackImpl(Material.WOODEN_HOE, 1)));
        assertFalse(RegionInputChestFilter.isAllowedInInput(region, new ItemStackImpl(Material.DIAMOND_AXE, 1)));
        assertTrue(region.runUpkeep(false));
        assertEquals(8, count(Material.WHEAT));
    }

    @Test
    public void toolWithItsOwnRecipeRunsOnlyThatOne() {
        FileConfiguration config = config(List.of(), List.of("STONE_HOE"), List.of(), List.of("CARROT*2"));
        config.set("upkeep.1.tools", List.of("IRON_HOE"));
        config.set("upkeep.1.output", List.of("CARROT*4"));
        config.set("upkeep.2.tools", List.of("DIAMOND_HOE"));
        config.set("upkeep.2.output", List.of("CARROT*8"));
        place(config, "cycle_tiers", 17400);

        assertHarvest(Material.STONE_HOE, 2);
        assertHarvest(Material.IRON_HOE, 4);
        assertHarvest(Material.DIAMOND_HOE, 8);
        assertHarvest(Material.NETHERITE_HOE, 8);
    }

    private void assertHarvest(Material hoe, int carrots) {
        chest.clear();
        chest.setItem(0, new ItemStackImpl(hoe, 1));
        assertTrue(region.runUpkeep(false));
        assertEquals(hoe.name(), carrots, count(Material.CARROT));
    }

    private void build(String type, int x, List<String> reagents, List<String> tools, List<String> input,
                       List<String> output) {
        place(config(reagents, tools, input, output), type, x);
    }

    private static FileConfiguration config(List<String> reagents, List<String> tools, List<String> input,
                                            List<String> output) {
        FileConfiguration config = new YamlConfiguration();
        config.set("upkeep.0.reagents", reagents);
        config.set("upkeep.0.tools", tools);
        config.set("upkeep.0.input", input);
        config.set("upkeep.0.output", output);
        return config;
    }

    private void place(FileConfiguration config, String type, int x) {
        config.set("build-radius", 3);
        config.set("period", 1);
        ItemManager.getInstance().loadRegionType(config, type);
        Location center = new Location(world, x, 64, x);
        world.putBlock(x, 64, x, createBlock(Material.CHEST, center));
        HashMap<UUID, String> owners = new HashMap<>();
        owners.put(new UUID(1, 4), Constants.OWNER);
        region = new Region(type, owners, center, new int[] {5, 5, 5, 5, 5, 5}, new HashMap<>(), 0);
        RegionManager.getInstance().addRegion(region);
        chest = ((Chest) center.getBlock().getState()).getBlockInventory();
        chest.clear();
    }

    private int count(Material material) {
        int count = 0;
        for (ItemStack stack : chest.getContents()) {
            if (stack != null && stack.getType() == material) {
                count += stack.getAmount();
            }
        }
        return count;
    }
}
