package com.skyblockplus.auth;

import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.storage.DatabaseManager;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class QQBindManager {
    public record PendingCode(UUID uuid, String playerName, String code, long expiresAt) {}
    public record BindingRecord(UUID playerUuid, String playerName, String qqNumber, long boundAt) {}
    public record BindResult(boolean success, String message) {}

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ConfigManager config;
    private final DatabaseManager db;
    private final Map<String, PendingCode> codesByCode = new ConcurrentHashMap<>();
    private final Map<UUID, String> codeByUuid = new ConcurrentHashMap<>();
    private final Set<UUID> waitingInLobby = ConcurrentHashMap.newKeySet();
    private volatile Consumer<UUID> onBoundCallback;

    public QQBindManager(ConfigManager config, DatabaseManager db) {
        this.config = config;
        this.db = db;
    }

    public void setOnBoundCallback(Consumer<UUID> onBoundCallback) {
        this.onBoundCallback = onBoundCallback;
    }

    public void markWaitingInLobby(UUID uuid) {
        if (uuid != null) waitingInLobby.add(uuid);
    }

    public void clearWaitingInLobby(UUID uuid) {
        if (uuid != null) waitingInLobby.remove(uuid);
    }

    public boolean isWaitingInLobby(UUID uuid) {
        return uuid != null && waitingInLobby.contains(uuid);
    }

    public boolean requiresQQBind(UUID uuid, String playerName, boolean serverOnlineMode) {
        return requiresQQBind(uuid, playerName, serverOnlineMode, false);
    }

    public boolean requiresQQBind(UUID uuid, String playerName, boolean serverOnlineMode, boolean isOp) {
        if (!config.isQqBindEnabled()) return false;
        if (config.isQqBypassOps() && isOp) return false;
        if (config.isQqBindOfflineOnly()) {
            boolean isOffline = !serverOnlineMode || isOfflineUuid(uuid, playerName);
            if (!isOffline) return false;
        }
        return !isBound(uuid);
    }

    public static boolean isOfflineUuid(UUID uuid, String playerName) {
        if (uuid == null || playerName == null) return false;
        UUID offline = UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
        return uuid.equals(offline);
    }

    public synchronized boolean isBound(UUID uuid) {
        return getBoundQQ(uuid) != null;
    }

    public synchronized String getBoundQQ(UUID uuid) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT qq_number FROM qq_bindings WHERE player_uuid=?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("qq_number");
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    public synchronized int countBindingsForQQ(String qqNumber) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT COUNT(*) AS cnt FROM qq_bindings WHERE qq_number=?")) {
            ps.setString(1, qqNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("cnt");
            }
        } catch (SQLException ignored) {
        }
        return 0;
    }

    public synchronized String getOrCreateCode(UUID uuid, String playerName) {
        long now = System.currentTimeMillis();
        String existingCode = codeByUuid.get(uuid);
        if (existingCode != null) {
            PendingCode pc = codesByCode.get(existingCode);
            if (pc != null && pc.expiresAt() > now) {
                return existingCode;
            }
            codesByCode.remove(existingCode);
            codeByUuid.remove(uuid);
        }

        String code;
        do {
            code = String.valueOf(100000 + RANDOM.nextInt(900000));
        } while (codesByCode.containsKey(code));

        long expires = now + config.getQqCodeExpireSeconds() * 1000L;
        codesByCode.put(code, new PendingCode(uuid, playerName, code, expires));
        codeByUuid.put(uuid, code);
        return code;
    }

    public synchronized BindResult completeBindingByCode(String code, String qqNumber) {
        PendingCode pc = codesByCode.get(code);
        if (pc == null) {
            return new BindResult(false, "验证码无效或已使用: " + code);
        }
        if (pc.expiresAt() < System.currentTimeMillis()) {
            codesByCode.remove(code);
            codeByUuid.remove(pc.uuid());
            return new BindResult(false, "验证码已过期，请重新尝试进服获取新验证码。");
        }
        if (countBindingsForQQ(qqNumber) >= config.getMaxAccountsPerQq()) {
            return new BindResult(false, "该 QQ 号绑定账号数量已达上限 (" + config.getMaxAccountsPerQq() + ")。");
        }
        saveBinding(pc.uuid(), pc.playerName(), qqNumber);
        codesByCode.remove(code);
        codeByUuid.remove(pc.uuid());
        waitingInLobby.remove(pc.uuid());
        Consumer<UUID> cb = this.onBoundCallback;
        if (cb != null) cb.accept(pc.uuid());
        return new BindResult(true, "✅ 绑定成功！游戏账号 [" + pc.playerName() + "] 已绑定 QQ " + qqNumber + "，现在可以进入服务器了。");
    }

    public synchronized void saveBinding(UUID uuid, String playerName, String qqNumber) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("""
                INSERT OR REPLACE INTO qq_bindings (player_uuid, player_name, qq_number, bound_at)
                VALUES (?, ?, ?, ?)
                """)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, playerName);
            ps.setString(3, qqNumber);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public synchronized void unbind(UUID uuid) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM qq_bindings WHERE player_uuid=?")) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public List<BindingRecord> listAllBindings() {
        List<BindingRecord> list = new ArrayList<>();
        try (Statement st = db.getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM qq_bindings ORDER BY bound_at DESC")) {
            while (rs.next()) {
                list.add(new BindingRecord(
                        UUID.fromString(rs.getString("player_uuid")),
                        rs.getString("player_name"),
                        rs.getString("qq_number"),
                        rs.getLong("bound_at")
                ));
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    public synchronized boolean hasPendingCode(String code) {
        if (code == null) return false;
        PendingCode pc = codesByCode.get(code.trim());
        if (pc == null) return false;
        if (pc.expiresAt() <= System.currentTimeMillis()) {
            codesByCode.remove(code.trim());
            codeByUuid.remove(pc.uuid());
            return false;
        }
        return true;
    }

    public synchronized PendingCode findPendingByQuery(String query) {
        if (query == null || query.isBlank()) return null;
        String q = query.trim();
        long now = System.currentTimeMillis();
        PendingCode byCode = codesByCode.get(q);
        if (byCode != null && byCode.expiresAt() > now) {
            return byCode;
        }
        for (PendingCode pc : codesByCode.values()) {
            if (pc.expiresAt() > now && pc.playerName().equalsIgnoreCase(q)) {
                return pc;
            }
        }
        return null;
    }

    public List<PendingCode> listPendingCodes() {
        long now = System.currentTimeMillis();
        List<PendingCode> out = new ArrayList<>();
        for (PendingCode pc : codesByCode.values()) {
            if (pc.expiresAt() > now) {
                out.add(pc);
            }
        }
        return out;
    }

    public void approvePending(PendingCode pc) {
        saveBinding(pc.uuid(), pc.playerName(), "ADMIN_APPROVED");
        codesByCode.remove(pc.code());
        codeByUuid.remove(pc.uuid());
        waitingInLobby.remove(pc.uuid());
        Consumer<UUID> cb = this.onBoundCallback;
        if (cb != null) cb.accept(pc.uuid());
    }
}
