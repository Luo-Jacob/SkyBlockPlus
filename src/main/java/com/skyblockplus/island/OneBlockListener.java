package com.skyblockplus.island;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class OneBlockListener implements Listener {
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        if (!b.getWorld().getName().equalsIgnoreCase(config.getOverworldName())) return;
        Island island = islands.getIslandAt(b.getLocation());
        if (island == null || island.getTemplate() != IslandTemplate.ONE_BLOCK) return;
        if (b.getX() != island.getCenterX() || b.getY() != config.getSpawnY() || b.getZ() != island.getCenterZ()) {
            return;
        }

        int prevPhase = getPhase(island.getOneBlockCount());
        int nextCount = island.incrementOneBlockCount();
        int nextPhase = getPhase(nextCount);
        Player p = event.getPlayer();

        if (nextPhase > prevPhase) {
            islands.saveOneBlockCount(island);
            String phaseName = getPhaseName(nextPhase, lang.resolveLanguage(p));
            lang.sendMessage(p, "messages.oneblock-phase-up", nextPhase, phaseName);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.1f);
        } else if (nextCount % 10 == 0) {
            islands.saveOneBlockCount(island);
        }

        Bukkit.getScheduler().runTask(plugin, () -> spawnNextOneBlock(b, nextPhase));
    }

    private void spawnNextOneBlock(Block b, int phase) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        if (rng.nextInt(100) < 4) {
            b.setType(Material.CHEST, true);
            if (b.getState() instanceof Chest chest) {
                chest.getBlockInventory().addItem(
                        new ItemStack(Material.BREAD, 2),
                        new ItemStack(Material.IRON_INGOT, phase),
                        new ItemStack(phase >= 5 ? Material.DIAMOND : Material.COAL, 2)
                );
            }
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
}
