package cn.superiormc.enchantmentslots.listeners;

import cn.superiormc.enchantmentslots.managers.ConfigManager;
import cn.superiormc.enchantmentslots.managers.ListenerManager;
import cn.superiormc.enchantmentslots.methods.EnchantDescriptionDisplay;
import cn.superiormc.enchantmentslots.objects.InventoryContext;
import cn.superiormc.enchantmentslots.utils.SchedulerUtil;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class PlayerCacheListener implements Listener {

    public static final Set<UUID> loadedPlayers = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, InventoryContext> inventoryContexts = new ConcurrentHashMap<>();

    private static final Map<UUID, Cache<Integer, ItemStack>> recentWrites = new ConcurrentHashMap<>();

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        EnchantDescriptionDisplay.load(event.getPlayer());
        long time = ConfigManager.configManager.getLong("settings.set-slot-trigger.SetSlotPacket.remove-illegal-excess-enchant.ignore-join-time", -1);
        if (time < 0) {
            loadedPlayers.add(event.getPlayer().getUniqueId());
            return;
        }
        UUID playerId = event.getPlayer().getUniqueId();
        SchedulerUtil.runTaskLater(() -> {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && player.isOnline()) {
                loadedPlayers.add(playerId);
            }
        }, time);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        inventoryContexts.remove(playerId);
        clearWrites(playerId);
        ListenerManager.listenerManager.unregisterListeners(event.getPlayer());
        EnchantDescriptionDisplay.unload(event.getPlayer());
        loadedPlayers.remove(playerId);
    }

    public static void openWindow(UUID playerId, int windowId, int horseId) {
        if (windowId > 0) {
            inventoryContexts.put(playerId, new InventoryContext(windowId, horseId));
        } else {
            inventoryContexts.remove(playerId);
        }
    }

    public static InventoryContext updateLayout(UUID playerId, int windowId, int size) {
        if (windowId <= 0) {
            return null;
        }
        InventoryContext context = inventoryContexts.computeIfPresent(playerId, (id, current) ->
                current.getWindowId() == windowId ? current.withLayout(size) : current);
        return context != null && context.getWindowId() == windowId ? context : null;
    }

    public static void closeWindow(UUID playerId, int windowId) {
        inventoryContexts.computeIfPresent(playerId, (id, current) -> current.getWindowId() == windowId ? null : current);
    }

    public static InventoryContext getInventoryContext(UUID playerId) {
        return inventoryContexts.get(playerId);
    }

    public static void recordWrite(UUID playerId, int slot, ItemStack item) {
        Cache<Integer, ItemStack> writes = recentWrites.computeIfAbsent(playerId, id -> CacheBuilder.newBuilder()
                .expireAfterWrite(500, TimeUnit.MILLISECONDS).build());
        writes.put(slot, item.clone());
    }

    public static boolean isFeedback(UUID playerId, int slot, ItemStack item) {
        Cache<Integer, ItemStack> writes = recentWrites.get(playerId);
        ItemStack previous = writes == null ? null : writes.getIfPresent(slot);
        if (previous == null) {
            return false;
        }
        if (previous.equals(item)) {
            return true;
        }
        writes.asMap().remove(slot, previous);
        return false;
    }

    public static void forgetWrite(UUID playerId, int slot) {
        Cache<Integer, ItemStack> writes = recentWrites.get(playerId);
        if (writes != null) {
            writes.invalidate(slot);
        }
    }

    public static void clearWrites(UUID playerId) {
        recentWrites.remove(playerId);
    }

    public static void clearWrites() {
        recentWrites.clear();
    }

    public static void clearCaches() {
        inventoryContexts.clear();
        clearWrites();
        loadedPlayers.clear();
        EnchantDescriptionDisplay.clearCache();
    }
}
