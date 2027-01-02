package cn.superiormc.enchantmentslots.objects.matchitem;

import cn.superiormc.enchantmentslots.managers.HookManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class Quality extends AbstractMatchItemRule {

    @Override
    public boolean getMatch(ConfigurationSection section, ItemStack item, ItemMeta meta) {
        String quality = HookManager.hookManager.getItemQuality(item);
        return quality != null && section.getList("quality", List.of()).contains(quality);
    }

    @Override
    public boolean configNotContains(ConfigurationSection section) {
        return !section.contains("quality");
    }
}
