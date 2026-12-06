package com.skyblockplus.tech;

import org.bukkit.Material;

public enum TechCategory {
    RESOURCES(Material.IRON_INGOT, "tech.categories.RESOURCES"),
    MULTIBLOCKS(Material.BLAST_FURNACE, "tech.categories.MULTIBLOCKS"),
    ELECTRICITY(Material.DAYLIGHT_DETECTOR, "tech.categories.ELECTRICITY"),
    AUTOMATION(Material.HOPPER, "tech.categories.AUTOMATION"),
    TOOLS_MAGIC(Material.NETHERITE_PICKAXE, "tech.categories.TOOLS_MAGIC"),
    STORAGE_TRAVEL(Material.CHEST_MINECART, "tech.categories.STORAGE_TRAVEL");

    private final Material icon;
    private final String langKey;

    TechCategory(Material icon, String langKey) {
        this.icon = icon;
        this.langKey = langKey;
    }

    public Material getIcon() { return icon; }
    public String getLangKey() { return langKey; }
}
