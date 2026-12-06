package com.skyblockplus;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LangCompletenessTest {
    @Test
    void zhAndEnBundlesHaveIdenticalKeys() throws Exception {
        YamlConfiguration zh = load("lang/zh_CN.yml");
        YamlConfiguration en = load("lang/en.yml");
        Set<String> zhKeys = zh.getKeys(true);
        Set<String> enKeys = en.getKeys(true);

        assertEquals(enKeys, zhKeys, "Mismatch between zh_CN.yml and en.yml keys");
        assertTrue(zhKeys.size() > 120, "Expected rich bilingual translation keys");
    }

    private YamlConfiguration load(String path) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource: " + path);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }
}
