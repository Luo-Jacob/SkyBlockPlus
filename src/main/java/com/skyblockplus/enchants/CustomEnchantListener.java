package com.skyblockplus.enchants;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.island.Island;
import com.skyblockplus.island.IslandFlag;
import com.skyblockplus.island.IslandTemplate;
import com.skyblockplus.island.OneBlockListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class CustomEnchantListener implements Listener {
    private final SkyBlockPlusPlugin plugin;
    private final CustomEnchantManager enchants;
    private final Set<UUID> activeVeinLoop = new HashSet<>();
    private final Set<UUID> activeBlastLoop = new HashSet<>();
    private BukkitTask armorTask;

    public CustomEnchantListener(SkyBlockPlusPlugin plugin, CustomEnchantManager enchants) {
        this.plugin = plugin;
        this.enchants = enchants;
    }

    public void startArmorTask() {
        stopArmorTask();
        armorTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickArmorEnchants, 40L, 40L);
    }

    public void stopArmorTask() {
        if (armorTask != null) {
            armorTask.cancel();
            armorTask = null;
        }
    }

    private void tickArmorEnchants() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            ItemStack helmet = p.getInventory().getHelmet();
            if (enchants.getLevel(helmet, CustomEnchant.NIGHT_VISION) > 0) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 0, true, false));
            }
            ItemStack chest = p.getInventory().getChestplate();
            int hpBoost = enchants.getLevel(chest, CustomEnchant.HEALTH_BOOST);
            if (hpBoost > 0) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.HEALTH_BOOST, 80, hpBoost - 1, true, false));
            }
            int absorption = enchants.getLevel(chest, CustomEnchant.ABSORPTION_SHIELD);
            if (absorption > 0) {
                PotionEffect cur = p.getPotionEffect(PotionEffectType.ABSORPTION);
                if (cur == null || cur.getDuration() <= 40 || cur.getAmplifier() < absorption - 1) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 160, absorption - 1, true, false));
                }
            }
            ItemStack boots = p.getInventory().getBoots();
            int speed = enchants.getLevel(boots, CustomEnchant.SPEED_BOOTS);
            if (speed > 0) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, speed - 1, true, false));
            }
            int featherSpring = enchants.getLevel(boots, CustomEnchant.FEATHER_SPRING);
            if (featherSpring > 0) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 80, featherSpring - 1, true, false));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player p)) return;
        ItemStack boots = p.getInventory().getBoots();
        int level = enchants.getLevel(boots, CustomEnchant.FEATHER_SPRING);
        if (level > 0) {
            double multiplier = Math.max(0.1, 1.0 - level * 0.35);
            event.setDamage(event.getDamage() * multiplier);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) return;

        int haste = enchants.getLevel(hand, CustomEnchant.HASTE_MINER);
        if (haste > 0) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 60, haste - 1, true, false));
        }

        int xpBoost = enchants.getLevel(hand, CustomEnchant.XP_BOOST);
        if (xpBoost > 0 && event.getExpToDrop() > 0) {
            event.setExpToDrop((int) Math.round(event.getExpToDrop() * (1.0 + xpBoost * 0.5)));
        }

        Block b = event.getBlock();
        Material originalType = b.getType();

        // Vein Miner for ore blocks
        int veinLevel = enchants.getLevel(hand, CustomEnchant.VEIN_MINER);
        if (veinLevel > 0 && !activeVeinLoop.contains(p.getUniqueId())
                && (originalType.name().endsWith("_ORE") || originalType == Material.ANCIENT_DEBRIS)) {
            activeVeinLoop.add(p.getUniqueId());
            try {
                mineVein(p, b, originalType, hand, veinLevel * 4);
            } finally {
                activeVeinLoop.remove(p.getUniqueId());
            }
        }

        // Auto-Replanter for mature crops
        if (enchants.getLevel(hand, CustomEnchant.REPLANTER) > 0 && b.getBlockData() instanceof Ageable age
                && age.getAge() >= age.getMaximumAge()) {
            Material seed = switch (originalType) {
                case WHEAT -> Material.WHEAT_SEEDS;
                case CARROTS -> Material.CARROT;
                case POTATOES -> Material.POTATO;
                case BEETROOTS -> Material.BEETROOT_SEEDS;
                case NETHER_WART -> Material.NETHER_WART;
                default -> null;
            };
            if (seed != null && p.getInventory().contains(seed, 1)) {
                p.getInventory().removeItem(new ItemStack(seed, 1));
                Bukkit.getScheduler().runTask(plugin, () -> b.setType(originalType, true));
            }
        }

        boolean autoSmelt = enchants.getLevel(hand, CustomEnchant.AUTO_SMELT) > 0;
        boolean telekinesis = enchants.getLevel(hand, CustomEnchant.TELEKINESIS) > 0;
        if (!autoSmelt && !telekinesis) return;

        Collection<ItemStack> drops = b.getDrops(hand, p);
        if (drops.isEmpty()) return;

        event.setDropItems(false);
        for (ItemStack drop : drops) {
            ItemStack finalDrop = autoSmelt ? smeltDrop(drop) : drop;
            if (telekinesis) {
                Map<Integer, ItemStack> left = p.getInventory().addItem(finalDrop);
                for (ItemStack rem : left.values()) {
                    b.getWorld().dropItemNaturally(b.getLocation(), rem);
                }
            } else {
                b.getWorld().dropItemNaturally(b.getLocation(), finalDrop);
            }
        }
    }

    private void mineVein(Player p, Block start, Material oreType, ItemStack pick, int maxBlocks) {
        Queue<Block> q = new ArrayDeque<>();
        Set<Block> visited = new HashSet<>();
        q.add(start);
        visited.add(start);
        int count = 0;
        int spawnY = plugin.getConfigManager().getSpawnY();
        while (!q.isEmpty() && count < maxBlocks) {
            Block cur = q.poll();
            if (cur != start) {
                if (plugin.getTechMachineManager().getMachine(cur) != null) continue;
                if (plugin.getLobbyManager() != null && plugin.getLobbyManager().isInLobby(cur.getLocation())
                        && !p.hasPermission("skyblockplus.admin")) continue;
                if (plugin.getIslandManager().isSkyBlockWorld(cur.getWorld())) {
                    Island isl = plugin.getIslandManager().getIslandAt(cur.getLocation());
                    if (!p.hasPermission("skyblockplus.admin")
                            && (isl == null || !isl.hasPermission(p.getUniqueId(), IslandFlag.BLOCK_BREAK))) continue;
                    if (isl != null) {
                        IslandTemplate tmpl = isl.getTemplate();
                        if ((tmpl == IslandTemplate.ONE_BLOCK || tmpl == IslandTemplate.RANDOM_BLOCK)
                                && cur.getX() == isl.getCenterX() && cur.getY() == spawnY && cur.getZ() == isl.getCenterZ()) {
                            continue;
                        }
                        if (tmpl == IslandTemplate.NINE_SELECT_ONE && OneBlockListener.isInNineSelectGrid(
                                cur.getX(), cur.getY(), cur.getZ(), isl.getCenterX(), spawnY, isl.getCenterZ())) {
                            continue;
                        }
                    }
                }
                cur.breakNaturally(pick);
            }
            count++;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Block rel = cur.getRelative(dx, dy, dz);
                        if (!visited.contains(rel) && rel.getType() == oreType) {
                            visited.add(rel);
                            q.add(rel);
                        }
                    }
                }
            }
        }
    }

    private ItemStack smeltDrop(ItemStack drop) {
        Material out = switch (drop.getType()) {
            case RAW_IRON, IRON_ORE, DEEPSLATE_IRON_ORE -> Material.IRON_INGOT;
            case RAW_GOLD, GOLD_ORE, DEEPSLATE_GOLD_ORE -> Material.GOLD_INGOT;
            case RAW_COPPER, COPPER_ORE, DEEPSLATE_COPPER_ORE -> Material.COPPER_INGOT;
            case COBBLESTONE -> Material.STONE;
            case SAND -> Material.GLASS;
            case ANCIENT_DEBRIS -> Material.NETHERITE_SCRAP;
            default -> null;
        };
        return out == null ? drop : new ItemStack(out, drop.getAmount());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        // Bow/Crossbow projectile enchants
        if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player shooter) {
            if (target instanceof Player && plugin.getIslandManager().isSkyBlockWorld(target.getWorld())) {
                Island isl = plugin.getIslandManager().getIslandAt(target.getLocation());
                if (isl != null && !isl.hasPermission(shooter.getUniqueId(), IslandFlag.PVP)) return;
            }
            ItemStack bow = shooter.getInventory().getItemInMainHand();
            int sniper = enchants.getLevel(bow, CustomEnchant.SNIPER_BOW);
            if (sniper > 0) {
                event.setDamage(event.getDamage() * (1.0 + sniper * 0.15));
            }
            int vampArrow = enchants.getLevel(bow, CustomEnchant.VAMPIRE_ARROW);
            if (vampArrow > 0) {
                double maxHp = shooter.getAttribute(Attribute.MAX_HEALTH).getValue();
                shooter.setHealth(Math.min(maxHp, shooter.getHealth() + vampArrow));
            }
            int expArrow = enchants.getLevel(bow, CustomEnchant.EXPLOSIVE_ARROW);
            if (expArrow > 0 && !activeBlastLoop.contains(shooter.getUniqueId())
                    && ThreadLocalRandom.current().nextInt(100) < 20 * expArrow) {
                activeBlastLoop.add(shooter.getUniqueId());
                try {
                    target.getWorld().spawnParticle(Particle.EXPLOSION, target.getLocation().add(0, 0.8, 0), 2, 0.4, 0.3, 0.4, 0);
                    target.getWorld().playSound(target.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.3f);
                    for (Entity near : target.getNearbyEntities(3.5, 2.5, 3.5)) {
                        if (near instanceof LivingEntity le && !near.getUniqueId().equals(shooter.getUniqueId()) && near != target) {
                            if (le instanceof Player && plugin.getIslandManager().isSkyBlockWorld(le.getWorld())) {
                                Island isl = plugin.getIslandManager().getIslandAt(le.getLocation());
                                if (isl != null && !isl.hasPermission(shooter.getUniqueId(), IslandFlag.PVP)) continue;
                            }
                            le.damage(3.0 * expArrow, shooter);
                        }
                    }
                } finally {
                    activeBlastLoop.remove(shooter.getUniqueId());
                }
            }
            return;
        }

        if (!(event.getDamager() instanceof Player p)) return;
        if (target instanceof Player && plugin.getIslandManager().isSkyBlockWorld(target.getWorld())) {
            Island isl = plugin.getIslandManager().getIslandAt(target.getLocation());
            if (isl != null && !isl.hasPermission(p.getUniqueId(), IslandFlag.PVP)) {
                return;
            }
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) return;

        int lifesteal = enchants.getLevel(hand, CustomEnchant.LIFESTEAL);
        if (lifesteal > 0 && ThreadLocalRandom.current().nextInt(100) < 12 * lifesteal) {
            double maxHp = p.getAttribute(Attribute.MAX_HEALTH).getValue();
            p.setHealth(Math.min(maxHp, p.getHealth() + lifesteal * 1.5));
        }

        int lightning = enchants.getLevel(hand, CustomEnchant.LIGHTNING);
        if (lightning > 0 && ThreadLocalRandom.current().nextInt(100) < 10 * lightning) {
            target.getWorld().strikeLightningEffect(target.getLocation());
            event.setDamage(event.getDamage() + lightning * 2.0);
        }

        int frost = enchants.getLevel(hand, CustomEnchant.FROST_ASPECT);
        if (frost > 0) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, frost, true, true));
        }

        int wither = enchants.getLevel(hand, CustomEnchant.WITHER_BLADE);
        if (wither > 0 && ThreadLocalRandom.current().nextInt(100) < 20 * wither) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 40 * wither, 1, true, true));
        }

        int crit = enchants.getLevel(hand, CustomEnchant.CRITICAL_STRIKE);
        if (crit > 0 && ThreadLocalRandom.current().nextInt(100) < 15 * crit) {
            event.setDamage(event.getDamage() * 1.5);
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1.0, 0), 14, 0.35, 0.4, 0.35, 0.1);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.8f, 1.2f);
        }

        int execute = enchants.getLevel(hand, CustomEnchant.EXECUTE);
        if (execute > 0 && target.getAttribute(Attribute.MAX_HEALTH) != null) {
            double maxTargetHp = target.getAttribute(Attribute.MAX_HEALTH).getValue();
            if (maxTargetHp > 0 && (target.getHealth() / maxTargetHp) <= 0.35) {
                event.setDamage(event.getDamage() * (1.0 + 0.20 * execute));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        ItemStack hand = killer.getInventory().getItemInMainHand();
        int xpBoost = enchants.getLevel(hand, CustomEnchant.XP_BOOST);
        if (xpBoost > 0 && event.getDroppedExp() > 0) {
            event.setDroppedExp((int) Math.round(event.getDroppedExp() * (1.0 + xpBoost * 0.5)));
        }
    }
}
