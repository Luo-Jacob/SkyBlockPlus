package com.skyblockplus.progression;

import org.bukkit.Material;

public enum BoosterType {
    FLY(Material.ELYTRA, 5),
    EXP(Material.EXPERIENCE_BOTTLE, 4),
    FARMING(Material.GOLDEN_HOE, 4),
    SPAWNER(Material.SPAWNER, 6);

    private final Material icon;
    private final int crystalCost;

    BoosterType(Material icon, int crystalCost) {
        this.icon = icon;
        this.crystalCost = crystalCost;
    }

    public Material getIcon() { return icon; }
    public int getCrystalCost() { return crystalCost; }
}
