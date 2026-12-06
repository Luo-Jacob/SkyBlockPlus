package com.skyblockplus.lobby;

import org.bukkit.Material;

public enum CrateType {
    COMMON(Material.CHEST, 200.0, 2),
    RARE(Material.ENDER_CHEST, 600.0, 5),
    EPIC(Material.SHULKER_BOX, 1500.0, 12);

    private final Material icon;
    private final double coinCost;
    private final int crystalCost;

    CrateType(Material icon, double coinCost, int crystalCost) {
        this.icon = icon;
        this.coinCost = coinCost;
        this.crystalCost = crystalCost;
    }

    public Material getIcon() { return icon; }
    public double getCoinCost() { return coinCost; }
    public int getCrystalCost() { return crystalCost; }

    public static CrateType fromString(String s) {
        if (s == null) return null;
        try {
            return valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
