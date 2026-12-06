package com.skyblockplus.lobby;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class PresetMapBuilder {
    private PresetMapBuilder() {
    }

    /**
     * Builds a beautified Sky Sanctuary Lobby platform (radius 18) centered at center.
     * Returns the safe center spawn Location.
     */
    public static Location buildLobby(Location center) {
        World w = center.getWorld();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        clearSpace(w, cx, cy, cz, 20, 14);

        // Circular Quartz + White Concrete + Sea Lantern Sanctuary Floor
        for (int dx = -18; dx <= 18; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 18.4) continue;

                Block base = w.getBlockAt(cx + dx, cy - 2, cz + dz);
                Block sub = w.getBlockAt(cx + dx, cy - 1, cz + dz);
                Block floor = w.getBlockAt(cx + dx, cy, cz + dz);

                base.setType(Material.SMOOTH_QUARTZ, false);
                sub.setType(Material.QUARTZ_BRICKS, false);

                if (dist <= 3.5) {
                    floor.setType(Material.GOLD_BLOCK, false);
                } else if (dist <= 4.6) {
                    floor.setType(Material.SEA_LANTERN, false);
                } else if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                    floor.setType(Material.QUARTZ_BLOCK, false);
                } else if (dist >= 17.2) {
                    floor.setType(Material.QUARTZ_PILLAR, false);
                    // Glass safety railing around perimeter (except cardinal archways)
                    if (Math.abs(dx) > 2 && Math.abs(dz) > 2) {
                        w.getBlockAt(cx + dx, cy + 1, cz + dz).setType(Material.WHITE_STAINED_GLASS_PANE, false);
                    }
                } else if ((Math.abs(dx) + Math.abs(dz)) % 6 == 0) {
                    floor.setType(Material.SEA_LANTERN, false);
                } else {
                    floor.setType(Material.WHITE_CONCRETE, false);
                }
            }
        }

        // Central Beacon Monument under center spawn
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.DIAMOND_BLOCK, false);
            }
        }
        w.getBlockAt(cx, cy, cz).setType(Material.WHITE_STAINED_GLASS, false);
        w.getBlockAt(cx, cy - 1, cz).setType(Material.BEACON, false);

        // 4 Cardinal Grand Archways + Hanging Lanterns
        int[][] dirs = {{0, -16}, {0, 16}, {-16, 0}, {16, 0}};
        for (int[] d : dirs) {
            boolean zAxis = d[0] == 0;
            for (int h = 1; h <= 5; h++) {
                if (zAxis) {
                    w.getBlockAt(cx - 2, cy + h, cz + d[1]).setType(Material.QUARTZ_PILLAR, false);
                    w.getBlockAt(cx + 2, cy + h, cz + d[1]).setType(Material.QUARTZ_PILLAR, false);
                } else {
                    w.getBlockAt(cx + d[0], cy + h, cz - 2).setType(Material.QUARTZ_PILLAR, false);
                    w.getBlockAt(cx + d[0], cy + h, cz + 2).setType(Material.QUARTZ_PILLAR, false);
                }
            }
            for (int span = -2; span <= 2; span++) {
                int ax = zAxis ? cx + span : cx + d[0];
                int az = zAxis ? cz + d[1] : cz + span;
                w.getBlockAt(ax, cy + 6, az).setType(Material.CHISELED_QUARTZ_BLOCK, false);
            }
            w.getBlockAt(cx + d[0], cy + 5, cz + d[1]).setType(Material.LANTERN, false);
        }

        // 4 Decorative Cherry/Oak Planters + NPC Pedestals
        int[][] planters = {{11, 11}, {-11, 11}, {11, -11}, {-11, -11}};
        for (int[] p : planters) {
            int px = cx + p[0];
            int pz = cz + p[1];
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    w.getBlockAt(px + dx, cy, pz + dz).setType(Material.GRASS_BLOCK, false);
                }
            }
            w.generateTree(new Location(w, px, cy + 1, pz), TreeType.CHERRY);
        }

        int[][] pedestals = {{6, 6}, {-6, 6}, {6, -6}, {-6, -6}};
        for (int[] ped : pedestals) {
            w.getBlockAt(cx + ped[0], cy + 1, cz + ped[1]).setType(Material.QUARTZ_SLAB, false);
            w.getBlockAt(cx + ped[0], cy, cz + ped[1]).setType(Material.SEA_LANTERN, false);
        }

        return new Location(w, cx + 0.5, cy + 1.1, cz + 0.5, 0f, 0f);
    }

    /**
     * Builds a beautified Sky Gladiator Colosseum PvP Arena (radius 22) centered at center.
     * Returns the safe center spawn Location.
     */
    public static Location buildPvpArena(Location center) {
        World w = center.getWorld();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        clearSpace(w, cx, cy, cz, 24, 14);

        for (int dx = -22; dx <= 22; dx++) {
            for (int dz = -22; dz <= 22; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 22.4) continue;

                w.getBlockAt(cx + dx, cy - 2, cz + dz).setType(Material.OBSIDIAN, false);
                w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.DEEPSLATE_BRICKS, false);
                Block floor = w.getBlockAt(cx + dx, cy, cz + dz);

                if (dist <= 3.2) {
                    floor.setType(Material.GOLD_BLOCK, false);
                } else if (dist <= 4.3) {
                    floor.setType(Material.RED_STAINED_GLASS, false);
                    w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.GLOWSTONE, false);
                } else if (dist >= 20.5) {
                    floor.setType(Material.POLISHED_BLACKSTONE_BRICKS, false);
                    // Colosseum perimeter wall (6 blocks high) with battlements
                    for (int h = 1; h <= 5; h++) {
                        w.getBlockAt(cx + dx, cy + h, cz + dz).setType(
                                h % 2 == 0 ? Material.DEEPSLATE_BRICKS : Material.POLISHED_BLACKSTONE_BRICKS, false);
                    }
                    if ((Math.abs(dx) + Math.abs(dz)) % 2 == 0) {
                        w.getBlockAt(cx + dx, cy + 6, cz + dz).setType(Material.POLISHED_BLACKSTONE_SLAB, false);
                    }
                    if ((Math.abs(dx) + Math.abs(dz)) % 5 == 0) {
                        w.getBlockAt(cx + dx, cy + 6, cz + dz).setType(Material.SOUL_LANTERN, false);
                    }
                } else if (Math.abs(dx) == Math.abs(dz)) {
                    floor.setType(Material.CRIMSON_HYPHAE, false);
                } else if (dist >= 14.0 && dist <= 15.2) {
                    floor.setType(Material.RED_CONCRETE, false);
                } else {
                    floor.setType((dx + dz) % 2 == 0 ? Material.DEEPSLATE_TILES : Material.POLISHED_BLACKSTONE, false);
                }
            }
        }

        // 4 Tactical Cover Pillars + Glow Lighting
        int[][] pillars = {{8, 8}, {-8, 8}, {8, -8}, {-8, -8}};
        for (int[] p : pillars) {
            int px = cx + p[0];
            int pz = cz + p[1];
            for (int h = 1; h <= 4; h++) {
                w.getBlockAt(px, cy + h, pz).setType(Material.CHISELED_POLISHED_BLACKSTONE, false);
            }
            w.getBlockAt(px, cy + 5, pz).setType(Material.SHROOMLIGHT, false);
        }

        // 4 Raised Battle Platforms at Cardinal Inner Points
        int[][] platforms = {{0, 12}, {0, -12}, {12, 0}, {-12, 0}};
        for (int[] pl : platforms) {
            int px = cx + pl[0];
            int pz = cz + pl[1];
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    w.getBlockAt(px + dx, cy + 1, pz + dz).setType(Material.POLISHED_BLACKSTONE_SLAB, false);
                }
            }
        }

        return new Location(w, cx + 0.5, cy + 1.1, cz + 0.5, 0f, 0f);
    }

    private static void clearSpace(World w, int cx, int cy, int cz, int radius, int height) {
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
                for (int y = cy - 2; y <= cy + height; y++) {
                    Block b = w.getBlockAt(x, y, z);
                    if (!b.getType().isAir()) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
    }
}
