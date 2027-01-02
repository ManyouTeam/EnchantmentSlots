package cn.superiormc.enchantmentslots.managers;

import cn.superiormc.enchantmentslots.EnchantmentSlots;
import cn.superiormc.enchantmentslots.objects.ObjectDeenchantItem;
import cn.superiormc.enchantmentslots.objects.ObjectExtraSlotsItem;
import cn.superiormc.enchantmentslots.objects.ObjectItemSlot;
import cn.superiormc.enchantmentslots.objects.ObjectRemoveSlotItem;
import cn.superiormc.enchantmentslots.utils.TextUtil;
import com.willfp.eco.core.display.DisplayPriority;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import static cn.superiormc.enchantmentslots.objects.ObjectDeenchantItem.ENCHANTMENT_SLOTS_DEENCHANT;
import static cn.superiormc.enchantmentslots.objects.ObjectExtraSlotsItem.ENCHANTMENT_SLOTS_EXTRA;
import static cn.superiormc.enchantmentslots.objects.ObjectRemoveSlotItem.ENCHANTMENT_SLOTS_REMOVE;

public class ConfigManager {

    public static ConfigManager configManager;

    public FileConfiguration config;

    private final Map<String, Map<String, Entry<NamespacedKey, String>>> hookItems = new HashMap<>();

    public Map<String, ObjectExtraSlotsItem> extraSlotsItemMap = new HashMap<>();

    public Map<String, ObjectItemSlot> itemSlotMap = new HashMap<>();

    public Map<String, ObjectDeenchantItem> deenchantItemMap = new HashMap<>();

    public Map<String, ObjectRemoveSlotItem> removeSlotItemMap = new HashMap<>();

    private final Map<NamespacedKey, Map<String, ?>> itemTypes = Map.of(
            ENCHANTMENT_SLOTS_EXTRA, extraSlotsItemMap,
            ENCHANTMENT_SLOTS_DEENCHANT, deenchantItemMap,
            ENCHANTMENT_SLOTS_REMOVE, removeSlotItemMap);

    public ConfigManager() {
        configManager = this;
        this.config = EnchantmentSlots.instance.getConfig();
        initExtraSlotItemConfigs();
        initItemSlotSettingsConfigs();
        initDeenchantItemConfigs();
        initRemoveSlotItemConfigs();
    }

    private void initExtraSlotItemConfigs() {
        File dir = new File(EnchantmentSlots.instance.getDataFolder(), "extra_slot_items");
        if (!dir.exists()) {
            dir.mkdir();
        }
        loadExtraSlotItem(dir);
    }

    private void loadExtraSlotItem(File folder) {
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                loadExtraSlotItem(file); // 递归调用以加载子文件夹内的文件
            } else {
                String fileName = file.getName();
                if (fileName.endsWith(".yml")) {
                    String substring = fileName.substring(0, fileName.length() - 4);
                    if (extraSlotsItemMap.containsKey(substring)) {
                        ErrorManager.errorManager.sendErrorMessage("§cError: Already loaded a extra slot item config called: " +
                                fileName + "!");
                        continue;
                    }
                    ConfigurationSection definition = YamlConfiguration.loadConfiguration(file);
                    if (!registerHookItem(file, definition, ENCHANTMENT_SLOTS_EXTRA, substring)) {
                        continue;
                    }
                    extraSlotsItemMap.put(substring, new ObjectExtraSlotsItem(substring, definition));
                    TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " §fLoaded extra slot item: " + substring + "!");
                }
            }
        }
    }

    private void initItemSlotSettingsConfigs() {
        File dir = new File(EnchantmentSlots.instance.getDataFolder(), "item_slots_settings");
        if (!dir.exists()) {
            dir.mkdir();
        }
        loadItemSlotSettings(dir);
    }

    private void loadItemSlotSettings(File folder) {
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                loadItemSlotSettings(file); // 递归调用以加载子文件夹内的文件
            } else {
                String fileName = file.getName();
                if (fileName.endsWith(".yml")) {
                    String substring = fileName.substring(0, fileName.length() - 4);
                    if (itemSlotMap.containsKey(substring)) {
                        ErrorManager.errorManager.sendErrorMessage("§cError: Already loaded a item slot config called: " +
                                fileName + "!");
                        continue;
                    }
                    itemSlotMap.put(substring, new ObjectItemSlot(substring, YamlConfiguration.loadConfiguration(file)));
                    TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " §fLoaded item slot config: " + substring + "!");
                }
            }
        }
    }

    private void initDeenchantItemConfigs() {
        File dir = new File(EnchantmentSlots.instance.getDataFolder(), "deenchant_items");
        if (!dir.exists()) {
            dir.mkdir();
        }
        loadDeenchantItems(dir);
    }

    private void loadDeenchantItems(File folder) {
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                loadDeenchantItems(file);
            } else if (file.getName().endsWith(".yml")) {
                String id = file.getName().substring(0, file.getName().length() - 4);
                if (deenchantItemMap.containsKey(id)) {
                    ErrorManager.errorManager.sendErrorMessage("&cError: Already loaded a deenchant item config called: " + file.getName() + "!");
                    continue;
                }
                ConfigurationSection definition = YamlConfiguration.loadConfiguration(file);
                if (!registerHookItem(file, definition, ENCHANTMENT_SLOTS_DEENCHANT, id)) {
                    continue;
                }
                deenchantItemMap.put(id, new ObjectDeenchantItem(id, definition));
                TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " &fLoaded deenchant item: " + id + "!");
            }
        }
    }

    private void initRemoveSlotItemConfigs() {
        File dir = new File(EnchantmentSlots.instance.getDataFolder(), "remove_slot_items");
        if (!dir.exists()) {
            dir.mkdir();
        }
        loadRemoveSlotItems(dir);
    }

    private void loadRemoveSlotItems(File folder) {
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                loadRemoveSlotItems(file);
            } else if (file.getName().endsWith(".yml")) {
                String id = file.getName().substring(0, file.getName().length() - 4);
                if (removeSlotItemMap.containsKey(id)) {
                    ErrorManager.errorManager.sendErrorMessage("&cError: Already loaded a remove slot item config called: " + file.getName() + "!");
                    continue;
                }
                ConfigurationSection definition = YamlConfiguration.loadConfiguration(file);
                if (!registerHookItem(file, definition, ENCHANTMENT_SLOTS_REMOVE, id)) {
                    continue;
                }
                removeSlotItemMap.put(id, new ObjectRemoveSlotItem(id, definition));
                TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " &fLoaded remove slot item: " + id + "!");
            }
        }
    }

    private boolean registerHookItem(File file, ConfigurationSection definition, NamespacedKey type, String id) {
        ConfigurationSection display = definition.getConfigurationSection("display-item");
        if (display == null && type.equals(ENCHANTMENT_SLOTS_EXTRA) && !definition.contains("display-item")) {
            display = definition;
        }
        if (display == null || display.getKeys(false).isEmpty()) {
            ErrorManager.errorManager.sendErrorMessage("§cError: " + file + ": missing display-item; skipping it.");
            return false;
        }
        if (!display.contains("hook-plugin") && !display.contains("hook-item")) {
            return true;
        }
        if (!(display.get("hook-plugin") instanceof String plugin) || plugin.isBlank()
                || !(display.get("hook-item") instanceof String itemID) || itemID.isBlank()) {
            ErrorManager.errorManager.sendErrorMessage("§cError: " + file
                    + ": display-item requires nonempty hook-plugin and hook-item strings; skipping it.");
            return false;
        }
        Map<String, Entry<NamespacedKey, String>> bindings = hookItems.computeIfAbsent(plugin, key -> new HashMap<>());
        if (bindings.containsKey(itemID)) {
            Entry<NamespacedKey, String> previous = bindings.put(itemID, null);
            if (previous != null) {
                itemTypes.get(previous.getKey()).remove(previous.getValue());
            }
            ErrorManager.errorManager.sendErrorMessage("§cError: " + file + ": display-item.hook-item: duplicate "
                    + plugin + " item '" + itemID + "'; disabling all bindings for this item.");
            return false;
        }
        bindings.put(itemID, Map.entry(type, id));
        return true;
    }

    private <T> T findItem(ItemStack item, NamespacedKey type, Map<String, T> items) {
        if (items.isEmpty() || item == null || !item.hasItemMeta()) {
            return null;
        }
        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        for (NamespacedKey key : itemTypes.keySet()) {
            String id = data.get(key, PersistentDataType.STRING);
            if (id != null) {
                return key.equals(type) ? items.get(id) : null;
            }
        }
        Entry<NamespacedKey, String> binding = null;
        for (Entry<String, Map<String, Entry<NamespacedKey, String>>> source : hookItems.entrySet()) {
            String external = HookManager.hookManager.getHookItemID(source.getKey(), item);
            if (external == null || !source.getValue().containsKey(external)) {
                continue;
            }
            if (binding != null || source.getValue().get(external) == null) {
                return null;
            }
            binding = source.getValue().get(external);
        }
        return binding != null && binding.getKey().equals(type) ? items.get(binding.getValue()) : null;
    }

    public ItemStack getExtraSlotItem(String itemID, Player player) {
        ObjectExtraSlotsItem item = extraSlotsItemMap.get(itemID);
        if (item == null) {
            return null;
        }
        return item.getItem(player);
    }

    public ObjectExtraSlotsItem getExtraSlotItemValue(ItemStack item) {
        return findItem(item, ENCHANTMENT_SLOTS_EXTRA, extraSlotsItemMap);
    }

    public Map<String, ObjectExtraSlotsItem> getExtraSlotsItemMap() {
        return extraSlotsItemMap;
    }

    public ItemStack getDeenchantItem(String itemID, Player player) {
        ObjectDeenchantItem item = deenchantItemMap.get(itemID);
        return item == null ? null : item.getItem(player);
    }

    public ObjectDeenchantItem getDeenchantItemValue(ItemStack item) {
        return findItem(item, ENCHANTMENT_SLOTS_DEENCHANT, deenchantItemMap);
    }

    public ItemStack getRemoveSlotItem(String itemID, Player player) {
        ObjectRemoveSlotItem item = removeSlotItemMap.get(itemID);
        return item == null ? null : item.getItem(player);
    }

    public ObjectRemoveSlotItem getRemoveSlotItemValue(ItemStack item) {
        return findItem(item, ENCHANTMENT_SLOTS_REMOVE, removeSlotItemMap);
    }

    public String getSlotQuality(ItemStack item) {
        String result = null;
        for (ObjectItemSlot rule : itemSlotMap.values()) {
            String quality = rule.resolveQuality(item);
            if (quality == null) {
                continue;
            }
            if (result != null && !result.equals(quality)) {
                ErrorManager.errorManager.sendErrorMessage("§cError: item_slots_settings/" + rule.getId()
                        + ".yml: conflicting slot qualities " + result + " and " + quality + "; no slot quality selected.");
                return null;
            }
            result = quality;
        }
        return result;
    }

    public int getDefaultLimits(ItemStack item, Player player) {
        int result = 0;
        for (ObjectItemSlot itemSlot : itemSlotMap.values()) {
            int tempVal1 = itemSlot.getDefaultSlot(item, player);
            if (tempVal1 > 0 && tempVal1 > result) {
                result = tempVal1;
            }
        }
        return result;
    }

    public int getMaxLimits(ItemStack item, Player player) {
        int result = 0;
        for (ObjectItemSlot itemSlot : itemSlotMap.values()) {
            int tempVal1 = itemSlot.getMaxSlot(item, player);
            if (tempVal1 > 0 && tempVal1 > result) {
                result = tempVal1;
            }
        }
        return result;
    }

    public boolean isIgnore(ItemStack item) {
        ConfigurationSection matchItemSection = getSection("settings.ignore-slot-item");
        if (matchItemSection != null) {
            return MatchItemManager.matchItemManager.getMatch(matchItemSection, item);
        }
        return false;
    }

    public boolean isAutoAddLore(ItemStack item, Player player, boolean playerInInventory) {
        return canModifyInventory(player, playerInInventory) && isAutoAddLore(item);
    }

    public boolean isAutoAddLore(ItemStack item) {
        for (ObjectItemSlot itemSlot : itemSlotMap.values()) {
            if (itemSlot.isAutoAddLore(item)) {
                return true;
            }
        }
        return false;
    }

    public boolean canModifyInventory(Player player, boolean playerInInventory) {
        if (playerInInventory || !config.getBoolean("settings.add-lore.only-in-player-inventory",
                config.getBoolean("settings.only-in-player-inventory", true))) {
            return true;
        }
        return config.getBoolean("settings.add-lore.check-chests-only") &&
                player != null && player.getOpenInventory().getTopInventory().getLocation() != null;
    }

    public boolean canDisplay(ItemStack item) {
        if (!getBoolean("settings.add-lore.enabled", true)) {
            return false;
        }
        ConfigurationSection matchItemSection = getSection("settings.add-lore.black-item");
        if (matchItemSection != null) {
            return !MatchItemManager.matchItemManager.getMatch(matchItemSection, item);
        }
        return true;
    }

    public DisplayPriority getEcoPriority() {
        return DisplayPriority.valueOf(EnchantmentSlots.instance.getConfig().getString(
                "settings.add-lore.packet-listener-priority", EnchantmentSlots.instance.getConfig().getString(
                        "settings.packet-listener-priority", "HIGHEST")).toUpperCase());
    }

    public List<String> getStringList(String path) {
        return config.getStringList(path);
    }

    public List<String> getStringList(Player player, String path) {
        List<String> tempVal1 = config.getStringList(path);
        if (tempVal1.contains("{lang}")) {
            List<String> tempVal2 = LanguageManager.languageManager.getStringListText(player, "override-lang." + path);
            if (tempVal2 != null) {
                return tempVal2;
            }
        }
        return tempVal1;
    }

    public boolean getBoolean(String path, boolean defaultValue) {
        return config.getBoolean(path, defaultValue);
    }

    public int getInt(String path, int defaultValue) {
        return config.getInt(path, defaultValue);
    }

    public long getLong(String path, long defaultValue) {
        return config.getLong(path, defaultValue);
    }

    public ConfigurationSection getSection(String path) {
        return config.getConfigurationSection(path);
    }

    public String getString(String path, String... args) {
        String s = config.getString(path);
        if (s == null) {
            if (args.length == 0) {
                return null;
            }
            s = args[0];
        }
        for (int i = 1 ; i < args.length ; i += 2) {
            String var = "{" + args[i] + "}";
            if (args[i + 1] == null) {
                s = s.replace(var, "");
            }
            else {
                s = s.replace(var, args[i + 1]);
            }
        }
        return s.replace("{plugin_folder}", String.valueOf(EnchantmentSlots.instance.getDataFolder()));
    }

    public String getString(Player player, String path, String... args) {
        String tempVal1 = getString(path, args);
        if (tempVal1.equalsIgnoreCase("{lang}")) {
            String tempVal2 = LanguageManager.languageManager.getStringText(player, "override-lang." + path, args);
            if (tempVal2 != null) {
                return tempVal2;
            }
        }
        return tempVal1;
    }

}
