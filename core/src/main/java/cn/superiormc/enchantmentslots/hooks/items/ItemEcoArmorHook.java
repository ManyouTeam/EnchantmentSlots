package cn.superiormc.enchantmentslots.hooks.items;

import cn.superiormc.enchantmentslots.managers.ConfigManager;
import com.willfp.ecoarmor.sets.ArmorSet;
import com.willfp.ecoarmor.sets.ArmorSets;
import com.willfp.ecoarmor.sets.ArmorSlot;
import com.willfp.ecoarmor.sets.ArmorUtils;
import com.willfp.ecoarmor.upgrades.Tier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ItemEcoArmorHook extends AbstractItemHook {

    public ItemEcoArmorHook() {
        super("EcoArmor");
    }

    @Override
    public ItemStack getHookItemByID(Player player, String hookItemID) {
        String[] parts = hookItemID.split(";;", -1);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return returnNullItem(hookItemID);
        }
        ArmorSet armorSet = ArmorSets.getByID(parts[0]);
        if (armorSet == null) {
            return returnNullItem(hookItemID);
        }
        ArmorSlot armorSlot = ArmorSlot.getSlot(parts[1].toUpperCase());
        if (armorSlot == null) {
            return returnNullItem(hookItemID);
        }
        return armorSet.getItemStack(armorSlot);
    }

    @Override
    public String getIDByItemStack(ItemStack hookItem) {
        ArmorSet tempVal1 = ArmorUtils.getSetOnItem(hookItem);
        if (tempVal1 == null) {
            return null;
        } else {
            String tempVal2 = tempVal1.getId();
            ArmorSlot tempVal3 = ArmorSlot.getSlot(hookItem);
            if (tempVal3 == null) {
                return null;
            }
            return tempVal2 + ";;" + tempVal3;
        }
    }

    @Override
    public String getSimplyIDByItemStack(ItemStack hookItem) {
        if (ConfigManager.configManager.getBoolean("settings.use-tier-identify-slots", false)) {
            String quality = getItemQuality(hookItem);
            if (quality != null) {
                return quality;
            }
        }
        ArmorSet tempVal1 = ArmorUtils.getSetOnItem(hookItem);
        if (tempVal1 != null) {
            return tempVal1.getID();
        }
        return null;
    }

    @Override
    public String getItemQuality(ItemStack item) {
        if (ArmorUtils.getSetOnItem(item) == null) {
            return null;
        }
        Tier tier = ArmorUtils.getTier(item);
        return tier == null ? null : tier.getID();
    }
}
