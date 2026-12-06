package com.skyblockplus;

import com.skyblockplus.storage.DatabaseManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseManagerTest {
    @TempDir
    Path tempDir;

    @Test
    void schemaInitializesAndSupportsCrud() throws Exception {
        File dbFile = tempDir.resolve("test.db").toFile();
        DatabaseManager db = new DatabaseManager(dbFile, Logger.getLogger("Test"));
        db.init();

        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO players (uuid, name, coins, crystals) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, "00000000-0000-0000-0000-000000000001");
            ps.setString(2, "Tester");
            ps.setDouble(3, 1234.5);
            ps.setInt(4, 25);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT name, coins, crystals FROM players WHERE uuid=?")) {
            ps.setString(1, "00000000-0000-0000-0000-000000000001");
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals("Tester", rs.getString("name"));
                assertEquals(1234.5, rs.getDouble("coins"), 0.01);
                assertEquals(25, rs.getInt("crystals"));
            }
        }
        db.close();
    }

    @Test
    void backupToCreatesValidCopyAndPrunesOldBackupsAndPvpStatsCrud() throws Exception {
        File dbFile = tempDir.resolve("live.db").toFile();
        File backupsDir = tempDir.resolve("backups").toFile();
        DatabaseManager db = new DatabaseManager(dbFile, Logger.getLogger("BackupTest"));
        db.init();

        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO pvp_stats (player_uuid, player_name, kills, best_streak) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, "00000000-0000-0000-0000-000000000002");
            ps.setString(2, "Gladiator");
            ps.setInt(3, 12);
            ps.setInt(4, 5);
            ps.executeUpdate();
        }

        File b1 = db.backupTo(backupsDir, 2);
        Thread.sleep(20);
        File b2 = db.backupTo(backupsDir, 2);
        Thread.sleep(20);
        File b3 = db.backupTo(backupsDir, 2);

        assertTrue(b3.exists());
        File[] remaining = backupsDir.listFiles((dir, name) -> name.endsWith(".db"));
        assertNotNull(remaining);
        assertEquals(2, remaining.length);

        DatabaseManager verify = new DatabaseManager(b3, Logger.getLogger("VerifyBackup"));
        verify.init();
        try (PreparedStatement ps = verify.getConnection().prepareStatement(
                "SELECT kills, best_streak FROM pvp_stats WHERE player_name=?")) {
            ps.setString(1, "Gladiator");
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(12, rs.getInt("kills"));
                assertEquals(5, rs.getInt("best_streak"));
            }
        }
        verify.close();
        db.close();
    }
}
