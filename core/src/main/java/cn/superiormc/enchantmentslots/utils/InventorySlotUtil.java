package cn.superiormc.enchantmentslots.utils;

import cn.superiormc.enchantmentslots.objects.InventoryContext;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

public final class InventorySlotUtil {

    public enum SlotType {
        PLAYER,
        PLAYER_CRAFTING,
        CONTAINER,
        CURSOR,
        UNKNOWN
    }

    public record SlotTarget(SlotType type, int bukkitSlot, InventoryContext context, int rawSlot) {

        public SlotTarget(SlotType type, int bukkitSlot) {
            this(type, bukkitSlot, null, -1);
        }

        public boolean isPlayerInventory() {
            return type == SlotType.PLAYER;
        }
    }

    private static final SlotTarget UNKNOWN = new SlotTarget(SlotType.UNKNOWN, -1);

    private static final SlotTarget CURSOR = new SlotTarget(SlotType.CURSOR, -1);

    private static final SlotTarget CRAFTING = new SlotTarget(SlotType.PLAYER_CRAFTING, -1);

    private static final SlotTarget CONTAINER = new SlotTarget(SlotType.CONTAINER, -1);

    private InventorySlotUtil() {
    }

    public static SlotTarget resolveSlot(int windowID, int slot, boolean legacyProtocol, InventoryContext context) {
        if (legacyProtocol && windowID == -1) {
            return CURSOR;
        }
        if (legacyProtocol && windowID == -2) {
            return resolveDirectPlayerSlot(slot);
        }
        if (windowID < 0 || slot < 0) {
            return UNKNOWN;
        }
        if (windowID == 0) {
            if (slot <= 4) {
                return CRAFTING;
            }
            if (slot <= 8) {
                return resolveDirectPlayerSlot(44 - slot);
            }
            if (slot <= 35) {
                return resolveDirectPlayerSlot(slot);
            }
            if (slot <= 44) {
                return resolveDirectPlayerSlot(slot - 36);
            }
            return slot == 45 ? resolveDirectPlayerSlot(40) : UNKNOWN;
        }
        if (context == null || context.getWindowId() != windowID || context.getTopSlots() < 0) {
            return UNKNOWN;
        }
        int index = slot - context.getTopSlots();
        if (index < 0) {
            return CONTAINER;
        }
        if (!context.hasPlayerInventory() || index >= 36) {
            return UNKNOWN;
        }
        int bukkitSlot = index < 27 ? index + 9 : index - 27;
        return new SlotTarget(SlotType.PLAYER, bukkitSlot, context, slot);
    }

    public static SlotTarget resolveDirectPlayerSlot(int slot) {
        return slot >= 0 && slot <= 40 ? new SlotTarget(SlotType.PLAYER, slot) : UNKNOWN;
    }

    public static SlotTarget resolveEventSlot(Player player, int rawSlot, int slot) {
        InventoryView view = player.getOpenInventory();
        int topSize = view.getTopInventory().getSize();
        boolean personal = view.getType() == InventoryType.CRAFTING || view.getType() == InventoryType.CREATIVE;
        if (rawSlot < topSize || rawSlot >= topSize + (personal ? 41 : 36)
                || (!personal && slot >= 36) || !player.getInventory().equals(view.getBottomInventory())) {
            return UNKNOWN;
        }
        return resolveDirectPlayerSlot(slot);
    }

    // Paper can report a personal equipment update against the currently open container.
    public static boolean isAmbiguousEquipment(Player player, int rawSlot, ItemStack item) {
        if (player.getOpenInventory().getType() == InventoryType.CRAFTING) {
            return false;
        }
        if (rawSlot == 45) {
            return item.equals(getItemFromSlot(player, 40));
        }
        return rawSlot >= 5 && rawSlot <= 8 && item.equals(getItemFromSlot(player, 44 - rawSlot));
    }

    public static ItemStack getItemFromSlot(Player player, int slot) {
        if (slot < 0 || slot > 40) {
            return null;
        }
        return player.getInventory().getItem(slot);
    }
}
