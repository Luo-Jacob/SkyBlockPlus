package com.skyblockplus.skills;

import com.skyblockplus.SkyBlockPlusPlugin;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

public class SkillListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final SkillManager skills;

    public SkillListener(SkyBlockPlusPlugin plugin, SkillManager skills) {
        this.plugin = plugin;
        this.skills = skills;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        Block b = event.getBlock();
        Material m = b.getType();
        if (m == Material.STONE || m == Material.COBBLESTONE || m.name().endsWith("_ORE") || m == Material.ANCIENT_DEBRIS) {
            double xp = m.name().endsWith("_ORE") ? 8.0 : 2.5;
            skills.addXp(p, SkillType.MINING, xp);
            rollDoubleDrop(p, b, SkillType.MINING);
        } else if (m.name().endsWith("_LOG")) {
            skills.addXp(p, SkillType.FORAGING, 5.0);
            rollDoubleDrop(p, b, SkillType.FORAGING);
        } else if (b.getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge()) {
            skills.addXp(p, SkillType.FARMING, 4.0);
            rollDoubleDrop(p, b, SkillType.FARMING);
        }
    }

    private void rollDoubleDrop(Player p, Block b, SkillType type) {
        int chance = Math.min(80, skills.getLevel(p.getUniqueId(), type) * 2);
        if (ThreadLocalRandom.current().nextInt(100) < chance) {
            for (ItemStack drop : b.getDrops(p.getInventory().getItemInMainHand())) {
                b.getWorld().dropItemNaturally(b.getLocation(), drop);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCombatDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p && event.getEntity() instanceof Monster) {
            int lvl = skills.getLevel(p.getUniqueId(), SkillType.COMBAT);
            if (lvl > 1) {
                event.setDamage(event.getDamage() * (1.0 + lvl * 0.02));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKill(EntityDeathEvent event) {
        if (event.getEntity() instanceof Monster && event.getEntity().getKiller() != null) {
            skills.addXp(event.getEntity().getKiller(), SkillType.COMBAT, 10.0);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            Player p = event.getPlayer();
            skills.addXp(p, SkillType.FISHING, 12.0);
            int chance = Math.min(80, skills.getLevel(p.getUniqueId(), SkillType.FISHING) * 2);
            if (ThreadLocalRandom.current().nextInt(100) < chance) {
                plugin.getEconomyManager().depositCoins(p, 50.0);
                if (ThreadLocalRandom.current().nextInt(100) < 20) {
                    plugin.getEconomyManager().addCrystals(p.getUniqueId(), 1);
                }
            }
        }
    }
}
