package cn.superiormc.enchantmentslots.protolcol.packetevents;

import cn.superiormc.enchantmentslots.EnchantmentSlots;
import cn.superiormc.enchantmentslots.listeners.PlayerCacheListener;
import cn.superiormc.enchantmentslots.managers.ConfigManager;
import cn.superiormc.enchantmentslots.methods.AddLore;
import cn.superiormc.enchantmentslots.methods.SlotUtil;
import cn.superiormc.enchantmentslots.objects.InventoryChangeGuard;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil.SlotTarget;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil.SlotType;
import cn.superiormc.enchantmentslots.utils.ItemUtil;
import cn.superiormc.enchantmentslots.utils.SchedulerUtil;
import cn.superiormc.enchantmentslots.utils.TextUtil;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetCursorItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPlayerInventory;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class SetSlots implements PacketListener {

    private static final String TRIGGER = "settings.set-slot-trigger.SetSlotPacket";

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.isCancelled() || (event.getPacketType() != PacketType.Play.Server.SET_SLOT
                && event.getPacketType() != PacketType.Play.Server.SET_PLAYER_INVENTORY)) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null) {
            return;
        }

        PacketWrapper<?> previous = event.getLastUsedWrapper();
        if (event.getPacketType() == PacketType.Play.Server.SET_PLAYER_INVENTORY) {
            WrapperPlayServerSetPlayerInventory packet = new WrapperPlayServerSetPlayerInventory(event);
            SlotTarget target = InventorySlotUtil.resolveDirectPlayerSlot(packet.getSlot());
            packet.setStack(updateItem(event, previous, target, packet.getStack()));
        } else {
            WrapperPlayServerSetSlot packet = new WrapperPlayServerSetSlot(event);
            SlotTarget target = InventorySlotUtil.resolveSlot(packet.getWindowId(), packet.getSlot(),
                    event.getServerVersion().isOlderThan(ServerVersion.V_1_21_2),
                    PlayerCacheListener.getInventoryContext(player.getUniqueId()));
            packet.setItem(updateItem(event, previous, target, packet.getItem()));
        }
    }

    private ItemStack updateItem(PacketSendEvent event, PacketWrapper<?> previous, SlotTarget target, ItemStack stack) {
        if (target.type() == SlotType.UNKNOWN) {
            return stack;
        }
        Player player = event.getPlayer();
        org.bukkit.inventory.ItemStack item = SpigotConversionUtil.toBukkitItemStack(stack);
        if (!ItemUtil.isValid(item)) {
            if (target.isPlayerInventory()) {
                PlayerCacheListener.forgetWrite(player.getUniqueId(), target.bukkitSlot());
            }
            return stack;
        }

        if (target.isPlayerInventory() && (ConfigManager.configManager.getBoolean(TRIGGER + ".enabled", true)
                || ConfigManager.configManager.getBoolean(TRIGGER + ".remove-illegal-excess-enchant.enabled", true))) {
            ItemStack original = previous == null ? stack : readOriginal(event, previous);
            if (!original.isEmpty()) {
                InventoryChangeGuard guard = new InventoryChangeGuard(player, target,
                        original == stack ? item : SpigotConversionUtil.toBukkitItemStack(original));
                event.getPostTasks().add(() -> scheduleChange(event, guard));
            } else if (ConfigManager.configManager.getBoolean("debug", false)) {
                TextUtil.sendMessage(null, TextUtil.pluginPrefix() + " §fSkipped inventory change for "
                        + player.getName() + ": original packet or slot changed.");
            }
        }
        boolean playerDisplay = target.isPlayerInventory() || target.type() == SlotType.CURSOR;
        return SpigotConversionUtil.fromBukkitItemStack(AddLore.autoAddLore(item, player, playerDisplay));
    }

    // A previous listener may have edited the shared wrapper. Read the original bytes only in that case.
    static ItemStack readOriginal(PacketSendEvent event, PacketWrapper<?> previous) {
        PacketSendEvent copy = event.clone();
        if (copy == null) {
            return ItemStack.EMPTY;
        }
        try {
            if (previous instanceof WrapperPlayServerSetSlot slot) {
                WrapperPlayServerSetSlot original = new WrapperPlayServerSetSlot(copy);
                if (slot.getWindowId() == original.getWindowId() && slot.getSlot() == original.getSlot()) {
                    return original.getItem();
                }
            } else if (previous instanceof WrapperPlayServerSetPlayerInventory direct) {
                WrapperPlayServerSetPlayerInventory original = new WrapperPlayServerSetPlayerInventory(copy);
                if (direct.getSlot() == original.getSlot()) {
                    return original.getStack();
                }
            } else if (previous instanceof WrapperPlayServerSetCursorItem) {
                return new WrapperPlayServerSetCursorItem(copy).getStack();
            }
            return ItemStack.EMPTY;
        } finally {
            copy.cleanUp();
        }
    }

    private void scheduleChange(PacketSendEvent event, InventoryChangeGuard guard) {
        if (event.isCancelled()) {
            return;
        }
        Player player = event.getPlayer();
        Runnable change = () -> guard.apply(working -> SlotUtil.updateSlots(working, player, true));
        boolean runSync = ConfigManager.configManager.getBoolean(TRIGGER + ".remove-illegal-excess-enchant.run-sync", true);
        if (runSync || EnchantmentSlots.isFolia || !Bukkit.isPrimaryThread()) {
            SchedulerUtil.runSync(player, change);
        } else {
            change.run();
        }
    }
}
