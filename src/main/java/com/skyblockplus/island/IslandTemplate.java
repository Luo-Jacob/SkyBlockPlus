package com.skyblockplus.island;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.data.Directional;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public enum IslandTemplate {
    CLASSIC_OAK(Material.OAK_SAPLING, "templates.classic-name", "templates.classic-lore"),
    DESERT_OASIS(Material.SANDSTONE, "templates.desert-name", "templates.desert-lore"),
    TAIGA_PINE(Material.SPRUCE_SAPLING, "templates.taiga-name", "templates.taiga-lore"),
    ONE_BLOCK(Material.GRASS_BLOCK, "templates.oneblock-name", "templates.oneblock-lore");

    private final Material icon;
    private final String nameKey;
    private final String loreKey;

    IslandTemplate(Material icon, String nameKey, String loreKey) {
        this.icon = icon;
        this.nameKey = nameKey;
        this.loreKey = loreKey;
    }

    public Material getIcon() {
        return icon;
    }

    public String getNameKey() {
        return nameKey;
    }

    public String getLoreKey() {
        return loreKey;
    }

    public static IslandTemplate fromString(String str) {
        if (str == null) return CLASSIC_OAK;
        try {
            return valueOf(str.toUpperCase());
        } catch (IllegalArgumentException e) {
            return CLASSIC_OAK;
        }
    }

    public Location generate(World world, int cx, int cy, int cz, ItemStack optionalTechGuide) {
        clearArea(world, cx, cy, cz, 8);
        return switch (this) {
            case CLASSIC_OAK -> generateClassic(world, cx, cy, cz, optionalTechGuide);
            case DESERT_OASIS -> generateDesert(world, cx, cy, cz, optionalTechGuide);
            case TAIGA_PINE -> generateTaiga(world, cx, cy, cz, optionalTechGuide);
            case ONE_BLOCK -> generateOneBlock(world, cx, cy, cz, optionalTechGuide);
        };
    }

    private void clearArea(World world, int cx, int cy, int cz, int radius) {
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
                for (int y = cy - 6; y <= cy + 14; y++) {
                    Block b = world.getBlockAt(x, y, z);
                    if (!b.getType().isAir()) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    private Location generateClassic(World world, int cx, int cy, int cz, ItemStack guide) {
        // L-shaped classic skyblock platform (6x3x3 + 3x3 extension)
        for (int x = cx - 2; x <= cx + 3; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                world.getBlockAt(x, cy - 2, z).setType(Material.DIRT, false);
                world.getBlockAt(x, cy - 1, z).setType(Material.DIRT, false);
                world.getBlockAt(x, cy, z).setType(Material.GRASS_BLOCK, false);
            }
        }
        for (int x = cx - 2; x <= cx; x++) {
            for (int z = cz + 2; z <= cz + 4; z++) {
                world.getBlockAt(x, cy - 2, z).setType(Material.DIRT, false);
                world.getBlockAt(x, cy - 1, z).setType(Material.DIRT, false);
                world.getBlockAt(x, cy, z).setType(Material.GRASS_BLOCK, false);
            }
        }
        world.getBlockAt(cx, cy - 3, cz).setType(Material.BEDROCK, false);
        world.generateTree(new Location(world, cx + 2, cy + 1, cz), TreeType.TREE);
        placeStarterChest(world.getBlockAt(cx - 1, cy + 1, cz + 3), BlockFace.NORTH, guide,
                new ItemStack(Material.OAK_SAPLING, 2), new ItemStack(Material.BONE_MEAL, 4));
        return new Location(world, cx + 0.5, cy + 1.1, cz + 0.5, 0f, 0f);
    }

    private Location generateDesert(World world, int cx, int cy, int cz, ItemStack guide) {
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                world.getBlockAt(x, cy - 2, z).setType(Material.SANDSTONE, false);
                world.getBlockAt(x, cy - 1, z).setType(Material.SANDSTONE, false);
                world.getBlockAt(x, cy, z).setType(Material.SAND, false);
            }
        }
        world.getBlockAt(cx, cy - 3, cz).setType(Material.BEDROCK, false);
        world.getBlockAt(cx + 2, cy, cz).setType(Material.GRASS_BLOCK, false);
        world.getBlockAt(cx + 1, cy, cz + 1).setType(Material.WATER, false);
        world.getBlockAt(cx - 2, cy + 1, cz - 2).setType(Material.CACTUS, false);
        world.getBlockAt(cx + 2, cy + 1, cz + 1).setType(Material.SUGAR_CANE, false);
        placeStarterChest(world.getBlockAt(cx - 1, cy + 1, cz), BlockFace.EAST, guide,
                new ItemStack(Material.OAK_SAPLING, 1), new ItemStack(Material.DEAD_BUSH, 2));
        return new Location(world, cx + 0.5, cy + 1.1, cz + 0.5, 0f, 0f);
    }

    private Location generateTaiga(World world, int cx, int cy, int cz, ItemStack guide) {
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                world.getBlockAt(x, cy - 2, z).setType(Material.DIRT, false);
                world.getBlockAt(x, cy - 1, z).setType(Material.DIRT, false);
                world.getBlockAt(x, cy, z).setType(Material.GRASS_BLOCK, false);
                if ((x + z) % 2 == 0 && (x != cx || z != cz)) {
                    world.getBlockAt(x, cy + 1, z).setType(Material.SNOW, false);
                }
            }
        }
        world.getBlockAt(cx, cy - 3, cz).setType(Material.BEDROCK, false);
        world.generateTree(new Location(world, cx + 2, cy + 1, cz + 2), TreeType.REDWOOD);
        world.getBlockAt(cx - 2, cy + 1, cz + 2).setType(Material.SWEET_BERRY_BUSH, false);
        placeStarterChest(world.getBlockAt(cx - 1, cy + 1, cz - 1), BlockFace.SOUTH, guide,
                new ItemStack(Material.SPRUCE_SAPLING, 2), new ItemStack(Material.PACKED_ICE, 2));
        return new Location(world, cx + 0.5, cy + 1.1, cz + 0.5, 0f, 0f);
    }

    private Location generateOneBlock(World world, int cx, int cy, int cz, ItemStack guide) {
        world.getBlockAt(cx, cy - 1, cz).setType(Material.BEDROCK, false);
        world.getBlockAt(cx, cy, cz).setType(Material.GRASS_BLOCK, false);
        world.getBlockAt(cx + 1, cy, cz).setType(Material.OAK_PLANKS, false);
        placeStarterChest(world.getBlockAt(cx + 1, cy + 1, cz), BlockFace.WEST, guide,
                new ItemStack(Material.WOODEN_PICKAXE, 1), new ItemStack(Material.OAK_SAPLING, 1));
        return new Location(world, cx + 0.5, cy + 1.1, cz + 0.5, 0f, 0f);
    }

    private void placeStarterChest(Block block, BlockFace facing, ItemStack guide, ItemStack... extras) {
        block.setType(Material.CHEST, false);
        if (block.getBlockData() instanceof Directional dir) {
            dir.setFacing(facing);
            block.setBlockData(dir, false);
        }
        if (block.getState() instanceof Chest chest) {
            Inventory inv = chest.getBlockInventory();
            inv.addItem(
                    new ItemStack(Material.LAVA_BUCKET, 1),
                    new ItemStack(Material.ICE, 2),
                    new ItemStack(Material.OAK_LOG, 4),
                    new ItemStack(Material.WHEAT_SEEDS, 4),
                    new ItemStack(Material.MELON_SLICE, 2),
                    new ItemStack(Material.PUMPKIN_SEEDS, 2),
                    new ItemStack(Material.BREAD, 4)
            );
            for (ItemStack extra : extras) {
                if (extra != null) inv.addItem(extra);
            }
            if (guide != null) {
                inv.addItem(guide);
            }
        }
    }

    public void generateNetherPlatform(World netherWorld, int cx, int cy, int cz) {
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                netherWorld.getBlockAt(x, cy - 1, z).setType(Material.NETHERRACK, false);
                netherWorld.getBlockAt(x, cy, z).setType(Material.CRIMSON_NYLIUM, false);
            }
        }
        netherWorld.getBlockAt(cx, cy - 2, cz).setType(Material.BEDROCK, false);
        netherWorld.getBlockAt(cx + 2, cy + 1, cz).setType(Material.GLOWSTONE, false);
    }

    public void generateEndPlatform(World endWorld, int cx, int cy, int cz) {
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz - 2; z <= cz + 2; z++) {
                endWorld.getBlockAt(x, cy - 1, z).setType(Material.END_STONE, false);
                endWorld.getBlockAt(x, cy, z).setType(Material.END_STONE_BRICKS, false);
            }
        }
        endWorld.getBlockAt(cx, cy - 2, cz).setType(Material.BEDROCK, false);
    }
}
