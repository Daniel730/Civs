package org.redcastlemedia.multitallented.civs.regions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.file.FileConfiguration;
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

/** A pickaxe in a mine wears out one use per cycle; it is never eaten whole. */
public class MineToolTests extends TestUtil {

    private static final String MINES = "/resources/hybrid/item-types/mines/";
    private static final String[] ALL_MINES = {"amethyst", "coal", "copper", "diamond", "gold", "gunpowder",
            "iron", "lapis", "marine", "netherite", "obsidian", "quartz", "redstone"};

    @Before
    public void setup() {
        RegionManager.getInstance().reload();
    }

    @Test
    public void noMineConsumesATool() {
        for (String mine : ALL_MINES) {
            FileConfiguration config = FallbackConfigUtil.getConfigFullPath(null, MINES + mine + "_mine.yml");
            RegionType type = load(config, "tools_" + mine);
            assertTrue(mine + " has no upkeep", !type.getUpkeeps().isEmpty());
            for (RegionUpkeep upkeep : type.getUpkeeps()) {
                for (List<CVItem> group : upkeep.getInputs()) {
                    for (CVItem item : group) {
                        assertEquals(mine + " consumes " + item.getMat(), 0, item.getMat().getMaxDurability());
                    }
                }
            }
        }
    }

    @Test
    public void coalMineRunsOnAnIronPickaxeAlone() throws Exception {
        // Server files are merged key by key over the bundled ones, so bundled inputs leak into this.
        File serverFile = File.createTempFile("coal_mine", ".yml");
        serverFile.deleteOnExit();
        Files.writeString(serverFile.toPath(), """
                upkeep:
                  0:
                    tools: [STONE_PICKAXE]
                    output: ['COAL*6']
                  1:
                    tools: [IRON_PICKAXE]
                    output: ['COAL*8']
                """);
        load(FallbackConfigUtil.getConfigFullPath(serverFile, MINES + "coal_mine.yml"), "merged_coal_mine");

        assertMineOutput("merged_coal_mine", 6200, Material.IRON_PICKAXE, 8);
        assertMineOutput("merged_coal_mine", 6300, Material.STONE_PICKAXE, 6);
    }

    private static RegionType load(FileConfiguration config, String name) {
        config.set("name", name);
        ItemManager.getInstance().loadRegionType(config, name);
        return (RegionType) ItemManager.getInstance().getItemType(name);
    }

    private void assertMineOutput(String type, int x, Material pickaxe, int coal) {
        Location center = new Location(world, x, 64, x);
        Block chestBlock = createBlock(Material.CHEST, center);
        world.putBlock(x, 64, x, chestBlock);
        HashMap<UUID, String> owners = new HashMap<>();
        owners.put(new UUID(1, 4), Constants.OWNER);
        Region region = new Region(type, owners, center, new int[] {5, 5, 5, 5, 5, 5}, new HashMap<>(), 0);
        RegionManager.getInstance().addRegion(region);
        Chest chest = (Chest) center.getBlock().getState();
        chest.getBlockInventory().clear();
        chest.getBlockInventory().setItem(0, new ItemStackImpl(pickaxe, 1));

        assertTrue(pickaxe + " alone should run the mine", region.runUpkeep(false));

        int found = 0;
        ItemStack tool = null;
        for (ItemStack stack : chest.getBlockInventory().getContents()) {
            if (stack != null && stack.getType() == Material.COAL) {
                found += stack.getAmount();
            } else if (stack != null && stack.getType() == pickaxe) {
                tool = stack;
            }
        }
        assertEquals(coal, found);
        assertTrue(pickaxe + " should stay in the chest", tool != null);
        assertEquals(1, ((Damageable) tool.getItemMeta()).getDamage());
    }
}
