package com.skyblockplus.lobby;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class NpcManager implements Listener {
    public record NpcRecord(int id, NpcType type, String displayName, String world, double x, double y, double z, float yaw, float pitch) {}

    private final SkyBlockPlusPlugin plugin;
    private final LangManager lang;
    private final DatabaseManager db;
    private final NamespacedKey npcKey;
    private final NamespacedKey npcIdKey;

    public NpcManager(SkyBlockPlusPlugin plugin, LangManager lang, DatabaseManager db) {
        this.plugin = plugin;
        this.lang = lang;
        this.db = db;
        this.npcKey = new NamespacedKey(plugin, "npc_type");
        this.npcIdKey = new NamespacedKey(plugin, "npc_id");
        ensureAllSpawned();
    }

    public void ensureAllSpawned() {
        for (NpcRecord rec : listNpcs()) {
            World w = Bukkit.getWorld(rec.world());
            if (w == null) continue;
            Location loc = new Location(w, rec.x(), rec.y(), rec.z(), rec.yaw(), rec.pitch());
            boolean found = false;
            for (Entity e : w.getNearbyEntities(loc, 1.5, 2.0, 1.5)) {
                if (e.getPersistentDataContainer().has(npcKey, PersistentDataType.STRING)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                spawnEntity(rec.id(), rec.type(), rec.displayName(), loc);
            }
        }
    }

    public int createNpc(Location loc, NpcType type, String customName) {
        String display = (customName == null || customName.isBlank()) ? type.getDefaultDisplayName() : customName;
        int id = -1;
        try (PreparedStatement ps = db.getConnection().prepareStatement("""
                INSERT INTO lobby_npcs (npc_type, display_name, world, x, y, z, yaw, pitch)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, type.name());
            ps.setString(2, display);
            ps.setString(3, loc.getWorld().getName());
            ps.setDouble(4, loc.getX());
            ps.setDouble(5, loc.getY());
            ps.setDouble(6, loc.getZ());
            ps.setFloat(7, loc.getYaw());
            ps.setFloat(8, loc.getPitch());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) id = keys.getInt(1);
            }
        } catch (SQLException ignored) {
        }
        if (id > 0) {
            spawnEntity(id, type, display, loc);
        }
        return id;
    }

    private void spawnEntity(int id, NpcType type, String displayName, Location loc) {
        Villager v = (Villager) loc.getWorld().spawnEntity(loc, EntityType.VILLAGER);
        v.setAI(false);
        v.setInvulnerable(true);
        v.setSilent(true);
        v.setCollidable(false);
        v.setRemoveWhenFarAway(false);
        v.customName(lang.component(displayName));
        v.setCustomNameVisible(true);
        v.setProfession(switch (type) {
            case MARKET, AUCTION -> Villager.Profession.LIBRARIAN;
            case TECH -> Villager.Profession.TOOLSMITH;
            case CRATE -> Villager.Profession.CLERIC;
            case RESOURCE_WORLD -> Villager.Profession.ARMORER;
            default -> Villager.Profession.CARTOGRAPHER;
        });
        v.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, type.name());
        v.getPersistentDataContainer().set(npcIdKey, PersistentDataType.INTEGER, id);
    }

    public boolean removeNearestNpc(Location loc, double radius) {
        for (Entity e : loc.getWorld().getNearbyEntities(loc, radius, radius, radius)) {
            if (e.getPersistentDataContainer().has(npcKey, PersistentDataType.STRING)) {
                Integer id = e.getPersistentDataContainer().get(npcIdKey, PersistentDataType.INTEGER);
                if (id != null) {
                    try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM lobby_npcs WHERE id=?")) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    } catch (SQLException ignored) {
                    }
                }
                e.remove();
                return true;
            }
        }
        return false;
    }

    public List<NpcRecord> listNpcs() {
        List<NpcRecord> out = new ArrayList<>();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM lobby_npcs ORDER BY id ASC")) {
            while (rs.next()) {
                NpcType t = NpcType.fromString(rs.getString("npc_type"));
                if (t == null) continue;
                out.add(new NpcRecord(
                        rs.getInt("id"), t, rs.getString("display_name"),
                        rs.getString("world"), rs.getDouble("x"), rs.getDouble("y"),
                        rs.getDouble("z"), rs.getFloat("yaw"), rs.getFloat("pitch")
                ));
            }
        } catch (SQLException ignored) {
        }
        return out;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        String typeStr = event.getRightClicked().getPersistentDataContainer().get(npcKey, PersistentDataType.STRING);
        if (typeStr == null) return;
        event.setCancelled(true);

        Player p = event.getPlayer();
        if (plugin.getAuthManager() != null && !plugin.getAuthManager().isAuthenticated(p)) {
            lang.sendMessage(p, "messages.auth-freeze-hint");
            return;
        }
        NpcType type = NpcType.fromString(typeStr);
        if (type == null) return;
        switch (type) {
            case HUB -> plugin.getGuiManager().openHub(p);
            case CREATE_ISLAND -> plugin.getGuiManager().openTemplates(p, false);
            case JOIN_ISLAND -> plugin.getGuiManager().openJoinIslands(p, 0);
            case MARKET -> plugin.getGuiManager().openMarket(p, 0);
            case AUCTION -> plugin.getGuiManager().openAuction(p, 0);
            case TECH -> plugin.getGuiManager().openTechCategories(p);
            case CRATE -> plugin.getGuiManager().openCrates(p);
            case RESOURCE_WORLD -> plugin.getResourceWorldManager().teleportToResourceWorld(p);
            case VISIT -> plugin.getGuiManager().openVisitIslands(p, 0);
            case TOP -> plugin.getGuiManager().openTopIslands(p, 0);
            case CHECKIN -> plugin.getDailyCheckinManager().checkin(p);
            case SKILLS -> plugin.getGuiManager().openSkills(p);
            case ENCHANT -> plugin.getGuiManager().openEnchants(p);
            case PVP_ARENA -> plugin.getPvpArenaManager().teleportToArena(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcDamage(EntityDamageEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(npcKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
    }
}
