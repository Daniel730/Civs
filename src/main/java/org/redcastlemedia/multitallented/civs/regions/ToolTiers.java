package org.redcastlemedia.multitallented.civs.regions;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.Material;
import org.redcastlemedia.multitallented.civs.items.CVItem;

/**
 * Lets a building work with a better tool than the one its recipe names. A tool with a recipe of its own in the
 * same building is left to that recipe, so each tool still belongs to a single one.
 */
public final class ToolTiers {

    private static final List<String> TIERS =
            List.of("WOODEN_", "GOLDEN_", "STONE_", "COPPER_", "IRON_", "DIAMOND_", "NETHERITE_");
    private static final Set<String> KINDS = Set.of("HOE", "AXE", "PICKAXE", "SHOVEL", "SWORD");

    private ToolTiers() {
    }

    /** Adds the better tools to the groups that ask for a plain tool, in place. */
    public static void acceptBetterTools(List<RegionUpkeep> upkeeps) {
        Set<Material> named = new HashSet<>();
        for (List<CVItem> group : toolGroups(upkeeps)) {
            for (CVItem item : group) {
                named.add(item.getMat());
            }
        }
        for (List<CVItem> group : toolGroups(upkeeps)) {
            for (CVItem item : new ArrayList<>(group)) {
                if (item.getDisplayName() == null) {
                    addBetter(group, item, named);
                }
            }
        }
    }

    private static void addBetter(List<CVItem> group, CVItem item, Set<Material> named) {
        String name = item.getMat().name();
        int tier = tier(name);
        if (tier < 0) {
            return;
        }
        String kind = name.substring(TIERS.get(tier).length());
        for (int i = tier + 1; i < TIERS.size(); i++) {
            Material better = Material.getMaterial(TIERS.get(i) + kind);
            if (better == null) {
                continue;
            }
            if (named.contains(better)) {
                return;
            }
            CVItem accepted = item.clone();
            accepted.setMat(better);
            group.add(accepted);
        }
    }

    private static int tier(String name) {
        for (int i = 0; i < TIERS.size(); i++) {
            if (name.startsWith(TIERS.get(i)) && KINDS.contains(name.substring(TIERS.get(i).length()))) {
                return i;
            }
        }
        return -1;
    }

    private static List<List<CVItem>> toolGroups(List<RegionUpkeep> upkeeps) {
        List<List<CVItem>> groups = new ArrayList<>();
        for (RegionUpkeep upkeep : upkeeps) {
            groups.addAll(upkeep.getTools());
            groups.addAll(upkeep.getReagents());
        }
        return groups;
    }
}
