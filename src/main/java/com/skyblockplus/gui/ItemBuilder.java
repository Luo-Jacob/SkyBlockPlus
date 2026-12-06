package com.skyblockplus.gui;

import com.skyblockplus.lang.LangManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

public class ItemBuilder {
    private final ItemStack stack;
    private final ItemMeta meta;

    public ItemBuilder(Material material) {
        this(new ItemStack(material));
    }

    public ItemBuilder(ItemStack base) {
        this.stack = base.clone();
        this.meta = this.stack.getItemMeta();
    }

    public ItemBuilder amount(int amount) {
        stack.setAmount(Math.max(1, Math.min(64, amount)));
        return this;
    }

    public ItemBuilder name(LangManager lang, String legacyName) {
        if (meta != null) {
            meta.displayName(lang.component(legacyName));
        }
        return this;
    }

    public ItemBuilder lore(LangManager lang, List<String> lines) {
        if (meta != null && lines != null) {
            List<Component> compLines = new ArrayList<>(lines.size());
            for (String l : lines) {
                compLines.add(lang.component(l));
            }
            meta.lore(compLines);
        }
        return this;
    }

    public ItemBuilder addLore(LangManager lang, String... extraLines) {
        if (meta != null && extraLines != null) {
            List<Component> current = meta.lore();
            List<Component> next = current != null ? new ArrayList<>(current) : new ArrayList<>();
            for (String l : extraLines) {
                next.add(lang.component(l));
            }
            meta.lore(next);
        }
        return this;
    }

    public ItemBuilder glow(boolean enabled) {
        if (meta != null && enabled) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        return this;
    }

    public ItemBuilder hideFlags() {
        if (meta != null) {
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        }
        return this;
    }

    public ItemBuilder skullOwner(Player player) {
        if (meta instanceof SkullMeta skullMeta && player != null) {
            skullMeta.setOwningPlayer(player);
        }
        return this;
    }

    public ItemStack build() {
        if (meta != null) {
            meta.addItemFlags(
                    ItemFlag.HIDE_ATTRIBUTES,
                    ItemFlag.HIDE_ENCHANTS,
                    ItemFlag.HIDE_ADDITIONAL_TOOLTIP,
                    ItemFlag.HIDE_DYE,
                    ItemFlag.HIDE_ARMOR_TRIM
            );
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
