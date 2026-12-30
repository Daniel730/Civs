package org.redcastlemedia.multitallented.civs.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.util.Util;

import lombok.Getter;
import lombok.NonNull;

public class CVInventory {
    @Getter
    private final Location location;
    private Inventory inventory;
    @Getter
    private int size;
    @Getter
    private boolean valid = true;

    protected CVInventory(@NonNull Location location) {
        this.location = location;
        setInventory();
        if (this.valid) {
            update();
        } else {
            this.size = 27;
        }
    }

    public void setInventory() {
        if (location.getWorld() == null ||
                Bukkit.getWorld(location.getWorld().getUID()) == null) {
            this.valid = false;
            return;
        }
        Block block = this.location.getBlock();
        Material type = block.getType();
        if (type != Material.CHEST && type != Material.TRAPPED_CHEST) {
            this.valid = false;
            return;
        }
        try {
            Chest chest = (Chest) block.getState();
            this.inventory = chest.getInventory();
            this.size = this.inventory.getSize();
            this.valid = true;
        } catch (Exception e) {
            this.valid = false;
        }
    }

    public void update() {
        setInventory();
    }

    public int firstEmpty() {
        update();
        if (!this.valid) {
            return -1;
        }
        return this.inventory.firstEmpty();
    }

    public ItemStack getItem(int i) {
        update();
        if (!this.valid) {
            return null;
        }
        return this.inventory.getItem(i);
    }

    public void setItem(int i, ItemStack itemStack) {
        update();
        if (!this.valid) {
            return;
        }
        this.inventory.setItem(i, itemStack);
    }

    public ItemStack[] getContents() {
        update();
        if (!this.valid) {
            return new ItemStack[0];
        }
        return this.inventory.getContents();
    }

    public Map<Integer, ItemStack> checkAddItems(ItemStack... itemStacks) {
        return addOrCheckItems(false, itemStacks);
    }
    public Map<Integer, ItemStack> addItem(ItemStack... itemStackParams) {
        return addOrCheckItems(true, itemStackParams);
    }
    private Map<Integer, ItemStack> addOrCheckItems(boolean modify, ItemStack... itemStackParams) {
        if (modify) {
            if (!this.valid) {
                return new HashMap<>();
            }
            update();
            return this.inventory.addItem(itemStackParams);
        } else {
            update();
        }
        if (this.inventory == null) {
            Civs.logger.log(Level.WARNING, "Invalid region at {0} {1}x {2}y {3}z",
                    new Object[] {this.location.getWorld().getName(),
                            this.location.getX(), this.location.getY(), this.location.getZ()});
            return new HashMap<>();
        }
        HashMap<Integer, ItemStack> returnItems = new HashMap<>();
        // Copies: this only checks, so the caller's stacks must keep their amounts
        ArrayList<ItemStack> itemStacks = new ArrayList<>();
        for (ItemStack itemStack : itemStackParams) {
            itemStacks.add(itemStack.clone());
        }
        Map<Integer, ItemStack> contentsToModify;
        contentsToModify = new HashMap<>();
        for (int i = 0; i < this.inventory.getSize(); i++) {
            ItemStack item = this.inventory.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                contentsToModify.put(i, new ItemStack(item));
            }
        }

        int index = 0;
        while(!itemStacks.isEmpty()) {
            boolean itemAdded = false;
            for (int i = 0; i < getSize(); i++) {
                if (itemStacks.isEmpty()) {
                    return returnItems;
                }
                itemAdded = adjustItemToAdd(itemStacks, contentsToModify, i);
                if (itemAdded) {
                    break;
                }
            }
            if (!itemAdded) {
                returnItems.put(index, itemStacks.get(0));
                index++;
                itemStacks.remove(0);
            }
        }
        return returnItems;
    }

    private boolean adjustItemToAdd(ArrayList<ItemStack> itemStacks,
                                    Map<Integer, ItemStack> contentsToModify, int i) {
        ItemStack currentStack = itemStacks.get(0);
        ItemStack slot = contentsToModify.get(i);
        if (slot == null) {
            contentsToModify.put(i, currentStack);
            itemStacks.remove(0);
            return true;
        }
        if (!slot.isSimilar(currentStack)) {
            return false;
        }
        int moved = Math.min(slot.getMaxStackSize() - slot.getAmount(), currentStack.getAmount());
        if (moved < 1) {
            return false;
        }
        slot.setAmount(slot.getAmount() + moved);
        if (moved == currentStack.getAmount()) {
            itemStacks.remove(0);
            return true;
        }
        currentStack.setAmount(currentStack.getAmount() - moved);
        return false;
    }

    public Map<Integer, ItemStack> removeItem(ItemStack... itemStackParams) {
        if (!this.valid) {
            return new HashMap<>();
        }
        update();
        return this.inventory.removeItem(itemStackParams);
    }

    public boolean contains(Material material) {
        if (material == null) {
            return false;
        }
        update();
        if (!this.valid) {
            return false;
        }
        return this.inventory.contains(material);
    }
}
