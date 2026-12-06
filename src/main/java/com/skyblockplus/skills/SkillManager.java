package com.skyblockplus.skills;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SkillManager {
    public static class SkillProgress {
        private int level = 1;
        private double xp = 0.0;

        public SkillProgress() {}
        public SkillProgress(int level, double xp) {
            this.level = Math.max(1, level);
            this.xp = Math.max(0.0, xp);
        }

        public int getLevel() { return level; }
        public void setLevel(int level) { this.level = Math.max(1, level); }
        public double getXp() { return xp; }
        public void setXp(double xp) { this.xp = Math.max(0.0, xp); }
    }

    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;
    private final DatabaseManager db;
    private final Map<UUID, Map<SkillType, SkillProgress>> cache = new ConcurrentHashMap<>();

    public SkillManager(SkyBlockPlusPlugin plugin, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.lang = lang;
        this.db = db;
        loadAll();
    }

    private void loadAll() {
        cache.clear();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM player_skills")) {
            while (rs.next()) {
                UUID u = UUID.fromString(rs.getString("player_uuid"));
                try {
                    SkillType type = SkillType.valueOf(rs.getString("skill_type"));
                    int lvl = rs.getInt("level");
                    double xp = rs.getDouble("xp");
                    cache.computeIfAbsent(u, k -> new EnumMap<>(SkillType.class))
                            .put(type, new SkillProgress(lvl, xp));
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (SQLException ignored) {
        }
    }

    public SkillProgress getProgress(UUID uuid, SkillType type) {
        return cache.computeIfAbsent(uuid, k -> new EnumMap<>(SkillType.class))
                .computeIfAbsent(type, k -> new SkillProgress());
    }

    public int getLevel(UUID uuid, SkillType type) {
        return getProgress(uuid, type).getLevel();
    }

    public int getTotalSkillLevel(UUID uuid) {
        int sum = 0;
        for (SkillType t : SkillType.values()) {
            sum += getLevel(uuid, t);
        }
        return sum;
    }

    public void addXp(Player player, SkillType type, double amount) {
        if (amount <= 0) return;
        SkillProgress prog = getProgress(player.getUniqueId(), type);
        prog.setXp(prog.getXp() + amount);

        boolean leveledUp = false;
        while (prog.getXp() >= SkillType.xpForNextLevel(prog.getLevel()) && prog.getLevel() < 100) {
            prog.setXp(prog.getXp() - SkillType.xpForNextLevel(prog.getLevel()));
            prog.setLevel(prog.getLevel() + 1);
            leveledUp = true;

            double coinsReward = prog.getLevel() * 50.0;
            plugin.getEconomyManager().depositCoins(player, coinsReward);
            plugin.getEconomyManager().addCrystals(player.getUniqueId(), 1);
            lang.sendMessage(player, "messages.skill-levelup",
                    lang.format(player, "extra.skill-" + type.name()), prog.getLevel(), coinsReward);
        }

        if (leveledUp) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
        } else {
            double req = SkillType.xpForNextLevel(prog.getLevel());
            player.sendActionBar(lang.component(lang.format(player, "extra.skill-" + type.name())
                    + " &7Lv." + prog.getLevel() + " &a(+" + String.format("%.1f", amount)
                    + " XP | " + String.format("%.0f", prog.getXp()) + "/" + String.format("%.0f", req) + ")"));
        }
        save(player.getUniqueId(), type, prog);
    }

    private void save(UUID uuid, SkillType type, SkillProgress prog) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT OR REPLACE INTO player_skills (player_uuid, skill_type, level, xp) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, type.name());
            ps.setInt(3, prog.getLevel());
            ps.setDouble(4, prog.getXp());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }
}
