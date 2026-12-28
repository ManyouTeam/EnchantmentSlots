package cn.superiormc.enchantmentslots.protolcol.packetevents;

import cn.superiormc.enchantmentslots.listeners.PlayerCacheListener;
import cn.superiormc.enchantmentslots.methods.AddLore;
import cn.superiormc.enchantmentslots.objects.InventoryContext;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil.SlotTarget;
import cn.superiormc.enchantmentslots.utils.InventorySlotUtil.SlotType;
import cn.superiormc.enchantmentslots.utils.ItemUtil;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientCloseWindow;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerCloseWindow;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerOpenHorseWindow;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerOpenWindow;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class WindowItem implements PacketListener {

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.isCancelled() || !(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (event.getPacketType() == PacketType.Play.Server.OPEN_WINDOW) {
            WrapperPlayServerOpenWindow window = new WrapperPlayServerOpenWindow(event);
            PlayerCacheListener.openWindow(player.getUniqueId(), window.getContainerId(), -1);
        } else if (event.getPacketType() == PacketType.Play.Server.OPEN_HORSE_WINDOW) {
            WrapperPlayServerOpenHorseWindow window = new WrapperPlayServerOpenHorseWindow(event);
            PlayerCacheListener.openWindow(player.getUniqueId(), window.getWindowId(), window.getEntityId());
        } else if (event.getPacketType() == PacketType.Play.Server.CLOSE_WINDOW) {
            PlayerCacheListener.closeWindow(player.getUniqueId(), new WrapperPlayServerCloseWindow(event).getWindowId());
        } else if (event.getPacketType() == PacketType.Play.Server.WINDOW_ITEMS) {
            updateDisplay(player, new WrapperPlayServerWindowItems(event));
        }
    }

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.isCancelled() || event.getPacketType() != PacketType.Play.Client.CLOSE_WINDOW) {
            return;
        }
        Player player = event.getPlayer();
        if (player != null) {
            PlayerCacheListener.closeWindow(player.getUniqueId(), new WrapperPlayClientCloseWindow(event).getWindowId());
        }
    }

    private void updateDisplay(Player player, WrapperPlayServerWindowItems packet) {
        int windowID = packet.getWindowId();
        List<ItemStack> items = packet.getItems();
        InventoryContext context = PlayerCacheListener.updateLayout(player.getUniqueId(), windowID, items.size());
        packet.getCarriedItem().ifPresent(stack -> {
            org.bukkit.inventory.ItemStack carried = SpigotConversionUtil.toBukkitItemStack(stack);
            if (ItemUtil.isValid(carried)) {
                packet.setCarriedItem(SpigotConversionUtil.fromBukkitItemStack(AddLore.autoAddLore(carried, player, true)));
            }
        });
        List<ItemStack> shown = new ArrayList<>(items);
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack item = items.get(slot);
            if (item.isEmpty()) {
                continue;
            }
            SlotTarget target = InventorySlotUtil.resolveSlot(windowID, slot, false, context);
            if (target.type() == SlotType.UNKNOWN) {
                continue;
            }
            org.bukkit.inventory.ItemStack display = AddLore.autoAddLore(
                    SpigotConversionUtil.toBukkitItemStack(item), player, target.isPlayerInventory());
            shown.set(slot, SpigotConversionUtil.fromBukkitItemStack(display));
        }
        packet.setItems(shown);
    }
}
