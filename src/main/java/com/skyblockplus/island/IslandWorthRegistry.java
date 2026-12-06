package com.skyblockplus.island;

import org.bukkit.Material;
import org.bukkit.block.Biome;

import java.util.List;
import java.util.Map;

public final class IslandWorthRegistry {
    private static final Map<Material, Double> BLOCK_WORTH = Map.ofEntries(
            Map.entry(Material.COBBLESTONE, 0.2),
            Map.entry(Material.STONE, 0.5),
            Map.entry(Material.OAK_LOG, 1.0),
            Map.entry(Material.SPRUCE_LOG, 1.0),
            Map.entry(Material.COAL_BLOCK, 3.0),
            Map.entry(Material.COPPER_BLOCK, 5.0),
            Map.entry(Material.IRON_BLOCK, 12.0),
            Map.entry(Material.GOLD_BLOCK, 20.0),
            Map.entry(Material.REDSTONE_BLOCK, 10.0),
            Map.entry(Material.LAPIS_BLOCK, 12.0),
            Map.entry(Material.DIAMOND_BLOCK, 60.0),
            Map.entry(Material.EMERALD_BLOCK, 80.0),
            Map.entry(Material.NETHERITE_BLOCK, 250.0),
            Map.entry(Material.BEACON, 150.0),
            Map.entry(Material.HOPPER, 6.0),
            Map.entry(Material.SPAWNER, 100.0),
            Map.entry(Material.ENCHANTING_TABLE, 35.0),
            Map.entry(Material.OBSIDIAN, 5.0),
            Map.entry(Material.CRYING_OBSIDIAN, 15.0),
            Map.entry(Material.ANCIENT_DEBRIS, 60.0),
            Map.entry(Material.GLOWSTONE, 4.0),
            Map.entry(Material.QUARTZ_BLOCK, 4.0),
            Map.entry(Material.SEA_LANTERN, 8.0)
    );

    public record BiomeOption(Biome biome, Material icon, String langKey, double cost) {}

    public static final List<BiomeOption> BIOMES = List.of(
            new BiomeOption(Biome.PLAINS, Material.GRASS_BLOCK, "biomes.PLAINS", 100),
            new BiomeOption(Biome.FOREST, Material.OAK_SAPLING, "biomes.FOREST", 150),
            new BiomeOption(Biome.DESERT, Material.SAND, "biomes.DESERT", 200),
            new BiomeOption(Biome.TAIGA, Material.SPRUCE_SAPLING, "biomes.TAIGA", 200),
            new BiomeOption(Biome.SNOWY_PLAINS, Material.SNOW_BLOCK, "biomes.SNOWY_PLAINS", 250),
            new BiomeOption(Biome.JUNGLE, Material.JUNGLE_SAPLING, "biomes.JUNGLE", 300),
            new BiomeOption(Biome.SAVANNA, Material.ACACIA_SAPLING, "biomes.SAVANNA", 200),
            new BiomeOption(Biome.SWAMP, Material.LILY_PAD, "biomes.SWAMP", 250),
            new BiomeOption(Biome.MUSHROOM_FIELDS, Material.RED_MUSHROOM_BLOCK, "biomes.MUSHROOM_FIELDS", 800),
            new BiomeOption(Biome.CHERRY_GROVE, Material.CHERRY_SAPLING, "biomes.CHERRY_GROVE", 500),
            new BiomeOption(Biome.NETHER_WASTES, Material.NETHERRACK, "biomes.NETHER_WASTES", 600),
            new BiomeOption(Biome.THE_END, Material.END_STONE, "biomes.THE_END", 800)
    );

    private IslandWorthRegistry() {
    }

    public static double getWorth(Material mat) {
        return BLOCK_WORTH.getOrDefault(mat, 0.1);
    }

    public static int calculateLevel(double worth) {
        return (int) Math.floor(worth / 50.0);
    }
}
