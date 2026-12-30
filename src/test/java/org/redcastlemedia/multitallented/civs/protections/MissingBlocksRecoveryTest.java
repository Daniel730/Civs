package org.redcastlemedia.multitallented.civs.protections;

import org.bukkit.Material;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.items.CVItem;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MissingBlocksRecoveryTest {

    @Test
    public void singleQtyOrGroupClearsEntireGroup() {
        List<List<CVItem>> missing = new ArrayList<>();
        missing.add(new ArrayList<>(List.of(
                new CVItem(Material.OAK_PLANKS, 1),
                new CVItem(Material.SPRUCE_PLANKS, 1),
                new CVItem(Material.BIRCH_PLANKS, 1)
        )));

        assertTrue(ProtectionHandler.applyPlacedBlockToMissingBlocks(missing, Material.OAK_PLANKS));
        assertTrue(missing.isEmpty());
    }

    @Test
    public void multiQtyOrGroupDecrementsAllEntriesThenClears() {
        List<List<CVItem>> missing = new ArrayList<>();
        missing.add(new ArrayList<>(List.of(
                new CVItem(Material.OAK_LOG, 2),
                new CVItem(Material.SPRUCE_LOG, 2)
        )));

        assertTrue(ProtectionHandler.applyPlacedBlockToMissingBlocks(missing, Material.SPRUCE_LOG));
        assertEquals(1, missing.size());
        assertEquals(1, missing.get(0).get(0).getQty());
        assertEquals(1, missing.get(0).get(1).getQty());

        assertTrue(ProtectionHandler.applyPlacedBlockToMissingBlocks(missing, Material.OAK_LOG));
        assertTrue(missing.isEmpty());
    }

    @Test
    public void multipleOuterGroupsClearOnlyMatchingGroup() {
        List<List<CVItem>> missing = new ArrayList<>();
        missing.add(new ArrayList<>(List.of(
                new CVItem(Material.OAK_LOG, 1),
                new CVItem(Material.SPRUCE_LOG, 1)
        )));
        missing.add(new ArrayList<>(List.of(
                new CVItem(Material.CHEST, 1)
        )));

        assertTrue(ProtectionHandler.applyPlacedBlockToMissingBlocks(missing, Material.OAK_LOG));
        assertEquals(1, missing.size());
        assertEquals(Material.CHEST, missing.get(0).get(0).getMat());

        assertTrue(ProtectionHandler.applyPlacedBlockToMissingBlocks(missing, Material.CHEST));
        assertTrue(missing.isEmpty());
    }

    @Test
    public void unrelatedBlockLeavesMissingBlocksUntouched() {
        List<List<CVItem>> missing = new ArrayList<>();
        missing.add(new ArrayList<>(List.of(
                new CVItem(Material.OAK_PLANKS, 1),
                new CVItem(Material.SPRUCE_PLANKS, 1)
        )));

        assertFalse(ProtectionHandler.applyPlacedBlockToMissingBlocks(missing, Material.DIRT));
        assertEquals(1, missing.size());
        assertEquals(2, missing.get(0).size());
    }
}
