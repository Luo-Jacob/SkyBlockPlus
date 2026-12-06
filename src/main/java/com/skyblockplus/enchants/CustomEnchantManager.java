package com.skyblockplus.enchants;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.lang.LangManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CustomEnchantManager {
    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;
    private final Map<CustomEnchant, NamespacedKey> keys = new EnumMap<>(CustomEnchant.class);

    public CustomEnchantManager(SkyBlockPlusPlugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
        for (CustomEnchant ce : CustomEnchant.values()) {
            keys.put(ce, new NamespacedKey(plugin, "ce_" + ce.name().toLowerCase()));
        }
    }

    public int getLevel(ItemStack item, CustomEnchant enchant) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return 0;
        Integer lvl = item.getItemMeta().getPersistentDataContainer().get(keys.get(enchant), PersistentDataType.INTEGER);
        return lvl == null ? 0 : Math.max(0, lvl);
    }

    public boolean applyEnchant(Player player, CustomEnchant enchant) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            lang.sendMessage(player, "messages.enchant-hold-item");
            return false;
        }
        if (!enchant.isCompatible(hand.getType())) {
            lang.sendMessage(player, "messages.enchant-incompatible");
            return false;
        }
        int cur = getLevel(hand, enchant);
        if (cur >= enchant.getMaxLevel()) {
            lang.sendMessage(player, "messages.enchant-max");
            return false;
        }
        double coins = enchant.getCoinCost(cur);
        int crystals = enchant.getCrystalCost(cur);
        if (plugin.getEconomyManager().getCoins(player) < coins) {
            lang.sendMessage(player, "messages.not-enough-coins", coins);
            return false;
        }
        if (plugin.getEconomyManager().getCrystals(player.getUniqueId()) < crystals) {
            lang.sendMessage(player, "messages.not-enough-crystals", crystals);
            return false;
        }
        plugin.getEconomyManager().withdrawCoins(player, coins);
        plugin.getEconomyManager().withdrawCrystals(player.getUniqueId(), crystals);

        int next = cur + 1;
        ItemMeta meta = hand.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(keys.get(enchant), PersistentDataType.INTEGER, next);
            rebuildLore(meta, player);
            hand.setItemMeta(meta);
        }
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.9f, 1.15f);
        String name = lang.format(player, "extra.enchant-" + enchant.name());
        lang.sendMessage(player, "messages.enchant-success", name, CustomEnchant.toRoman(next));
        return true;
    }

    private void rebuildLore(ItemMeta meta, Player player) {
        List<Component> oldLore = meta.lore();
        List<Component> cleaned = new ArrayList<>();
        if (oldLore != null) {
            for (Component c : oldLore) {
                String plain = PlainTextComponentSerializer.plainText().serialize(c);
                if (!plain.startsWith("✦ ")) {
                    cleaned.add(c);
                }
            }
        }
        List<Component> out = new ArrayList<>();
        for (CustomEnchant ce : CustomEnchant.values()) {
            Integer lvl = meta.getPersistentDataContainer().get(keys.get(ce), PersistentDataType.INTEGER);
            if (lvl != null && lvl > 0) {
                String label = lang.format(player, "extra.enchant-" + ce.name());
                out.add(lang.component("&d✦ " + label + " " + CustomEnchant.toRoman(lvl)));
            }
        }
        out.addAll(cleaned);
        meta.lore(out);
    }
}
