package cn.superiormc.enchantmentslots.hooks.items;

import cn.superiormc.enchantmentslots.managers.ConfigManager;
import io.lumine.mythic.lib.api.item.NBTItem;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.ItemTier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ItemMMOItemsHook extends AbstractItemHook {

    public ItemMMOItemsHook() {
        super("MMOItems");
    }

    @Override
    public ItemStack getHookItemByID(Player player, String hookItemID) {
        if (hookItemID.split(";;").length != 2) {
            return returnNullItem(hookItemID);
        }
        ItemStack resultItem = MMOItems.plugin.getItem(hookItemID.split(";;")[0], hookItemID.split(";;")[1]);
        if (resultItem == null) {
            return returnNullItem(hookItemID);
        }
        return resultItem;
    }

    @Override
    public String getIDByItemStack(ItemStack hookItem) {
        String id = MMOItems.getID(hookItem);
        if (id == null || id.isEmpty()) {
            return null;
        }
        String type = MMOItems.getTypeName(hookItem);
        return type == null || type.isEmpty() ? null : type + ";;" + id;
    }

    @Override
    public String getSimplyIDByItemStack(ItemStack hookItem) {
        if (ConfigManager.configManager.getBoolean("settings.use-tier-identify-slots", false)) {
            String quality = getItemQuality(hookItem);
            if (quality != null) {
                return quality;
            }
        }
        String id = MMOItems.getID(hookItem);
        return id == null || id.isEmpty() ? null : id;
    }

    @Override
    public String getItemQuality(ItemStack item) {
        String id = MMOItems.getID(item);
        if (id == null || id.isEmpty()) {
            return null;
        }
        ItemTier tier = ItemTier.ofItem(NBTItem.get(item));
        return tier == null ? null : tier.getId();
    }
}
