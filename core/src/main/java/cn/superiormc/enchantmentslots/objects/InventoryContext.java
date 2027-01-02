package cn.superiormc.enchantmentslots.objects;

import cn.superiormc.enchantmentslots.managers.ErrorManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryView;

import java.util.List;

public final class InventoryContext {

    private final int windowId;

    private final int horseId;

    private final int totalSlots;

    public InventoryContext(int windowId, int horseId) {
        this(windowId, horseId, -1);
    }

    private InventoryContext(int windowId, int horseId, int totalSlots) {
        this.windowId = windowId;
        this.horseId = horseId;
        this.totalSlots = totalSlots;
    }

    public InventoryContext withLayout(int size) {
        if (size == totalSlots) {
            return this;
        }
        return new InventoryContext(windowId, horseId, size);
    }

    public boolean matches(Player player, int rawSlot, int slot) {
        if (!hasPlayerInventory() || rawSlot < getTopSlots() || rawSlot >= totalSlots) {
            return false;
        }
        InventoryView view = player.getOpenInventory();
        if (horseId != -1 && (!(view.getTopInventory().getHolder() instanceof Entity horse)
                || horse.getEntityId() != horseId)) {
            return false;
        }
        try {
            return matchesServerSlot(player, rawSlot, slot);
        } catch (ReflectiveOperationException exception) {
            ErrorManager.errorManager.sendErrorMessage("§cCannot verify the open inventory (" + exception
                    + "). Skipping real container slot changes.");
            return false;
        }
    }

    // Bukkit exposes neither the window ID nor the backing inventory of a protocol slot.
    private boolean matchesServerSlot(Player player, int rawSlot, int slot)
            throws ReflectiveOperationException {
        Object serverPlayer = player.getClass().getMethod("getHandle").invoke(player);
        Object handle = serverPlayer.getClass().getField("containerMenu").get(serverPlayer);
        Class<?> menuType = handle.getClass();
        if (menuType.getField("containerId").getInt(handle) != windowId) {
            return false;
        }
        if (!(menuType.getField("slots").get(handle) instanceof List<?> slots)
                || slots.size() != totalSlots) {
            return false;
        }
        Object actual = slots.get(rawSlot);
        Class<?> slotType = menuType.getMethod("getSlot", int.class).getReturnType();
        Object inventory = player.getInventory().getClass().getMethod("getInventory").invoke(player.getInventory());
        return slotType.getField("container").get(actual) == inventory
                && Integer.valueOf(slot).equals(slotType.getMethod("getContainerSlot").invoke(actual));
    }

    public int getWindowId() {
        return windowId;
    }

    public int getHorseId() {
        return horseId;
    }

    public int getTopSlots() {
        return hasPlayerInventory() ? totalSlots - 36 : totalSlots;
    }

    public boolean hasPlayerInventory() {
        return totalSlots > 36;
    }
}
