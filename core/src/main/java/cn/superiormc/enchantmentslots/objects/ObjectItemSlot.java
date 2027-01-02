package cn.superiormc.enchantmentslots.objects;

import cn.superiormc.enchantmentslots.managers.ErrorManager;
import cn.superiormc.enchantmentslots.managers.HookManager;
import cn.superiormc.enchantmentslots.managers.MatchItemManager;
import cn.superiormc.enchantmentslots.utils.CommonUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class ObjectItemSlot {

    private final String id;

    private final ConfigurationSection matchItemSection;

    private final Map<String, int[]> defaultSlots;

    private final Map<String, int[]> maxSlots;

    private final Map<String, ObjectCondition> slotConditions;

    private final Map<String, ObjectItemSlot> qualitySlots;

    private final boolean autoAddLore;

    private final boolean autoHideEnchants;

    public ObjectItemSlot(String id, ConfigurationSection section) {
        this(id, section, true);
    }

    private ObjectItemSlot(String id, ConfigurationSection section, boolean root) {
        this.id = id;
        this.autoAddLore = root && section.getBoolean("auto-add-lore", false);
        this.autoHideEnchants = root && section.getBoolean("auto-hide-enchants", true);
        String path = "item_slots_settings/" + id + ".yml: ";
        if (!root) {
            path += section.getCurrentPath() + ".";
        }
        this.matchItemSection = section.getConfigurationSection("match-item");
        this.slotConditions = loadSlotConditions(section, path);
        this.defaultSlots = loadSlots(section, "default-slots", path, root ? 5 : null);
        this.maxSlots = loadSlots(section, "max-slots", path, root ? -1 : null);
        this.qualitySlots = root ? new LinkedHashMap<>() : Map.of();
        if (root) {
            loadQualitySlots(section, path);
        }
    }

    private Map<String, ObjectCondition> loadSlotConditions(ConfigurationSection section, String path) {
        ConfigurationSection conditions = section.getConfigurationSection("slots-conditions");
        if (conditions == null) {
            if (section.contains("slots-conditions")) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + path
                        + "slots-conditions: expected a section; using slots without conditions.");
            }
            return Map.of();
        }
        Map<String, ObjectCondition> result = new LinkedHashMap<>();
        for (String group : conditions.getKeys(false)) {
            ConfigurationSection groupSection = conditions.getConfigurationSection(group);
            if (groupSection == null && !group.equals("default")) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + path
                        + "slots-conditions." + group + ": expected a condition group; skipping it.");
                continue;
            }
            result.put(group, new ObjectCondition(groupSection));
        }
        return result;
    }

    private Map<String, int[]> loadSlots(ConfigurationSection section, String key, String path, Integer defaultValue) {
        ConfigurationSection slots = section.getConfigurationSection(key);
        if (slots == null) {
            if (section.contains(key)) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + path + key
                        + ": expected a section; skipping it.");
            }
            return Map.of();
        }
        Map<String, int[]> result = new HashMap<>();
        for (String group : slots.getKeys(false)) {
            if (!group.equals("default") && !slotConditions.containsKey(group)) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + path + key + "." + group
                        + ": no matching slots-conditions group; skipping it.");
                continue;
            }
            int[] range = CommonUtil.parseSlotRange(slots.getString(group, ""));
            if (range == null) {
                String fallback = defaultValue == null ? "ignoring this override." : "using 1.";
                ErrorManager.errorManager.sendErrorMessage("§cError: " + path + key + "." + group
                        + ": expected an integer or integer range; " + fallback);
                if (defaultValue == null) {
                    continue;
                }
                range = new int[]{1, 1};
            }
            result.put(group, range);
        }
        if (defaultValue != null && !result.containsKey("default")) {
            result.put("default", new int[]{defaultValue, defaultValue});
        }
        return result;
    }

    private void loadQualitySlots(ConfigurationSection section, String path) {
        ConfigurationSection qualities = section.getConfigurationSection("quality-slots");
        if (qualities == null) {
            if (section.contains("quality-slots")) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + path
                        + "quality-slots: expected a section; using ordinary slots.");
            }
            return;
        }
        for (String quality : qualities.getKeys(false)) {
            String qualityPath = path + "quality-slots." + quality;
            ConfigurationSection qualitySection = qualities.getConfigurationSection(quality);
            if (qualitySection == null) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + qualityPath
                        + ": expected a section; using ordinary slots.");
                continue;
            }
            ObjectItemSlot qualitySlot = new ObjectItemSlot(id, qualitySection, false);
            if (qualitySlot.defaultSlots.isEmpty() && qualitySlot.maxSlots.isEmpty()) {
                ErrorManager.errorManager.sendErrorMessage("§cError: " + qualityPath
                        + ": no valid default-slots or max-slots; using ordinary slots.");
                continue;
            }
            qualitySlots.put(quality, qualitySlot);
        }
    }

    public int getDefaultSlot(ItemStack item, Player player) {
        return getDefaultSlot(item, player, true);
    }

    public int getDefaultSlot(ItemStack item, Player player, boolean addHideEnchantsFlag) {
        if (matchItemSection == null || MatchItemManager.matchItemManager.getMatch(matchItemSection, item)) {
            if (addHideEnchantsFlag && autoHideEnchants) {
                ItemMeta meta = item.getItemMeta();
                if (meta instanceof EnchantmentStorageMeta) {
                    meta.addItemFlags(CommonUtil.getHideStoredEnchants());
                }
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                item.setItemMeta(meta);
            }
            return getSlot(item, player, false);
        }
        return -1;
    }

    public int getMaxSlot(ItemStack item, Player player) {
        if (matchItemSection == null || MatchItemManager.matchItemManager.getMatch(matchItemSection, item)) {
            return getSlot(item, player, true);
        }
        return -1;
    }

    public String resolveQuality(ItemStack item) {
        if (qualitySlots.isEmpty() || !MatchItemManager.matchItemManager.getMatch(matchItemSection, item)) {
            return null;
        }
        return selectQuality(item);
    }

    private String selectQuality(ItemStack item) {
        String quality = HookManager.hookManager.getItemQuality(item);
        if (quality != null) {
            return qualitySlots.containsKey(quality) ? quality : null;
        }
        for (Map.Entry<String, ObjectItemSlot> entry : qualitySlots.entrySet()) {
            ConfigurationSection match = entry.getValue().matchItemSection;
            if (match != null && MatchItemManager.matchItemManager.getMatch(match, item)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private int getSlot(ItemStack item, Player player, boolean maximum) {
        if (!qualitySlots.isEmpty()) {
            ObjectItemSlot qualitySlot = qualitySlots.get(selectQuality(item));
            if (qualitySlot != null) {
                Integer result = qualitySlot.resolveSlots(maximum ? qualitySlot.maxSlots : qualitySlot.defaultSlots,
                        player, autoAddLore);
                if (result != null) {
                    return result;
                }
            }
        }
        Integer result = resolveSlots(maximum ? maxSlots : defaultSlots, player, autoAddLore);
        return result == null ? -1 : result;
    }

    private Integer resolveSlots(Map<String, int[]> slots, Player player, boolean useRangeMax) {
        if (slots.isEmpty()) {
            return null;
        }
        Integer result = null;
        for (Map.Entry<String, ObjectCondition> entry : slotConditions.entrySet()) {
            String group = entry.getKey();
            int[] range = slots.get(group);
            if (range != null && (group.equals("default") || entry.getValue().getAllBoolean(player, 0))) {
                int value = rollSlots(range, useRangeMax);
                result = result == null ? value : Math.max(result, value);
            }
        }
        if (result == null) {
            int[] range = slots.get("default");
            if (range != null) {
                return rollSlots(range, useRangeMax);
            }
        }
        return result;
    }

    private int rollSlots(int[] range, boolean useRangeMax) {
        if (useRangeMax || range[0] == range[1]) {
            return range[1];
        }
        return (int) ThreadLocalRandom.current().nextLong(range[0], (long) range[1] + 1);
    }

    public boolean isAutoAddLore(ItemStack item) {
        if (!MatchItemManager.matchItemManager.getMatch(matchItemSection, item)) {
            return false;
        }
        return autoAddLore;
    }

    public String getId() {
        return id;
    }
}
