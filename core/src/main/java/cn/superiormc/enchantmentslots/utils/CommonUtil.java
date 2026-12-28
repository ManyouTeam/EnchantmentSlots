package cn.superiormc.enchantmentslots.utils;

import cn.superiormc.enchantmentslots.EnchantmentSlots;
import cn.superiormc.enchantmentslots.listeners.PlayerCacheListener;
import cn.superiormc.enchantmentslots.managers.LanguageManager;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CommonUtil {

    public static boolean checkPluginLoad(String pluginName) {
        if (pluginName.equals("EcoEnchants") && EnchantmentSlots.instance.getServer().getPluginManager().isPluginEnabled(pluginName)) {
            return Integer.parseInt(EnchantmentSlots.instance.getServer().getPluginManager().getPlugin("EcoEnchants").getDescription().
                    getVersion().split("\\.")[0]) > 10;
        }
        return EnchantmentSlots.instance.getServer().getPluginManager().isPluginEnabled(pluginName);
    }

    public static void giveOrDrop(Player player, ItemStack... item) {
        HashMap<Integer, ItemStack> result = player.getInventory().addItem(item);
        if (!result.isEmpty()) {
            for (int id : result.keySet()) {
                player.getWorld().dropItem(player.getLocation(), result.get(id));
            }
        }
    }

    public static boolean getYearVersion(int year, int majorVersion, int minorVersion) {
        return EnchantmentSlots.yearVersion > year || (EnchantmentSlots.yearVersion == year && EnchantmentSlots.majorVersion >= majorVersion && EnchantmentSlots.minorVersion >= minorVersion);
    }

    public static boolean getMajorVersion(int version) {
        return EnchantmentSlots.yearVersion > 1 || EnchantmentSlots.majorVersion >= version;
    }

    public static boolean getMinorVersion(int majorVersion, int minorVersion) {
        return EnchantmentSlots.yearVersion > 1 || EnchantmentSlots.majorVersion > majorVersion || (EnchantmentSlots.majorVersion == majorVersion &&
                EnchantmentSlots.minorVersion >= minorVersion);
    }

    public static boolean inPlayerInventory(Player player, int slot, int windowID) {
        return InventorySlotUtil.resolveSlot(windowID, slot, !getMinorVersion(21, 2),
                PlayerCacheListener.getInventoryContext(player.getUniqueId())).isPlayerInventory();
    }

    public static int convertNMSSlotToBukkitSlot(int slot, int windowID, Player player) {
        InventorySlotUtil.SlotTarget target = InventorySlotUtil.resolveSlot(windowID, slot,
                !getMinorVersion(21, 2), PlayerCacheListener.getInventoryContext(player.getUniqueId()));
        return target.isPlayerInventory() ? target.bukkitSlot() : -10000;
    }

    public static ItemStack getItemFromSlot(Player player, int slot) {
        return InventorySlotUtil.getItemFromSlot(player, slot);
    }

    public static String modifyString(Player player, String text, String... args) {
        text = parseLang(player, text);
        for (int i = 0 ; i < args.length ; i += 2) {
            String var1 = "{" + args[i] + "}";
            String var2 = "[" + args[i] + "]";
            if (args[i + 1] == null) {
                text = text.replace(var1, "").replace(var2, "");
            } else {
                text = text.replace(var1, args[i + 1]).replace(var2, args[i + 1]);
            }
        }
        return text;
    }

    public static List<String> modifyList(Player player, List<String> config, String... args) {
        List<String> resultList = new ArrayList<>();
        for (String s : config) {
            s = parseLang(player, s);
            for (int i = 0 ; i < args.length ; i += 2) {
                String placeholder = "{" + args[i] + "}";
                if (args[i + 1] == null) {
                    s = s.replace(placeholder, "");
                } else {
                    s = s.replace(placeholder, args[i + 1]);
                }
            }
            String[] tempVal1 = s.split(";;");
            if (tempVal1.length > 1) {
                for (String string : tempVal1) {
                    resultList.add(TextUtil.withPAPI(string, player));
                }
                continue;
            }
            resultList.add(TextUtil.withPAPI(s, player));
        }
        return resultList;
    }

    public static Pattern pattern8 = Pattern.compile("\\{lang:(.*?)}");

    public static String parseLang(Player player, String text) {
        Matcher matcher8 = pattern8.matcher(text);
        while (matcher8.find()) {
            String placeholder = matcher8.group(1);
            text = text.replace("{lang:" + placeholder + "}", LanguageManager.languageManager.getStringText(player, "override-lang." + placeholder));
        }
        return text;
    }

    public static boolean getClass(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static boolean checkClass(String className, String methodName) {
        try {
            Class<?> targetClass = Class.forName(className);
            Method[] methods = targetClass.getDeclaredMethods();

            for (Method method : methods) {
                if (method.getName().equals(methodName)) {
                    return true;
                }
            }

            return false;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static NamespacedKey parseNamespacedKey(String key) {
        String[] keySplit = key.split(":");
        if (keySplit.length == 1) {
            return NamespacedKey.minecraft(key.toLowerCase());
        }
        return NamespacedKey.fromString(key);
    }

    public static void mkDir(File dir) {
        if (!dir.exists()) {
            File parentFile = dir.getParentFile();
            if (parentFile == null) {
                return;
            }
            String parentPath = parentFile.getPath();
            mkDir(new File(parentPath));
            dir.mkdir();
        }
    }

    public static ItemFlag hideStoredEnchants;

    public static ItemFlag getHideStoredEnchants() {
        if (hideStoredEnchants == null) {
            try {
                hideStoredEnchants = ItemFlag.valueOf("HIDE_STORED_ENCHANTS");
            } catch (IllegalArgumentException e) {
                try {
                    hideStoredEnchants = ItemFlag.valueOf("HIDE_STORED_ENCHANTMENTS");
                } catch (IllegalArgumentException ex) {
                    hideStoredEnchants = ItemFlag.HIDE_ENCHANTS;
                }
            }
        }
        return hideStoredEnchants;
    }

    public static int[] parseAddSlotRange(String input) {
        int[] range = parseSlotRange(input);
        return range == null ? new int[]{1, 1} : range;
    }

    public static int[] parseSlotRange(String input) {
        String[] values = input.split("~", -1);
        try {
            if (values.length == 1) {
                int value = Integer.parseInt(values[0].trim());
                return new int[]{value, value};
            }
            if (values.length == 2) {
                int first = Integer.parseInt(values[0].trim());
                int second = Integer.parseInt(values[1].trim());
                return new int[]{Math.min(first, second), Math.max(first, second)};
            }
        } catch (NumberFormatException exception) {
            return null;
        }
        return null;
    }
}
