package cn.superiormc.enchantmentslots.listeners;

import cn.superiormc.enchantmentslots.managers.ConfigManager;
import cn.superiormc.enchantmentslots.managers.LanguageManager;
import cn.superiormc.enchantmentslots.methods.Dupe;
import cn.superiormc.enchantmentslots.methods.SlotUtil;
import cn.superiormc.enchantmentslots.objects.InventoryChangeGuard;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil.SlotTarget;
import cn.superiormc.enchantmentslots.utils.ItemUtil;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

public class DupeListener implements Listener {

    private static final String TRIGGER = "settings.set-slot-trigger.PlayerInventorySlotChangeEvent";

    @EventHandler
    public void onCheckChange(PlayerInventorySlotChangeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getNewItemStack();
        boolean enabled = ConfigManager.configManager.getBoolean(TRIGGER + ".enabled", false);
        boolean remove = ConfigManager.configManager.getBoolean("enchant-gui.anti-dupe-checker", false)
                && Dupe.isGuiDisplayItem(item);
        if (!enabled && !remove) {
            return;
        }
        int rawSlot = event.getRawSlot();
        SlotTarget target = InventorySlotUtil.resolveEventSlot(player, rawSlot, event.getSlot());
        if (!target.isPlayerInventory()) {
            return;
        }
        if (!ItemUtil.isValid(item)) {
            PlayerCacheListener.forgetWrite(player.getUniqueId(), target.bukkitSlot());
            return;
        }
        boolean ignoreEquipment = remove || ConfigManager.configManager.getBoolean(
                TRIGGER + ".ignore-equipment-when-open-other-invenotry", true);
        if (ignoreEquipment && InventorySlotUtil.isAmbiguousEquipment(player, rawSlot, item)) {
            return;
        }
        InventoryChangeGuard guard = new InventoryChangeGuard(player, target, item);
        if (remove) {
            if (guard.remove()) {
                LanguageManager.languageManager.sendStringText(player, "dupe-removed");
            }
            return;
        }
        guard.apply(working -> SlotUtil.updateSlots(working, player, false));
    }
}
