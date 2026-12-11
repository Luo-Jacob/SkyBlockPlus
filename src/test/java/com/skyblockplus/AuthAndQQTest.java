package com.skyblockplus;

import com.skyblockplus.auth.AuthManager;
import com.skyblockplus.auth.OneBotWebhookServer;
import com.skyblockplus.auth.QQBindManager;
import com.skyblockplus.island.Island;
import com.skyblockplus.island.IslandManager;
import com.skyblockplus.island.IslandTemplate;
import com.skyblockplus.storage.DatabaseManager;
import com.skyblockplus.util.AfkManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class AuthAndQQTest {
    @TempDir
    Path tempDir;

    @Test
    void pbkdf2PasswordHashVerifiesCorrectly() {
        String salt = AuthManager.generateSalt();
        String hash = AuthManager.hashPassword("SkyBlock2026!", salt);
        assertTrue(AuthManager.verifyPassword("SkyBlock2026!", salt, hash));
        assertFalse(AuthManager.verifyPassword("WrongPass", salt, hash));
    }

    @Test
    void qqOfflineBindingAndSixDigitCodeFlow() throws Exception {
        DatabaseManager db = new DatabaseManager(tempDir.resolve("qq.db").toFile(), Logger.getLogger("QQTest"));
        db.init();
        UUID offlineUuid = UUID.nameUUIDFromBytes("OfflinePlayer:Steve".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(QQBindManager.isOfflineUuid(offlineUuid, "Steve"));

        QQBindManager qq = new QQBindManager(new FakeConfig(), db);
        assertFalse(qq.isBound(offlineUuid));
        assertTrue(qq.requiresQQBind(offlineUuid, "Steve", false, false));
        assertFalse(qq.requiresQQBind(offlineUuid, "Steve", false, true)); // OP bypasses QQ bind

        String code = qq.getOrCreateCode(offlineUuid, "Steve");
        assertEquals(6, code.length());
        assertTrue(code.matches("\\d{6}"));

        QQBindManager.BindResult res = qq.completeBindingByCode(code, "1008611");
        assertTrue(res.success());
        assertTrue(qq.isBound(offlineUuid));
        assertEquals("1008611", qq.getBoundQQ(offlineUuid));
        assertEquals(1, qq.listAllBindings().size());
        db.close();
    }

    @Test
    void combinedIslandLevelAndCrystalCostWork() {
        Island island = new Island(1, 0, "Test", UUID.randomUUID(), IslandTemplate.CLASSIC_OAK,
                0, 0, "skyblock_world", 0, 100, 0, 0, 0,
                500.0, 10, 41, "BLUE", 0, 0, 0, 0, 0);
        assertEquals(51, island.getLevel());
        assertEquals(2, IslandManager.calculateCrystalLevelCost(0, 2, 1));
        assertEquals(5, IslandManager.calculateCrystalLevelCost(3, 2, 1));
    }

    @Test
    void oneBotPayloadParsingAndConfigDefaultsWork() {
        String rawPayload = "{\"message_type\":\"group\",\"group_id\":1139200529,\"user_id\":10001,\"raw_message\":\"\\u7ed1\\u5b9a 654321\"}";
        String extractedRaw = OneBotWebhookServer.extractTextFromPayload(rawPayload);
        assertEquals("绑定 654321", extractedRaw);
        assertEquals("654321", OneBotWebhookServer.extractBindCode(extractedRaw, c -> false));

        String strPayload = "{\"message_type\":\"group\",\"group_id\":1139200529,\"user_id\":10002,\"message\":\"bind 123456\"}";
        assertEquals("123456", OneBotWebhookServer.extractBindCode(OneBotWebhookServer.extractTextFromPayload(strPayload), c -> false));

        String arrPayload = "{\"message_type\":\"group\",\"group_id\":1139200529,\"user_id\":10003,\"message\":[{\"type\":\"text\",\"data\":{\"text\":\"778899\"}}]}";
        String extractedArr = OneBotWebhookServer.extractTextFromPayload(arrPayload);
        assertEquals("778899", extractedArr);
        assertEquals("778899", OneBotWebhookServer.extractBindCode(extractedArr, "778899"::equals));
        assertNull(OneBotWebhookServer.extractBindCode(extractedArr, c -> false));
        assertEquals("123456", OneBotWebhookServer.extractBindCode("绑定：123456", c -> false));
        assertEquals("654321", OneBotWebhookServer.extractBindCode("绑定:654321", c -> false));

        try (var in = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(in);
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            assertEquals(1139200529L, yaml.getLong("qq-bind.group-id"));
            assertEquals("1139200529", yaml.getString("qq-bind.group-display"));
            assertEquals("0.0.0.0", yaml.getString("qq-bind.http-host"));
            assertTrue(yaml.getBoolean("lobby.auto-build-on-startup"));
            assertEquals("skyblock_lobby", yaml.getString("lobby.world"));
            assertTrue(yaml.getBoolean("pvp-arena.auto-build-on-startup"));
            assertEquals("skyblock_pvp", yaml.getString("pvp-arena.world-name"));
            assertTrue(yaml.getBoolean("gui.give-menu-item"));
            assertTrue(yaml.getBoolean("qq-bind.kick-on-join"));
            assertFalse(yaml.getBoolean("pvp-arena.fair-kit-enabled"));
            assertTrue(yaml.getBoolean("backup.enabled"));
            assertTrue(yaml.getBoolean("performance.clear-drops-enabled"));
            assertTrue(yaml.getBoolean("afk.enabled"));
            assertEquals(15, yaml.getInt("afk.timeout-minutes"));
            assertEquals(60, yaml.getInt("afk.warn-before-seconds"));
            assertTrue(yaml.getBoolean("afk.bypass-ops"));
        } catch (Exception e) {
            fail(e);
        }
    }

    @Test
    void afkStateEvaluationWorksCorrectly() {
        long timeoutMs = 15L * 60_000L;
        long warnBeforeMs = 60_000L;
        assertEquals(AfkManager.AfkState.ACTIVE, AfkManager.evaluateAfkState(0L, timeoutMs, warnBeforeMs));
        assertEquals(AfkManager.AfkState.ACTIVE, AfkManager.evaluateAfkState(timeoutMs - warnBeforeMs - 1L, timeoutMs, warnBeforeMs));
        assertEquals(AfkManager.AfkState.WARN, AfkManager.evaluateAfkState(timeoutMs - warnBeforeMs, timeoutMs, warnBeforeMs));
        assertEquals(AfkManager.AfkState.WARN, AfkManager.evaluateAfkState(timeoutMs - 1L, timeoutMs, warnBeforeMs));
        assertEquals(AfkManager.AfkState.KICK, AfkManager.evaluateAfkState(timeoutMs, timeoutMs, warnBeforeMs));
        assertEquals(AfkManager.AfkState.ACTIVE, AfkManager.evaluateAfkState(timeoutMs - 1L, timeoutMs, 0L));
        // Even if warnBeforeMs >= timeoutMs, never warn immediately on join
        assertEquals(AfkManager.AfkState.ACTIVE, AfkManager.evaluateAfkState(0L, 60_000L, 60_000L));
    }

    private static class FakeConfig extends com.skyblockplus.config.ConfigManager {
        FakeConfig() {
            super(null);
        }

        @Override public boolean isQqBindEnabled() { return true; }
        @Override public boolean isQqBindOfflineOnly() { return true; }
        @Override public boolean isQqBypassOps() { return true; }
        @Override public int getQqCodeExpireSeconds() { return 600; }
        @Override public int getMaxAccountsPerQq() { return 2; }
    }
}
