package com.skyblockplus;

import com.skyblockplus.essentials.DailyCheckinManager;
import com.skyblockplus.essentials.EconomyManager;
import com.skyblockplus.progression.UpgradeType;
import com.skyblockplus.tech.TechCategory;
import com.skyblockplus.tech.TechRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UpgradeAndEconomyTest {
    @Test
    void upgradeCostsScaleProperly() {
        double lv0 = UpgradeType.ISLAND_SIZE.getCoinCost(0);
        double lv1 = UpgradeType.ISLAND_SIZE.getCoinCost(1);
        assertTrue(lv1 > lv0);
        assertEquals(2, UpgradeType.ISLAND_SIZE.getCrystalCost(0));
        assertEquals(4, UpgradeType.ISLAND_SIZE.getCrystalCost(1));
    }

    @Test
    void payTaxAndCheckinStreakCalculateAccurately() {
        assertEquals(5.0, EconomyManager.calculatePayTax(100.0, 0.05), 0.001);
        assertEquals(100.0, DailyCheckinManager.calculateCheckinReward(100.0, 20.0, 200.0, 1), 0.001);
        assertEquals(140.0, DailyCheckinManager.calculateCheckinReward(100.0, 20.0, 200.0, 3), 0.001);
        assertEquals(300.0, DailyCheckinManager.calculateCheckinReward(100.0, 20.0, 200.0, 99), 0.001);
    }

    @Test
    void skyTechRegistryHasAllCategoriesPopulated() {
        for (TechCategory cat : TechCategory.values()) {
            assertFalse(TechRegistry.getByCategory(cat).isEmpty(), "Empty SkyTech category: " + cat);
        }
    }
}
