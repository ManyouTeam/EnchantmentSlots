package cn.superiormc.enchantmentslots.listeners;

import cn.superiormc.enchantmentslots.gui.DeenchantGUI;
import cn.superiormc.enchantmentslots.gui.RemoveSlotReturnGUI;
import cn.superiormc.enchantmentslots.gui.RemoveSlotDeenchantGUI;
import cn.superiormc.enchantmentslots.managers.ConfigManager;
import cn.superiormc.enchantmentslots.managers.LanguageManager;
import cn.superiormc.enchantmentslots.methods.EnchantsUtil;
import cn.superiormc.enchantmentslots.methods.SlotUtil;
import cn.superiormc.enchantmentslots.objects.ObjectDeenchantItem;
import cn.superiormc.enchantmentslots.objects.ObjectExtraSlotsItem;
import cn.superiormc.enchantmentslots.objects.ObjectRemoveSlotItem;
import cn.superiormc.enchantmentslots.utils.CommonUtil;
import cn.superiormc.enchantmentslots.utils.ItemUtil;
import cn.superiormc.enchantmentslots.utils.SchedulerUtil;
import org.bukkit.GameMode;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class ExtraSlotItemsListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }
        ObjectExtraSlotsItem extraItem = ConfigManager.configManager.getExtraSlotItemValue(item);
        if (extraItem != null) {
            event.setCancelled(true);
            return;
        }
        ObjectDeenchantItem deenchantItem = ConfigManager.configManager.getDeenchantItemValue(item);
        if (deenchantItem != null) {
            event.setCancelled(true);
            return;
        }
        ObjectRemoveSlotItem removeItem = ConfigManager.configManager.getRemoveSlotItemValue(item);
        if (removeItem != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onExtraItemUse(InventoryClickEvent event) {
        if (!isApplicableClick(event)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        ItemStack targetItem = event.getCurrentItem();
        ItemStack extraItem = event.getCursor();
        ObjectExtraSlotsItem item = ConfigManager.configManager.getExtraSlotItemValue(extraItem);
        if (item == null) {
            return;
        }
        if (isCreative(player)) {
            item.doFailAction(player);
            return;
        }
        event.setCancelled(true);
        if (item.hasReachedUseLimit(targetItem)) {
            sendUseLimitReached(player, item.getUseCount(targetItem), item.getUseLimit());
            item.doFailAction(player);
            return;
        }
        if (!item.meetsConditions(player)) {
            LanguageManager.languageManager.sendStringText(player, "extra-slot-fail-condition");
            item.doFailAction(player);
            return;
        }
        if (!item.matchesItem(targetItem)) {
            LanguageManager.languageManager.sendStringText(player, "extra-slot-fail-not-match");
            item.doFailAction(player);
            return;
        }
        if (!SlotUtil.hasBaseSlot(targetItem)) {
            LanguageManager.languageManager.sendStringText(player, "extra-slot-fail-no-slots");
            item.doFailAction(player);
            return;
        }
        int currentSlots = SlotUtil.getSlot(targetItem);
        int maxValue = ConfigManager.configManager.getMaxLimits(targetItem, player);
        if (maxValue > 0 && currentSlots >= maxValue) {
            LanguageManager.languageManager.sendStringText(player, "max-slots-reached");
            item.doFailAction(player);
            return;
        }
        int value = item.getAddSlot();
        if (maxValue > 0 && currentSlots + value > maxValue) {
            if (ConfigManager.configManager.getBoolean("settings.cancel-add-slot-if-reached-max-slot", true)) {
                LanguageManager.languageManager.sendStringText(player, "max-slots-reached");
                item.doFailAction(player);
            } else {
                extraItem.setAmount(extraItem.getAmount() - 1);
                if (value == 0) {
                    LanguageManager.languageManager.sendStringText(player, "extra-slot-fail-chance");
                    item.doFailAction(player);
                } else {
                    int addedSlots = maxValue - currentSlots;
                    item.recordUse(targetItem);
                    ObjectExtraSlotsItem.recordUsedSlots(targetItem, item.getId(), addedSlots);
                    LanguageManager.languageManager.sendStringText(player, "extra-slot-success",
                            "amount", String.valueOf(addedSlots));
                    item.doSuccessAction(player, addedSlots);
                }
            }
            return;
        }
        extraItem.setAmount(extraItem.getAmount() - 1);
        if (value == 0) {
            LanguageManager.languageManager.sendStringText(player, "extra-slot-fail-chance");
            item.doFailAction(player);
        } else {
            item.recordUse(targetItem);
            ObjectExtraSlotsItem.recordUsedSlots(targetItem, item.getId(), value);
            LanguageManager.languageManager.sendStringText(player, "extra-slot-success",
                    "amount", String.valueOf(value));
            item.doSuccessAction(player, value);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDeenchantItemUse(InventoryClickEvent event) {
        if (!isApplicableClick(event)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        ItemStack targetItem = event.getCurrentItem();
        if (targetItem == null) {
            return;
        }
        ItemStack deenchantStack = event.getCursor();
        ObjectDeenchantItem deenchantItem = ConfigManager.configManager.getDeenchantItemValue(deenchantStack);
        if (deenchantItem == null) {
            return;
        }
        if (isCreative(player)) {
            deenchantItem.doFailAction(player);
            return;
        }
        event.setCancelled(true);
        if (deenchantStack.getAmount() != 1) {
            LanguageManager.languageManager.sendStringText(player, "deenchant-fail-stack");
            deenchantItem.doFailAction(player);
            return;
        }
        if (deenchantItem.hasReachedUseLimit(targetItem)) {
            sendUseLimitReached(player, deenchantItem.getUseCount(targetItem), deenchantItem.getUseLimit());
            deenchantItem.doFailAction(player);
            return;
        }
        if (!deenchantItem.meetsConditions(player)) {
            LanguageManager.languageManager.sendStringText(player, "deenchant-fail-condition");
            deenchantItem.doFailAction(player);
            return;
        }
        if (!deenchantItem.matchesItem(targetItem)) {
            LanguageManager.languageManager.sendStringText(player, "deenchant-fail-not-match");
            deenchantItem.doFailAction(player);
            return;
        }
        if (deenchantItem.getEligibleEnchantments(targetItem).isEmpty()) {
            LanguageManager.languageManager.sendStringText(player, "deenchant-fail-no-enchantment");
            deenchantItem.doFailAction(player);
            return;
        }
        deenchantStack.setAmount(0);
        if (!deenchantItem.isSuccess()) {
            LanguageManager.languageManager.sendStringText(player, "deenchant-fail-chance");
            deenchantItem.doFailAction(player);
            return;
        }
        deenchantItem.recordUse(targetItem);
        if (deenchantItem.getRemoveType() == ObjectDeenchantItem.RemoveType.GUI) {
            DeenchantGUI gui = new DeenchantGUI(player, targetItem, deenchantItem, deenchantItem.getRemoveAmount(), () -> {
                LanguageManager.languageManager.sendStringText(player, "deenchant-success",
                        "amount", String.valueOf(deenchantItem.getRemoveAmount()));
                deenchantItem.doSuccessAction(player, deenchantItem.getRemoveAmount());
            });
            SchedulerUtil.runTaskLater(gui::openGUI, 1L);
            return;
        }
        int removed = deenchantItem.removeAutomatically(player, targetItem, deenchantItem.getRemoveAmount());
        if (removed > 0) {
            LanguageManager.languageManager.sendStringText(player, "deenchant-success",
                    "amount", String.valueOf(removed));
            deenchantItem.doSuccessAction(player, removed);
        }
        else {
            LanguageManager.languageManager.sendStringText(player, "deenchant-fail-no-enchantment");
            deenchantItem.doFailAction(player);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onRemoveSlotItemUse(InventoryClickEvent event) {
        if (!isApplicableClick(event)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        ItemStack targetItem = event.getCurrentItem();
        ItemStack removeStack = event.getCursor();
        ObjectRemoveSlotItem removeItem = ConfigManager.configManager.getRemoveSlotItemValue(removeStack);
        if (removeItem == null) {
            return;
        }
        if (isCreative(player)) {
            removeItem.doFailAction(player);
            return;
        }
        event.setCancelled(true);
        if (removeItem.hasReachedUseLimit(targetItem)) {
            sendUseLimitReached(player, removeItem.getUseCount(targetItem), removeItem.getUseLimit());
            removeItem.doFailAction(player);
            return;
        }
        if (!removeItem.meetsConditions(player)) {
            LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-condition");
            removeItem.doFailAction(player);
            return;
        }
        if (!removeItem.matchesItem(targetItem)) {
            LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-not-match");
            removeItem.doFailAction(player);
            return;
        }
        if (!SlotUtil.hasBaseSlot(targetItem)) {
            LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-no-slots");
            removeItem.doFailAction(player);
            return;
        }
        int baseSlots = SlotUtil.getBaseSlot(targetItem);
        int currentSlots = SlotUtil.getSlot(targetItem);
        int extraSlots = ObjectExtraSlotsItem.getExtraSlots(targetItem);
        int usedSlots = EnchantsUtil.getUsedSlot(targetItem);
        int requestedSlots;
        ItemStack linkedReturn;
        if (removeItem.isLinkedExtraItem()) {
            linkedReturn = ConfigManager.configManager.getExtraSlotItem(removeItem.getLinkedExtraItemId(), player);
            if (linkedReturn == null) {
                LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-linked-item-not-found");
                removeItem.doFailAction(player);
                return;
            }
            if (removeItem.isIllegalSlotCheckEnabled() && !ObjectExtraSlotsItem.isRecordedSlotAmountConsistent(targetItem)) {
                LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-illegal-data");
                removeItem.doFailAction(player);
                return;
            }
            requestedSlots = ObjectExtraSlotsItem.getNextRecordedSlots(targetItem, removeItem.getLinkedExtraItemId());
            if (requestedSlots <= 0 || currentSlots - requestedSlots < baseSlots) {
                LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-no-linked-use");
                removeItem.doFailAction(player);
                return;
            }
        } else {
            linkedReturn = null;
            requestedSlots = removeItem.getSlotsToRemove(currentSlots, usedSlots);
        }
        if (requestedSlots <= 0) {
            LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-no-excess");
            removeItem.doFailAction(player);
            return;
        }
        int newSlotLimit = Math.max(baseSlots, currentSlots - Math.min(requestedSlots, extraSlots));
        int removedSlots = currentSlots - newSlotLimit;
        if (removedSlots <= 0) {
            LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-no-slots");
            removeItem.doFailAction(player);
            return;
        }
        if (!removeItem.isLinkedExtraItem() && removeItem.isReturnExtraItems()) {
            for (Map.Entry<String, Integer> entry : removeItem.getReturnMapping().entrySet()) {
                if (entry.getValue() <= removedSlots && ConfigManager.configManager.getExtraSlotItem(entry.getKey(), player) == null) {
                    LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-linked-item-not-found");
                    removeItem.doFailAction(player);
                    return;
                }
            }
        }
        if (usedSlots > newSlotLimit) {
            if (removeItem.getDeenchantItemMode() == ObjectRemoveSlotItem.DeenchantItemMode.GUI) {
                if (failRemoveSlotChance(player, removeStack, removeItem)) {
                    return;
                }
                RemoveSlotDeenchantGUI gui = new RemoveSlotDeenchantGUI(player, targetItem, newSlotLimit, () -> {
                    removeStack.setAmount(removeStack.getAmount() - 1);
                    finishRemoveSlots(player, targetItem, removeItem, removedSlots, linkedReturn);
                }, ignored -> {
                    LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-incomplete");
                    removeItem.doFailAction(player);
                });
                SchedulerUtil.runTaskLater(gui::openGUI, 1L);
                return;
            }
            List<Enchantment> plannedEnchantments = planRandomDeenchantments(targetItem, newSlotLimit);
            if (plannedEnchantments == null) {
                LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-not-enough-enchantments");
                removeItem.doFailAction(player);
                return;
            }
            if (failRemoveSlotChance(player, removeStack, removeItem)) {
                return;
            }
            removeStack.setAmount(removeStack.getAmount() - 1);
            removeItem.removeEnchantments(player, targetItem, plannedEnchantments);
            finishRemoveSlots(player, targetItem, removeItem, removedSlots, linkedReturn);
            return;
        }
        if (failRemoveSlotChance(player, removeStack, removeItem)) {
            return;
        }
        removeStack.setAmount(removeStack.getAmount() - 1);
        finishRemoveSlots(player, targetItem, removeItem, removedSlots, linkedReturn);
    }

    private boolean failRemoveSlotChance(Player player, ItemStack removeStack, ObjectRemoveSlotItem removeItem) {
        if (removeItem.isSuccess()) {
            return false;
        }
        removeStack.setAmount(removeStack.getAmount() - 1);
        LanguageManager.languageManager.sendStringText(player, "remove-slot-fail-chance");
        removeItem.doFailAction(player);
        return true;
    }

    private void finishRemoveSlots(Player player, ItemStack targetItem, ObjectRemoveSlotItem removeItem,
                                   int removedSlots, ItemStack linkedReturn) {
        int consumedSlots;
        boolean reversedLinkedUse = false;
        if (removeItem.isLinkedExtraItem()) {
            reversedLinkedUse = ObjectExtraSlotsItem.consumeLatestRecordedSlots(
                    targetItem, removeItem.getLinkedExtraItemId(), removedSlots);
            consumedSlots = reversedLinkedUse ? removedSlots : 0;
        } else {
            consumedSlots = ObjectExtraSlotsItem.consumeRecordedSlots(targetItem, removedSlots);
        }
        if (consumedSlots <= 0) {
            return;
        }
        removeItem.recordUse(targetItem);
        LanguageManager.languageManager.sendStringText(player, "remove-slot-success",
                "amount", String.valueOf(consumedSlots));
        removeItem.doSuccessAction(player, consumedSlots);
        if (reversedLinkedUse) {
            CommonUtil.giveOrDrop(player, linkedReturn);
            return;
        }
        if (removeItem.isReturnExtraItems()) {
            if (RemoveSlotReturnGUI.settleSingleAvailableChoice(player, removeItem, consumedSlots)) {
                return;
            }
            RemoveSlotReturnGUI gui = new RemoveSlotReturnGUI(player, removeItem, consumedSlots);
            SchedulerUtil.runTaskLater(gui::openGUI, 1L);
        }
    }

    private List<Enchantment> planRandomDeenchantments(ItemStack targetItem, int slotLimit) {
        List<Enchantment> candidates = new ArrayList<>(targetItem.getEnchantments().keySet());
        Collections.shuffle(candidates);
        List<Enchantment> planned = new ArrayList<>();
        int remainingSlots = EnchantsUtil.getUsedSlot(targetItem);
        for (Enchantment enchantment : candidates) {
            if (remainingSlots <= slotLimit) {
                break;
            }
            planned.add(enchantment);
            remainingSlots -= EnchantsUtil.getUsedSlot(enchantment);
        }
        return remainingSlots <= slotLimit ? planned : null;
    }


    private boolean isApplicableClick(InventoryClickEvent event) {
        if (!(event.getClickedInventory() instanceof PlayerInventory)) {
            return false;
        }
        if (!event.getClick().isRightClick() && !event.getClick().isLeftClick()) {
            return false;
        }
        if (event.isCancelled() || !(event.getWhoClicked() instanceof Player)) {
            return false;
        }
        return ItemUtil.isValid(event.getCurrentItem()) && ItemUtil.isValid(event.getCursor());
    }

    private boolean isCreative(Player player) {
        if (player.getGameMode() != GameMode.CREATIVE) {
            return false;
        }
        LanguageManager.languageManager.sendStringText(player, "error-creative-mode");
        return true;
    }

    private void sendUseLimitReached(Player player, int used, int limit) {
        LanguageManager.languageManager.sendStringText(player, "item-use-limit-reached",
                "used", String.valueOf(used), "limit", String.valueOf(limit));
    }
}
