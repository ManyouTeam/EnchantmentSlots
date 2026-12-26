# 🚀Performance

If you found EnchantmentSlots costs server resource than other plugins, please consider:

* Enable `set-slot-trigger.XXX.enabled` option. If enabled, the plugin will store the enchantment slot of the item in NBT format within the plugin, instead of automatically calculating the enchantment slot of the item every time it interacts.
* With PacketEvents, enable [`settings.add-lore.only-in-player-inventory`](../general-configs/add-lore.md#performance-and-listener-settings) to skip slot and lore processing in virtual menus. Set `settings.add-lore.check-chests-only` to `false` to skip real containers as well.
* Both options maybe have incompatible issue with other plugins, you have to test it before change them in production environment.
