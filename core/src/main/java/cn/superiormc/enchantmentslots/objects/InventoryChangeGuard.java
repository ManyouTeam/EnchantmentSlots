package cn.superiormc.enchantmentslots.objects;

import cn.superiormc.enchantmentslots.listeners.PlayerCacheListener;
import cn.superiormc.enchantmentslots.managers.ConfigManager;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil.SlotTarget;
import cn.superiormc.enchantmentslots.utils.ItemUtil;
import cn.superiormc.enchantmentslots.utils.TextUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.function.UnaryOperator;

public final class InventoryChangeGuard {

    private final Player player;

    private final SlotTarget target;

    private final ItemStack snapshot;

    private final boolean playerClick;

    public InventoryChangeGuard(Player player, SlotTarget target, ItemStack item) {
        this(player, target, item, false);
    }

    public InventoryChangeGuard(Player player, InventoryClickEvent event) {
        this(player, InventorySlotUtil.resolveEventSlot(player, event.getRawSlot(), event.getSlot()),
                event.getCurrentItem(), true);
    }

    private InventoryChangeGuard(Player player, SlotTarget target, ItemStack item, boolean playerClick) {
        this.player = player;
        this.target = target;
        this.snapshot = item == null ? null : item.clone();
        this.playerClick = playerClick;
    }

    public boolean apply(UnaryOperator<ItemStack> change) {
        if (!matches()) {
            return false;
        }
        if (!playerClick && PlayerCacheListener.isFeedback(player.getUniqueId(), target.bukkitSlot(), snapshot)) {
            if (ConfigManager.configManager.getBoolean("debug", false)) {
                TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " §fSkipped inventory change for "
                        + player.getName() + " at slot " + target.bukkitSlot() + ": matching write feedback.");
            }
            return false;
        }

        ItemStack working = snapshot.clone();
        ItemStack replacement = change.apply(working);
        ItemStack result = replacement == null ? working : replacement;
        if (!ItemUtil.isValid(result) || snapshot.equals(result) || !matches()) {
            return false;
        }
        write(result);
        return true;
    }

    public boolean remove() {
        if (!matches()) {
            return false;
        }
        player.getInventory().setItem(target.bukkitSlot(), null);
        PlayerCacheListener.forgetWrite(player.getUniqueId(), target.bukkitSlot());
        return true;
    }

    private boolean matches() {
        if (!player.isOnline() || !target.isPlayerInventory() || !ItemUtil.isValid(snapshot)) {
            return false;
        }
        InventoryContext context = target.context();
        // A reopened window can reuse the same ID, but not the same context.
        if (context != null && (context != PlayerCacheListener.getInventoryContext(player.getUniqueId())
                || !context.matches(player, target.rawSlot(), target.bukkitSlot()))) {
            if (ConfigManager.configManager.getBoolean("debug", false)) {
                TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " §fSkipped inventory change for "
                        + player.getName() + " at slot " + target.bukkitSlot()
                        + ": unconfirmed or stale window " + context.getWindowId() + ".");
            }
            return false;
        }
        if (!snapshot.equals(InventorySlotUtil.getItemFromSlot(player, target.bukkitSlot()))) {
            if (ConfigManager.configManager.getBoolean("debug", false)) {
                TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " §fSkipped inventory change for "
                        + player.getName() + " at slot " + target.bukkitSlot() + ": item no longer matches the snapshot.");
            }
            return false;
        }
        return true;
    }

    private void write(ItemStack result) {
        // setItem may emit feedback before it returns.
        int slot = target.bukkitSlot();
        PlayerCacheListener.recordWrite(player.getUniqueId(), slot, result);
        boolean success = false;
        try {
            player.getInventory().setItem(slot, result);
            success = true;
        } finally {
            if (!success) {
                PlayerCacheListener.forgetWrite(player.getUniqueId(), slot);
            }
        }
    }
}
