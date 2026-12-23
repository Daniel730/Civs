package org.redcastlemedia.multitallented.civs.regions;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.ConfigManager;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.localization.LocaleManager;

/**
 * Throttled chat tips when a region's upkeep is stuck (missing tools/inputs or full output).
 */
public final class RegionUpkeepNotifier {

    private static final Map<String, Long> LAST_NOTIFY_MS = new ConcurrentHashMap<>();

    private RegionUpkeepNotifier() {
    }

    public static void maybeNotifyOwners(Region region) {
        if (region == null || !ConfigManager.getInstance().isRegionUpkeepChatTips()) {
            return;
        }
        RegionType regionType = (RegionType) ItemManager.getInstance().getItemType(region.getType());
        if (!isStuck(region.getFailingUpkeeps().size(), regionType == null ? 0 : regionType.getUpkeeps().size())) {
            return;
        }
        long now = System.currentTimeMillis();
        long cooldownMs = ConfigManager.getInstance().getRegionUpkeepTipCooldownSeconds() * 1000L;
        String key = region.getId();
        Long last = LAST_NOTIFY_MS.get(key);
        if (last != null && now - last < cooldownMs) {
            return;
        }

        List<String> missing = RegionChestUtil.summarizeMissingUpkeepMaterials(region, regionType);
        boolean outputFull = missing.isEmpty();

        boolean sent = false;
        for (UUID ownerId : region.getOwners()) {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner == null || !owner.isOnline()) {
                continue;
            }
            String displayName = regionType != null ? regionType.getDisplayName(owner) : region.getType();
            String message;
            if (outputFull) {
                message = LocaleManager.getInstance()
                        .getTranslation(owner, "region-upkeep-output-full")
                        .replace("$1", displayName);
            } else {
                message = LocaleManager.getInstance()
                        .getTranslation(owner, "region-upkeep-missing")
                        .replace("$1", displayName);
            }
            owner.sendMessage(withItemNames(Civs.getPrefix() + message, missing));
            sent = true;
        }
        if (sent) {
            LAST_NOTIFY_MS.put(key, now);
        }
    }

    /** Most farms have one upkeep per tool and need only one of them, so one that fails does not stop the region. */
    static boolean isStuck(int failingUpkeeps, int upkeeps) {
        return failingUpkeeps > 0 && failingUpkeeps >= upkeeps;
    }

    /** Puts the items where "$2" is, with the name each player's own game gives them. */
    static Component withItemNames(String message, List<String> materials) {
        Component names = Component.join(JoinConfiguration.commas(true), materials.stream().map(name -> {
            Material material = Material.getMaterial(name);
            return material == null ? Component.text(name) : Component.translatable(material.translationKey());
        }).toList());
        return LegacyComponentSerializer.legacySection().deserialize(message)
                .replaceText(b -> b.matchLiteral("$2").replacement(names));
    }

    /** Test helper. */
    static void clearCooldowns() {
        LAST_NOTIFY_MS.clear();
    }
}
