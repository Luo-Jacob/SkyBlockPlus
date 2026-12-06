package com.skyblockplus;

import com.skyblockplus.auth.AuthManager;
import com.skyblockplus.auth.QQBindManager;
import com.skyblockplus.island.Island;
import com.skyblockplus.island.IslandManager;
import com.skyblockplus.island.IslandTemplate;
import com.skyblockplus.storage.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
