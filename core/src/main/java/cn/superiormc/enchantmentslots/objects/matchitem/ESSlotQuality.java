package cn.superiormc.enchantmentslots.objects.matchitem;

import cn.superiormc.enchantmentslots.managers.ConfigManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class ESSlotQuality extends AbstractMatchItemRule {

    @Override
    public boolean getMatch(ConfigurationSection section, ItemStack item, ItemMeta meta) {
        String quality = ConfigManager.configManager.getSlotQuality(item);
        return quality != null && section.getList("slot-quality", List.of()).contains(quality);
    }

    @Override
    public boolean configNotContains(ConfigurationSection section) {
        return !section.contains("slot-quality");
    }
}
