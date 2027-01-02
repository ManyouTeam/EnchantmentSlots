package cn.superiormc.enchantmentslots.methods;

import cn.superiormc.enchantmentslots.EnchantmentSlots;
import cn.superiormc.enchantmentslots.managers.ConfigManager;
import cn.superiormc.enchantmentslots.managers.HookManager;
import cn.superiormc.enchantmentslots.managers.LicenseManager;
import cn.superiormc.enchantmentslots.utils.CommonUtil;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AddLore {

    public static String lorePrefix;

    public static ItemStack autoAddLore(ItemStack item, Player player, boolean inPlayerInventory) {
        if (!ConfigManager.configManager.canModifyInventory(player, inPlayerInventory)) {
            return item;
        }
        if (ConfigManager.configManager.isAutoAddLore(item)) {
            SlotUtil.setSlot(item, player, false);
        }
        return addLore(item, player);
    }

    public static ItemStack addLore(ItemStack item, Player player) {
        if (!LicenseManager.licenseManager.valid) {
            return item;
        }
        if (ConfigManager.configManager.getBoolean("settings.add-lore.black-creative", true) && player.getGameMode() == GameMode.CREATIVE) {
            return item;
        }
        List<String> itemLore;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        int slot = SlotUtil.getSlot(meta);
        if (ConfigManager.configManager.getBoolean("settings.add-lore.placeholder.auto-parse", true)) {
            item.setItemMeta(AddLore.parseLore(item, meta, player, slot > 0));
        }
        if (!ConfigManager.configManager.canDisplay(item)) {
            return item;
        }
        boolean noSlot = slot == 0;
        if (noSlot) {
            if (!ConfigManager.configManager.getBoolean("settings.add-lore.enable-for-no-slot", true)) {
                return item;
            }
            if (item.hasItemFlag(ItemFlag.HIDE_ENCHANTS) || item.hasItemFlag(CommonUtil.getHideStoredEnchants())) {
                return item;
            }
        }
        String displayValuePath = noSlot
                ? "settings.add-lore.display-value-with-no-slot"
                : "settings.add-lore.display-value";
        List<String> lore = ConfigManager.configManager.getStringList(player, displayValuePath);
        if (lore.isEmpty()) {
            return item;
        }
        if (meta.hasLore()) {
            itemLore = EnchantmentSlots.methodUtil.getItemLore(meta);
        } else {
            itemLore = new ArrayList<>();
        }
        if (ConfigManager.configManager.getBoolean("settings.add-lore.remove-lore-first", true)) {
            itemLore.removeIf(tempVal1 -> tempVal1.contains(lorePrefix));
        }
        int originalLines = itemLore.size();
        int index = 0;
        if (!ConfigManager.configManager.getBoolean("settings.add-lore.at-first-or-last", false)) {
            index = itemLore.size();
        }
        Map<Enchantment, Integer> enchantments = EnchantsUtil.getEnchantments(item, true);
        for (String line : lore) {
            if (line.equals("{enchants}")) {
                for (Enchantment enchantment : enchantments.keySet()) {
                    List<String> values = getEnchantLore(item, enchantment, enchantments.get(enchantment), player, true, slot > 0);
                    itemLore.addAll(index, values);
                    index += values.size();
                }
                if (!enchantments.isEmpty()) {
                    if (meta instanceof EnchantmentStorageMeta) {
                        meta.addItemFlags(CommonUtil.getHideStoredEnchants());
                    }
                    meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                }
                continue;
            }
            if (line.equals("{empty_slots}")) {
                int i = slot - EnchantsUtil.getUsedSlot(enchantments.keySet());
                while (i > 0) {
                    String value = ConfigManager.configManager.getString(player, "settings.add-lore.placeholder.empty-slots.format",
                            "&7  --- Empty Slot ---");
                    value = lorePrefix + value;
                    itemLore.add(index, value);
                    index++;
                    i--;
                }
                continue;
            }
            line = lorePrefix + line;
            itemLore.add(index, CommonUtil.modifyString(player, line,
                    "slot_count_icon", slotCountIcon(EnchantsUtil.getUsedSlot(enchantments.keySet()), slot),
                    "slot_amount", String.valueOf(slot),
                    "enchant_amount", String.valueOf(enchantments.size()),
                    "used_slot_amount", String.valueOf(EnchantsUtil.getUsedSlot(enchantments.keySet()))));
            index++;

        }
        EnchantmentSlots.methodUtil.setItemLore(meta, itemLore, player);
        item.setItemMeta(meta);
        if (itemLore.size() > originalLines) {
            EnchantmentSlots.methodUtil.preserveTooltipLines(item);
        }
        return item;
    }

    public static ItemStack removeLore(ItemStack item, Player player) {
        List<String> itemLore;
        ItemMeta meta = item.getItemMeta();
        if (meta.hasLore()) {
            itemLore = EnchantmentSlots.methodUtil.getItemLore(meta);
        } else {
            itemLore = new ArrayList<>();
        }
        itemLore.removeIf(tempVal1 -> tempVal1.contains(lorePrefix));
        EnchantmentSlots.methodUtil.setItemLore(meta, itemLore, player);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack parseLore(ItemStack item, Player player) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        item.setItemMeta(parseLore(item, meta, player));
        return item;
    }

    public static ItemMeta parseLore(ItemStack item, ItemMeta meta, Player player) {
        return parseLore(item, meta, player, true);
    }

    public static ItemMeta parseLore(ItemStack item, ItemMeta meta, Player player, boolean hasSlot) {
        if (!LicenseManager.licenseManager.valid) {
            return meta;
        }
        List<String> itemLore = new ArrayList<>();
        List<String> newLore = new ArrayList<>();
        if (meta.hasLore()) {
            itemLore = EnchantmentSlots.methodUtil.getItemLore(meta);
        }
        int slot = SlotUtil.getSlot(meta);
        Map<Enchantment, Integer> enchantments = EnchantsUtil.getEnchantments(meta, true);
        if (itemLore != null) {
            for (String str : itemLore) {
                if (str.contains("{enchants}")) {
                    for (Enchantment enchantment : enchantments.keySet()) {
                        newLore.addAll(getEnchantLore(item, enchantment, enchantments.get(enchantment), player, false, hasSlot));
                    }
                    continue;
                }
                if (str.contains("{empty_slots}")) {
                    int i = slot - EnchantsUtil.getUsedSlot(enchantments.keySet());
                    while (i > 0) {
                        newLore.add(ConfigManager.configManager.getString(player, "settings.add-lore.placeholder.empty-slots.format",
                                "&7  --- Empty Slot ---"));
                        i--;
                    }
                    continue;
                }
                newLore.add(CommonUtil.modifyString(player, str,
                        "slot_count_icon", slotCountIcon(EnchantsUtil.getUsedSlot(enchantments.keySet()), slot),
                        "slot_amount", String.valueOf(slot),
                        "enchant_amount", String.valueOf(enchantments.size()),
                        "used_slot_amount", String.valueOf(EnchantsUtil.getUsedSlot(enchantments.keySet()))));
            }
        }
        EnchantmentSlots.methodUtil.setItemLore(meta, newLore, player);
        return meta;
    }

    private static String slotCountIcon(int used, int total) {
        String count = used + "/" + total;
        ConfigurationSection icons = ConfigManager.configManager.config.getConfigurationSection("slot-count-icons");
        if (icons == null) {
            return count;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count.length(); i++) {
            String digit = String.valueOf(count.charAt(i));
            result.append(icons.getString(digit, digit));
        }
        return result.toString();
    }

    private static List<String> getEnchantLore(ItemStack item, Enchantment enchantment, int level, Player player, boolean addPrefix, boolean hasSlot) {
        List<String> result = new ArrayList<>();
        List<String> description = getEnchantDescription(item, enchantment, player);
        String firstDescription = description.isEmpty() ? "" : description.get(0);
        String prefix = addPrefix ? lorePrefix : "";
        String valuePath = hasSlot ? "settings.add-lore.placeholder.enchants.format" : "settings.add-lore.placeholder.enchants.no-slot-format";
        String icon = ConfigManager.configManager.config.getString("enchant-icons." + enchantment.getKey(),
                ConfigManager.configManager.config.getString("enchant-icons.default", ""));
        String value = ConfigManager.configManager.getString(player, valuePath,
                "&6  {enchant_name}",
                "enchant_icon", icon,
                "enchant_name", HookManager.hookManager.getEnchantName(item, enchantment, player, true),
                "enchant_raw_name", HookManager.hookManager.getEnchantName(item, enchantment, player, false),
                "enchant_level", EnchantsUtil.getEnchantmentLevelPlaceholder(enchantment, level, player),
                "enchant_level_roman", EnchantsUtil.getEnchantmentLevelRomanPlaceholder(enchantment, level),
                "enchant_used_slot", EnchantsUtil.getUsedSlotPlaceholder(enchantment, player),
                "enchant_description", firstDescription);
        result.add(prefix + value);
        if (!description.isEmpty()) {
            String descriptionPath = hasSlot ? "settings.add-lore.placeholder.enchants.description.format" : "settings.add-lore.placeholder.enchants.description.no-slot-format";
            String descriptionFormat = ConfigManager.configManager.getString(player,
                    descriptionPath,
                    "&7    {enchant_description}");
            if (!descriptionFormat.isEmpty()) {
                for (String line : description) {
                    result.add(prefix + CommonUtil.modifyString(player, descriptionFormat,
                            "enchant_description", line,
                            "enchant_icon", icon,
                            "enchant_name", HookManager.hookManager.getEnchantName(item, enchantment, player, true),
                            "enchant_raw_name", HookManager.hookManager.getEnchantName(item, enchantment, player, false),
                            "enchant_level", EnchantsUtil.getEnchantmentLevelPlaceholder(enchantment, level, player),
                            "enchant_level_roman", EnchantsUtil.getEnchantmentLevelRomanPlaceholder(enchantment, level),
                            "enchant_used_slot", EnchantsUtil.getUsedSlotPlaceholder(enchantment, player)));
                }
            }
        }
        return result;
    }

    private static List<String> getEnchantDescription(ItemStack item, Enchantment enchantment, Player player) {
        List<String> result = new ArrayList<>();
        if (!ConfigManager.configManager.getBoolean("settings.add-lore.placeholder.enchants.description.enabled", false)) {
            return result;
        }
        if (!EnchantDescriptionDisplay.canDisplay(player)) {
            return result;
        }
        for (String line : HookManager.hookManager.getEnchantDescription(item, enchantment, player)) {
            if (line == null || line.isEmpty()) {
                continue;
            }
            String[] splitLines = line.split("\\r?\\n|;;");
            for (String splitLine : splitLines) {
                if (!splitLine.isEmpty()) {
                    result.add(splitLine);
                }
            }
        }
        return result;
    }
}
