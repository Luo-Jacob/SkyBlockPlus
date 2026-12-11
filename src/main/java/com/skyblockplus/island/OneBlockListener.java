package com.skyblockplus.island;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class OneBlockListener implements Listener {
    public record LootSpec(String materialName, int minAmount, int maxAmount, int weight, int minTier) {}
    public record LootRoll(String materialName, int amount) {}
    public record BlockWeight(String materialName, int weight, boolean rare) {}

    private static final List<Material> PHASE_1_PLAINS = List.of(
            Material.GRASS_BLOCK, Material.DIRT, Material.OAK_LOG, Material.CLAY, Material.COBBLESTONE, Material.OAK_LEAVES);
    private static final List<Material> PHASE_2_CAVES = List.of(
            Material.STONE, Material.COBBLESTONE, Material.COAL_ORE, Material.IRON_ORE, Material.COPPER_ORE, Material.GRAVEL);
    private static final List<Material> PHASE_3_JUNGLE = List.of(
            Material.JUNGLE_LOG, Material.MOSS_BLOCK, Material.MELON, Material.EMERALD_ORE, Material.PODZOL, Material.CLAY);
    private static final List<Material> PHASE_4_DESERT = List.of(
            Material.SAND, Material.SANDSTONE, Material.GOLD_ORE, Material.REDSTONE_ORE, Material.TERRACOTTA, Material.COAL_ORE);
    private static final List<Material> PHASE_5_NETHER = List.of(
            Material.NETHERRACK, Material.NETHER_QUARTZ_ORE, Material.NETHER_GOLD_ORE, Material.SOUL_SAND, Material.GLOWSTONE, Material.BASALT);
    private static final List<Material> PHASE_6_END = List.of(
            Material.END_STONE, Material.PURPUR_BLOCK, Material.DIAMOND_ORE, Material.EMERALD_ORE, Material.OBSIDIAN, Material.ANCIENT_DEBRIS);

    private static final List<LootSpec> BONUS_LOOT_TABLE = List.of(
            new LootSpec("OAK_SAPLING", 1, 3, 14, 1),
            new LootSpec("BIRCH_SAPLING", 1, 2, 10, 1),
            new LootSpec("SPRUCE_SAPLING", 1, 2, 10, 1),
            new LootSpec("WHEAT_SEEDS", 2, 6, 14, 1),
            new LootSpec("MELON_SEEDS", 1, 3, 9, 1),
            new LootSpec("PUMPKIN_SEEDS", 1, 3, 9, 1),
            new LootSpec("CARROT", 1, 4, 10, 1),
            new LootSpec("POTATO", 1, 4, 10, 1),
            new LootSpec("BREAD", 2, 5, 14, 1),
            new LootSpec("COOKED_BEEF", 1, 4, 10, 1),
            new LootSpec("BONE_MEAL", 3, 8, 13, 1),
            new LootSpec("OAK_LOG", 2, 6, 12, 1),
            new LootSpec("TORCH", 4, 12, 12, 1),
            new LootSpec("COAL", 2, 8, 12, 1),
            new LootSpec("STRING", 2, 5, 8, 1),
            new LootSpec("LEATHER", 1, 4, 8, 1),
            new LootSpec("WATER_BUCKET", 1, 1, 7, 1),
            new LootSpec("ICE", 1, 3, 8, 1),
            new LootSpec("IRON_INGOT", 1, 5, 11, 2),
            new LootSpec("COPPER_INGOT", 2, 6, 10, 2),
            new LootSpec("LAVA_BUCKET", 1, 1, 6, 2),
            new LootSpec("IRON_PICKAXE", 1, 1, 5, 2),
            new LootSpec("REDSTONE", 3, 8, 9, 2),
            new LootSpec("LAPIS_LAZULI", 3, 8, 8, 2),
            new LootSpec("GOLD_INGOT", 1, 4, 8, 3),
            new LootSpec("AMETHYST_SHARD", 2, 5, 7, 3),
            new LootSpec("SLIME_BALL", 1, 3, 6, 3),
            new LootSpec("GOLDEN_APPLE", 1, 2, 5, 3),
            new LootSpec("EXPERIENCE_BOTTLE", 2, 6, 7, 3),
            new LootSpec("NAME_TAG", 1, 1, 4, 3),
            new LootSpec("HOPPER", 1, 1, 5, 3),
            new LootSpec("ENDER_PEARL", 1, 3, 6, 4),
            new LootSpec("GLOWSTONE_DUST", 2, 6, 7, 4),
            new LootSpec("QUARTZ", 2, 6, 7, 4),
            new LootSpec("OBSIDIAN", 1, 3, 5, 4),
            new LootSpec("BLAZE_ROD", 1, 2, 4, 5),
            new LootSpec("EMERALD", 1, 4, 6, 4),
            new LootSpec("DIAMOND", 1, 3, 5, 4),
            new LootSpec("DIAMOND_PICKAXE", 1, 1, 2, 5),
            new LootSpec("NETHERITE_SCRAP", 1, 2, 2, 5),
            new LootSpec("ENCHANTED_GOLDEN_APPLE", 1, 1, 1, 6)
    );

    private static final List<BlockWeight> RANDOM_BLOCK_POOL = List.of(
            new BlockWeight("GRASS_BLOCK", 16, false),
            new BlockWeight("DIRT", 16, false),
            new BlockWeight("COARSE_DIRT", 8, false),
            new BlockWeight("MOSS_BLOCK", 8, false),
            new BlockWeight("CLAY", 8, false),
            new BlockWeight("SAND", 10, false),
            new BlockWeight("RED_SAND", 6, false),
            new BlockWeight("GRAVEL", 10, false),
            new BlockWeight("OAK_LOG", 14, false),
            new BlockWeight("BIRCH_LOG", 10, false),
            new BlockWeight("SPRUCE_LOG", 10, false),
            new BlockWeight("JUNGLE_LOG", 7, false),
            new BlockWeight("CHERRY_LOG", 7, false),
            new BlockWeight("DARK_OAK_LOG", 7, false),
            new BlockWeight("OAK_LEAVES", 8, false),
            new BlockWeight("COBBLESTONE", 16, false),
            new BlockWeight("STONE", 14, false),
            new BlockWeight("DEEPSLATE", 10, false),
            new BlockWeight("ANDESITE", 8, false),
            new BlockWeight("GRANITE", 8, false),
            new BlockWeight("DIORITE", 8, false),
            new BlockWeight("SANDSTONE", 8, false),
            new BlockWeight("TERRACOTTA", 6, false),
            new BlockWeight("BRICKS", 6, false),
            new BlockWeight("ICE", 7, false),
            new BlockWeight("PACKED_ICE", 5, false),
            new BlockWeight("BLUE_ICE", 3, false),
            new BlockWeight("SNOW_BLOCK", 6, false),
            new BlockWeight("HAY_BLOCK", 6, false),
            new BlockWeight("MELON", 6, false),
            new BlockWeight("PUMPKIN", 5, false),
            new BlockWeight("BONE_BLOCK", 4, false),
            new BlockWeight("HONEYCOMB_BLOCK", 4, false),
            new BlockWeight("WHITE_WOOL", 6, false),
            new BlockWeight("BOOKSHELF", 4, false),
            new BlockWeight("COAL_ORE", 12, false),
            new BlockWeight("COPPER_ORE", 10, false),
            new BlockWeight("IRON_ORE", 10, false),
            new BlockWeight("DEEPSLATE_IRON_ORE", 6, false),
            new BlockWeight("GOLD_ORE", 7, false),
            new BlockWeight("DEEPSLATE_GOLD_ORE", 4, false),
            new BlockWeight("REDSTONE_ORE", 7, false),
            new BlockWeight("LAPIS_ORE", 6, false),
            new BlockWeight("EMERALD_ORE", 4, true),
            new BlockWeight("DIAMOND_ORE", 3, true),
            new BlockWeight("DEEPSLATE_DIAMOND_ORE", 2, true),
            new BlockWeight("NETHERRACK", 8, false),
            new BlockWeight("SOUL_SAND", 5, false),
            new BlockWeight("BASALT", 6, false),
            new BlockWeight("GLOWSTONE", 5, false),
            new BlockWeight("NETHER_QUARTZ_ORE", 6, false),
            new BlockWeight("NETHER_GOLD_ORE", 5, false),
            new BlockWeight("OBSIDIAN", 4, false),
            new BlockWeight("CRYING_OBSIDIAN", 3, true),
            new BlockWeight("AMETHYST_BLOCK", 5, false),
            new BlockWeight("PRISMARINE", 4, false),
            new BlockWeight("SEA_LANTERN", 4, false),
            new BlockWeight("END_STONE", 6, false),
            new BlockWeight("PURPUR_BLOCK", 4, false),
            new BlockWeight("COPPER_BLOCK", 3, false),
            new BlockWeight("IRON_BLOCK", 2, true),
            new BlockWeight("GOLD_BLOCK", 2, true),
            new BlockWeight("EMERALD_BLOCK", 1, true),
            new BlockWeight("DIAMOND_BLOCK", 1, true),
            new BlockWeight("ANCIENT_DEBRIS", 1, true)
    );

    private static final int TOTAL_RANDOM_WEIGHT = RANDOM_BLOCK_POOL.stream().mapToInt(BlockWeight::weight).sum();
    private static final Set<String> RARE_BLOCK_NAMES;

    static {
        Set<String> rare = new HashSet<>();
        for (BlockWeight bw : RANDOM_BLOCK_POOL) {
            if (bw.rare()) rare.add(bw.materialName());
        }
        RARE_BLOCK_NAMES = Collections.unmodifiableSet(rare);
    }

    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final IslandManager islands;

    public OneBlockListener(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, IslandManager islands) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.islands = islands;
    }

    public static int getPhase(int count) {
        if (count < 50) return 1;
        if (count < 150) return 2;
        if (count < 300) return 3;
        if (count < 500) return 4;
        if (count < 800) return 5;
        return 6;
    }

    public static String getPhaseName(int phase, String langCode) {
        boolean zh = LangManager.ZH_CN.equals(langCode);
        return switch (phase) {
            case 1 -> zh ? "翠绿平原" : "Plains";
            case 2 -> zh ? "幽暗矿洞" : "Underground Caves";
            case 3 -> zh ? "热带雨林" : "Lush Jungle";
            case 4 -> zh ? "灼热沙漠" : "Scorching Desert";
            case 5 -> zh ? "炙热下界" : "Nether Wastes";
            default -> zh ? "终末末地" : "The End";
        };
    }

    public static boolean isInNineSelectGrid(int bx, int by, int bz, int cx, int cy, int cz) {
        return by == cy && Math.abs(bx - cx) <= 1 && Math.abs(bz - cz) <= 1;
    }

    public static String pickRandomBlockName(Random rng) {
        int roll = rng.nextInt(TOTAL_RANDOM_WEIGHT);
        int acc = 0;
        for (BlockWeight bw : RANDOM_BLOCK_POOL) {
            acc += bw.weight();
            if (roll < acc) {
                return bw.materialName();
            }
        }
        return "GRASS_BLOCK";
    }

    public static Material pickRandomBlockMaterial() {
        String name = pickRandomBlockName(ThreadLocalRandom.current());
        Material mat = Material.matchMaterial(name);
        return mat != null ? mat : Material.GRASS_BLOCK;
    }

    public static List<LootRoll> rollBonusLoot(int tier, Random rng) {
        List<LootSpec> candidates = new ArrayList<>();
        for (LootSpec spec : BONUS_LOOT_TABLE) {
            if (spec.minTier() <= Math.max(1, tier)) {
                candidates.add(spec);
            }
        }
        if (candidates.isEmpty()) return List.of();
        int desiredCount = 3 + rng.nextInt(4); // 3 to 6 distinct items per chest
        List<LootRoll> results = new ArrayList<>(desiredCount);
        Set<String> picked = new HashSet<>();

        for (int i = 0; i < desiredCount && !candidates.isEmpty(); i++) {
            int totalWeight = 0;
            for (LootSpec spec : candidates) totalWeight += spec.weight();
            int roll = rng.nextInt(totalWeight);
            int acc = 0;
            LootSpec chosen = candidates.get(0);
            for (LootSpec spec : candidates) {
                acc += spec.weight();
                if (roll < acc) {
                    chosen = spec;
                    break;
                }
            }
            candidates.remove(chosen);
            if (picked.add(chosen.materialName())) {
                int amt = chosen.minAmount() == chosen.maxAmount()
                        ? chosen.minAmount()
                        : chosen.minAmount() + rng.nextInt(chosen.maxAmount() - chosen.minAmount() + 1);
                results.add(new LootRoll(chosen.materialName(), amt));
            }
        }
        return results;
    }

    private void fillRandomBonusChest(Block b, Material containerMat, int tier, ThreadLocalRandom rng) {
        b.setType(containerMat, true);
        if (b.getState() instanceof Container container) {
            Inventory inv = container.getInventory();
            inv.clear();
            List<Integer> slots = new ArrayList<>(inv.getSize());
            for (int i = 0; i < inv.getSize(); i++) slots.add(i);
            Collections.shuffle(slots, rng);

            int idx = 0;
            for (LootRoll roll : rollBonusLoot(tier, rng)) {
                if (idx >= slots.size()) break;
                Material mat = Material.matchMaterial(roll.materialName());
                if (mat != null) {
                    inv.setItem(slots.get(idx++), new ItemStack(mat, roll.amount()));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        if (!b.getWorld().getName().equalsIgnoreCase(config.getOverworldName())) return;
        Island island = islands.getIslandAt(b.getLocation());
        if (island == null) return;

        IslandTemplate template = island.getTemplate();
        int cx = island.getCenterX();
        int cy = config.getSpawnY();
        int cz = island.getCenterZ();
        Player p = event.getPlayer();

        if (template == IslandTemplate.ONE_BLOCK) {
            if (b.getX() != cx || b.getY() != cy || b.getZ() != cz) return;
            int prevPhase = getPhase(island.getOneBlockCount());
            int nextCount = island.incrementOneBlockCount();
            int nextPhase = getPhase(nextCount);

            if (nextPhase > prevPhase) {
                islands.saveOneBlockCount(island);
                String phaseName = getPhaseName(nextPhase, lang.resolveLanguage(p));
                lang.sendMessage(p, "messages.oneblock-phase-up", nextPhase, phaseName);
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
            } else if (nextCount % 10 == 0) {
                islands.saveOneBlockCount(island);
            }
            Bukkit.getScheduler().runTask(plugin, () -> spawnNextOneBlock(b, nextPhase));
        } else if (template == IslandTemplate.RANDOM_BLOCK) {
            if (b.getX() != cx || b.getY() != cy || b.getZ() != cz) return;
            int nextCount = island.incrementOneBlockCount();
            if (nextCount % 10 == 0) {
                islands.saveOneBlockCount(island);
            }
            Bukkit.getScheduler().runTask(plugin, () -> spawnNextRandomBlock(b, p));
        } else if (template == IslandTemplate.NINE_SELECT_ONE) {
            if (!isInNineSelectGrid(b.getX(), b.getY(), b.getZ(), cx, cy, cz)) return;
            int nextCount = island.incrementOneBlockCount();
            if (nextCount % 10 == 0) {
                islands.saveOneBlockCount(island);
            }
            Bukkit.getScheduler().runTask(plugin, () -> refreshNineSelectOne(b.getWorld(), cx, cy, cz, p));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (touchesProtectedCoreBlock(event.getBlock().getWorld(), event.getBlocks())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (touchesProtectedCoreBlock(event.getBlock().getWorld(), event.getBlocks())) {
            event.setCancelled(true);
        }
    }

    private boolean touchesProtectedCoreBlock(World world, List<Block> blocks) {
        if (!world.getName().equalsIgnoreCase(config.getOverworldName())) return false;
        int cy = config.getSpawnY();
        for (Block b : blocks) {
            Island island = islands.getIslandAt(b.getLocation());
            if (island == null) continue;
            IslandTemplate t = island.getTemplate();
            int cx = island.getCenterX();
            int cz = island.getCenterZ();
            if ((t == IslandTemplate.ONE_BLOCK || t == IslandTemplate.RANDOM_BLOCK)
                    && b.getX() == cx && b.getY() == cy && b.getZ() == cz) {
                return true;
            }
            if (t == IslandTemplate.NINE_SELECT_ONE && isInNineSelectGrid(b.getX(), b.getY(), b.getZ(), cx, cy, cz)) {
                return true;
            }
        }
        return false;
    }

    private void spawnNextOneBlock(Block b, int phase) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (rng.nextInt(100) < 5) {
            fillRandomBonusChest(b, Material.CHEST, phase, rng);
            return;
        }
        List<Material> pool = switch (phase) {
            case 1 -> PHASE_1_PLAINS;
            case 2 -> PHASE_2_CAVES;
            case 3 -> PHASE_3_JUNGLE;
            case 4 -> PHASE_4_DESERT;
            case 5 -> PHASE_5_NETHER;
            default -> PHASE_6_END;
        };
        Material chosen = pool.get(rng.nextInt(pool.size()));
        b.setType(chosen, true);

        if (rng.nextInt(100) < 3) {
            EntityType mob = switch (phase) {
                case 1 -> rng.nextBoolean() ? EntityType.COW : EntityType.SHEEP;
                case 2, 4 -> EntityType.PIG;
                case 3 -> EntityType.CHICKEN;
                default -> EntityType.BLAZE;
            };
            b.getWorld().spawnEntity(b.getLocation().add(0.5, 1.2, 0.5), mob);
        }
    }

    private void spawnNextRandomBlock(Block b, Player p) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (rng.nextInt(100) < 6) {
            fillRandomBonusChest(b, rng.nextBoolean() ? Material.CHEST : Material.BARREL, 5, rng);
            return;
        }
        Material chosen = pickRandomBlockMaterial();
        b.setType(chosen, true);

        if (RARE_BLOCK_NAMES.contains(chosen.name()) && p.isOnline()) {
            p.sendActionBar(lang.component(p, "messages.randomblock-rare-roll", chosen.name()));
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
        }

        if (rng.nextInt(1000) < 35) {
            EntityType[] mobs = {
                    EntityType.COW, EntityType.SHEEP, EntityType.PIG, EntityType.CHICKEN,
                    EntityType.RABBIT, EntityType.BEE, EntityType.VILLAGER, EntityType.SLIME
            };
            b.getWorld().spawnEntity(b.getLocation().add(0.5, 1.2, 0.5), mobs[rng.nextInt(mobs.length)]);
        }
    }

    private void refreshNineSelectOne(World w, int cx, int cy, int cz, Player p) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        // Gently lift drops resting in/below the 3x3 grid so new blocks don't swallow them
        Location centerLoc = new Location(w, cx + 0.5, cy + 0.5, cz + 0.5);
        for (Entity entity : w.getNearbyEntities(centerLoc, 2.0, 1.5, 2.0)) {
            if (entity instanceof Item item && item.getLocation().getY() < cy + 1.15) {
                Location itemLoc = item.getLocation();
                item.teleport(new Location(w, itemLoc.getX(), cy + 1.25, itemLoc.getZ()));
                item.setVelocity(new Vector(0, 0.08, 0));
            }
        }

        int chestsSpawned = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block cell = w.getBlockAt(cx + dx, cy, cz + dz);
                if (cell.getState() instanceof Container oldContainer) {
                    oldContainer.getInventory().clear();
                }
                if (chestsSpawned < 1 && rng.nextInt(1000) < 25) {
                    chestsSpawned++;
                    fillRandomBonusChest(cell, rng.nextBoolean() ? Material.CHEST : Material.BARREL, 5, rng);
                } else {
                    cell.setType(pickRandomBlockMaterial(), true);
                }
            }
        }

        w.spawnParticle(Particle.END_ROD, cx + 0.5, cy + 0.1, cz + 0.5, 10, 1.3, 0.2, 1.3, 0.01);
        if (p.isOnline()) {
            p.sendActionBar(lang.component(p, "messages.nineselect-refreshed"));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.45f, 1.35f);
        }
    }
}
