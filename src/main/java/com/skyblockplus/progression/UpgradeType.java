package com.skyblockplus.progression;

import org.bukkit.Material;

public enum UpgradeType {
    ISLAND_SIZE(Material.GRASS_BLOCK, 5, 500.0, 2),
    TEAM_LIMIT(Material.PLAYER_HEAD, 4, 400.0, 2),
    WARP_LIMIT(Material.ENDER_PEARL, 4, 300.0, 1),
    ORE_GENERATOR(Material.DIAMOND_ORE, 5, 800.0, 3),
    CROP_GROWTH(Material.WHEAT, 3, 600.0, 2),
    SPAWNER_RATE(Material.SPAWNER, 4, 1000.0, 4),
    BANK_LIMIT(Material.GOLD_INGOT, 5, 500.0, 2),
    VOID_PROTECTION(Material.FEATHER, 1, 1200.0, 5);

    private final Material icon;
    private final int maxLevel;
    private final double baseCoins;
    private final int baseCrystals;

    UpgradeType(Material icon, int maxLevel, double baseCoins, int baseCrystals) {
        this.icon = icon;
        this.maxLevel = maxLevel;
        this.baseCoins = baseCoins;
        this.baseCrystals = baseCrystals;
    }

    public Material getIcon() { return icon; }
    public int getMaxLevel() { return maxLevel; }

    public double getCoinCost(int currentLevel) {
        return Math.round(baseCoins * Math.pow(1.75, currentLevel));
    }

    public int getCrystalCost(int currentLevel) {
        return baseCrystals * (currentLevel + 1);
    }

    public String describeBonus(int level, int baseRadius, int baseTeam, int baseWarp, double baseBank) {
        return switch (this) {
            case ISLAND_SIZE -> {
                int d = (baseRadius + level * 16) * 2;
                yield d + "x" + d + " (r=" + (d / 2) + ")";
            }
            case TEAM_LIMIT -> (baseTeam + level * 2) + " members";
            case WARP_LIMIT -> (baseWarp + level * 2) + " warps";
            case ORE_GENERATOR -> (level * 3) + "% ore chance";
            case CROP_GROWTH -> "+" + level + " growth stage";
            case SPAWNER_RATE -> "-" + (level * 30) + " ticks delay";
            case BANK_LIMIT -> String.format("%.0f", baseBank * (level + 1));
            case VOID_PROTECTION -> level > 0 ? "Active" : "Inactive";
        };
    }
}
