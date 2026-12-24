package org.redcastlemedia.multitallented.civs.towns;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.TestUtil;

public class RingBuilderTest {

    private final Map<String, Material> blocks = new HashMap<>();
    private final World world = mock(World.class);

    @BeforeClass
    public static void onBeforeEverything() {
        TestUtil.serverSetup();
    }

    @Before
    public void setup() {
        when(world.getMaxHeight()).thenReturn(200);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(call -> {
            String at = call.getArgument(0) + "," + call.getArgument(1) + "," + call.getArgument(2);
            Block block = mock(Block.class);
            when(block.getType()).thenReturn(blocks.getOrDefault(at, Material.AIR));
            doAnswer(set -> blocks.put(at, set.getArgument(0))).when(block).setType(any(Material.class));
            return block;
        });
    }

    private Collection<int[]> ring(int x, int y, int radius) {
        Collection<int[]> columns = RingBuilder.columns(new Location(world, x, 70, 0), radius);
        columns.forEach(c -> blocks.put(c[0] + "," + y + "," + c[1], Material.GLOWSTONE));
        return columns;
    }

    private long glowing(int y) {
        return blocks.entrySet().stream().filter(e -> e.getValue() == Material.GLOWSTONE
                && e.getKey().split(",")[1].equals("" + y)).count();
    }

    @Test
    public void clearsTheRingAtAnyHeightAndKeepsTheOthers() {
        Collection<int[]> old = ring(0, 149, 10);
        Collection<int[]> bigger = ring(0, 164, 15);
        Collection<int[]> neighbour = ring(12, 170, 10);

        RingBuilder.clearRing(world, old, Material.GLOWSTONE, Material.AIR);

        assertEquals(0, glowing(149));
        assertEquals(bigger.size(), glowing(164));
        assertEquals("a ring that crosses this one", neighbour.size(), glowing(170));
    }
}
