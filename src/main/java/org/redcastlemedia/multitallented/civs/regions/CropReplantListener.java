package org.redcastlemedia.multitallented.civs.regions;

import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.CivsSingleton;

/**
 * A ripe crop picked by hand in a farm is planted again with one of its own seeds, so picking it doesn't leave the
 * farm short of blocks and stopped. Sneaking picks it without planting.
 */
@CivsSingleton
public class CropReplantListener implements Listener {

    private static final Map<Material, Material> SEEDS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.COCOA, Material.COCOA_BEANS,
            Material.NETHER_WART, Material.NETHER_WART);

    public static void getInstance() {
        Bukkit.getPluginManager().registerEvents(new CropReplantListener(), Civs.getInstance());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropPicked(BlockDropItemEvent event) {
        Material seed = SEEDS.get(event.getBlockState().getType());
        if (seed == null || event.getPlayer().isSneaking()
                || !(event.getBlockState().getBlockData() instanceof Ageable crop)
                || crop.getAge() < crop.getMaximumAge()) {
            return;
        }
        Block block = event.getBlock();
        if (!RegionChestUtil.isFarmRegion(RegionManager.getInstance().getRegionAt(block.getLocation()))
                || !takeSeed(event, seed)) {
            return;
        }
        Ageable sprout = (Ageable) crop.clone();
        sprout.setAge(0);
        Bukkit.getScheduler().runTask(Civs.getInstance(), () -> {
            if (block.getType().isAir() && sprout.isSupported(block)) {
                block.setBlockData(sprout);
            } else {
                block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(seed));
            }
        });
    }

    private static boolean takeSeed(BlockDropItemEvent event, Material seed) {
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            if (stack.getType() != seed) {
                continue;
            }
            if (stack.getAmount() > 1) {
                stack.setAmount(stack.getAmount() - 1);
                item.setItemStack(stack);
            } else {
                event.getItems().remove(item);
            }
            return true;
        }
        return false;
    }
}
