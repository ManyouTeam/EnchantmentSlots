package cn.superiormc.enchantmentslots.utils;

import cn.superiormc.enchantmentslots.EnchantmentSlots;
import cn.superiormc.enchantmentslots.managers.ErrorManager;
import cn.superiormc.enchantmentslots.managers.HookManager;
import com.google.common.base.Enums;
import com.google.common.collect.MultimapBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ItemUtil {

    public static ItemStack buildUseItem(Player player, ConfigurationSection display, NamespacedKey key, String id) {
        ItemStack item = buildItemStack(player, display);
        if (item == null || display.contains("hook-plugin")) {
            return item;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            ErrorManager.errorManager.sendErrorMessage("§cError: " + key.getKey() + "/" + id
                    + ".yml: display-item has no item meta; cancelling item creation.");
            return null;
        }
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack buildItemStack(@NotNull Player player, @Nullable ConfigurationSection section, String... args) {
        if (section == null) {
            ErrorManager.errorManager.sendErrorMessage("§cError: Missing item configuration; cancelling item creation.");
            return null;
        }
        if (section.contains("hook-plugin") || section.contains("hook-item")) {
            if (!(section.get("hook-plugin") instanceof String plugin) || plugin.isBlank()
                    || !(section.get("hook-item") instanceof String id) || id.isBlank()) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + section.getCurrentPath()
                        + ": expected hook-plugin and hook-item; cancelling item creation.");
                return null;
            }
            ItemStack result = HookManager.hookManager.getHookItem(player, plugin, id);
            if (!isValid(result) || !id.equals(HookManager.hookManager.getHookItemID(plugin, result))) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + section.getCurrentPath() + ".hook-item: cannot resolve "
                        + plugin + " item '" + id + "' with the same ID; cancelling item creation.");
                return null;
            }
            return result.clone();
        }
        ItemStack item = new ItemStack(Material.STONE);
        String materialKey = section.getString("material");
        if (materialKey != null) {
            Material material = Material.getMaterial(materialKey.toUpperCase());
            if (material != null) {
                item.setType(material);
            }
        }
        int amountKey = section.getInt("amount", -1);
        if (amountKey > 0) {
            item.setAmount(amountKey);
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        // Name
        String displayNameKey = section.getString("name");
        if (displayNameKey != null) {
            EnchantmentSlots.methodUtil.setItemName(meta, CommonUtil.modifyString(player, displayNameKey, args), player);
        }

        // Lore
        List<String> loreKey = section.getStringList("lore");
        if (!loreKey.isEmpty()) {
            EnchantmentSlots.methodUtil.setItemLore(meta, CommonUtil.modifyList(player, loreKey, args), player);
        }

        // Custom Model Data
        if (CommonUtil.getMajorVersion(14)) {
            int customModelDataKey = section.getInt("custom-model-data", section.getInt("cmd", -1));
            if (customModelDataKey > 0) {
                meta.setCustomModelData(customModelDataKey);
            }
        }

        // Flags
        List<String> itemFlagKey = section.getStringList("flags");
        if (!itemFlagKey.isEmpty()) {
            for (String flag : itemFlagKey) {
                flag = flag.toUpperCase();
                ItemFlag itemFlag = Enums.getIfPresent(ItemFlag.class, flag).orNull();
                if (itemFlag != null) {
                    meta.addItemFlags(itemFlag);
                }
                if (CommonUtil.getMinorVersion(20, 6) && itemFlag == ItemFlag.HIDE_ATTRIBUTES && meta.getAttributeModifiers() == null) {
                    meta.setAttributeModifiers(MultimapBuilder.hashKeys().hashSetValues().build());
                }
            }
        }

        // Enchants
        ConfigurationSection enchantsKey = section.getConfigurationSection("enchants");
        if (enchantsKey != null) {
            for (String ench : enchantsKey.getKeys(false)) {
                Enchantment vanillaEnchant = Enchantment.getByKey(NamespacedKey.minecraft(ench.toLowerCase()));
                if (vanillaEnchant != null) {
                    meta.addEnchant(vanillaEnchant, enchantsKey.getInt(ench), true);
                }
            }
        }

        // Glow
        if (CommonUtil.getMinorVersion(20, 5)) {
            if (section.get("glow") != null) {
                meta.setEnchantmentGlintOverride(section.getBoolean("glow"));
            }
        }

        if (CommonUtil.getMinorVersion(21, 2)) {
            // Item Model
            String itemModel = section.getString("item-model", null);
            if (itemModel != null) {
                meta.setItemModel(CommonUtil.parseNamespacedKey(itemModel));
            }

            // Tooltip Style
            String tooltipStyle = section.getString("tooltip-style", null);
            if (tooltipStyle != null) {
                meta.setTooltipStyle(CommonUtil.parseNamespacedKey(tooltipStyle));
            }
        }

        // Skull
        if (meta instanceof SkullMeta) {
            SkullMeta skullMeta = (SkullMeta) meta;
            String skullTextureNameKey = section.getString("skull-meta", section.getString("skull"));
            if (skullTextureNameKey != null) {
                EnchantmentSlots.methodUtil.setSkullMeta(skullMeta, skullTextureNameKey);
            }
        }
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack generateEnchantedBook(Enchantment enchantment, int level) {
        ItemStack enchantedBook = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) enchantedBook.getItemMeta();

        meta.addStoredEnchant(enchantment, level, true);

        enchantedBook.setItemMeta(meta);
        return enchantedBook;
    }

    public static boolean isValid(ItemStack item) {
        return item != null && !item.getType().isAir();
    }
}
