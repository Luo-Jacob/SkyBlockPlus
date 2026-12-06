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
}
