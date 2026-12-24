package org.redcastlemedia.multitallented.civs.towns;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.ConfigManager;
import org.redcastlemedia.multitallented.civs.items.ItemManager;

public class RingBuilder {
    private static final int Y_LEVEL = 80;
    private static final int LOWEST_GROUND = 64;
    private final Town town;

    public RingBuilder(Town town) {
        this.town = town;
    }

    public void createRing() {
        if (Civs.getInstance() == null) {
            return;
        }

        //Check if super-region has the effect
        TownType townType = (TownType) ItemManager.getInstance().getItemType(town.getType());
        if (townType == null) {
            return;
        }

        final Location l = town.getLocation();
        int baseY = Math.max(l.getWorld().getHighestBlockAt(l).getY(), LOWEST_GROUND);
        baseY = baseY + Y_LEVEL > l.getWorld().getMaxHeight() ? l.getWorld().getMaxHeight() - 1 : baseY + Y_LEVEL;
        final int yL = baseY;
        final int radius = townType.getBuildRadius();
        final World world = l.getWorld();
        final Material material = ConfigManager.getInstance().getTownRingMat();
        for (int[] column : columns(l, radius)) {
            world.getBlockAt(column[0], yL, column[1]).setType(material);
        }
    }

    /** The x and z of every block of a ring. */
    static Collection<int[]> columns(Location centre, int radius) {
        Map<String, int[]> columns = new HashMap<>();
        int cx = (int) centre.getX();
        int cz = (int) centre.getZ();
        for (int near = 0; near <= radius; near++) {
            int far = (int) Math.sqrt(radius * radius - near * near);
            for (int a : new int[] {near, -near}) {
                for (int b : new int[] {far, -far}) {
                    columns.put((cx + a) + ":" + (cz + b), new int[] {cx + a, cz + b});
                    columns.put((cx + b) + ":" + (cz + a), new int[] {cx + b, cz + a});
                }
            }
        }
        return columns.values();
    }

    public void destroyRing(boolean destroyAll, boolean useGravel) {
        if (Civs.getInstance() == null) {
            return;
        }
        if (!ConfigManager.getInstance().isTownRingsCrumbleToGravel()) {
            useGravel = false;
        }
        final boolean finalUseGravel = useGravel;
        removeOuterRing(useGravel);

        if (!destroyAll) {
            return;
        }

        List<Location> childLocations = town.getChildLocations();
        if (childLocations == null || childLocations.isEmpty()) {
            return;
        }
        TownType townType = (TownType) ItemManager.getInstance().getItemType(town.getType());
        long delay = (long) townType.getBuildRadius() * 2;
        for (Location l : childLocations) {

            final Location loc = l;
            if (townType.getChild() == null) {
                return;
            }

            townType = (TownType) ItemManager.getInstance().getItemType(townType.getChild());
            final TownType srType = townType;
            if (townType == null) {
                return;
            }

            Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(Civs.getInstance(),
                new Runnable() {

                    @Override
                    public void run() {
                        removeRing(loc, srType.getBuildRadius(), finalUseGravel);
                    }

                }, delay);
            delay += townType.getBuildRadius() * 2;
        }
    }

    private void removeOuterRing(boolean useGravel) {
        TownType townType = (TownType) ItemManager.getInstance().getItemType(town.getType());
        final int radius = townType.getBuildRadius();
        removeRing(town.getLocation(), radius, useGravel);
    }

    private void removeRing(final Location l, final int radius, boolean setGravel) {
        if (Civs.getInstance() == null) {
            return;
        }
        final World world = l.getWorld();
        if (world == null) {
            return;
        }
        clearRing(world, columns(l, radius), ConfigManager.getInstance().getTownRingMat(),
                setGravel ? Material.GRAVEL : Material.AIR);
    }

    /**
     * Clears the ring at whatever height it was made: the ground of the centre, which decided it, may have
     * changed since. A height with only a few ring blocks is another ring that crosses this one, and stays.
     */
    static void clearRing(World world, Collection<int[]> columns, Material ring, Material left) {
        for (int y = LOWEST_GROUND + Y_LEVEL; y < world.getMaxHeight(); y++) {
            List<Block> found = new ArrayList<>();
            for (int[] column : columns) {
                Block block = world.getBlockAt(column[0], y, column[1]);
                if (block.getType() == ring) {
                    found.add(block);
                }
            }
            if (found.size() * 2 > columns.size()) {
                found.forEach(block -> block.setType(left));
            }
        }
    }
}
